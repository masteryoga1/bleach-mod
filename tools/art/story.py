"""The story adventure (see story/Chapter): little Mugi the baku and the cloud it lies on, its face for the talking box, the bad dreams
with what shines of them, the marble with a dream in it, the yarn, the night lamps, the spinning wheel and the dream doors. Bodies are drawn two pixels to the model's one (MugiModel, BadDreamModel).
"""
import math

from hollows import BACK, BOTTOM, FRONT, LEFT, RIGHT, TOP, cover, fur, noise, sheet
from paint import Canvas, cloud as cloud_noise, mix, pick, scatter, tones
from pets import BLACK, BLUSH, SHINE, draw

NIGHT = tones("2b2450", "3a3168", "4b4184", "5f54a0", "776cba", "948ad0")
CREAM = tones("b9a78c", "d6c6a8", "ebdfc6", "f7f0de", "fffaf0", "ffffff")
STAR = (255, 226, 128, 255)
PINK = tones("c87898", "e296b0", "f2b4c8", "fad0dc")
IVORY = tones("cfc4ae", "e8e0cc", "faf6ea", "ffffff")
PUFF = tones("b7a6dc", "cabce8", "ddd2f3", "ece5fa", "f8f4ff", "ffffff")
SMOKE = tones("1c0f30", "2c1a48", "3d2560", "513279", "674293", "8057ab", "9c74c4")

HEAD, BODY = (0, 0, 6, 5, 5), (0, 11, 6, 5, 7)
TRUNK, TRUNK_TIP, EAR, TUSK = (22, 0, 2, 3, 2), (22, 5, 2, 2, 2), (30, 0, 2, 2, 1), (30, 3, 1, 2, 1)
LEG, TAIL, TUFT = (26, 11, 2, 3, 2), (26, 16, 1, 1, 3), (26, 20, 2, 2, 2)


def mugi():
    """Night blue before and behind, cream about the middle as a tapir is, stars on its back, and round pink cheeks."""
    night, cream = fur(NIGHT, 61, 0.22), fur(CREAM, 62, 0.14)
    c = sheet(64, 32)
    cover(c, HEAD, night)

    def coat(s):
        # How far back on the body: the saddle begins behind the shoulders and ends before the tail, by a wavy line.
        if s.face in (TOP, BOTTOM):
            back = s.h - 1 - s.v if s.face == TOP else s.v
            deep = s.h
        elif s.face in (RIGHT, LEFT):
            back = s.w - 1 - s.u if s.face == RIGHT else s.u
            deep = s.w
        else:
            return night(s)
        wave = 1.2 * math.sin((s.u if s.face in (TOP, BOTTOM) else s.v) * 1.1)
        return cream(s) if 4 + wave < back < deep - 1 + wave * 0.5 else night(s)
    cover(c, BODY, coat)
    cover(c, TRUNK, night)
    cover(c, TRUNK_TIP, lambda s: pick(PINK, s.light + 0.2) if s.face == BOTTOM else night(s))
    cover(c, EAR, night)
    draw(c, EAR, FRONT, ["....", ".pp.", "pppp", ".pp."], {"p": PINK[2]})
    cover(c, TUSK, lambda s: pick(IVORY, s.light + 0.35))
    cover(c, LEG, lambda s: cream(s) if s.v >= s.h - 2 or s.face == BOTTOM else night(s), only=(RIGHT, FRONT, LEFT, BACK, BOTTOM))
    cover(c, LEG, night, only=(TOP,))
    cover(c, TAIL, night)
    cover(c, TUFT, lambda s: pick(PUFF, s.light + 0.3))
    # Two great eyes, a star on its brow, and cheeks.
    for row, text in enumerate(["kkk", "wkk", "kkk", "vvv"]):
        draw(c, HEAD, FRONT, [".%s....%s." % (text, text)], {"k": BLACK, "w": SHINE, "v": NIGHT[5]}, 3 + row)
    draw(c, HEAD, FRONT, ["bb........bb", "b..........b"], {"b": BLUSH}, 7)
    draw(c, HEAD, FRONT, [".....ss.....", "....ssss....", ".....ss....."], {"s": STAR}, 0)
    draw(c, HEAD, TOP, ["..s.........", "............", ".........s..", "............", "....s......."], {"s": STAR}, 2)
    draw(c, BODY, TOP, ["..s.........", "............", ".........s.."], {"s": STAR}, 10)
    return c


