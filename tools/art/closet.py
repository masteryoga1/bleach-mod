"""What the closet dresses clothes with: which pixels of each layer and each bag picture are its cloth and which its edges, so that the
game can dye them; the pictures sewn on; and the closet itself, in the tones of furniture.py."""
from blocks import GOLD, WOOD, timber
from finish import ARM, BODY, HEAD, LEG, doubled, held_light, lights, lit
from paint import CLEAR, Canvas, art, cloud, mix, pick, scatter, tones

# ---- What is dyed ----

# In red, what a pixel is; in green, the light on it, 128 for none. ClothesTextures reads them.
KEPT, CLOTH, EDGE = 0, 128, 255
FOLD = -0.16


def sewn(cloth, edge=(), fold=()):
    """What the pixels of some clothes are by their flat colour, and the light they have beside their neighbours'."""
    return {**{colour: (CLOTH, 0.0) for colour in cloth}, **{colour: (CLOTH, FOLD) for colour in fold},
            **{colour: (EDGE, FOLD / 2 if at else 0.0) for at, colour in enumerate(edge)}}


class Clothes:
    """A set of clothes: what its pixels are (sewn) above the waist and the cap, on the legs, on the row of the ties there, and on the
    feet, with its pictures in the bag, each {name: "top", "legs" or "feet"}."""

    def __init__(self, top, legs=None, ties=None, feet=None, items=None):
        self.top, self.legs, self.feet, self.items = top, legs or top, feet or top, items or {}
        self.ties = {**self.legs, **(ties or {})}


