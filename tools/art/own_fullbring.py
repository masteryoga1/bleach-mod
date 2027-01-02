"""The Fullbrings that players make up themselves: eight things to hold, each drawn in greys on three sheets, what it is made of,
its trim and its light, for the game to colour and lay over each other; and the sheet of the six kinds of boots. They are named as
in FullbringDesign.java, and the little model of each held one is written here too. A picture lies as a vanilla sword's does: u runs
from the hand at the lower left to the upper right, and v across it, more than 0 below."""
import json
from math import atan2, cos, degrees, pi, sin

from own_sword import curve, grey, pixels, taper, within
from paint import Canvas, scatter

SIZE = 32
FORMS = ("sword", "hammer", "claws", "blaster", "guitar", "fan", "lantern", "book")
SHEETS = ("main", "trim", "light")


def near(points, u, v, steps=40):
    """How far along a bend the nearest place is (0 to 1), and how far off."""
    t, cu, cv, _, _ = min(curve(points, steps), key=lambda at: (at[1] - u) * (at[1] - u) + (at[2] - v) * (at[2] - v))
    return t, ((cu - u) ** 2 + (cv - v) ** 2) ** 0.5


def ring(u, v, au, av):
    return ((u - au) ** 2 + (v - av) ** 2) ** 0.5


def sword(x, y, u, v):
    """A broad blade with a tooth on either side at its foot, and a line of light down its middle."""
    side = abs(v)
    wide = 3.9 if u > 18.0 else 3.9 + (18.0 - u) * 0.55
    if 13.6 <= u <= 44.0 and side < min(wide, (44.2 - u) * 0.62):
        if side < 0.75 and 17.0 < u < 38.0:
            return "light", 255
        edge = min(wide, (44.2 - u) * 0.62) - side
        return "main", 250 if edge < 1.1 else 196 if v > 0 else 168
    if 11.6 <= u < 13.6 and side < 7.0:
        return "trim", 236 - 10 * side
    if 1.6 <= u < 11.6 and side < 1.15:
        return "trim", 190 if int(u * 0.9) % 2 else 130
    if u < 3.4 and ring(u, v, 2.4, 0.0) < 2.0:
        return "light", 225


def hammer(x, y, u, v):
    """A great square head, a star of light on its side."""
    side = abs(v)
    if 24.0 <= u <= 36.4 and side < 8.8:
        if side > 6.9:
            return "trim", 236 if side > 7.9 else 190
        a, turn = ring(u, v, 30.2, 0.0), atan2(v, u - 30.2)
        if a < 1.7 + 2.7 * abs(cos(2.0 * turn)) ** 3:
            return "light", 250
        edge = min(u - 24.0, 36.4 - u, 6.9 - side)
        return "main", 236 if 36.4 - u < 1.1 else 120 if u - 24.0 < 1.1 else 200 if edge < 1.1 else 168
    if 1.6 <= u < 24.0 and side < 1.15:
        return "trim", 226 if 21.0 < u else 176 if int(u * 0.5) % 2 else 138
    if 36.4 < u < 39.2 and side < 1.6:
        return "trim", 240


def claws(x, y, u, v):
    """A glove of plates, and three long claws of light out of its knuckles."""
    side = abs(v)
    for middle in (-5.2, 0.0, 5.2):
        reach = 42.0 if middle == 0.0 else 38.0
        t, off = near(((17.0, middle), (28.0, middle * 1.75 + 0.6), (reach, middle * 0.9 - 2.0)), u, v)
        if u > 16.4 and off < 1.75 * taper(t, 0.25) + 0.15:
            return "light", 250 - 60 * off
    if 15.0 <= u < 18.0 and side < 7.4:
        return "trim", 240 if int((side + 2.6) / 2.6) % 2 else 176
    if 4.0 <= u < 15.0 and side < 5.0 + (u - 4.0) * 0.16:
        if int(u - 4.0) % 4 == 3:
            return "trim", 150
        return "main", 226 - 11 * side


def blaster(x, y, u, v):
    """A toy of a ray gun, with rings about its barrel and a ball of light at its mouth."""
    b = v + 4.0   # off the middle of its barrel
    if ring(u, b, 39.4, 0.0) < 2.9:
        return "light", 255 - 14 * ring(u, b, 39.0, -0.8)
    if any(abs(u - at) < 0.95 and abs(b) < wide for at, wide in ((27.0, 4.6), (31.0, 3.9), (35.0, 3.2))):
        return "trim", 240 - 14 * abs(b)
    if 22.0 <= u < 38.0 and abs(b) < 1.5:
        return "main", 230 if b < -0.4 else 160
    if 8.0 <= u < 25.0 and (b / 4.6) ** 2 + ((u - 16.5) / 8.9) ** 2 < 1.0:
        if ring(u, b, 17.5, 0.0) < 2.1:
            return "light", 236
        return "main", 244 if b < -2.2 else 200 if b < 1.4 else 150
    if 8.6 <= u < 11.0 and -7.6 < b < -2.0:
        return "trim", 210
    grip = (v - 0.0) * 0.42   # the grip leans back from the barrel
    if 1.0 <= v < 9.0 and 9.0 - grip <= u < 13.4 - grip:
        return "trim", 190 if int(v) % 2 else 140
    if 1.0 < v < 4.4 and abs(ring(u, v, 15.0, 0.6) - 2.9) < 0.7:
        return "trim", 200


