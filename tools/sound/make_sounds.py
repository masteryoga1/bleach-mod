"""Makes the mod's own sounds out of plain mathematics, so they can be rebuilt and reviewed as code.

Nothing here is recorded or sampled: each sound is oscillators, shaped noise and an echo, written out below.
Run from the repository root:

    python3 tools/sound/make_sounds.py            # make every sound again (needs numpy and ffmpeg)
    python3 tools/sound/make_sounds.py cero_fire  # only those whose name holds this
    python3 tools/sound/make_sounds.py --check    # fail if sounds.json and the files do not match (needs neither)

The check does not compare the sounds themselves, as two builds of the encoder do not write the same bytes: it looks
that every sound of ours that sounds.json names is there, one channel wide (the game plays only those from a place in
the world), and that no file is left that nothing names. A sound that is replaced by a recorded one is dropped from
SOUNDS below.
"""
import json
import subprocess
import sys
import zlib
from pathlib import Path

ASSETS = Path("src/main/resources/assets/bleach")
RATE = 44100


# ---- The check, which uses only the standard library ----

def named():
    """Every file of ours that sounds.json names, as a path under sounds/ without its ending."""
    names = set()
    for event in json.loads((ASSETS / "sounds.json").read_text(encoding="utf-8")).values():
        for sound in event["sounds"]:
            sound = {"name": sound} if isinstance(sound, str) else sound
            if sound.get("type", "file") == "file" and sound["name"].startswith("bleach:"):
                names.add(sound["name"].removeprefix("bleach:"))
    return names


def check():
    names = named()
    files = {path.relative_to(ASSETS / "sounds").with_suffix("").as_posix(): path
             for path in (ASSETS / "sounds").rglob("*") if path.is_file()}
    wrong = ["sounds.json names %s, which is not there" % name for name in sorted(names - files.keys())]
    wrong += ["nothing names %s" % name for name in sorted(files.keys() - names)]
    for name, path in sorted(files.items()):
        head = path.read_bytes()[:64]
        # An Ogg page holding a Vorbis identification header: its channel count is the byte after the version.
        at = head.find(b"\x01vorbis")
        if path.suffix != ".ogg" or not head.startswith(b"OggS") or at < 0:
            wrong.append("%s is not an Ogg Vorbis file" % path)
        elif head[at + 11] != 1:
            wrong.append("%s has %d channels, so it would be heard everywhere alike" % (path, head[at + 11]))
    for line in wrong:
        print(line)
    print("%d sounds of our own, %d wrong" % (len(files), len(wrong)))
    return 1 if wrong else 0


if "--check" in sys.argv:
    sys.exit(check())

import numpy as np  # noqa: E402  (only the making needs it)


# ---- What sounds are made of ----

class Bench:
    """One sound being made: its length, and its own row of chance numbers, so that it comes out the same each time."""

    def __init__(self, name, variant):
        self.chance = np.random.default_rng(zlib.crc32(("%s/%d" % (name, variant)).encode()))
        self.variant = variant

    def about(self, value, share=0.06):
        """The value, a little up or down, so that no two variants are the same."""
        return value * (1.0 + self.chance.uniform(-share, share))

    def noise(self, seconds):
        return self.chance.standard_normal(int(seconds * RATE))


def times(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def line(seconds, *points, curve=1.0):
    """A value over time through (second, value) points. A curve over 1 leaves each point slower than it arrives."""
    t = times(seconds)
    at = np.array([p[0] for p in points], dtype=float)
    value = np.array([p[1] for p in points], dtype=float)
    if curve == 1.0:
        return np.interp(t, at, value)
    out = np.full(len(t), value[-1])
    for i in range(len(points) - 1):
        inside = (t >= at[i]) & (t < at[i + 1])
        share = ((t[inside] - at[i]) / max(1e-9, at[i + 1] - at[i])) ** curve
        out[inside] = value[i] + (value[i + 1] - value[i]) * share
    out[t < at[0]] = value[0]
    return out


def glide(seconds, *points):
    """As line, but even to the ear: a pitch goes through its points in octaves, not in hertz."""
    return np.exp(line(seconds, *((at, np.log(value)) for at, value in points)))


def fall(seconds, half, rise=0.002):
    """Loudness that is there at once, after a click-free rise, and halves every so many seconds."""
    t = times(seconds)
    return np.minimum(1.0, t / max(rise, 1e-5)) * 0.5 ** (t / half)


def sine(pitch, phase=0.0):
    return np.sin(2.0 * np.pi * np.cumsum(pitch) / RATE + phase)


def saw(pitch, bright=1.0, most=40):
    """A saw wave of a pitch over time, made of sines below hearing's end so nothing folds back. Duller under 1."""
    phase = 2.0 * np.pi * np.cumsum(pitch) / RATE
    out = np.zeros(len(pitch))
    for n in range(1, most + 1):
        if n * pitch.min() > 16000.0:
            break
        out += np.where(n * pitch < 16000.0, np.sin(n * phase), 0.0) * bright ** (n - 1) / n
    return out * 0.6


def choir(pitch, detune=(-0.007, 0.0, 0.006), **how):
    """A few saws just out of tune with each other, which is what makes a tone wide."""
    return sum(saw(pitch * (1.0 + off), **how) for off in detune) / len(detune)


WINDOW = 1024
HOP = WINDOW // 4


def shaped(sound, loud):
    """
    The sound with each of its pitches made as loud as loud(second, hertz) says, both given as grids: a filter that can
    move and have any shape.
    """
    padded = np.concatenate([np.zeros(WINDOW), sound, np.zeros(WINDOW)])
    window = np.hanning(WINDOW + 1)[:-1]
    starts = np.arange(0, len(padded) - WINDOW, HOP)
    frames = np.fft.rfft(padded[starts[:, None] + np.arange(WINDOW)] * window, axis=1)
    second = np.maximum(0.0, (starts - WINDOW / 2) / RATE)[:, None]
    hertz = np.fft.rfftfreq(WINDOW, 1.0 / RATE)[None, :]
    frames = np.fft.irfft(frames * loud(second, np.maximum(hertz, 1.0)), WINDOW, axis=1) * window
    out = np.zeros(len(padded))
    for start, frame in zip(starts, frames):
        out[start:start + WINDOW] += frame
    return out[WINDOW:WINDOW + len(sound)] / 1.5


def band(sound, middle, octaves=1.0):
    """Only what lies about this pitch, so many octaves to either side. The pitch may be (second, hertz) points."""
    at, value = zip(*middle) if isinstance(middle, (list, tuple)) else ((0.0,), (middle,))
    logs = np.log2(np.array(value, dtype=float))
    return shaped(sound, lambda t, f: np.exp(-0.5 * ((np.log2(f) - np.interp(t, at, logs)) / octaves) ** 2))


def under(sound, hertz, steep=2.0):
    """Only what lies under this pitch, which may be (second, hertz) points."""
    at, value = zip(*hertz) if isinstance(hertz, (list, tuple)) else ((0.0,), (hertz,))
    return shaped(sound, lambda t, f: 1.0 / (1.0 + (f / np.interp(t, at, value)) ** (2.0 * steep)))


def over(sound, hertz, steep=2.0):
    at, value = zip(*hertz) if isinstance(hertz, (list, tuple)) else ((0.0,), (hertz,))
    return shaped(sound, lambda t, f: 1.0 / (1.0 + (np.interp(t, at, value) / f) ** (2.0 * steep)))


def warm(sound, much=2.0):
    """Driven hard, as a loud thing is: the peaks are pressed flat and it grows rough and full."""
    return np.tanh(sound * much) / np.tanh(much)


def mix(seconds, *layers):
    """Layers laid over each other, each (loudness, sound) or (loudness, sound, second it starts at)."""
    out = np.zeros(int(seconds * RATE))
    for layer in layers:
        loud, sound = layer[0], layer[1].copy()
        # A layer cut off short of silence would click.
        end = min(len(sound), RATE // 100)
        sound[-end:] *= np.linspace(1.0, 0.0, end)
        start = int(layer[2] * RATE) if len(layer) > 2 else 0
        end = min(len(out), start + len(sound))
        out[start:end] += loud * sound[:end - start]
    return out


def even(sound):
    """At full loudness, so that layers can be weighed against each other by their numbers alone."""
    return sound / max(1e-9, np.abs(sound).max())


def echoed(bench, sound, seconds=1.2, wet=0.3, dark=3500.0, before=0.012):
    """In a great open space: a tail of scattered echoes that dies away, its high end first."""
    length = int(seconds * RATE)
    tail = bench.noise(seconds) * 0.5 ** (times(seconds) / (seconds / 6.0))
    tail = under(tail, [(0.0, dark), (seconds, dark / 5.0)], 1.0)
    tail = np.concatenate([np.zeros(int(before * RATE)), tail])[:length]
    size = 1
    while size < len(sound) + length:
        size *= 2
    whole = np.fft.irfft(np.fft.rfft(sound, size) * np.fft.rfft(tail, size), size)[:len(sound) + length]
    dry = np.concatenate([sound, np.zeros(length)])
    return dry + whole * wet * np.abs(sound).max() / max(1e-9, np.abs(whole).max())


def thump(bench, seconds=0.5, high=150.0, low=42.0, half=0.09):
    """A blow felt in the chest: a tone that drops from high to low as it dies."""
    return sine(glide(seconds, (0.0, high), (0.07, low * 1.4), (seconds, low))) * fall(seconds, half)


def crack(bench, seconds=0.12, middle=2500.0, half=0.012):
    """The snap at the front of a blow."""
    return even(band(bench.noise(seconds), middle, 1.4)) * fall(seconds, half, 0.0005)


def ring(bench, seconds, pitch, half=0.35, parts=(1.0, 2.76, 5.4, 8.93, 13.34), bright=0.62):
    """Struck steel: tones that do not agree, the high ones dying first."""
    out = np.zeros(int(seconds * RATE))
    t = times(seconds)
    for i, part in enumerate(parts):
        hertz = pitch * part * bench.about(1.0, 0.004)
        if hertz > 15000.0:
            break
        beat = 1.0 + 0.35 * np.sin(2.0 * np.pi * bench.chance.uniform(3.0, 9.0) * t + bench.chance.uniform(0.0, 6.0))
        out += np.sin(2.0 * np.pi * hertz * t) * beat * bright ** i * 0.5 ** (t / (half / (1.0 + 0.6 * i)))
    return even(out * np.minimum(1.0, t / 0.001))


def glass(bench, seconds, low, high, count, half=0.12, crowd=1.0):
    """A handful of small clear chimes, scattered, the most of them early when crowd is over 1."""
    out = np.zeros(int(seconds * RATE))
    for _ in range(count):
        pitch = np.exp(bench.chance.uniform(np.log(low), np.log(high)))
        long = min(seconds, half * 7.0)
        chime = ring(bench, long, pitch, half, (1.0, 2.0, 3.01, 4.17), 0.4)
        start = int(bench.chance.uniform() ** crowd * max(0.0, seconds - long * 0.6) * RATE)
        end = min(len(out), start + len(chime))
        out[start:end] += chime[:end - start] * bench.chance.uniform(0.3, 1.0)
    return even(out)


def crackle(bench, seconds, rate, half=0.004, middle=3800.0):
    """Sparks: so many tiny snaps a second, at chance."""
    hits = (bench.chance.random(int(seconds * RATE)) < rate / RATE) * bench.chance.uniform(0.2, 1.0, int(seconds * RATE))
    snap = bench.noise(half * 10.0) * 0.5 ** (times(half * 10.0) / half)
    return even(band(np.convolve(hits, snap)[:int(seconds * RATE)], middle, 1.0) + 1e-9)


def flutter(seconds, *points, deep=0.5):
    """A shake of the loudness, this many times a second."""
    return 1.0 - deep * (0.5 + 0.5 * sine(line(seconds, *points)))


# ---- The zanpakutō ----

def shikai_release(b):
    """The blade sings as it is drawn out into its true shape, and its reiatsu breaks loose."""
    s = 2.1
    pitch = b.about(196.0, 0.03)
    whoosh = band(b.noise(s), [(0.0, 380.0), (0.27, 3600.0), (1.3, 500.0)], 0.8)
    whoosh = even(whoosh) * line(s, (0.0, 0.0), (0.26, 1.0), (0.45, 0.5), (s, 0.0), curve=1.6)
    chord = sum(choir(np.full(int(1.7 * RATE), pitch * part), bright=0.75) for part in (1.0, 1.5, 2.0))
    chord = even(under(chord, [(0.0, 4200.0), (1.6, 500.0)])) * fall(1.7, 0.33, 0.03)
    return echoed(b, mix(s, (0.5, ring(b, 1.9, b.about(1180.0), 0.42)), (0.6, whoosh),
                         (0.9, thump(b, 0.8, 170.0, 44.0, 0.13), 0.27), (0.45, crack(b, 0.1, 2200.0), 0.27),
                         (0.42, chord, 0.27), (0.16, glass(b, 1.3, 2400.0, 6200.0, 14, crowd=1.6), 0.32)), 1.4, 0.32)


def bankai_release(b):
    """The world holds its breath, and then the whole of a captain's reiatsu comes down at once."""
    s, hit = 3.3, 0.26
    root = b.about(55.0, 0.02)
    breath = even(band(b.noise(hit), [(0.0, 200.0), (hit, 2600.0)], 0.9)) * line(hit, (0.0, 0.0), (hit, 1.0), curve=2.4)
    rise = even(sine(glide(hit, (0.0, root), (hit, root * 3.0)))) * line(hit, (0.0, 0.0), (hit, 0.8), curve=2.0)
    roar = warm(even(under(b.noise(2.8), [(0.0, 2600.0), (0.5, 800.0), (2.8, 150.0)], 1.3)), 2.2)
    roar *= fall(2.8, 0.5) * flutter(2.8, (0.0, 23.0), (2.8, 7.0), deep=0.35)
    chord = sum(choir(np.full(int(3.0 * RATE), root * part), bright=0.86) for part in (1.0, 1.5, 2.0, 3.0))
    chord = warm(even(under(chord, [(0.0, 2400.0), (0.6, 900.0), (3.0, 180.0)])), 1.8) * fall(3.0, 0.75, 0.01)
    return echoed(b, mix(s, (0.5, breath), (0.35, rise), (1.0, thump(b, 1.6, 135.0, 31.0, 0.34), hit),
                         (0.7, crack(b, 0.2, 1500.0, 0.02), hit), (0.55, roar, hit), (0.6, chord, hit),
                         (0.22, ring(b, 2.6, b.about(415.0), 0.9, bright=0.5), hit + 0.02)), 2.2, 0.42, 2600.0)


def zanpakuto_seal(b):
    """The reiatsu drawn back in, and the guard met by the sheath: ka-chin."""
    s = 0.95
    back = even(band(b.noise(0.5), [(0.0, 2600.0), (0.5, 420.0)], 0.7)) * line(0.5, (0.0, 0.0), (0.3, 1.0), (0.5, 0.0))
    return echoed(b, mix(s, (0.45, back), (0.35, crack(b, 0.05, 3000.0, 0.005), 0.42),
                         (0.5, ring(b, 0.45, b.about(2350.0), 0.09), 0.5), (0.45, crack(b, 0.05, 1800.0, 0.006), 0.5),
                         (0.4, thump(b, 0.2, 260.0, 110.0, 0.03), 0.5)), 0.6, 0.14)


def zanpakuto_whisper(b):
    """A voice from inside the blade, too far down to be words."""
    s = 1.9
    beats = np.zeros(int(s * RATE))
    at = 0.1
    while at < s - 0.35:
        long = b.chance.uniform(0.12, 0.26)
        start = int(at * RATE)
        beats[start:start + int(long * RATE)] += np.sin(np.pi * np.linspace(0.0, 1.0, int(long * RATE))) ** 1.5
        at += long * b.chance.uniform(0.8, 1.4)
    ways = [(t, b.chance.uniform(480.0, 900.0), b.chance.uniform(1100.0, 2200.0)) for t in np.arange(0.0, s, 0.17)]
    throat = band(b.noise(s), [(t, low) for t, low, _ in ways], 0.18)
    mouth = band(b.noise(s), [(t, high) for t, _, high in ways], 0.16)
    air = over(b.noise(s), 4200.0)
    voice = (even(throat) + 0.7 * even(mouth) + 0.16 * even(air)) * beats
    hum = even(ring(b, s, b.about(233.0), 0.9, (1.0, 2.01, 3.0), 0.5)) * line(s, (0.0, 0.0), (0.4, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.8, even(voice)), (0.2, hum)), 1.6, 0.5, 2400.0)


def jinzen(b):
    """A drop falling into still water, and the quiet after it."""
    s = 3.2
    drop = sine(glide(0.22, (0.0, 640.0), (0.05, 980.0), (0.22, 1650.0))) * fall(0.22, 0.035)
    drone = sum(sine(np.full(int(s * RATE), b.about(hertz, 0.003))) * loud
                for hertz, loud in ((98.0, 1.0), (147.0, 0.7), (196.4, 0.5), (293.0, 0.25)))
    drone = even(drone) * line(s, (0.0, 0.0), (1.1, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.55, drop, 0.05), (0.3, drop * 0.6, 0.55), (0.5, drone)), 2.0, 0.55, 3000.0)


