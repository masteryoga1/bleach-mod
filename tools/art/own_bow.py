"""The spirit bows that Quincy make up themselves: eight bows, what hangs on them, and six arrows, on a bow and in flight, each
drawn in greys on a sheet of its own for the game to colour and lay over each other. They are named as in BowDesign.java, and the
little model of each sheet is written here too. A bow's picture lies as a vanilla bow's does: u runs along the arrow to the upper
right, v along the bow, 0 at the grip."""
import json

from own_sword import curve, grey, pixels, taper, within
from paint import Canvas

SIZE = 32
SHAPES = ("long", "moon", "wing", "star", "thorn", "web", "crystal", "heart")
CHARMS = ("gem", "cross", "feather", "ribbon", "flower")
ARROWS = ("needle", "feather", "bolt", "star", "heart", "leaf")

# For each bow where its string is tied: u, and how far from the grip on either side.
TIPS = {"long": (18.6, 18.4), "moon": (16.4, 17.0), "wing": (17.6, 15.6), "star": (18.8, 16.6), "thorn": (18.4, 17.0),
        "web": (17.0, 18.0), "crystal": (18.2, 17.4), "heart": (16.6, 14.6)}


def near(points, steps=120):
    """For each pixel the nearest place on a bend: how far along it (0 to 1) and how far off, more than 0 on the far side."""
    line = list(curve(points, steps))
    for x, y, u, v in pixels():
        t, cu, cv, _, _ = min(line, key=lambda at: (at[1] - u) * (at[1] - u) + (at[2] - v) * (at[2] - v))
        gap = ((cu - u) * (cu - u) + (cv - v) * (cv - v)) ** 0.5
        yield x, y, u, v, t, gap if u > cu else -gap


def both(points):
    """The same bend on either side of the grip, each pixel once."""
    for side in (1, -1):
        for x, y, u, v, t, off in near([(a, side * b) for a, b in points]):
            if v * side >= 0:
                yield x, y, u, abs(v), t, off


def segment(u, v, au, av, bu, bv):
    """How far a place is from a straight line between two others."""
    du, dv = bu - au, bv - av
    t = max(0.0, min(1.0, ((u - au) * du + (v - av) * dv) / (du * du + dv * dv)))
    return ((au + t * du - u) ** 2 + (av + t * dv - v) ** 2) ** 0.5


# The bend of each bow, from the grip to the tip, and how wide it is on the far side and on the near one.
BENDS = {
    "long": (((25.6, 0.0), (25.4, 12.0), (18.2, 18.6)), lambda t: (1.1 * taper(t, 0.5) + 0.35, 1.0 * taper(t, 0.5) + 0.35)),
    "moon": (((26.6, 0.0), (27.0, 12.5), (15.8, 17.4)), lambda t: (1.5 * taper(t, 0.35) + 0.15, 3.6 * taper(t, 0.15) + 0.2)),
    "wing": (((24.8, 0.0), (25.0, 9.5), (17.2, 15.8)), lambda t: (1.1, 0.8)),
    "star": (((24.8, 0.0), (24.0, 10.0), (18.6, 16.8)), lambda t: (0.9, 0.9)),
    "thorn": (((25.4, 0.0), (26.0, 11.0), (18.0, 17.4)), lambda t: (1.0, 0.9)),
    "web": (((26.4, 0.0), (27.0, 13.0), (16.6, 18.4)), lambda t: (1.0 * taper(t, 0.7) + 0.3, 0.6)),
    "crystal": (((25.0, 0.0), (25.0, 10.5), (18.0, 17.4)), lambda t: (0.7, 0.7)),
    "heart": (((22.0, 0.0), (36.0, 9.0), (16.2, 14.9)), lambda t: (1.35 * taper(t, 0.75) + 0.3, 1.1 * taper(t, 0.75) + 0.25)),
}

