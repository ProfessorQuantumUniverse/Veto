"""Score for the launch film: python music.py out.wav

Everything is synthesised here, so there are no samples and no licences to look after.
96 bpm, D major. The cue times match film.js.
"""
import sys
import wave
import numpy as np

SR, LEN, BEAT = 48000, 42.5, 0.625
BAR = BEAT * 4
N = int(SR * LEN)
rng = np.random.default_rng(7)
dry, wet = np.zeros((N, 2)), np.zeros((N, 2))


def hz(m):
    return 440 * 2 ** ((m - 69) / 12)


def add(sig, at, gain=1.0, pan=0.0, send=0.3):
    i = int(at * SR)
    if i >= N:
        return
    sig = sig[: N - i]
    st = np.stack([sig * np.cos((pan + 1) * np.pi / 4), sig * np.sin((pan + 1) * np.pi / 4)], 1) * gain * 1.41
    dry[i:i + len(sig)] += st
    wet[i:i + len(sig)] += st * send


def t_(d):
    return np.arange(int(SR * d)) / SR


def lowpass(x, cut):
    f = np.fft.rfft(x)
    w = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(f / np.sqrt(1 + (w / cut) ** 6), len(x))


def pad(m, d, cut):
    t = t_(d + 1.2)
    x = sum(2 * ((t * hz(m) * (1 + c) + rng.random()) % 1) - 1 for c in (-.004, -.0015, .002, .0045)) / 4
    env = np.minimum(1, t / .7) * np.minimum(1, np.maximum(0, (d + 1.2 - t) / 1.2))
    return lowpass(x, cut) * env


def mallet(m, d=1.1):
    t, f = t_(d), hz(m)
    return (np.sin(2 * np.pi * f * t) * np.exp(-t * 4.2) + .35 * np.sin(2 * np.pi * f * 3.93 * t) * np.exp(-t * 17)
            + .12 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-t * 45)) * np.minimum(1, t / .002)


def bass(m, d):
    t, f = t_(d), hz(m)
    return np.tanh(1.5 * np.sin(2 * np.pi * f * t) + .25 * np.sin(4 * np.pi * f * t)) * np.minimum(1, t / .012) * np.minimum(1, np.maximum(0, (d - t) / .08)) * np.exp(-t * .9)


def kick():
    t = t_(.4)
    return np.sin(2 * np.pi * (46 * t + 5.2 * (1 - np.exp(-t * 26)))) * np.exp(-t * 9)


def hat(d=.05):
    x = rng.standard_normal(int(SR * d * 4))
    return (x - lowpass(x, 7000)) * np.exp(-t_(d * 4)[: len(x)] / d * 1.6)


def wood(f, d=.09):
    """A block touching down."""
    t = t_(d)
    return (np.sin(2 * np.pi * f * t) + .5 * np.sin(2 * np.pi * f * 2.42 * t)) * np.exp(-t * 62) + .15 * rng.standard_normal(len(t)) * np.exp(-t * 400)


def knock(f=92, d=.7):
    """A veto: one hard, dry knock."""
    t = t_(d)
    return np.tanh(2.2 * np.sin(2 * np.pi * (f * t + 1.6 * (1 - np.exp(-t * 45)))) * np.exp(-t * 11)) + .4 * lowpass(rng.standard_normal(len(t)), 2600) * np.exp(-t * 70)


def sweep(d, up=True):
    t = t_(d)
    x = lowpass(rng.standard_normal(len(t)), 1700)
    e = np.sin(np.pi * np.clip(t / d, 0, 1) ** (1.8 if up else .6)) ** 2
    return x * e


# ---- harmony, one chord per bar
D, Bm, G, A = [50, 57, 62, 66, 69, 76], [47, 54, 62, 66, 69, 73], [43, 55, 59, 62, 66, 69], [45, 57, 59, 64, 69, 71]
CHORDS = [D, G, Bm, A, G, D, Bm, G, D, G, Bm, G, A, G, D, D, D]
for b, c in enumerate(CHORDS):
    at = b * BAR
    d = BAR if b < 16 else LEN - at
    lone = b in (6, 7)                                    # vetoes: the harmony thins out
    level = .05 if b == 0 else .062
    for k, m in enumerate(c[1:]):
        if lone and k > 2:
            continue
        add(pad(m, d, 900 + 90 * b if b < 14 else 2600), at, level, (-.6, .5, -.3, .7, 0)[k], .55)
    if b >= 2 and b != 16:
        r = c[0] - 12 if c[0] > 46 else c[0]
        for beat, l in ((0, 1.4), (1.5, .8), (2.5, 1.2)):
            if b == 5 and beat < 1:
                continue
            add(bass(r, l * BEAT), at + beat * BEAT, .23, 0, .05)

