"""What furnishes a house: the sliding door, the paper lantern, the cushion, the low table, the sword rack, the trophy shelf, and the
arcade machine; in the tones of blocks.py."""
from blocks import GOLD, PAPER, WOOD, lattice, timber
from paint import Canvas, art, cloud, grain, mix, pick, scatter, tones

LACQUER = tones("0e0c0d", "181415", "231d1d", "302827", "443835", "5f504a")
GLOW = tones("d98a3a", "eaa850", "f5c56c", "fbd98c", "ffe8ac", "fff4cd")
SILK = tones("24143a", "2f1b4a", "3b235c", "482c6e", "573882", "694898")


def sliding_door(lower):
    """A half of the sliding door: tall narrow panes in a thin frame, the lower half with a board below and a round pull."""
    def draw():
        c = Canvas(16, 16)
        lattice(c, (0, 4, 8, 11, 15), (3, 9) if lower else (0, 6, 12))
        if lower:
            for y in range(9, 16):
                for x in range(1, 15):
                    rim = 0.18 if y == 10 else -0.18 if y in (9, 15) else 0
                    c.put(x, y, pick(WOOD, 0.55 + rim + 0.35 * (cloud(x, y, 4, 61, 16, 16, 1) - 0.5)))
            for y, row in enumerate((".gg.", "gkkg", "gkkg", ".dd.")):
                for x, letter in enumerate(row):
                    if letter != ".":
                        c.put(11 + x, 3 + y, {"g": GOLD[4], "k": LACQUER[0], "d": GOLD[2]}[letter])
        return c
    draw.__name__ = "sliding_door_" + ("bottom" if lower else "top")
    return draw


def sliding_door_icon():
    """The sliding door's item: two panels, one half behind the other."""
    c = Canvas(16, 16)
    for x0, shade in ((7, 0.25), (1, 0.0)):
        for y in range(1, 15):
            for x in range(8):
                frame = x in (0, 7) or y in (1, 14)
                tone = WOOD[4 if y == 1 or x == 0 else 3] if frame else pick(WOOD, 0.66 + 0.1 * (x % 2)) if y > 10 else \
                    WOOD[3] if x in (3, 4) and x == 3 or y in (4, 7, 10) else PAPER[4 if (x + y) % 3 else 3]
                c.put(x0 + x, y, mix(tone, (0, 0, 0, 255), shade))
        c.put(x0 + 6, 8, GOLD[4])
        c.put(x0 + 6, 9, GOLD[2])
    return c


def paper_lantern():
    """The paper lantern's sheet: its ribbed belly, lit from within, 8 by 8 at the top left; under it the rim's strip, beside it
    the black cap (5 by 5), its edge and the cord and tassel; at the bottom right the paper from above."""
    c = Canvas(16, 16)
    for y in range(9):
        for x in range(8):
            light = 0.98 - 0.052 * ((x - 3.5) ** 2 + (y - 3.5) ** 2 * 0.7) / 1.6 - (0.24 if y % 2 else 0.0) + 0.08 * (scatter(x, y, 5) - 0.5)
            c.put(x, y, pick(GLOW, light if y < 8 else 0.12))
    for y in range(7):
        for x in range(8, 13):
            rim = x in (8, 12) or y in (0, 4)
            c.put(x, y, LACQUER[4 if rim and y < 5 else 2 if y < 5 else 3])
    for y in range(3):
        c.put(14, y, LACQUER[2 + y % 2])
        c.put(15, y, (184, 42, 38, 255) if y else GOLD[3])
    for y in range(8, 16):
        for x in range(8, 16):
            far = max(abs(x - 11.5), abs(y - 11.5))
            c.put(x, y, pick(GLOW, 0.72 - 0.16 * far + (0.10 if int(far) % 2 else 0)))
    return c