# Feathers, spikes, thorns and shards: each from where to where, and how wide at its root.
SPREAD = {
    "wing": (((24.6, 3.0), (30.6, 5.4), 1.9), ((23.9, 6.2), (30.2, 10.0), 1.9), ((22.6, 9.2), (28.4, 14.4), 1.8),
             ((20.6, 12.0), (25.2, 18.0), 1.7), ((18.4, 14.4), (20.9, 20.4), 1.5)),
    "star": (((25.0, 0.0), (32.4, 0.0), 2.6), ((24.2, 6.4), (30.4, 9.6), 2.3), ((22.0, 10.8), (26.0, 17.0), 2.0),
             ((19.0, 15.6), (18.6, 21.4), 1.5)),
    "thorn": (((25.6, 3.4), (28.6, 2.2), 1.1), ((25.0, 6.4), (28.4, 7.8), 1.2), ((23.9, 9.0), (21.2, 7.8), 1.0),
              ((23.0, 11.2), (26.2, 13.4), 1.1), ((20.6, 14.2), (22.6, 17.4), 1.0)),
    "crystal": (((23.6, 0.0), (30.8, 2.6), 2.0), ((23.0, 4.4), (29.6, 9.2), 2.2), ((21.8, 8.6), (26.4, 14.4), 2.1),
                ((19.6, 12.6), (21.6, 19.6), 1.9)),
}


def spread(shape):
    """Each pixel of what stands out of a bow's limbs: how far along it (0 to 1), how far off its middle, and how wide it is there."""
    for (au, av), (bu, bv), wide in SPREAD.get(shape, ()):
        du, dv = bu - au, bv - av
        far = (du * du + dv * dv) ** 0.5
        for x, y, u, v in pixels():
            side = 1 if v >= 0 else -1
            pu, pv = u - au, v * side - av
            t, off = (pu * du + pv * dv) / (far * far), (pv * du - pu * dv) / far
            if shape in ("wing", "crystal"):   # broadest past the middle
                broad = wide * min(1.0, 0.55 + 1.3 * t) * taper(t, 0.55)
            else:
                broad = wide * taper(t, 0.0)
            if -0.05 <= t <= 1.0 and abs(off) <= broad + 0.25:
                yield x, y, t, off, broad


def limb(shape):
    """The bow itself: dark on the side of the string, a light along the far side, and its grip."""
    c = Canvas(SIZE, SIZE)
    for x, y, t, off, broad in spread(shape):
        light = 236 - 60 * t if shape != "wing" else 190 + 60 * t
        if shape == "crystal":
            light = 246 if off < -0.2 else 176 if off > 0.7 else 214
        elif abs(off) < 0.5 and shape == "wing":
            light = 150
        elif off > broad - 0.8:
            light -= 54
        c.put(x, y, grey(light))
    points, wide = BENDS[shape]
    for x, y, u, v, t, off in both(points):
        far, by = wide(t)
        if not -by <= off <= far:
            continue
        light = 222 + 22 * off / max(far, by)
        if off < 0.75 - by:
            light = 138
        elif shape == "moon" and off < 1.4 - by:
            light = 170
        elif shape == "thorn" and int(t * 15.0 + off * 0.8) % 3 == 0:
            light = 150
        elif shape == "long" and (0.5 < t < 0.56 or 0.78 < t < 0.84):
            light = 128
        if v < 2.3:
            light = 110 if int(v * 1.5) % 2 else 160
        c.put(x, y, grey(light))
    return c


# Where the string is drawn back to, and the arrow on it, at each stage of the draw: the same for every bow.
PULLED = (15.4, 12.6, 9.8)


def light(shape, pull):
    """What shines: the string, and along the bow the reishi that runs in it."""
    c = Canvas(SIZE, SIZE)
    points, wide = BENDS[shape]
    for x, y, u, v, t, off in both(points):
        far, by = wide(t)
        if shape == "web":
            continue
        if shape == "moon":
            shines = -by + 1.3 <= off <= -by + 2.1 and 0.12 < t < 0.8
        elif shape in ("wing", "star", "crystal"):
            shines = abs(off) < 0.5 and v > 2.4
        else:
            shines = -0.35 < off < 0.4 and v > 2.4 and int(t * 22.0) % 4 != 0
        if shines:
            c.put(x, y, grey(238))
    tip, side = TIPS[shape]
    nock = PULLED[pull]
    if shape == "web":   # a net of reishi between the bow and a second bend within
        inner = ((21.4, 0.0), (21.6, 9.0), (17.0, 17.0))
        for x, y, u, v, t, off in both(inner):
            if abs(off) < 0.5:
                c.put(x, y, grey(226))
        for x, y, u, v in pixels():
            for au, av, bu, bv in ((21.6, 3.4, 26.6, 4.0), (21.3, 7.0, 25.9, 8.4), (20.4, 10.6, 24.2, 12.6), (18.9, 13.8, 20.8, 15.9)):
                if segment(u, abs(v), au, av, bu, bv) < 0.5:
                    c.put(x, y, grey(200))
    for x, y, u, v in pixels():
        if segment(u, abs(v), tip, side, nock, 0.0) < 0.52:
            c.put(x, y, grey(255))
    return c