# ---- Getsuga Tenshō ----

def getsuga_gather(b):
    """Reiatsu running up the blade, faster and faster: as long as a whole gather takes."""
    s = 1.6
    pitch = glide(s, (0.0, b.about(68.0)), (s, b.about(215.0)))
    hum = warm(choir(pitch, bright=0.85) * 1.5, 2.0) * flutter(s, (0.0, 9.0), (s, 27.0), deep=0.55)
    hum = under(hum, [(0.0, 500.0), (s, 2600.0)])
    air = even(band(b.noise(s), [(0.0, 350.0), (s, 2800.0)], 0.6)) * flutter(s, (0.0, 9.0), (s, 27.0), deep=0.6)
    sparks = crackle(b, s, 70.0) * line(s, (0.0, 0.1), (s, 1.0), curve=1.8)
    swell = line(s, (0.0, 0.0), (0.12, 0.35), (1.42, 1.0), (s, 0.0))
    return mix(s, (0.7, even(hum) * swell), (0.5, air * swell), (0.25, sparks * swell))


def getsuga_fire(b):
    """The swing cuts the air, and the crescent tears away down the field."""
    s = 1.7
    swish = even(band(b.noise(0.4), [(0.0, 1800.0), (0.05, 6200.0), (0.4, 900.0)], 0.7)) * fall(0.4, 0.06, 0.012)
    tear = warm(even(band(b.noise(1.5), [(0.0, 1900.0), (0.25, 900.0), (1.5, 230.0)], 0.9)), 2.6)
    tear *= fall(1.5, 0.27, 0.02) * flutter(1.5, (0.0, 41.0), (1.5, 15.0), deep=0.5)
    edge = choir(glide(1.3, (0.0, b.about(430.0)), (0.12, 185.0), (1.3, 58.0)), bright=0.9)
    edge = warm(even(under(edge, [(0.0, 5200.0), (1.3, 420.0)])), 2.4) * fall(1.3, 0.2, 0.006)
    return echoed(b, mix(s, (0.6, swish), (0.75, tear, 0.03), (0.6, edge, 0.03),
                         (0.95, thump(b, 0.8, 165.0, 40.0, 0.14), 0.03), (0.4, crack(b, 0.1, 3000.0), 0.03)), 1.3, 0.3)


# ---- Steps ----

def flash_step(b):
    """Shunpo: gone between two blinks. A breath in, a tap, a breath out."""
    s = 0.5
    away = even(band(b.noise(0.1), [(0.0, 900.0), (0.1, 5600.0)], 0.6)) * line(0.1, (0.0, 0.0), (0.09, 1.0), (0.1, 0.0), curve=1.7)
    out = even(band(b.noise(0.36), [(0.0, 4200.0), (0.36, 1100.0)], 0.8)) * fall(0.36, 0.045, 0.004)
    return echoed(b, mix(s, (0.6, away), (0.75, thump(b, 0.2, b.about(280.0), 88.0, 0.028), 0.1), (0.55, out, 0.1),
                         (0.16, ring(b, 0.3, b.about(2900.0), 0.05), 0.1)), 0.5, 0.14)


def sonido(b):
    """Sonído: a burst of static as the body blurs, and the boom that it leaves behind."""
    s = 0.7
    static = np.sign(sine(np.full(int(0.2 * RATE), b.about(126.0)))) * (0.5 + 0.5 * b.chance.random(int(0.2 * RATE)))
    static = warm(even(over(static + 0.8 * b.noise(0.2) * 0.5, 700.0, 1.0)), 2.0)
    static *= line(0.2, (0.0, 0.2), (0.03, 1.0), (0.13, 0.9), (0.2, 0.0)) * (np.sin(2 * np.pi * 62.0 * times(0.2)) > -0.35)
    boom = warm(even(under(b.noise(0.55), [(0.0, 900.0), (0.55, 120.0)])), 1.6) * fall(0.55, 0.08)
    return echoed(b, mix(s, (0.5, static), (1.0, thump(b, 0.5, b.about(190.0), 46.0, 0.1), 0.12), (0.55, boom, 0.12),
                         (0.3, crack(b, 0.08, 1700.0), 0.12)), 0.8, 0.22, 2200.0)


def hirenkyaku(b):
    """Hirenkyaku: sliding on a stream of reishi, as a wet finger on glass."""
    s = 0.8
    pitch = glide(s, (0.0, b.about(620.0)), (0.12, 1850.0), (s, 1320.0))
    slide = (sine(pitch) + 0.45 * sine(pitch * 2.005) + 0.2 * sine(pitch * 3.01)) * flutter(s, (0.0, 31.0), (s, 12.0), deep=0.4)
    air = even(band(b.noise(s), [(0.0, 1500.0), (0.12, 6400.0), (s, 2600.0)], 0.6))
    shape = line(s, (0.0, 0.0), (0.07, 1.0), (0.25, 0.45), (s, 0.0))
    return echoed(b, mix(s, (0.4, even(slide) * shape), (0.6, air * shape),
                         (0.2, glass(b, 0.6, 2600.0, 5200.0, 5, 0.07), 0.08)), 0.9, 0.28, 6000.0)


# ---- Cero ----

def cero_charge(b):
    """Light sucked in to a point, whining as it packs together, with a hum too low to hold still in."""
    s = 2.4
    pitch = glide(s, (0.0, b.about(150.0)), (1.5, b.about(860.0)), (s, 1050.0))
    whine = sine(pitch * (1.0 + 0.018 * sine(line(s, (0.0, 9.0), (s, 31.0))))) + 0.5 * sine(pitch * 1.503) + 0.3 * sine(pitch * 2.01)
    suck = even(band(b.noise(s), [(0.0, 400.0), (1.5, 3600.0), (s, 4200.0)], 0.5)) * flutter(s, (0.0, 12.0), (s, 34.0))
    hum = warm(saw(glide(s, (0.0, 46.0), (s, 69.0)), 0.8), 2.0)
    sparks = crackle(b, s, 110.0, middle=4800.0) * line(s, (0.0, 0.0), (1.5, 1.0), (s, 0.6))
    swell = line(s, (0.0, 0.0), (0.25, 0.3), (1.5, 1.0), (1.8, 0.8), (s, 0.0), curve=1.3)
    return mix(s, (0.42, even(whine) * swell), (0.45, suck * swell), (0.5, even(under(hum, 420.0)) * swell), (0.3, sparks * swell))


def cero_fire(b):
    """Cero: the whole charge let go at once, a beam as wide as a door."""
    s = 2.3
    beam = choir(glide(1.9, (0.0, b.about(560.0)), (0.1, 210.0), (1.9, 70.0)), (-0.012, -0.005, 0.004, 0.013), bright=0.93)
    beam = warm(even(under(beam, [(0.0, 7000.0), (0.4, 3000.0), (1.9, 350.0)])), 3.5)
    beam *= fall(1.9, 0.4, 0.004) * flutter(1.9, (0.0, 52.0), (1.9, 20.0), deep=0.4)
    roar = warm(even(band(b.noise(2.0), [(0.0, 2200.0), (0.4, 900.0), (2.0, 220.0)], 1.1)), 2.6) * fall(2.0, 0.42, 0.004)
    sizzle = even(over(b.noise(0.9), 5200.0)) * fall(0.9, 0.13)
    return echoed(b, mix(s, (0.62, beam), (0.72, roar), (0.2, sizzle), (1.0, thump(b, 1.2, 150.0, 34.0, 0.24)),
                         (0.6, crack(b, 0.12, 2400.0))), 1.7, 0.36, 3000.0)


