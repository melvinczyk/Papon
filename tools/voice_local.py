"""Chef Papon's cloned voice on this computer's own NVIDIA card (Windows, no Modal): the same Qwen3-TTS model as
tools/voice_modal.py, several times faster than the package's own loop.

  py -3.13 tools/voice_local.py "Now, let us dance!" "Another line" --takes 4 --out build/voice     (needs qwen-tts, torch with CUDA)

Every frame (0.08 s of sound) is one pass of the big model and 15 of the small one; the package runs each through
transformers' generate(), so the card waits on Python. Here the caches are laid out beforehand and a whole frame, its
sampling included, is recorded once as a CUDA graph and replayed (`Frames`). The prompt still goes through the package's code.
`fast(model)` swaps it in: generate_voice_clone and the rest are called as before.
"""
import argparse
import gc
import glob
import os
import sys
import time
import types

import numpy as np
import torch
import torch.nn.functional as F

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LINES = os.path.join(ROOT, 'src/main/resources/assets/papon/sounds/voice/boss2/%s.ogg')
# his voice when there is no reference.mp3: two built lines (gen_boss_voice.REFS_FROM_LINES 'animated')
REF = (['apology', 'charm3'], 'My apologies, amigo. Such POOR hospitality, making my guest wait like that. '
                              'Every great potato needs a WORTHY audience.')
WINDOW, LEAD = 100, 72                                              # frames decoded at a time, and those heard before them (its attention's reach)
LONGEST = 1024                                                     # frames: 82 s, however many the caller allows


def _rope(theta, dim, length, device, dtype):
    inv = 1.0 / (theta ** (torch.arange(0, dim, 2, device=device).float() / dim))
    a = torch.arange(length, device=device).float()[:, None] * inv
    a = torch.cat((a, a), -1)
    return a.cos().to(dtype), a.sin().to(dtype)


def _turn(x, cos, sin):
    a, b = x.chunk(2, -1)
    return x * cos + torch.cat((-b, a), -1) * sin


def _layers(layers, x, cos, sin, keys, values, at, mask):
    """x (B, T, H) through the layers; keys/values one (B, KV, L, D) a layer, written at `at`; mask (B or 1, T, L), True = seen.
    Heads that share keys are multiplied together, so the cache is never copied out."""
    B, T, _ = x.shape
    for i, layer in enumerate(layers):
        a, h = layer.self_attn, layer.input_layernorm(x)
        D, R = a.head_dim, a.num_key_value_groups
        q = _turn(a.q_norm(a.q_proj(h).view(B, T, -1, D)).transpose(1, 2), cos, sin)
        k = _turn(a.k_norm(a.k_proj(h).view(B, T, -1, D)).transpose(1, 2), cos, sin)
        v = a.v_proj(h).view(B, T, -1, D).transpose(1, 2)
        keys[i].index_copy_(2, at, k)
        values[i].index_copy_(2, at, v)
        q = q.reshape(B, -1, R * T, D) * a.scaling
        w = (q @ keys[i].transpose(2, 3)).float()
        w = w.masked_fill(~mask.repeat(1, R, 1)[:, None], float('-inf')).softmax(-1).to(x.dtype)
        x = x + a.o_proj((w @ values[i]).view(B, -1, T, D).transpose(1, 2).reshape(B, T, -1))
        x = x + layer.mlp(layer.post_attention_layernorm(x))
    return x


def _pick(logits, how):
    sample, top_k, top_p, temperature = how
    logits = logits.float()
    if not sample:
        return logits.argmax(-1)
    logits = logits / temperature
    if top_k:
        logits = logits.masked_fill(logits < logits.topk(min(top_k, logits.shape[-1]))[0][..., -1:], float('-inf'))
    if top_p < 1:
        s, order = logits.sort(descending=True)
        p = s.softmax(-1)
        logits = logits.masked_fill((p.cumsum(-1) - p > top_p).scatter(-1, order, p.cumsum(-1) - p > top_p), float('-inf'))
    # the same draw as multinomial, and one a graph can replay
    return (logits - torch.rand_like(logits).clamp_min(1e-20).log().neg().clamp_min(1e-20).log()).argmax(-1)


