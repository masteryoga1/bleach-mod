"""The little spirits (see SpiritPetModel): a flame, a kitten, a fox, a Hollow's pup, a sparrow and a toad of embers, each on a
sheet of its own, drawn two pixels to the model's one. Each has three: awake, its eyes shut, and what shines of it in the dark.
Their ribbon is grey, for the game to tint. And the bubble that says what one would love to eat.
"""
import math

from hollows import BACK, BOTTOM, BONE, FINE, FRONT, LEFT, RIGHT, TOP, bone, corner, cover, fur, hide, hole, noise, sheet
from paint import Canvas, mix, pick, scatter, tones

RIBBON = [(40, 0, 5, 5, 1), (40, 6, 2, 2, 1), (48, 6, 1, 2, 2)]
CLOTH = tones("8a8a8a", "a8a8a8", "c4c4c4", "dcdcdc", "f0f0f0", "ffffff")
BLACK, SHINE = (18, 15, 24, 255), (255, 255, 255, 255)
BLUSH = (244, 150, 150, 255)

HEAD, EAR, MUZZLE, LEG = (0, 0, 6, 5, 5), (22, 0), (28, 0, 2, 2, 2), (22, 4, 2, 3, 2)
BODY = (0, 10, 4, 4, 6)
TAIL = (20, 10)

COAL = tones("14131c", "1e1d29", "2a2938", "383749", "4a495f", "626179")
MILK = tones("a7a3b0", "c3bfc9", "dbd8de", "ecebee", "f8f8fa", "ffffff")
GOLD = tones("8a5a12", "bd8620", "e6b53a", "f8d862", "fff0a6")
SNOW = tones("a9a2b3", "c6c0cc", "ded9e1", "eeebf0", "f9f8fb", "ffffff")
RED = tones("8f2a22", "b43a2c", "d6523a", "ee7350")
SPIRIT = tones("1d5f9c", "2f86c9", "58b2ea", "8ed7fa", "c6f1ff", "f2fdff")
STORM = tones("23242f", "30323f", "3f4252", "525669", "696e84", "858ba1")
BARK = tones("4d2f1c", "68412a", "855738", "a2704a", "bd8c62", "d6ab82")
OAT = tones("a8906f", "c4ae8c", "dcc9a9", "ecdec3", "f7efdc", "fffaee")
BEAK = tones("6b5330", "8c6e3f", "b08d52", "cfae70")
ROCK = tones("191519", "262025", "352d32", "463c41", "5a4e52", "736468")
EMBER = tones("a62a0c", "d84a12", "f57a1e", "ffab3c", "ffd873", "fff3bd")


def draw(c, part, face, lines, colours, down=0, over=0):
    """Draws letters on a face of a box, one to a pixel; a dot leaves what is there."""
    x0, y0 = corner(part, face)
    for v, text in enumerate(lines):
        for u, letter in enumerate(text):
            if letter in colours:
                c.put(x0 + over + u, y0 + down + v, colours[letter])


def ribbon(c):
    for part in RIBBON:
        cover(c, part, lambda s: pick(CLOTH, s.light + 0.3 + 0.16 * (noise(s, 2, 41) - 0.5)))


def eyes(c, shut, iris, down=2, lid=None, bright=False):
    """Two great eyes on a head twelve pixels wide: dark with a little of their colour, or bright about a dark slit, for a dark
    face. Or the two bows of eyes that are shut."""
    lid = lid or BLACK
    if shut:
        draw(c, HEAD, FRONT, [".l.l....l.l.", "..l......l.."], {"l": lid}, down + 2)
        return
    one = ["iii", "wki", "iki", "iii"] if bright else ["kkk", "wkk", "kkk", "iii"]
    draw(c, HEAD, FRONT, [".%s....%s." % (row, row) for row in one], {"k": BLACK, "w": SHINE, "i": iris}, down)


