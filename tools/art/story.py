"""The story adventure (see story/Chapter): little Mugi the baku and the cloud it lies on, its face for the talking box, the bad dreams
with what shines of them, the marble with a dream in it, the yarn, the night lamps, the spinning wheel, the dream doors, and the giant owl with his feathers and
the pillows of his nest. Bodies are drawn two pixels to the model's one (MugiModel, BadDreamModel).
"""
import math

from hollows import BACK, BOTTOM, FRONT, LEFT, RIGHT, TOP, corner, cover, fur, noise, sheet
from ornaments import as_block, box, dump, model
from paint import Canvas, cloud as cloud_noise, mix, pick, scatter, tones
from pets import BLACK, BLUSH, SHINE, both, dim, draw, ribbon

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


def mugi(shut=False):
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
    for row, text in enumerate(["...", "...", "l.l", ".l."] if shut else ["kkk", "wkk", "kkk", "vvv"]):
        draw(c, HEAD, FRONT, [".%s....%s." % (text, text)], {"k": BLACK, "w": SHINE, "v": NIGHT[5], "l": BLACK}, 3 + row)
    draw(c, HEAD, FRONT, ["bb........bb", "b..........b"], {"b": BLUSH}, 7)
    draw(c, HEAD, FRONT, [".....ss.....", "....ssss....", ".....ss....."], {"s": STAR}, 0)
    draw(c, HEAD, TOP, ["..s.........", "............", ".........s..", "............", "....s......."], {"s": STAR}, 2)
    draw(c, BODY, TOP, ["..s.........", "............", ".........s.."], {"s": STAR}, 10)
    return c


def mugi_pet(shut):
    """The same as a pet, with a ribbon for the game to tint."""
    c = mugi(shut)
    ribbon(c)
    return c


def mugi_glow():
    """Its stars, a little alight."""
    c, star = sheet(64, 32), dim(STAR, 0.55)
    draw(c, HEAD, FRONT, [".....ss.....", "....ssss....", ".....ss....."], {"s": star}, 0)
    draw(c, HEAD, TOP, ["..s.........", "............", ".........s..", "............", "....s......."], {"s": star}, 2)
    draw(c, BODY, TOP, ["..s.........", "............", ".........s.."], {"s": star}, 10)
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


PLUME = tones("14172e", "1f2444", "2c335c", "3a4373", "4c578c", "6672a6", "8793c0")
DOWN = tones("5a5878", "77759a", "9694b6", "b3b2cf", "cfcfe4", "e6e6f4")
BONE = tones("8f8778", "b5ac9a", "d2cab8", "e6dfcf", "f4efe3", "fdfbf5")
AMBER = tones("b05a10", "e08a1c", "ffb52e", "ffd75e", "fff0a8")
RINGS = (74, 52, 96, 255)
OWL_HEAD, OWL_MASK, OWL_BODY, OWL_BEAK, OWL_TUFT = (0, 0, 16, 12, 13), (60, 0, 14, 11, 1), (0, 26, 16, 18, 14), (60, 14, 3, 4, 2), (72, 14, 3, 6, 2)
OWL_LID, OWL_LEG, OWL_FOOT, OWL_WING, OWL_TIP, OWL_TAIL = (84, 14, 6, 6, 1), (62, 24, 3, 4, 3), (76, 24, 6, 1, 6), (0, 60, 12, 16, 2), (30, 60, 15, 14, 2), (64, 60, 10, 9, 2)


