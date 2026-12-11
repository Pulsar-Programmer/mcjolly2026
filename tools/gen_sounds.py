"""Synthesises the mod's sounds from scratch and encodes them as Ogg Vorbis with ffmpeg.

present_open.ogg: a short paper rustle followed by a soft pop.
jingle.ogg:       a few small bells, like a sleigh-bell shake.
sleigh_hop.ogg:   a runner scrape and a pair of bells.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src/main/resources/assets/christmas/sounds')
RATE = 44100
rng = np.random.default_rng(1225)


def env(n, attack, decay):
    t = np.arange(n) / RATE
    a = np.clip(t / attack, 0, 1) if attack > 0 else np.ones(n)
    return a * np.exp(-t / decay)


def lowpass(x, alpha):
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def present_open():
    n = int(RATE * 0.55)
    out = np.zeros(n)
    # rustle: bursts of filtered noise
    for start in (0.0, 0.05, 0.11, 0.16):
        m = int(RATE * 0.12)
        s = int(RATE * start)
        burst = rng.normal(0, 1, m)
        burst = burst - lowpass(burst, 0.08)  # keep the crisp high end
        out[s:s + m] += burst * env(m, 0.004, 0.035) * 0.35
    # pop: a quick downward pitch sweep
    s = int(RATE * 0.2)
    m = int(RATE * 0.12)
    t = np.arange(m) / RATE
    freq = 520 * np.exp(-t * 18) + 140
    phase = 2 * np.pi * np.cumsum(freq) / RATE
    out[s:s + m] += np.sin(phase) * env(m, 0.002, 0.03) * 0.8
    # sparkle of tiny chimes for the confetti
    for k, f in enumerate((2093, 2637, 3136, 2349)):
        s = int(RATE * (0.24 + 0.04 * k))
        m = n - s
        t = np.arange(m) / RATE
        out[s:] += np.sin(2 * np.pi * f * t) * env(m, 0.002, 0.08) * 0.12
    return out


def bell(f, n):
    t = np.arange(n) / RATE
    # inharmonic partials give the metallic bell colour
    partials = ((1.0, 1.0), (2.76, 0.45), (5.40, 0.25), (8.93, 0.12))
    return sum(a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * (6 + 4 * r)) for r, a in partials)


def jingle():
    n = int(RATE * 0.8)
    out = np.zeros(n)
    hits = [(0.00, 1567), (0.03, 1975), (0.09, 1760), (0.15, 2093), (0.19, 1567), (0.27, 1975), (0.31, 2349)]
    for start, f in hits:
        s = int(RATE * start)
        out[s:] += bell(f * rng.uniform(0.98, 1.02), n - s) * rng.uniform(0.5, 0.8) * 0.3
    # a touch of shaker noise
    shake = rng.normal(0, 1, n)
    shake = shake - lowpass(shake, 0.2)
    out += shake * env(n, 0.005, 0.12) * 0.05
    return out


def sleigh_hop():
    n = int(RATE * 0.48)
    out = np.zeros(n)
    # A brief runner scrape resolves into a springy wooden knock.
    m = int(RATE * .14)
    noise = np.random.default_rng(2512).normal(0, 1, m)
    scrape = lowpass(noise, .22) - lowpass(noise, .025)
    out[:m] += scrape * env(m, .012, .036) * .85
    s = int(RATE * .035)
    t = np.arange(m) / RATE
    sweep = np.cumsum((240 * np.exp(-36 * t) + 75) / RATE)
    out[s:s + m] += np.sin(2 * np.pi * sweep) * env(m, .006, .032) * .48
    for start, frequency, volume in [(0.07, 1270, .33), (0.105, 1610, .19)]:
        s = int(RATE * start)
        out[s:] += bell(frequency, n - s) * volume
    return out


def save(name, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.85
    pcm = (x * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, name + '.wav')
        with wave.open(wav, 'wb') as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '5',
                        os.path.join(OUT, name + '.ogg')], check=True)


if __name__ == '__main__':
    save('present_open', present_open())
    save('jingle', jingle())
    save('sleigh_hop', sleigh_hop())
    print('sounds written')
