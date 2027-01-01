"""The beasts to ride: a great red-brown boar, as the Shiba of the Rukongai ride (BoarModel), a golden eel of the dunes (EelModel)
and a blue ray of the sky (RayModel), drawn two pixels to the model's one. Their cloths and bows are grey, for the game to tint.
"""
from hollows import BACK, BOTTOM, BONE, FRONT, LEFT, RIGHT, TOP, corner, cover, fur, hide, noise, scales, sheet
from paint import mix, pick, scatter, tones
from pets import draw

BRISTLE = tones("2a120d", "431d14", "5f2c1c", "7c3f27", "985335", "b36d48", "cb8a63")
MANE = tones("170b0a", "241210", "381d18", "4f2b22", "6a3d30")
SNOUT = tones("5a2f2a", "7d4740", "9f6259", "bb8076", "d09d92")
HOOF = tones("140e0e", "221918", "332726", "473836")
CLOTH = tones("7a7a7a", "9c9c9c", "bcbcbc", "d6d6d6", "ececec", "ffffff")
BLACK, WHITE, IRIS = (16, 10, 10, 255), (250, 246, 236, 255), (214, 150, 46, 255)

CHEST, RUMP = (0, 0, 18, 17, 13), (62, 0, 15, 14, 12)
HEAD, NOSE, EAR = (0, 30, 12, 11, 12), (0, 53, 7, 6, 6), (92, 44, 4, 5, 1)
RIDGE, LEG, TAIL = (48, 30, 2, 4, 20), (92, 30, 5, 9, 5), (104, 44, 1, 7, 1)
TUSK, POINT, SMALL = (112, 37, 2, 2, 3), (112, 30, 2, 5, 2), (120, 30, 1, 3, 1)
SADDLE, KNOT, LOOP, END = (26, 54, 16, 9, 7), (96, 54, 3, 3, 3), (74, 54, 6, 5, 2), (110, 54, 2, 7, 1)


SAND = tones("6b4a22", "8d652f", "ad8140", "c99d55", "dfb96f", "efd08c", "f9e5b0")
CREAM = tones("a98f66", "c9b083", "e2cca0", "f1e0bb", "fbf1d6")
TEAL = tones("0f4a50", "17666b", "228488", "3aa5a4", "66c4bd")
SKY = tones("16304f", "1e4470", "2a5d92", "3b7ab3", "5599cf", "7cb8e2", "a9d6f0")
CLOUD = tones("7f97ae", "a5bacd", "c6d6e3", "e0ebf3", "f6fbff")
SPOT = tones("7cc8e6", "a8e0f2", "d3f3fb")

EEL_HEAD, EEL_NOSE, CREST, EEL_EYE = (0, 0, 16, 14, 17), (66, 0, 12, 7, 4), (66, 12, 1, 6, 12), (100, 0, 4, 5, 5)
WHISKER, FIN, LENGTH, EEL_RIDGE = (120, 0, 1, 8, 1), (94, 12, 7, 1, 6), (0, 32, 14, 12, 17), (66, 32, 1, 4, 12)
EEL_TAIL, TAIL_FIN, EEL_CLOTH = (0, 62, 8, 8, 16), (50, 62, 1, 14, 12), (78, 62, 15, 9, 9)
EEL_BOW = (84, 50, 3, 3, 3), (66, 50, 6, 5, 2), (98, 50, 2, 7, 1)

DISC, HORN, RAY_EYE = (0, 0, 18, 5, 20), (78, 0, 3, 3, 6), (98, 0, 3, 4, 4)
INNER, OUTER, WINGTIP = (0, 26, 12, 3, 16), (58, 26, 11, 2, 11), (58, 40, 7, 1, 6)
RAY_TAILS = (0, 46, 3, 3, 10), (28, 48, 2, 2, 12), (58, 48, 1, 5, 7)
BAND = (0, 62, 19, 6, 8)
RAY_BOW = (76, 62, 3, 3, 3), (58, 62, 6, 5, 2), (90, 62, 2, 7, 1)


def woven(s):
    """Cloth: woven, hemmed, and folded a little."""
    weave = 0.07 if (s.x + s.y) % 2 else 0.0
    hem = s.face not in (TOP, BOTTOM) and s.v in (s.h - 2, s.h - 4)
    return pick(CLOTH, s.light + 0.32 + weave - (0.30 if hem else 0) + 0.2 * (noise(s, 4, 761) - 0.5))


