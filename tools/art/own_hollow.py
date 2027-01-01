"""The Hollows that players make up themselves, drawn in greys for the game to colour: eight masks with what glows in their eyes, what
is painted on them, the horns and other bones, what hangs behind, and the hides of a player and of an Adjuchas. They are named as
in HollowDesign.java and laid out for OwnHollowModel.java. Two pixels go to the model's one, as in hollows.py.

A mask is laid on in turn: its bone, what is painted on it, its holes again, and the light in its eyes.
"""
from hollows import (BACK, BOTTOM, FINE, FRONT, HUSK, LEFT, PLAYER_ARMS, PLAYER_JAW, PLAYER_PLATE, RIGHT, TOP, VOID, bone, carve, corner,
                     cover, fur, hide, hollow_player, noise, scales, sheet)
from hollows import BONE as IVORY
from paint import CLEAR, cloud, pick, scatter, tones

# The tones of what is coloured by its wearer: bone and paint are bright, a hide has more shade in it.
PALE = tones("5a5a5a", "808080", "a2a2a2", "c0c0c0", "d8d8d8", "ebebeb", "ffffff")
HIDE = tones("3a3a3a", "585858", "787878", "989898", "b6b6b6", "d2d2d2", "ececec")

# Half of each face, the middle on its right: k is a hole, e one with a light in it, E the hottest of that, a number a tone of bone.
FACES = {
    "skull": (".........", ".........", "...33....", "..22222..", "..kkkkk..", ".kkeeekk.", ".kkeEekk.", ".kkkeek..", "..kkkk..3",
              "........k", "3......kk", ".3.......", "..k.k.k.k", "..k.k.k.k"),
    "fang": ("2........", ".2.......", "..22....3", "...222..3", ".k....22.", ".kkke....", "..kkeEekk", "....kkkk.", ".........",
             ".......kk", "kk.......", "k6kkk6kkk", "k66k666k6", "666666666"),
    "beak": (".........", "..222....", ".2...2...", "..kkk.2..", ".kkkkk...", ".keEek.2.", ".kkkkk...", "..kkk...2", "2......22",
             ".2....2..", "..2..2...", "...22....", ".........", "........."),
    "cat": (".........", "....2...2", "....2...2", ".........", "..kkk....", ".eekeek..", ".eEkEeek.", "..ekekk..", ".........",
            "22.......", "...22....", "222......", "...2....k", ".....kkkk"),
    "dragon": ("2.2.2.2..", ".2.2.2.2.", "2222.....", ".55522...", "..k55522.", "..keek555", "...keEkk.", "......k..", "2.2......",
               ".2.2.....", "2.2.2....", ".2.2.....", "kk.kk.kkk", "6k6kk6kk6"),
    "bug": (".........", "..kkk....", ".kkkkk...", "kkkkkkk..", "kkkkkkkk.", "kkkkkkkk.", "kkkkkkkk.", "kkkkkkk..", ".kkkkk..2",
            "..kkk..2.", "......2..", "...222...", "..2...2.2", "....2..2."),
    "knight": ("...2....2", "...2....2", "...2....2", "222222222", "666666666", "kkkkkkkk.", "kkkeEekk.", "222222222", ".........",
               "..k.k.k..", "..k.k.k..", "..k.k.k..", ".........", "222222222"),
    "smile": (".........", ".........", "...eee...", "..eEEEe..", ".ke...ek.", ".k.....k.", ".........", ".........", "kk.......",
              "kkk......", "k66kkkkkk", ".k666k666", "..kk66k66", "....kkkkk"),
}
# The boxes of a mask beyond its plate and jaw.
TUSK = (20, 0, 1, 4, 1)
BEAK, BEAK_TIP = (20, 0, 3, 3, 4), (36, 0, 2, 2, 3)
EAR, MUZZLE = (20, 0, 3, 3, 1), (20, 6, 4, 2, 1)
SNOUT, CHIN = (20, 0, 5, 3, 4), (20, 8, 4, 1, 4)
MANDIBLE, DOME = (20, 0, 1, 3, 1), (26, 0, 3, 4, 1)
RIDGE = (20, 0, 1, 8, 2)