def gran_rey_cero_fire(b):
    """Gran Rey Cero: the air itself bends out of its way, then all of it comes back."""
    s, hit = 3.5, 0.2
    pull = even(band(b.noise(hit), [(0.0, 300.0), (hit, 5000.0)], 0.7)) * line(hit, (0.0, 0.0), (hit, 1.0), curve=2.0)
    high = choir(glide(2.9, (0.0, b.about(980.0)), (0.18, 300.0), (2.9, 48.0)), (-0.016, 0.0, 0.015), bright=0.94)
    low = choir(glide(2.9, (0.0, 118.0), (2.9, 41.0)), bright=0.9)
    beam = even(high) * sine(line(2.9, (0.0, 93.0), (2.9, 17.0))) + even(low)
    beam = warm(even(under(beam, [(0.0, 8000.0), (0.6, 2600.0), (2.9, 260.0)])), 4.0) * fall(2.9, 0.62, 0.004)
    roar = warm(even(under(b.noise(3.0), [(0.0, 5200.0), (0.5, 1300.0), (3.0, 140.0)], 1.2)), 2.8)
    roar *= fall(3.0, 0.6, 0.004) * flutter(3.0, (0.0, 13.0), (3.0, 4.0), deep=0.5)
    return echoed(b, mix(s, (0.55, pull), (0.7, beam, hit), (0.7, roar, hit), (1.0, thump(b, 2.0, 140.0, 27.0, 0.42), hit),
                         (0.7, crack(b, 0.2, 1900.0, 0.02), hit), (0.2, crackle(b, 2.0, 160.0) * fall(2.0, 0.5), hit)),
                  2.4, 0.42, 2600.0)


def bala(b):
    """Bala: a thrown fist's worth of reiatsu, twenty times as quick as a Cero."""
    s = 0.5
    zap = saw(glide(0.2, (0.0, b.about(2300.0)), (0.05, 420.0), (0.2, 130.0)), 0.9)
    zap = warm(even(zap), 2.4) * fall(0.2, 0.035, 0.001)
    burst = warm(even(band(b.noise(0.35), [(0.0, 2600.0), (0.35, 500.0)], 1.0)), 2.0) * fall(0.35, 0.045, 0.001)
    return echoed(b, mix(s, (0.55, zap), (0.6, burst), (0.9, thump(b, 0.35, 230.0, 62.0, 0.055)), (0.4, crack(b, 0.06, 3600.0, 0.006))),
                  0.6, 0.18)


# ---- The Quincy's arts ----

def cross_draw(b):
    """Reishi drawn out of the air into a bow, bead by bead."""
    s = 1.0
    pitch = glide(s, (0.0, b.about(440.0)), (0.7, 1320.0), (s, 1320.0))
    string = (sine(pitch) + 0.4 * sine(pitch * 2.003) + 0.25 * sine(pitch * 1.5)) * flutter(s, (0.0, 17.0), (s, 38.0), deep=0.35)
    shape = line(s, (0.0, 0.0), (0.1, 0.5), (0.7, 1.0), (s, 0.0))
    air = even(band(b.noise(s), [(0.0, 1400.0), (s, 7200.0)], 0.5)) * shape
    return echoed(b, mix(s, (0.38, even(string) * shape), (0.35, air), (0.35, glass(b, 0.95, 1800.0, 5600.0, 11, 0.06))),
                  0.8, 0.25, 7000.0)


def cross_charged(b):
    """The Cross humming, as full as it can hold."""
    s = 1.3
    tone = sum(sine(np.full(int(s * RATE), b.about(hertz, 0.002))) * loud
               for hertz, loud in ((1318.5, 1.0), (1975.5, 0.7), (2637.0, 0.45), (3951.0, 0.2)))
    tone = even(tone) * flutter(s, (0.0, 7.0), (s, 7.0), deep=0.3) * line(s, (0.0, 0.0), (0.03, 1.0), (0.4, 0.5), (s, 0.0))
    return echoed(b, mix(s, (0.6, tone), (0.35, ring(b, 1.0, 1318.5, 0.3, (1.0, 2.0, 3.0, 4.2)))), 1.0, 0.35, 8000.0)


def arrow(b, long=0.65, pitch=1.0):
    """One arrow of reishi: a string let go, and light where the arrow was."""
    twang = saw(glide(long, (0.0, b.about(420.0) * pitch), (0.05, 290.0 * pitch), (long, 230.0 * pitch)), 0.82)
    twang = even(under(twang, [(0.0, 6500.0), (0.25, 900.0)])) * fall(long, 0.055, 0.001)
    streak = even(sine(glide(0.3, (0.0, b.about(3900.0) * pitch), (0.3, 620.0 * pitch)))) * fall(0.3, 0.045, 0.002)
    air = even(band(b.noise(0.4), [(0.0, 6800.0), (0.4, 1700.0)], 0.7)) * fall(0.4, 0.055, 0.003)
    return mix(long, (0.55, twang), (0.4, streak), (0.6, air), (0.5, thump(b, 0.2, 260.0, 105.0, 0.03)),
               (0.3, crack(b, 0.05, 4200.0, 0.005)))


def heilig_pfeil_fire(b):
    return echoed(b, mix(0.8, (1.0, arrow(b)), (0.12, glass(b, 0.7, 3000.0, 6500.0, 5, 0.06), 0.04)), 0.7, 0.2, 7000.0)


def heilig_pfeil_hit(b):
    """An arrow of light breaking on what it struck."""
    s = 0.55
    return echoed(b, mix(s, (0.55, crack(b, 0.08, 3400.0, 0.007)), (0.55, glass(b, 0.5, 2100.0, 6800.0, 9, 0.045, 2.2)),
                         (0.7, thump(b, 0.25, 250.0, 82.0, 0.036))), 0.6, 0.2, 7000.0)


def licht_regen(b):
    """The rain of light: a whole sky of strings let go."""
    s = 1.5
    drops = [(0.5 * b.chance.uniform(0.5, 1.0), arrow(b, 0.5, b.chance.uniform(0.85, 1.35)), 0.075 * i + b.chance.uniform(0.0, 0.03))
             for i in range(13)]
    swell = even(band(b.noise(s), [(0.0, 1200.0), (0.5, 5000.0), (s, 1600.0)], 0.8)) * line(s, (0.0, 0.0), (0.4, 1.0), (s, 0.0))
    return echoed(b, mix(s, *drops, (0.3, swell)), 1.1, 0.3, 6500.0)


def blut(b):
    """Reishi let into the blood: two beats of a heart, and the veins singing."""
    s = 1.1
    veins = glide(s, (0.0, b.about(196.0)), (0.3, 294.0), (s, 262.0))
    veins = even(choir(veins, bright=0.55)) * line(s, (0.0, 0.0), (0.25, 1.0), (s, 0.0)) * flutter(s, (0.0, 21.0), (s, 13.0))
    rush = even(band(b.noise(s), [(0.0, 300.0), (0.3, 1700.0), (s, 500.0)], 0.6)) * line(s, (0.0, 0.0), (0.25, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.9, thump(b, 0.35, 120.0, 50.0, 0.055)), (0.75, thump(b, 0.35, 105.0, 47.0, 0.055), 0.17),
                         (0.4, veins), (0.4, rush), (0.15, glass(b, 0.9, 2500.0, 5000.0, 6, 0.08), 0.15)), 0.8, 0.22)


def seele_schneider(b):
    """A blade of light starting up out of its hilt, and staying lit."""
    s = 1.1
    pitch = glide(s, (0.0, b.about(110.0)), (0.16, 440.0), (s, 415.0))
    blade = warm(even(choir(pitch, bright=0.85)), 1.8) * flutter(s, (0.0, 60.0), (s, 47.0), deep=0.45)
    shape = line(s, (0.0, 0.0), (0.1, 1.0), (0.35, 0.4), (s, 0.0))
    air = even(band(b.noise(s), [(0.0, 900.0), (0.16, 6000.0), (s, 3800.0)], 0.6)) * shape
    return echoed(b, mix(s, (0.45, blade * shape), (0.5, air), (0.35, ring(b, 0.8, b.about(1760.0), 0.14), 0.1)), 0.7, 0.2, 7000.0)


def letzt_stil(b):
    """The last of a Quincy's power, all of it, called for good: a pillar going up."""
    s, hit = 3.0, 0.5
    climb = choir(glide(s, (0.0, 82.4), (hit, 329.6), (s, 329.6)), bright=0.9)
    climb = warm(even(under(climb, [(0.0, 900.0), (hit, 5200.0), (s, 700.0)])), 2.0) * line(s, (0.0, 0.1), (hit, 1.0), (1.2, 0.5), (s, 0.0))
    chord = sum(choir(np.full(int(2.4 * RATE), b.about(hertz, 0.002)), bright=0.7) for hertz in (164.8, 246.9, 493.9, 659.3))
    chord = even(under(chord, [(0.0, 6000.0), (2.4, 900.0)])) * fall(2.4, 0.6, 0.02)
    pillar = warm(even(band(b.noise(2.4), [(0.0, 3200.0), (2.4, 700.0)], 1.0)), 1.8) * fall(2.4, 0.5, 0.01)
    return echoed(b, mix(s, (0.45, climb), (0.5, chord, hit), (0.5, pillar, hit), (1.0, thump(b, 1.2, 150.0, 38.0, 0.22), hit),
                         (0.5, crack(b, 0.12, 2600.0), hit), (0.2, glass(b, 2.0, 2200.0, 6500.0, 20, 0.1), hit)), 2.0, 0.38, 5000.0)


def vollstandig(b):
    """Wings of light opening, and something like singing."""
    s = 3.2
    song = sum(even(sine(np.full(int(s * RATE), hertz) * (1.0 + 0.004 * sine(np.full(int(s * RATE), b.chance.uniform(4.0, 6.0))))))
               * loud * line(s, (0.0, 0.0), (0.35 + 0.12 * i, 1.0), (1.4, 0.8), (s, 0.0))
               for i, (hertz, loud) in enumerate(((220.0, 0.8), (329.6, 0.9), (440.0, 1.0), (554.4, 0.8), (659.3, 0.7), (880.0, 0.4), (1108.7, 0.25))))
    breath = even(band(b.noise(s), [(0.0, 900.0), (0.6, 2100.0), (s, 1400.0)], 0.4)) * line(s, (0.0, 0.0), (0.5, 1.0), (s, 0.0))
    beat = even(band(b.noise(0.5), [(0.0, 180.0), (0.18, 950.0), (0.5, 220.0)], 0.8)) * line(0.5, (0.0, 0.0), (0.16, 1.0), (0.5, 0.0))
    return echoed(b, mix(s, (0.55, even(song)), (0.22, breath), (0.8, beat, 0.08), (0.6, beat, 0.62),
                         (0.6, thump(b, 0.8, 120.0, 48.0, 0.14), 0.1), (0.25, glass(b, 2.6, 2600.0, 7000.0, 22, 0.12, 1.3), 0.2)),
                  2.2, 0.45, 6000.0)


# ---- The Hollow's arts ----

def hierro(b):
    """A blade turned by skin of steel."""
    s = 0.45
    return echoed(b, mix(s, (0.6, ring(b, 0.45, b.about(560.0), 0.05, (1.0, 1.83, 2.94, 4.4, 6.1), 0.8)), (0.5, crack(b, 0.05, 2600.0, 0.005)),
                         (0.7, thump(b, 0.2, 210.0, 92.0, 0.03))), 0.5, 0.14)


def growl(b, seconds, *pitch, rough=0.09):
    """A great throat: a low saw that cannot keep its pitch, through the hollows of a skull."""
    wander = even(under(b.noise(seconds), 38.0))
    throat = saw(glide(seconds, *pitch) * (1.0 + rough * wander), 0.95)
    throat = throat * (0.6 + 0.4 * np.abs(sine(np.full(int(seconds * RATE), 27.0)))) + 0.25 * even(under(b.noise(seconds), 1400.0))
    hollow = even(band(throat, [(0.0, 420.0), (seconds, 300.0)], 0.35)) + 0.7 * even(band(throat, 1050.0, 0.25)) + 0.25 * even(band(throat, 2500.0, 0.3))
    return warm(even(hollow), 2.2)