def parts(draw, clothes, trousers, smooth):
    """The sheet that tells what may be dyed on a layer that finish.worn draws from draw."""
    def finished():
        flat = draw()
        c = doubled(flat, smooth)
        for (x, y), light in lights(flat, trousers):
            colour = c.get(x, y)
            if colour == CLEAR:
                continue
            what = (clothes.ties if y // 2 == 27 else clothes.legs) if trousers else clothes.feet if x < 32 <= y else clothes.top
            part, own = what.get(colour, (KEPT, 0.0))
            c.put(x, y, (part, max(0, min(255, int(128.5 + 127 * (light + own)))), 0, 255))
        return c
    finished.__name__ = draw.__name__ + "_parts"
    return finished


def in_bag(draw, clothes, where, smooth, wanted):
    """The cloth, or the edges, of a picture in the bag, or what is neither: grey, for the game to dye, the last in its own colours."""
    def finished():
        flat = doubled(draw(), smooth)
        c = Canvas(flat.width, flat.height)
        for y in range(flat.height):
            for x in range(flat.width):
                colour = flat.get(x, y)
                what = clothes.ties if where == "legs" and y // 2 == 3 else getattr(clothes, where)
                part, own = what.get(colour, (KEPT, 0.0))
                if colour != CLEAR and part == wanted:
                    light = held_light(flat, x, y) + own
                    grey = max(60, min(255, int(222 + (light * 33 if light > 0 else light * 300))))
                    c.put(x, y, lit(colour, light) if part == KEPT else (grey, grey, grey, 255))
        return c
    finished.__name__ = draw.__name__ + "_part"
    return finished


def clothes(textures, sets, straight):
    """The sheets for each set, {name: Clothes}, from the textures as they are drawn before finish.py goes over them."""
    done = {}
    for name, one in sets.items():
        for layer in (1, 2):
            path = "models/armor/%s_layer_%d.png" % (name, layer)
            done["models/armor/closet/%s_layer_%d.png" % (name, layer)] = parts(textures[path], one, layer == 2, name not in straight)
        for item, where in one.items.items():
            for part, called in ((CLOTH, "cloth"), (EDGE, "edge"), (KEPT, "rest")):
                draw = in_bag(textures["item/%s.png" % item], one, where, item not in straight, part)
                if part != KEPT or any(colour != CLEAR for row in draw().rows for colour in row):
                    done["item/closet/%s_%s.png" % (item, called)] = draw
    return done


# ---- The pictures ----

# A picture is a function of where a pixel is, on a sheet twice the model's size, that gives how light its ink is there, 1 for the ink itself
# and less for a shade of it, or None. "across" runs round the box from the wearer's right side over the front and the left side to the
# back, "down" from its top; on the legs it goes on from the body's.
AROUND = {BODY: 48, ARM: 32, LEG: 32, HEAD: 64}


def tile(lines, wide, high, x, y, inks="#+-"):
    """The pixel of a small drawing repeated every wide by high: # the ink, + and - its shades."""
    row = lines[y % high] if y % high < len(lines) else ""
    letter = row[x % wide] if x % wide < len(row) else " "
    return {"#": 1.0, "+": 0.72, "-": 0.5}.get(letter)


def placed(lines, x, y, left, top):
    """The pixel of a drawing laid down once, its top left corner here."""
    return tile(lines, 999, 999, x - left, y - top) if x >= left and y >= top else None


def middle(lines, x, y, centre, high):
    """The same by its middle."""
    return placed(lines, x, y, centre - max(map(len, lines)) // 2, high - len(lines) // 2)


def emblem(big, small):
    """A picture on the back, with a small one on the breast, the sleeves, the thighs and the cap's sides."""
    def of(box, x, y):
        if box == BODY:
            return middle(big, x, y, 40, 11) or middle(small, x, y, 20, 8)
        if box == ARM:
            return middle(small, x, y, 4, 7) or middle(small, x, y, 20, 7)
        if box == LEG:
            return middle(small, x, y, 4, 32) or middle(small, x, y, 20, 32) or (tile(("##",), 8, 99, x, 0) if y >= 46 else None)
        return middle(small, x, y, 8, 3) or middle(small, x, y, 40, 3)
    return of


def around(lines, wide, high):
    """A picture repeated all over."""
    return lambda box, x, y: tile(lines, wide, high, x, y)


def flames(box, x, y):
    """Tongues of fire that rise from every hem."""
    tall = (5, 7, 10, 12, 9, 6, 4, 6, 8, 11, 14, 10, 7, 5, 3, 4)[x % 16]
    if box == ARM:
        up = 20 - y
    elif box == LEG:
        up = 47 - y if y < 42 else 6 - (y - 42)
        tall += 4
    elif box == BODY:
        up = 23 - y
    else:
        up, tall = 6 - y, tall // 2
    if up < 0 or up >= tall:
        return None
    return 1.0 if up < tall * 0.45 else 0.72 if up < tall * 0.8 else 0.5


def lightning(box, x, y):
    """Bolts that run down the back, the front, the sleeves and the legs."""
    bolt = ("....##", "...##.", "..##..", ".##...", "#####.", "...##.", "..##..", ".##...", ".#....", "#.....")
    if box == BODY:
        return middle(("......###", ".....###.", "....###..", "...###...", "..###....", ".#######.", "....###..", "...###...", "..###....", ".###.....",
                       ".##......", "##.......", "#........"), x, y, 40, 11) or placed(bolt, x, y, 10, 5) or placed(bolt, x, y, 17, 9)
    if box == HEAD:
        return tile(("..##", ".##.", "####", ".##.", ".#.."), 8, 99, x, y)
    return tile(bolt, 16, 14, x, y)


def snow(box, x, y):
    return tile(("..#..", "#.#.#", ".###.", "#.#.#", "..#..", "", "........#", "", "...........#.#", "............#", "...........#.#", ".#", "", "......+", ""),
                16, 16, x, y)


MOON = ("....#####...", "..######....", ".#####......", ".####.......", "####........", "####........", "####........", "#####......#", "######....##",
        ".##########.", "..########..", "....####....")
MOON_SMALL = (".##.", "##..", "##..", "####", ".##.")
HOLLOW = ("..#######..", ".#########.", "###########", "###########", "#...###...#", "#....#....#", "##...#...##", "#####.#####", ".####.####.", ".#########.",
          ".#.#.#.#.#.", ".#.#.#.#.#.", "..#.#.#.#..")
HOLLOW_SMALL = (".###.", "#####", "#.#.#", "#####", ".#.#.")
CROSS = ("....##....", "....##....", "...####...", "....##....", ".#..##..#.", "##########", "##########", ".#..##..#.", "....##....", "....##....", "....##....",
         "...####...", "....##....", "....##....")
CROSS_SMALL = ("..#..", "..#..", "#####", "..#..", "..#..", "..#..")
WINGS = ("##............##", "###..........###", "####........####", ".####......####.", "######....######", ".#####....#####.", "..#####..#####..", ".######..######.",
         "..####....####..", "...###....###...", "..###......###..", "...#........#...")
WINGS_SMALL = ("#...#", "##.##", ".#.#.", ".#.#.")
CLAWS = ("...#....#....#..", "...#....#....#..", "..##...##...##..", "..##...##...##..", "..#....#....#...", ".##...##...##...", ".##...##...##...", ".#....#....#....",
         "##...##...##....", "##...##...##....", "#....#....#.....", "#....#....#.....")
CLAWS_SMALL = ("..#.#.#", ".#.#.#.", ".#.#.#.", "#.#.#..")

# By the names of ClothesLook.Picture.
PICTURES = {
    "stripes": around(("#...",) * 4, 4, 4),
    "bands": around(("########",) * 2, 8, 6),
    "checks": around(("####....",) * 4 + ("....####",) * 4, 8, 8),
    "waves": around(("..####..", ".#....#.", "#..##..#", "..#..#..", "##....##", "..#..#..", "#..##..#", ".#....#."), 8, 8),
    "flames": flames,
    "blossoms": around(("..#..", ".###.", "##+##", ".###.", ".#.#.", "", "..........#..", ".........###.", "........##+##", ".........###.", ".........#.#.", "", "...##", "...#", "", ""),
                       16, 16),
    "stars": around(("...#", "...#", ".#####", "..###", "..#.#", "", "...........#", "..........###", "...........#", "", "", ".....#", "....###", ".....#", "", ""), 16, 16),
    "snow": snow,
    "lightning": lightning,
    "claws": emblem(CLAWS, CLAWS_SMALL),
    "moon": emblem(MOON, MOON_SMALL),
    "hollow": emblem(HOLLOW, HOLLOW_SMALL),
    "cross": emblem(CROSS, CROSS_SMALL),
    "wings": emblem(WINGS, WINGS_SMALL),
}


def picture(of):
    """The sheet of a picture, for either layer: white where its ink is, in greys for its shades."""
    def draw():
        c = Canvas(128, 64)
        for box in (BODY, ARM, LEG, HEAD):
            u, v, w, h, d = (2 * n for n in box)
            for y in range(h):
                for x in range(AROUND[box]):
                    tone = of(box, x, y + (24 if box == LEG else 0))
                    if tone:
                        grey = int(255 * tone)
                        c.put(u + x, v + d + y, (grey, grey, grey, 255))
        return c
    draw.__name__ = "picture"
    return draw


TEXTURES = {"models/armor/closet/picture/%s.png" % name: picture(of) for name, of in PICTURES.items()}


# ---- The closet ----

MIRROR = tones("7f9fb4", "93b3c6", "a9c7d7", "bfd9e5", "d6e9f0", "eef8fb")


def closet_front(lower):
    """A half of the closet's two doors: a mirror in a brass frame on the left one, a raised panel on the right one, and a knob."""
    def draw():
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                c.put(x, y, pick(WOOD, 0.30 + timber(x, y, 101)))
        for x in range(16):
            c.put(x, 15 if lower else 0, WOOD[2 if lower else 6])
        for y in range(16):
            c.put(0, y, WOOD[6])
            c.put(7, y, WOOD[1])
            c.put(8, y, WOOD[6])
            c.put(15, y, WOOD[1])
        top, foot = (0, 13) if lower else (3, 16)
        for y in range(top, foot):
            for x in range(10, 14):
                rim = 0.16 if x == 10 or y == top and not lower else -0.16 if x == 13 or y == foot - 1 and lower else 0.0
                c.put(x, y, pick(WOOD, 0.80 + rim + 0.3 * (cloud(x, y, 4, 103, 16, 16, 1) - 0.5)))
        for y in range(top, foot):
            for x in range(1, 7):
                if x in (1, 6) or y == (foot - 1 if lower else top):
                    c.put(x, y, GOLD[4 if x == 1 or not lower and y == top else 2])
                else:
                    shine = (x + y + (16 if lower else 0)) % 11
                    c.put(x, y, pick(MIRROR, 0.30 + (0.5 if shine in (0, 1) else 0.28 if shine == 3 else 0.0) + 0.1 * (scatter(x, y, 105) - 0.5)))
        if lower:
            c.put(9, 0, GOLD[4])
            c.put(9, 1, GOLD[2])
        return c
    draw.__name__ = "closet_front_" + ("bottom" if lower else "top")
    return draw


def closet_side(lower):
    """Its side, and its back: upright boards between a foot and a cornice."""
    def draw():
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                c.put(x, y, pick(WOOD, 0.22 + timber(x, y, 107) - (0.2 if x % 5 == 0 else 0.0)))
        for x in range(16):
            for y in ((13, 14, 15) if lower else (0, 1)):
                c.put(x, y, pick(WOOD, (0.95 if y in (0, 13) else 0.7) + 0.2 * (cloud(x, y, 4, 109, 16, 16, 1) - 0.5)))
        return c
    draw.__name__ = "closet_side_" + ("bottom" if lower else "top")
    return draw


def closet_top():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            rim = 0.2 if x in (0, 15) or y in (0, 15) else 0.0
            c.put(x, y, pick(WOOD, 0.45 + rim + 0.6 * (timber(x, y, 111, across=True) - 0.34)))
    return c


TEXTURES.update({
    "block/closet_front_top.png": closet_front(False),
    "block/closet_front_bottom.png": closet_front(True),
    "block/closet_side_top.png": closet_side(False),
    "block/closet_side_bottom.png": closet_side(True),
    "block/closet_top.png": closet_top,
})