# ---- What hangs on it ----

GEM = ((28.6, 0.0), (25.4, 2.7), (22.2, 0.0), (25.4, -2.7))


def petals(u, v, mu, mv, far, near_):
    """Whether a place is in a flower of five petals about this middle."""
    for a, b in ((1.0, 0.0), (0.309, 0.951), (-0.809, 0.588), (-0.809, -0.588), (0.309, -0.951)):
        if (u - mu - a * far) ** 2 + (v - mv - b * far) ** 2 < near_ * near_:
            return True
    return False


def charm(kind):
    c = Canvas(SIZE, SIZE)
    for x, y, u, v in pixels():
        light = None
        if kind == "gem" and within(u, v, GEM):
            light = 255 if u - 25.4 > abs(v) * 0.4 and v < 0.4 else 150 if u < 24.4 or v > 1.4 else 206
        elif kind == "flower":
            if (u - 25.2) ** 2 + v * v < 1.7:
                light = 120
            elif petals(u, v, 25.2, 0.0, 2.3, 1.75):
                light = 250 - 12 * ((u - 25.2) ** 2 + v * v) ** 0.5
        elif kind == "cross":   # straight down from the lower half of the bow
            light = hung(CROSS, x, y)
        elif kind == "feather":
            light = hung(FEATHERS, x, y)
        elif kind == "ribbon":
            light = hung(RIBBON, x, y)
        if light is not None:
            c.put(x, y, grey(light))
    return c


# Small pictures, from the pixel of the bow that they hang on: # bright, + middling, - dark.
CROSS = (23, 17, ("..-..", "..+..", "..#..", "..#..", "#####", "++#++", "..#..", "..#..", "..#..", "..+.."))
FEATHERS = (22, 17, ("..-...", "..-...", ".##.+.", ".###++", "+##.++", "+##.++", "+#+.+-", "-#+.+-", ".#-.+.", ".#..-.", ".+....", ".-...."))
RIBBON = (20, 13, ("##...##", "###.###", "#+#+#+#", ".##-##.", "..#-#..", ".##.##.", ".#+..#+", "##...##", "#....+#", "+.....+"))
LIGHTS = {"#": 248, "+": 196, "-": 130}


def hung(what, x, y):
    left, top, rows = what
    sign = rows[y - top][x - left] if 0 <= y - top < len(rows) and 0 <= x - left < len(rows[0]) else "."
    return LIGHTS.get(sign)


# ---- The arrows ----

STAR = ((4.6, 0.0), (1.4, 1.2), (1.2, 4.2), (-1.0, 1.8), (-4.0, 2.4), (-2.0, 0.0), (-4.0, -2.4), (-1.0, -1.8), (1.2, -4.2), (1.4, -1.2))