def hollow_mask(b):
    """White bone drawn across a face, and what looks out from behind it."""
    s = 1.5
    scrape = band(b.noise(0.55), [(0.0, 900.0), (0.55, 3200.0)], 0.6) * (b.chance.random(int(0.55 * RATE)) * 0.4 + 0.6)
    scrape = even(scrape) * flutter(0.55, (0.0, 34.0), (0.55, 85.0), deep=0.9) * line(0.55, (0.0, 0.0), (0.5, 1.0), (0.55, 0.0))
    voice = growl(b, 1.1, (0.0, b.about(74.0)), (0.3, 88.0), (1.1, 46.0)) * line(1.1, (0.0, 0.0), (0.12, 1.0), (1.1, 0.0))
    return echoed(b, mix(s, (0.45, scrape), (0.6, voice, 0.35), (0.55, crack(b, 0.1, 1900.0, 0.01), 0.53),
                         (0.8, thump(b, 0.6, 130.0, 40.0, 0.12), 0.53)), 1.2, 0.3, 2400.0)


def resurreccion(b):
    """The blade gives back the beast that was sealed in it."""
    s = 3.2
    howl = growl(b, 2.4, (0.0, b.about(96.0)), (0.5, 205.0), (1.2, 180.0), (2.4, 64.0), rough=0.07)
    howl *= line(2.4, (0.0, 0.0), (0.25, 1.0), (1.1, 0.85), (2.4, 0.0))
    blast = warm(even(under(b.noise(2.6), [(0.0, 4200.0), (0.4, 1100.0), (2.6, 160.0)], 1.2)), 2.4) * fall(2.6, 0.42)
    return echoed(b, mix(s, (0.8, howl, 0.12), (0.6, blast, 0.1), (1.0, thump(b, 1.4, 145.0, 33.0, 0.28), 0.1),
                         (0.6, crack(b, 0.15, 1600.0, 0.015), 0.1), (0.3, ring(b, 1.2, b.about(690.0), 0.25))), 2.2, 0.42, 2600.0)


def pounce(b):
    """A beast's leap: a snarl cut short, the air it goes through, and claws and weight coming down."""
    s = 0.75
    snarl = growl(b, 0.32, (0.0, b.about(118.0)), (0.12, 176.0), (0.32, 92.0), rough=0.1) * line(0.32, (0.0, 0.0), (0.04, 1.0), (0.32, 0.0))
    rush = even(band(b.noise(0.3), [(0.0, 500.0), (0.16, 2600.0), (0.3, 900.0)], 0.7)) * line(0.3, (0.0, 0.0), (0.15, 1.0), (0.3, 0.0))
    claws = crack(b, 0.05, b.about(3400.0, 0.2), 0.006)
    return echoed(b, mix(s, (0.8, snarl), (0.6, rush, 0.05), (0.4, claws, 0.2), (0.35, claws, 0.235), (0.3, claws, 0.265),
                         (0.9, thump(b, 0.4, b.about(170.0), 48.0, 0.07), 0.2)), 0.7, 0.18, 2600.0)


def regrow(b):
    """Flesh and bone knitting back at speed: a wet crawl that quickens, bone clicking home, and one hard heartbeat."""
    s = 2.0
    wet = even(under(crackle(b, 1.6, 150.0, 0.006, 900.0), 1500.0)) + 0.6 * even(band(b.noise(1.6), [(0.0, 240.0), (1.6, 620.0)], 0.5))
    wet = even(wet) * flutter(1.6, (0.0, 7.0), (1.6, 26.0), deep=0.85) * line(1.6, (0.0, 0.0), (0.2, 1.0), (1.3, 0.9), (1.6, 0.0))
    breath = growl(b, 1.5, (0.0, b.about(52.0)), (1.0, 74.0), (1.5, 60.0), rough=0.06) * line(1.5, (0.0, 0.0), (0.9, 1.0), (1.5, 0.0))
    layers = [(0.75, wet), (0.5, breath, 0.1), (0.8, thump(b, 0.5, 120.0, 40.0, 0.1)), (0.9, thump(b, 0.6, 135.0, 38.0, 0.12), 1.45)]
    for i in range(6):
        layers.append((0.3, crack(b, 0.06, b.about(1500.0, 0.25), 0.007), 0.25 + 0.21 * i + b.chance.uniform(0.0, 0.06)))
    return echoed(b, mix(s, *layers), 0.9, 0.2, 2200.0)


def crowned(b):
    """A desert's worth of throats raised for one king: a roar that climbs over a deep choir, and the ground that answers."""
    s = 3.6
    roar = growl(b, 3.0, (0.0, 62.0), (0.5, 150.0), (1.2, 175.0), (3.0, 58.0), rough=0.08) * line(3.0, (0.0, 0.0), (0.35, 1.0), (1.6, 0.85), (3.0, 0.0))
    host = choir(glide(3.4, (0.0, 82.0), (3.4, 78.0)), (-0.02, 0.0, 0.5, 0.498), bright=0.8) * line(3.4, (0.0, 0.0), (0.9, 1.0), (3.4, 0.0))
    return echoed(b, mix(s, (0.8, roar), (0.5, even(under(host, 900.0))), (1.0, thump(b, 1.8, 120.0, 27.0, 0.45), 0.35)), 2.6, 0.42, 2200.0)


def astado_gather(b):
    """The air drawn in between two horns: a black hum that climbs and shakes ever faster, then holds."""
    s = 2.1
    hum = choir(glide(s, (0.0, b.about(46.0)), (1.8, 160.0), (s, 165.0)), (-0.012, 0.0, 0.013), bright=0.9)
    hum = warm(even(under(hum, [(0.0, 500.0), (s, 3200.0)])), 2.6) * flutter(s, (0.0, 6.0), (s, 26.0), deep=0.45)
    air = even(band(b.noise(s), [(0.0, 300.0), (s, 3400.0)], 0.6))
    swell = line(s, (0.0, 0.0), (0.2, 0.35), (1.9, 1.0), (s, 0.0), curve=1.4)
    return echoed(b, mix(s, (0.75, hum * swell), (0.35, air * swell), (0.15, crackle(b, s, 90.0) * swell)), 1.4, 0.3, 2600.0)


def kneels(b):
    """A beast's whine as it goes down, and the weight of the one it goes down to."""
    s = 1.6
    whine = growl(b, 1.0, (0.0, b.about(230.0)), (0.25, 280.0), (1.0, 120.0), rough=0.07) * line(1.0, (0.0, 0.0), (0.08, 1.0), (1.0, 0.0))
    weight = growl(b, 1.4, (0.0, b.about(48.0)), (0.5, 60.0), (1.4, 40.0), rough=0.05) * line(1.4, (0.0, 0.0), (0.3, 1.0), (1.4, 0.0))
    return echoed(b, mix(s, (0.55, whine, 0.1), (0.8, weight), (0.8, thump(b, 0.6, 120.0, 38.0, 0.12), 0.75)), 1.2, 0.28, 2000.0)


def pack_call(b):
    """A short bark of command, and far throats that answer."""
    s = 1.7
    bark = growl(b, 0.45, (0.0, b.about(150.0)), (0.1, 240.0), (0.45, 105.0), rough=0.11) * line(0.45, (0.0, 0.0), (0.03, 1.0), (0.45, 0.0))
    layers = [(0.95, bark)]
    for i in range(3):
        far = growl(b, 0.7, (0.0, b.about(170.0 + 45.0 * i, 0.1)), (0.3, 250.0 + 50.0 * i), (0.7, 130.0), rough=0.08)
        layers.append((0.28, under(far, 1100.0) * line(0.7, (0.0, 0.0), (0.15, 1.0), (0.7, 0.0)), 0.42 + 0.16 * i))
    return echoed(b, mix(s, *layers), 1.5, 0.34, 2200.0)


def gift_web(b):
    """Threads spat out and drawn tight about a body: a wet hiss, then many small creaks as they hold."""
    s = 1.2
    spit = even(band(b.noise(0.35), [(0.0, 3600.0), (0.35, 1100.0)], 0.7)) * line(0.35, (0.0, 0.0), (0.03, 1.0), (0.35, 0.0))
    wet = even(under(crackle(b, 0.7, 260.0, 0.005, 700.0), 1900.0)) * line(0.7, (0.0, 0.0), (0.1, 1.0), (0.7, 0.0))
    layers = [(0.8, spit), (0.55, wet, 0.12), (0.5, thump(b, 0.3, b.about(210.0), 80.0, 0.05), 0.2)]
    for i in range(5):
        pull = sine(glide(0.12, (0.0, b.about(420.0 + 90.0 * i, 0.15)), (0.12, 760.0 + 120.0 * i))) * fall(0.12, 0.03, 0.01)
        layers.append((0.22, pull, 0.24 + 0.08 * i + b.chance.uniform(0.0, 0.03)))
    return echoed(b, mix(s, *layers), 0.6, 0.15, 3200.0)


def gift_screech(b):
    """A bat's cry out of a throat as big as a door: it climbs until it tears."""
    s = 1.5
    pitch = ((0.0, b.about(780.0)), (0.12, 1900.0), (0.7, 2350.0), (1.1, 1250.0))
    shake = 1.0 + 0.05 * sine(np.full(int(1.1 * RATE), b.about(33.0))) + 0.03 * even(under(b.noise(1.1), 120.0))
    cry = saw(glide(1.1, *pitch) * shake, 0.8) + 0.6 * saw(glide(1.1, *((at, value * 1.483) for at, value in pitch)) * shake, 0.7)
    cry = warm(even(cry), 2.0) * line(1.1, (0.0, 0.0), (0.05, 1.0), (0.75, 0.85), (1.1, 0.0))
    air = even(band(b.noise(1.1), [(0.0, 2200.0), (0.6, 5200.0), (1.1, 2000.0)], 0.6)) * line(1.1, (0.0, 0.0), (0.06, 1.0), (1.1, 0.0))
    throat = growl(b, 0.9, (0.0, 160.0), (0.2, 260.0), (0.9, 110.0), rough=0.12) * line(0.9, (0.0, 0.0), (0.05, 1.0), (0.9, 0.0))
    return echoed(b, mix(s, (0.55, under(cry, 5200.0)), (0.35, air), (0.6, throat)), 1.4, 0.35, 4200.0)


def gift_sting(b):
    """A tail of plates whips over, and its point goes in."""
    s = 0.8
    layers = [(0.6, even(band(b.noise(0.22), [(0.0, 700.0), (0.16, 3800.0), (0.22, 1500.0)], 0.5)) * line(0.22, (0.0, 0.0), (0.15, 1.0), (0.22, 0.0)))]
    for i in range(5):
        layers.append((0.3, crack(b, 0.04, b.about(2100.0 + 260.0 * i, 0.1), 0.005), 0.02 + 0.03 * i))
    layers += [(0.9, thump(b, 0.35, b.about(240.0), 60.0, 0.05), 0.2), (0.55, crack(b, 0.08, 1300.0, 0.012), 0.2),
               (0.4, even(under(crackle(b, 0.4, 300.0, 0.004, 1200.0), 2600.0)) * fall(0.4, 0.1), 0.22)]
    return echoed(b, mix(s, *layers), 0.6, 0.16, 2800.0)


def gift_quake(b):
    """Two fists into the ground, and the ground breaking open and running away from them."""
    s = 2.0
    layers = [(1.0, thump(b, 0.9, b.about(140.0), 30.0, 0.16)), (0.6, crack(b, 0.12, 900.0, 0.02))]
    run = even(under(crackle(b, 1.2, 180.0, 0.01, 420.0), [(0.0, 1500.0), (1.2, 500.0)])) * line(1.2, (0.0, 0.3), (0.2, 1.0), (1.2, 0.0))
    roll = even(under(b.noise(1.4), [(0.0, 420.0), (1.4, 110.0)])) * line(1.4, (0.0, 0.0), (0.1, 1.0), (1.4, 0.0))
    for i in range(4):
        layers.append((0.5 - 0.09 * i, thump(b, 0.4, b.about(120.0, 0.15), 42.0, 0.07), 0.16 + 0.13 * i))
    return echoed(b, mix(s, (0.7, run, 0.05), (0.7, roll, 0.03), *layers), 1.3, 0.25, 1500.0)


