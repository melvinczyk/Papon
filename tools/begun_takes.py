#!/usr/bin/env python3
"""His "No... it has already started." (death_begun), felt three ways, cloned from his worked-up reference and from his own loudest built lines: tools/.cache/voice/takes/death_begun_<way>_<n>.wav, and what
was heard in takes.json; gen_boss_voice.BORROWED has the ones used. python3.11 tools/begun_takes.py   (Modal, about four minutes)"""
import gen_boss_voice as g

WAYS = {'death_begun_horror': 'horror', 'death_begun_heartbreak': 'heartbreak', 'death_begun_desperate': 'desperate'}
TEXTS = ("No! It has already STARTED!", "No... it has ALREADY started!", "Nooo... It has already... STARTED!")


def main():
    import modal
    import voice_modal
    for line, mood in WAYS.items():
        g.LINES[line] = (TEXTS[1], mood)
    g.PADDED.update(WAYS)
    g.FRESH.update(WAYS)
    refs = dict(g.references(), loud=g.loud_reference())
    meta, have, _ = g.batch_of(list(WAYS))
    batch = [dict(g.signature(line), id='%s@%s%d' % (line, ref, i), text=text + g.PAD, ref=ref, seed0=100 * i) for line in WAYS for ref in ('excited', 'loud') for i, text in enumerate(TEXTS)]
    for line in WAYS:                                              # (keep() gathers every "@" under its line)
        first = next(b for b in batch if b['id'].startswith(line + '@'))
        first['id'] = line
    with modal.enable_output(), voice_modal.app.run():
        n, done = 9, {}
        for r in voice_modal.clone.map([refs] * n, [batch[i::n] for i in range(n)], [g.TAKES] * n):
            done.update(r)
    meta = g.keep(done, meta, have)
    print({k: len(meta[k]['takes']) for k in WAYS})


if __name__ == '__main__':
    main()