def cushion():
    """The cushion: purple silk drawn in at the middle by a gold button, a seam and a tassel at each corner."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far = max(abs(dx), abs(dy))
            light = 0.62 - 0.018 * (dx + dy) + 0.30 * (grain(x, y, 71) - 0.5) + (0.12 if abs(abs(dx) - abs(dy)) < 0.6 and far > 1.5 else 0)
            if far > 5.6:
                light -= 0.16 * (far - 5.0)
            if far < 1.6:
                light -= 0.35
            c.put(x, y, pick(SILK, light))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        c.put(x, y, GOLD[4 if x + y < 15 else 2 if x + y > 15 else 3])
    for x, sx in ((1, 1), (14, -1)):
        for y, sy in ((1, 1), (14, -1)):
            c.put(x, y, GOLD[4])
            c.put(x + sx, y, GOLD[3])
            c.put(x, y + sy, GOLD[2])
    return c


def low_table():
    """The low table: three boards of dark wood, waxed; the edge of the top is their last two rows but six."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            board = y // 5
            light = 0.30 + timber(x, y, 81 + board, across=True) + 0.08 * (scatter(board, 3, 83) - 0.5)
            c.put(x, y, pick(WOOD, light + (0.10 if y % 5 == 0 else -0.24 if y % 5 == 4 else 0)))
    return c


def sword_rack():
    """The sword rack: black lacquer with a gold line along the top of its foot and at the head of its posts."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(LACQUER, 0.34 + 0.22 * (cloud(x, y, 5, 91, 16, 16, 3) - 0.5) + (0.26 if x in (3, 11) else 0)))
    for x in range(16):
        c.put(x, 2, GOLD[3 if x % 4 else 4])
        c.put(x, 14, GOLD[3 if x % 5 else 4])
    return c


def trophy_shelf():
    """The trophy shelf's boards, as they lie in its front: the two shelves lit along the top."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            edge = 0.16 if y in (7, 15) or x in (0, 15) else 0
            c.put(x, y, pick(WOOD, 0.30 + timber(x, y, 95, across=True) + edge))
    return c


def trophy_shelf_back():
    """Its back: narrow upright boards in the shade."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(WOOD, 0.12 + 0.7 * timber(x, y, 97) - (0.18 if x % 4 == 3 else 0)))
    return c


# ---- The arcade machine ----

CABINET = tones("171026", "221838", "2d214a", "3a2b5e", "4a3875", "624c96")
ARCADE = {letter: tones(code)[0] for letter, code in {
    "w": "f3efe2", "s": "c9c2b4", "k": "120d1c", "r": "d23a34", "o": "e98632", "y": "ffd94f", "b": "4a8fe0", "c": "8fe3ff", "n": "57c46a",
    "g": "9aa0b0", "d": "555a6a", "v": "7c56c8", "f": "f2c9a0"}.items()}
MASK = ("..wwwww..", ".wwwwwww.", "wwwwwwwww", "wkkwwwkkw", "wkykwkykw", "wwkwwwkww", ".wwrwrww.", ".wkwkwkw.", "..wkwkw..")


def cabinet(c, x, y, seed):
    c.put(x, y, pick(CABINET, 0.42 + 0.22 * (cloud(x, y, 4, seed) - 0.5)))


def arcade_side(lower):
    """A half of the machine's side, its front to the left: a Hollow's mask above, and under it three stripes that run down to the back."""
    def draw():
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                cabinet(c, x, y, 81)
                band = (y + (16 if lower else 0) - x // 2) - 15
                if 0 <= band < 9 and band % 3 != 2:
                    c.put(x, y, mix(ARCADE["royo"[band // 3]], CABINET[1], 0.10 if band % 3 else 0.0))
                if x in (0, 15) or y == (15 if lower else 0):
                    c.put(x, y, CABINET[5 if x == 0 or y == 0 else 0])
        if not lower:
            art(c, 5, 3, MASK, ARCADE)
        return c
    draw.__name__ = "arcade_side_" + ("bottom" if lower else "top")
    return draw


def arcade_front():
    """Under the machine's buttons: a steel door with two slots for coins, and a kick plate."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            cabinet(c, x, y, 83)
    c.rect(0, 14, 16, 16, CABINET[0])
    c.rect(4, 5, 12, 13, ARCADE["d"])
    c.rect(4, 5, 12, 6, ARCADE["g"])
    c.rect(4, 5, 5, 13, ARCADE["g"])
    for x in (5, 9):
        c.rect(x, 7, x + 2, 9, ARCADE["r"])
        c.put(x, 7, ARCADE["o"])
        c.put(x + 1, 8, ARCADE["k"])
        c.rect(x, 10, x + 2, 12, ARCADE["k"])
    return c