# What is painted on a mask: the whole of it, or its left half as above. # is the paint, + more thinly laid.
MARKS = {
    "stripes": ("..##.##.##........", "..##.##.##........", "..##.##.##........", "...#.##.#.........", "...#.##.#.........",
                "...#..#.#.........", "...+..+.+.........", "...+..+.+.........", "...#..#.#.........", "...#.##.#.........",
                "..##.##.##........", "..##.##.##........", "...#.##.#.........", "...#..#.#........."),
    "tears": (".........", ".........", ".........", ".........", ".........", ".........", ".........", "...##....", "...##....",
              "...##....", "...##....", "...##....", "....#....", "....#...."),
    "flames": (".........", "........#", "........#", ".......##", ".......##", "#.......#", "#........", "##...#...", "##..##...",
               "###.##..#", "######.##", "#########", "#########", "+++++++++"),
    "star": ("............#.....", "............#.....", "...........###.....", "........#########..", ".........#######...",
             "..........#####....", "..........#####....", ".........###.###...", ".........#.....#...", "..................",
             "..................", "..................", "..................", ".................."),
    "spots": (".##...##.", "####..##.", ".##......", ".......#.", "##.......", "##.......", ".........", ".........", "#......##",
              "#..##..##", "..####...", "..####..#", "#..##....", "##......#"),
    "cross": ("........#", "........#", "........#", "....#####", "....#####", "........#", "........#", "........#", "........#",
              "........#", "........#", "........#", "........#", "........#"),
    "heart": ("..................", "..##..##..........", ".########.........", ".########.........", "..######..........",
              "...####...........", "....##............", "..................", "..................", "............#.#.....",
              "...........#####...", "...........#####...", "............###....", ".............#...."),
}


def whole(lines):
    return [line if len(line) > 9 else line + line[::-1] for line in lines]


