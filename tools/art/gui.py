"""The frames the mod's own pages lie on, and their buttons: a dark lacquered board with a brass line round it.

The .mcmeta beside each says how it is cut in nine, so that one small picture fits any size.
"""

from paint import CLEAR, Canvas, mix, tones

EDGE = (9, 9, 14, 255)
BRASS, GOLD = tones("8F7240", "E2BC6C")
IRON = (74, 74, 86, 255)


def sheet():
    """The page: 8 pixels of edge, and 16 of a faint lattice in the middle that repeats."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            u, v = x % 16, y % 16
            line = (u + v) % 16 == 0 or (u - v) % 16 == 0
            knot = (u, v) in ((0, 0), (8, 8)) or (u + 1) % 16 + (v % 16) == 0
            c.put(x, y, (40, 40, 60, 222) if knot else (27, 27, 42, 222) if line else (18, 18, 28, 222))
    for i in range(32):
        for a, b in ((i, 0), (i, 31), (0, i), (31, i)):
            c.put(a, b, EDGE)
        if 0 < i < 31:
            for a, b in ((i, 1), (i, 30), (1, i), (30, i)):
                c.put(a, b, BRASS)
        if 1 < i < 30:
            for a, b in ((i, 2), (i, 29), (2, i), (29, i)):
                c.put(a, b, (12, 12, 19, 235))
    corner = [
        ".EEEEEE",
        "EGGGGG.",
        "EGDDDD.",
        "EGDGG..",
        "EGDG...",
        "EG.....",
    ]
    for y, text in enumerate(corner):
        for x, letter in enumerate(text):
            for a, b in ((x, y), (31 - x, y), (x, 31 - y), (31 - x, 31 - y)):
                if letter == "E":
                    c.put(a, b, EDGE)
                elif letter == "G":
                    c.put(a, b, GOLD)
                elif letter == "D":
                    c.put(a, b, (12, 12, 19, 235))
    for a, b in ((0, 0), (31, 0), (0, 31), (31, 31)):
        c.put(a, b, CLEAR)
    return c


def button(line, tip, top, foot, shine):
    """A button 20 high: its edge, a line round it that shines at the corners, and a board lit from above."""
    c = Canvas(24, 20)
    for y in range(20):
        for x in range(24):
            across, down = min(x, 23 - x), min(y, 19 - y)
            if across == 0 or down == 0:
                colour = CLEAR if across == down else EDGE
            elif across == 1 or down == 1:
                colour = tip if across + down < 5 else line
            elif y == 2:
                colour = shine
            else:
                colour = mix(top, foot, (y - 3) / 14)
            c.put(x, y, colour)
    return c


TEXTURES = {
    "gui/sprites/page/sheet.png": sheet,
    "gui/sprites/page/button.png":
        lambda: button(BRASS, GOLD, (52, 53, 76, 255), (30, 30, 45, 255), (78, 79, 106, 255)),
    "gui/sprites/page/button_over.png":
        lambda: button(GOLD, (255, 236, 184, 255), (118, 44, 48, 255), (70, 24, 34, 255), (160, 74, 70, 255)),
    "gui/sprites/page/button_off.png":
        lambda: button(IRON, IRON, (32, 32, 38, 255), (24, 24, 29, 255), (38, 38, 45, 255)),
}