def gift_breath(b):
    """A long hiss out of a wet throat, bubbling as it goes."""
    s = 3.0
    shape = line(2.6, (0.0, 0.0), (0.15, 1.0), (2.1, 0.8), (2.6, 0.0))
    hiss = even(band(b.noise(2.6), [(0.0, 5200.0), (0.3, 3300.0), (2.6, 2300.0)], 0.55)) * shape
    bubbles = even(under(crackle(b, 2.6, 60.0, 0.012, 380.0), 1300.0)) * shape
    throat = growl(b, 2.6, (0.0, b.about(66.0)), (0.4, 84.0), (2.6, 52.0), rough=0.12) * shape
    return echoed(b, mix(s, (0.6, hiss), (0.6, bubbles), (0.45, throat)), 0.8, 0.16, 3400.0)


def gift_hunt(b):
    """A hound's howl that rises out of a snarl, and a heart beginning to race."""
    s = 2.0
    howl = choir(glide(1.4, (0.0, b.about(170.0)), (0.35, 440.0), (0.9, 465.0), (1.4, 300.0)) * (1.0 + 0.012 * sine(np.full(int(1.4 * RATE), 5.5))), bright=0.72)
    howl = even(band(howl, 760.0, 1.1)) * line(1.4, (0.0, 0.0), (0.3, 1.0), (1.0, 0.8), (1.4, 0.0))
    snarl = growl(b, 0.8, (0.0, b.about(105.0)), (0.3, 150.0), (0.8, 88.0), rough=0.13) * line(0.8, (0.0, 0.0), (0.06, 1.0), (0.8, 0.0))
    beats = [(0.6, thump(b, 0.3, 110.0, 44.0, 0.06), at) for at in (0.75, 0.9, 1.2, 1.33, 1.6, 1.71)]
    return echoed(b, mix(s, (0.8, howl, 0.12), (0.7, snarl), *beats), 1.5, 0.32, 2600.0)


def gift_pulse(b):
    """One soft knock that goes out and comes back from everything it meets."""
    s = 1.8
    layers = [(0.9, thump(b, 0.6, b.about(190.0), 52.0, 0.12)), (0.35, ring(b, 1.2, b.about(1180.0), 0.22), 0.02)]
    for i in range(6):
        ping = sine(np.full(int(0.25 * RATE), b.about(1480.0 + 230.0 * i, 0.08))) * fall(0.25, 0.05, 0.004)
        layers.append((0.3 - 0.035 * i, ping, 0.28 + 0.17 * i + b.chance.uniform(0.0, 0.05)))
    return echoed(b, mix(s, *layers), 1.6, 0.4, 3800.0)


def gift_skin(b):
    """Dry skin tearing from top to tail, and something quick gone out of it."""
    s = 1.1
    tear = even(over(crackle(b, 0.55, 520.0, 0.003, 2300.0), 700.0)) * line(0.55, (0.0, 0.3), (0.4, 1.0), (0.55, 0.0))
    dash = even(band(b.noise(0.4), [(0.0, 900.0), (0.12, 3600.0), (0.4, 1200.0)], 0.6)) * line(0.4, (0.0, 0.0), (0.1, 1.0), (0.4, 0.0))
    return echoed(b, mix(s, (0.8, tear), (0.6, dash, 0.42), (0.35, thump(b, 0.3, 160.0, 70.0, 0.05), 0.45)), 0.6, 0.18, 3600.0)


def garganta(b):
    """The sky torn like cloth, and the cold that lies behind it."""
    s = 2.3
    rip = crackle(b, 1.3, 420.0, 0.003, 1900.0) + 0.7 * even(band(b.noise(1.3), [(0.0, 700.0), (1.3, 3000.0)], 0.7)) * flutter(1.3, (0.0, 30.0), (1.3, 70.0), deep=0.95)
    rip = even(rip) * line(1.3, (0.0, 0.2), (0.9, 1.0), (1.3, 0.0))
    maw = growl(b, 2.2, (0.0, 34.0), (1.0, 57.0), (2.2, 31.0), rough=0.05) * line(2.2, (0.0, 0.0), (0.9, 1.0), (2.2, 0.0))
    wind = even(band(b.noise(2.2), [(0.0, 260.0), (1.1, 700.0), (2.2, 210.0)], 0.35)) * line(2.2, (0.0, 0.0), (1.1, 1.0), (2.2, 0.0))
    return echoed(b, mix(s, (0.6, rip), (0.6, maw), (0.5, wind), (0.8, thump(b, 1.0, 110.0, 32.0, 0.2), 0.95)), 2.0, 0.42, 2000.0)


# ---- Reiatsu, and Kidō ----

def reiatsu_release(b):
    """Held breath let go: a weight that comes down on all who stand near."""
    s = 1.8
    push = warm(even(under(b.noise(s), [(0.0, 260.0), (0.18, 1500.0), (s, 160.0)], 1.4)), 1.6)
    push *= line(s, (0.0, 0.0), (0.14, 1.0), (0.4, 0.55), (s, 0.0)) * flutter(s, (0.0, 15.0), (s, 6.0), deep=0.4)
    tone = choir(glide(s, (0.0, 73.4), (0.2, b.about(110.0)), (s, 98.0)), bright=0.8)
    tone = even(under(tone, [(0.0, 700.0), (0.2, 2200.0), (s, 300.0)])) * line(s, (0.0, 0.0), (0.16, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.7, push), (0.5, tone), (0.9, thump(b, 0.9, 120.0, 38.0, 0.18), 0.1)), 1.5, 0.35, 2600.0)


def kido_gather(b):
    """The words begin to answer."""
    s = 1.1
    tone = glide(s, (0.0, b.about(294.0)), (s, 587.0))
    tone = (sine(tone) + 0.5 * sine(tone * 1.498) + 0.3 * sine(tone * 2.01)) * flutter(s, (0.0, 11.0), (s, 24.0), deep=0.5)
    shape = line(s, (0.0, 0.0), (0.2, 0.6), (0.85, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.5, even(tone) * shape), (0.3, even(band(b.noise(s), [(0.0, 700.0), (s, 3600.0)], 0.5)) * shape),
                         (0.25, glass(b, 1.0, 1500.0, 3800.0, 8, 0.07))), 0.9, 0.3, 5000.0)


def kido_sho(b):
    """Shō: a shove with nobody's hand in it."""
    s = 0.5
    air = even(band(b.noise(0.4), [(0.0, 1900.0), (0.4, 420.0)], 0.8)) * fall(0.4, 0.055, 0.004)
    return echoed(b, mix(s, (0.95, thump(b, 0.35, b.about(250.0), 72.0, 0.05)), (0.7, air), (0.25, crack(b, 0.05, 1600.0, 0.008))), 0.6, 0.18)


def kido_byakurai(b):
    """Byakurai: lightning as thin as a finger."""
    s = 0.9
    arc = warm(even(saw(glide(0.3, (0.0, b.about(3100.0)), (0.3, 340.0)) * (1.0 + 0.12 * even(under(b.noise(0.3), 300.0))), 0.95)), 2.6)
    return echoed(b, mix(s, (0.5, arc * fall(0.3, 0.05, 0.001)), (0.7, crack(b, 0.12, 4800.0, 0.014)),
                         (0.6, crackle(b, 0.7, 420.0, 0.003, 5200.0) * fall(0.7, 0.13)), (0.6, thump(b, 0.3, 240.0, 78.0, 0.045))), 0.9, 0.26, 6000.0)


def fire(b, seconds, low, high, burst):
    """Flame thrown: air that roars, and pops where it burns."""
    roar = warm(even(band(b.noise(seconds), [(0.0, low), (burst, high), (seconds, low)], 0.9)), 2.2)
    roar *= line(seconds, (0.0, 0.2), (burst, 1.0), (seconds, 0.0)) * (0.65 + 0.35 * even(under(b.noise(seconds), 17.0)))
    return mix(seconds, (0.8, roar), (0.3, crackle(b, seconds, 55.0, 0.006, 1700.0) * fall(seconds, 0.4)))


def kido_shakkaho(b):
    """Shakkahō: a ball of red fire."""
    s = 1.3
    return echoed(b, mix(s, (0.8, fire(b, 1.2, 330.0, 1500.0, 0.09)), (0.9, thump(b, 0.6, b.about(160.0), 46.0, 0.11), 0.03),
                         (0.35, crack(b, 0.1, 1500.0, 0.012), 0.03)), 0.9, 0.24, 2600.0)


def kido_sokatsui(b):
    """Sōkatsui: the same blast in blue, wider and colder, with a note in it."""
    s = 1.5
    note = glide(1.3, (0.0, b.about(247.0)), (0.12, 494.0), (1.3, 330.0))
    note = even(choir(note, bright=0.6)) * fall(1.3, 0.22, 0.02)
    return echoed(b, mix(s, (0.8, fire(b, 1.4, 520.0, 2600.0, 0.13)), (0.35, note), (0.9, thump(b, 0.7, 150.0, 43.0, 0.13), 0.05),
                         (0.35, crack(b, 0.1, 2400.0, 0.012), 0.05)), 1.1, 0.3, 4200.0)


def kido_tenran(b):
    """Tenran: a wind that turns."""
    s = 1.6
    wind = sum(even(band(b.noise(s), [(0.0, middle * 0.6), (0.45, middle), (s, middle * 0.5)], 0.22)) * loud
               for middle, loud in ((420.0, 1.0), (980.0, 0.7), (2100.0, 0.4)))
    wind = even(wind) * flutter(s, (0.0, 5.0), (0.5, 10.0), (s, 4.0), deep=0.6) * line(s, (0.0, 0.0), (0.3, 1.0), (s, 0.0))
    return echoed(b, mix(s, (0.9, wind), (0.6, thump(b, 0.5, 170.0, 60.0, 0.09))), 0.9, 0.22)


def kido_raikoho(b):
    """Raikōhō: a thunderbolt thrown by hand."""
    s = 2.6
    rolls = warm(even(under(b.noise(2.4), [(0.0, 5200.0), (0.25, 1500.0), (2.4, 130.0)], 1.1)), 2.8)
    rolls *= fall(2.4, 0.38, 0.002) * (0.55 + 0.45 * even(under(b.noise(2.4), 11.0)))
    snaps = [(b.chance.uniform(0.4, 0.8), crack(b, 0.15, b.chance.uniform(1800.0, 4500.0), 0.016), at) for at in (0.0, 0.05, 0.13, 0.2)]
    return echoed(b, mix(s, (0.9, rolls), (1.0, thump(b, 1.4, 140.0, 32.0, 0.26)), *snaps,
                         (0.4, crackle(b, 1.4, 260.0, 0.003, 4600.0) * fall(1.4, 0.24))), 2.0, 0.38, 2800.0)


def kido_raiho(b):
    """Hiryū Gekizoku Shinten Raihō: the sky itself torn open from one end to the other."""
    s = 4.2
    tear = warm(even(under(b.noise(3.6), [(0.0, 900.0), (0.12, 7000.0), (0.9, 2400.0), (3.6, 110.0)], 1.1)), 3.0)
    tear *= line(3.6, (0.0, 0.0), (0.06, 1.0), (0.7, 0.75), (1.5, 0.3), (3.6, 0.0)) * (0.6 + 0.4 * even(under(b.noise(3.6), 14.0)))
    roar = choir(glide(2.2, (0.0, b.about(55.0)), (0.15, 98.0), (2.2, 41.0)), bright=0.9)
    roar = warm(even(under(roar, [(0.0, 500.0), (0.15, 1700.0), (2.2, 200.0)])), 2.0) * line(2.2, (0.0, 0.0), (0.12, 1.0), (2.2, 0.0))
    snaps = [(b.chance.uniform(0.4, 0.8), crack(b, 0.18, b.chance.uniform(1500.0, 5200.0), 0.018), at)
             for at in (0.0, 0.04, 0.09, 0.17, 0.26, 0.4, 0.55)]
    return echoed(b, mix(s, (0.95, tear), (0.6, roar, 0.02), (1.0, thump(b, 1.8, 150.0, 26.0, 0.4), 0.02), *snaps,
                         (0.45, crackle(b, 2.2, 320.0, 0.003, 5200.0) * fall(2.2, 0.4))), 2.8, 0.42, 2600.0)