def beast(ear, tail, coat, belly, paw):
    """One on four paws: its coat, paler under it and on its paws."""
    c = sheet(64, 32)
    cover(c, HEAD, coat)
    cover(c, BODY, coat)
    cover(c, BODY, belly, only=(BOTTOM,))
    cover(c, MUZZLE, belly)
    cover(c, EAR + ear + (1,), coat)
    cover(c, TAIL + tail, coat)
    cover(c, LEG, lambda s: paw(s) if s.v >= s.h - 2 or s.face == BOTTOM else coat(s), only=(RIGHT, FRONT, LEFT, BACK, BOTTOM))
    ribbon(c)
    return c


def nose(c, colour):
    draw(c, MUZZLE, FRONT, [".nn.", ".nn.", "m..m", ".mm."], {"n": colour, "m": (92, 62, 72, 255)})
    draw(c, MUZZLE, TOP, [".nn."], {"n": colour}, 3)


def tip(s, share):
    """Whether a pixel of a tail lies in its last share, by a ragged line. The tail runs along the box's depth."""
    if s.face == BACK:
        return True
    along = (s.h - 1 - s.v) / s.h if s.face in (TOP, BOTTOM) else (s.w - 1 - s.u) / s.w if s.face == RIGHT else s.u / s.w
    return s.face != FRONT and along + 0.12 * (scatter(s.x // 2, s.y // 2, 77) - 0.5) > 1 - share


def tipped(look, row, share):
    return lambda s: pick(row, s.light + 0.35) if tip(s, share) else look(s)


def kitten(shut):
    coat, milk = fur(COAL, 11, 0.3), fur(MILK, 12, 0.2)
    c = beast((2, 2), (1, 1, 6), coat, milk, milk)
    draw(c, EAR + (2, 2, 1), FRONT, ["....", ".pp.", "pppp", "pppp"], {"p": (226, 140, 158, 255)})
    cover(c, TAIL + (1, 1, 6), tipped(coat, SPIRIT, 0.34))
    draw(c, HEAD, FRONT, ["w..w", "wwww", "wwww", "wwww"], {"w": MILK[3]}, 6, 4)
    eyes(c, shut, GOLD[3], lid=MILK[1], bright=True)
    draw(c, HEAD, FRONT, ["bb........bb"], {"b": BLUSH}, 7)
    nose(c, (232, 128, 142, 255))
    bell = (40, 12, 2, 2, 2)
    cover(c, bell, lambda s: pick(GOLD, s.light + 0.28))
    draw(c, bell, FRONT, ["....", "kkkk", ".kk.", ".kk."], {"k": GOLD[0]})
    return c


def fox(shut):
    coat, snow = fur(SNOW, 21, 0.22), fur(SNOW, 22, 0.1)
    c = beast((2, 3), (3, 3, 6), coat, snow, lambda s: pick(RED, s.light + 0.2))
    draw(c, EAR + (2, 3, 1), FRONT, ["rrrr", "rrrr", "rppr", ".pp.", ".pp."], {"r": RED[2], "p": (240, 178, 176, 255)})
    for face in (TOP, RIGHT, LEFT, BACK):
        draw(c, EAR + (2, 3, 1), face, ["rrrr", "rrrr", "r..r"], {"r": RED[1]})
    cover(c, TAIL + (3, 3, 6), tipped(coat, SPIRIT, 0.36))
    eyes(c, shut, SPIRIT[2], lid=(120, 46, 44, 255))
    # What a shrine's fox wears: a mark on its brow and two strokes on each cheek.
    draw(c, HEAD, FRONT, [".....rr....."], {"r": RED[2]}, 0)
    draw(c, HEAD, FRONT, ["....rrrr....", ".....rr....."], {"r": RED[2]}, 1)
    draw(c, HEAD, FRONT, ["rr........rr", "............", "rr........rr"], {"r": RED[2]}, 7)
    draw(c, HEAD, TOP, [".....rr....."] * 3, {"r": RED[2]}, 7)
    nose(c, (52, 38, 50, 255))
    return c


def pup(shut):
    coat = fur(STORM, 31, 0.4)
    c = beast((1, 2), (2, 2, 6), coat, fur(STORM, 33, 0.2), lambda s: pick(STORM, s.light - 0.2))
    mask = bone(3, 0.30)
    cover(c, HEAD, mask, only=(FRONT,))
    cover(c, HEAD, lambda s: mask(s) if s.v >= s.h - (5 if 2 < s.u < 9 else 3) else None, only=(TOP,))
    cover(c, HEAD, lambda s: mask(s) if s.u >= s.w - (4 if s.v < 6 else 3) else None, only=(RIGHT,))
    cover(c, HEAD, lambda s: mask(s) if s.u < (4 if s.v < 6 else 3) else None, only=(LEFT,))
    cover(c, MUZZLE, mask)
    eyes(c, shut, (255, 196, 60, 255), lid=(74, 60, 66, 255))
    draw(c, HEAD, FRONT, [".r.........."] * 2, {"r": RED[1]}, 0)
    draw(c, HEAD, FRONT, [".r.........."] * 2, {"r": RED[1]}, 6)
    nose(c, (46, 34, 44, 255))
    draw(c, HEAD, FRONT, [".t.t....t.t."], {"t": BONE[2]}, 9)
    x, y = corner(BODY, TOP)
    hole(c, x + 2, y + 4, 4, 4)
    return c


def wisp(shut):
    """A soul's flame: pale at its heart, blue at its edges, seen through a little."""
    c = sheet(64, 32)
    def flame(lift, alpha=236):
        def look(s):
            edge = max(abs(2 * s.u + 1 - s.w) / s.w, 0.8 * abs(2 * s.v + 1 - s.h) / s.h)
            lick = 0.22 * (noise(s, 4, 51, 2) - 0.5)
            r, g, b, _ = pick(SPIRIT, 0.92 + lift - 0.42 * edge * edge + lick)
            return r, g, b, alpha
        return look
    cover(c, (0, 0, 6, 6, 6), flame(0.0))
    cover(c, (24, 0, 4, 3, 4), flame(-0.14, 214))
    cover(c, (24, 7, 2, 3, 2), flame(-0.26, 190))
    cover(c, (32, 7, 1, 2, 2), flame(-0.10, 214))
    cover(c, (0, 12, 4, 2, 4), flame(-0.16, 206))
    cover(c, (16, 12, 2, 2, 2), flame(-0.30, 180))
    head, ink = (0, 0, 6, 6, 6), (22, 44, 92, 255)
    if shut:
        draw(c, head, FRONT, ["..l.l..l.l..", "...l....l..."], {"l": ink}, 5)
    else:
        draw(c, head, FRONT, ["..kkk..kkk..", "..wwk..wwk..", "..wkk..wkk..", "..kkk..kkk..", "..kik..kik.."], {"k": ink, "w": SHINE, "i": SPIRIT[2]}, 3)
    draw(c, head, FRONT, ["bb..m..m..bb", ".....mm....."], {"b": (248, 170, 190, 255), "m": ink}, 8)
    ribbon(c)
    return c


def sparrow(shut):
    c = sheet(64, 32)
    head, body, wing, tail = (0, 0, 5, 5, 5), (0, 10, 4, 4, 5), (0, 20, 1, 3, 5), (18, 10, 3, 1, 4)
    cap, oat = fur(BARK, 61, 0.24, 2), fur(OAT, 62, 0.16, 2)
    cover(c, head, oat)
    cover(c, head, cap, only=(TOP, BACK))
    cover(c, head, lambda s: cap(s) if s.v < 4 - (s.face == FRONT) else None, only=(RIGHT, FRONT, LEFT))
    cover(c, body, oat)
    cover(c, body, lambda s: pick(BARK, s.light + (0.18 if s.v % 4 < 2 else -0.06)), only=(TOP,))
    cover(c, body, lambda s: cap(s) if s.v < 3 else None, only=(RIGHT, LEFT, BACK))
    # A wing's long feathers, with the pale bar across them.
    def feathers(s):
        if s.face not in (RIGHT, LEFT):
            return pick(BARK, s.light)
        back = s.w - 1 - s.u if s.face == RIGHT else s.u
        if back == 3:
            return OAT[4]
        return pick(BARK, s.light + (0.22 if back < 3 else 0.12 if s.v % 2 == 0 else -0.18))
    cover(c, wing, feathers)
    cover(c, tail, lambda s: pick(BARK, s.light + (0.1 if s.u % 2 else -0.14)))
    cover(c, (28, 0, 2, 1, 2), lambda s: pick(BEAK, s.light + 0.2))
    cover(c, (22, 4, 1, 2, 1), lambda s: pick(BEAK, s.light + 0.1))
    cheek = {"k": BLACK, "w": SHINE, "c": (92, 62, 52, 255), "b": (246, 168, 150, 255), "l": BARK[0]}
    if shut:
        draw(c, head, FRONT, [".ll....ll."], cheek, 5)
    else:
        draw(c, head, FRONT, [".kk....kk.", ".wk....wk.", ".kk....kk."], cheek, 4)
    draw(c, head, FRONT, ["bb......bb"], cheek, 7)
    draw(c, head, RIGHT, [".cc.", "cccc", ".cc."], cheek, 5, 4)
    draw(c, head, LEFT, [".cc.", "cccc", ".cc."], cheek, 5, 2)
    draw(c, body, FRONT, ["..ss..", ".ssss.", "..ss.."], {"s": SPIRIT[3]}, 4, 1)
    ribbon(c)
    return c


TOAD_HEAD, TOAD_BODY, TOAD_EYE = (0, 0, 7, 5, 5), (0, 11, 6, 3, 6), (28, 4, 2, 2, 2)
TOAD_FORE, TOAD_HIND = (24, 11, 2, 2, 2), (24, 16, 2, 3, 4)


def crack(s):
    """How hot the seam between two lumps of a toad's rock is here, 0 for none: where a slow noise crosses its middle."""
    near = abs(noise(s, 4, 71) - 0.5)
    return 0 if s.face == BOTTOM or near > 0.055 else 1 - near / 0.055


def toad(shut):
    c = sheet(64, 32)
    stone = hide(ROCK, 72, 0.5)
    for part in (TOAD_HEAD, TOAD_BODY, TOAD_FORE, TOAD_HIND, TOAD_EYE):
        cover(c, part, lambda s: pick(EMBER, 0.25 + 0.6 * crack(s)) if crack(s) else stone(s))
    cover(c, TOAD_HEAD, lambda s: stone(s) if s.v < 5 else pick(OAT, s.light - 0.25) if s.v > 5 else None, only=(FRONT,))
    cover(c, TOAD_BODY, lambda s: pick(OAT, s.light + 0.1), only=(BOTTOM,))
    draw(c, TOAD_HEAD, FRONT, ["..n........n..", "k............k", "kkkkkkkkkkkkkk"], {"k": ROCK[0], "n": ROCK[0]}, 3)
    draw(c, TOAD_HEAD, FRONT, ["bb..........bb"], {"b": (246, 142, 110, 255)}, 6)
    if shut:
        draw(c, TOAD_EYE, FRONT, ["....", "....", "llll"], {"l": ROCK[0]})
    else:
        draw(c, TOAD_EYE, FRONT, ["eeee", "ewke", "ekke", "eeee"], {"e": EMBER[4], "k": BLACK, "w": SHINE})
    ribbon(c)
    return c


def sheen(row, *parts):
    """A sheet with the tips of these tails alight, and nothing else."""
    def draw_sheen():
        c = sheet(64, 32)
        for part in parts:
            cover(c, part, lambda s: dim(pick(row, s.light + 0.35), 0.7) if tip(s, 0.35) else None)
        return c
    return draw_sheen


def dim(colour, share):
    return mix((0, 0, 0, 255), colour, share)


def pup_glow():
    """A faint ring about the hole in its back."""
    c = sheet(64, 32)
    x, y = corner(BODY, TOP)
    for over in range(-1, 5):
        for down in range(-1, 5):
            edge = over in (-1, 4), down in (-1, 4)
            if edge[0] != edge[1]:
                c.put(x + 2 + over, y + 4 + down, dim((196, 96, 255, 255), 0.55))
    return c


def sparrow_glow():
    c = sheet(64, 32)
    draw(c, (0, 10, 4, 4, 5), FRONT, ["..ss..", ".ssss.", "..ss.."], {"s": dim(SPIRIT[2], 0.8)}, 4, 1)
    return c


def toad_glow():
    c = sheet(64, 32)
    for part in (TOAD_HEAD, TOAD_BODY, TOAD_FORE, TOAD_HIND):
        cover(c, part, lambda s: dim(pick(EMBER, 0.2 + 0.6 * crack(s)), 0.85) if crack(s) else None, only=(TOP, RIGHT, LEFT, BACK))
    return c


def temari():
    """A ball of wool wound with thread: a flower of eight petals in gold and white on red, with a blue band about it."""
    c = Canvas(16, 16)
    red, gold, white, blue = tones("8e1f35", "b52a43", "d63c55", "ee6478"), tones("b98a2a", "e0b040", "f8d870"), tones("cfc8d8", "ffffff"), tones("274c8f", "3b6dbd", "6a9be0")
    for y in range(16):
        for x in range(16):
            over, down = x - 7.5, y - 7.5
            far = (over * over + down * down) ** 0.5
            if far > 7.4:
                continue
            light = 0.62 - 0.05 * (over + down) - (0.25 if far > 6.5 else 0)
            turn = math.atan2(down, over) * 8 / math.pi
            petal = abs((turn + 0.5) % 2 - 1)
            row = blue if 5.2 < far <= 6.4 else gold if far < 1.3 or petal < 0.34 and far < 5.2 else white if petal < 0.62 and far < 4.2 else red
            c.put(x, y, pick(row, light))
    return c


BUBBLE = [(15.5, 9.5, 7.6), (9.0, 11.5, 6.4), (22.0, 11.5, 6.4), (11.0, 15.5, 5.6), (20.0, 15.5, 5.6), (15.5, 16.5, 5.6)]
BUBBLE_TRAIL = [(14.5, 25.0, 2.6), (17.5, 29.5, 1.7)]


def bubble():
    """A thought: a cloud with two small ones under it."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            deep = max(r - ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 for cx, cy, r in BUBBLE + BUBBLE_TRAIL)
            if deep >= 0:
                c.put(x, y, (112, 124, 158, 255) if deep < 1 else (214, 224, 242, 255) if deep < 1.9 else (252, 253, 255, 255))
    return c


def both(name, make):
    """A kind's two sheets, with names of their own for the check to tell."""
    def awake():
        return make(False)

    def blink():
        return make(True)
    awake.__name__, blink.__name__ = name, name + "_blink"
    return {"entity/pet/%s.png" % name: awake, "entity/pet/%s_blink.png" % name: blink}


TEXTURES = {
    **both("wisp", wisp), **both("cat", kitten), **both("fox", fox), **both("pup", pup), **both("sparrow", sparrow), **both("toad", toad),
    "entity/pet/cat_glow.png": sheen(SPIRIT, TAIL + (1, 1, 6)),
    "entity/pet/fox_glow.png": sheen(SPIRIT, TAIL + (3, 3, 6)),
    "entity/pet/pup_glow.png": pup_glow,
    "entity/pet/sparrow_glow.png": sparrow_glow,
    "entity/pet/toad_glow.png": toad_glow,
    "entity/pet/bubble.png": bubble,
    "item/temari.png": temari,
}
