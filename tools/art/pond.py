"""The garden's pond: the koi in their colours, the bucket one is carried in, and lotus flowers. Writes their models too. The koi are
named as in KoiColour.java, and their boxes are those of KoiModel.java."""
from garden import DEEP, dump
from paint import Canvas, art, faces, mix, pick, scatter, tones

WHITE = tones("c8c4bc", "e2ded6", "f4f1ea", "fffdf8")
RED = tones("9c2414", "c8341c", "e44a28", "f2683c")
BLACK = tones("121216", "1e1e26", "2c2c38", "40404e")
GOLD = tones("a86c10", "d2931c", "f0b62c", "fcd75a", "fff2a4")
SILVER = tones("a8b0bc", "c8ced8", "e2e6ee", "f6f8fc", "ffffff")
SLATE = tones("34506c", "46688a", "5f86a8", "86a8c4")
ORANGE = tones("b04a0c", "dc6a14", "f4862a", "fca84c")

# Each box of the model: where its net lies, its size, and where it is, front at the smaller z.
BOXES = {"body": (0, 0, (4, 4, 8), (-2, -2, -4)), "head": (24, 0, (3, 4, 4), (-1.5, -1.9, -8)), "tail": (0, 13, (2, 3, 4), (-1, -1.8, 4))}
# Patches as seen from above: where along the back, to which side, and how large.
RED_ONES = ((-6.2, 0.3, 1.9), (-1.2, -0.9, 2.5), (3.4, 0.9, 2.1), (6.8, -0.3, 1.4))
BLACK_ONES = ((-3.2, 1.4, 1.0), (1.4, 1.7, 1.2), (1.0, -1.8, 0.8), (5.4, -1.0, 1.0))
WHITE_ONES = ((-4.4, -0.9, 1.5), (0.8, 0.9, 1.6), (5.4, 0.2, 1.3))


def within(spots, x, y, z):
    """Whether this place lies in one of these patches, which reach over the back and down the sides, with a ragged edge."""
    ragged = 0.5 * (scatter(int(x * 2 + 20), int(z * 2 + 40), 401) - 0.5)
    return any((z - at) ** 2 + ((x - side) * 0.8) ** 2 + (max(0.0, y + 1.2) * 0.85) ** 2 < (size + ragged) ** 2 for at, side, size in spots)


def skin(name, x, y, z):
    """The colour of a koi here: x to its left, y down from -2 to 2, z from its nose at -8 to its tail."""
    light = 0.78 - 0.15 * (y + 2) + 0.25 * (scatter(int(x * 2 + 20), int(z * 2 + y * 16 + 90), 402) - 0.5)
    if name == "kohaku":
        return pick(RED if within(RED_ONES, x, y, z) else WHITE, light)
    if name == "sanke":
        return pick(BLACK if within(BLACK_ONES, x, y, z) else RED if within(RED_ONES, x, y, z) else WHITE, light)
    if name == "showa":
        return pick(RED if within(RED_ONES[:3], x + 0.6, y, z + 1.4) else WHITE if within(WHITE_ONES, x, y, z) or y > 1.2 else BLACK, light)
    if name == "tancho":
        return pick(RED if within(((-6.0, 0.0, 1.6),), x, y, z) else WHITE, light)
    if name == "asagi":
        if y > 0.6 or (z < -5 and y > -0.6):
            return pick(RED, light + 0.3)
        # Scales with a dark edge, as a net over its back.
        return pick(SLATE, 0.15 if int(z * 2 + 40) % 4 == (0 if int(x * 2 + 20) % 4 < 2 else 2) else light) if z > -4 else pick(WHITE, light)
    if name == "goldfish":
        return pick(ORANGE if y < 1.2 else GOLD, light)
    return pick(GOLD if name == "ogon" else SILVER, light + (0.14 if int(z * 2 + x + 40) % 3 == 0 else 0.0))


FINS = {"kohaku": WHITE, "sanke": WHITE, "showa": BLACK, "tancho": WHITE, "asagi": RED, "goldfish": ORANGE, "ogon": GOLD, "platinum": SILVER}