def guitar(x, y, u, v):
    """Two rounds for a body, a long neck, and strings of light."""
    side = abs(v)
    if u > 38.0 and u < 44.0 and side < 2.9:
        return "trim", 236 if side < 1.6 else 150 if int(u) % 2 else 210
    if 19.0 <= u <= 38.0 and side < 1.75:
        return ("light", 245) if side < 0.55 else ("trim", 120 if int(u) % 3 == 0 else 176)
    if 5.0 < u < 7.4 and side < 3.0:
        return "trim", 130
    if 7.4 <= u < 19.0 and side < 0.55:
        return "light", 245
    hole = ring(u, v, 15.4, 0.0)
    if hole < 3.2:
        return ("light", 226) if hole > 2.2 else ("trim", 70)
    low, high = ring(u, v, 9.0, 0.0), ring(u, v, 18.0, 0.0)
    horn = min(ring(u, v, 21.6, 4.6), ring(u, v, 21.6, -4.6))
    if low < 8.6 or high < 6.2 or horn < 2.3:
        edge = max(8.6 - low, 6.2 - high, 2.3 - horn)
        return "main", 130 if edge < 1.0 else 244 if v < -2.0 and edge < 2.4 else 200


def fan(x, y, u, v):
    """A folding fan, spread: folds, ribs, and a rim of light with a moon on it."""
    a, turn = ring(u, v, 9.0, 0.0), degrees(atan2(v, u - 9.0))
    if a < 1.9:
        return "light", 245
    if abs(turn) < 52.0 and a < 29.0:
        if a > 26.6:
            return "light", 250
        if ring(u, v, 28.0, 0.0) < 4.2 and ring(u, v, 29.8, -1.6) > 3.6:
            return "light", 240
        fold = (turn + 52.0) / 104.0 * 7.0
        if a < 12.6:
            return ("trim", 226 - 4 * a) if abs(fold % 1.0 - 0.5) < 0.24 else None
        return ("trim", 205) if a < 14.2 else ("main", 236 if fold % 1.0 < 0.5 else 178)
    if 2.6 < u < 9.0 and abs(v) < 1.1:
        return "trim", 170


def lantern(x, y, u, v):
    """A lantern that hangs from its ring: drawn upright, as it is carried."""
    a, b = x + 0.5 - 16.0, y + 0.5
    side = abs(a)
    if b < 8.0 and abs(ring(a, b, 0.0, 5.6) - 3.6) < 0.85:
        return "trim", 226 - 8 * b
    if 8.0 <= b < 12.0 and side < 2.0 + (b - 8.0) * 1.9:
        return "main", 240 - 24 * (b - 8.0) if b < 11.0 else 130
    if 27.0 <= b < 30.0 and side < 8.4 - (b - 27.0) * 1.3:
        return "main", 214 if b < 28.0 else 150
    if 12.0 <= b < 27.0 and side < 7.5:
        if side > 6.2 or 2.9 < side < 3.7:
            return "trim", 210 if a < 0 else 160
        flame = ((a / 3.3) ** 2 + ((b - 20.6) / (5.8 if b < 20.6 else 4.6)) ** 2)
        return "light", 255 if flame < 1.0 else 176 - 5 * abs(b - 20.0)
    if 30.0 <= b < 31.4 and side < 1.2:
        return "trim", 200


def book(x, y, u, v):
    """A thick old book, closed, with iron corners and a star: drawn upright."""
    if not (5 <= x < 28 and 2 <= y < 30):
        return None
    if x >= 25 and 4 <= y < 28:
        return "trim", 250 if y % 2 else 200   # its pages
    if x >= 26 or y >= 29 and x > 25:
        return None
    if x < 8:
        return "main", 110 if y % 6 in (0, 1) else 150
    a, b = x + 0.5 - 16.5, y + 0.5 - 16.0
    far, turn = (a * a + b * b) ** 0.5, atan2(a, -b)
    five = (turn * 5.0 / (2.0 * pi)) % 1.0
    if far < 2.8 + 4.6 * (2.0 * abs(five - 0.5)) ** 1.6:
        return "light", 250 if far < 4.6 else 226
    if min(x - 8, 24 - x) + min(y - 2, 29 - y) < 4:
        return "trim", 226 if (x + y) % 3 else 176
    return "main", 236 if y < 4 or x < 9 else 140 if y > 27 else 196 + (scatter(x, y, 7) % 3) * 6


DRAWN = {"sword": sword, "hammer": hammer, "claws": claws, "blaster": blaster, "guitar": guitar, "fan": fan, "lantern": lantern, "book": book}


def sheet(form, which):
    c = Canvas(SIZE, SIZE)
    for x, y, u, v in pixels():
        at = DRAWN[form](x, y, u, v)
        if at is not None and at[0] == which:
            c.put(x, y, grey(at[1]))
    return c


def boots():
    """What every pair of boots is cut from: above, metal that darkens from the top of each piece to its foot, and below what shines."""
    c = Canvas(64, 32)
    for y in range(32):
        for x in range(64):
            if y < 16 or x >= 32:
                c.put(x, y, grey(250 - 8 * (y % 16) - (scatter(x, y, 3) % 3) * 9))
            else:
                c.put(x, y, grey(255 - (scatter(x, y, 5) % 2) * 14))
    return c


TEXTURES = {"item/own_fullbring/%s_%s.png" % (form, which): (lambda form=form, which=which: sheet(form, which))
            for form in FORMS for which in SHEETS}
TEXTURES["entity/own_boots.png"] = boots

# How each is held: along the arm as a sword is, or hanging from the hand as any small thing.
HELD = {"lantern": "minecraft:item/generated", "book": "minecraft:item/generated"}

FILES = {"models/item/own_fullbring/%s_%s.json" % (form, which): (lambda form=form, which=which: json.dumps(
    {"parent": HELD.get(form, "minecraft:item/handheld"), "textures": {"layer0": "bleach:item/own_fullbring/%s_%s" % (form, which)}}, indent=2) + "\n")
         for form in FORMS for which in SHEETS}
