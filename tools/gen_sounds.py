"""Synthesises effects, mixes a CC0 Santa recording and encodes them as Ogg Vorbis with ffmpeg.

present_open.ogg: a short paper rustle followed by a soft pop.
jingle.ogg:       a few small bells, like a sleigh-bell shake.
sleigh_hop.ogg:   a runner scrape and a pair of bells.
"""
import math
import os
import subprocess
import tempfile
import wave

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src/main/resources/assets/xmasjolly26/sounds')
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


def krampus_chain():
    # Pairs of steel links scraping and catching, accelerating into the throw.
    noise = np.random.default_rng(1066)
    out = np.zeros(RATE)
    for start in (0, .21, .39, .54, .67, .77, .85, .91):
        for delay in (0, .026):
            offset = int(RATE * (start + delay))
            n = len(out) - offset
            t = np.arange(n) / RATE
            scrape = noise.normal(0, 1, n)
            out[offset:] += (scrape - lowpass(scrape, .21)) * env(n, .002, .026) * .16
            for f in (718, 1287, 2403, 3670):
                out[offset:] += .16 * np.sin(math.tau * f * noise.uniform(.95, 1.05) * t) * env(n, .001, .053)
    return out * np.clip(np.arange(len(out))[::-1] / 600, 0, 1)


def krampus_toll():
    # Detuned pairs beat slowly against each other under a sharp bronze strike.
    n = int(RATE * 2.7)
    t = np.arange(n) / RATE
    out = np.zeros(n)
    for f, volume, decay in [(110, .32, .9), (220, .52, .72), (263, .29, .61), (331, .2, .55),
                             (440, .19, .48), (609, .16, .28), (892, .12, .2), (1375, .07, .15)]:
        out += volume * (np.sin(math.tau * f * t) + .6 * np.sin(math.tau * (f + 1.1) * t)) * env(n, .003, decay)
    strike = np.random.default_rng(12).normal(0, 1, n)
    out += lowpass(strike, .34) * env(n, .001, .028)
    return out * np.clip((2.7 - t) * 5, 0, 1)


def krampus_fall():
    # A sleigh-bell answer to the low toll, resolving from A minor to C major.
    out = krampus_toll() * .65
    for start, f in [(.14, 440), (.31, 523.25), (.48, 659.25), (.65, 784), (.98, 1046.5)]:
        offset = int(RATE * start)
        t = np.arange(len(out) - offset) / RATE
        out[offset:] += .44 * bell(f, len(t)) + .25 * np.sin(math.tau * f * t) * env(len(t), .015, .34)
    return out


def santa_laugh():
    """Bollenator, SantaClaus_HoHoHo.wav (CC0), 8.545–10.110 s of take two.
    https://freesound.org/people/Bollenator/sounds/325180/
    """
    # A little slower and lower, softening the first loud 'ho' to match the other two.
    source = os.path.join(ROOT, 'tools/audio/santa.flac')
    filters = ('asetrate=43200,aresample=44100,highpass=f=65,lowpass=f=8200,'
               'acompressor=threshold=0.08:ratio=3:attack=6:release=95,'
               'afade=t=in:d=0.02,afade=t=out:st=1.59:d=0.13')
    pcm = subprocess.check_output(['ffmpeg', '-loglevel', 'error', '-i', source, '-af', filters,
                                   '-ac', '1', '-ar', str(RATE), '-f', 'f32le', '-'])
    return np.frombuffer(pcm, dtype='<f4')


def save(name, x):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.85
    pcm = (x * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    encoders = subprocess.check_output(['ffmpeg', '-hide_banner', '-encoders'], text=True)
    if 'libvorbis' not in encoders:
        # Some ffmpeg packages ship without a mono Vorbis encoder.
        import soundfile
        soundfile.write(os.path.join(OUT, name + '.ogg'), pcm, RATE, subtype='VORBIS')
        return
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
    save('santa_laugh', santa_laugh())
    save('krampus_chain', krampus_chain())
    save('krampus_toll', krampus_toll())
    save('krampus_fall', krampus_fall())
    print('sounds written')
