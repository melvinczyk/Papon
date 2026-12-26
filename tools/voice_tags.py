"""What a sound is, to an ear trained on AudioSet (a sniff, somebody sobbing, a chuckle), for picking or tuning sounds nobody here can listen to.
On Modal, beside tools/voice_modal.py. python3.11 tools/voice_tags.py "Sniff,Crying, sobbing" file.wav ...   (or tags(files) from another tool)"""
import sys

import modal

app = modal.App('papon-tags')
image = modal.Image.debian_slim(python_version='3.12').apt_install('ffmpeg').pip_install('torch', 'torchaudio', 'transformers', 'librosa', 'soundfile', 'numpy')
cache = modal.Volume.from_name('papon-voice-cache', create_if_missing=True)


@app.function(image=image, gpu='T4', volumes={'/data': cache}, timeout=900)
def tag(clips: dict) -> dict:
    """{id: audio bytes} -> {id: {class: 0..1}}, every class over 0.02."""
    import io
    import os
    os.environ['HF_HOME'] = '/data/hf'
    import librosa
    import torch
    from transformers import ASTForAudioClassification, AutoFeatureExtractor
    name = 'MIT/ast-finetuned-audioset-10-10-0.4593'
    fe, m = AutoFeatureExtractor.from_pretrained(name), ASTForAudioClassification.from_pretrained(name).cuda().eval()
    out = {}
    for k, b in clips.items():
        y, _ = librosa.load(io.BytesIO(b), sr=16000, mono=True)
        with torch.no_grad():
            p = torch.sigmoid(m(**{a: v.cuda() for a, v in fe(y, sampling_rate=16000, return_tensors='pt').items()}).logits)[0].cpu()
        out[k] = {m.config.id2label[i]: round(float(v), 3) for i, v in enumerate(p) if v > .004}
    cache.commit()
    return out


def tags(files):
    with app.run():
        return tag.remote({f: open(f, 'rb').read() for f in files})


if __name__ == '__main__':
    for f, t in tags(sys.argv[1:]).items():
        print(f.split('/')[-1], ', '.join('%s %.2f' % q for q in sorted(t.items(), key=lambda q: -q[1])[:7]))
