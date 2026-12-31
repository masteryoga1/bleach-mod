"""What the closet puts on with clothes, as ExtrasModel lays its boxes out: hats, glasses, a scarf, all on one sheet of two pixels to one of the
model's, in greys for the game to dye, and a second sheet of what on them keeps its own colours; and the coat, a captain's haori
(HaoriModel) with no number, white, with the sheet that tells its cloth from its edges and lining (closet.py)."""
from closet import CLOTH, EDGE
from paint import CLEAR, Canvas, cloud, faces, scatter

WHITE, PINK, GLASS = (244, 243, 240, 255), (238, 158, 170, 255), (226, 240, 250, 255)
RIBBON, GOLD, DARK = (122, 34, 38, 255), (214, 176, 84, 255), (40, 40, 48, 255)

# Where each box's net begins, and its width, height and depth, in the model's pixels: the same as in ExtrasModel.
STRAW_BRIM, STRAW_CROWN = (0, 0, 14, 1, 14), (56, 0, 9, 3, 9)
STRIPED_BRIM, STRIPED_CROWN = (0, 15, 11, 1, 11), (56, 12, 9, 4, 9)
EARS = (44, 15, 4, 4, 1)
BOW = (0, 27, 10, 5, 1)
GLASSES, VISOR, EYEPATCH = (92, 0, 8, 4, 8), (92, 12, 8, 4, 8), (92, 24, 8, 4, 8)
SCARF, SCARF_LONG, SCARF_SHORT = (0, 33, 9, 3, 7), (32, 33, 3, 9, 1), (40, 33, 3, 6, 1)
TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK = range(6)


def net(box):
    return faces(*(2 * n for n in box))


def shade(value):
    grey = max(40, min(255, int(value)))
    return (grey, grey, grey, 255)


def round_corner(x, y, wide, high, cut):
    """Whether this pixel of a flat face is off a corner that is cut."""
    return min(x, wide - 1 - x) + min(y, high - 1 - y) < cut


def straw(c, own):
    for box, cut in ((STRAW_BRIM, 7), (STRAW_CROWN, 3)):
        for at, (x0, y0, x1, y1) in enumerate(net(box)):
            wide, high = x1 - x0, y1 - y0
            for y in range(high):
                for x in range(wide):
                    if at in (TOP, BOTTOM):
                        if round_corner(x, y, wide, high, cut):
                            continue
                        ring = max(abs(2 * x + 1 - wide), abs(2 * y + 1 - high)) // 2
                        light = 226 if ring % 2 else 204
                    else:
                        if box is STRAW_BRIM and min(x, wide - 1 - x) < cut:
                            continue
                        light = 230 if y % 2 else 206
                    light += 26 * (scatter(x0 + x, y0 + y, 131) - 0.5) - (52 if at == BOTTOM else 0)
                    c.put(x0 + x, y0 + y, shade(light))
                    if box is STRAW_CROWN and at > BOTTOM and y >= high - 2:
                        own.put(x0 + x, y0 + y, RIBBON)


def striped(c, own):
    for box, cut in ((STRIPED_BRIM, 5), (STRIPED_CROWN, 3)):
        for at, (x0, y0, x1, y1) in enumerate(net(box)):
            wide, high = x1 - x0, y1 - y0
            for y in range(high):
                for x in range(wide):
                    if at in (TOP, BOTTOM) and round_corner(x, y, wide, high, cut) or box is STRIPED_BRIM and at > BOTTOM and min(x, wide - 1 - x) < cut:
                        continue
                    light = 226 - (56 if at == BOTTOM else 0) - (18 if at in (RIGHT, LEFT) else 0) + 14 * (scatter(x0 + x, y0 + y, 133) - 0.5)
                    c.put(x0 + x, y0 + y, shade(light))
                    if (x + 1) // 3 % 2 and at != BOTTOM:
                        own.put(x0 + x, y0 + y, tuple(int(part * light / 236) for part in WHITE[:3]) + (255,))


def ears(c, own):
    for at, (x0, y0, x1, y1) in enumerate(net(EARS)):
        for y in range(y1 - y0):
            for x in range(x1 - x0):
                if at not in (FRONT, BACK):
                    continue
                half = (y + 2) // 2
                off = abs(2 * x + 1 - (x1 - x0)) // 2
                if off < half:
                    c.put(x0 + x, y0 + y, shade(232 - 10 * off - (26 if at == BACK else 0)))
                    if at == FRONT and off < half - 1 and y > 2:
                        own.put(x0 + x, y0 + y, PINK)


