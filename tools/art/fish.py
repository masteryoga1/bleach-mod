"""The spirit fish, each seen from its side with its head to the left, as a picture twice as fine as other things in the bag: the same one is in
the hand, on the page of fish and, swimming, in a tank. And the rod they are caught with. They are named as in SpiritFish.java."""
import json

from paint import Canvas, art, mix, pick, scatter, tones

SIZE = 32
INK, EYE, SHINE = tones("15121c")[0], tones("0c0a12")[0], tones("ffffff")[0]


def rgb(code):
    return tones(code)[0]


class Fish(Canvas):
    """A fish as it is put together: shapes laid one over another, and a dark line about the whole at the end."""

    def __init__(self):
        super().__init__(SIZE, SIZE)
        self.glows = set()

    def poly(self, points, paint):
        """Fills the shape between these points, in order, with a colour or what paint(x, y) says."""
        for y in range(SIZE):
            for x in range(SIZE):
                px, py, inside = x + 0.5, y + 0.5, False
                for (ax, ay), (bx, by) in zip(points, points[1:] + points[:1]):
                    if (ay > py) != (by > py) and px < (bx - ax) * (py - ay) / (by - ay) + ax:
                        inside = not inside
                if inside:
                    self.put(x, y, paint(x, y) if callable(paint) else paint)

    def oval(self, cx, cy, rx, ry, paint):
        for y in range(SIZE):
            for x in range(SIZE):
                if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1.0:
                    self.put(x, y, paint(x, y) if callable(paint) else paint)

    def line(self, x0, y0, x1, y1, colour, thin=False):
        """A line; a thin one keeps its colour, where the edge would leave nothing of it."""
        steps = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(steps + 1):
            at = (int(x0 + (x1 - x0) * i / steps + 0.5), int(y0 + (y1 - y0) * i / steps + 0.5))
            self.put(*at, colour)
            if thin:
                self.glows.add(at)

    def dots(self, colour, *places):
        for x, y in places:
            self.put(x, y, colour)

    def eye(self, x, y, white="f4f4f6", big=True):
        """An eye two pixels wide, or three with its white about it."""
        if big:
            self.rect(x - 1, y - 1, x + 2, y + 2, rgb(white))
            self.rect(x - 1, y, x + 1, y + 2, EYE)
            self.put(x - 1, y, SHINE)
        else:
            self.rect(x, y, x + 2, y + 2, EYE)
            self.put(x, y, SHINE)

    def finished(self, edge=0.62):
        """With its edge: what lies beside nothing is darkened, so that it stands out on any ground."""
        full = [[self.rows[y][x][3] > 0 for x in range(SIZE)] for y in range(SIZE)]
        out = [row[:] for row in self.rows]
        for y in range(SIZE):
            for x in range(SIZE):
                if full[y][x] and (x, y) not in self.glows and any(not (0 <= x + i < SIZE and 0 <= y + j < SIZE and full[y + j][x + i]) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    out[y][x] = mix(self.rows[y][x], INK, edge)
        self.rows = out
        return self


def skin(row, top, bottom, seed=0, rough=0.16, belly=None, line=0.62):
    """Light above and dark below, a little uneven; the belly in tones of its own."""
    def paint(x, y):
        down = (y + 0.5 - top) / (bottom - top)
        light = 0.92 - 0.62 * down + rough * (scatter(x, y, 900 + seed) - 0.5)
        return pick(belly, light + 0.35) if belly and down > line else pick(row, light)
    return paint


def rays(row, seed=0):
    """A fin: stripes along it."""
    return lambda x, y: pick(row, 0.75 if (x + y + seed) % 3 else 0.35)


def scales(paint, row, step=4):
    """The same with an arc of a darker tone here and there, as scales."""
    def over(x, y):
        return mix(paint(x, y), row[0], 0.45) if (x + (y // 2 % 2) * (step // 2)) % step == 0 and y % 2 == 0 else paint(x, y)
    return over


# ---- Karakura Town's river ----

def lamp_minnow():
    """Small and grey-blue, with a street lamp on its brow."""
    f, blue, fin = Fish(), tones("2c4468", "3c5c88", "5480ac", "78a8cc", "a8d0e6"), tones("3c5c88", "78a8cc")
    f.poly([(22, 17), (29, 12), (27, 18), (29, 24)], rays(fin))
    f.poly([(13, 13), (18, 9), (20, 14)], rays(fin, 1))
    f.oval(15.5, 18, 8.5, 5.2, skin(blue, 12.8, 23.2, 1, belly=tones("a8c4d4", "d4e4ec", "f2f8fa")))
    f.poly([(14, 19), (19, 19), (18, 23)], rays(fin))
    f.eye(10, 17)
    f.dots(rgb("2c4468"), (7, 20), (8, 21))
    # The lamp on its stalk, and its light.
    f.line(11, 12, 10, 8, INK)
    f.line(10, 8, 7, 7, INK)
    for x, y, share in ((4, 7, 0.55), (8, 9, 0.55), (4, 9, 0.5), (8, 7, 0.5), (6, 11, 0.5)):
        f.put(x, y, mix(rgb("ffe27a"), rgb("ffb52e"), share))
    f.rect(5, 7, 8, 10, rgb("fff3b0"))
    f.put(6, 8, SHINE)
    f.glows = {(x, y) for x in range(3, 9) for y in range(6, 12)}
    return f.finished()


def bunny_puffer():
    """A round white puffer whose two fins stand up like a rabbit's ears."""
    f, white, pink = Fish(), tones("b8aebc", "d8d0da", "eee8ee", "fcfafc", "ffffff"), tones("e07a9c", "f8b0c6")
    for dx in (0, 6):
        f.poly([(12 + dx, 13), (11 + dx, 6), (12 + dx, 2), (15 + dx, 2), (16 + dx, 7), (16 + dx, 13)], white[2])
        f.poly([(13 + dx, 12), (12.5 + dx, 6), (13 + dx, 4), (14.5 + dx, 4), (15 + dx, 7), (15 + dx, 12)], pink[1])
    f.poly([(24, 19), (30, 15), (29, 20), (30, 25)], rays(pink))
    f.oval(15.5, 20, 10, 9, skin(white, 11, 29, 2))
    f.poly([(16, 20), (21, 18), (21, 24)], rays(pink, 1))
    f.eye(9, 18, big=False)
    f.rect(10, 21, 12, 23, pink[1])
    f.dots(rgb("6c5864"), (5, 21), (6, 22), (7, 21))
    f.dots(white[0], (14, 27), (18, 26), (12, 14), (20, 14), (23, 20))
    return f.finished(0.5)


def taiyaki_fish():
    """Brown as a cake out of the iron, and nobody knows whether it is one."""
    f, cake, crust = Fish(), tones("a05a1c", "c07a2c", "d89640", "ecb35c", "f8cc7c"), tones("7c4214", "a05a1c", "c07a2c")
    f.poly([(21, 17), (29, 9), (30, 13), (28, 17), (30, 21), (29, 25)], lambda x, y: pick(cake, 0.7 if (y // 2) % 2 else 0.35))
    f.poly([(11, 12), (15, 7), (21, 9), (21, 13)], lambda x, y: pick(cake, 0.65 if (x // 2) % 2 else 0.3))
    f.oval(13.5, 17, 10.5, 7, skin(cake, 10, 24, 3))
    # Its scales, as the iron presses them.
    for y in range(12, 23):
        for x in range(12, 23):
            if f.get(x, y)[3] and (x + y) % 4 == 0 and (x - y) % 4 == 0:
                f.rect(x, y, x + 2, y + 1, crust[1])
                f.put(x, y + 1, crust[1])
    f.line(10, 11, 11, 16, crust[0])
    f.line(11, 16, 10, 22, crust[0])
    f.poly([(12, 18), (17, 19), (14, 23)], crust[2])
    f.eye(6, 15, "fff0c8")
    f.line(3, 19, 6, 20, crust[0])
    f.dots(rgb("ffe8b4"), (8, 11), (9, 11), (14, 11), (15, 11))
    return f.finished()


def king_catfish():
    """The river's king: dark, broad in the head, with long whiskers and a little crown."""
    f, slate, gold = Fish(), tones("1c2430", "2a3646", "3c4c60", "54687e", "7890a4"), tones("a86c10", "e0a024", "fcd75a", "fff2a4")
    f.poly([(23, 18), (30, 11), (31, 17), (30, 25)], rays(slate[1:4]))
    f.poly([(14, 12), (20, 7), (23, 14)], rays(slate[1:4], 1))
    f.poly([(14, 23), (26, 22), (24, 27), (17, 26)], rays(slate[1:4], 2))
    f.poly([(1, 17), (4, 12), (10, 10), (17, 11), (25, 15), (26, 19), (20, 24), (10, 25), (4, 23)], skin(slate, 10, 25, 4, belly=tones("8c8a7c", "b4b09c", "d4d0bc"), line=0.72))
    f.eye(7, 15, "fcd75a", big=False)
    f.line(1, 20, 7, 21, INK)
    for tip in (((2, 21), (0, 26)), ((5, 22), (4, 29)), ((8, 22), (10, 29))):
        f.line(*tip[0], *tip[1], slate[3], True)
    f.line(1, 16, 0, 9, slate[3], True)
    # The crown, a bit to one side.
    f.poly([(6, 11), (5, 5), (8, 8), (10, 4), (12, 8), (15, 5), (14, 11)], lambda x, y: pick(gold, 0.9 - 0.12 * (y - 4)))
    f.dots(rgb("e23a48"), (10, 9))
    f.dots(rgb("58b8e8"), (7, 9), (13, 9))
    for x, y in ((18, 15), (21, 17), (15, 17), (23, 19), (18, 20)):
        f.put(x, y, slate[0])
    return f.finished(0.5)


# ---- The Human World's other waters ----

def wisp_sardine():
    """A pale little fish with the flame of a soul at its tail."""
    f, pale = Fish(), tones("5f9fd0", "86c0e6", "aedcf4", "d4f0fc", "f4fcff")
    for points, colour in (([(20, 18), (26, 10), (26, 14), (31, 12), (28, 17), (31, 22), (26, 21), (25, 25)], "4a94ff"), ([(20, 18), (25, 13), (25, 16), (28, 16), (26, 18), (27, 21), (24, 20)], "7cc0ff"), ([(20, 18), (24, 16), (25, 18), (23, 20)], "e4f8ff")):
        f.poly(points, rgb(colour))
    f.glows = {(x, y) for x in range(21, 32) for y in range(8, 27)}
    f.poly([(11, 14), (15, 11), (17, 15)], rays(pale[:3]))
    f.poly([(3, 18), (8, 14), (15, 13.5), (23, 17), (23, 19), (15, 22.5), (8, 22)], skin(pale, 13, 23, 5))
    f.dots(rgb("3f76b4"), (11, 16), (14, 16), (17, 17), (20, 18))
    f.eye(7, 17, big=False)
    f.line(10, 15, 10, 20, pale[1])
    f.poly([(12, 19), (16, 19), (14, 22)], rays(pale[:3]))
    return f.finished(0.45)


def clover_carp():
    """Green as a meadow, with clover leaves for fins."""
    f, green, leaf = Fish(), tones("2c5a24", "44802f", "66a640", "92c95c", "c4e68c"), tones("1f6a2c", "35903c", "58b452")

    def clover(cx, cy, r):
        for dx, dy in ((0, -1), (-1, 0.45), (1, 0.45)):
            f.oval(cx + dx * r * 0.8, cy + dy * r * 0.8, r, r, lambda x, y: pick(leaf, 0.85 if (x + y) % 3 else 0.5))
    clover(26, 17, 3.3)
    clover(14, 9, 2.6)
    f.oval(14, 18, 10.5, 7, scales(skin(green, 11, 25, 6, belly=tones("a8b878", "d4dca0", "f0f2cc")), green))
    clover(16, 21, 1.9)
    f.eye(8, 16)
    f.line(3, 20, 6, 20, green[0])
    f.line(11, 13, 12, 17, green[0])
    f.line(12, 17, 11, 22, green[0])
    return f.finished()


def moon_bream():
    """Round and silver as the full moon, with its dark spots; it shines."""
    f, moon, night = Fish(), tones("8c94b8", "b4bcd8", "d8def0", "f0f4fc", "ffffff"), tones("2c3468", "46509a", "6c78c4")
    f.poly([(22, 17), (30, 8), (28, 17), (30, 26)], rays(night))
    f.poly([(7, 9), (14, 3), (22, 6), (23, 12)], rays(night, 1))
    f.poly([(9, 25), (15, 30), (22, 26), (22, 22)], rays(night, 2))
    f.oval(13.5, 17, 10.5, 10, skin(moon, 7, 27, 7, rough=0.1))
    for cx, cy, r in ((16, 12, 2.2), (19, 19, 1.7), (14, 22, 1.8), (11, 13, 1.1), (20, 15, 1.0)):
        f.oval(cx, cy, r, r, moon[1])
        f.oval(cx + 0.4, cy + 0.4, r * 0.6, r * 0.6, moon[0])
    f.poly([(13, 17), (18, 17), (16, 21)], rays(night))
    f.eye(7, 15, big=False)
    f.line(4, 19, 6, 20, night[0])
    f.dots(rgb("fff2a4"), (26, 4), (30, 3), (3, 5))
    f.glows = {(26, 4), (30, 3), (3, 5)}
    return f.finished(0.55)


def storm_marlin():
    """Long and blue, a bolt of lightning on its side and its bill a spear."""
    f, blue, bolt = Fish(), tones("14224c", "1e3878", "2c54a8", "4a80d4", "86b8f0"), tones("f0b62c", "ffe45c", "fffbc8")
    f.poly([(24, 17), (30, 8), (28, 17), (31, 27), (25, 20)], rays(blue[1:4]))
    f.poly([(10, 14), (11, 4), (15, 7), (17, 5), (19, 9), (21, 8), (23, 15)], rays(blue[1:4], 1))
    f.poly([(14, 21), (18, 27), (20, 21)], rays(blue[1:4]))
    f.poly([(0, 17.2), (8, 15), (15, 13), (25, 16), (26, 19), (15, 23), (8, 20), (0, 18.4)], skin(blue, 13, 23, 8, belly=tones("a4b8d4", "ccdcee", "f0f6fc"), line=0.66))
    f.line(0, 17, 6, 17, rgb("c6d4ea"))
    for a, b in (((11, 17), (14, 15)), ((14, 15), (14, 18)), ((14, 18), (18, 16)), ((18, 16), (18, 19)), ((18, 19), (23, 17))):
        f.line(*a, *b, bolt[1])
    f.dots(bolt[2], (14, 16), (18, 17), (11, 17))
    f.eye(8, 16, big=False)
    f.line(28, 3, 26, 6, bolt[1])
    f.line(26, 6, 28, 6, bolt[1])
    f.line(28, 6, 26, 9, bolt[1])
    f.glows = {(x, y) for x in range(25, 29) for y in range(3, 8)}
    return f.finished()


# ---- Soul Society ----

def paper_fish():
    """Folded from one sheet of paper, like a crane."""
    f, sheet = Fish(), tones("a8b4c4", "c8d2de", "e6ecf2", "ffffff")
    f.poly([(21, 17), (30, 7), (30, 17)], sheet[3])
    f.poly([(21, 17), (30, 17), (30, 27)], sheet[0])
    f.poly([(9, 13), (17, 5), (21, 14)], sheet[1])
    f.poly([(2, 18), (13, 9), (24, 17)], sheet[3])
    f.poly([(2, 18), (24, 17), (13, 26)], sheet[1])
    f.poly([(13, 9), (24, 17), (14, 17)], sheet[2])
    f.poly([(13, 26), (14, 18), (19, 21)], sheet[0])
    f.line(13, 10, 13, 25, sheet[0])
    f.line(24, 16, 29, 16, sheet[1])
    f.eye(7, 15, big=False)
    f.rect(16, 19, 19, 21, rgb("e24a4a"))
    return f.finished(0.5)


def sakura_trout():
    """Pink, with petals of the cherry on its sides."""
    f, pink, petal = Fish(), tones("b45880", "d880a4", "f0a4c0", "fac8da", "ffe6ef"), tones("e0507c", "ff8cae", "fff0f5")
    f.poly([(22, 17), (29, 10), (27, 17), (29, 24)], rays(pink[:3]))
    f.poly([(12, 12), (16, 7), (20, 13)], rays(pink[:3], 1))
    f.poly([(14, 22), (18, 27), (20, 22)], rays(pink[:3], 2))
    f.poly([(3, 18), (7, 13), (14, 11), (21, 14), (24, 17), (21, 20), (14, 23), (7, 22)], skin(pink, 11, 23, 9, belly=tones("ecd4cc", "faeee6", "fffaf6"), line=0.68))

    def blossom(x, y):
        f.dots(petal[1], (x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
        f.put(x, y, petal[2])
    for at in ((13, 15), (18, 16), (15, 19), (21, 18)):
        blossom(*at)
    f.eye(7, 16, big=False)
    f.line(4, 19, 6, 20, pink[0])
    f.line(10, 13, 10, 20, pink[1])
    f.poly([(25, 4), (28, 3), (29, 6), (26, 7)], petal[1])
    f.poly([(3, 6), (6, 5), (7, 8), (4, 8)], petal[1])
    f.glows = {(x, y) for x in list(range(2, 8)) + list(range(24, 30)) for y in range(2, 9)}
    return f.finished(0.55)


def butterfly_fish():
    """Black as a Hell Butterfly, its fins two wings with purple in them."""
    f, black, purple = Fish(), tones("14101c", "221a2e", "342848", "4c3c68"), tones("5c2c9c", "8c4cd4", "c08cf4", "ecd4ff")
    for up in (1, -1):
        y = lambda v: 17 - up * v
        f.poly([(13, y(2)), (11, y(11)), (17, y(15)), (26, y(14)), (28, y(8)), (20, y(1))], black[1])
        f.poly([(15, y(5)), (14, y(10)), (18, y(13)), (21, y(7))], purple[1])
        f.poly([(20, y(5)), (21, y(12)), (25, y(12)), (26, y(8))], purple[0])
        f.dots(purple[3], (17, int(y(10.5))), (23, int(y(10.5))))
        f.dots(purple[2], (16, int(y(8.5))), (22, int(y(8.5))))
    f.poly([(22, 17), (30, 12), (27, 17), (30, 22)], rays(purple[:2]))
    f.poly([(4, 17), (8, 13.5), (15, 13), (24, 16), (24, 18), (15, 21), (8, 20.5)], skin(black, 13, 21, 10))
    f.line(6, 13, 3, 8, black[3], True)
    f.line(8, 13, 7, 8, black[3], True)
    f.dots(purple[2], (3, 8), (7, 8))
    f.eye(8, 16, "ecd4ff")
    for x in (13, 16, 19):
        f.line(x, 15, x, 18, purple[1])
    return f.finished(0.5)


def katana_fish():
    """As long and as thin as a sword, with a guard before its tail and a grip for one."""
    f, steel, gold, grip = Fish(), tones("6c7890", "98a4b8", "c4ccd8", "e6eaf0", "ffffff"), tones("8c5c14", "c8912c", "f4cc5c"), tones("141828", "2c3c70", "4c64a8")
    f.poly([(0, 19), (5, 15), (21, 13), (21, 17.5), (8, 20.5), (3, 21)], lambda x, y: steel[4] if (y + x // 6) in (16, 17) else pick(steel, 0.85 - (y - 13) * 0.08))
    # The line of the temper along the edge.
    for x in range(5, 21):
        f.put(x, 19 - (x + 2) // 6 + (x // 2) % 2, steel[1])
    f.poly([(21, 9), (23.5, 9), (23.5, 21), (21, 21)], lambda x, y: pick(gold, 0.85 - 0.06 * (y - 9)))
    f.poly([(23.5, 12), (29, 11), (29, 15), (23.5, 17)], lambda x, y: grip[2] if (x + y) % 3 == 0 else grip[1])
    f.poly([(28, 12), (31, 6), (31, 20)], rays(gold))
    f.poly([(10, 14.5), (14, 10), (18, 13.5)], rays(steel[1:4]))
    f.eye(5, 17, big=False)
    f.dots(steel[0], (1, 20), (2, 20), (3, 20))
    f.line(24, 17, 26, 22, rgb("d03c48"), True)
    f.line(25, 17, 28, 22, rgb("d03c48"), True)
    f.line(3, 9, 3, 13, SHINE)
    f.line(1, 11, 5, 11, SHINE)
    f.glows = {(x, y) for x in range(0, 7) for y in range(8, 14)}
    return f.finished(0.58)


# ---- Hueco Mundo, in the sand ----

def sand_skipper():
    """The colour of the dunes, with eyes on top of its head and fins it hops on."""
    f, sand, fin = Fish(), tones("94886c", "b8ab8c", "d8cdb0", "efe6cf", "fdf8ea"), tones("7c9cc8", "a8c4e4")
    f.poly([(23, 20), (30, 14), (29, 20), (30, 26)], rays(fin))
    f.poly([(13, 15), (15, 8), (21, 10), (23, 18)], rays(fin, 1))
    f.poly([(3, 20), (5, 16), (12, 14), (20, 16), (25, 19), (21, 23), (10, 25), (5, 24)], skin(sand, 13, 25, 11, rough=0.12))
    f.poly([(10, 22), (16, 22), (15, 29), (8, 29)], rays(fin))
    for x in (4, 9):
        f.oval(x + 2, 13, 2.9, 2.9, sand[4])
        f.rect(x + 1, 12, x + 3, 15, EYE)
        f.put(x + 1, 12, SHINE)
    f.line(4, 21, 8, 22, sand[0])
    f.dots(sand[1], (14, 18), (17, 19), (20, 19), (18, 21), (12, 20))
    return f.finished()


def bone_fish():
    """Nothing but bones, and it swims as if it had never heard of it."""
    f, bone = Fish(), tones("a8a088", "ccc4a8", "ece6d0", "fdfaf0")
    f.poly([(3, 17), (6, 11), (11, 11), (13, 17), (11, 22), (6, 22)], skin(bone, 11, 22, 12))
    f.rect(12, 16, 26, 18, bone[3])
    f.rect(12, 17, 26, 18, bone[1])
    for x, reach in ((14, 6), (17, 5), (20, 4), (23, 3)):
        f.line(x + 2, 15 - reach, x, 15, bone[2], True)
        f.line(x + 2, 18 + reach, x, 18, bone[1], True)
    f.poly([(25, 17), (30, 11), (29, 17), (30, 23)], lambda x, y: bone[3] if (x + y) % 2 else bone[1])
    f.glows |= {(x, 16) for x in range(13, 26)}
    f.rect(6, 14, 9, 17, EYE)
    f.put(7, 15, rgb("ff5a4a"))
    f.line(4, 20, 9, 20, bone[0])
    f.dots(bone[0], (5, 19), (7, 19), (9, 19))
    return f.finished(0.42)


def mask_flounder():
    """Flat and grey, half its face behind a Hollow's mask."""
    f, grey, bone, red = Fish(), tones("3c3c48", "565664", "747484", "9898a8"), tones("b8b4a8", "e0dcd0", "fbfaf4"), rgb("c8202c")
    f.poly([(23, 17), (30, 11), (29, 17), (30, 23)], rays(grey[:3]))
    f.poly([(6, 9), (14, 4), (22, 9), (23, 14)], rays(grey[:3], 1))
    f.poly([(6, 25), (14, 30), (22, 25), (23, 20)], rays(grey[:3], 2))
    f.oval(14, 17, 10.5, 9, skin(grey, 8, 26, 13, rough=0.35))
    f.poly([(3.5, 17), (6, 9), (13, 8), (14, 17), (11, 25), (6, 25)], lambda x, y: pick(bone, 0.95 - 0.04 * (y - 8)))
    f.rect(6, 13, 9, 16, EYE)
    f.put(7, 14, rgb("ffd23c"))
    f.line(10, 8, 11, 15, red)
    f.line(12, 9, 12, 16, red)
    for x in range(4, 12):
        f.put(x, 20, INK)
        if x % 2:
            f.put(x, 21, INK)
            f.put(x, 19, INK)
    return f.finished(0.5)


def crescent_shark():
    """A little white shark bent like the moon over the dunes."""
    f, white, blue = Fish(), tones("8c9cbc", "b8c6de", "dfe7f3", "f6f9fe", "ffffff"), tones("38508c", "5c7cc0")
    f.poly([(12, 18), (16, 7), (19, 9), (20, 19)], rays(white[:3]))
    f.poly([(26, 11), (26, 1), (30, 5), (32, 3), (32, 15), (29, 15)], rays(white[1:4], 1))
    f.poly([(0, 14), (3, 11), (8, 11), (13, 15), (18, 16.5), (23, 15), (27, 9), (31, 11), (29, 17), (23, 23), (15, 25), (7, 23), (2, 19)],
           lambda x, y: pick(white, 0.98 - 0.05 * (y - 10) - (0.25 if x < 9 and y > 17 else 0.0)))
    f.poly([(11, 21), (17, 22), (16, 30), (13, 27)], rays(blue))
    for x in (10, 12):
        f.line(x, 15, x, 18, blue[1])
    f.eye(5, 13, big=False)
    f.line(2, 18, 8, 19, INK)
    f.dots(SHINE, (3, 19), (5, 20), (7, 20))
    f.dots(blue[1], (17, 18), (21, 18), (24, 15))
    f.dots(rgb("fff2a4"), (8, 4), (22, 4), (4, 7))
    f.glows = {(8, 4), (22, 4), (4, 7)}
    return f.finished(0.55)


# ---- The lava of Hell and of the Nether ----

def ember_guppy():
    """A little thing of glowing coal, its tail a flame."""
    f, fire = Fish(), tones("a81c08", "e04410", "ff7c1c", "ffb83c", "ffec8c")
    f.poly([(18, 17), (27, 7), (26, 13), (31, 12), (28, 17), (31, 23), (25, 21), (26, 27)], lambda x, y: pick(fire, 0.15 + (30 - x) * 0.07))
    f.poly([(9, 12), (13, 7), (16, 13)], rays(fire[1:4]))
    f.oval(12, 17, 8.5, 5.5, skin(fire, 11.5, 22.5, 15))
    f.poly([(11, 19), (16, 19), (14, 23)], rays(fire[1:4]))
    f.eye(7, 16)
    f.line(4, 19, 6, 20, fire[0])
    f.dots(rgb("ffb83c"), (23, 4), (28, 4), (19, 8))
    f.glows = {(23, 4), (28, 4), (19, 8)} | {(x, y) for x in range(22, 32) for y in range(6, 28)}
    return f.finished(0.45)


def coal_carp():
    """Black and hard, and through its cracks one sees the fire in it."""
    f, coal, fire = Fish(), tones("18161a", "26222a", "36323c", "4c4854"), tones("e04410", "ff9a2c", "ffe07c")
    f.poly([(22, 17), (29, 9), (28, 17), (30, 25)], rays(coal[1:]))
    f.poly([(9, 11), (14, 6), (21, 12)], rays(coal[1:], 1))
    f.oval(14, 17.5, 11, 7.5, skin(coal, 10, 25, 16, rough=0.5))
    for a, b in (((10, 11), (12, 15)), ((12, 15), (10, 19)), ((10, 19), (12, 24)), ((12, 15), (17, 16)), ((17, 16), (19, 13)), ((17, 16), (20, 20)), ((20, 20), (17, 23)), ((20, 20), (24, 19))):
        f.line(*a, *b, fire[1])
    f.dots(fire[2], (12, 15), (17, 16), (20, 20))
    f.dots(fire[0], (10, 12), (10, 19), (23, 19), (19, 13))
    f.eye(6, 16, "ff9a2c")
    f.line(3, 20, 6, 20, fire[0])
    return f.finished(0.5)


def chain_eel():
    """An eel of iron links, as if a chain of Hell had come alive."""
    f, iron, fire = Fish(), tones("2c2a30", "48464e", "6c6a74", "98969f", "c8c6cc"), tones("ff7c1c", "ffd25c")
    way = [(8, 13), (12, 17), (17, 19), (22, 17), (25, 12), (23, 7), (18, 6)]
    for i, (x, y) in enumerate(way):
        f.oval(x, y, 3.4, 2.9, iron[3 if i % 2 else 2])
        f.oval(x, y, 1.5, 1.1, iron[0])
        f.put(x - 2, y - 2, iron[4])
    f.poly([(14, 2), (19, 5), (15, 9)], iron[3])
    f.poly([(1, 15), (3, 9), (8, 8), (10, 12), (7, 17), (3, 18)], skin(iron, 8, 18, 17))
    f.eye(5, 12, "ff7c1c")
    f.line(1, 16, 5, 16, INK)
    f.dots(SHINE, (2, 17), (4, 17))
    for x, y in ((14, 26), (20, 25), (8, 22)):
        f.put(x, y, fire[0])
        f.put(x, y - 1, fire[1])
    f.glows = {(x, y + d) for x, y in ((14, 26), (20, 25), (8, 22)) for d in (0, -1)}
    return f.finished(0.5)


def lava_dragon():
    """The king of the lava: red, with scales of gold, horns, and a beard."""
    f, red, gold = Fish(), tones("6c0c14", "a01820", "d02c28", "f05038", "ff8c5c"), tones("b87818", "e8a82c", "ffd95c", "fff6b4")
    f.poly([(23, 17), (31, 7), (29, 14), (31, 17), (29, 20), (31, 28)], rays(gold[:3]))
    f.poly([(9, 11), (11, 5), (14, 9), (16, 4), (18, 9), (21, 6), (23, 14)], rays(gold[:3], 1))
    f.poly([(12, 23), (15, 29), (18, 24), (21, 28), (22, 21)], rays(gold[:3], 2))
    body = skin(red, 10, 25, 18)
    f.poly([(2, 18), (4, 13), (10, 10.5), (17, 11), (25, 16), (25, 19), (17, 24), (9, 24.5), (4, 22)], lambda x, y: gold[2] if x > 9 and (x + (y // 2 % 2) * 2) % 4 == 0 else gold[1] if x > 9 and (x + (y // 2 % 2) * 2) % 4 == 1 and y % 2 else body(x, y))
    f.line(6, 11, 4, 5, gold[2], True)
    f.line(8, 10, 8, 4, gold[2], True)
    f.put(3, 4, gold[3])
    f.put(8, 3, gold[3])
    f.eye(6, 15, "ffd95c")
    f.line(2, 20, 7, 21, INK)
    f.line(3, 22, 1, 27, gold[2], True)
    f.line(6, 23, 5, 28, gold[2], True)
    f.line(1, 17, 0, 12, gold[2], True)
    return f.finished(0.5)


ALL = (lamp_minnow, bunny_puffer, taiyaki_fish, king_catfish, wisp_sardine, clover_carp, moon_bream, storm_marlin, paper_fish, sakura_trout, butterfly_fish, katana_fish,
       sand_skipper, bone_fish, mask_flounder, crescent_shark, ember_guppy, coal_carp, chain_eel, lava_dragon)


# ---- The rod ----

def rod(out):
    """Lacquered red and black, lying as vanilla's does, with a paper charm tied to it: at the end of its line, or, where that is out, to the rod itself."""
    c = Canvas(16, 16)
    dark, red, light, cord, paper, shade, ink = (rgb(code) for code in ("2a1216", "8e2430", "c8434a", "9fe8f2", "f6f1e2", "cfc6ae", "b3202c"))
    for i in range(13):
        x, y = 1 + i, 14 - i
        c.put(x, y, red if i > 4 else dark)
        c.put(x + 1, y, dark if i < 11 else red)
        if i in (5, 8, 11):
            c.put(x, y, light)
    for at in ((2, 13), (4, 11)):
        c.put(*at, rgb("d9b23c"))
    c.put(0, 15, dark)
    c.put(1, 15, dark)

    def charm(x, y, long):
        for j in range(long):
            c.put(x, y + j, paper)
            c.put(x + 1, y + j, shade if j == long - 1 else paper)
        c.put(x, y + 1, ink)
        c.put(x + 1, y + 2, ink)

    if out:
        c.put(9, 8, cord)
        charm(9, 9, 4)
    else:
        for y in range(3, 8):
            c.put(14, y, cord)
        charm(13, 8, 5)
        c.put(14, 13, rgb("c9ccd6"))
        c.put(13, 14, rgb("c9ccd6"))
    return c


def drawn(rows, colours):
    c = Canvas(16, 16)
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter in colours:
                c.put(x, y, rgb(colours[letter]))
    return c


def float_head():
    """A bunny's head in a red ring, with a little blue flame of a soul between its ears."""
    return drawn(["...kkk....kkk...",
                  "..kwwk....kwwk..",
                  "..kwpk.bb.kpwk..",
                  "..kwpkbccbkpwk..",
                  "..kwpkbccbkpwk..",
                  "..kwwkkbbkkwwk..",
                  "..kwwwwwwwwwwk..",
                  ".kwwwwwwwwwwwwk.",
                  ".kwwekwwwwekwwk.",
                  ".kwwkkwwwwkkwwk.",
                  ".kwooowkkwooowk.",
                  ".kwwwwwwwwwwwwk.",
                  "..kwwwwwwwwwwk..",
                  ".krrrrrrrrrrrrk.",
                  ".kddddddddddddk.",
                  "..kkkkkkkkkkkk.."], {"k": "2a2230", "w": "ffffff", "p": "f6a8bc", "b": "58b8f4", "c": "d6f4ff", "e": "ffffff", "o": "f9c3cf", "r": "e0393f", "d": "a3232f"})


def float_now():
    """The mark that says: now."""
    return drawn(["....kkkkkkkk....",
                  "....kyyyyyyk....",
                  "....kyyyyyyk....",
                  "....kyyyyyyk....",
                  "....kyyyyyok....",
                  ".....kyyyyk.....",
                  ".....kyyyyk.....",
                  ".....kyyyok.....",
                  "......kyyk......",
                  "......kyok......",
                  "......kkkk......",
                  ".....kkkkkk.....",
                  ".....kyyyyk.....",
                  ".....kyyyyk.....",
                  ".....kyyook.....",
                  ".....kkkkkk....."], {"k": "4a1410", "y": "ffe23c", "o": "f09a1c"})


TEXTURES = {"entity/spirit_float.png": float_head, "entity/spirit_float_now.png": float_now}
TEXTURES.update({"item/%s.png" % draw.__name__: draw for draw in ALL})
TEXTURES["item/spirit_rod.png"] = lambda: rod(False)
TEXTURES["item/spirit_rod_cast.png"] = lambda: rod(True)


# ---- The models ----

def dump(what):
    return json.dumps(what, indent=2) + "\n"


def drawn_as(name, parent="generated", **more):
    return dump({"parent": "minecraft:item/" + parent, "textures": {"layer0": "bleach:item/" + name}, **more})


FILES = {"models/item/%s.json" % draw.__name__: (lambda name=draw.__name__: drawn_as(name)) for draw in ALL}
FILES["models/item/spirit_rod.json"] = lambda: drawn_as("spirit_rod", "handheld_rod", overrides=[{"predicate": {"bleach:cast": 1}, "model": "bleach:item/spirit_rod_cast"}])
FILES["models/item/spirit_rod_cast.json"] = lambda: drawn_as("spirit_rod_cast", "handheld_rod")