def plumes(row, seed):
    """Round feathers that lie over each other like tiles on a roof, each with a pale lip."""
    def look(s):
        line = s.y // 5
        over = s.x + 4 * (line % 2)
        i, j, own = over % 8, s.y % 5, 0.16 * (scatter(over // 8, line, seed) - 0.5)
        far = math.hypot((i - 3.5) / 4.0, (j + 0.5) / 5.0)
        edge = -0.26 if far > 1.02 else 0.2 if far > 0.78 else 0.02 - 0.05 * (i in (3, 4))
        return pick(row, s.light + edge + own)
    return look


def owl_eye(c, x0, y0):
    """One of his two great eyes, whose middle is there: amber, wide, with a ring of sleepless nights about it."""
    for dy in range(-7, 8):
        for dx in range(-7, 8):
            far = math.hypot(dx + 0.5, dy + 0.5)
            if far <= 2.6:
                colour = BLACK
            elif far <= 5.2:
                colour = pick(AMBER, 0.98 - 0.15 * (far - 2.6) - 0.04 * dy)
            elif far <= 6.0:
                colour = (28, 20, 40, 255)
            elif far <= 7.0 and dy > -4:
                colour = RINGS
            else:
                continue
            c.put(x0 + dx, y0 + dy, colour)
    for dx, dy in ((-2, -3), (-1, -3), (-2, -2), (2, 2)):
        c.put(x0 + dx, y0 + dy, SHINE)


def nemurazu():
    """Night blue, every feather with a pale lip; a breast of down with a Hollow's hole in it; and a mask of bone like a heart."""
    c = sheet(128, 96)
    plume, down = plumes(PLUME, 111), plumes(DOWN, 112)
    for part in (OWL_HEAD, OWL_TUFT):
        cover(c, part, plume)

    def body(s):
        if s.face == FRONT:
            du, dv = s.u - 15.5, s.v - 13.0
            far = math.hypot(du, dv)
            if far < 4.6:
                return (6, 5, 12, 255)
            if far < 6.0:
                return pick(BONE, 0.35 + 0.05 * (s.v % 3))
            if abs(du) < 12.5 - 0.012 * (s.v - 20) ** 2:
                # Bars across the down, as owls have them.
                return pick(PLUME, 0.72) if (s.v + abs(int(du)) // 3) % 9 == 0 and s.v > 20 else down(s)
        return plume(s)
    cover(c, OWL_BODY, body)

    def wing(s):
        if s.face not in (FRONT, BACK):
            return pick(PLUME, s.light)
        # Small feathers above, and below them long ones side by side, each with two pale bars.
        if s.v < s.h * 0.38:
            return plume(s)
        place = s.u % 5
        bar = 0.3 if (s.v + s.u // 5 * 2) % 11 < 2 else 0.0
        return pick(PLUME, s.light - 0.14 + bar + (-0.26 if place == 0 else 0.1 if place == 2 else 0.0))

    def ends(s):
        # The long feathers end in points.
        if s.face in (FRONT, BACK) and s.v >= s.h - 1 - (2, 1, 0, 1, 2)[s.u % 5]:
            return (0, 0, 0, 0)
        if s.face == BOTTOM:
            return (0, 0, 0, 0)
        return None
    for part in (OWL_WING, OWL_TIP, OWL_TAIL):
        cover(c, part, wing)
        cover(c, part, ends)

    def mask(s):
        if s.face != FRONT:
            return pick(BONE, s.light)
        du, dv = (s.u - 13.5) / 14.0, (s.v - 10.5) / 11.0
        # A heart: a notch above, and narrow below.
        if dv < -0.62 and abs(du) < 0.16 or abs(du) > 1.02 - 0.42 * max(0.0, dv) ** 2 - 0.25 * max(0.0, -dv - 0.45):
            return plume(s)
        return pick(BONE, 0.82 - 0.16 * dv - 0.22 * abs(du) + 0.14 * (noise(s, 4, 113) - 0.5))
    cover(c, OWL_MASK, mask)
    x, y = corner(OWL_MASK, FRONT)
    owl_eye(c, x + 7, y + 9)
    owl_eye(c, x + 21, y + 9)
    for dx, dy in ((13, 1), (14, 2), (13, 3), (13, 4), (12, 5), (13, 6), (4, 19), (5, 18), (5, 17), (6, 17), (23, 18), (22, 17), (22, 16)):
        c.put(x + dx, y + dy, (92, 82, 78, 255))
    # Two marks of red, as a Hollow's mask has them.
    for dx in (2, 24):
        for dy in range(15, 19):
            c.put(x + dx, y + dy, (178, 44, 52, 255))
            c.put(x + dx + 1, y + dy, (206, 66, 66, 255))
    cover(c, OWL_BEAK, lambda s: pick(AMBER, s.light - 0.1))
    cover(c, OWL_LID, lambda s: (30, 22, 44, 255) if s.face == FRONT and s.v >= s.h - 2 else pick(DOWN, s.light - 0.18 + 0.1 * (noise(s, 3, 114) - 0.5)))
    cover(c, OWL_LEG, lambda s: pick(DOWN, s.light))
    cover(c, OWL_FOOT, lambda s: (40, 34, 52, 255) if s.face == TOP and s.v >= s.h - 3 and s.u % 4 != 0 else pick(AMBER, s.light - 0.25) if s.u % 4 else (70, 44, 24, 255))
    return c


def nemurazu_eyes():
    """What shines of him: his eyes."""
    c = sheet(128, 96)
    x0, y0 = corner(OWL_MASK, FRONT)
    for middle in (7, 21):
        for dy in range(-6, 7):
            for dx in range(-6, 7):
                far = math.hypot(dx + 0.5, dy + 0.5)
                if 2.6 < far <= 5.2:
                    c.put(x0 + middle + dx, y0 + 9 + dy, mix((0, 0, 0, 255), pick(AMBER, 0.9 - 0.15 * (far - 2.6)), 0.75))
    return c


def nemurazu_face():
    """His face for the talking box, 24 wide: his eyes all but shut, for he only speaks as he falls asleep."""
    c = Canvas(24, 24)
    for y in range(24):
        for x in range(24):
            c.put(x, y, mix((24, 26, 60, 255), (70, 66, 120, 255), y / 23.0))
    for x, y in ((2, 3), (21, 2), (20, 9), (3, 14)):
        c.put(x, y, (255, 244, 200, 255))
    for y in range(24):
        for x in range(24):
            dx, dy = (x + 0.5 - 12) / 11.0, (y + 0.5 - 14) / 10.5
            if dx * dx + dy * dy <= 1.0:
                c.put(x, y, pick(PLUME, 0.5 - 0.2 * dy + 0.14 * (scatter(x, y, 115) - 0.5)))
            mx, my = (x + 0.5 - 12) / 9.0, (y + 0.5 - 14.5) / 7.6
            if mx * mx + my * my <= 1.0 and not (my < -0.6 and abs(mx) < 0.2):
                c.put(x, y, pick(BONE, 0.85 - 0.2 * my))
    for side in (-1, 1):
        for step in range(5):
            x = 12 + side * (6 + step // 2) - (1 if side > 0 else 0)
            c.put(x, 7 - step, PLUME[3])
            c.put(x + side, 7 - step, PLUME[4])
        for dx in range(-3, 4):
            for dy in range(-3, 4):
                if dx * dx + dy * dy <= 10:
                    x, y = 12 + side * 4 + dx - (1 if side > 0 else 0), 13 + dy
                    c.put(x, y, AMBER[3] if dy == 1 else DOWN[2] if dy < 1 else RINGS)
                    if dy == 0:
                        c.put(x, y, (30, 22, 44, 255))
    for x, y, colour in ((11, 16, AMBER[2]), (12, 16, AMBER[3]), (11, 17, AMBER[1]), (12, 17, AMBER[2]), (11, 18, AMBER[0]), (12, 18, AMBER[1])):
        c.put(x, y, colour)
    return c


PILLOW_EDGE, PILLOW_MIDDLE = (0, 0, 14, 3, 10), (0, 14, 11, 5, 7)


def pillow():
    """White linen with a seam, two stripes and soft folds. The game gives it its colour."""
    c = sheet(64, 32)

    def linen(s):
        fold = 0.16 * (noise(s, 6, 116) - 0.5)
        if s.face in (TOP, BOTTOM) and s.v in (5, 6, s.h - 7, s.h - 6):
            return pick(YARN, s.light + fold + 0.05)
        return pick(YARN, s.light + 0.3 + fold - (0.3 if s.face not in (TOP, BOTTOM) and s.v == s.h // 2 else 0.0))
    cover(c, PILLOW_EDGE, linen)
    cover(c, PILLOW_MIDDLE, linen)
    return c


def feather():
    """One of the owl's long feathers, flat at (0, 0), its point down, and the quill at (18, 0)."""
    c = sheet(32, 32)
    for y in range(52):
        for x in range(16):
            dx = x - 7.5
            # Broad above its middle, a point below, and a nick here and there.
            wide = 7.6 * math.sqrt(max(0.0, 1.0 - ((y - 20) / (21.0 if y < 20 else 32.0)) ** 2))
            if abs(dx) > wide or (y * 7 + (3 if dx > 0 else 0)) % 41 < 2 and abs(dx) > wide * 0.45:
                continue
            bar = 0.3 if (y + int(abs(dx)) // 2) % 12 < 3 else 0.0
            c.put(x, y, pick(PLUME, 0.5 + bar - 0.03 * abs(dx) + 0.1 * ((y - int(abs(dx))) % 2)))
    cover(c, (18, 0, 1, 27, 1), lambda s: pick(BONE, s.light + 0.2))
    return c


JARS = ("pink", "green", "blue", "gold", "violet")
RIBBONS = {"pink": tones("b8467e", "d4629a", "ec84b6", "fbaed0"), "green": tones("3c8a3e", "56a856", "7cc878", "a8e4a0"), "blue": tones("2f6cae", "4488cc", "68a8e6", "9cccf8"),
           "gold": tones("b07a18", "d09a2c", "ecbc4c", "fbdc88"), "violet": tones("6a42b0", "855cca", "a47ee2", "c8a8f6")}
MARBLES = {"pink": tones("ff7ab4", "ff9ecb", "ffc4e0", "ffe6f2"), "green": tones("66d868", "92ec90", "bcfab4", "e4ffe0"), "blue": tones("58aaff", "84c6ff", "b2e0ff", "e0f4ff"),
           "gold": tones("ffb838", "ffd060", "ffe694", "fff6d0"), "violet": tones("a876ff", "c29cff", "dcc4ff", "f2e8ff")}
MARBLE = 4


def jar_glass():
    """Glass is its edges, a thicker foot and two streaks of light. The jar's side takes the upper left of it, ten by ten; the shoulder the rest of its width."""
    c, edge, soft, light = Canvas(16, 16), (190, 222, 240, 255), (222, 240, 250, 255), (255, 255, 255, 255)
    for i in range(10):
        for x, y, what in ((0, i, edge), (9, i, edge), (i, 0, soft), (i, 9, edge)):
            c.put(x, y, what)
    for x, y in ((2, 2), (2, 3), (2, 4), (2, 5), (3, 2), (7, 7), (7, 6)):
        c.put(x, y, light)
    for y in range(10, 16):
        for x in range(16):
            c.put(x, y, pick((edge, soft, light), 0.45 + 0.5 * (scatter(x, y, 91) - 0.5)))
    return c


def jar_cork():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(tones("8a6238", "a67a4a", "c0945e", "d6ae78"), 0.55 + 0.5 * (cloud_noise(x, y, 4, 92) - 0.5) + 0.3 * (scatter(x, y, 93) - 0.5)))
    return c


def jar_ribbons():
    """Three rows of satin for each jar, its upper edge in the light."""
    c = Canvas(16, 16)
    for i, name in enumerate(JARS):
        for v in range(3):
            for x in range(16):
                c.put(x, 3 * i + v, pick(RIBBONS[name], (0.9, 0.55, 0.3)[v] + 0.16 * (scatter(x, v, 94 + i) - 0.5)))
    return c


def jar_marbles():
    """A marble of each colour, four by four, with the light upon it."""
    c = Canvas(32, 32)
    for i, name in enumerate(JARS):
        x0, y0 = i % 4 * 8, i // 4 * 8
        for y in range(8):
            for x in range(8):
                far = math.hypot(x - 2.2, y - 2.2) / 7.5
                c.put(x0 + x, y0 + y, SHINE if (x, y) in ((1, 1), (2, 1), (1, 2)) else pick(MARBLES[name], 0.86 - 1.0 * far + 0.12 * math.sin(x * 1.1 + y * 0.9)))
    return c


def marble(x, y, z, size, name, turn=0):
    u, v = JARS.index(name) % 4 * MARBLE, JARS.index(name) // 4 * MARBLE
    out = box(x, y, z, x + size, y + size, z + size, "marbles", ((x + size / 2, y + size / 2, z + size / 2), "y", turn) if turn else None, bright=True)
    for face in out["faces"].values():
        face["uv"] = [u, v, u + MARBLE, v + MARBLE]
    return out


def jar(name):
    """Glass with marbles of every colour in it, the biggest in its own, a ribbon in that colour about its neck and a cork on top."""
    others = [each for each in JARS if each != name]
    glass = {"from": [3, 0, 3], "to": [13, 10, 13], "faces": {side: {"uv": [0, 0, 10, 10], "texture": "#glass"} for side in ("north", "south", "east", "west")}}
    glass["faces"]["down"] = {"uv": [0, 11, 10, 16], "texture": "#glass"}
    row = 3 * JARS.index(name)

    def satin(x0, y0, z0, x1, y1, z1, turn=None):
        out = box(x0, y0, z0, x1, y1, z1, "ribbon", turn)
        for side, face in out["faces"].items():
            wide = (x1 - x0) if side in ("north", "south", "up", "down") else (z1 - z0)
            face["uv"] = [0, row, wide, row + min(3, y1 - y0 if side not in ("up", "down") else 1)]
        return out
    # The shoulder lies as four strips about the neck, so that one looks down into the glass beside none of it.
    shoulder = [box(*each, "shoulder", without=("down",)) for each in ((3, 9.5, 3, 13, 10, 5), (3, 9.5, 11, 13, 10, 13), (3, 9.5, 5, 5, 10, 11), (11, 9.5, 5, 13, 10, 11))]
    for each in shoulder:
        for side, face in each["faces"].items():
            x0, x1 = (each["from"][0], each["to"][0]) if side in ("north", "south", "up") else (each["from"][2], each["to"][2])
            face["uv"] = [x0, 11, x1, 13 if side == "up" else 11.5]
    parts = [glass] + shoulder + [satin(4.4, 10, 4.4, 11.6, 12.6, 11.6), box(5, 12.6, 5, 11, 14.2, 11, "cork")]
    for front, back in ((3.5, 4.4), (11.6, 12.5)):
        # A bow before and one behind: two loops, a knot, and its two ends on the glass.
        parts += [satin(4.8, 10.2, front, 7.4, 12.6, back, ((7.4, 11.4, front), "z", -22.5)), satin(8.6, 10.2, front, 11.2, 12.6, back, ((8.6, 11.4, front), "z", 22.5)), satin(7.2, 10.6, front - 0.1, 8.8, 12.2, back + 0.1)]
    parts += [marble(3.8, 0.5, 4.0, 4.8, name), marble(8.9, 0.5, 3.9, 3.5, others[0], 22.5), marble(8.6, 0.5, 8.4, 4.0, name), marble(4.3, 0.5, 9.2, 3.2, others[1], 22.5),
              marble(6.4, 5.0, 6.8, 3.6, name), marble(9.6, 4.4, 4.6, 2.7, others[2], 22.5), marble(4.1, 5.5, 8.7, 2.6, others[3], 22.5), marble(4.2, 5.6, 4.4, 2.3, name, 22.5), marble(9.9, 4.9, 9.4, 2.4, others[1], 22.5)]
    return model({"particle": "bleach:block/dream_jar_glass", "glass": "bleach:block/dream_jar_glass", "shoulder": "bleach:block/dream_jar_glass", "cork": "bleach:block/dream_jar_cork", "ribbon": "bleach:block/dream_jar_ribbons", "marbles": "bleach:block/dream_jar_marbles"}, parts)


FILES = {}
for _name in JARS:
    FILES["models/block/%s_dream_jar.json" % _name] = lambda name=_name: jar(name)
    FILES["models/item/%s_dream_jar.json" % _name] = lambda name=_name: as_block(name + "_dream_jar")
    FILES["blockstates/%s_dream_jar.json" % _name] = lambda name=_name: dump({"variants": {"": {"model": "bleach:block/%s_dream_jar" % name}}})

TEXTURES = {
    **both("baku", mugi_pet), "entity/pet/baku_glow.png": mugi_glow,
    "block/dream_jar_glass.png": jar_glass,
    "block/dream_jar_cork.png": jar_cork,
    "block/dream_jar_ribbons.png": jar_ribbons,
    "block/dream_jar_marbles.png": jar_marbles,
    "entity/story/nemurazu.png": nemurazu,
    "entity/story/nemurazu_eyes.png": nemurazu_eyes,
    "entity/story/pillow.png": pillow,
    "entity/story/feather.png": feather,
    "gui/story/nemurazu.png": nemurazu_face,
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
