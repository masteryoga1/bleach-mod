"""What furnishes a house: the sliding door, the paper lantern, the cushion, the low table, the sword rack, the trophy shelf; in
the tones of blocks.py."""
from blocks import GOLD, PAPER, WOOD, lattice, timber
from paint import Canvas, cloud, grain, mix, pick, scatter, tones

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


TEXTURES = {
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