def kido_pillars(b):
    """Gochūtekkan: five iron pillars called down, a clap and then the air they push before them."""
    s = 1.4
    rush = even(under(b.noise(0.5), [(0.0, 400.0), (0.3, 2600.0), (0.5, 700.0)])) * line(0.5, (0.0, 0.0), (0.3, 1.0), (0.5, 0.0))
    irons = [(0.5, ring(b, 0.8, b.about(196.0) * (1.0 + 0.07 * i), 0.16, (1.0, 2.31, 3.87, 6.2)), 0.26 + 0.05 * i) for i in range(5)]
    return echoed(b, mix(s, (0.5, crack(b, 0.06, 1900.0, 0.008)), (0.6, rush, 0.02), *irons,
                         (1.0, thump(b, 0.9, 130.0, 34.0, 0.16), 0.28)), 1.2, 0.3, 3000.0)


def kido_coffin(b):
    """Kurohitsugi: black walls grinding up out of the ground, the lid, a breath, and then every spear at once."""
    s = 3.4
    grind = even(under(over(b.noise(0.75), 60.0), [(0.0, 180.0), (0.7, 900.0)])) * line(0.75, (0.0, 0.0), (0.65, 1.0), (0.75, 0.0))
    grind *= flutter(0.75, (0.0, 17.0), (0.75, 34.0), deep=0.6)
    dread = even(sum(choir(glide(2.4, (0.0, b.about(hertz)), (0.7, hertz * 0.94), (2.4, hertz * 0.7)), bright=0.6)
                     for hertz in (55.0, 58.3, 82.4))) * line(2.4, (0.0, 0.0), (0.68, 1.0), (0.95, 0.55), (1.05, 1.0), (2.4, 0.0))
    spears = [(0.75, crack(b, 0.1, b.chance.uniform(1400.0, 4200.0), 0.012), 1.0 + 0.012 * i) for i in range(9)]
    irons = [(0.32, ring(b, 0.9, b.about(311.0) * (1.0 + 0.11 * i), 0.14, (1.0, 2.31, 3.87, 6.2)), 1.0 + 0.02 * i) for i in range(4)]
    return echoed(b, mix(s, (0.55, grind), (0.6, dread), (1.0, thump(b, 0.7, 120.0, 34.0, 0.15), 0.7), *spears, *irons,
                         (1.0, thump(b, 1.6, 170.0, 24.0, 0.32), 1.0)), 2.6, 0.4, 1900.0)


def kido_lances(b):
    """Senjū Kōten Taihō: lights gathering one by one, all let go, and the burst they make together."""
    s = 3.6
    lights = [(0.4, ring(b, 0.7, b.about(880.0) * 2.0 ** (i / 6.0), 0.16, (1.0, 2.01, 3.02)), 0.055 * i) for i in range(14)]
    swell = even(choir(glide(1.0, (0.0, b.about(220.0)), (0.9, 660.0), (1.0, 700.0)), bright=0.8)) * line(1.0, (0.0, 0.0), (0.88, 0.8), (1.0, 0.0))
    flying = even(band(b.noise(0.6), 3400.0, 1.2)) * line(0.6, (0.0, 0.0), (0.12, 1.0), (0.5, 0.5), (0.6, 0.0)) * flutter(0.6, (0.0, 26.0), (0.6, 60.0))
    burst = warm(even(under(b.noise(2.0), [(0.0, 7500.0), (0.3, 1900.0), (2.0, 130.0)], 1.1)), 2.6) * fall(2.0, 0.26)
    return echoed(b, mix(s, *lights, (0.5, swell), (0.55, flying, 0.88), (0.95, burst, 1.4), (1.0, thump(b, 1.6, 150.0, 30.0, 0.3), 1.4),
                         (0.35, glass(b, 1.8, 1800.0, 6400.0, 26, 0.16), 1.42)), 2.6, 0.38, 3200.0)


def kido_pyre(b):
    """Ittō Kasō: embers drawn in under the feet, and a blade of fire as tall as a house."""
    s = 3.6
    embers = crackle(b, 0.8, 90.0, 0.004, 2600.0) * line(0.8, (0.0, 0.2), (0.7, 1.0), (0.8, 0.0))
    draw = even(under(b.noise(0.75), [(0.0, 200.0), (0.7, 1500.0)])) * line(0.75, (0.0, 0.0), (0.68, 1.0), (0.75, 0.0))
    return echoed(b, mix(s, (0.45, embers), (0.5, draw), (0.95, fire(b, 2.6, 260.0, 2400.0, 0.5), 0.7), (1.0, thump(b, 1.8, 140.0, 27.0, 0.36), 0.7),
                         (0.5, crack(b, 0.14, 1700.0, 0.016), 0.7), (0.35, crackle(b, 2.4, 160.0, 0.004, 3000.0) * fall(2.4, 0.7), 0.75)), 2.4, 0.34, 2400.0)


def kido_songs(b):
    """Bankin's first song: cloth drawn tight, over a low hum of voices that waits for the rest."""
    s = 3.0
    cloth = [(0.5, even(band(b.noise(0.22), b.chance.uniform(900.0, 1900.0), 1.1)) * line(0.22, (0.0, 0.0), (0.16, 1.0), (0.22, 0.0)), 0.13 * i)
             for i in range(5)]
    hum = even(sum(choir(np.full(int(2.6 * RATE), b.about(hertz)), bright=0.45) for hertz in (98.0, 146.8, 196.0)))
    hum *= line(2.6, (0.0, 0.0), (0.5, 1.0), (2.0, 0.8), (2.6, 0.0)) * flutter(2.6, (0.0, 4.0), (2.6, 7.0), deep=0.3)
    return echoed(b, mix(s, *cloth, (0.6, hum), (0.7, thump(b, 0.5, 170.0, 60.0, 0.08), 0.62),
                         (0.3, ring(b, 1.6, b.about(392.0), 0.4, (1.0, 2.0, 3.01)), 0.62)), 1.6, 0.36, 3200.0)


def kido_dragons(b):
    """Goryūtenmetsu: the ground groans and splits, and five throats open one upon another."""
    s = 4.6
    groan = even(under(over(b.noise(1.05), 35.0), [(0.0, 90.0), (1.0, 420.0)])) * line(1.05, (0.0, 0.0), (0.95, 1.0), (1.05, 0.1))
    groan *= flutter(1.05, (0.0, 9.0), (1.05, 24.0), deep=0.6)
    throats = []
    for i in range(5):
        low = b.about(74.0) * (1.0 + 0.13 * i)
        cry = choir(glide(2.4, (0.0, low * 0.8), (0.25, low * 2.1), (1.0, low * 1.6), (2.4, low * 0.6)), bright=1.1)
        cry = warm(even(under(cry, [(0.0, 400.0), (0.25, 2600.0), (2.4, 260.0)])), 2.4) * line(2.4, (0.0, 0.0), (0.12, 1.0), (1.1, 0.6), (2.4, 0.0))
        throats.append((0.34, cry * flutter(2.4, (0.0, 22.0 + 3.0 * i), (2.4, 13.0), deep=0.4), 1.0 + 0.09 * i))
    rocks = [(0.5, crack(b, 0.16, b.chance.uniform(500.0, 1900.0), 0.02), 1.0 + b.chance.uniform(0.0, 0.5)) for _ in range(9)]
    return echoed(b, mix(s, (0.7, groan), *throats, *rocks, (1.0, thump(b, 2.0, 130.0, 22.0, 0.42), 1.0)), 3.0, 0.42, 2200.0)


def kido_bind(b):
    """A Bakudō closing: one, two, three, and held."""
    s = 0.9
    ticks = [(0.35 + 0.1 * i, ring(b, 0.25, b.about(980.0) * (1.0 + 0.26 * i), 0.045, (1.0, 2.4, 4.1)), 0.055 * i) for i in range(4)]
    hold = even(choir(np.full(int(0.65 * RATE), b.about(233.0)), bright=0.7)) * fall(0.65, 0.13, 0.01)
    return echoed(b, mix(s, *ticks, (0.5, hold, 0.2), (0.7, thump(b, 0.4, 190.0, 70.0, 0.06), 0.2)), 0.8, 0.26)


def kido_ward(b):
    """A wall of nothing, set down hard between two people."""
    s = 1.5
    chord = sum(even(sine(np.full(int(1.3 * RATE), b.about(hertz, 0.002)))) * loud
                for hertz, loud in ((392.0, 1.0), (587.3, 0.8), (784.0, 0.6), (1174.7, 0.35)))
    chord = even(chord) * fall(1.3, 0.28, 0.03) * flutter(1.3, (0.0, 6.0), (1.3, 6.0), deep=0.25)
    return echoed(b, mix(s, (0.55, chord, 0.03), (0.85, thump(b, 0.5, 170.0, 58.0, 0.09)), (0.35, ring(b, 1.0, b.about(1570.0), 0.18)),
                         (0.2, glass(b, 1.1, 2300.0, 5600.0, 9, 0.08))), 1.2, 0.34, 5000.0)


def denreishinki(b):
    """The soul pager: a cheap telephone that knows where the monsters are."""
    s = 0.62
    out = np.zeros(int(s * RATE))
    for at, hertz in ((0.0, 1174.7), (0.1, 1568.0), (0.28, 1174.7), (0.38, 1568.0)):
        beep = np.tanh(3.0 * sine(np.full(int(0.085 * RATE), hertz))) * line(0.085, (0.0, 0.0), (0.004, 1.0), (0.07, 0.8), (0.085, 0.0))
        out[int(at * RATE):int(at * RATE) + len(beep)] += beep
    return even(band(out, 2000.0, 1.2))


# ---- The list ----

# The file, its maker, how many of it there are, and how loud its loudest half second is, in decibels under the most. The
# game's own are about -18 for an explosion, -16 for a Warden's boom, -21 for a sword's sweep and -22 for a fireball.

# ---- The festival ----

def firework_rise(b):
    """A rocket on its way up: a thin whistle that wavers, in a hiss."""
    long = 1.25
    t = times(long)
    pitch = glide(long, (0.0, b.about(900.0)), (0.5, b.about(1750.0)), (long, b.about(2300.0))) * (1.0 + 0.012 * np.sin(2 * np.pi * 17.0 * t))
    return mix(long + 0.1, (0.5, crack(b, 0.1, 700.0, 0.02)), (0.3, sine(pitch) * line(long, (0.0, 0.0), (0.12, 1.0), (long, 0.0))),
               (0.45, even(band(b.noise(long), [(0.0, 1400.0), (long, 4200.0)], 0.7)) * line(long, (0.0, 0.9), (0.5, 0.5), (long, 0.0))))


def firework_boom(b):
    """One bursting far up: a blow in the chest, its crack, and the sky giving it back."""
    blow = mix(1.1, (1.0, thump(b, 1.0, b.about(120.0), b.about(38.0), 0.17)), (0.55, crack(b, 0.3, b.about(900.0), 0.035)),
               (0.5, even(under(b.noise(1.0), 420.0)) * fall(1.0, 0.11)))
    return echoed(b, warm(blow, 1.8), 2.0, 0.55, 1300.0, 0.05)


def firework_crackle(b):
    """Stars that go out with a rattle."""
    long = 1.5
    return mix(long, (1.0, crackle(b, long, 120.0, 0.005, b.about(3000.0)) * line(long, (0.0, 0.3), (0.3, 1.0), (long, 0.0))),
               (0.5, crackle(b, long, 46.0, 0.014, 1300.0) * line(long, (0.0, 0.2), (0.4, 1.0), (long, 0.0))))


def ride_whistle(b):
    """Two fingers in the mouth: one short, one that climbs and hangs, for whoever listens for it far off."""
    def blown(seconds, *points):
        t = times(seconds)
        pitch = glide(seconds, *points) * (1.0 + 0.006 * np.sin(2 * np.pi * 24.0 * t))
        loud = line(seconds, (0.0, 0.0), (0.02, 1.0), (seconds * 0.75, 0.9), (seconds, 0.0))
        return mix(seconds, (1.0, sine(pitch) * loud), (0.12, sine(pitch * 2.0) * loud), (0.1, even(band(b.noise(seconds), 2600.0, 0.8)) * loud))

    low = b.about(1500.0)
    return echoed(b, mix(0.9, (0.9, blown(0.16, (0.0, low * 0.9), (0.16, low * 1.25))),
                         (1.0, np.concatenate([np.zeros(int(0.22 * RATE)), blown(0.5, (0.0, low), (0.16, low * 1.6), (0.34, low * 1.62), (0.5, low * 1.2))]))), 0.7, 0.18, 4200.0)


