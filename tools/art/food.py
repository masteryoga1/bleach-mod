"""The kitchen: every dish as a small model of boxes, which is its picture in the bag, in the hand and on a table alike; the stove; and
the icons of what the dishes do. Writes the models too. The dishes are named as in Dish.java, the icons as in Meal.java."""
import json
import math

from paint import Canvas, art, cloud, grain, mix, pick, scatter, tones

# ---- What food is made of: each a patch of the one sheet, eight pixels wide and high ----

PATCH, SIDE = 8, 64
STUFF = {
    "porcelain": ("c9ced6", "dfe3e8", "f2f4f6", "ffffff"), "blue": ("24427e", "2f559c", "3f6cba", "5584d0"),
    "red": ("7c1a1c", "9c2324", "b83030", "d04a44"), "black": ("17131a", "221d26", "2f2934", "443c4a"),
    "gold": ("a87a28", "c8973a", "e2b652", "f6d67c"), "wood": ("7a5230", "936539", "ab7a46", "c49258"),
    "rice": ("dcd9cc", "eeebe0", "faf8f0", "ffffff"), "nori": ("10241a", "183224", "20402e", "2c543c"),
    "salmon": ("e0713c", "f08a50", "fba06a", "ffc49c"), "tuna": ("a31f30", "bf2c3c", "d8404c", "ea6468"),
    "egg": ("e0a020", "f2b92e", "fccf4a", "ffe27c"), "yolk": ("e07c14", "f09422", "faae38", "ffc45c"),
    "cake": ("b06a24", "c9822f", "dd9c42", "efb95f"), "crust": ("6e3a14", "84491a", "9c5a22", "b46e30"),
    "pink": ("e07a9c", "ee96b2", "f8b0c6", "ffcedd"), "green": ("7fa04a", "93b65a", "aaca70", "c4de90"),
    "berry": ("a8142a", "c81e34", "e03444", "f4606a"), "leaf": ("2e6a2c", "3c8238", "4e9a46", "68b45c"),
    "broth": ("a8662a", "bd7a36", "d09044", "e2a95c"), "noodle": ("d8a848", "e8bf60", "f4d27c", "fde4a0"),
    "meat": ("6c3424", "844434", "9c5844", "c08468"), "carrot": ("d0601a", "e67526", "f48c38", "ffa85a"),
    "curry": ("6a3c10", "7e4a16", "925a1e", "aa7230"), "potato": ("d6b25e", "e6c676", "f2d78e", "fce7ac"),
    "ice": ("a8d4f0", "c4e6fa", "def3ff", "ffffff"), "syrup": ("c01840", "dc2c54", "f04a6c", "ff7c94"),
    "glass": ("7cb8dc", "98cdec", "b4def6", "d8f2ff"), "stew": ("41205e", "53297a", "673596", "7e48b2"),
    "slime": ("4ea03a", "66be4c", "80d864", "a8f088"), "stone": ("565a66", "6a6f7c", "7f8592", "9aa0ac"),
    "bone": ("c8bfa4", "ddd5bc", "eee8d4", "fbf7ea"), "pale": ("b8ab84", "ccc098", "dcd2ae", "ece4c6"),
    "eye": ("08080c", "101018", "181822", "282836"), "steel": ("8c94a2", "a8b0be", "c6ccd6", "e6eaf0"),
    "clay": ("7c3f28", "944f32", "aa6040", "c07a54"), "cream": ("d8c8a8", "e8dabc", "f4ead2", "fff8e8"), "shroom": ("6a4630", "82583c", "9c6e4c", "b88a64"), "flame": ("2a6cf0", "4a94ff", "7cc0ff", "c8ecff"),
    "pod": ("4c7a26", "649834", "82b446", "a4d062"), "tea": ("6f8a2c", "88a43a", "a2bd4e", "c0d670"),
}
PLACES = {name: (i % (SIDE // PATCH) * PATCH, i // (SIDE // PATCH) * PATCH) for i, name in enumerate(STUFF)}
# How far what is not smooth goes from light to dark.
ROUGH = {"rice": 0.9, "cake": 0.5, "crust": 0.5, "nori": 0.6, "ice": 0.8, "meat": 0.8, "noodle": 0.9, "wood": 0.5, "stew": 0.7, "curry": 0.7, "leaf": 0.8,
         "broth": 0.5, "berry": 0.5, "stone": 0.5, "pale": 0.5, "green": 0.3}


def stuff():
    """The sheet of them all. Fish and meat are streaked."""
    c = Canvas(SIDE, SIDE)
    for name, (left, top) in PLACES.items():
        row = tones(*STUFF[name])
        for y in range(PATCH):
            for x in range(PATCH):
                light = 0.62 + ROUGH.get(name, 0.25) * (scatter(x, y, left + 7 * top) - 0.5)
                if name in ("salmon", "tuna") and (x + y // 2) % 4 == 0:
                    light = 0.95
                if name == "noodle":
                    light = 0.35 + 0.5 * ((x + (y // 3)) % 2) + 0.1 * scatter(x, y, 3)
                c.put(left + x, top + y, pick(row, light))
    return c


def crumbs():
    """What flies about as any of them is eaten."""
    c = Canvas(16, 16)
    row = tones("c98a3c", "e2b46a", "f4dcae", "fff6e2")
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(row, scatter(x // 2, y // 2, 41)))
    return c


def number(value):
    value = round(value, 4)
    return int(value) if value == int(value) else value


def box(x0, y0, z0, x1, y1, z1, what, turn=None):
    """A box of one stuff, a pixel of it for each of the box's as far as its patch goes."""
    left, top = PLACES[what]
    sides = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0), "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}
    scale = 16 / SIDE
    out = {"from": [number(v) for v in (x0, y0, z0)], "to": [number(v) for v in (x1, y1, z1)]}
    if turn:
        axis, angle, origin = turn
        out["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
    out["faces"] = {side: {"uv": [number(v * scale) for v in (left, top, left + min(PATCH, max(1, wide)), top + min(PATCH, max(1, high)))], "texture": "#stuff"}
                    for side, (wide, high) in sides.items()}
    return out


def ball(x, y, z, r, what):
    """As round as three boxes make it, its middle here."""
    s = r * 0.62
    return [box(x - r, y - s, z - s, x + r, y + s, z + s, what), box(x - s, y - r, z - s, x + s, y + r, z + s, what), box(x - s, y - s, z - r, x + s, y + s, z + r, what),
            box(x - 0.86 * r, y - 0.86 * r, z - 0.5 * s, x + 0.86 * r, y + 0.86 * r, z + 0.5 * s, what), box(x - 0.5 * s, y - 0.86 * r, z - 0.86 * r, x + 0.5 * s, y + 0.86 * r, z + 0.86 * r, what),
            box(x - 0.86 * r, y - 0.5 * s, z - 0.86 * r, x + 0.86 * r, y + 0.5 * s, z + 0.86 * r, what)]


def disc(y0, y1, r, what, x=8, z=8):
    """A flat round thing."""
    s = r * 0.6
    return [box(x - r, y0, z - s, x + r, y1, z + s, what), box(x - s, y0, z - r, x + s, y1, z + r, what), box(x - 0.85 * r, y0 + 0.01, z - 0.85 * r, x + 0.85 * r, y1 - 0.01, z + 0.85 * r, what)]


def ring(y0, y1, r, what, x=8, z=8):
    """The wall of a round bowl, one pixel thick."""
    s = r * 0.6
    c = 0.85 * r
    return [box(x - s, y0, z - r, x + s, y1, z - r + 1, what), box(x - s, y0, z + r - 1, x + s, y1, z + r, what), box(x - r, y0, z - s, x - r + 1, y1, z + s, what), box(x + r - 1, y0, z - s, x + r, y1, z + s, what),
            box(x - c, y0, z - c, x - s + 0.4, y1, z - s + 0.4, what), box(x + s - 0.4, y0, z - c, x + c, y1, z - s + 0.4, what),
            box(x - c, y0, z + s - 0.4, x - s + 0.4, y1, z + c, what), box(x + s - 0.4, y0, z + s - 0.4, x + c, y1, z + c, what)]


def bowl(what, rim, full, high=5.0):
    """A bowl of this, with a rim, filled with that up to here."""
    return [box(5, 0, 5, 11, 1, 11, what)] + disc(1, 2.5, 5.2, what) + ring(2.5, 6, 6.8, what) + ring(6, 6.7, 7.0, rim) + disc(2.5, high, 6.2, full)


def plate(what, rim):
    return disc(0, 0.6, 5.5, what) + disc(0.6, 1.1, 7.2, rim)


def onigiri():
    wide = (5.3, 5.7, 5.3, 4.7, 4.1, 3.4, 2.6, 1.6)
    out = [box(8 - r, 1.2 * i, 5.4, 8 + r, 1.2 * (i + 1), 10.6, "rice") for i, r in enumerate(wide)] + [box(8.5 - r, 1.2 * i, 4.8, 7.5 + r, 1.2 * (i + 1), 11.2, "rice") for i, r in enumerate(wide[:7])]
    return out + [box(5.8, -0.05, 4.4, 10.2, 5, 11.6, "nori")]


def dango():
    out = plate("wood", "wood")
    for z in (5.4, 10.6):
        out.append(box(0.8, 2.9, z - 0.35, 15.6, 3.6, z + 0.35, "potato"))
        for x, what in ((4.2, "green"), (8.0, "rice"), (11.8, "pink")):
            out += ball(x, 3.2, z, 2.05, what)
    return out


def taiyaki():
    out = [box(1.5, 0, 2.5, 14.5, 0.3, 13.5, "porcelain")]
    # The fish, its head to the left, a dark edge round its belly and light on its back.
    for y0, y1, grow, what in ((0.3, 1.4, 0.5, "crust"), (1.4, 3.0, 0.0, "cake")):
        for x0, z0, x1, z1 in ((3, 6, 11, 12), (2, 7, 3, 11), (4, 5, 9, 6), (11, 7, 12.4, 11), (12.4, 5.4, 14, 7.6), (12.4, 10.4, 14, 12.6), (12, 7.4, 13.2, 10.6)):
            out.append(box(x0 - grow, y0, z0 - grow - 0.4, x1 + grow, y1, z1 + grow - 0.4, what))
    for x, z in ((6, 6.6), (8, 6.6), (10, 7.6), (7, 8.4), (9, 8.4), (6, 10), (8, 10), (10, 9.6)):
        out.append(box(x, 3.0, z, x + 0.8, 3.15, z + 1.3, "crust"))
    return out + [box(3.5, 3.0, 7.2, 4.5, 3.3, 8.2, "eye"), box(4.9, 3.0, 6.4, 5.2, 3.2, 11, "crust"), box(5, 3.0, 4.6, 8, 3.12, 5.2, "crust")]


def mochi():
    out = disc(0, 0.5, 6.8, "leaf") + [box(7.6, 0.4, 0.4, 8.4, 0.7, 15.6, "green")]
    out += ball(5.4, 3.6, 8.8, 3.5, "pink") + ball(11.2, 3.2, 7, 3.1, "rice")
    # A berry peeps out of each.
    for x, y, z in ((5.4, 6.6, 8.8), (11.2, 5.8, 7)):
        out += [box(x - 1.2, y, z - 1.2, x + 1.2, y + 1.3, z + 1.2, "berry"), box(x - 0.7, y + 1.3, z - 0.7, x + 0.7, y + 2.2, z + 0.7, "berry"),
                box(x - 1.3, y + 2.2, z - 0.35, x + 1.3, y + 2.6, z + 0.35, "leaf"), box(x - 0.35, y + 2.2, z - 1.3, x + 0.35, y + 2.6, z + 1.3, "leaf")]
    return out


def sushi():
    out = [box(1, 1.4, 2, 15, 2.6, 14, "wood"), box(3, 0, 3, 4.4, 1.4, 13, "wood"), box(11.6, 0, 3, 13, 1.4, 13, "wood")]
    for x, fish in ((3.5, "salmon"), (7.3, "tuna")):
        out += [box(x - 1.3, 2.6, 4.6, x + 1.3, 4.4, 11.4, "rice"), box(x - 1.6, 4.4, 4, x + 1.6, 5.5, 12, fish), box(x - 1.6, 3.4, 11.4, x + 1.6, 4.5, 12.1, fish)]
    out.append(box(5.6, 2.62, 7.2, 9, 5.62, 8.6, "nori"))
    for z in (5.2, 10.4):
        out += disc(2.6, 5.2, 2.2, "nori", 12, z) + disc(5.2, 5.35, 1.7, "rice", 12, z) + [box(11.4, 5.3, z - 0.6, 12.6, 5.55, z + 0.6, "carrot" if z > 8 else "egg")]
    return out


def grilled_fish():
    """A whole one on a plate, its skin striped by the grill, with a slice of lemon and a leaf."""
    out = [box(0.6, 0, 2.6, 15.4, 0.5, 13.4, "blue"), box(1.2, 0.5, 3.2, 14.8, 0.8, 12.8, "porcelain")]
    for x0, z0, x1, z1 in ((3, 6.6, 11, 10.4), (2, 7.4, 3, 10), (4, 5.8, 9.4, 6.6), (4.4, 10.4, 9, 11), (11, 7.4, 12.2, 9.8), (12.2, 6.2, 13.8, 7.9), (12.2, 9.3, 13.8, 11)):
        out.append(box(x0, 0.8, z0, x1, 2.8, z1, "crust"))
    out += [box(4, 2.8, 7.2, 10, 3.2, 9.8, "cake")] + [box(x, 3.2, 6.8, x + 0.6, 3.35, 10.2, "black") for x in (5.2, 6.8, 8.4)]
    return out + [box(3, 2.8, 7.8, 3.8, 3.1, 8.6, "eye"), box(3.6, 0.8, 11.3, 6.4, 1.2, 12.6, "yolk"), box(4, 1.2, 11.6, 6, 1.35, 12.4, "egg"), box(9.6, 0.8, 4, 13, 1.1, 5.4, "leaf"), box(11, 0.8, 3.4, 12.2, 1.3, 6, "leaf")]


def sashimi():
    """Slices leant one on another, on leaves, on a dark board."""
    out = [box(0.8, 0, 3, 15.2, 0.8, 13, "black"), box(1.6, 0.8, 4, 14.4, 1.0, 12, "leaf")]
    for row, (z, what) in enumerate(((4.6, "salmon"), (8.4, "tuna"))):
        out += [box(2.6 + 2.0 * i, 1.0 + 0.25 * (i % 2), z, 4.9 + 2.0 * i, 2.2 + 0.35 * (i % 2), z + 3.2, what) for i in range(4)]
        out += [box(3.4 + 2.0 * i, 2.2 + 0.35 * (i % 2), z + 0.5, 3.8 + 2.0 * i, 2.3 + 0.35 * (i % 2), z + 2.7, "porcelain") for i in range(4)]
    return out + disc(1.0, 2.6, 1.6, "rice", 12.6, 6.2) + disc(2.6, 2.9, 0.9, "green", 12.6, 6.2) + [box(11.6, 1, 9.2, 13.4, 1.8, 11, "green")]


def shaved_ice():
    out = [box(6, 0, 6, 10, 0.8, 10, "glass"), box(7.2, 0.8, 7.2, 8.8, 2, 8.8, "glass")] + disc(2, 3, 4.2, "glass") + ring(3, 5.4, 6.2, "glass") + disc(3, 5, 5.6, "ice")
    out += disc(5, 7.2, 5.4, "ice") + disc(7.2, 9, 4.6, "ice") + disc(9, 10.8, 3.4, "syrup") + disc(10.8, 12, 2, "syrup")
    out += [box(3.2, 7.2, 6.4, 4.6, 9.4, 8, "syrup"), box(9.4, 6, 3.2, 11, 9.4, 4.8, "syrup"), box(10.6, 7.3, 8.4, 12.9, 9.3, 9.9, "syrup"), box(6, 6.6, 11.2, 7.6, 9.3, 12.9, "syrup")]
    return out + ball(8, 13, 8, 1.3, "berry") + [box(7.8, 14.2, 7.8, 8.2, 15.6, 8.2, "leaf"), box(12, 4.6, 11, 12.7, 12.6, 11.7, "steel", ("z", -22.5, (12, 5, 11)))]


def ramen():
    out = bowl("red", "gold", "broth")
    out += [box(3.4, 5, 6.2, 10.4, 5.7, 12.4, "noodle"), box(4.4, 5.6, 7.4, 9.4, 6.2, 11.4, "noodle")]
    for x, z in ((9.2, 9.2), (11.2, 6.4)):
        out += disc(5, 6.1, 1.7, "rice", x, z) + disc(6.1, 6.3, 1.0, "yolk", x, z)
    out += disc(5.2, 6.2, 1.9, "rice", 4.6, 5.2) + [box(3.9, 6.2, 4.9, 5.4, 6.35, 5.4, "pink"), box(3.9, 6.2, 5.4, 4.4, 6.35, 6.1, "pink"), box(4.9, 6.2, 4.3, 5.4, 6.35, 4.9, "pink")]
    out += [box(6.6, 5, 2.6, 10, 9.4, 3.2, "nori"), box(8.2, 5, 3.3, 11.6, 8.6, 3.9, "nori"), box(6.2, 5.1, 4.4, 9.4, 6.4, 6.4, "meat"), box(6.6, 6.4, 4.7, 9, 6.6, 6.1, "pink")]
    out += [box(x, 5.9, z, x + 0.8, 6.5, z + 0.8, "leaf") for x, z in ((5, 8), (6.4, 10.2), (8, 7.4), (3.6, 9.4), (7.2, 9))]
    return out + [box(-0.6, 7, 12.2, 15.4, 7.6, 12.8, "crust"), box(-0.6, 7, 13.4, 15.4, 7.6, 14, "crust")]


def curry():
    out = plate("porcelain", "porcelain") + ring(1.1, 2.4, 7.2, "blue") + disc(1.1, 2, 6.4, "curry")
    out += [box(2.6, 2, 5, 8, 3.8, 11, "rice"), box(3.4, 3.8, 5.8, 7.4, 5, 10.2, "rice"), box(4.2, 5, 6.8, 6.6, 5.6, 9.4, "rice"), box(4.6, 5.6, 7.6, 5.8, 6.1, 8.6, "berry")]
    for i, (x, z) in enumerate(((9.4, 4.4), (11.6, 6.6), (9.6, 8.2), (11.4, 10), (8.8, 11.4), (7.6, 2.9))):
        out.append(box(x - 0.9, 1.9, z - 0.9, x + 0.9, 3.5, z + 0.9, ("carrot", "potato", "meat")[i % 3]))
    return out + [box(12, 2.2, 7.8, 12.8, 2.9, 8.8, "leaf"), box(10, 3.0, 6, 10.8, 3.4, 6.6, "leaf"), box(13.4, 2.4, 2, 14.4, 2.9, 12, "steel")]


def bento():
    out = [box(1, 0, 2.5, 15, 1, 13.5, "red"), box(1, 1, 2.5, 15, 4.6, 3.3, "red"), box(1, 1, 12.7, 15, 4.6, 13.5, "red"), box(1, 1, 3.3, 1.8, 4.6, 12.7, "red"), box(14.2, 1, 3.3, 15, 4.6, 12.7, "red"),
           box(1, 4.6, 2.5, 15, 4.9, 3.3, "gold"), box(1, 4.6, 12.7, 15, 4.9, 13.5, "gold"), box(1, 4.6, 3.3, 1.8, 4.9, 12.7, "gold"), box(14.2, 4.6, 3.3, 15, 4.9, 12.7, "gold"),
           box(7.7, 1, 3.3, 8.3, 4.6, 12.7, "black"), box(8.3, 1, 7.7, 14.2, 4.6, 8.3, "black")]
    out += [box(8.3, 1, 3.3, 14.2, 4.1, 12.7, "rice"), box(8.7, 4.1, 3.8, 13.8, 4.7, 7.3, "rice"), box(8.7, 4.1, 8.7, 13.8, 4.7, 12.2, "rice"), box(10.4, 4.7, 4.8, 12, 5.5, 6.4, "berry")]
    # Across: egg rolls, a slice of salmon, a small tree of broccoli and a sausage cut to an octopus.
    out += [box(1.8, 1, 3.3, 7.7, 3, 12.7, "leaf"), box(8.8, 4.7, 9.2, 11, 5.8, 11.6, "egg"), box(11.4, 4.7, 9.2, 13.6, 5.8, 11.6, "egg"), box(2.2, 3, 3.8, 7.2, 4.4, 6.8, "salmon"),
            box(2.6, 3, 8, 4.4, 4.2, 9.8, "green")] + ball(3.5, 5, 8.9, 1.5, "leaf") + ball(6, 5, 10.8, 1.5, "tuna")
    out += [box(5 + 1.3 * i, 3, 9.4 + 2.2 * j, 5.7 + 1.3 * i, 4.2, 10.1 + 2.2 * j, "tuna") for i in range(2) for j in range(2)]
    return out + [box(5.3, 5.2, 9.1, 5.8, 5.8, 9.4, "eye"), box(6.3, 5.2, 9.1, 6.8, 5.8, 9.4, "eye")]


def mystery_stew():
    out = bowl("black", "steel", "stew")
    out += disc(5, 6.2, 1.8, "slime", 5, 6) + disc(5, 5.8, 1.3, "slime", 10.6, 10.6) + disc(5, 6.8, 1.1, "slime", 8.6, 4)
    out += ball(10.2, 6, 6.2, 1.8, "rice") + [box(9.5, 6.2, 4.1, 10.9, 7.3, 4.6, "slime"), box(9.9, 6.5, 3.95, 10.5, 7.1, 4.5, "eye")]
    # A fish tail, and a mushroom.
    out += [box(6, 5, 9.6, 7.2, 8.2, 10.8, "blue"), box(4.6, 8.2, 9.9, 6.2, 10.4, 10.5, "blue"), box(7, 8.2, 9.9, 8.6, 10.4, 10.5, "blue"), box(3.9, 5, 9.2, 4.9, 6.6, 10.2, "bone")]
    return out + disc(6.6, 7.8, 1.7, "berry", 4.4, 9.7) + [box(3.6, 7.8, 9, 4.2, 8, 9.6, "rice"), box(4.8, 7.8, 10, 5.4, 8, 10.6, "rice")]


def bone_broth():
    out = bowl("stone", "bone", "pale")
    for x, z, turn, high in ((6, 6, 22.5, 12), (9.6, 9, -22.5, 11)):
        how = ("z", turn, (x, 5, z))
        out += [box(x - 0.7, 3.6, z - 0.7, x + 0.7, high, z + 0.7, "bone", how), box(x - 1.7, high, z - 0.8, x - 0.1, high + 1.5, z + 0.8, "bone", how), box(x + 0.1, high, z - 0.8, x + 1.7, high + 1.5, z + 0.8, "bone", how)]
    return out + [box(4, 5, 9.8, 5, 5.4, 10.8, "leaf"), box(10.8, 5, 5, 11.8, 5.4, 6, "leaf"), box(7.4, 5, 11, 8.4, 5.4, 12, "leaf")]


def oden():
    """Radish, egg, fish cake and a stick of balls, half in their broth."""
    out = bowl("clay", "crust", "broth", 4.6)
    out += disc(4, 6.6, 2.5, "cream", 5.2, 6.2) + disc(6.6, 6.75, 1.7, "bone", 5.2, 6.2) + ball(10.6, 5.2, 5.4, 1.9, "crust")
    out += [box(3.4, 4.2, 9.4, 6.6, 6.4, 12.2, "rice"), box(3.4, 6.4, 9.4, 6.6, 6.7, 12.2, "pink"), box(7.4, 4.6, 7.6, 8.4, 7.2, 9.6, "nori"), box(8.2, 4.6, 8.0, 9.2, 6.8, 9.2, "nori")]
    for i, what in enumerate(("cake", "meat", "cake")):
        out += ball(11.2, 5.4 + 1.9 * i, 9.6, 1.35, what)
    return out + [box(11.0, 4.4, 9.4, 11.4, 13.4, 9.8, "potato")]


def edamame_bowl():
    out = bowl("blue", "porcelain", "pod", 4.2)
    for i, (x, y, z, turn) in enumerate(((3.2, 4.2, 5.4, 22.5), (7.4, 4.2, 3.6, -22.5), (7.8, 4.2, 9.8, 22.5), (3.4, 4.3, 9.0, -45), (5.4, 5.6, 6.8, 0), (6.4, 6.6, 7.6, 45), (9.0, 5.2, 6.6, -45))):
        # A pod, with a bump for each bean.
        here = ("y", turn, (x + 2.6, y, z + 0.9))
        out.append(box(x, y, z + 0.2, x + 5.2, y + 1.2, z + 1.6, "pod", here))
        out += [box(x + 0.5 + 1.5 * bean, y - 0.1, z, x + 1.6 + 1.5 * bean, y + 1.6, z + 1.8, "green" if (i + bean) % 3 else "pod", here) for bean in range(3)]
    return out


def strawberry_cake():
    """A piece of it on a plate: two floors of sponge, cream and berries between them, a strawberry on top."""
    out = plate("porcelain", "blue")
    for y0, y1, what in ((1.1, 3.3, "egg"), (3.3, 4.5, "porcelain"), (4.5, 6.7, "egg"), (6.7, 7.9, "porcelain")):
        out += [box(4.4, y0, 3.4, 11.6, y1, 7.0, what), box(5.3, y0, 7.0, 10.7, y1, 9.6, what), box(6.3, y0, 9.6, 9.7, y1, 11.6, what), box(7.2, y0, 11.6, 8.8, y1, 13.2, what)]
    out += [box(4.2, 1.1, 2.8, 11.8, 8, 3.4, "porcelain"), box(4.3, 3.5, 4.2, 11.7, 4.3, 5.6, "berry"), box(5.2, 3.5, 7.6, 10.8, 4.3, 9.0, "berry"), box(6.2, 3.5, 10, 9.8, 4.3, 11.2, "berry")]
    out += disc(7.9, 8.5, 2.2, "porcelain", 8, 6) + [box(6.6, 8.5, 4.6, 9.4, 10.2, 7.4, "berry"), box(7.1, 10.2, 5.1, 8.9, 11.4, 6.9, "berry"), box(7.5, 11.4, 5.5, 8.5, 12.2, 6.5, "berry")]
    return out + [box(6.9, 8.3, 4.3, 9.1, 8.8, 4.7, "leaf"), box(6.3, 8.3, 5.2, 6.7, 8.8, 6.8, "leaf"), box(9.3, 8.3, 5.2, 9.7, 8.8, 6.8, "leaf"), box(7.5, 7.9, 10, 8.5, 8.9, 11, "porcelain")]


def green_tea():
    """A cup without a handle on its saucer, a stalk afloat in it, which is good luck."""
    out = disc(0, 0.7, 6.6, "wood") + disc(0.7, 1.6, 2.8, "clay") + disc(1.6, 2.6, 3.9, "clay") + ring(2.6, 8.6, 4.8, "clay") + ring(8.6, 9.2, 4.9, "cream") + disc(2.6, 7.4, 4.1, "tea")
    return out + [box(7.2, 7.4, 6.2, 7.7, 7.8, 9.0, "leaf")]


DISHES = {draw.__name__: draw for draw in (onigiri, dango, taiyaki, mochi, sushi, grilled_fish, sashimi, shaved_ice, ramen, curry, bento, oden, edamame_bowl, strawberry_cake, green_tea, mystery_stew, bone_broth)}


def lines(head, elements):
    """A model's text, a box a line."""
    return "%s,\n  \"elements\": [\n    %s\n  ]\n}\n" % (json.dumps(head, indent=2)[:-2], ",\n    ".join(json.dumps(e, separators=(",", ":")) for e in elements))


# How far each is tipped and turned in the bag, where that is not as a block is.
TIPPED = {"taiyaki": (52, 205), "sushi": (38, 215), "grilled_fish": (52, 205), "sashimi": (44, 210), "bento": (42, 215), "onigiri": (18, 205), "dango": (40, 215), "curry": (40, 225)}


def in_the_bag(elements, tip, turn):
    """As big as its place in the bag lets it be, and in the middle of it."""
    a, b = math.radians(turn), math.radians(tip)
    seen = []
    for e in elements:
        for x in (e["from"][0], e["to"][0]):
            for y in (e["from"][1], e["to"][1]):
                for z in (e["from"][2], e["to"][2]):
                    x1, y1, z1 = x - 8, y - 8, z - 8
                    seen.append((x1 * math.cos(a) + z1 * math.sin(a), y1 * math.cos(b) - (z1 * math.cos(a) - x1 * math.sin(a)) * math.sin(b)))
    left, right, low, high = min(x for x, _ in seen), max(x for x, _ in seen), min(y for _, y in seen), max(y for _, y in seen)
    scale = min(1.1, 15.4 / max(right - left, high - low))
    return {"rotation": [tip, turn, 0], "translation": [round(-scale * (left + right) / 2, 2), round(-scale * (low + high) / 2, 2), 0], "scale": [round(scale, 3)] * 3}


def dish_model(name):
    elements = DISHES[name]()
    return lines({"parent": "bleach:item/dish", "textures": {"particle": "bleach:item/crumbs", "stuff": "bleach:item/dish"}, "display": {"gui": in_the_bag(elements, *TIPPED.get(name, (30, 225)))}}, elements)


def on_a_table():
    """How every dish lies on the ground, stands on a table or shelf, and is held."""
    def at(turn, move, scale):
        return {"rotation": turn, "translation": move, "scale": [scale] * 3}
    hand = at([60, 200, 0], [0, 3, 1], 0.42)
    return json.dumps({"parent": "minecraft:block/block", "gui_light": "side", "display": {
        "ground": at([0, 0, 0], [0, 2, 0], 0.5), "fixed": at([0, 180, 0], [0, 0, 0], 0.8), "head": at([0, 180, 0], [0, 14.5, 0], 1.0),
        "thirdperson_righthand": hand, "thirdperson_lefthand": hand, "firstperson_righthand": at([8, 205, 0], [0.5, 3.5, 0], 0.36), "firstperson_lefthand": at([8, 205, 0], [0.5, 3.5, 0], 0.36)}}, indent=2) + "\n"


# ---- The hot pot on its burner ----

BOWLS = 6


def hot_pot(bowls, down=0):
    """With so many bowlfuls left in it, and so many pixels lower, as on a table."""
    top = round(4.7 + 0.72 * bowls, 2)
    out = [box(3, 0.6, 3, 13, 2, 13, "black"), box(2.4, 2, 2.4, 13.6, 2.4, 13.6, "steel"), box(6.4, 0.8, 2.6, 9.6, 1.8, 3, "steel"), box(7.4, 0.9, 2.3, 8.6, 1.7, 2.7, "red")]
    out += [box(x, 0, z, x + 1.4, 0.6, z + 1.4, "black") for x in (3, 11.6) for z in (3, 11.6)]
    out += [box(x, 2.4, z, x + 0.8, 3.6, z + 0.8, "flame") for x, z in ((6, 4.4), (9.2, 4.4), (4.4, 7.6), (10.8, 7.6), (6, 10.8), (9.2, 10.8))] + [box(5, 2.4, 5, 11, 3.2, 11, "steel")]
    out += disc(3.2, 4.4, 5.4, "clay") + ring(4.4, 8.4, 6.5, "clay") + ring(8.4, 9.4, 6.8, "cream") + [box(0.4, 7.4, 6.6, 1.6, 8.6, 9.4, "clay"), box(14.4, 7.4, 6.6, 15.6, 8.6, 9.4, "clay")]
    out += disc(4.4, top, 5.9, "broth")

    def tofu(x, z):
        return [box(x - 1.1, top - 0.6, z - 1.1, x + 1.1, top + 1.0, z + 1.1, "rice")]

    def shroom(x, z):
        return disc(top, top + 1.3, 1.6, "shroom", x, z) + [box(x - 1.0, top + 1.3, z - 0.2, x + 1.0, top + 1.4, z + 0.2, "cream"), box(x - 0.2, top + 1.3, z - 1.0, x + 0.2, top + 1.41, z + 1.0, "cream")]

    def carrot(x, z):
        return disc(top, top + 0.7, 1.2, "carrot", x, z) + [box(x - 0.3, top + 0.7, z - 0.3, x + 0.3, top + 0.8, z + 0.3, "yolk")]

    def greens(x, z):
        return [box(x - 1.4, top - 0.5, z - 0.6, x + 1.4, top + 1.5, z - 0.1, "leaf"), box(x - 1.2, top - 0.5, z + 0.1, x + 1.5, top + 1.9, z + 0.6, "green")]

    def meat(x, z):
        return [box(x - 1.6, top - 0.2, z - 1, x + 1.6, top + 0.5, z + 1, "tuna"), box(x - 1.6, top + 0.5, z - 0.3, x + 1.6, top + 0.6, z + 0.1, "cream")]

    def bone(x, z):
        return [box(x - 0.5, top - 1, z - 0.5, x + 0.5, top + 3.4, z + 0.5, "bone"), box(x - 1.3, top + 3.4, z - 0.6, x - 0.1, top + 4.4, z + 0.6, "bone"), box(x + 0.1, top + 3.4, z - 0.6, x + 1.3, top + 4.4, z + 0.6, "bone")]

    # What is eaten first stands last.
    good = [greens(8, 11.6), carrot(8, 5), tofu(5.4, 8), shroom(10.8, 9.6), meat(8, 8), bone(11, 5.6), carrot(4.2, 10.2), tofu(8.2, 2.9), greens(4.6, 5), shroom(5.8, 12), carrot(12.3, 7.4), tofu(10.6, 12)]
    for each in good[:bowls * 2]:
        out += each
    for each in out:
        for end in ("from", "to"):
            each[end][1] = number(each[end][1] - down)
    return out


def hot_pot_model(bowls, down):
    return lines({"parent": "minecraft:block/block", "textures": {"particle": "bleach:item/crumbs", "stuff": "bleach:item/dish"}}, hot_pot(bowls, down))


def hot_pot_item():
    return json.dumps({"parent": "bleach:block/hot_pot_%d" % BOWLS, "display": {"gui": in_the_bag(hot_pot(BOWLS), 34, 225)}}, indent=2) + "\n"


TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def hot_pot_states():
    return json.dumps({"variants": {"bowls=%d,facing=%s,on_table=%s" % (bowls, side, low): {"model": "bleach:block/hot_pot_%d%s" % (bowls, "_low" if low == "true" else ""), **({"y": y} if y else {})}
                                    for bowls in range(1, BOWLS + 1) for side, y in TURNS.items() for low in ("false", "true")}}, indent=2) + "\n"


# ---- The cookie for little spirits ----

COOKIE = (
    ".......ee.......", "......eyye......", "......eyye......", ".....eyyyye.....", "eeeeeeyyyyeeeeee", "eyyyyyyyyyyyyyye", ".eyywyyyyyywyye.", "..eyykyyyykyye..", "...eykyyyykye...", "...epyykkyype...",
    "...eyyyyyyyye...", "..eyyyyyyyyyye..", "..eyyyyeeyyyye..", ".eyyyee..eeyyye.", ".eyee......eeye.", ".ee..........ee.")


def star_cookie():
    c = Canvas(16, 16)
    art(c, 0, 0, COOKIE, {"e": tones("b0702a")[0], "y": tones("f2c45c")[0], "w": tones("fbe6a4")[0], "k": tones("4a2c14")[0], "p": tones("f09a86")[0]})
    return c


# ---- The stove, its front to the north ----

def solid(x0, y0, z0, x1, y1, z1, what, skip=(), glow=False, cull=(), turn=None):
    """A box of a block's texture, which lies on it as it would on a whole block."""
    uvs = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0),
           "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    out = {"from": [number(v) for v in (x0, y0, z0)], "to": [number(v) for v in (x1, y1, z1)]}
    if turn:
        axis, angle, origin = turn
        out["rotation"] = {"origin": list(origin), "axis": axis, "angle": angle}
    if glow:
        out["shade"] = False
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
    out["faces"] = {side: {"uv": [number(max(0, min(16, v))) for v in uv], "texture": "#" + what, **({"cullface": side} if side in cull else {})} for side, uv in uvs.items() if side not in skip}
    return out


def round_solid(y0, y1, r, what, skip=()):
    s, c = r * 0.6, 0.85 * r
    return [solid(8 - r, y0, 8 - s, 8 + r, y1, 8 + s, what, skip), solid(8 - s, y0, 8 - r, 8 + s, y1, 8 + r, what, skip), solid(8 - c, y0 + 0.01, 8 - c, 8 + c, y1 - 0.01, 8 + c, what, skip)]


def round_wall(y0, y1, r, what):
    s, c = r * 0.6, 0.85 * r
    return [solid(8 - s, y0, 8 - r, 8 + s, y1, 9 - r, what), solid(8 - s, y0, 7 + r, 8 + s, y1, 8 + r, what), solid(8 - r, y0, 8 - s, 9 - r, y1, 8 + s, what), solid(7 + r, y0, 8 - s, 8 + r, y1, 8 + s, what)] \
        + [solid(min(a, b), y0, min(d, e), max(a, b), y1, max(d, e), what) for a, b in ((8 - c, 8.4 - s), (8 + c, 7.6 + s)) for d, e in ((8 - c, 8.4 - s), (8 + c, 7.6 + s))]


def lid(y, turn=None):
    s = 4.2
    return [solid(1.5, y, 8 - s, 14.5, y + 1, 8 + s, "wood", turn=turn), solid(8 - s, y, 1.5, 8 + s, y + 1, 14.5, "wood", turn=turn), solid(2.5, y + 0.01, 2.5, 13.5, y + 0.99, 13.5, "wood", turn=turn),
            solid(4, y + 1, 7, 12, y + 2, 9, "dark", turn=turn)]


def stove_model(phase):
    hot = phase in ("cooks", "bubbles")
    out = [solid(0, 0, 0, 16, 1, 16, "dark", cull=("down", "north", "south", "east", "west")), solid(0, 1, 0, 4, 10, 16, "clay", ("down",), cull=("north", "south", "west")),
           solid(12, 1, 0, 16, 10, 16, "clay", ("down",), cull=("north", "south", "east")), solid(4, 1, 7, 12, 10, 16, "clay", ("down", "east", "west"), cull=("south",)),
           solid(4, 7, 0, 12, 10, 7, "clay", ("east", "west", "south"), cull=("north",)), solid(3.5, 6.5, -0.4, 12.5, 7.5, 0.4, "iron"), solid(3, 1, -0.4, 4, 7.5, 0.4, "iron"), solid(12, 1, -0.4, 13, 7.5, 0.4, "iron"),
           solid(4, 1.02, 0, 12, 1.5, 7, "soot"), solid(4, 1.5, 6.9, 12, 7, 7, "soot", ("south", "east", "west", "up", "down")),
           solid(0, 10, 0, 16, 11, 16, "dark", cull=("north", "south", "east", "west"))]
    for x, z, turn in ((8, 3, 22.5), (8, 4.4, -22.5)):
        out.append(solid(5, 1.5, z - 0.7, 11, 2.9, z + 0.7, "log", turn=("y", turn, (x, 2, z))))
    if hot:
        out += [solid(4.4, 1.5, z, 11.6, 7, z, "fire", ("east", "west", "up", "down"), True) for z in (2, 4.5)]
    out += round_wall(11, 15, 6, "iron") + round_wall(14.2, 15.2, 6.5, "iron") + round_solid(11, 12, 5.4, "iron")
    if hot:
        out += round_solid(12, 14.4, 5.2, "soup", ("down",))
    if phase == "bubbles":
        out += round_solid(14.4, 15.8, 5.6, "foam") + [solid(x, 14.9, z, x + r, 14.9 + r, z + r, "foam") for x, z, r in ((1, 4, 2), (8.6, 0.9, 2.2), (13, 5, 2), (12.6, 10, 1.6), (4, 12.8, 2.2), (4.6, 1.4, 1.6), (1, 8.8, 1.6))]
        out += lid(16.6)
    elif phase != "ready":
        out += lid(15.2)
    return lines({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {
        "particle": "bleach:block/white_plaster", "clay": "bleach:block/white_plaster", "dark": "bleach:block/black_plaster", "iron": "bleach:block/stove_pot", "soot": "minecraft:block/coal_block",
        "log": "minecraft:block/oak_log", "wood": "bleach:block/low_table", "fire": "minecraft:block/fire_0", "soup": "bleach:block/stove_soup", "foam": "bleach:block/stove_foam"}}, out)


IRON = tones("1a1b21", "26272f", "33353f", "444753", "5a5e6c", "7d8292")
SOUP = tones("a8501c", "c0662a", "d57f3a", "e89a50", "f5b76c")
FOAM = tones("f0c27a", "f7d498", "fde5b8", "fff3d8", "ffffff")


def stove_pot():
    """The pot's iron, cast in rings."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(IRON, 0.40 + 0.35 * (cloud(x, y, 4, 31) - 0.5) + (0.28 if y in (1, 2) else -0.15 if y == 4 else 0) + 0.10 * (scatter(x, y, 33) - 0.5)))
    return c


def stove_soup():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(SOUP, 0.5 + 0.9 * (cloud(x, y, 4, 35) - 0.5)))
    return c


def stove_foam():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(FOAM, 0.55 + 0.9 * (cloud(x, y, 4, 37) - 0.5) + 0.3 * (scatter(x, y, 38) - 0.5)))
    return c


PHASES = ("idle", "cooks", "bubbles", "ready")


def stove_states():
    return json.dumps({"variants": {"facing=%s,phase=%s" % (side, phase): {"model": "bleach:block/stove_" + phase, **({"y": y} if y else {})} for phase in PHASES for side, y in TURNS.items()}}, indent=2) + "\n"


# ---- The fridge and the counter, their fronts to the north ----

ENAMEL = tones("b4c6cc", "cad8dc", "dce6e8", "eaf0f1", "f8fbfb")
CHILL = tones("8fb4c8", "abcbdb", "c6dfea", "dcedf4", "f0f9fc")
OAK = tones("5c3a22", "74492c", "8a5a37", "9e6b44", "b47f54")
# What sticks on its door: a Hollow's mask, a heart, a star and a child's drawing.
MAGNETS = {
    "fridge_top": (2, 5, (".kkkkk..rr.rr", "kwwwrwk.rrrrr", "kwkwkwk.rrrrr", "kwwwrwk..rrr.", ".kwkwk....r..", "..kkk........")),
    "fridge_bottom": (3, 2, ("pppppp...y...", "pbppop..yyy..", "pppopp.yyyyy.", "pgggop..yyy..", "pgpgpp..y.y..", "pppppp.......")),
}
MAGNET_INK = {"w": tones("f6f2e6")[0], "k": tones("1c1a22")[0], "r": tones("d83a48")[0], "y": tones("f6c840")[0], "p": tones("fbf3d8")[0], "b": tones("5a9ae0")[0], "o": tones("f08a3a")[0], "g": tones("5cae50")[0]}


def enamel(c, seed):
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(ENAMEL, 0.66 + 0.10 * (cloud(x, y, 5, seed) - 0.5) + 0.05 * (scatter(x, y, seed) - 0.5)))


def fridge_side():
    c = Canvas(16, 16)
    enamel(c, 51)
    return c


def fridge_door(name):
    def draw():
        c = Canvas(16, 16)
        enamel(c, 53)
        for i in range(16):
            # Light along the top and left of the door, shade along its foot and right.
            c.put(i, 0, pick(ENAMEL, 0.95))
            c.put(0, i, pick(ENAMEL, 0.9))
            c.put(i, 15, pick(ENAMEL, 0.2))
            c.put(15, i, pick(ENAMEL, 0.3))
        x, y, rows = MAGNETS[name]
        art(c, x - 1, y, rows, MAGNET_INK)
        return c
    draw.__name__ = name
    return draw


def fridge_inside():
    """Its back wall, lit and frosty."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            edge = min(x, 15 - x) / 7.5
            c.put(x, y, pick(CHILL, 0.35 + 0.45 * edge + 0.25 * (cloud(x, y, 4, 57) - 0.5) + (0.2 if scatter(x, y, 58) > 0.93 else 0)))
    return c


def counter_front():
    """Two doors of wood in frames, a brass knob on each."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            side = x % 8
            light = 0.50 + 0.30 * (grain(x, y, 61) - 0.5)
            if side in (0, 7) or y in (1, 14):
                light += 0.16
            elif side in (1, 6) or y in (2, 13):
                light -= 0.20
            if y in (0, 15) or x in (0, 15) and side != 7:
                light = 0.18
            c.put(x, y, pick(OAK, light))
    for x in (6, 9):
        c.put(x, 7, tones("f0cc62")[0])
        c.put(x, 8, tones("a8802c")[0])
    return c


def counter_side():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(OAK, 0.44 + 0.34 * (grain(x, y, 63) - 0.5) + (0.14 if x in (0, 15) else 0) - (0.2 if y == 15 else 0)))
    return c


FRIDGE = {"particle": "bleach:block/fridge_side", "side": "bleach:block/fridge_side", "in": "bleach:block/fridge_inside", "stuff": "bleach:item/dish"}


def fridge_model(half, opened):
    top = half == "top"
    low, high = (0, 15.5) if top else (1, 16)
    outer = ("south", "east", "west", "up" if top else "down")
    door = "#door"
    out = [] if top else [solid(0.5, 0, 2.5, 15.5, 1, 15.5, "foot", ("up",), cull=("down",))]
    if opened:
        out += [solid(0, low, 2, 1, high, 16, "side", cull=outer), solid(15, low, 2, 16, high, 16, "side", cull=outer), solid(1, low, 14, 15, high, 16, "side", ("north",), cull=outer),
                solid(1, low, 13.9, 15, high, 14, "in", ("south", "east", "west", "up", "down"), True), solid(1, high - 1, 2, 15, high, 14, "side", ("east", "west", "south")), solid(1, low, 2, 15, low + 1, 14, "side", ("east", "west", "south"))]
        # The door, swung out on its hinge.
        out += [solid(14.5, low, -12.5, 16, high, 2, "door_side"), box(13.5, low + 2, -11, 14.5, low + 3, 0, "steel"), box(13.5, low + 8.5, -11, 14.5, low + 9.5, 0, "steel")]
        cold = []
        if top:
            cold += [box(1, 7.4, 3, 15, 8, 14, "glass"), box(2, 1, 5, 6, 5, 9, "ice"), box(6.6, 1, 6, 10.2, 4.6, 9.6, "ice"), box(3.4, 5, 6, 7, 7.2, 9.6, "ice"), box(11, 1, 5, 14, 5, 8, "pink"), box(11, 5, 5, 14, 5.8, 8, "porcelain"),
                     box(2, 8, 6, 7, 11, 11, "salmon"), box(8.4, 8, 5, 9, 9.6, 5.6, "wood"), box(8, 9.6, 4.8, 9.4, 13, 5.8, "syrup"), box(10.8, 8, 5, 11.4, 9.6, 5.6, "wood"), box(10.4, 9.6, 4.8, 11.8, 13, 5.8, "green")]
        else:
            cold += [box(1, 6, 3, 15, 6.6, 14, "glass"), box(1, 11, 3, 15, 11.6, 14, "glass"), box(2, 2, 5, 7, 5, 11, "leaf"), box(8, 2, 5, 14, 4.6, 11, "glass"), box(9, 4.6, 6, 11, 5.6, 8, "berry"), box(11.4, 4.6, 7, 13.4, 5.6, 9, "carrot"),
                     box(2, 6.6, 5, 4.4, 10.6, 7.4, "porcelain"), box(2.4, 10.6, 5.4, 4, 11, 7, "blue"), box(5.4, 6.6, 5, 8, 9, 9, "egg"), box(9, 6.6, 5, 14, 7.2, 10, "porcelain"), box(9.6, 7.2, 5.6, 13.4, 9.4, 9.4, "cake"), box(10.6, 9.4, 6.6, 12.4, 10.4, 8.4, "berry"),
                     box(2, 11.6, 5, 6, 14, 9, "red"), box(7.4, 11.6, 5, 9.4, 15, 7, "salmon"), box(10.6, 11.6, 5, 13.6, 14, 8, "tuna")]
        for x, z, what in ((13.4, -9.5, "broth"), (13.4, -6, "green"), (13.4, -2.5, "pink")):
            cold.append(box(x - 0.6, low + 3, z - 1, x + 1, low + 7.4, z + 1, what))
        out += cold
    else:
        out += [solid(0, low, 2, 16, high, 16, "side", ("north",) if top else ("north", "up"), cull=outer), solid(0, low, 0.5, 16, high - (0 if top else 0.4), 2, "door_side", ("north",)), solid(0, low, 0.5, 16, high - (0 if top else 0.4), 2.01, "door", ("south", "east", "west", "up", "down"))]
        out += [box(1.2, low + 1.5 if top else 9, -0.6, 2.2, low + 7 if top else 15, 0.1, "steel"), box(1.2, low + 1.5 if top else 9, 0.1, 2.2, low + 2.5 if top else 10, 0.5, "steel"), box(1.2, low + 6 if top else 14, 0.1, 2.2, low + 7 if top else 15, 0.5, "steel")]
    return lines({"parent": "minecraft:block/block", "textures": {**FRIDGE, "door": "bleach:block/fridge_" + half, "door_side": "bleach:block/fridge_side", "foot": "bleach:block/black_plaster"}}, out)


def fridge_states():
    return json.dumps({"variants": {"facing=%s,half=%s,open=%s" % (side, half, opened): {"model": "bleach:block/fridge_%s%s" % ("top" if half == "upper" else "bottom", "_open" if opened == "true" else ""), **({"y": y} if y else {})}
                                    for side, y in TURNS.items() for half in ("lower", "upper") for opened in ("false", "true")}}, indent=2) + "\n"


def fridge_item():
    """Both halves in one, small enough for its place."""
    def put(model, up):
        out = json.loads(model)["elements"]
        for each in out:
            for end in ("from", "to"):
                each[end][1] = number(each[end][1] + up)
            for face in each["faces"].values():
                face.pop("cullface", None)
                face["texture"] = "#top_door" if up and face["texture"] == "#door" else face["texture"]
        return out
    elements = put(fridge_model("bottom", False), 0) + put(fridge_model("top", False), 16)
    return lines({"parent": "minecraft:block/block", "textures": {**FRIDGE, "door": "bleach:block/fridge_bottom", "top_door": "bleach:block/fridge_top", "door_side": "bleach:block/fridge_side", "foot": "bleach:block/black_plaster"},
                  "display": {"gui": in_the_bag(elements, 30, 215), "fixed": {"rotation": [0, 180, 0], "translation": [0, -4, 0], "scale": [0.5] * 3}, "ground": {"translation": [0, 2, 0], "scale": [0.25] * 3}}}, elements)


def counter_model():
    out = [solid(0, 0, 2, 16, 1, 16, "foot", cull=("down", "south", "east", "west")), solid(0, 1, 1, 16, 14, 16, "front", ("south", "east", "west", "up", "down")),
           solid(0, 1, 1, 16, 14, 16, "side", ("north", "up"), cull=("south", "east", "west")), solid(0, 14, 0, 16, 16, 16, "top", cull=("north", "south", "east", "west", "up"))]
    return lines({"parent": "minecraft:block/block", "textures": {"particle": "bleach:block/counter_side", "front": "bleach:block/counter_front", "side": "bleach:block/counter_side", "top": "bleach:block/black_plaster", "foot": "bleach:block/black_plaster"}}, out)


# ---- The icons of what a dish does: a bowl's worth of it, 18 by 18 ----

INK = {letter: tones(code)[0] for letter, code in {
    "k": "2a1c18", "w": "fff6e4", "s": "d8ccb8", "r": "e04050", "d": "a02030", "p": "f8a0c0", "q": "d06a94", "b": "4aa8e8", "n": "2c74b8", "c": "a8e4ff", "g": "66c04c", "h": "3a8a30",
    "y": "ffd94f", "o": "f0902c", "e": "c0601a", "t": "b07a40", "u": "7c5028"}.items()}
ICONS = {
    # A swirl of reiryoku.
    "focus": ("......nnnnnn......", "....nnbbbbbbnn....", "...nbbccccccbbn...", "..nbccwwwwwwccbn..", "..nbcwwcccccwcbn..", ".nbcwwcbbbbccwcbn.", ".nbcwcbnnnnbcwcbn.", ".nbcwcbn..nbcwcbn.",
              ".nbcwcbnnbbccwcbn.", ".nbcwwcbbccwwcbn..", "..nbcwwcccwwcbbn..", "..nbbcwwwwwcbbn...", "...nbbccccbbbn....", "....nnbbbbnnn.....", "......nnnn........"),
    # A sandal with wings.
    "quick": ("..................", "...ww.............", "..wwsw............", ".wwwsww..yy.......", "..wwwsww.oyy......", ".wwwwwswwooyy.....", "..wwwwwswkooy.....", "...wwwwwskkoyy....", "....wwwwkkkkoyy...",
              "......kkoooookyy..", "....kkoooooooookk.", "..kkoyyyyyyyyyyook", ".koyyyyyyyyyyyyyok", ".kkkkkkkkkkkkkkkk.", "..uuuuuuuuuuuuuu.."),
    # A spring.
    "spring": ("....pppppppppp....", "...pwwwwwwwwwwp...", "...qppppppppppq...", "....qqqqqqqqqq....", "...ss.............", "....sswwww........", "........wwwwss....", "............kss...", "........sswwk.....", "....sswwwk........",
               "...sskk...........", "....sswwww........", "........wwwwss....", "...............ss.", "...kkkkkkkkkkkk...", "..kssssssssssssk..", "..kkkkkkkkkkkkkk.."),
    # A fish.
    "swim": ("..................", "..................", "......nnnnnn......", "....nnbbbbbbnn..nn", "...nbbcccccbbbnnbn", "..nbcccccccccbbbbn", ".nbckwccccccccbbbn", ".nbckkcccbccccbbbn", "nbbcccccbbcccbbbbn", ".nbbcccbbbccbbbbbn",
             "..nbbbbbbbbbbbnnbn", "...nnbbbbbbbnn..nn", ".....nnnnnnn......", "..................", "..cc....cc...cc...", "....cc....cc......"),
    # A snowflake.
    "cool": ("........cc........", "......c.ww.c......", ".......cwwc.......", "..c..c..ww..c..c..", "..cw.cc.ww.cc.wc..", "...wwwc.ww.cwww...", "....cwwwwwwwwc....", "..cccc.wwww.cccc..", "cwwwwwwwbbwwwwwwwc", "cwwwwwwwbbwwwwwwwc",
             "..cccc.wwww.cccc..", "....cwwwwwwwwc....", "...wwwc.ww.cwww...", "..cw.cc.ww.cc.wc..", "..c..c..ww..c..c..", ".......cwwc.......", "......c.ww.c......", "........cc........"),
    # A bowl that steams.
    "warm": ("....s....s....s...", "...s....s....s....", "...s....s....s....", "....s....s....s...", ".....s....s....s..", "....s....s....s...", "..................", ".kkkkkkkkkkkkkkkk.", "kyyooyyyooyyyooyyk", "krrrrrrrrrrrrrrrrk", "krwrrrrrrrrrrrrrdk",
             ".krwrrrrrrrrrrrdk.", ".krrrrrrrrrrrrddk.", "..krrrrrrrrrrddk..", "...kkrrrrrrddkk...", ".....kkkkkkkk.....", "....kddddddddk....", "....kkkkkkkkkk...."),
    # An arm.
    "strong": ("..................", "...kkkk...........", "..kwwwwk..........", "..kwwwwwk.........", "..kwwwwwk.........", "...kwwwk..........", "...kwwsk...kkkk...", "...kwwsk..kwwwwkk.", "...kwwsk.kwwwwwwwk", "...kwwskkwwwwwwwwk",
               "...kwwwswwwwwwwwwk", "...kwwwwsswwwwwwsk", "...kswwwwwwwwwwwsk", "....kswwwwwwwwwsk.", ".....ksswwwwwssk..", "......kkssssskk...", "........kkkkk....."),
    # A heart with another behind it.
    "hearty": ("..................", "...kkk...kkk......", "..krrrk.krrrk.....", ".krwwrrkrrrrrk....", ".krwrrrrrrrrrdk...", ".krrrrrrrrrrrdk...", ".krrrrrrrrrrddk...", "..krrrrrrrrddk.ww.", "...krrrrrrddk..ww.", "....krrrrddk.wwwwww",
               ".....krrddk..wwwwww", "......kddk.....ww.", ".......kk......ww.", ".................."),
    # A pot, and a heart over it.
    "company": ("......rr..rr......", ".....rwrrrrrr.....", ".....rrrrrrrd.....", "......rrrrrd......", ".......rrrd.......", "........rd........", "..................", "..s..kkkkkkkk..s..", ".kkkkyyoyyoyykkkk.",
                "kuukwwwwwwwwwwkuuk", ".kkttttttttttttkk.", "..kettttttttttuk..", "..kettttttttttuk..", "...kettttttttuk...", "....kkkkkkkkkk....", "...kddddddddddk...", "...kkkkkkkkkkkk..."),
}


def icon(name):
    def draw():
        c = Canvas(18, 18)
        rows = ICONS[name]
        art(c, 0, (18 - len(rows)) // 2, [row.ljust(18, ".")[:18] for row in rows], INK)
        return c
    draw.__name__ = "meal_" + name
    return draw


TEXTURES = {"item/dish.png": stuff, "item/star_cookie.png": star_cookie, "item/crumbs.png": crumbs, "block/stove_pot.png": stove_pot, "block/stove_soup.png": stove_soup, "block/stove_foam.png": stove_foam}
TEXTURES.update({"block/fridge_side.png": fridge_side, "block/fridge_top.png": fridge_door("fridge_top"), "block/fridge_bottom.png": fridge_door("fridge_bottom"), "block/fridge_inside.png": fridge_inside,
                 "block/counter_front.png": counter_front, "block/counter_side.png": counter_side})
TEXTURES.update({"mob_effect/meal_%s.png" % name: icon(name) for name in ICONS})
# Every other file made here, by its path under assets/bleach.
FILES = {"models/item/%s.json" % name: (lambda name=name: dish_model(name)) for name in DISHES}
FILES.update({"models/block/stove_%s.json" % phase: (lambda phase=phase: stove_model(phase)) for phase in PHASES})
FILES["models/item/dish.json"] = on_a_table
FILES.update({"models/block/hot_pot_%d%s.json" % (bowls, name): (lambda bowls=bowls, down=down: hot_pot_model(bowls, down)) for bowls in range(1, BOWLS + 1) for name, down in (("", 0), ("_low", 8))})
FILES["blockstates/hot_pot.json"] = hot_pot_states
FILES["models/item/hot_pot.json"] = hot_pot_item
FILES["models/item/star_cookie.json"] = lambda: json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "bleach:item/star_cookie"}}, indent=2) + "\n"
FILES["blockstates/stove.json"] = stove_states
FILES["models/item/stove.json"] = lambda: json.dumps({"parent": "bleach:block/stove_idle"}, indent=2) + "\n"
FILES.update({"models/block/fridge_%s%s.json" % (half, name): (lambda half=half, opened=opened: fridge_model(half, opened)) for half in ("top", "bottom") for name, opened in (("", False), ("_open", True))})
FILES["blockstates/fridge.json"] = fridge_states
FILES["models/item/fridge.json"] = fridge_item
FILES["models/block/counter.json"] = counter_model
FILES["models/item/counter.json"] = lambda: json.dumps({"parent": "bleach:block/counter"}, indent=2) + "\n"
FILES["blockstates/counter.json"] = lambda: json.dumps({"variants": {"facing=" + side: {"model": "bleach:block/counter", **({"y": y} if y else {})} for side, y in TURNS.items()}}, indent=2) + "\n"