def greyed(c):
    """Ivory as its wearer's own bone: the same lights and shades, in greys."""
    for row in c.rows:
        for x, (r, g, b, a) in enumerate(row):
            if a:
                light = min(255, (r * 30 + g * 59 + b * 11) * 104 // 10000)
                row[x] = (light, light, light, 255)
    return c


def put(c, part, face, lines, letters):
    x, y = corner(part, face)
    for down, line in enumerate(lines):
        for over, letter in enumerate(line):
            if letter in letters:
                c.put(x + over, y + down, letters[letter])


def mask(name):
    """A plate of bone over the face, a jaw under it, and what sticks out of it."""
    def draw():
        c = sheet(64, 32)
        cover(c, PLAYER_PLATE, bone(12))
        cover(c, PLAYER_PLATE, lambda s: pick(IVORY, s.light - 0.2), only=(BACK,))
        x, y = corner(PLAYER_PLATE, FRONT)
        carve(c, x, y, [line.replace("e", "k").replace("E", "k") for line in whole(FACES[name])], {})
        cover(c, PLAYER_JAW, bone(13, 0.10))
        x, y = corner(PLAYER_JAW, FRONT)
        teeth = {"knight": "....k..k..k...", "beak": "..............", "bug": "...k......k...", "smile": "..............",
                 "cat": "...6......6..."}.get(name, "..k..k..k..k..")
        carve(c, x, y, (teeth, teeth, "..............", "33333333333333"), {})
        for part in {"fang": (TUSK,), "beak": (BEAK, BEAK_TIP), "cat": (MUZZLE,), "dragon": (SNOUT, CHIN), "bug": (MANDIBLE,),
                     "knight": (RIDGE,)}.get(name, ()):
            cover(c, part, bone(14, 0.28))
        if name == "beak":
            put(c, BEAK, TOP, ("......", "......", "......", "......", ".k..k.", ".k..k.", "......", "......"), {"k": VOID})
        if name == "cat":
            # An ear is a flat triangle, dark inside, that stands on its lower edge.
            for face in (FRONT, BACK):
                put(c, EAR, face, ("..66..", "..65..", ".6225.", ".6225.", "622225", "622225"), {str(i): IVORY[i] for i in range(7)})
            put(c, MUZZLE, FRONT, ("..kkkk..", "...kk...", "........", ".22..22."), {"k": VOID, "2": IVORY[2]})
        if name == "dragon":
            put(c, SNOUT, FRONT, ("..........", ".kk....kk.", ".kk....kk.", "..........", "k6k6kk6k6k", "..........",), {"k": VOID, "6": IVORY[6]})
            for face in (LEFT, RIGHT):
                put(c, SNOUT, face, ("2.2.2.2.", ".2.2.2.2", "2.2.2.2.", "........", "6k6k6k6k", "........"),
                    {"k": VOID, "6": IVORY[6], "2": IVORY[2]})
        if name == "bug":
            cover(c, DOME, lambda s: VOID if (s.x + s.y) % 2 or s.face != FRONT else (40, 40, 46, 255))
        return greyed(c)
    draw.__name__ = name + "_mask"
    return draw


def holes(name):
    """The holes of a mask alone, over what is painted on it."""
    def draw():
        c = sheet(64, 32)
        put(c, PLAYER_PLATE, FRONT, whole(FACES[name]), {"k": VOID, "e": VOID, "E": VOID})
        return c
    draw.__name__ = name + "_holes"
    return draw


def eyes(name):
    """The light in its eyes, which the colour of its power is laid on."""
    def draw():
        c = sheet(64, 32)
        warm, hot = (176, 176, 176, 255), (255, 255, 255, 255)
        put(c, PLAYER_PLATE, FRONT, whole(FACES[name]), {"e": warm, "E": hot})
        if name == "bug":
            put(c, DOME, FRONT, ("......", ".e.e..", "..E.e.", ".e.E..", "..e.e.", "...e..", "......", "......"), {"e": warm, "E": hot})
        return c
    draw.__name__ = name + "_eyes"
    return draw


def marks(name):
    def draw():
        c = sheet(64, 32)
        x, y = corner(PLAYER_PLATE, FRONT)
        for down, line in enumerate(whole(MARKS[name])):
            for over, letter in enumerate(line):
                if letter == "#" or letter == "+" and scatter(over, down, 77) > 0.4:
                    c.put(x + over, y + down, pick(PALE, 0.95 - 0.02 * down - 0.2 * scatter(over, down, 78)))
        return c
    draw.__name__ = name + "_marks"
    return draw


def crack():
    """Where a blow has cracked any of the masks."""
    c = sheet(64, 32)
    x, y = corner(PLAYER_PLATE, FRONT)
    for over, down in ((13, 0), (13, 1), (12, 2), (11, 3), (12, 3), (11, 4), (10, 5), (11, 6), (11, 7), (12, 8), (11, 9), (10, 10), (10, 11),
                       (14, 3), (15, 4), (16, 4), (9, 6), (8, 7), (12, 9), (13, 10)):
        c.put(x + over, y + down, (34, 30, 36, 255))
    return c


# ---- the horns and the other bones

GLASSES = (40, 20, 9, 3, 0)


def bones():
    """Ringed bone, which any horn or spine takes its faces from; and the frames a mask may leave before the eyes."""
    c = sheet(64, 32)
    for y in range(c.height):
        for x in range(c.width):
            ring = (0.10, 0.04, 0, -0.16)[y % 4]
            c.put(x, y, pick(PALE, 0.78 + ring + 0.24 * (cloud(x, y, 4, 91, 128, 64) - 0.5) - (0.2 if scatter(x, y, 92) > 0.95 else 0)))
    for y in range(20 * FINE, 24 * FINE):
        for x in range(40 * FINE, 64 * FINE):
            c.put(x, y, CLEAR)
    put(c, GLASSES, FRONT, whole(("666666666", "6......65", "6......6.", "5......5.", ".5....5..", "..5555...")), {"6": PALE[6], "5": PALE[4]})
    return c


# ---- what hangs behind

WING, SPAR = (0, 0, 16, 10, 0), (32, 0, 16, 1, 1)
CLOAK, LOCKS, CAP = (0, 12, 10, 19, 0), (24, 12, 10, 12, 0), (0, 34, 9, 9, 6)
COLLAR, TAIL = (30, 34, 10, 2, 6), ((44, 12, 3, 3, 6), (44, 22, 2, 2, 6), (44, 31, 3, 3, 4))


def wing(s):
    """Skin between four fingers, scalloped at its edge, lighter towards the shoulder. Its root is on the right of the sheet."""
    u, v = s.u, s.v
    gap = u % 8
    if v > s.h - 3 - (gap - 4) * (gap - 4) // 3 and gap or v > 10 + u:
        return None
    return pick(HIDE, 0.9 if gap == 0 else 0.66 - 0.3 * v / s.h + 0.25 * (cloud(u, v, 4, 31, 256, 256) - 0.5) - (0.14 if gap == 1 else 0))


def cloak(s):
    """Torn cloth in folds."""
    u, v = s.u, s.v
    if v > s.h - 2 - 9 * scatter(u // 2, 3, 41) - 2 * scatter(u, 5, 42) or v > s.h // 2 and scatter(u // 2, v // 3, 43) > 0.95:
        return None
    fold = (0.14, 0.05, -0.05, -0.16, -0.04)[u % 5]
    return pick(HIDE, 0.72 + fold - 0.25 * v / s.h + 0.12 * (cloud(u, v, 4, 44, 256, 256) - 0.5))


def locks(s):
    """Hair in strands that end at their own length."""
    u, v = s.u, s.v
    if v > s.h - 1 - 11 * scatter(u // 2, 9, 51) - 2 * scatter(u, 7, 52):
        return None
    return pick(PALE, 0.72 + 0.5 * (cloud(u, v, 1, 53, 256, 256, 8) - 0.5) - 0.3 * v / s.h)


def cap(s):
    """The hair of the back of the head, which leaves the face out in front and ends in strands."""
    if s.face in (FRONT, BOTTOM) or s.face in (LEFT, RIGHT, BACK) and s.v > s.h - 1 - 6 * scatter(s.x // 2, 11, 55):
        return None
    return pick(PALE, s.light + 0.24 + 0.5 * (cloud(s.x, s.y, 1, 54, 256, 256, 8) - 0.5))


def behind():
    c = sheet(64, 64)
    cover(c, WING, wing, only=(FRONT,))
    cover(c, SPAR, lambda s: pick(HIDE, s.light + 0.3))
    cover(c, CLOAK, cloak, only=(FRONT,))
    cover(c, COLLAR, lambda s: pick(HIDE, s.light + 0.25 + (0.12, 0.02, -0.08, 0)[s.x % 4]))
    cover(c, LOCKS, locks, only=(FRONT,))
    cover(c, CAP, cap)
    for part in TAIL:
        cover(c, part, fur(HIDE, 61, 0.34))
    return c


# ---- the hides, and the bone that lies on them

# The player skin's boxes: each with the layer over it. What is drawn fits wide and slim arms alike.
SKIN = ((0, 0, 8, 8, 8), (32, 0, 8, 8, 8), (16, 16, 8, 12, 4), (16, 32, 8, 12, 4), (40, 16, 4, 12, 4), (40, 32, 4, 12, 4),
        (0, 16, 4, 12, 4), (0, 32, 4, 12, 4), (16, 48, 4, 12, 4), (0, 48, 4, 12, 4), (32, 48, 4, 12, 4), (48, 48, 4, 12, 4))
CHESTS, SHOULDERS, SHINS = SKIN[2:4], SKIN[4:6] + SKIN[10:], SKIN[6:10]
# An Adjuchas's, as in make_placeholders.py.
BODY, HEAD, LEG = (0, 0, 10, 9, 18), (56, 0, 7, 7, 6), (0, 27, 3, 10, 3)
BEAST = (BODY, HEAD, LEG, (12, 27, 2, 2, 12), (40, 27, 2, 2, 10))


def feathers(s):
    """Feathers in rows, each with a quill and a round end."""
    line = s.y // 6
    i, j = (s.x + 2 * (line % 2)) % 4, s.y % 6
    edge = -0.22 if j == 5 or j == 4 and i in (0, 3) else 0.10 if i == 1 else 0
    return pick(HIDE, s.light + 0.14 + edge + 0.16 * (scatter((s.x + 2 * (line % 2)) // 4, line, 71) - 0.5))


def stone(s):
    """Rock, with deep cracks."""
    a, b = noise(s, 8, 81), noise(s, 4, 82)
    return pick(HIDE, s.light + 0.16 + 0.3 * (b - 0.5) - (0.42 if abs(a - 0.5) < 0.035 else 0))


def skin(s):
    return hide(HIDE, 65, 0.24)(s)


HIDES = {"fur": fur(HIDE, 62), "scales": scales(HIDE, 63), "bones": skin, "feathers": feathers, "stone": stone}


def lighter(look, lift):
    def lifted(s):
        s.light += lift
        return look(s)
    return lifted


def bare():
    """Only the torn dark hide of a Hollow's forearms."""
    c, own = hollow_player(), sheet(64, 64)
    for y, row in enumerate(c.rows):
        for x, colour in enumerate(row):
            # The torn skin about a Hollow's hole is left to the hole's own sheet.
            if colour in HUSK and not (16 * FINE <= x < 40 * FINE and 16 * FINE <= y < 48 * FINE):
                own.put(x, y, HIDE[HUSK.index(colour)])
    return own


def player(name):
    def draw():
        c = sheet(64, 64)
        for part in SKIN:
            cover(c, part, lighter(HIDES[name], 0.08))
        return c
    draw.__name__ = name + "_hide"
    return draw


def claws():
    """The plate of bone on each of a Hollow's forearms, and its claws."""
    c = hollow_player()
    for row in c.rows:
        for x, colour in enumerate(row):
            if colour not in IVORY:
                row[x] = CLEAR
    return greyed(c)


def ribs():
    """Bone outside the body: claws, ribs and a breastbone, a spine, caps on the shoulders and plates down the shins."""
    c = claws()
    for part in CHESTS:
        x, y = corner(part, FRONT)
        for top in (2, 7, 12, 17):
            for over in range(1, 15):
                drop = (over - 7 if over > 7 else 8 - over) // 3
                for down in (0, 1):
                    if over not in (7, 8):
                        c.put(x + over, y + top + drop + down, PALE[5 - 2 * down])
        x, y = corner(part, BACK)
        for down in range(1, 22):
            for over in range(6, 10):
                if down % 4 < 3 and (over in (7, 8) or down % 4 == 1):
                    c.put(x + over, y + down, PALE[6 - down % 4])
    own = sheet(64, 64)
    for part in SHOULDERS:
        cover(own, part, lambda s: bone(15)(s) if s.face == TOP or s.v < 4 + (s.u % 3 == 1) else None, only=(TOP, RIGHT, LEFT, FRONT, BACK))
    for part in SHINS:
        cover(own, part, lambda s: bone(16)(s) if 10 <= s.v < 22 - abs(2 * s.u - 7) // 3 and 0 < s.u < 7 else None, only=(FRONT,))
    for y, row in enumerate(greyed(own).rows):
        for x, colour in enumerate(row):
            if colour[3]:
                c.put(x, y, colour)
    return c


def beast(name):
    """An Adjuchas in this hide, with a paler belly and the hole through its flank."""
    def draw():
        c = sheet(128, 64)
        look = HIDES.get(name, skin)
        for part in BEAST:
            cover(c, part, lighter(look, 0.06))
        cover(c, BODY, lambda s: pick(HIDE, 0.62 + 0.2 * (noise(s, 4, 66) - 0.5)), only=(BOTTOM,))
        for y in range(40, 48):
            for x in range(16, 24):
                if (x, y) not in ((16, 40), (23, 40), (16, 47), (23, 47)):
                    c.put(x, y, VOID)
        return c
    draw.__name__ = name + "_beast"
    return draw


def beast_bones(grown):
    """Its claws; and, if its bones are outside, its ribs and its spine too."""
    def draw():
        c = sheet(128, 64)
        cover(c, LEG, lambda s: bone(17)(s) if s.v >= s.h - 5 - 2 * (s.u % 3 == 1) else None, only=(RIGHT, FRONT, LEFT, BACK))
        cover(c, LEG, bone(17), only=(BOTTOM,))
        if grown:
            cover(c, BODY, lambda s: bone(18, 0.3)(s) if s.v < 14 and s.u % 6 in (1, 2) and 3 < s.u < 32 else None, only=(LEFT, RIGHT))
            cover(c, BODY, lambda s: bone(18, 0.3)(s) if 7 < s.u < 12 and s.v % 4 < 3 or s.v % 4 == 1 and 5 < s.u < 14 else None, only=(TOP,))
        return greyed(c)
    draw.__name__ = "beast_ribs" if grown else "beast_claws"
    return draw


TEXTURES = {"entity/own_hollow/" + name + ".png": draw for name, draw in {
    **{"mask/" + name: mask(name) for name in FACES},
    **{"mask/" + name + "_holes": holes(name) for name in FACES},
    **{"mask/" + name + "_eyes": eyes(name) for name in FACES},
    **{"marks/" + name: marks(name) for name in MARKS},
    "crack": crack, "bone": bones, "behind": behind,
    "hide/bare": bare, "hide/claws": claws, "hide/ribs": ribs,
    **{"hide/" + name: player(name) for name in HIDES},
    "beast/bare": beast("bare"), "beast/claws": beast_bones(False), "beast/ribs": beast_bones(True),
    **{"beast/" + name: beast(name) for name in HIDES},
}.items()}