def arrow(kind, pull):
    """An arrow laid on the string, drawn back as far as that is."""
    c = Canvas(SIZE, SIZE)
    nock = PULLED[pull]
    tip = nock + 25.0
    for x, y, u, v in pixels():
        a, b = u - nock, abs(v)   # along it from the string, and off its middle
        light = None
        if -0.4 <= a <= 25.0 and b < (0.95 if kind == "needle" and 3.0 < a < 22.0 else 0.5):
            light = 255
        elif kind == "needle":
            if 15.0 < a < 25.0 and b < (25.0 - a) * 0.24:
                light = 230
        elif kind == "feather":
            if 1.0 < a < 13.5 and b < min(2.7, 0.9 + a * 0.32, (14.5 - a) * 0.9) and int(a + b * 1.1) % 4 != 0:
                light = 214 - 14 * b
            elif 20.5 < a < 25.0 and b < (25.0 - a) * 0.42:
                light = 240
        elif kind == "bolt":
            step = a % 6.0
            at = (step - 1.5) * 1.1 if step < 3.0 else (4.5 - step) * 1.1
            light = 236 if 0.0 < a < 24.0 and abs(v - at) < 0.95 else None
        elif kind == "star":
            if within(u - tip + 4.4, v, STAR):
                light = 240 - 12 * b
            elif 1.0 < a < 4.5 and b < 1.9 and abs(a - 1.0 - b) < 1.1:
                light = 210
        elif kind == "heart":
            # Two rounds behind, and a point before them.
            if (a - 18.6) ** 2 + (b - 1.9) ** 2 < 5.3 or 18.6 <= a < 24.8 and b < (24.8 - a) * 0.68:
                light = 244 - 10 * b
            elif 1.0 < a < 4.5 and b < 1.9 and abs(a - 1.0 - b) < 1.1:
                light = 210
        elif kind == "leaf":
            if 13.5 < a < 25.0 and b < min((a - 13.5) * 0.75, (25.0 - a) * 0.42, 2.9):
                light = 226 if int(a * 0.8 - b) % 3 else 180
            elif 4.0 < a < 10.0 and 0.0 < v < min((a - 4.0) * 0.9, (10.0 - a) * 0.7, 2.2):
                light = 206
        if light is not None:
            c.put(x, y, grey(light))
    return c


# An arrow in flight, sixteen along and five across, as vanilla lays its own out: its point is to the right. # as above.
FLIGHTS = {
    "needle": ("................", "..++++++++++....", "################", "..++++++++++....", "................"),
    "feather": (".++++++.........", "+++#+#++....++..", "################", "+++#+#++....++..", ".++++++........."),
    "bolt": ("...##......##...", "..####....####..", "###..##..##..###", "......####......", ".......##......."),
    "star": ("+............#..", ".+.........####.", "################", ".+.........####.", "+............#.."),
    "heart": ("+..........##...", ".+........#####.", "################", ".+........#####.", "+..........##..."),
    "leaf": ("...++...++++....", "..++++.+++++++..", "################", ".......+++++++..", "........++++...."),
}


def flight(kind):
    """An arrow in flight, from both its sides, and its end: a small bright cross."""
    c = Canvas(SIZE, SIZE)
    for y, row in enumerate(FLIGHTS[kind]):
        for x, sign in enumerate(row):
            if sign in LIGHTS:
                c.put(x, y, grey(LIGHTS[sign]))
    c.rect(2, 5, 3, 10, grey(248))
    c.rect(0, 7, 5, 8, grey(248))
    return c


TEXTURES = {}
for _shape in SHAPES:
    TEXTURES["item/own_bow/%s.png" % _shape] = (lambda shape=_shape: limb(shape))
    for _pull in range(len(PULLED)):
        TEXTURES["item/own_bow/%s_light_%d.png" % (_shape, _pull)] = (lambda shape=_shape, pull=_pull: light(shape, pull))
for _charm in CHARMS:
    TEXTURES["item/own_bow/charm_%s.png" % _charm] = (lambda kind=_charm: charm(kind))
for _arrow in ARROWS:
    TEXTURES["entity/own_arrow/%s.png" % _arrow] = (lambda kind=_arrow: flight(kind))
    for _pull in range(len(PULLED)):
        TEXTURES["item/own_bow/arrow_%s_%d.png" % (_arrow, _pull)] = (lambda kind=_arrow, pull=_pull: arrow(kind, pull))


def sheet(name):
    return json.dumps({"parent": "minecraft:item/bow", "textures": {"layer0": "bleach:" + name}}, indent=2) + "\n"


FILES = {"models/%s.json" % name[:-4]: (lambda name=name[:-4]: sheet(name)) for name in TEXTURES if name.startswith("item/")}
