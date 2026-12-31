"""The mod's own beasts among the Hollows: spider, hound, serpent, bat, brute, scorpion and lizard, the parts a Hollow
player grows from them, and that player's own body and mask. All are drawn two pixels to the model's one, so that fur, scales and masks have room.

A box of a model is painted face by face. What covers it is a function of a Spot, which says where on the box a pixel lies
and how much light falls there; it answers with a colour.
"""
from paint import CLEAR, Canvas, cloud, faces, mix, pick, scatter, tones

FINE = 2
"""How many pixels of a sheet go to one of the model's."""
TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK = range(6)
FACE_LIGHT = (0.70, 0.26, 0.48, 0.58, 0.48, 0.44)

BONE = tones("6f675a", "938a78", "b3aa96", "cfc7b3", "e2dbc9", "efeadb", "faf7ec")
VOID, VOID_RIM = (7, 5, 12, 255), (24, 18, 32, 255)
SPIDER = tones("0d0c13", "16141f", "211e2e", "2f2a41", "413a58", "574f75", "766d98")
SPIDER_MARK = tones("5d2a33", "8c3f45", "b8625b")
HOUND = tones("111217", "1b1d25", "272a35", "363b49", "4a5162", "647084", "8b98a8")
ASH = tones("2a2c33", "444750", "646873", "8a8e98", "b0b4ba", "d2d5d8")
SERPENT = tones("0f1c17", "183026", "234637", "325f49", "487d5f", "6a9f7b", "9cc39b")
SERPENT_BELLY = tones("5c6446", "7d8460", "a0a57e", "c0c39d", "d9dabb")
SERPENT_EYE = tones("7a4f12", "b98324", "e8bd52")
BAT = tones("1a1420", "2a2032", "3b2d45", "50405b", "6a5876", "897796", "aa9ab5")
BAT_SKIN = tones("3a1522", "561f30", "743043", "934859", "b26672", "cf8a90")
BRUTE = tones("231814", "37271f", "4d382c", "654b3a", "7f614b", "9a7a60", "b7977b")
BRUTE_HAIR = tones("16100f", "241a18", "352723", "483630", "5e4940")
SCORPION = tones("44351f", "62502f", "857044", "a78f5d", "c4ae7c", "dcca9d", "efe3c2")
VENOM = tones("2f1440", "4f2168", "753796", "9d59bd", "c78be0", "ecc4fa")
LIZARD = tones("7d6a49", "a08c66", "c2b088", "d8c9a4", "e8dcbe", "f4ecd6")
LIZARD_BAND = tones("5a4830", "75603f", "927a52")
CRACK = (70, 62, 58, 255)


class Spot:
    """A pixel on a face of a box: (x, y) on the sheet; (u, v) on the face, which is w wide and h high; and its light."""

    def __init__(self, x, y, u, v, w, h, face):
        self.x, self.y, self.u, self.v, self.w, self.h, self.face = x, y, u, v, w, h, face
        across, down = (2 * u + 1) / w - 1, (2 * v + 1) / h - 1
        light = FACE_LIGHT[face] - 0.12 * across * across
        if face not in (TOP, BOTTOM):
            light -= 0.14 * down                      # what is higher is lighter
            if v == h - 1 and h > 4:
                light -= 0.10
            if v == 0 and h > 4:
                light += 0.08
        elif h > 4 and w > 4 and (u in (0, w - 1) or v in (0, h - 1)):
            light -= 0.05
        self.light = light


def cover(c, part, look, only=None):
    """Covers the faces of a model's box (all, or only these) with a look."""
    for face, (x0, y0, x1, y1) in enumerate(faces(*part)):
        if only is not None and face not in only:
            continue
        x0, y0, x1, y1 = x0 * FINE, y0 * FINE, x1 * FINE, y1 * FINE
        for y in range(y0, y1):
            for x in range(x0, x1):
                colour = look(Spot(x, y, x - x0, y - y0, x1 - x0, y1 - y0, face))
                if colour is not None:
                    c.put(x, y, colour)


def corner(part, face):
    """The top left pixel of a face of a box."""
    x0, y0, _, _ = faces(*part)[face]
    return x0 * FINE, y0 * FINE


def noise(spot, cell, seed, tall=None):
    return cloud(spot.x, spot.y, cell, seed, 256, 256, tall)


def fur(row, seed, rough=0.42, long=4):
    """Hair lying down the body in tufts."""
    def look(s):
        strand = cloud(s.x, s.y, 1, seed, 256, 256, long)
        tuft = noise(s, 4, seed + 1)
        return pick(row, s.light + rough * (strand - 0.5) + 0.5 * rough * (tuft - 0.5))
    return look


