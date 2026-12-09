#!/usr/bin/env python3
"""Generate the original Ogg Vorbis SFX of the dining-car TV.

The .ogg files are shipped resources; this script is only needed to regenerate
them. Requires numpy + soundfile (libsndfile with Vorbis support).

All sounds are synthesised from noise and simple oscillators — no external
recording or music is embedded:
  tv_switch_on.ogg       heavy 1970s piano-key power switch + mains hum ramping up
  tv_switch_off.ogg      the same switch released and the hum dying away
  tv_channel_switch.ogg  knurled channel knob ratchet: a burst of static snow
  tv_static.ogg          an endless loop of warm analogue "snow" (no carrier)
Every page is 2 s, so the loop seam is inaudible and OpenAL can stream forever.
"""
from pathlib import Path

import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/snowyrails/sounds'
SR = 44100
PAGE = 2.0
rng = np.random.default_rng(1970_0402)


def norm(x, peak=0.7):
    m = float(np.max(np.abs(x))) or 1.0
    return (x / m) * peak


def loop_pages(seconds):
    """Render whole 2 s pages so the Ogg granule loop is seamless."""
    return int(round(seconds / PAGE)) * PAGE


def band_noise(n, low, high):
    """White noise shaped into a band with a soft second-order slope, pure numpy."""
    spec = np.fft.rfft(rng.standard_normal(n))
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    shape = np.ones_like(freqs)
    shape[freqs < low] = (freqs[freqs < low] / max(low, 1.0)) ** 2
    shape[freqs > high] = (max(high, 1.0) / freqs[freqs > high]) ** 1.5
    out = np.fft.irfft(spec * shape, n)
    return out / (np.max(np.abs(out)) or 1.0)


def crackle(n, density, amp=1.0):
    """Sparse impulses: the snapping of an old tube and dusty switch contacts."""
    out = np.zeros(n)
    hits = rng.random(n) < density
    out[hits] = rng.standard_normal(int(hits.sum())) * amp
    # a short exponential tail turns each hit into a tick rather than a click
    tail = np.exp(-np.arange(int(SR * 0.01)) / (SR * 0.0015))
    return np.convolve(out, tail)[:n]


def mains_hum(n, gain=1.0):
    t = np.arange(n) / SR
    hum = (0.55 * np.sin(2 * np.pi * 50.0 * t)
           + 0.28 * np.sin(2 * np.pi * 100.0 * t + 0.7)
           + 0.12 * np.sin(2 * np.pi * 150.0 * t + 1.9))
    return hum * gain


def fade(x, attack, release):
    n = len(x)
    env = np.ones(n)
    a = int(attack * SR)
    r = int(release * SR)
    if a:
        env[:a] = np.linspace(0.0, 1.0, a)
    if r:
        env[-r:] *= np.linspace(1.0, 0.0, r)
    return x * env


def write(name, x, pages=1):
    x = np.asarray(x, dtype=np.float32)
    blocks = [x[i * int(PAGE * SR):(i + 1) * int(PAGE * SR)] for i in range(pages)]
    out = np.concatenate(blocks)
    sf.write(ROOT / name, out, SR, format='OGG', subtype='VORBIS')


# ---------------------------------------------------------------- power switch
def switch(kind):
    n = int(SR * 0.55)
    t = np.arange(n) / SR
    thunk = np.sin(2 * np.pi * (70.0 if kind == 'on' else 62.0) * t) * np.exp(-t / 0.045)
    thunk += 0.5 * np.sin(2 * np.pi * 180.0 * t) * np.exp(-t / 0.012)
    clack = crackle(n, 0.0016, 1.4)
    x = 0.7 * thunk + 0.5 * clack
    if kind == 'on':
        ramp = np.clip((t - 0.16) / 0.30, 0.0, 1.0)
        x += 0.16 * mains_hum(n) * ramp
        x += 0.05 * band_noise(n, 900.0, 6000.0) * ramp
    else:
        decay = np.clip(1.0 - (t - 0.05) / 0.42, 0.0, 1.0)
        x += 0.16 * mains_hum(n) * decay * decay
    # one soft breath of snow while the tube settles
    x += 0.05 * band_noise(n, 1200.0, 7000.0) * np.exp(-t / 0.18)
    return norm(fade(x, 0.002, 0.06), 0.62 if kind == 'on' else 0.55)


write('tv_switch_on.ogg', switch('on'))
write('tv_switch_off.ogg', switch('off'))

# ------------------------------------------------------------- channel switch
n = int(SR * 0.60)
t = np.arange(n) / SR
x = 0.55 * crackle(n, 0.0030, 1.8)
x += 0.30 * band_noise(n, 1500.0, 9000.0) * np.exp(-((t - 0.16) / 0.16) ** 2)
x += 0.18 * np.sin(2 * np.pi * 1200.0 * t) * np.exp(-t / 0.03)  # detent click
x += 0.22 * mains_hum(n) * np.exp(-t / 0.25)
write('tv_channel_switch.ogg', norm(fade(x, 0.002, 0.12), 0.6))

# ------------------------------------------------------------------- TV snow
# Four pages: slow amplitude breathing plus sparse crackle, so it never exactly
# repeats within the 2 s page and the seam stays masked by the noise floor.
pages = 2
n = int(SR * PAGE * pages)
x = band_noise(n, 400.0, 9500.0) * 1.0
x += 0.18 * band_noise(n, 80.0, 500.0)          # warm low rumble of the tube
x += 0.25 * band_noise(n, 3000.0, 12000.0)      # hiss on top
t = np.arange(n) / SR
x *= 0.55 + 0.25 * np.sin(2 * np.pi * 0.17 * t) + 0.10 * np.sin(2 * np.pi * 0.43 * t + 1.1)
x += 0.8 * crackle(n, 0.00035, 1.0)
x += 0.05 * mains_hum(n)
# keep the very first and last sample identical to avoid a click at the seam
x = np.concatenate([x, x[:1]])
write('tv_static.ogg', norm(x[:-1], 0.34), pages=pages)

print('tv sounds written to', ROOT)