# ---- mallets: sparse at first, eighth notes once the engines are at work
for b, c in enumerate(CHORDS[:16]):
    up = [c[1] + 12, c[2] + 12, c[3] + 12, c[4] + 12, c[5] + 12]
    if b == 0:
        steps = [(2, 0), (5, 2)]
    elif b == 1:
        steps = [(0, 0), (3, 2), (4, 3), (6, 4)]
    elif b in (5, 6, 7):
        steps = [(3, 3), (6, 2)]
    else:
        steps = list(enumerate((0, 2, 4, 1, 3, 2, 4, 3)))
    for s, n in steps:
        add(mallet(up[n]), b * BAR + s * BEAT / 2, .10 + .025 * (s % 4 == 0), (-.45, .35, -.15, .5)[s % 4], .45)
    if b >= 9 and b not in (12,):
        for s, n in ((1, 4), (4, 3), (7, 4)):
            add(mallet(up[n] + 12, .7), b * BAR + s * BEAT / 2 + BEAT / 4, .032, .6 if s % 2 else -.6, .7)

# ---- pulse
for b in range(3, 15):
    if b in (5, 6, 7):
        continue
    for beat in (0, 2):
        add(kick(), b * BAR + beat * BEAT, .42, 0, .03)
    for s in range(8):
        if s % 2:
            add(hat(), b * BAR + s * BEAT / 2, .035, .25, .15)

# ---- what you see
add(wood(210, .2), .55, .32, .4, .4)                       # the file lands
add(wood(900), 3.0, .2, .3, .4)                            # one engine arrives
for i in range(72):                                        # seventy more
    u = i / 71
    add(wood(620 + 620 * u), 4.05 + 1.15 * u ** .8, .075, np.sin(i * .9) * .7, .4)
for at in (6.3, 11.1, 19.3, 22.8, 28.0, 33.0):             # the ring rebuilds itself
    add(sweep(1.5), at, .10, 0, .5)
for m in (74, 78, 81):                                     # no vetoes: a soft close
    add(mallet(m, 1.8), 12.9, .09, 0, .7)
add(knock(), 15.0, .6, .25, .22)                           # one veto
for i in range(41):                                        # and forty-one
    add(knock(80 + (i * 17) % 60, .35), 17.5 + i / 41 * .42, .15, np.sin(i * 2.3) * .8, .18)
add(knock(58, 1.2), 17.5, .55, 0, .3)
for i in range(36):                                        # the report lights up
    add(wood(780 + 14 * i, .06), 20.4 + i * .072, .035, -.6 + i / 30, .4)
for i in range(3):                                         # links, files, apps
    add(wood(420 + 90 * i, .12), (23.8, 24.4, 25.0)[i], .16, -.4, .4)
for i in range(48):                                        # straight to VirusTotal
    add(wood(520 + 9 * i, .05), 29.3 + i / 48 * 3.4, .035, -.9 + i / 26, .35)
for i in range(72):                                        # the ring closes
    u = i / 71
    add(wood(560 + 760 * u), 34.0 + 2.2 * u, .06, np.sin(u * 6.28) * .8, .4)
for k, m in enumerate((62, 69, 74, 78, 81, 86)):           # home
    add(mallet(m, 3.5), 36.25 + k * .045, .13, (-.5, .4, -.2, .6, 0, .2)[k], .8)
add(kick(), 36.25, .5, 0, .3)
add(bass(38, 3.2), 36.25, .26, 0, .2)

# ---- one room for everything
ir_t = t_(2.6)
ir = np.stack([lowpass(rng.standard_normal(len(ir_t)), 5200) * np.exp(-ir_t * 2.7) for _ in range(2)], 1)
ir *= np.minimum(1, ir_t / .012)[:, None]
ir /= np.sqrt((ir ** 2).sum(0))
size = 1 << int(np.ceil(np.log2(N + len(ir))))
rev = np.fft.irfft(np.fft.rfft(wet, size, axis=0) * np.fft.rfft(ir, size, axis=0), size, axis=0)[:N]
mix = dry + rev * .8
t = np.arange(N) / SR
mix *= (np.minimum(1, t / .05) * np.clip((LEN - t) / 2.6, 0, 1) ** 1.3)[:, None]
# Half a beat of held breath before the verdict.
mix *= (1 - .8 * np.exp(-((t - 12.55) / .13) ** 2))[:, None]
mix = np.tanh(mix / np.abs(mix).max() * 1.5) * .8
with wave.open(sys.argv[1], "wb") as f:
    f.setnchannels(2); f.setsampwidth(2); f.setframerate(SR)
    f.writeframes((mix * 32767).astype("<i2").tobytes())