def bow(c, own):
    for at, (x0, y0, x1, y1) in enumerate(net(BOW)):
        wide, high = x1 - x0, y1 - y0
        for y in range(high):
            for x in range(wide):
                off, down = abs(2 * x + 1 - wide) // 2, abs(2 * y + 1 - high) // 2
                if at in (FRONT, BACK) and (off < 2 and down < 3 or off >= 1 and down <= 1 + off // 2 and not (off == 9 and down > 3)):
                    knot = off < 2
                    fold = off in (3, 6) and down < off // 2
                    c.put(x0 + x, y0 + y, shade(246 if knot else 190 if fold or off == 2 else 226 - 6 * down))


def round_head(box):
    """The pixels that go around a head in this net: how far round, 0 the middle of the face to 16 at the back, how far down, and where on the sheet."""
    whole = net(box)
    for at in (RIGHT, FRONT, LEFT, BACK):
        x0, y0, x1, y1 = whole[at]
        for y in range(y1 - y0):
            for x in range(x1 - x0):
                off = {FRONT: abs(2 * x + 1 - 16) // 2, RIGHT: 8 + 15 - x, LEFT: 8 + x, BACK: 24 + min(x, 15 - x)}[at]
                yield at, x, y, off, x0 + x, y0 + y


def glasses(c, own):
    for at, x, y, off, px, py in round_head(GLASSES):
        if at == FRONT:
            across = off - 1
            rim = 0 <= across <= 6 and 2 <= y <= 7 and (across in (0, 6) or y in (2, 7)) and not (across in (0, 6) and y in (2, 7))
            if rim or off == 0 and y == 4:
                c.put(px, py, shade(214 if y == 7 else 240))
            elif 0 < across < 6 and 2 < y < 7 and (x + y) % 8 == 0:
                own.put(px, py, GLASS)
        elif at != BACK and y == 3 and off < 21 or at != BACK and y == 4 and 19 <= off < 22:
            c.put(px, py, shade(220))


def visor(c, own):
    for at, x, y, off, px, py in round_head(VISOR):
        top, foot = (1, 6) if off < 8 else (2, 5) if off < 16 else (3, 4)
        if top <= y <= foot:
            c.put(px, py, shade(248 if y == top else 188 if y == foot else 224))
            if off < 7 and y in (3, 4) and off % 2 == 0:
                own.put(px, py, DARK)


def eyepatch(c, own):
    for at, x, y, off, px, py in round_head(EYEPATCH):
        if at == FRONT and 1 <= x <= 6 and 2 <= y <= 7 and not (x in (1, 6) and y == 7):
            c.put(px, py, shade(250 if y == 2 or x == 1 else 206))
            if (x, y) in ((3, 4), (4, 4), (3, 5), (4, 5)):
                own.put(px, py, GOLD)
        elif y == (1 if at != FRONT else 2 - x // 8):
            c.put(px, py, shade(214))


def scarf(c, own):
    for box in (SCARF, SCARF_LONG, SCARF_SHORT):
        for at, (x0, y0, x1, y1) in enumerate(net(box)):
            for y in range(y1 - y0):
                for x in range(x1 - x0):
                    knit = 14 if (x + y // 2) % 3 == 0 else 0
                    fold = 24 if box is SCARF and at > BOTTOM and y in (2, 3) and (x // 5) % 2 else 0
                    light = 236 - knit - fold - (46 if at == BOTTOM else 0) + 10 * (scatter(x0 + x, y0 + y, 137) - 0.5)
                    fringe = box is not SCARF and at > BOTTOM and y1 - y0 - 1 - y < 2
                    if not fringe or x % 2 == 0:
                        c.put(x0 + x, y0 + y, shade(light - (20 if fringe else 0)))


def sheets():
    dyed, own = Canvas(256, 128), Canvas(256, 128)
    for draw in (straw, striped, ears, bow, glasses, visor, eyepatch, scarf):
        draw(dyed, own)
    return dyed, own


def closet_extras():
    return sheets()[0]


def closet_extras_own():
    return sheets()[1]


# ---- The coat ----

COAT, LINING = (244, 243, 240), (142, 142, 148)


def coat_pixels():
    """What each pixel of the coat is, cloth or edge, and the light on it, from -1 to 1: long soft folds, and hems a little raised."""
    out = {}

    def lay(rect, what, lightest=0.0, hem=0, seed=0):
        x0, y0, x1, y1 = rect
        for y in range(y0, y1):
            for x in range(x0, x1):
                fold = 0.34 * (cloud(x, y, 8, 141 + seed, 256, 256, 32) - 0.5)
                edge = hem and y >= y1 - hem
                out[x, y] = (EDGE if edge else what, lightest + (0.06 if edge else 0.0) + (min(0.12, fold) if fold > 0 else fold))

    top, _, right, front, left, back = faces(64, 64, 32, 48, 16)
    for rect in (top, right, front, left, back):
        lay(rect, CLOTH)
    x0, y0, x1, y1 = front
    for y in range(y0, y1):  # open in front, a band along each side of the opening
        half = min(10, 4 + (y - y0) // 3)
        for x in range(x0 + 16 - half, x1 - 16 + half):
            out.pop((x, y), None)
        for x in (*range(x0 + 13 - half, x0 + 16 - half), *range(x1 - 16 + half, x1 - 13 + half)):
            out[x, y] = (EDGE, 0.08)
    lay((176, 64, 192, 80), CLOTH)
    lay((160, 80, 224, 116), CLOTH, hem=5)
    for u, what in ((0, CLOTH), (96, EDGE)):
        _, _, right, _, left, tail = faces(u, 128, 32, 24, 16)
        for rect in (right, left, tail):
            lay(rect, what, -0.1 if what == EDGE else 0.0, hem=5)
    return out


def coat():
    from finish import lit
    c = Canvas(256, 256)
    for (x, y), (what, light) in coat_pixels().items():
        c.put(x, y, lit((COAT if what == CLOTH else LINING) + (255,), light))
    return c


def coat_parts():
    c = Canvas(256, 256)
    for (x, y), (what, light) in coat_pixels().items():
        c.put(x, y, (what, max(0, min(255, int(128.5 + 127 * light))), 0, 255))
    return c


TEXTURES = {"entity/closet_extras.png": closet_extras, "entity/closet_extras_own.png": closet_extras_own, "models/armor/coat.png": coat, "models/armor/closet/coat.png": coat_parts}