def koi(name):
    def draw():
        c = Canvas(64, 32)
        for part, (u, v, (w, h, d), (x0, y0, z0)) in BOXES.items():
            for side, (left, top, right, bottom) in enumerate(faces(u, v, w, h, d)):
                for py in range(top, bottom):
                    for px in range(left, right):
                        i, j = px - left + 0.5, py - top + 0.5
                        at = {0: (x0 + i, y0, z0 + d - j), 1: (x0 + i, y0 + h, z0 + d - j), 2: (x0, y0 + j, z0 + d - i), 3: (x0 + i, y0 + j, z0), 4: (x0 + w, y0 + j, z0 + i), 5: (x0 + w - i, y0 + j, z0 + d)}[side]
                        c.put(px, py, skin(name, *at))
        # Eyes on both sides of the head, and a mouth.
        for left, near in ((24, 3), (31, 0)):
            x = left + (2 if near == 3 else 1)
            c.put(x, 5, tones("0c0c10")[0])
            c.put(x, 4, mix(c.get(x, 4), (255, 255, 255, 255), 0.35))
        c.put(29, 6, mix(c.get(29, 6), (60, 20, 20, 255), 0.5))
        row = FINS[name]
        # The tail: two lobes, a notch between them, with rays.
        for z in range(5):
            for y in range(6):
                if abs(y - 2.5) >= z - 2.2 and (z > 0 or 1 <= y <= 4):
                    for px in (24 + z, 24 + 9 - z):
                        c.put(px, 8 + 5 + y, pick(row, 0.85 - 0.12 * z + 0.2 * ((y + z) % 2)))
        # The fin on its back: high in front, low behind. Its net's two sides lie beside each other.
        for z in range(6):
            for y in range(2):
                if y == 1 or z in (1, 2, 3):
                    for px in (36 + 5 - z, 36 + 6 + z):
                        c.put(px, 8 + 6 + y, pick(row, 0.8 - 0.1 * z + 0.15 * (z % 2)))
        # Those at its sides, from above and from below: round, with rays.
        for over in range(4):
            for z in range(3):
                if not (over == 0 and z == 2) and not (over == 0 and z == 0):
                    for left in (40 + 3, 40 + 3 + 4):
                        c.put(left + over, z, pick(row, 0.55 + 0.12 * over + 0.15 * (z % 2)))
        return c
    draw.__name__ = "koi " + name
    return draw


BUCKET = ("................", "................", "....wrrw..o.....", "...wrrrww.oo....", "..kwrkwwwrro....", ".kkwwwwrrrokkk..", ".kbwwwbbrrbbbk..", ".khbbbbbbbbbdk..", ".kihhbbbbbddsk..", "..kiihhddddsk...", "..kiiiissssdk...", "..kiiiisssdk....", "...kiiissssk....", "...kiiisssk.....", "....kkkkkk......", "................")


def bucket():
    c = Canvas(16, 16)
    inks = {"k": "3a3a3e", "i": "d8d8dc", "s": "a8a8ae", "d": "7c7c84", "h": "f4f4f6", "b": "3f76e4", "w": "fbf8f0", "r": "e44a28", "o": "f2683c"}
    art(c, 0, 0, BUCKET, {letter: tones(code)[0] for letter, code in inks.items()})
    c.put(5, 4, tones("121216")[0])
    return c


PINK = tones("c04878", "dc6c98", "f094b6", "fabcd2", "ffe2ec")
PALE = tones("b8bcc4", "d6d8dc", "ecedee", "f9f9f7", "ffffff")