def taiko(b, high=118.0, low=58.0, half=0.16):
    """A great drum struck in the middle of its skin."""
    return mix(0.9, (1.0, thump(b, 0.9, b.about(high), b.about(low), half)), (0.35, sine(np.full(int(0.5 * RATE), low * 2.3)) * fall(0.5, 0.06)),
               (0.3, crack(b, 0.08, 480.0, 0.01)))


def taiko_rim(b):
    """The same struck on its wooden rim."""
    return mix(0.25, (0.8, crack(b, 0.12, b.about(1700.0), 0.009)), (0.6, sine(np.full(int(0.2 * RATE), b.about(620.0))) * fall(0.2, 0.014)))


def owl_hoot(b):
    """A giant owl: one short call and a long one that sinks, soft as blown over a great bottle, with the breath in it."""
    low = b.about(168.0)

    def called(seconds, *points):
        t = times(seconds)
        pitch = glide(seconds, *points) * (1.0 + 0.008 * np.sin(2 * np.pi * 7.0 * t))
        loud = line(seconds, (0.0, 0.0), (0.06, 1.0), (seconds * 0.7, 0.85), (seconds, 0.0))
        tone = sine(pitch) + 0.3 * sine(pitch * 2.0) + 0.14 * sine(pitch * 3.0)
        return mix(seconds, (1.0, tone * loud), (0.3, even(band(b.noise(seconds), low * 3.0, 0.8)) * loud))

    return echoed(b, mix(1.5, (0.8, called(0.3, (0.0, low * 0.92), (0.1, low * 1.08), (0.3, low))),
                         (1.0, called(1.0, (0.0, low * 0.95), (0.14, low * 1.12), (0.6, low), (1.0, low * 0.8)), 0.42)), 1.1, 0.3, 1800.0)


def owl_snore(b):
    """He breathes in with a rattle, and out with a small whistle."""
    t = times(0.9)
    rattle = 0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(line(0.9, (0.0, 20.0), (0.9, 29.0))) / RATE)
    loud = line(0.9, (0.0, 0.0), (0.5, 0.8), (0.8, 1.0), (0.9, 0.0))
    into = even(under(saw(np.full(len(t), b.about(74.0)), 0.8), 620.0)) * rattle * loud
    breath = even(band(b.noise(0.9), [(0.0, 380.0), (0.9, 620.0)], 0.7)) * loud
    out = sine(glide(0.9, (0.0, b.about(620.0)), (0.9, 430.0))) * line(0.9, (0.0, 0.0), (0.2, 1.0), (0.9, 0.0))
    puff = even(band(b.noise(0.9), 900.0, 1.0)) * line(0.9, (0.0, 0.0), (0.15, 1.0), (0.9, 0.0))
    return echoed(b, mix(2.2, (1.0, into), (0.4, breath), (0.16, out, 1.15), (0.35, puff, 1.15)), 0.5, 0.15, 2200.0)


def festival_don(b):
    return echoed(b, taiko(b), 0.7, 0.25, 900.0)


def festival_ka(b):
    return echoed(b, taiko_rim(b), 0.4, 0.2, 3000.0)


def flute(b, pitch, seconds):
    """A flute of bamboo: a clear tone with breath in it, that shakes once it is held."""
    t = times(seconds)
    shake = 1.0 + 0.007 * np.sin(2 * np.pi * 5.6 * t) * np.clip((t - 0.16) * 6.0, 0.0, 1.0)
    bend = 1.0 - 0.03 * 0.5 ** (t / 0.018)
    at = pitch * shake * bend
    tone = sine(at) + 0.28 * sine(at * 2.0) + 0.1 * sine(at * 3.0)
    breath = even(band(b.noise(seconds), pitch * 1.6, 0.6))
    end = min(0.05, seconds / 4)
    return (tone + 0.16 * breath) * line(seconds, (0.0, 0.0), (0.025, 1.0), (seconds - end, 0.72), (seconds, 0.0))


def festival_music(b):
    """
    Eight seconds of a festival band, a tune of our own in two halves that follow each other in any order: a flute over a great
    drum, its rim and a small bell. Sixteen beats, each 10 of the game's ticks, so that one begins as the last ends.
    """
    d5, e5, g5, a5, h5, d6 = 587.3, 659.3, 784.0, 880.0, 987.8, 1174.7
    tune = (((a5, 1), (a5, 1), (h5, 1), (a5, 1), (g5, 2), (e5, 2), (g5, 1), (a5, 1), (g5, 1), (e5, 1), (d5, 4),
             (d5, 1), (e5, 1), (g5, 1), (a5, 1), (h5, 2), (a5, 2), (g5, 1), (a5, 1), (h5, 1), (d6, 1), (a5, 4)),
            ((d6, 2), (h5, 2), (a5, 1), (h5, 1), (a5, 1), (g5, 1), (a5, 2), (e5, 2), (g5, 4),
             (e5, 1), (g5, 1), (a5, 1), (h5, 1), (a5, 2), (g5, 2), (e5, 1), (d5, 1), (e5, 1), (g5, 1), (g5, 4)))[b.variant - 1]
    half, layers, at = 0.25, [], 0
    for pitch, long in tune:
        layers.append((0.34, flute(b, pitch, long * half - 0.015), at * half))
        at += long
    for bar in range(4):
        for beat in (0, 3, 4) + ((6, 7) if bar == 3 else ()):
            layers.append((0.8 if beat in (0, 4) else 0.55, taiko(b), (bar * 8 + beat) * half))
        for beat in (2, 6) if bar != 3 else (1, 2, 5):
            layers.append((0.34, taiko_rim(b), (bar * 8 + beat) * half))
        for beat in range(8):
            layers.append((0.1 if beat % 2 == 0 else 0.055, ring(b, 0.22, 2350.0, 0.035 if beat % 2 else 0.07), (bar * 8 + beat) * half))
    return mix(8.0, *layers)


# ---- To dance to ----
#
# Four tunes of our own, each of four bars that go round without an end. A bar is four beats of ten of the game's ticks, so two seconds, and a sound of its own, which
# the game starts as the last is over: so music and feet stay together, and it is over soon after the dance. What still rings at a bar's end rings on into the next.

BAR, EIGHTH = 2.0, 0.25


def note(key):
    """The pitch of a key of a piano, where 69 is the A of 440."""
    return 440.0 * 2.0 ** ((key - 69) / 12.0)


def tune(bar, voice, loud):
    """Layers for (key, eighths) in turn, each sung by voice(key, seconds); none for the key 0."""
    layers, at = [], 0
    for key, long in bar:
        if key:
            layers.append((loud, voice(key, long * EIGHTH), at * EIGHTH))
        at += long
    return layers


def held_tone(pitch, seconds):
    return np.full(int(seconds * RATE), pitch)


def plucked(b, key, seconds, half=0.14, bright=0.55):
    """A string that is plucked, its high tones dying first."""
    t, out = times(seconds), 0.0
    for n in range(1, 9):
        out = out + np.sin(2 * np.pi * note(key) * n * 1.0006 ** n * t) * bright ** (n - 1) * 0.5 ** (t / (half / (0.6 + 0.4 * n)))
    return even(out * np.minimum(1.0, t / 0.003))


def hat(b, half=0.016):
    return even(over(b.noise(half * 9.0), 7500.0)) * fall(half * 9.0, half, 0.001)


def clap(b):
    """A few hands, not quite at once."""
    return mix(0.3, *[(0.6, crack(b, 0.1, b.about(1500.0), 0.011), at) for at in (0.0, 0.011, 0.021)], (0.7, even(band(b.noise(0.22), 1700.0, 0.9)) * fall(0.22, 0.035), 0.026))


def kick(b):
    return mix(0.35, (1.0, thump(b, 0.34, 165.0, 47.0, 0.075)), (0.16, crack(b, 0.03, 2200.0, 0.004)))


def dance_disco(b):
    """A beat on every foot, a bass that hops, and a bright voice over it."""
    bar = b.variant - 1
    root, third, fifth = ((45, 48, 52), (41, 45, 48), (48, 52, 55), (43, 47, 50))[bar]
    song = (((76, 1), (0, 1), (76, 1), (74, 1), (72, 2), (69, 2)), ((69, 1), (72, 1), (77, 2), (76, 1), (74, 1), (72, 2)),
            ((67, 1), (72, 1), (76, 2), (79, 2), (76, 2)), ((74, 2), (71, 1), (74, 1), (79, 1), (77, 1), (74, 1), (71, 1)))[bar]
    layers = [(0.95, kick(b), beat * 0.5) for beat in range(4)] + [(0.5, clap(b), at) for at in (0.5, 1.5)]
    for each in range(8):
        layers.append((0.13 if each % 2 else 0.07, hat(b, 0.045 if each % 2 else 0.014), each * EIGHTH))
        low = held_tone(note(root - 12 + 12 * (each % 2)), 0.23)
        layers.append((0.5, warm(under(saw(low, 0.8, 12), 800.0), 1.5) * fall(0.23, 0.13, 0.004), each * EIGHTH))
        if each % 2:
            layers += [(0.085, saw(held_tone(note(key + 12), 0.2), 0.8) * fall(0.2, 0.06, 0.004), each * EIGHTH) for key in (root, third, fifth)]

    def voice(key, seconds):
        shake = 1.0 + 0.006 * np.sin(2 * np.pi * 5.5 * times(seconds))
        return under(choir(note(key) * shake, bright=0.85), 3200.0) * line(seconds, (0.0, 0.0), (0.012, 1.0), (seconds * 0.6, 0.65), (seconds - 0.03, 0.4), (seconds, 0.0))
    return echoed(b, mix(2.5, *layers, *tune(song, voice, 0.34)), 0.35, 0.1, 4000.0)


def dance_bounce(b):
    """A silly one: a fat horn on the beat, strings that answer it, a block of wood, and someone who whistles."""
    bar = b.variant - 1
    root, chord = ((36, (64, 67, 72)), (41, (65, 69, 72)), (43, (65, 67, 71)), (36, (64, 67, 72)))[bar]
    song = (((79, 1), (76, 1), (79, 1), (76, 1), (72, 1), (76, 1), (79, 2)), ((81, 1), (77, 1), (81, 1), (77, 1), (72, 1), (77, 1), (81, 2)),
            ((83, 1), (79, 1), (77, 1), (79, 1), (74, 1), (77, 1), (79, 1), (77, 1)), ((76, 1), (79, 1), (84, 2), (79, 1), (76, 1), (72, 2)))[bar]
    layers = []
    for beat in range(4):
        low = held_tone(note(root + 12 - (5 if beat % 2 else 0)), 0.32)
        layers.append((0.85, (sine(low) + 0.5 * sine(low * 2.0) + 0.3 * sine(low * 3.0) + 0.14 * sine(low * 4.0)) * line(0.32, (0.0, 0.0), (0.02, 1.0), (0.2, 0.6), (0.32, 0.0)), beat * 0.5))
        layers += [(0.17, plucked(b, key, 0.3, 0.07), beat * 0.5 + EIGHTH) for key in chord]
        layers.append((0.35 if beat % 2 else 0.5, kick(b), beat * 0.5))
        if beat % 2:
            layers.append((0.34, sine(held_tone(b.about(980.0, 0.01), 0.12)) * fall(0.12, 0.016), beat * 0.5))
    if bar == 3:
        layers += [(0.3, sine(held_tone(pitch, 0.12)) * fall(0.12, 0.016), at) for pitch, at in ((1250.0, 1.5), (980.0, 1.625), (780.0, 1.75))]

    def whistle(key, seconds):
        t = times(seconds)
        pitch = note(key) * (1.0 - 0.06 * 0.5 ** (t / 0.02)) * (1.0 + 0.008 * np.sin(2 * np.pi * 6.0 * t))
        return (sine(pitch) + 0.12 * sine(pitch * 2.0) + 0.05 * even(band(b.noise(seconds), note(key) * 1.3, 0.5))) * line(seconds, (0.0, 0.0), (0.02, 1.0), (seconds * 0.55, 0.8), (seconds * 0.9, 0.0), (seconds, 0.0))
    return echoed(b, mix(2.4, *layers, *tune(song, whistle, 0.36)), 0.3, 0.1, 3000.0)


