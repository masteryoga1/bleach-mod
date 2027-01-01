"""The beasts to ride (see BoarModel): a great red-brown boar, as the Shiba of the Rukongai ride, drawn two pixels to the model's
one. Its cloth and the bow on its back are grey, for the game to tint.
"""
from hollows import BACK, BOTTOM, BONE, FRONT, LEFT, RIGHT, TOP, corner, cover, fur, hide, noise, sheet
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

    # The cloth: woven, hemmed, and folded a little; the bow creased toward its knot.
    def woven(s):
        weave = 0.07 if (s.x + s.y) % 2 else 0.0
        hem = s.face not in (TOP, BOTTOM) and s.v in (s.h - 2, s.h - 4)
        return pick(CLOTH, s.light + 0.32 + weave - (0.30 if hem else 0) + 0.2 * (noise(s, 4, 761) - 0.5))

    cover(c, SADDLE, woven)
    for part in (KNOT, LOOP, END):
        cover(c, part, lambda s: pick(CLOTH, s.light + 0.34 - (0.28 if (s.v + s.u // 3) % 5 == 0 else 0)))
    return c


TEXTURES = {"entity/ride/boar.png": boar}