def pad():
    """A lotus leaf from above: round, with a notch, and veins from its middle."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far = (dx * dx + dy * dy) ** 0.5
            if far < 7.6 and not (dy > 1 and abs(dx) < dy * 0.35):
                vein = abs(dx) < 0.6 or abs(dy) < 0.6 or abs(abs(dx) - abs(dy)) < 0.6
                c.put(x, y, pick(DEEP, 0.42 + (0.28 if vein and far > 1 else 0.0) - (0.2 if far > 6.6 else 0.0) + 0.15 * (scatter(x, y, 410) - 0.5)))
    return c


PETALS = {True: ("................", "................", "................", "................", ".......cc.......", "......cddc......", "..b...cddc...b..", "..cb.bcddcb.bc..", "..ccbccddccbcc..", "a.bccbcddcbccb.a", "ba.bccbddbccb.ab", "cbaabccyyccbaabc", ".cbbaabyybaabbc.", "..cbbbaaaabbbc..", "....ccbbbbcc....", "................"),
          False: ("................", "................", "................", "................", "................", ".......c........", ".......cc.......", "......bddb......", "......bddb......", ".....bccdcb.....", ".....bccdcb.....", ".....bbcccb.....", "......bbcb......", "......gbbg......", ".......gg.......", "................")}


def flower(row, is_open):
    def draw():
        c = Canvas(16, 16)
        art(c, 0, 0, PETALS[is_open], {"a": row[0], "b": row[1], "c": row[2], "d": row[3], "y": tones("f6cf4c")[0], "g": DEEP[3]})
        return c
    draw.__name__ = "lotus " + ("open" if is_open else "closed")
    return draw


def lotus_icon(row):
    def draw():
        c, leaf, top = Canvas(16, 16), pad(), flower(row, True)()
        for y in range(8):
            for x in range(16):
                c.put(x, y + 8, leaf.get(x, y * 2))
        for y in range(4, 16):
            for x in range(16):
                if top.get(x, y)[3]:
                    c.put(x, y - 2, top.get(x, y))
        return c
    draw.__name__ = "lotus"
    return draw


LOTUS = {"pink_lotus": PINK, "white_lotus": PALE}
TEXTURES = {"entity/koi/%s.png" % name: koi(name) for name in FINS}
TEXTURES.update({"item/koi_bucket.png": bucket, "block/lotus_pad.png": pad})
for _name, _row in LOTUS.items():
    TEXTURES.update({"block/%s_open.png" % _name: flower(_row, True), "block/%s_closed.png" % _name: flower(_row, False), "item/%s.png" % _name: lotus_icon(_row)})


def lotus_model(name, state):
    """A leaf on the water, and the flower over it on two crossed planes."""
    turn = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
    elements = [{"from": [0, 0.25, 0], "to": [16, 0.25, 16], "shade": False, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#pad"}, "down": {"uv": [0, 16, 16, 0], "texture": "#pad"}}}]
    for low, high, sides in (([2, 0, 8], [14, 12, 8], ("north", "south")), ([8, 0, 2], [8, 12, 14], ("west", "east"))):
        elements.append({"from": low, "to": high, "rotation": turn, "shade": False, "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#flower"} for side in sides}})
    return dump({"ambientocclusion": False, "render_type": "minecraft:cutout", "textures": {"particle": "#flower", "pad": "bleach:block/lotus_pad", "flower": "bleach:block/%s_%s" % (name, state)}, "elements": elements})


def lotus_states(name):
    return dump({"variants": {"open=%s" % value: [{"model": "bleach:block/%s_%s" % (name, state), **({"y": y} if y else {})} for y in (0, 90, 180, 270)] for value, state in (("true", "open"), ("false", "closed"))}})


def flat(name):
    return dump({"parent": "minecraft:item/generated", "textures": {"layer0": "bleach:item/" + name}})


FILES = {"models/item/%s.json" % name: (lambda name=name: flat(name)) for name in ("koi_bucket", *LOTUS)}
FILES["models/item/koi_spawn_egg.json"] = lambda: dump({"parent": "minecraft:item/template_spawn_egg"})
FILES.update({"blockstates/%s.json" % name: (lambda name=name: lotus_states(name)) for name in LOTUS})
FILES.update({"models/block/%s_%s.json" % (name, state): (lambda name=name, state=state: lotus_model(name, state)) for name in LOTUS for state in ("open", "closed")})
