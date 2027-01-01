"""The swords that players make up themselves: eight blades and five guards, each drawn in greys on a sheet of its own, for the game
to colour (hilt, blade, edge and guard, in that order, from the lowest) and lay over each other. They are named as in
SwordDesign.java, and a model of each blade with each guard is written here too, with what a Bankai of it is, which is greater."""
import json

from paint import Canvas

SIZE = 32
ROOT = 2 ** 0.5
SHAPES = ("katana", "cleaver", "spear", "scythe", "rapier", "fang", "crescent", "feather")
GUARDS = ("round", "square", "cross", "flower", "star")
# The guard of a blade on a long shaft is up where the blade begins.
FAR = ("spear", "scythe")
NEAR_AT, FAR_AT = 13.0, 29.5


def grey(light):
    light = max(0, min(255, int(light)))
    return (light, light, light, 255)


def along(x, y):
    """How far a pixel is from the lower left corner along the sword, and how far off its middle: to the lower right, more than 0."""
    a, b = x + 0.5, SIZE - y - 0.5
    return (a + b) / ROOT, (a - b) / ROOT


def pixels():
    return ((x, y, *along(x, y)) for y in range(SIZE) for x in range(SIZE))


def curve(points, steps=160):
    """Points along a bend that leaves from the first of three, heads for the second and ends at the last."""
    (ax, ay), (bx, by), (cx, cy) = points
    for i in range(steps + 1):
        t = i / steps
        p, q, r = (1 - t) * (1 - t), 2 * t * (1 - t), t * t
        yield t, p * ax + q * bx + r * cx, p * ay + q * by + r * cy, (1 - t) * (bx - ax) + t * (cx - bx), (1 - t) * (by - ay) + t * (cy - by)


def stroke(points, wide):
    """For each pixel near the bend: how far along it (0 to 1), how far off it (more than 0 on the edge's side), and how wide
    that side is there. wide(t) gives the width of the back and that of the edge."""
    line = list(curve(points))
    for x, y, u, v in pixels():
        t, cu, cv, du, dv = min(line, key=lambda at: (at[1] - u) * (at[1] - u) + (at[2] - v) * (at[2] - v))
        gap = ((cu - u) * (cu - u) + (cv - v) * (cv - v)) ** 0.5
        off = gap if du * (v - cv) - dv * (u - cu) > 0 else -gap
        back, edge = wide(t)
        if -back <= off <= edge:
            yield x, y, t, off, back, edge


def taper(t, start):
    """Whole up to this share of the way, and then down to nothing."""
    return 1.0 if t < start else max(0.0, 1.0 - (t - start) / (1.0 - start))


# For each blade its bend, the widths of back and edge along it, and how wide the bright edge is.
BLADES = {
    "katana": (((12.5, 0.0), (28.0, 3.0), (43.6, -0.4)), lambda t: (1.5 * taper(t, 0.86) + 0.1, 1.7 * taper(t, 0.93)), 1.25),
    "cleaver": (((12.5, 0.6), (27.0, 1.0), (42.0, 0.2)),
                lambda t: ((2.4 + 1.2 * t) * taper(t, 0.97), (3.2 + 1.6 * t) * taper(t, 0.78)), 1.5),
    "spear": (((28.0, 0.0), (36.0, 0.0), (44.2, 0.0)), lambda t: (3.2 * min(1.0, 0.35 + 3.2 * t) * taper(t, 0.3),) * 2, 1.2),
    # From its point to the shaft, so that its edge is the inner one.
    "scythe": (((19.5, -15.5), (37.0, -14.5), (36.5, 1.0)),
               lambda t: (1.9 * taper(1.0 - t, 0.35) + 0.15, 2.4 * taper(1.0 - t, 0.3) + 0.15), 1.3),
    "rapier": (((12.5, 0.0), (28.0, 0.0), (44.6, 0.0)), lambda t: (1.0 * taper(t, 0.85), 1.0 * taper(t, 0.9)), 0.85),
    "fang": (((12.5, 0.0), (28.0, 1.6), (43.4, 0.0)),
             lambda t: (2.0 * taper(t, 0.82), (1.6 + 2.6 * (1.0 - (t * 6.0) % 1.0)) * taper(t, 0.8)), 1.3),
    "crescent": (((12.5, 0.0), (27.0, 13.0), (41.5, -4.0)), lambda t: (1.9 * taper(t, 0.6) + 0.15, 2.5 * taper(t, 0.55) + 0.1), 1.3),
    "feather": (((12.5, 0.0), (28.0, 2.0), (43.8, -1.0)),
                lambda t: (3.4 * min(1.0, 0.3 + 2.4 * t) * taper(t, 0.5) * (0.72 if (t * 9.0) % 1.0 > 0.8 else 1.0),
                           4.0 * min(1.0, 0.3 + 2.4 * t) * taper(t, 0.55) * (0.72 if (t * 9.0) % 1.0 > 0.8 else 1.0)), 1.1),
}