def dance_lantern(b):
    """A summer's evening: a flute, a harp that lies on the floor, and a great drum not far off."""
    bar = b.variant - 1
    song = (((74, 2), (76, 1), (79, 1), (81, 3), (79, 1)), ((81, 1), (83, 1), (81, 1), (79, 1), (76, 4)),
            ((79, 2), (81, 1), (83, 1), (86, 3), (83, 1)), ((81, 1), (79, 1), (76, 1), (79, 1), (74, 4)))[bar]
    harp = ((50, 57, 62, 64, 67, 64, 62, 57), (52, 59, 64, 67, 71, 67, 64, 59), (43, 50, 59, 62, 67, 62, 59, 50), (45, 52, 57, 64, 62, 57, 50, 57))[bar]
    layers = [(0.8, taiko(b), 0.0), (0.55, taiko(b), 1.0), (0.5, taiko(b), 1.25)] + [(0.3, taiko_rim(b), at) for at in (0.5, 1.5)]
    layers += [(0.3, plucked(b, key, 0.9, 0.2, 0.5), each * EIGHTH) for each, key in enumerate(harp)]
    layers += [(0.07, ring(b, 0.3, 2350.0, 0.08), beat * 0.5) for beat in range(4)]
    return echoed(b, mix(2.7, *layers, *tune(song, lambda key, seconds: flute(b, note(key), seconds - 0.012), 0.33)), 0.6, 0.16, 2500.0)


def dance_rock(b):
    """Loud strings, and a drum that is hit as hard as it will bear."""
    bar = b.variant - 1
    riff = (((40, 1), (40, 1), (43, 1), (40, 1), (45, 2), (43, 2)), ((40, 1), (40, 1), (43, 1), (40, 1), (38, 2), (40, 2)),
            ((45, 1), (45, 1), (48, 1), (45, 1), (50, 2), (48, 2)), ((47, 1), (47, 1), (45, 1), (43, 1), (40, 4)))[bar]
    layers = [(0.95, kick(b), at) for at in ((0.0, 0.75, 1.0) if bar != 3 else (0.0, 0.5, 1.0))]
    for at in (0.5, 1.5) if bar != 3 else (0.5, 1.5, 1.75):
        layers.append((0.75, mix(0.3, (0.7, thump(b, 0.2, 260.0, 170.0, 0.035)), (0.8, even(band(b.noise(0.28), 2600.0, 1.4)) * fall(0.28, 0.045))), at))
    layers += [(0.1, hat(b, 0.02), each * EIGHTH) for each in range(8)]

    def strings(key, seconds):
        long = seconds + 0.02
        loud = saw(held_tone(note(key), long), 0.95) + saw(held_tone(note(key + 7) * 1.002, long), 0.95) + 0.8 * saw(held_tone(note(key + 12) * 0.998, long), 0.95)
        return over(under(warm(loud, 3.5), 3000.0, 1.5), 90.0) * line(long, (0.0, 0.0), (0.006, 1.0), (long * 0.7, 0.75), (long - 0.03, 0.5), (long, 0.0))

    def high(key, seconds):
        shake = 1.0 + 0.008 * np.sin(2 * np.pi * 6.0 * times(seconds)) * np.clip((times(seconds) - 0.1) * 8.0, 0.0, 1.0)
        return under(warm(saw(note(key) * shake, 0.95), 3.0), 3800.0) * line(seconds, (0.0, 0.0), (0.01, 1.0), (seconds - 0.04, 0.7), (seconds, 0.0))
    solo = (((0, 8),), ((0, 4), (71, 1), (74, 1), (76, 2)), ((0, 8),), ((74, 1), (71, 1), (69, 1), (67, 1), (64, 4)))[bar]
    return echoed(b, mix(2.4, *layers, *tune(riff, strings, 0.42), *tune(solo, high, 0.24)), 0.4, 0.12, 3500.0)


def camera_click(b):
    """A camera: its mirror slaps up, a breath of light, and it slaps down again as the film is drawn on."""
    s = 0.5
    up = mix(0.12, (0.9, crack(b, 0.05, 3200.0, 0.006)), (0.6, ring(b, 0.1, b.about(1900.0), 0.014)), (0.5, thump(b, 0.08, 320.0, 140.0, 0.012)))
    down = mix(0.14, (0.8, crack(b, 0.06, 2300.0, 0.009)), (0.5, ring(b, 0.12, b.about(1450.0), 0.018)), (0.7, thump(b, 0.1, 260.0, 110.0, 0.016)))
    film = even(band(b.noise(0.26), [(0.0, 1500.0), (0.26, 3600.0)], 0.5)) * flutter(0.26, (0.0, 62.0), (0.26, 80.0), deep=0.9) * line(0.26, (0.0, 0.0), (0.03, 1.0), (0.2, 0.7), (0.26, 0.0))
    return echoed(b, mix(s, (0.9, up), (0.9, down, 0.085), (0.3, film, 0.17)), 0.35, 0.12, 6000.0)


def camera_count(b):
    """A small beep, as it counts."""
    tone = sine(np.full(int(0.16 * RATE), 1046.5)) + 0.25 * sine(np.full(int(0.16 * RATE), 2093.0))
    return mix(0.2, (0.8, tone * line(0.16, (0.0, 0.0), (0.006, 1.0), (0.09, 0.8), (0.16, 0.0))))


SOUNDS = {
    "zanpakuto/release": (shikai_release, 2, -20.0),
    "zanpakuto/bankai": (bankai_release, 2, -15.0),
    "zanpakuto/seal": (zanpakuto_seal, 2, -25.0),
    "zanpakuto/whisper": (zanpakuto_whisper, 3, -29.0),
    "zanpakuto/jinzen": (jinzen, 1, -28.0),
    "getsuga/gather": (getsuga_gather, 2, -24.0),
    "getsuga/fire": (getsuga_fire, 3, -18.5),
    "step/flash_step": (flash_step, 4, -25.0),
    "step/sonido": (sonido, 4, -22.0),
    "step/hirenkyaku": (hirenkyaku, 3, -27.0),
    "cero/charge": (cero_charge, 2, -20.0),
    "cero/fire": (cero_fire, 3, -15.5),
    "cero/gran_rey": (gran_rey_cero_fire, 2, -14.5),
    "cero/bala": (bala, 4, -22.0),
    "quincy/draw": (cross_draw, 2, -28.0),
    "quincy/charged": (cross_charged, 1, -28.0),
    "quincy/pfeil_fire": (heilig_pfeil_fire, 4, -24.0),
    "quincy/pfeil_hit": (heilig_pfeil_hit, 4, -27.0),
    "quincy/licht_regen": (licht_regen, 2, -21.0),
    "quincy/blut": (blut, 2, -25.0),
    "quincy/seele_schneider": (seele_schneider, 2, -25.0),
    "quincy/letzt_stil": (letzt_stil, 1, -18.0),
    "quincy/vollstandig": (vollstandig, 1, -19.0),
    "hollow/hierro": (hierro, 4, -26.0),
    "hollow/mask": (hollow_mask, 2, -21.0),
    "hollow/resurreccion": (resurreccion, 2, -16.0),
    "hollow/garganta": (garganta, 2, -18.0),
    "hollow/pounce": (pounce, 3, -20.0),
    "hollow/regrow": (regrow, 2, -21.0),
    "hollow/crown": (crowned, 1, -15.0),
    "hollow/astado_gather": (astado_gather, 2, -18.0),
    "hollow/kneels": (kneels, 2, -20.0),
    "hollow/pack_call": (pack_call, 2, -19.0),
    "gift/web": (gift_web, 2, -23.0),
    "gift/screech": (gift_screech, 2, -18.0),
    "gift/sting": (gift_sting, 2, -21.0),
    "gift/quake": (gift_quake, 2, -17.5),
    "gift/breath": (gift_breath, 2, -21.0),
    "gift/hunt": (gift_hunt, 2, -19.0),
    "gift/pulse": (gift_pulse, 2, -23.0),
    "gift/skin": (gift_skin, 2, -23.0),
    "soul/reiatsu_release": (reiatsu_release, 2, -21.0),
    "soul/denreishinki": (denreishinki, 1, -21.0),
    "kido/gather": (kido_gather, 2, -27.0),
    "kido/sho": (kido_sho, 2, -23.0),
    "kido/byakurai": (kido_byakurai, 3, -20.5),
    "kido/shakkaho": (kido_shakkaho, 3, -20.0),
    "kido/sokatsui": (kido_sokatsui, 3, -19.5),
    "kido/tenran": (kido_tenran, 2, -21.0),
    "kido/raikoho": (kido_raikoho, 2, -16.5),
    "kido/raiho": (kido_raiho, 2, -14.5),
    "kido/pillars": (kido_pillars, 2, -19.0),
    "kido/coffin": (kido_coffin, 2, -15.0),
    "kido/lances": (kido_lances, 2, -15.5),
    "kido/pyre": (kido_pyre, 2, -15.0),
    "kido/songs": (kido_songs, 2, -19.0),
    "kido/dragons": (kido_dragons, 2, -14.0),
    "kido/bind": (kido_bind, 3, -24.0),
    "kido/ward": (kido_ward, 2, -23.0),
    "festival/rise": (firework_rise, 3, -25.0),
    "festival/boom": (firework_boom, 4, -13.0),
    "festival/crackle": (firework_crackle, 2, -20.0),
    "festival/don": (festival_don, 2, -17.0),
    "festival/ka": (festival_ka, 2, -20.0),
    "festival/music": (festival_music, 2, -21.0),
    "ride/whistle": (ride_whistle, 2, -20.0),
    "story/owl_hoot": (owl_hoot, 2, -15.0),
    "story/owl_snore": (owl_snore, 2, -21.0),
    "camera/click": (camera_click, 2, -21.0),
    "camera/count": (camera_count, 1, -23.0),
    "dance/disco": (dance_disco, 4, -21.0),
    "dance/bounce": (dance_bounce, 4, -21.0),
    "dance/lantern": (dance_lantern, 4, -21.0),
    "dance/rock": (dance_rock, 4, -21.0),
}


def loudness(sound):
    """The loudness of its loudest half second to the ear, which hears little of the lowest and highest tones."""
    heard = band(sound, 1500.0, 2.2)
    power = np.concatenate([[0.0], np.cumsum(heard ** 2)])
    span = min(len(sound), RATE // 2)
    return 10.0 * np.log10(max(1e-12, (power[span:] - power[:-span]).max() / (RATE // 2)))


def finished(sound, decibels):
    """Rid of what only strains a speaker, as loud as asked, its peaks held under the most, and its end faded."""
    sound = over(sound, 28.0)
    sound = sound * 10.0 ** ((decibels - loudness(sound)) / 20.0)
    peak = np.abs(sound).max()
    if peak > 0.89:
        # Over the most, the peaks alone are bent down; what lies under two thirds of it is left as it is.
        knee = 0.6
        big = np.abs(sound) > knee
        sound[big] = np.sign(sound[big]) * (knee + (0.89 - knee) * np.tanh((np.abs(sound[big]) - knee) / (0.89 - knee)))
    loud = np.nonzero(np.abs(sound) > 0.0008)[0]
    sound = sound[:loud[-1] + 1]
    end = min(len(sound), RATE // 20)
    sound[-end:] *= np.linspace(1.0, 0.0, end)
    return sound


def write(name, sound):
    path = ASSETS / "sounds" / (name + ".ogg")
    path.parent.mkdir(parents=True, exist_ok=True)
    data = (np.clip(sound, -1.0, 1.0) * 32767.0).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(path)],
                   input=data, check=True)
    return path.stat().st_size


def main():
    only = [word for word in sys.argv[1:] if not word.startswith("-")]
    total = 0
    for name, (maker, count, decibels) in SOUNDS.items():
        if only and not any(word in name or word in maker.__name__ for word in only):
            continue
        for i in range(1, count + 1):
            sound = finished(maker(Bench(name, i)), decibels)
            size = write("%s%d" % (name, i), sound)
            total += size
            print("%-28s %4.2f s  peak %.2f  loud %.1f dB  %4.1f KB" % (
                "%s%d" % (name, i), len(sound) / RATE, np.abs(sound).max(), loudness(sound), size / 1024.0))
    print("%.0f KB" % (total / 1024.0))


main()
