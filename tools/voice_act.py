"""Acting a cloned line up (2026-12-17, the user, on the finale: "his lines have no emotion to them... very monotone and bland"): the
clone says a line right but flatter than a person in a panic would. perform() pulls his own intonation wider (every rise and fall of
the take, not a new tune), raises it, hurries it, shakes it: pitch-synchronous overlap-add (TD-PSOLA), so his timbre stays his.

  ACT[line] = dict(range=1.5, shift=2, speed=1.06, shake=0.4)   semitone excursions x range; semitones up; tempo; a tremor (semitones)
Keep range under ~1.7 and shift under ~3: past that grains start to buzz. Check with tools/voice_clarity.py and the speaker match.
"""
import numpy as np


def f0_track(y, sr, hop_s=0.005):
    """(times, f0 filled through the gaps, voiced) of a voice."""
    import librosa
    import scipy.ndimage
    import scipy.signal
    x = librosa.resample(y.astype(np.float32), orig_sr=sr, target_sr=16000)
    hop = int(16000 * hop_s)
    f0, voiced, _ = librosa.pyin(x, fmin=65, fmax=480, sr=16000, frame_length=1024, hop_length=hop)
    t = np.arange(len(f0)) * hop_s
    if np.count_nonzero(voiced) < 8:
        return t, None, voiced
    st = 12 * np.log2(np.where(voiced, f0, np.nan))
    med = np.nanmedian(st)
    st[np.abs(st - med) > 13] = np.nan                         # octave slips
    ok = ~np.isnan(st)
    st = np.interp(t, t[ok], st[ok])
    st = scipy.ndimage.gaussian_filter1d(scipy.signal.medfilt(st, 5), 2)
    return t, st, voiced & ok


def perform(y, sr, range=1.3, shift=0.0, speed=1.0, shake=0.0):
    y = np.asarray(y, np.float64)
    t, st, voiced = f0_track(y, sr)
    if st is None:
        return y.astype(np.float32)
    med = np.median(st[voiced])
    d = (st - med) * range
    d = np.where(d > 9, 9 + (d - 9) * 0.4, np.where(d < -7, -7 + (d + 7) * 0.4, d))        # soft ends
    new = med + shift + d
    if shake:
        loud = np.interp(t, np.arange(len(y)) / sr, np.convolve(np.abs(y), np.ones(int(0.03 * sr)) / int(0.03 * sr), 'same'))
        new = new + shake * np.sin(2 * np.pi * 6.3 * t) * np.clip(loud / (np.percentile(loud, 90) + 1e-9), 0, 1)
    period = lambda s: 1 / 2 ** (np.interp(s, t, st) / 12)      # noqa: E731
    ratio = lambda s: 2 ** ((np.interp(s, t, new) - np.interp(s, t, st)) / 12)  # noqa: E731
    is_v = lambda s: np.interp(s, t, voiced.astype(float)) > 0.5  # noqa: E731
    # analysis marks: a period apart, each on the strongest peak near it
    marks, s, end = [], 0.0, len(y) / sr
    while s < end:
        p = period(s) if is_v(s) else 0.006
        i = int(s * sr)
        if is_v(s):
            w = int(0.22 * p * sr)
            a, b = max(0, i - w), min(len(y), i + w + 1)
            if b > a:
                i = a + int(np.argmax(y[a:b]))
        marks.append(i)
        s = max(i / sr, s - 0.2 * p) + p
    marks = np.array(marks)
    n = int(len(y) / speed) + sr // 10
    out, norm = np.zeros(n + sr), np.zeros(n + sr)
    s = 0.0
    while s * speed < end - 0.004:
        src = s * speed
        m = marks[np.argmin(np.abs(marks - src * sr))]
        v = is_v(src)
        p = period(src) if v else 0.006
        h = max(8, int(p * sr))
        g = np.hanning(2 * h + 1)
        a, c = m - h, int(s * sr)
        seg = np.zeros(2 * h + 1)
        lo, hi = max(0, a), min(len(y), a + 2 * h + 1)
        seg[lo - a:hi - a] = y[lo:hi]
        o = c - h
        k0 = max(0, -o)
        out[o + k0:o + 2 * h + 1] += (seg * g)[k0:]
        norm[o + k0:o + 2 * h + 1] += g[k0:]
        s += p / ratio(src) if v else p
    out = out[:int(len(y) / speed)] / np.maximum(norm[:int(len(y) / speed)], 0.5)
    return out.astype(np.float32)