def blade(shape):
    """The metal: its back in shade, a light along its middle, and a groove or barbs where it has them."""
    c = Canvas(SIZE, SIZE)
    points, wide, _ = BLADES[shape]
    for x, y, t, off, back, edge in stroke(points, wide):
        light = 214 + 26 * off / max(back, edge, 0.1)
        if off < 1.0 - back:
            light = 140
        elif off < 2.0 - back and back > 1.6:
            light = 186
        if shape == "cleaver" and -0.6 < off < 0.5 and 0.1 < t < 0.8:
            light = 168
        elif shape == "feather" and abs(off) < 0.6:
            light = 130
        elif shape == "feather" and int(t * 27.0 + abs(off) * 0.55) % 3 == 0:
            light -= 34
        elif shape == "fang" and -0.9 < off < 0.1 and int(t * 12.0) % 2:
            light = 160
        elif shape == "spear" and abs(off) < 0.6:
            light = 166
        c.put(x, y, grey(light))
    return c


def edge(shape):
    """The ground edge, which has the colour of its power: a spear's, a rapier's and a feather's are on both sides."""
    c = Canvas(SIZE, SIZE)
    points, wide, bright = BLADES[shape]
    for x, y, t, off, back, far in stroke(points, wide):
        if off > far - bright or shape in ("spear", "feather") and off < bright - back:
            c.put(x, y, grey(255 if off > far - bright * 0.6 else 226))
    return c


def hilt(shape):
    """The hilt: cord about it, and a cap of metal; or a long shaft, with the cord where it is held."""
    c = Canvas(SIZE, SIZE)
    last = 37.6 if shape == "scythe" else 28.6 if shape == "spear" else 12.6
    wide = 1.15 if shape in FAR else 0.95 if shape == "rapier" else 1.45
    for x, y, u, v in pixels():
        if not 1.6 <= u <= last or abs(v) > wide:
            continue
        if u < 3.4:
            light = 120
        elif shape in FAR and not 6.0 < u < 16.0:
            light = 150 if v > 0.3 else 196
        else:
            light = 232 if int(u - v * 0.8) % 3 else 128
        c.put(x, y, grey(light - (30 if v > wide - 0.6 else 0)))
    return c


STAR = ((5.2, 0.0), (1.6, 1.3), (1.6, 5.0), (-0.8, 2.0), (-4.2, 3.1), (-2.0, 0.0), (-4.2, -3.1), (-0.8, -2.0), (1.6, -5.0), (1.6, -1.3))


def within(u, v, points):
    inside = False
    for (au, av), (bu, bv) in zip(points, points[1:] + points[:1]):
        if (av > v) != (bv > v) and u < (bu - au) * (v - av) / (bv - av) + au:
            inside = not inside
    return inside


def guard(kind, far):
    """What keeps the hand from the blade, seen from its side, but for a flower and a star, which are seen whole."""
    c = Canvas(SIZE, SIZE)
    at = FAR_AT if far else NEAR_AT
    for x, y, u, v in pixels():
        u -= at
        side = abs(v)
        if kind == "round":
            here = (u / 1.35) ** 2 + (v / 4.1) ** 2 <= 1.0
        elif kind == "square":
            here = abs(u) <= 1.25 and side <= 3.3
        elif kind == "cross":
            here = abs(u) <= 0.75 and side <= 5.2 or (abs(u) ** 2 + (side - 5.2) ** 2) <= 1.9
        elif kind == "flower":
            here = any((u - pu) ** 2 + (v - pv) ** 2 <= 2.9 for pu, pv in ((2.3, 0.0), (0.7, 2.2), (-1.9, 1.4), (-1.9, -1.4), (0.7, -2.2)))
        else:
            here = within(u, v, STAR)
        if not here:
            continue
        light = 232 - 16 * u - 12 * v
        if kind in ("flower", "star") and u * u + v * v < 1.5:
            light = 140
        c.put(x, y, grey(light))
    return c