def cloud():
    """Soft and lilac, with a darker foot."""
    c = sheet(64, 32)
    for part, seed in (((0, 0, 12, 4, 10), 71), ((0, 14, 6, 5, 6), 72), ((24, 14, 5, 4, 5), 73)):
        def look(s, seed=seed):
            r, g, b, _ = pick(PUFF, s.light + 0.42 + 0.34 * (noise(s, 4, seed) - 0.5))
            return r, g, b, 236
        cover(c, part, look)
    return c


def mugi_face():
    """Its face for the talking box, 24 wide."""
    c = Canvas(24, 24)
    for y in range(24):
        for x in range(24):
            c.put(x, y, mix((52, 44, 92, 255), (116, 92, 168, 255), y / 23.0))
    for x, y in ((3, 3), (20, 2), (18, 7), (2, 12), (21, 15)):
        c.put(x, y, (255, 244, 200, 255))

    def blob(cx, cy, rx, ry, row, base):
        for y in range(24):
            for x in range(24):
                dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
                if dx * dx + dy * dy <= 1.0:
                    c.put(x, y, pick(row, base - 0.28 * dy - 0.1 * dx + 0.1 * (scatter(x, y, 5) - 0.5)))
    blob(5.0, 7.0, 3.2, 3.4, NIGHT, 0.5)
    blob(19.0, 7.0, 3.2, 3.4, NIGHT, 0.5)
    blob(5.0, 7.6, 1.7, 2.0, PINK, 0.6)
    blob(19.0, 7.6, 1.7, 2.0, PINK, 0.6)
    blob(12.0, 14.0, 9.6, 8.8, NIGHT, 0.62)
    for x0 in (5, 15):
        for y in range(11, 16):
            for x in range(x0, x0 + 4):
                if (x, y) not in ((x0, 11), (x0 + 3, 11), (x0, 15), (x0 + 3, 15)):
                    c.put(x, y, BLACK)
        c.put(x0 + 1, 12, SHINE)
        c.put(x0 + 2, 14, (150, 140, 200, 255))
    for x0 in (3, 18):
        for x in range(x0, x0 + 3):
            c.put(x, 17, BLUSH)
    blob(12.0, 19.0, 2.6, 4.6, NIGHT, 0.78)
    for x in (11, 12):
        c.put(x, 22, PINK[1])
        c.put(x, 23, PINK[0])
    for x, y in ((11, 7), (12, 7), (10, 8), (11, 8), (12, 8), (13, 8), (11, 9), (12, 9)):
        c.put(x, y, STAR)
    for x in (8, 15):
        c.put(x, 19, IVORY[2])
        c.put(x, 20, IVORY[1])
    return c


CORE, CROWN, FOOT = (0, 0, 10, 8, 10), (0, 18, 8, 2, 8), (0, 28, 8, 2, 8)
CURL, CURL_TIP, BEHIND, BEHIND_TIP = (40, 0, 4, 3, 4), (40, 7, 2, 3, 2), (40, 12, 4, 4, 4), (40, 20, 2, 2, 3)
FACE = ["....................",
        "....................",
        "...yy..........yy...",
        "...yyyy......yyyy...",
        "...yrryy....yyrry...",
        "...yrryy....yyrry...",
        "....yyyy....yyyy....",
        "....................",
        "....................",
        "..m..............m..",
        "..mm.mm.mm.mm.mmmm..",
        "...mmmmmmmmmmmmmm...",
        "....mm.mm.mm.mm.....",
        "....................",
        "....................",
        "...................."]
EYE, PUPIL, MOUTH = (255, 226, 110, 255), (196, 40, 70, 255), (255, 120, 150, 255)


def bad_dream():
    """A ball of dark smoke that curls about, with two cross eyes and a grin of crooked teeth."""
    c = sheet(64, 64)

    def smoke(seed):
        def look(s):
            swirl = math.sin((s.x + 9 * noise(s, 6, seed + 1)) * 0.55 + (s.y + 7 * noise(s, 5, seed)) * 0.8)
            return pick(SMOKE, s.light - 0.08 + 0.16 * swirl + 0.22 * (noise(s, 3, seed) - 0.5))
        return look
    for seed, part in enumerate((CORE, CROWN, FOOT, CURL, CURL_TIP, BEHIND, BEHIND_TIP)):
        cover(c, part, smoke(80 + seed))
    draw(c, CORE, FRONT, FACE, {"y": EYE, "r": PUPIL, "m": MOUTH})
    return c


def bad_dream_face():
    """What shines of it."""
    c = sheet(64, 64)
    draw(c, CORE, FRONT, FACE, {"y": EYE, "r": PUPIL, "m": MOUTH})
    return c


