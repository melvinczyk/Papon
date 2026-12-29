#!/usr/bin/env python3
"""Takes a boss's effects back off a recording (tools/gen_cast_voice.py: the finale's voices are plain; the user, 2026-12-28: "just the voice recordings, no post processing").
Groid World's treat_clone makes a line of: the voice shifted down, a quiet copy an octave under it (sub), a low shelf, a soft drive, a hall. Here, in the other order: the drive (undrive), the copy
(unsub), the shift (unshift); and a hall nobody knows the shape of (wpe, for recordings made in one)."""
import numpy as np


def undrive(y, drive):
    """tanh(voice * drive) / tanh(drive), undone; the level it was driven at is taken for the loudest moment."""
    x = y / np.abs(y).max() * 0.97
    return np.arctanh(x * np.tanh(drive)) / drive


def f0_of(y, sr, lo, hi):
    """His pitch at every sample (Hz), carried over where he has none."""
    import librosa
    hop = 240
    f = librosa.pyin(y, fmin=lo, fmax=hi, sr=sr, frame_length=2048, hop_length=hop)[0]
    ok = ~np.isnan(f)
    if ok.sum() < 4:
        return None
    t = np.arange(len(f))
    return np.interp(np.arange(len(y)) / hop, t, np.interp(t, t[ok], f[ok]))


def unsub(y, sr, lo, hi):
    """The copy an octave down: its odd harmonics lie half way between the voice's own. The voice averaged with itself one period of its own earlier keeps its harmonics and loses those (below 1 kHz,
    where the copy is)."""
    from scipy.signal import butter, sosfiltfilt
    f = f0_of(y, sr, lo, hi)
    if f is None:
        return y
    sos = butter(4, 1000, 'low', fs=sr, output='sos')
    low = sosfiltfilt(sos, y)
    n = np.arange(len(y))
    half = sr / f / 2
    comb = 0.5 * (np.interp(n - half, n, low) + np.interp(n + half, n, low))
    return y - low + comb


def shelf(y, sr, gain=0.35, hz=160):
    """voice + gain * (what is under hz), undone."""
    from scipy.signal import butter, lfilter
    b, a = butter(2, hz / (sr / 2), 'low')
    return lfilter(a, a + gain * b, y)


def wpe(y, sr, taps=14, delay=3, rounds=4):
    """A hall's late sound, taken off by weighted prediction (Nakatani 2010): in every band, what can be foretold from more than 40 ms before is the room's, not his."""
    from scipy.signal import istft, stft
    size, hop = 768, 192
    X = stft(y, sr, nperseg=size, noverlap=size - hop)[2]
    D = X.copy()
    for k in range(X.shape[0]):
        x = X[k]
        past = np.stack([np.concatenate([np.zeros(delay + i, complex), x[:len(x) - delay - i]]) for i in range(taps)])
        d = x
        for _ in range(rounds):
            w = 1 / np.maximum(np.abs(d) ** 2, 1e-4 * np.mean(np.abs(x) ** 2) + 1e-14)
            R = (past * w) @ past.conj().T
            g = np.linalg.solve(R + 1e-6 * np.trace(R).real / taps * np.eye(taps), (past * w) @ x.conj())
            d = x - g.conj() @ past
        D[k] = d
    return istft(D, sr, nperseg=size, noverlap=size - hop)[1][:len(y)]


def roominess(y, sr):
    """How much a voice rings: the level 60 to 160 ms after each sudden fall in it, dB under where it fell from (the more, the drier); and its copy's share, dB (odd halves of its pitch against it)."""
    h = int(0.01 * sr)
    db = 20 * np.log10(np.sqrt(np.convolve(y * y, np.ones(2 * h) / (2 * h), 'same')) + 1e-7)[::h]
    db -= np.percentile(db, 95)
    falls = []
    i = 0
    while i < len(db) - 16:
        if db[i] > -8 and db[i + 4:i + 16].max() < db[i] - 6:
            falls.append(db[i] - db[i + 6:i + 16].mean())
            i += 10
        i += 1
    return float(np.median(falls)) if falls else 0.0


def copy_share(y, sr, lo, hi):
    """dB: how loud the half harmonics are against the harmonics (a clean voice: -15 and less)."""
    f = f0_of(y, sr, lo, hi)
    if f is None:
        return 0.0
    n = 4096
    on = off = 1e-12
    e = np.sqrt((y ** 2).mean())
    for a in range(0, len(y) - n, n // 2):
        w = y[a:a + n] * np.hanning(n)
        if np.sqrt((w ** 2).mean()) < 0.5 * e or f[a:a + n].std() > 4:
            continue
        p = np.abs(np.fft.rfft(w, 4 * n)) ** 2
        hz = f[a + n // 2] / (sr / 4 / n)
        for k in range(1, 7):
            on += p[int(k * hz) - 3:int(k * hz) + 4].max()
            off += p[int((k - .5) * hz) - 3:int((k - .5) * hz) + 4].max()
    return float(10 * np.log10(off / on))