def armour():
    """An armour of light: plates with bright rims and a lit line down the middle, in greys that are half seen through."""
    c = Canvas(64, 32)
    for y in range(32):
        for x in range(64):
            # Each face of a box of the armour's sheet begins on a multiple of 4.
            rim = x % 4 == 0 or y % 4 == 0
            line = (x + 2 * y) % 8 == 3
            c.put(x, y, (255, 255, 255, 200) if rim else (235, 235, 235, 130) if line else (200, 200, 200, 70))
    return c


def wings():
    """Their feathers: bright shafts, and barbs that run off them."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            shaft = x % 8 in (3, 4)
            c.put(x, y, (255, 255, 255, 250) if shaft else (244, 244, 244, 215) if (x % 8 + y) % 3 else (206, 206, 206, 190))
    return c


TEXTURES = {"item/own/blade_%s.png" % shape: (lambda shape=shape: blade(shape)) for shape in SHAPES}
TEXTURES.update({"item/own/edge_%s.png" % shape: (lambda shape=shape: edge(shape)) for shape in SHAPES})
TEXTURES.update({"item/own/hilt_%s.png" % shape: (lambda shape=shape: hilt(shape)) for shape in SHAPES})
TEXTURES.update({"item/own/guard_%s%s.png" % (kind, "_far" if far else ""): (lambda kind=kind, far=far: guard(kind, far))
                 for kind in GUARDS for far in (False, True)})


TEXTURES["entity/own_armour.png"] = armour
TEXTURES["entity/own_wings.png"] = wings


# ---- The models ----

def dump(what):
    return json.dumps(what, indent=2) + "\n"


def held(size):
    """How a sword of this size is held: its hilt stays in the hand, however great it is."""
    third, first = round(0.85 * size, 3), round(0.68 * size, 3)
    up, on = round(4.0 + 5.9 * (size - 1.0), 2), round(0.5 + size - 1.0, 2)
    high = round(3.2 + 3.6 * (size - 1.0), 2)
    return {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, up, on], "scale": [third] * 3},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, up, on], "scale": [third] * 3},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, high, 1.13], "scale": [first] * 3},
        "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, high, 1.13], "scale": [first] * 3},
    }


SIZES = {"katana": 1.1, "cleaver": 1.5, "spear": 1.5, "scythe": 1.55, "rapier": 1.1, "fang": 1.25, "crescent": 1.25, "feather": 1.25}


def plain(shape):
    """A blade with no guard."""
    sheets = ("hilt", "blade", "edge")
    return dump({"parent": "minecraft:item/handheld",
                 "textures": {"layer%d" % i: "bleach:item/own/%s_%s" % (sheet, shape) for i, sheet in enumerate(sheets)},
                 "display": held(SIZES[shape])})


def guarded(shape, kind):
    return dump({"parent": "bleach:item/own/%s_none" % shape,
                 "textures": {"layer3": "bleach:item/own/guard_%s%s" % (kind, "_far" if shape in FAR else "")}})


FILES = {"models/item/own/%s_none.json" % shape: (lambda shape=shape: plain(shape)) for shape in SHAPES}
FILES.update({"models/item/own/%s_%s.json" % (shape, kind): (lambda shape=shape, kind=kind: guarded(shape, kind))
              for shape in SHAPES for kind in GUARDS})


def grown(shape, kind, times):
    """The same in Bankai, in a hand only: as an item it is no bigger than any other."""
    return dump({"parent": "bleach:item/own/%s_%s" % (shape, kind), "display": held(SIZES[shape] * times)})


GREAT = {"great": 1.3, "giant": 1.75}
FILES.update({"models/item/own/%s/%s_%s.json" % (size, shape, kind): (lambda shape=shape, kind=kind, size=size: grown(shape, kind, GREAT[size]))
              for size in GREAT for shape in SHAPES for kind in GUARDS + ("none",)})