def arcade_deck():
    """The panel under the player's hands, from above, its front edge at the bottom; the last row are the tones of stick and buttons."""
    c = Canvas(16, 16)
    for y in range(15):
        for x in range(16):
            c.put(x, y, pick(CABINET, 0.15 + 0.15 * (scatter(x, y, 85) - 0.5)))
    for x in range(16):
        c.put(x, 14, ARCADE["o"])
        c.put(x, 13, ARCADE["y"])
    c.rect(2, 6, 7, 11, CABINET[3])
    c.rect(3, 7, 6, 10, CABINET[0])
    for x, letter in enumerate("rybgwkond"):
        c.put(x, 15, ARCADE[letter])
    return c


def arcade_sign():
    """The lit sign over the screen: the eyes and teeth of a mask between two rows of lamps."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, CABINET[1])
    art(c, 1, 0, ("oyoyoyoyoyoyoy", "vvwwwwwwwwwwvv", "rvwkkwwwwkkwvr", "vvwwkykykykwvv", "yoyoyoyoyoyoyo"), ARCADE)
    art(c, 1, 0, ("", "", "", "...wrwkwkwrw"), ARCADE)
    return c


def arcade_screen():
    """The game on its screen, four pictures that follow each other: two masks that go to and fro, and a little soul that shoots at them."""
    c = Canvas(16, 64)
    for frame, aside in enumerate((0, 1, 2, 1)):
        top = 16 * frame
        for y in range(16):
            for x in range(16):
                glow = 0.10 if (y + frame) % 4 == 0 else 0.0
                c.put(x, top + y, mix((14, 12, 38, 255), ARCADE["v"], glow + (0.30 if scatter(x, y, 87) > 0.94 else 0.0)))
        for each in range(2):
            hit = frame == 3 and each == 1
            art(c, 1 + 7 * each + aside, top + 1, ("y.o.y", ".yyy.", ".yyy.", "y.o.y") if hit else ("wwwww", "wkwkw", "wwwww", ".r.r."), ARCADE)
        if frame < 3:
            c.put(11, top + 7 - frame, ARCADE["y"])
        art(c, 8 + aside % 2, top + 8, ("..f.c", ".bbbc", ".b.b."), ARCADE)
    return c


TEXTURES = {
    "block/arcade_machine_side_top.png": arcade_side(False),
    "block/arcade_machine_side_bottom.png": arcade_side(True),
    "block/arcade_machine_front.png": arcade_front,
    "block/arcade_machine_deck.png": arcade_deck,
    "block/arcade_machine_sign.png": arcade_sign,
    "block/arcade_machine_screen.png": arcade_screen,
    "block/sliding_door_top.png": sliding_door(False),
    "block/sliding_door_bottom.png": sliding_door(True),
    "item/sliding_door.png": sliding_door_icon,
    "block/paper_lantern.png": paper_lantern,
    "block/cushion.png": cushion,
    "block/low_table.png": low_table,
    "block/sword_rack.png": sword_rack,
    "block/trophy_shelf.png": trophy_shelf,
    "block/trophy_shelf_back.png": trophy_shelf_back,
}