def scales(row, seed, size=4):
    """Scales in rows, each half a scale along from the row above: lit at the root, dark at the lip."""
    def look(s):
        line = s.y // size
        i, j = (s.x + (size // 2) * (line % 2)) % size, s.y % size
        edge = (0.10, 0.04, -0.02, -0.18)[j * 4 // size]
        if j == size - 1 and i in (0, size - 1):
            edge -= 0.10
        if i == 0:
            edge -= 0.08
        own = 0.16 * (scatter((s.x + (size // 2) * (line % 2)) // size, line, seed) - 0.5)
        return pick(row, s.light + edge + own)
    return look


def shell(row, seed, band=8):
    """Plates of shell lapping over each other, each with a lit edge and a seam under it, flecked."""
    def look(s):
        j = s.v % band
        edge = 0.20 if j == 0 else 0.06 if j == 1 else -0.12 if j == band - 2 else -0.34 if j == band - 1 else 0
        fleck = 0.20 * (noise(s, 2, seed) - 0.5) - (0.14 if scatter(s.x, s.y, seed + 1) > 0.93 else 0)
        return pick(row, s.light + edge + fleck)
    return look


def hide(row, seed, rough=0.30):
    """Thick bare skin: blotched, creased across."""
    def look(s):
        crease = 0.12 if noise(s, 8, seed + 2, 2) > 0.72 else 0
        return pick(row, s.light + rough * (noise(s, 4, seed) - 0.5) + 0.5 * rough * (noise(s, 2, seed + 1) - 0.5) - crease)
    return look


def bone(seed=0, lift=0.24):
    """Old bone: pale, stained low down, with a fine pit here and there."""
    def look(s):
        stain = 0.16 * (noise(s, 4, 301 + seed) - 0.5)
        pit = 0.16 if scatter(s.x, s.y, 303 + seed) > 0.955 else 0
        return pick(BONE, s.light + lift + stain - pit)
    return look


def hole(c, x0, y0, wide, high):
    """The hole that goes right through a Hollow, its corners round, its rim dark."""
    for y in range(-1, high + 1):
        for x in range(-1, wide + 1):
            out = x in (-1, wide) or y in (-1, high)
            corners = x in (-1, 0, wide - 1, wide) and y in (-1, 0, high - 1, high)
            if out and corners:
                continue
            c.put(x0 + x, y0 + y, mix(c.get(x0 + x, y0 + y), VOID, 0.55) if out else VOID_RIM if corners or y == 0 else VOID)


def carve(c, x, y, lines, colours):
    """Cuts a face into bone that is there already. k is a hole; the bone above it is shaded and the bone below it catches
    the light. The other letters are colours of their own, or numbers for a tone of bone."""
    dark = set()
    for down, text in enumerate(lines):
        for over, letter in enumerate(text):
            if letter == "k":
                dark.add((over, down))
            elif letter.isdigit():
                c.put(x + over, y + down, BONE[int(letter)])
            elif letter != ".":
                c.put(x + over, y + down, colours[letter])
    for over, down in dark:
        c.put(x + over, y + down, VOID)
        for step, tone in ((-1, 2), (1, 6)):
            there = (over, down + step)
            if there not in dark and 0 <= there[1] < len(lines) and lines[there[1]][over] == ".":
                if c.get(x + over, y + there[1])[3]:
                    c.put(x + over, y + there[1], BONE[tone])


def broken(base, points):
    """A mask with a crack along these points (the model's pixels), wide at its end, where a chip is out."""
    def draw():
        c = base()
        path = []
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            x0, y0, x1, y1 = x0 * FINE, y0 * FINE, x1 * FINE, y1 * FINE
            steps = max(abs(x1 - x0), abs(y1 - y0), 1)
            path += [(x0 + ((x1 - x0) * 2 * i + steps) // (2 * steps), y0 + ((y1 - y0) * 2 * i + steps) // (2 * steps))
                     for i in range(steps + 1)]
        for n, (x, y) in enumerate(path):
            for over, colour in ((1, BONE[6]), (0, CRACK)):
                if c.get(x + over, y)[3]:
                    c.put(x + over, y, colour)
            if n % 5 == 3 and c.get(x - 1, y)[3]:     # a side crack
                c.put(x - 1, y, CRACK)
                if c.get(x - 2, y + 1)[3]:
                    c.put(x - 2, y + 1, CRACK)
        x, y = path[-1]
        for over, down in ((0, 0), (1, 0), (2, 0), (3, 0), (1, 1), (2, 1), (3, 1), (2, -1)):
            c.put(x + over, y + down, CLEAR)
        return c
    draw.__name__ = base.__name__ + "_cracked"
    return draw


def sheet(wide, high):
    return Canvas(wide * FINE, high * FINE)


# ---- the spider

SPIDER_WAIST = (0, 0, 6, 6, 6)
SPIDER_ABDOMEN = (0, 12, 10, 8, 12)
SPIDER_HEAD = (32, 4, 8, 8, 8)
SPIDER_LEG = (18, 0, 16, 2, 2)


def spider():
    """Glossy violet-black, a pale sign like a broken arrow down its back, its legs jointed in bone and bristled."""
    c = sheet(64, 32)
    body = fur(SPIDER, 401, rough=0.30, long=2)
    cover(c, SPIDER_WAIST, body)
    cover(c, SPIDER_HEAD, body)

    def back(s):
        if s.face == TOP:
            off, along = abs(2 * s.u - s.w + 1) // 2, s.v
            if along >= 14 and (along - 14) % 5 < 2 and off == (along - 14) % 5 + (along - 14) // 5 + 1:
                return SPIDER_MARK[2]
            if along >= 14 and (along - 14) % 5 < 2 and off < (along - 14) % 5 + (along - 14) // 5 + 1:
                return SPIDER_MARK[1 if off else 0]
        gloss = 0.24 if s.face in (LEFT, RIGHT, BACK) and s.v in (3, 4) and noise(s, 4, 409) > 0.4 else 0
        return pick(SPIDER, s.light + gloss + 0.26 * (cloud(s.x, s.y, 2, 403, 256, 256, 2) - 0.5))
    cover(c, SPIDER_ABDOMEN, back)
    x, y = corner(SPIDER_ABDOMEN, TOP)
    hole(c, x + 6, y + 4, 8, 7)

    def leg(s):
        if s.face in (RIGHT, LEFT):                   # the ends of the leg
            return pick(BONE, s.light + 0.1)
        joint = s.u % 11
        if joint in (0, 10):
            return pick(BONE, s.light + (0.26 if joint == 0 else 0.10))
        if joint in (1, 9):
            return SPIDER[0]
        bristle = 0.30 if scatter(s.x, s.y, 405) > 0.86 else 0
        return pick(SPIDER, s.light - 0.08 + bristle)
    cover(c, SPIDER_LEG, leg)
    return c


def spider_mask():
    """A long face of bone with eight eyes: two great ones, and three small ones going up each side of the brow; and two
    hooked fangs folded under it."""
    c = sheet(64, 32)
    cover(c, SPIDER_HEAD, lambda s: None if s.v < 8 else bone(1)(s), only=(TOP,))
    cover(c, SPIDER_HEAD, bone(1), only=(FRONT,))
    cover(c, SPIDER_HEAD, lambda s: bone(1, 0.12)(s) if s.u >= s.w - 4 - (1 if s.v % 5 == 2 else 0) else None, only=(RIGHT,))
    cover(c, SPIDER_HEAD, lambda s: bone(1, 0.12)(s) if s.u < 4 + (1 if s.v % 5 == 2 else 0) else None, only=(LEFT,))
    x, y = corner(SPIDER_HEAD, FRONT)
    carve(c, x, y, ["................",
                    ".k....2..2....k.",
                    "...k..2..2..k...",
                    "......2..2......",
                    "..kkk......kkk..",
                    ".kkkkk....kkkkk.",
                    ".kkrkk.22.kkrkk.",
                    ".kkkkk.22.kkkkk.",
                    "..kkk..22..kkk..",
                    ".......22.......",
                    "..m...k..k...m..",
                    ".mm..........mm.",
                    ".m..kkkkkkkk..m.",
                    "...k65kkkk56k...",
                    "...k65kkkk56k...",
                    "....k5kkkk5k...."], {"r": (226, 74, 52, 255), "m": SPIDER_MARK[1]})
    return c


# ---- the hound (the vanilla wolf's boxes; the body and the mane are turned to lie along the back, so the face of their
# nets marked "back" is the top of the hound)

HOUND_HEAD = (0, 0, 6, 6, 4)
HOUND_EAR = (16, 14, 2, 2, 1)
HOUND_MUZZLE = (0, 10, 3, 3, 4)
HOUND_BODY = (18, 14, 6, 9, 6)
HOUND_MANE = (21, 0, 8, 6, 7)
HOUND_LEG = (0, 18, 2, 8, 2)
HOUND_TAIL = (9, 18, 2, 8, 2)


def hound():
    """Slate-dark fur, a shaggy mane going to ash at its tips, ash at the feet and the tail's end."""
    c = sheet(64, 32)

    def turned(row, seed, lift=0.0):
        """Fur of a part that lies on its back: its light comes from the sheet's back."""
        light = {BACK: 0.66, FRONT: 0.26, LEFT: 0.48, RIGHT: 0.48, TOP: 0.42, BOTTOM: 0.42}
        return lambda s: pick(row, light[s.face] + lift + 0.42 * (cloud(s.x, s.y, 1, seed, 256, 256, 4) - 0.5)
                              + 0.2 * (noise(s, 4, seed + 1) - 0.5))

    def tipped(s):
        shag = cloud(s.x, 0, 1, 413, 256, 256) * 7
        if s.face not in (TOP, BOTTOM) and s.h - s.v < shag:
            return pick(ASH, s.light + 0.10 + 0.4 * (scatter(s.x, s.y, 415) - 0.5))
        return turned(HOUND, 417, 0.06)(s)

    def footed(s):
        if s.face not in (TOP, BOTTOM) and s.v >= s.h - 4 + (s.u % 2):
            return pick(BONE if s.v >= s.h - 2 and s.u % 2 == 0 else ASH, s.light + 0.16)
        return fur(HOUND, 419)(s)
    cover(c, HOUND_HEAD, fur(HOUND, 411))
    cover(c, HOUND_EAR, lambda s: (90, 50, 56, 255) if s.face == FRONT and 0 < s.u < s.w - 1 and s.v > 0 else fur(HOUND, 412)(s))
    cover(c, HOUND_MUZZLE, fur(HOUND, 414))
    cover(c, HOUND_BODY, turned(HOUND, 421))
    cover(c, HOUND_MANE, tipped)
    cover(c, HOUND_LEG, footed)
    cover(c, HOUND_TAIL, footed)
    x, y = corner(HOUND_BODY, BACK)
    hole(c, x + 2, y + 5, 7, 6)
    return c


def hound_mask():
    """A lean skull: slanted eyes with a coal in each, two scratches of ash blue over one of them, and teeth bared all
    along the muzzle."""
    c = sheet(64, 32)
    plain = bone(2)
    cover(c, HOUND_HEAD, lambda s: plain(s) if s.v >= 4 else None, only=(TOP,))
    cover(c, HOUND_HEAD, plain, only=(FRONT,))
    cover(c, HOUND_HEAD, lambda s: bone(2, 0.10)(s) if s.u >= s.w - 4 + (2 if s.v > 8 else 0) else None, only=(RIGHT,))
    cover(c, HOUND_HEAD, lambda s: bone(2, 0.10)(s) if s.u < 4 - (2 if s.v > 8 else 0) else None, only=(LEFT,))
    cover(c, HOUND_MUZZLE, lambda s: bone(3, 0.18)(s), only=(TOP, FRONT))
    cover(c, HOUND_MUZZLE, lambda s: bone(3, 0.10)(s) if s.v < 4 else None, only=(LEFT, RIGHT))
    x, y = corner(HOUND_HEAD, FRONT)
    carve(c, x, y, [".....22..m..",
                    ".....22..m.m",
                    ".........m.m",
                    "kk........kk",
                    "kkk..22..kkk",
                    "kkrk.22.krkk",
                    ".kkk.22.kkk.",
                    "............",
                    "..2......2..",
                    "...2....2...",
                    "............",
                    "............"], {"r": (238, 132, 48, 255), "m": (92, 112, 138, 255)})
    x, y = corner(HOUND_MUZZLE, FRONT)
    carve(c, x, y, [".kkkk.",
                    "..kk..",
                    "......",
                    "kkkkkk",
                    "6k66k6",
                    "k6kk6k"], {})
    for side in (LEFT, RIGHT):                        # the teeth, along the jaw
        x, y = corner(HOUND_MUZZLE, side)
        for u in range(8):
            c.put(x + u, y + 3, VOID)
            c.put(x + u, y + 4, BONE[6] if u % 2 else VOID)
    return c


# ---- the serpent

SERPENT_COIL, SERPENT_COIL_ABOVE = (0, 0, 14, 3, 14), (0, 17, 10, 3, 10)
SERPENT_NECK, SERPENT_NECK_ABOVE = (40, 17, 5, 6, 5), (40, 28, 4, 6, 4)
SERPENT_HEAD, SERPENT_HOOD = (0, 30, 7, 5, 8), (30, 40, 12, 9, 1)


def serpent():
    """Deep green scales with dark saddles, a pale ribbed belly up the front of the neck, and a hood with two gold rings
    like great eyes."""
    c = sheet(64, 64)
    skin = scales(SERPENT, 431)

    def saddled(s):
        patch = noise(s, 8, 433) > 0.62 and s.face != FRONT
        return pick(SERPENT, s.light - 0.16 + 0.10 * (s.y % 4 == 0)) if patch else skin(s)

    def bellied(s):
        if s.face == FRONT:
            j = s.v % 4
            if s.u in (0, s.w - 1):
                return skin(s)
            return pick(SERPENT_BELLY, s.light + (0.20 if j == 0 else -0.24 if j == 3 else 0) + 0.12)
        return saddled(s)
    for part in (SERPENT_COIL, SERPENT_COIL_ABOVE, SERPENT_HEAD):
        cover(c, part, saddled)
    for part in (SERPENT_NECK, SERPENT_NECK_ABOVE):
        cover(c, part, bellied)

    def hood(s):
        if s.face not in (FRONT, BACK):
            return skin(s)
        side = s.u if s.u < 12 else 23 - s.u           # 0 at the rim, 11 at the middle
        out = (side - 5) * (side - 5) + (s.v - 7) * (s.v - 7)
        if out <= 4:
            return VOID if out <= 1 else SERPENT[0]
        if out <= 12:
            return SERPENT_EYE[2 if s.v < 7 else 1]
        if out <= 20:
            return SERPENT_EYE[0]
        if s.face == FRONT and side >= 9:
            return pick(SERPENT_BELLY, s.light + (0.16 if s.v % 4 == 0 else -0.18 if s.v % 4 == 3 else 0))
        return skin(s)
    cover(c, SERPENT_HOOD, hood)
    x, y = corner(SERPENT_NECK, FRONT)
    hole(c, x + 2, y + 2, 6, 6)
    return c


def serpent_mask():
    """A smooth narrow skull, horned over the eyes, with slit pupils of gold and two long fangs."""
    c = sheet(64, 64)
    plain = bone(4)

    def crown(s):
        ridge = 0.12 if s.u in (3, 10) else -0.14 if s.u in (4, 11) else 0
        plate = -0.16 if s.v in (5, 11) and 2 < s.u < 11 else 0
        return pick(BONE, s.light + 0.24 + ridge + plate + 0.12 * (noise(s, 4, 305) - 0.5))
    cover(c, SERPENT_HEAD, crown, only=(TOP,))
    cover(c, SERPENT_HEAD, plain, only=(FRONT,))
    cover(c, SERPENT_HEAD, lambda s: bone(4, 0.12)(s) if s.u >= s.w - 4 - 2 * (s.v < 4) else None, only=(RIGHT,))
    cover(c, SERPENT_HEAD, lambda s: bone(4, 0.12)(s) if s.u < 4 + 2 * (s.v < 4) else None, only=(LEFT,))
    x, y = corner(SERPENT_HEAD, FRONT)
    carve(c, x, y, ["2............2",
                    "kk..........kk",
                    "kkkk..22..kkkk",
                    "kgkk......kkgk",
                    ".kk........kk.",
                    ".....k..k.....",
                    "..............",
                    ".kkkkkkkkkkkk.",
                    "kk66kkkkkk66kk",
                    ".k66k....k66k."], {"g": SERPENT_EYE[2]})
    return c


# ---- the bat

BAT_HEAD = (0, 0, 8, 7, 6)
BAT_EAR = (28, 0, 4, 7, 1)
BAT_JAW = (38, 0, 4, 1, 3)
BAT_BODY = (0, 13, 6, 7, 5)
BAT_LEG = (22, 13, 2, 3, 2)
BAT_SPAR = (0, 26, 14, 1, 1)
BAT_MEMBRANE = (0, 28, 14, 0, 11)


def membrane(seed, rib):
    """Thin skin between fingers of bone, a rib every so many pixels, veins between them, darker towards its edge. A wing
    has no thickness, so its two sides must be the same pixel for pixel, or they flicker through each other."""
    def look(s):
        u, v = s.w - 1 - s.u if s.face == BACK else s.u, s.v
        if u % rib == 0:
            return pick(BAT, 0.62 - 0.3 * v / s.h)
        if u % rib == 1:
            return pick(BAT_SKIN, 0.16)
        vein = 0.20 if (u * 3 + v * 2 + int(6 * cloud(u, v, 8, seed, 256, 256))) % 11 == 0 else 0
        return pick(BAT_SKIN, 0.78 - 0.5 * v / s.h + 0.24 * (cloud(u, v, 4, seed + 1, 256, 256) - 0.5) - vein)
    return look


def bat_hollow():
    """Plum fur with a pale ruff, wide ears rosy inside, thin wings of wine-red skin on spars of bone."""
    c = sheet(64, 64)
    coat = fur(BAT, 441)
    cover(c, BAT_HEAD, coat)
    cover(c, BAT_LEG, lambda s: pick(BONE, s.light + 0.16) if s.face not in (TOP, BOTTOM) and s.v >= s.h - 2 and s.u % 2 == 0
          else coat(s))

    def ear(s):
        if s.face == FRONT and 1 < s.u < s.w - 2 and s.v > 2:
            return pick(BAT_SKIN, 0.30 + 0.6 * s.v / s.h - 0.2 * (s.u % 3 == 0))
        return coat(s)
    cover(c, BAT_EAR, ear)
    cover(c, BAT_JAW, bone(5, 0.04))

    def ruffed(s):
        if s.face not in (TOP, BOTTOM) and s.v < 3 + int(4 * scatter(s.x, 0, 443)):
            return pick(BAT, s.light + 0.34 + 0.3 * (scatter(s.x, s.y, 445) - 0.5))
        return coat(s)
    cover(c, BAT_BODY, ruffed)
    cover(c, BAT_SPAR, lambda s: pick(BONE, s.light + (0.26 if s.u % 9 == 0 else 0.06)))
    cover(c, BAT_MEMBRANE, membrane(447, 7))
    x, y = corner(BAT_BODY, FRONT)
    hole(c, x + 3, y + 6, 6, 5)
    return c


def bat_hollow_mask():
    """A short wide face: round staring eyes ringed in plum, a leaf for a nose, a grin with four long fangs."""
    c = sheet(64, 64)
    cover(c, BAT_HEAD, lambda s: bone(6)(s) if s.v >= s.h - 4 - (2 if 5 < s.u < 10 else 0) else None, only=(TOP,))
    cover(c, BAT_HEAD, bone(6), only=(FRONT,))
    cover(c, BAT_HEAD, lambda s: bone(6, 0.10)(s) if s.u >= s.w - 2 else None, only=(RIGHT,))
    cover(c, BAT_HEAD, lambda s: bone(6, 0.10)(s) if s.u < 2 else None, only=(LEFT,))
    x, y = corner(BAT_HEAD, FRONT)
    carve(c, x, y, ["......p..p......",
                    "..ppp......ppp..",
                    ".pkkkp....pkkkp.",
                    ".pkkkkp..pkkkkp.",
                    ".pkykkp..pkkykp.",
                    ".pkkkkp..pkkkkp.",
                    "..pkkp.22.pkkp..",
                    "...pp..kk..pp...",
                    "......2kk2......",
                    "................",
                    ".kkkkkkkkkkkkkk.",
                    "..k66k6kk6k66k..",
                    "...66kkkkkk66...",
                    "...k6kkkkkk6k..."], {"p": BAT[4], "y": (250, 224, 120, 255)})
    return c


# ---- the brute

BRUTE_BODY = (0, 0, 20, 20, 12)
BRUTE_HEAD = (64, 0, 10, 10, 9)
BRUTE_HORN = (102, 0, 3, 8, 3)
BRUTE_ARM = (0, 32, 8, 24, 8)
BRUTE_FIST = (62, 32, 10, 8, 10)
BRUTE_LEG = (32, 32, 7, 10, 8)


def brute_hollow():
    """A mountain of thick brown hide: a shag of dark hair over the shoulders and down the back, a scarred paler chest,
    ringed horns, and knuckles worn down to the bone."""
    c = sheet(128, 64)
    skin = hide(BRUTE, 451)
    hair = fur(BRUTE_HAIR, 453, rough=0.5, long=8)

    def maned(depth):
        def look(s):
            shag = depth + int(9 * cloud(s.x, 0, 2, 455, 256, 256)) + int(4 * scatter(s.x, 1, 457))
            if s.face == TOP or s.face not in (BOTTOM, FRONT) and s.v < shag:
                return hair(s)
            return skin(s)
        return look
    cover(c, BRUTE_BODY, lambda s: maned(20)(s) if s.face == BACK else maned(5)(s))
    cover(c, BRUTE_HEAD, maned(6))
    cover(c, BRUTE_ARM, maned(6))
    cover(c, BRUTE_LEG, skin)

    def chest(s):
        """Two slabs of breast, then ribs of muscle, the middle line between them."""
        side = s.u if s.u < 20 else 39 - s.u
        lift = 0.10 + 0.22 * (noise(s, 4, 459) - 0.5)
        if s.v < 3 + int(4 * scatter(s.x, 2, 457)):
            return hair(s)
        if s.v < 16:
            lift += 0.12 - 0.012 * abs(side - 11) * 2 - (0.22 if s.v == 15 else 0)
        else:
            lift += 0.08 if (s.v - 16) % 7 < 2 else -0.16 if (s.v - 16) % 7 == 6 and side > 6 else 0
        if side == 19:
            lift -= 0.16
        return pick(BRUTE, s.light + lift - (0.12 if side < 3 else 0))
    cover(c, BRUTE_BODY, chest, only=(FRONT,))
    x, y = corner(BRUTE_BODY, FRONT)
    for n in range(9):                                # an old scar, stitched
        c.put(x + 29 + n // 2, y + 18 + n, BRUTE[6])
        c.put(x + 30 + n // 2, y + 18 + n, BRUTE[1])
        if n % 3 == 1:
            c.put(x + 28 + n // 2, y + 18 + n, BRUTE[6])
            c.put(x + 31 + n // 2, y + 18 + n, BRUTE[6])
    hole(c, x + 15, y + 15, 10, 9)

    def horn(s):
        ring = s.v % 4
        return pick(BONE, s.light - 0.10 + (0.012 * (16 - s.v) * 2 if s.face not in (TOP, BOTTOM) else 0.3)
                    + (0.12 if ring == 0 else -0.16 if ring == 3 else 0))
    cover(c, BRUTE_HORN, horn)

    def fist(s):
        if s.face not in (TOP, BOTTOM) and s.v >= s.h - 7:
            i = s.u % 5
            if i == 4:
                return BRUTE[0]
            return pick(BONE, s.light + 0.08 + (0.16 if s.v == s.h - 7 else 0) - (0.12 if i == 3 else 0))
        if s.face == BOTTOM:
            return pick(BONE, 0.30)
        return skin(s)
    cover(c, BRUTE_FIST, fist)
    return c


def brute_hollow_mask():
    """A heavy square skull: a brow like a shelf over small red eyes, a flat nose, four tusks up from the jaw, and three
    bars of ochre down one cheek."""
    c = sheet(128, 64)
    plain = bone(7)
    cover(c, BRUTE_HEAD, lambda s: plain(s) if s.v >= s.h - 8 + (s.u % 4 == 1) else None, only=(TOP,))
    cover(c, BRUTE_HEAD, plain, only=(FRONT,))
    cover(c, BRUTE_HEAD, lambda s: bone(7, 0.10)(s) if s.u >= s.w - 6 - (2 if s.v > 12 else 0) else None, only=(RIGHT,))
    cover(c, BRUTE_HEAD, lambda s: bone(7, 0.10)(s) if s.u < 6 + (2 if s.v > 12 else 0) else None, only=(LEFT,))
    x, y = corner(BRUTE_HEAD, FRONT)
    carve(c, x, y, ["....................",
                    ".........22.........",
                    "..66666..22..66666..",
                    "6666666666666666666.",
                    "3333333333333333333.",
                    "..222222.33.222222..",
                    "..kkkkkk....kkkkkk..",
                    "..kkkrkk....kkrkkk..",
                    "...kkkk......kkkk...",
                    "..............o..o..",
                    "o..o....kk....o..o.o",
                    "o..o...kkkk...o..o.o",
                    "o......2..2......o.o",
                    ".........22......o.o",
                    "..kkkkkkkkkkkkkkkk..",
                    ".kk66k4kk44kk4k66kk.",
                    ".kk65kkkkkkkkkk65kk.",
                    "..k65k4kk44kk4k65k..",
                    "...66..........66...",
                    "...................."], {"r": (226, 60, 40, 255), "o": (176, 112, 52, 255)})
    return c


# ---- the scorpion

SCORPION_BODY = (0, 0, 10, 5, 14)
SCORPION_HEAD = (48, 0, 8, 5, 4)
SCORPION_TAIL = [(0, 19, 5, 4, 7), (24, 19, 4, 4, 6)]
SCORPION_ARM, SCORPION_CLAW, SCORPION_LEG = (0, 30, 3, 3, 7), (20, 30, 5, 4, 6), (0, 40, 9, 2, 2)
SCORPION_BULB = (44, 19, 3, 3, 4)
SCORPION_STING = (58, 19, 1, 1, 4)
SCORPION_FINGER = (42, 30, 2, 2, 4)


def scorpion_hollow():
    """Armoured in plates the colour of old sand, violet showing in the seams, and a bulb of venom that shines through its
    skin at the end of the tail."""
    c = sheet(128, 64)

    def plated(band, seed):
        base = shell(SCORPION, seed, band)

        def look(s):
            if s.face in (TOP, BOTTOM) and s.v % band == band - 1 and 1 < s.u < s.w - 2:
                return VENOM[1]
            if s.face == TOP and s.u in (s.w // 2 - 1, s.w // 2):      # a low keel along the back
                return pick(SCORPION, s.light + (0.26 if s.u == s.w // 2 - 1 else -0.06) - (0.3 if s.v % band == band - 2 else 0))
            return base(s)
        return look
    cover(c, SCORPION_BODY, plated(7, 461))
    cover(c, SCORPION_HEAD, plated(8, 463))
    for n, part in enumerate(SCORPION_TAIL):
        cover(c, part, plated(7, 465 + n))
    cover(c, SCORPION_ARM, plated(7, 467))
    cover(c, SCORPION_CLAW, plated(12, 469))

    def leg(s):
        joint = s.u % 7
        return pick(SCORPION, s.light + (0.22 if joint == 0 else -0.30 if joint == 6 else 0) - 0.01 * s.u)
    cover(c, SCORPION_LEG, leg)
    x, y = corner(SCORPION_BODY, TOP)
    hole(c, x + 6, y + 9, 8, 8)

    def bulb(s):
        glow = 1 - (abs(2 * s.u - s.w + 1) / s.w + abs(2 * s.v - s.h + 1) / s.h) / 2
        return pick(VENOM, 0.10 + 0.85 * glow + 0.2 * (scatter(s.x, s.y, 471) - 0.5))
    cover(c, SCORPION_BULB, bulb)
    cover(c, SCORPION_STING, bone(8, 0.2))
    cover(c, SCORPION_FINGER, lambda s: pick(BONE, s.light + 0.16 - 0.3 * (s.face in (LEFT, RIGHT) and s.v == s.h - 1)))
    return c


def scorpion_hollow_mask():
    """A flat shield of bone: six eyes in a row, two of them great, and a pair of curved fangs."""
    c = sheet(128, 64)
    plain = bone(9)

    def brow(s):
        line = -0.2 if abs(2 * s.u - s.w + 1) // 2 == 5 - s.v // 2 else 0
        return pick(BONE, s.light + 0.24 + line + 0.12 * (noise(s, 4, 307) - 0.5))
    cover(c, SCORPION_HEAD, brow, only=(TOP,))
    cover(c, SCORPION_HEAD, plain, only=(FRONT,))
    cover(c, SCORPION_HEAD, lambda s: bone(9, 0.10)(s) if s.v < s.h - 4 else None, only=(LEFT, RIGHT))
    x, y = corner(SCORPION_HEAD, FRONT)
    carve(c, x, y, ["......2..2......",
                    ".kk..........kk.",
                    ".kk.kkk..kkk.kk.",
                    "...kkkkkkkkkk...",
                    ".k.kvkk..kkvk.k.",
                    "....kk.22.kk....",
                    ".......22.......",
                    "..kkkkkkkkkkkk..",
                    "...k66kkkk66k...",
                    "....66....66...."], {"v": VENOM[4]})
    return c


# ---- the sand lizard

LIZARD_BODY = (0, 0, 4, 2, 7)
LIZARD_HEAD = (0, 9, 3, 2, 4)
LIZARD_REST = [(0, 15, 2, 2, 5), (14, 15, 1, 1, 5), (22, 0, 3, 1, 1)]


def banded(band):
    """Fine sandy scales with a ragged dark band across the back every so many pixels."""
    skin = scales(LIZARD, 481, 2)

    def look(s):
        at = (s.v + (s.u * 5) % 3 // 2) % band
        if s.face == TOP and at < 2:
            return pick(LIZARD_BAND, 0.8 if at == 0 else 0.4)
        return skin(s)
    return look


def sand_lizard():
    c = sheet(32, 32)
    for part in [LIZARD_BODY, LIZARD_HEAD] + LIZARD_REST:
        cover(c, part, banded(5))
    x, y = corner(LIZARD_BODY, TOP)
    hole(c, x + 2, y + 6, 4, 3)
    return c


def sand_lizard_mask():
    """A scrap of bone over the face and the top of the head, with a bright bead in each eye."""
    c = sheet(32, 32)
    cover(c, LIZARD_HEAD, bone(10), only=(FRONT,))
    cover(c, LIZARD_HEAD, lambda s: bone(10)(s) if s.v >= 2 + (s.u in (0, s.w - 1)) else None, only=(TOP,))
    cover(c, LIZARD_HEAD, lambda s: bone(10, 0.1)(s) if s.u >= s.w - 2 else None, only=(RIGHT,))
    cover(c, LIZARD_HEAD, lambda s: bone(10, 0.1)(s) if s.u < 2 else None, only=(LEFT,))
    x, y = corner(LIZARD_HEAD, FRONT)
    carve(c, x, y, ["kk..kk", "gk..kg", "......", "k6kk6k"], {"g": (120, 206, 190, 255)})
    x, y = corner(LIZARD_HEAD, TOP)
    c.put(x + 2, y + 5, BONE[2])
    c.put(x + 3, y + 5, BONE[2])
    return c


# ---- the parts a Hollow player grows (HollowPartsLayer)

PART_FEELER, PART_FEELER_TIP = (0, 0, 1, 7, 1), (4, 0, 1, 5, 1)
PART_SPAR, PART_MEMBRANE = (0, 8, 16, 1, 1), (0, 10, 16, 10, 0)
PART_SHELL, PART_SPINE = (36, 0, 9, 11, 3), (60, 0, 1, 2, 1)
PART_FIST, PART_FOREARM = (0, 20, 6, 6, 6), (24, 20, 5, 4, 5)
PART_SPIDER_THIGH, PART_SPIDER_SHIN = (44, 20, 8, 1, 1), (44, 22, 1, 10, 1)
PART_HOUND_THIGH, PART_HOUND_HOCK, PART_HOUND_PAW = (0, 32, 5, 7, 5), (20, 32, 2, 4, 2), (28, 32, 5, 2, 7)
PART_SERPENT = [(0, 44, 3, 3, 6), (18, 44, 2, 2, 6)]
PART_VENOM_BULB, PART_VENOM_STING = (34, 44, 3, 3, 3), (46, 44, 1, 1, 3)
PART_LIZARD = [(0, 53, 3, 2, 6), (18, 53, 2, 2, 6), (34, 53, 1, 1, 6)]


def hollow_parts():
    """Bone feelers, a bat's wings, a scorpion's shell, a brute's fists, a spider's and a hound's legs, and two tails, each
    in the skin of the beast it came from."""
    c = sheet(64, 64)
    cover(c, PART_FEELER, fur(SPIDER, 491))
    cover(c, PART_FEELER_TIP, bone(11, 0.12))
    cover(c, PART_SPAR, lambda s: pick(BONE, s.light + (0.26 if s.u % 10 == 0 else 0.06)))
    cover(c, PART_MEMBRANE, membrane(493, 10))
    for face in (FRONT, BACK):                        # its lower edge hangs in points between the ribs
        x0, y0 = corner(PART_MEMBRANE, face)
        for x in range(32):
            for y in range(20 - (0, 2, 4, 5, 6, 6, 5, 4, 2, 0)[x % 10], 20):
                c.put(x0 + (31 - x if face == BACK else x), y0 + y, CLEAR)
    cover(c, PART_SHELL, shell(SCORPION, 495, 7))
    cover(c, PART_SPINE, bone(11))
    cover(c, PART_FOREARM, hide(BRUTE, 497))

    def fist(s):
        if s.face not in (TOP, BOTTOM) and s.v >= s.h - (5 if s.face == FRONT else 2):
            return BRUTE[0] if s.u % 3 == 2 else pick(BONE, s.light + 0.2)
        return hide(BRUTE, 499)(s)
    cover(c, PART_FIST, fist)
    cover(c, PART_SPIDER_THIGH, fur(SPIDER, 501, long=2))
    cover(c, PART_SPIDER_SHIN, lambda s: pick(BONE, s.light + 0.2) if s.face == BOTTOM or s.face != TOP and s.v >= s.h - 6
          else fur(SPIDER, 503, long=2)(s))
    cover(c, PART_HOUND_THIGH, fur(HOUND, 505))
    cover(c, PART_HOUND_HOCK, fur(HOUND, 507))
    cover(c, PART_HOUND_PAW, lambda s: pick(BONE, 0.8) if s.face == FRONT and s.u % 3 == 0 and s.v >= s.h - 2
          else fur(ASH if s.face == FRONT else HOUND, 509)(s))
    for part in PART_SERPENT:
        cover(c, part, scales(SERPENT, 511))
    cover(c, PART_VENOM_BULB, lambda s: pick(VENOM, 0.95 - 0.35 * (abs(2 * s.u - s.w + 1) + abs(2 * s.v - s.h + 1)) / s.w))
    cover(c, PART_VENOM_STING, bone(11))
    for part in PART_LIZARD:
        cover(c, part, banded(5))
    return c


# ---- a player who is a Hollow

HUSK = tones("0b0a10", "15131c", "211e2a", "2f2b3b", "413c50", "5a546c")
# The nets of the player skin's layout: the body and its jacket; and, for the right arm, its sleeve, the left arm and its
# sleeve, where each starts and the first column of its front. What is drawn fits the wide and the slim arm alike.
PLAYER_CHESTS = ((16, 16), (16, 32))
PLAYER_ARMS = ((40, 16, 44), (40, 32, 44), (32, 48, 36), (48, 48, 52))
PLAYER_PLATE = (0, 0, 9, 7, 1)
PLAYER_JAW = (0, 8, 7, 2, 1)
PLAYER_FACE = (
    "..................",
    "........33........",
    ".......3223.......",
    "..2.....33.....2..",
    ".kkk....22....kkk.",
    ".kkkkk..33..kkkkk.",
    "..kkkkk....kkkkk..",
    "...kkkk....kkkk...",
    "....3...kk...3....",
    ".3......kk......3.",
    "..3............3..",
    "..k..k..kk..k..k..",
    "..k..k..kk..k..k..",
    ".33.33.3..3.33.33.",
)


def hollow_player():
    """A Hollow player's body over its skin: the hole through the chest, front and back; and from the elbow down, dark
    ragged hide, a plate of bone and three claws. Everything else stays clear, so the skin shows through."""
    c = sheet(64, 64)
    for u, v in PLAYER_CHESTS:
        for x in (u + 6, u + 18):
            x, y = x * FINE, (v + 7) * FINE
            for down in range(-2, 13):                # the skin about it is dark and torn
                for over in range(-2, 13):
                    if (over - 5.5) ** 2 + (down - 5.5) ** 2 < 42 + 22 * scatter(x + over, y + down, 1201):
                        c.put(x + over, y + down, HUSK[1 if scatter(x + over, y + down, 1202) > 0.4 else 2])
            hole(c, x + 1, y + 1, 10, 10)
    for u, v, front in PLAYER_ARMS:
        def arm(s, top=(v + 10) * FINE):
            deep = s.y - top + 4 * scatter(s.x, 0, 1203) - 1       # it frays out upwards
            return pick(HUSK, s.light + 0.05 + 0.4 * (cloud(s.x, s.y, 1, 1205, 256, 256, 4) - 0.5)) if deep >= 0 else None
        cover(c, (u, v, 4, 12, 4), arm, only=(BOTTOM, RIGHT, FRONT, LEFT, BACK))
        x, y = front * FINE, (v + 10) * FINE
        for down, tone in enumerate((5, 4, 5, 4, 4, 3, 3, 1)):
            for over in range(6):
                if down not in (0, 7) or 0 < over < 5:
                    c.put(x + over, y + down, BONE[max(1, tone - (over in (4, 5)) - (over == 2 and down > 1))])
        for over in (0, 2, 4):
            c.put(x + over, y + 9, BONE[3])
            c.put(x + over, y + 10, BONE[5])
            c.put(x + over, y + 11, BONE[6])
            c.put(x + over + 1, y + 11, VOID)
    return c


def hollow_player_mask():
    """A Hollow player's mask: a plate of bone with slanting eyes, a ridge down its brow and long teeth; the jaw under it;
    and the fangs, horns and beak of its other shapes."""
    c = sheet(64, 32)
    cover(c, PLAYER_PLATE, bone(12))
    cover(c, PLAYER_PLATE, lambda s: pick(BONE, s.light - 0.2), only=(BACK,))
    x, y = corner(PLAYER_PLATE, FRONT)
    carve(c, x, y, PLAYER_FACE, {})
    cover(c, PLAYER_JAW, bone(13, 0.10))
    x, y = corner(PLAYER_JAW, FRONT)
    carve(c, x, y, ("..k..k..k..k..", "..k..k..k..k..", "..............", "33333333333333"), {})
    for part, lift in (((20, 5, 1, 3, 1), 0.34), ((20, 0, 1, 4, 1), 0.10), ((24, 0, 3, 2, 3), 0.20)):   # fang, horn, beak
        cover(c, part, bone(14, lift))
    return c


def hollow_player_mask_eyes():
    """The ravenous glow in the mask's eyes, drawn emissive over it. The rest stays clear."""
    c = sheet(64, 32)
    x, y = corner(PLAYER_PLATE, FRONT)
    for over, down in ((3, 5), (4, 5), (3, 6), (4, 6), (5, 6), (4, 7)):
        hot = (over, down) == (4, 6)
        for column in (over, 17 - over):
            c.put(x + column, y + down, (255, 120, 84, 255) if hot else (226, 40, 40, 255))
    return c


TEXTURES = {
    "entity/hollow/spider.png": spider,
    "entity/hollow/spider_mask.png": spider_mask,
    "entity/hollow/spider_mask_cracked.png": broken(spider_mask, [(40, 9), (43, 13), (44, 17), (46, 19)]),
    "entity/hollow/hound.png": hound,
    "entity/hollow/hound_mask.png": hound_mask,
    "entity/hollow/hound_mask_cracked.png": broken(hound_mask, [(4, 4), (6, 7), (5, 9)]),
    "entity/hollow/serpent.png": serpent,
    "entity/hollow/serpent_mask.png": serpent_mask,
    "entity/hollow/serpent_mask_cracked.png": broken(serpent_mask, [(9, 32), (11, 36), (10, 41)]),
    "entity/hollow/bat.png": bat_hollow,
    "entity/hollow/bat_mask.png": bat_hollow_mask,
    "entity/hollow/bat_mask_cracked.png": broken(bat_hollow_mask, [(8, 6), (9, 8), (8, 10), (10, 11)]),
    "entity/hollow/brute.png": brute_hollow,
    "entity/hollow/brute_mask.png": brute_hollow_mask,
    "entity/hollow/brute_mask_cracked.png": broken(brute_hollow_mask, [(80, 9), (78, 12), (80, 14), (78, 17)]),
    "entity/hollow/scorpion.png": scorpion_hollow,
    "entity/hollow/scorpion_mask.png": scorpion_hollow_mask,
    "entity/hollow/scorpion_mask_cracked.png": broken(scorpion_hollow_mask, [(57, 4), (56, 6), (55, 8)]),
    "entity/hollow/lizard.png": sand_lizard,
    "entity/hollow/lizard_mask.png": sand_lizard_mask,
    "entity/hollow/lizard_mask_cracked.png": broken(sand_lizard_mask, [(5, 11), (5, 14)]),
    "entity/hollow_parts.png": hollow_parts,
    "entity/hollow_player.png": hollow_player,
    "entity/hollow_player_mask.png": hollow_player_mask,
    "entity/hollow_player_mask_cracked.png": broken(hollow_player_mask, [(8, 1), (6, 3), (6, 5), (5, 7)]),
    "entity/hollow_player_mask_eyes.png": hollow_player_mask_eyes,
}