def tied(s):
    """A bow, creased toward its knot."""
    return pick(CLOTH, s.light + 0.34 - (0.28 if (s.v + s.u // 3) % 5 == 0 else 0))


def big_eye(c, part, iris, lid):
    """A round eye that looks out to both sides and ahead, with a light in it and a lid over it."""
    for face in (RIGHT, LEFT, FRONT):
        cover(c, part, lambda s: (lid[3] if s.v == 0 else lid[1]) if s.v < 2 else WHITE, (face,))
        x0, y0 = corner(part, face)
        wide = (part[2] if face == FRONT else part[4]) * 2
        for v in range(2, part[3] * 2 - 1):
            for u in range(wide):
                across, down = abs(u - (wide - 1) / 2), abs(v - part[3] - 0.5)
                if across * across + down * down <= 7.5:
                    c.put(x0 + u, y0 + v, BLACK if across * across + down * down <= 2.6 else iris)
        c.put(x0 + wide // 2 - 2, y0 + part[3] - 1, WHITE)
    for face in (TOP, BACK, BOTTOM):
        cover(c, part, lambda s: pick(lid, s.light + 0.1), (face,))


def boar():
    c = sheet(128, 80)
    coat = fur(BRISTLE, 711, 0.5, 5)

    def flank(s):
        """Its coat, darker along its back and low down."""
        light = 0.10 * (noise(s, 8, 715) - 0.5)
        tone = coat(s)
        if s.face in (RIGHT, LEFT, FRONT, BACK) and s.v > s.h * (0.80 + light):
            return mix(tone, MANE[1], 0.45)
        return mix(tone, MANE[2], 0.35) if s.face == TOP and abs(2 * s.u + 1 - s.w) < s.w * 0.4 else tone

    cover(c, CHEST, flank)
    cover(c, RUMP, flank)
    cover(c, HEAD, coat)
    cover(c, RIDGE, lambda s: pick(MANE, s.light + 0.9 * (scatter(s.x, s.y // 3, 721) - 0.5) + 0.1))
    cover(c, LEG, lambda s: pick(HOOF, s.light + 0.1) if s.face == BOTTOM or s.face != TOP and s.v >= s.h - 4
          else mix(coat(s), MANE[1], min(0.75, 0.1 + 0.9 * s.v / s.h)))
    cover(c, EAR, lambda s: pick(SNOUT, s.light + 0.05) if s.face == FRONT and 1 < s.u < s.w - 2 and s.v > 2 else mix(coat(s), MANE[2], 0.4))
    cover(c, TAIL, lambda s: MANE[1] if s.v >= s.h - 5 and s.face not in (TOP, BOTTOM) else coat(s))
    for part in (TUSK, POINT, SMALL):
        cover(c, part, lambda s: pick(BONE, s.light + 0.30 - (0.2 if scatter(s.x, s.y, 731) > 0.9 else 0)))

    # A pale snout with its disc and two nostrils, and paler cheeks.
    bare = hide(SNOUT, 741, 0.22)
    cover(c, NOSE, lambda s: bare(s) if s.face == FRONT or s.face == BOTTOM else mix(coat(s), SNOUT[2], 0.55 if s.v > 6 or s.face == TOP and s.v > 7 else 0.2))
    draw(c, NOSE, FRONT, ["..llllllllll..", ".llllllllllll.", "..............", "...kk....kk...", "..kkk....kkk..", "...kk....kk...", "..............",
                          ".dddddddddddd.", "..dddddddddd.."], {"k": BLACK, "l": SNOUT[4], "d": SNOUT[1]}, 1)
    for face in (RIGHT, LEFT):
        x0, y0 = corner(HEAD, face)
        for v in range(13, 22):
            for u in range(24):
                front = 23 - u if face == RIGHT else u
                if front < 15 and scatter(x0 + u, y0 + v, 751) > 0.25 + front * 0.045:
                    c.put(x0 + u, y0 + v, mix(c.get(x0 + u, y0 + v), SNOUT[3], 0.45))

    # Small bright eyes under a brow that is always cross.
    draw(c, HEAD, FRONT, ["bb....................bb",
                          "bbbb................bbbb",
                          "bbbbbb............bbbbbb",
                          ".kkbbb............bbbkk.",
                          ".kwibb............bbiwk.",
                          ".kikkk............kkkik.",
                          "..kkk..............kkk.."], {"b": MANE[1], "k": BLACK, "w": WHITE, "i": IRIS}, 3)
    for face, turned in ((RIGHT, False), (LEFT, True)):
        lines = ["bbbbb", ".bbbb", "..kkb", "..iwk", "..kkk"]
        draw(c, HEAD, face, [line[::-1] for line in lines] if turned else lines, {"b": MANE[1], "k": BLACK, "w": WHITE, "i": IRIS}, 4, 0 if turned else 19)

    cover(c, SADDLE, woven)
    for part in (KNOT, LOOP, END):
        cover(c, part, tied)
    return c


def eel():
    c = sheet(128, 96)
    smooth, cream = scales(SAND, 811, 4), hide(CREAM, 813, 0.18)

    def skin(s):
        """Golden scales with bands of blue-green across its back, and a pale belly in rings."""
        if s.face == BOTTOM:
            return cream(s)
        down = s.v / s.h if s.face != TOP else 0.0
        along = s.v if s.face == TOP else s.u if s.face in (RIGHT, LEFT) else 99
        if s.face != TOP and down > 0.66 + 0.06 * (noise(s, 4, 815) - 0.5):
            return mix(cream(s), CREAM[0], 0.35 if s.u % 8 == 0 else 0.0)
        band = along % 17 in (5, 6, 7, 8) and (s.face == TOP or down < 0.44 - 0.07 * abs(along % 17 - 6.5))
        return pick(TEAL, s.light + 0.12) if band else smooth(s)

    def fin(s):
        """Skin between spines, its edge cut in scallops, and the tail's a fan."""
        if s.face in (RIGHT, LEFT):
            back = (s.w - 1 - s.u if s.face == RIGHT else s.u) / (s.w - 1)
            high = s.h * (0.55 * (1 - back) ** 2 if s.h > 20 else 0.5 * (1 - min(1, 2.2 * back)) ** 2 + 0.3 * max(0, back - 0.6)) + 1.5 * abs(s.u % 8 - 3.5) / 3.5
            if s.v < high or s.h > 20 and s.h - s.v < s.h * 0.35 * back:
                return None
        else:
            return None
        return spined(s)

    def spined(s):
        return pick(TEAL, s.light + 0.25 - (0.3 if s.u % 4 == 0 else 0.0) + (0.15 if s.v < 2 else 0))

    for part in (EEL_HEAD, LENGTH, EEL_TAIL):
        cover(c, part, skin)
    for part in (CREST, EEL_RIDGE, TAIL_FIN):
        cover(c, part, fin)
    cover(c, FIN, spined)
    cover(c, WHISKER, lambda s: pick(CREAM, s.light + 0.1) if s.v < 10 else TEAL[2])
    cover(c, EEL_NOSE, lambda s: cream(s) if s.face == BOTTOM or s.face != TOP and s.v > 7 else smooth(s))
    # It always smiles.
    draw(c, EEL_NOSE, FRONT, ["....kk............kk....", "....kk............kk....", "........................", "........................",
                              "mm....................mm", ".mm..................mm.", "..mmm..............mmm..", "....mmmmmmmmmmmmmmmm....", "......rrrrrrrrrrrr......"],
         {"k": SAND[0], "m": tones("4a2f1a")[0], "r": tones("d98a78")[0]}, 3)
    for face, line in ((RIGHT, "mm......"), (LEFT, "......mm")):
        draw(c, EEL_NOSE, face, [line[::-1]], {"m": tones("4a2f1a")[0]}, 7)
    for face in (RIGHT, LEFT):
        x0, y0 = corner(EEL_HEAD, face)
        for v in range(15, 20):
            for u in range(6):
                across = (33 - 3 - u) if face == RIGHT else 3 + u
                if (u - 2.5) ** 2 / 9 + (v - 17) ** 2 / 5 <= 1:
                    c.put(x0 + across, y0 + v, mix(c.get(x0 + across, y0 + v), tones("e8836f")[0], 0.55))
    big_eye(c, EEL_EYE, tones("2f8f6a")[0], SAND)
    cover(c, EEL_CLOTH, woven)
    for part in EEL_BOW:
        cover(c, part, tied)
    return c


def ray():
    c = sheet(128, 80)
    back, belly = hide(SKY, 821, 0.20), hide(CLOUD, 823, 0.14)

    def skin(spots):
        def look(s):
            if s.face == BOTTOM:
                return belly(s)
            if s.face != TOP:
                return belly(s) if s.v >= s.h * 0.55 else back(s)
            edge = min(s.u, s.v, s.w - 1 - s.u, s.h - 1 - s.v)
            cell = scatter(s.x // 6, s.y // 6, spots)
            star = cell > 0.66 and (s.x % 6 - 2.5) ** 2 + (s.y % 6 - 2.5) ** 2 <= (4.6 if cell > 0.85 else 2.0)
            return SPOT[1 if cell < 0.9 else 2] if star and edge > 1 else back(s)
        return look

    for seed, part in enumerate((DISC, INNER, OUTER, WINGTIP) + RAY_TAILS + (HORN,)):
        cover(c, part, skin(831 + seed))
    # The rims of its wings are pale, as foam.
    for part in (INNER, OUTER, WINGTIP):
        x0, y0 = corner(part, TOP)
        for u in range(part[2] * 2):
            for v in (0, part[4] * 2 - 1):
                c.put(x0 + u, y0 + v, mix(c.get(x0 + u, y0 + v), CLOUD[3], 0.6))
    draw(c, DISC, FRONT, ["....................................", "........kk..................kk......".replace("kk", ".."), "....................................", "....................................",
                          "......m......................m......", ".......mm..................mm.......", ".........mmmmmmmmmmmmmmmmmm.........", "............rrrrrrrrrrrr............"],
         {"m": SKY[0], "r": tones("e59a9a")[0]}, 1)
    big_eye(c, RAY_EYE, tones("3aa0c8")[0], SKY)
    cover(c, BAND, woven)
    for part in RAY_BOW:
        cover(c, part, tied)
    return c


TEXTURES = {"entity/ride/boar.png": boar, "entity/ride/eel.png": eel, "entity/ride/ray.png": ray}