class Frames:
    """One frame for B voices at once with room for L positions, recorded."""

    def __init__(self, talker, B, L, how, sub, penalty, suppress, eos):
        self.talker, self.B, self.L = talker, B, L
        self.how, self.sub, self.penalty, self.eos = how, sub, penalty, eos
        c, p = talker.config, talker.config.code_predictor_config
        dev, dt = talker.device, talker.dtype
        zeros = lambda *s: torch.zeros(*s, device=dev, dtype=dt)
        self.keys = [zeros(B, c.num_key_value_heads, L, c.head_dim) for _ in range(c.num_hidden_layers)]
        self.values = [torch.zeros_like(k) for k in self.keys]
        self.G = c.num_code_groups
        self.pkeys = [zeros(B, p.num_key_value_heads, self.G, p.head_dim) for _ in range(p.num_hidden_layers)]
        self.pvalues = [torch.zeros_like(k) for k in self.pkeys]
        self.rope = _rope(c.rope_theta, c.head_dim, L, dev, dt)
        self.prope = _rope(p.rope_theta, p.head_dim, self.G, dev, dt)
        self.causal = torch.ones(self.G, self.G, dtype=torch.bool, device=dev).tril()[None]
        self.steps = torch.arange(self.G, device=dev)
        self.mask = torch.zeros(B, 1, L, dtype=torch.bool, device=dev)
        self.at, self.t = (torch.zeros(1, dtype=torch.long, device=dev) for _ in range(2))
        self.where, self.token = (torch.zeros(B, dtype=torch.long, device=dev) for _ in range(2))
        self.hidden, self.text = zeros(B, 1, c.hidden_size), zeros(B, L, c.hidden_size)
        self.seen = torch.zeros(B, c.vocab_size, dtype=torch.bool, device=dev)
        self.never = torch.zeros(c.vocab_size, dtype=torch.bool, device=dev)
        self.never[suppress] = True
        self.is_eos = torch.arange(c.vocab_size, device=dev) == eos
        self.broken = torch.zeros((), dtype=torch.bool, device=dev)
        self.graph = None

    def choose(self, logits, early):
        logits = logits.float()
        self.broken |= ~logits.isfinite().all()
        logits = torch.where(self.seen, torch.where(logits < 0, logits * self.penalty, logits / self.penalty), logits)
        token = _pick(logits.masked_fill(self.never | (self.is_eos & early), float('-inf')), self.how)
        self.seen.scatter_(1, token[:, None], True)
        return token

    def predict(self, first):
        cp, codes = self.talker.code_predictor, []
        x = torch.cat((self.hidden, first), 1)
        for g in range(self.G - 1):
            at = self.steps[:2] if g == 0 else self.steps[g + 1:g + 2]
            cos, sin = self.prope[0][at], self.prope[1][at]
            h = _layers(cp.model.layers, cp.small_to_mtp_projection(x), cos, sin, self.pkeys, self.pvalues, at, self.causal[:, at])
            codes.append(_pick(cp.lm_head[g](cp.model.norm(h[:, -1])), self.sub))
            x = cp.get_input_embeddings()[g](codes[-1])[:, None]
            first = first + x
        return torch.stack([self.token] + codes, 1), first

    def frame(self):
        m = self.talker.model
        codes, x = self.predict(self.talker.get_input_embeddings()(self.token)[:, None])
        x = x + self.text.index_select(1, self.t)
        self.mask.index_fill_(2, self.at, True)
        h = m.norm(_layers(m.layers, x, self.rope[0][self.where][:, None, None], self.rope[1][self.where][:, None, None],
                           self.keys, self.values, self.at, self.mask))
        self.hidden.copy_(h)
        self.token.copy_(self.choose(self.talker.codec_head(h[:, -1]), self.t < 1))
        for n in (self.at, self.t, self.where):
            n.add_(1)
        return codes

    def record(self):
        rng = torch.cuda.get_rng_state()
        self.frame()                                               # once by hand: cuBLAS and the allocator settle
        torch.cuda.synchronize()
        self.graph = torch.cuda.CUDAGraph()
        with torch.cuda.graph(self.graph):
            self.codes = self.frame()
        torch.cuda.set_rng_state(rng)

    def run(self, embeds, attention, text, pad, frames, heard=None):
        if self.graph is None:
            self.record()
        P = embeds.shape[1]
        out = self.talker.model(inputs_embeds=embeds, attention_mask=attention, use_cache=True,
                                position_ids=(attention.cumsum(-1) - 1).masked_fill(attention == 0, 1)[None].expand(3, -1, -1))
        for i, layer in enumerate(out.past_key_values.layers):
            self.keys[i][:, :, :P].copy_(layer.keys)
            self.values[i][:, :, :P].copy_(layer.values)
        self.mask.zero_()[:, 0, :P].copy_(attention.bool())
        self.at.fill_(P), self.t.zero_(), self.where.copy_(attention.sum(-1)), self.seen.zero_(), self.broken.zero_()
        n = min(text.shape[1], self.L)
        self.text.copy_(pad.expand_as(self.text))[:, :n].copy_(text[:, :n])
        self.hidden.copy_(out.last_hidden_state[:, -1:])
        self.token.copy_(self.choose(self.talker.codec_head(out.last_hidden_state[:, -1]), True))
        del out
        steps, done = [((self.hidden.clone(),), None)], self.token == self.eos
        for _ in range(frames - 1):
            self.graph.replay()
            steps.append(((self.hidden.clone(),), self.codes.clone()))
            if heard:
                heard(steps[-1][1])
            done |= self.token == self.eos
            if done.all():
                break
        if self.broken:
            raise FloatingPointError('numbers overflowed in %s: load the model in bfloat16' % self.talker.dtype)
        return types.SimpleNamespace(hidden_states=steps)