def dream():
    """A marble of light glass, a curl of something in it and a shine on it, in a glow. The game gives it its colour."""
    size, c = 48, Canvas(48, 48)
    middle = (size - 1) / 2.0
    for y in range(size):
        for x in range(size):
            dx, dy = (x - middle) / 15.0, (y - middle) / 15.0
            far = math.hypot(dx, dy)
            if far <= 1.0:
                angle = math.atan2(dy, dx)
                swirl = math.sin(angle * 2.0 + far * 7.5)
                light = 0.86 + 0.18 * swirl * (1.0 - far * 0.5) - 0.16 * (dy * 0.7 + dx * 0.3) + (0.14 if far > 0.9 else 0.0)
                grey = max(0, min(255, int(255 * light)))
                c.put(x, y, (grey, grey, grey, 255))
            elif far <= 1.56:
                share = (1.56 - far) / 0.56
                c.put(x, y, (255, 255, 255, int(120 * share * share)))
    for x, y in ((17, 15), (18, 14), (19, 14), (16, 16), (17, 16), (18, 15), (19, 15), (16, 17), (17, 17), (18, 16), (30, 33), (31, 32)):
        c.put(x, y, SHINE)
    # Two little stars that turn in it.
    for cx, cy in ((28, 20), (20, 28)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            c.put(cx + dx, cy + dy, SHINE)
    return c


YARN = tones("8c8c8c", "a6a6a6", "bebebe", "d2d2d2", "e6e6e6", "f8f8f8")
YARN_CORE, YARN_TOP, YARN_SIDE = (0, 0, 8, 8, 8), (32, 0, 6, 1, 6), (32, 8, 6, 6, 1)


def yarn():
    """A ball wound of thick thread, this way and that. The game gives it its colour."""
    c = sheet(64, 32)

    def wound(way):
        def look(s):
            # Bundles of thread that cross: in each patch they run another way.
            patch = (s.x // 6 + s.y // 6 + way) % 3
            strand = (s.x if patch == 0 else s.y if patch == 1 else s.x + s.y) % 3
            return pick(YARN, s.light + (0.26, 0.08, -0.26)[strand] + 0.1 * (scatter(s.x, s.y, 91) - 0.5))
        return look
    for way, part in enumerate((YARN_CORE, YARN_TOP, YARN_SIDE)):
        cover(c, part, wound(way))
    return c


WOOD = tones("2c1a12", "43291b", "5c3a26", "764d33", "916443", "ad7d57", "c89a70")
DARK_WOOD = tones("15131c", "211e2b", "2f2b3c", "403b50", "544e66", "6b6580")
PAPER, PAPER_LIT = tones("6f6a62", "878176", "9f988b", "b5ada0"), tones("f0a040", "ffc060", "ffdc8c", "fff0bc", "fffbe4")
LAMP_BODY, LAMP_ROOF, LAMP_KNOB = (0, 0, 7, 10, 7), (28, 0, 9, 1, 9), (28, 10, 5, 1, 5)
LAMP_POST, LAMP_FOOT = (0, 17, 2, 14, 2), (28, 16, 8, 2, 8)


def lamp(lit):
    """A night lamp as they stood by the streets long ago: paper in a frame of dark wood, on a post, a little moon on each side."""
    def draw_it():
        c = sheet(64, 40)
        for part in (LAMP_ROOF, LAMP_KNOB, LAMP_POST, LAMP_FOOT):
            cover(c, part, lambda s: pick(DARK_WOOD, s.light + 0.12 * (noise(s, 3, 95) - 0.5)))

        def body(s):
            if s.face in (TOP, BOTTOM) or s.u < 2 or s.u >= s.w - 2 or s.v < 2 or s.v >= s.h - 2 or s.v == 13:
                return pick(DARK_WOOD, s.light)
            du, dv = s.u - 6.5, s.v - 7.5
            moon = du * du + dv * dv < 12 and (du - 2.0) * (du - 2.0) + (dv + 0.8) * (dv + 0.8) > 8
            if lit:
                away = abs(s.u - 6.5) / 7.0 + abs(s.v - 9.5) / 14.0
                return (255, 150, 60, 255) if moon else pick(PAPER_LIT, 0.98 - 0.6 * away)
            return DARK_WOOD[3] if moon else pick(PAPER, s.light + 0.1 * (noise(s, 4, 96) - 0.5))
        cover(c, LAMP_BODY, body)
        return c
    return draw_it


WHEEL_BOARD, WHEEL_LEG, WHEEL_POST, WHEEL_SPINDLE, WHEEL_THREAD = (0, 0, 16, 1, 4), (0, 6, 1, 3, 1), (6, 6, 1, 9, 1), (12, 6, 5, 1, 1), (26, 6, 3, 3, 3)
RIM = 30


def wheel():
    """Granny Ito's spinning wheel: a board on four legs, two posts, a spindle with grey thread on it, and at (0, 40) the wheel, flat."""
    c = sheet(64, 40)
    for part in (WHEEL_BOARD, WHEEL_LEG, WHEEL_POST, WHEEL_SPINDLE):
        cover(c, part, lambda s: pick(WOOD, s.light + 0.24 * (noise(s, 8, 97, 2) - 0.5)))
    cover(c, WHEEL_THREAD, lambda s: pick(PUFF, s.light + (0.16, 0.0, -0.2)[s.y % 3]))
    middle = (RIM - 1) / 2.0
    for y in range(RIM):
        for x in range(RIM):
            dx, dy = x - middle, y - middle
            far = dx * dx + dy * dy
            spoke = min(abs(dx), abs(dy), abs(dx - dy) * 0.7, abs(dx + dy) * 0.7) < 0.8
            if 150 < far <= 222:
                c.put(x, 40 + y, pick(WOOD, 0.55 + (0.2 if far > 200 or far < 165 else -0.1) - dy * 0.012))
            elif far < 8 or far <= 150 and spoke:
                c.put(x, 40 + y, pick(WOOD, 0.5 - dy * 0.01))
    return c


DOOR_POST, DOOR_LINTEL, DOOR_CAP, DOOR_SILL, DOOR_MOON = (0, 0, 3, 38, 3), (12, 0, 26, 4, 4), (12, 8, 18, 2, 3), (12, 13, 26, 2, 6), (12, 21, 8, 8, 1)
LILAC = tones("3c2c66", "4f3c82", "65509e", "7e68ba", "9a86d2", "b9a8e6", "d8ccf6")
GOLD = tones("a86a1c", "cf9030", "f0b848", "ffd870", "ffefb0")


def door():
    """The frame of a dream door: lilac wood with little stars in it, and a golden moon on top."""
    c = sheet(80, 44)

    def wood(s):
        if scatter(s.x // 2, s.y // 2, 99) > 0.965:
            return STAR
        return pick(LILAC, s.light + 0.2 * (noise(s, 8, 98, 3) - 0.5))
    for part in (DOOR_POST, DOOR_LINTEL, DOOR_CAP, DOOR_SILL):
        cover(c, part, wood)

    def moon(s):
        if s.face not in (FRONT, BACK):
            return None
        du, dv = s.u - 7.5, s.v - 7.5
        if du * du + dv * dv > 58 or (du - 3.4) * (du - 3.4) + (dv + 2.0) * (dv + 2.0) < 30:
            return None
        return pick(GOLD, 0.6 - 0.06 * du - 0.05 * dv)
    cover(c, DOOR_MOON, moon)
    return c


def sky(low, high):
    """What one sees in a dream door: a sky that glows, all one piece from edge to edge, so that it can drift."""
    def draw_it():
        size, c = 64, Canvas(64, 64)
        for y in range(size):
            for x in range(size):
                mist = 0.6 * cloud_noise(x, y, 16, 101, size, size) + 0.4 * cloud_noise(x, y, 8, 102, size, size)
                c.put(x, y, mix(low, high, max(0.0, min(1.0, mist * 1.5 - 0.25))))
        return c
    return draw_it


def stars():
    """The stars before that sky, which drift faster: some with four points."""
    size, c = 64, Canvas(64, 64)
    for n in range(26):
        x, y = int(scatter(n, 1, 103) * size), int(scatter(n, 2, 103) * size)
        c.put(x, y, SHINE)
        if n % 4 == 0:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                c.put((x + dx) % size, (y + dy) % size, (255, 240, 200, 220))
            for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                c.put((x + dx) % size, (y + dy) % size, (255, 230, 170, 90))
    return c


TEXTURES = {
    "entity/story/yarn.png": yarn,
    "entity/story/lamp.png": lamp(False),
    "entity/story/lamp_lit.png": lamp(True),
    "entity/story/wheel.png": wheel,
    "entity/story/door.png": door,
    "entity/story/sky.png": sky((58, 32, 120, 255), (240, 150, 220, 255)),
    "entity/story/sky_home.png": sky((40, 96, 170, 255), (255, 232, 170, 255)),
    "entity/story/stars.png": stars,
    "entity/story/mugi.png": mugi,
    "entity/story/cloud.png": cloud,
    "entity/story/bad_dream.png": bad_dream,
    "entity/story/bad_dream_face.png": bad_dream_face,
    "entity/story/dream.png": dream,
    "gui/story/mugi.png": mugi_face,
}