def fast(tts):
    """The package's model with its talker's loop replaced; `tts.timing` has the seconds of the last call's loop."""
    talker = tts.model.talker
    kept, tts.heard = {}, None

    @torch.inference_mode()
    def generate(inputs_embeds, attention_mask, trailing_text_hidden, tts_pad_embed, max_new_tokens, do_sample, top_k, top_p, temperature,
                 subtalker_dosample, subtalker_top_k, subtalker_top_p, subtalker_temperature, eos_token_id, repetition_penalty,
                 suppress_tokens, **_):
        B, P = inputs_embeds.shape[:2]
        frames = min(max_new_tokens, LONGEST)
        how, sub = (do_sample, top_k, top_p, temperature), (subtalker_dosample, subtalker_top_k, subtalker_top_p, subtalker_temperature)
        key = (B, how, sub, repetition_penalty)
        t = time.perf_counter()
        f = kept.get(key)
        if f is None or f.L < P + frames:
            kept.clear()                                           # one at a time: 8 GB cards
            f = None
            f = kept[key] = Frames(talker, B, -(-(P + frames) // 128) * 128, how, sub, repetition_penalty, suppress_tokens, eos_token_id)
            f.record()
        torch.cuda.synchronize()
        tts.timing = {'record': time.perf_counter() - t}
        t = time.perf_counter()
        out = f.run(inputs_embeds, attention_mask, trailing_text_hidden, tts_pad_embed, frames, tts.heard)
        tts.timing.update(loop=time.perf_counter() - t, frames=len(out.hidden_states) - 1)
        return out

    talker.generate = generate
    tokenizer, clone, skip = tts.model.speech_tokenizer, tts.generate_voice_clone, []

    @torch.inference_mode()
    def decode(encoded):
        # a take at a time in short windows: the package's 300 frames of every take at once run an 8 GB card out of memory
        # (28 s of a 37 s call). The reference in front, cut off afterwards, is left silent but for the lead-in.
        t, dec, out = time.perf_counter(), tokenizer.model.decoder, []
        if tts.heard:                                              # stream() has decoded it already
            return [np.zeros(len(e['audio_codes']), np.float32) for e in encoded], tokenizer.get_output_sample_rate()
        for i, e in enumerate(encoded):
            codes = e['audio_codes'].to(talker.device).clamp_min(0).T[None]
            n, up = codes.shape[-1], dec.total_upsample
            wav = np.zeros(n * up, np.float32)
            for a in range(skip[i] if i < len(skip) else 0, n, WINDOW):
                b, lead = min(a + WINDOW, n), min(a, LEAD)
                wav[a * up:b * up] = dec(codes[..., a - lead:b])[0, 0, lead * up:].float().cpu().numpy()
            out.append(wav)
        tts.timing['decode'] = time.perf_counter() - t
        return out, tokenizer.get_output_sample_rate()

    def generate_voice_clone(text, *args, voice_clone_prompt=None, **kw):
        items = voice_clone_prompt if isinstance(voice_clone_prompt, list) else []
        n = 1 if isinstance(text, str) else len(text)
        skip[:] = [0 if p.ref_code is None else len(p.ref_code) for p in (items * n if len(items) == 1 else items)]
        try:
            return clone(text, *args, voice_clone_prompt=voice_clone_prompt, **kw)
        finally:
            skip.clear()

    tokenizer.decode, tts.generate_voice_clone = decode, generate_voice_clone
    return tts


class Shelf(torch.nn.Module):
    """A table of word vectors kept in the computer's memory: a line looks up a few dozen of its 150,000 rows."""

    def __init__(self, table, device):
        super().__init__()
        self.table, self.device = [table.to('cpu')], device        # in a list: not one of the model's own parameters

    def forward(self, ids):
        return self.table[0](ids.to('cpu')).to(self.device)


def slim(tts):
    """Off the card what only making a voice needs, and the table of words: room for something else beside it. Call it after the
    voice is made (create_voice_clone_prompt does not work afterwards) and before it speaks: what stays is laid out again as one block,
    without the room lost between hundreds of tensors (0.4 GB), and a recorded frame would still point at the old places."""
    talker, decoder = tts.model.talker, tts.model.speech_tokenizer.model.decoder
    card = talker.device
    talker.model.text_embedding = Shelf(talker.model.text_embedding, card)
    if tts.model.speaker_encoder is not None:
        tts.model.speaker_encoder.to('cpu')
    tts.model.speech_tokenizer.model.encoder.to('cpu')
    talker.to('cpu'), decoder.to('cpu')
    gc.collect()
    torch.cuda.empty_cache()
    talker.requires_grad_(False), decoder.requires_grad_(False)
    weights = list({id(w): w for m in (talker, decoder) for w in m.parameters()}.values())
    sizes = [-(-w.numel() * w.element_size() // 256) * 256 for w in weights]
    block, at = torch.empty(sum(sizes), dtype=torch.uint8, device=card), 0
    for w, size in zip(weights, sizes):
        place = block[at:at + w.numel() * w.element_size()].view(w.dtype).view(w.shape)
        w.data = place.copy_(w.data)
        at += size
    talker.to(card), decoder.to(card)                              # the few numbers that are not weights
    return tts


def snapshot(size):
    found = glob.glob(os.path.expanduser('~/.cache/huggingface/hub/models--Qwen--Qwen3-TTS-12Hz-%s-Base/snapshots/*/config.json' % size))
    return os.path.dirname(found[0]) if found else 'Qwen/Qwen3-TTS-12Hz-%s-Base' % size


def load(size='1.7B', quick=True):
    from qwen_tts import Qwen3TTSModel
    # half precision this card multiplies itself (a 20-series has no bfloat16); the 0.6B overflows in it
    tts = Qwen3TTSModel.from_pretrained(snapshot(size), device_map='cuda:0', attn_implementation='sdpa',
                                        dtype=torch.float16 if size == '1.7B' else torch.bfloat16)
    return fast(tts) if quick else tts


def papon(tts):
    import soundfile
    parts = []
    for line in REF[0]:
        y, sr = soundfile.read(LINES % line, dtype='float32')
        parts += [y.mean(1) if y.ndim > 1 else y, np.zeros(int(0.35 * sr), np.float32)]
    return tts.create_voice_clone_prompt(ref_audio=(np.clip(np.concatenate(parts[:-1]), -1, 1), sr), ref_text=REF[1])


def room(text):
    """Frames a line may take: over twice an unhurried reading, so a take that never stops is cut."""
    return int(12.5 * (4 + len(text) / 6))


def say(tts, prompt, texts, seed=7, **gen):
    """Every text in one batch: [(sound, rate)]; the same line several times is several takes."""
    torch.manual_seed(seed)
    gen.setdefault('max_new_tokens', max(map(room, texts)))
    wavs, sr = tts.generate_voice_clone(text=list(texts), language=['English'] * len(texts), voice_clone_prompt=prompt * len(texts), **gen)
    return [(np.asarray(w, np.float32), sr) for w in wavs]


def stream(tts, prompt, text, play, first=3, early=2, chunk=4, seed=7, frames=400):
    """One take, heard while it is made: play(sound, rate) gets the first `first` frames (0.08 s each) as soon as they exist, then
    every `early` for the first second, then every `chunk` (less work a frame). A short last window is filled up and cut off:
    nothing later is heard earlier."""
    dec, rate = tts.model.speech_tokenizer.model.decoder, tts.model.speech_tokenizer.get_output_sample_rate()
    codes, waiting = list(prompt[0].ref_code[-LEAD:].to(tts.model.talker.device)), []

    @torch.inference_mode()
    def out():
        n, size = len(waiting), first if not started else early if len(started) < 5 else chunk
        started.append(1)
        lead = codes[-LEAD:]
        window = torch.stack(lead + waiting + [waiting[-1]] * (size - n)).clamp_min(0).T[None]
        up = dec.total_upsample
        wav = dec(window)[0, 0, len(lead) * up:(len(lead) + n) * up].float().cpu().numpy()
        codes.extend(waiting)
        waiting.clear()
        play(wav, rate)

    started = []

    def heard(frame):
        waiting.append(frame[0])
        if len(waiting) >= (first if not started else early if len(started) < 5 else chunk):
            out()

    tts.heard = heard
    try:
        say(tts, prompt, [text], seed=seed, max_new_tokens=frames)
        if waiting:
            out()
    finally:
        tts.heard = None


def main():
    import soundfile
    ap = argparse.ArgumentParser()
    ap.add_argument('lines', nargs='+')
    ap.add_argument('--takes', type=int, default=4)
    ap.add_argument('--size', default='1.7B', choices=['1.7B', '0.6B'])
    ap.add_argument('--out', default=os.path.join(ROOT, 'build/voice'))
    a = ap.parse_args()
    os.makedirs(a.out, exist_ok=True)
    tts = load(a.size)
    prompt = papon(tts)
    for i, line in enumerate(a.lines):
        t = time.perf_counter()
        takes = say(tts, prompt, [line] * a.takes)
        for k, (w, sr) in enumerate(takes):
            soundfile.write(os.path.join(a.out, 'line%d_take%d.wav' % (i, k)), w, sr)
        print('line %d: %d takes, %.1f s of sound in %.1f s' % (i, a.takes, sum(len(w) / sr for w, sr in takes), time.perf_counter() - t), flush=True)


if __name__ == '__main__':
    sys.exit(main())
