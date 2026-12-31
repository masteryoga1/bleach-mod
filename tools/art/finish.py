"""The last touch on small flat drawings: twice the pixels, with folds in cloth and light on steel.

A drawing keeps its shape, its colours and its place on the sheet. Each pixel becomes four, slanting lines lose their
steps, and the light is laid over what was there.
"""

from paint import CLEAR, Canvas, cloud, mix

DUSK, DAWN = (34, 38, 62, 255), (255, 250, 236, 255)


def doubled(c, smooth=True):
    """Twice as wide and high, with the steps of slanting lines cut to half (Scale2x) if smooth. What is clear stays
    clear, and what is not stays so, for a hole at a box's corner would show."""
    out = Canvas(c.width * 2, c.height * 2)
    for y in range(c.height):
        for x in range(c.width):
            here = c.get(x, y)
            up, left, right, down = c.get(x, y - 1), c.get(x - 1, y), c.get(x + 1, y), c.get(x, y + 1)
            four = [here] * 4
            if smooth and up != down and left != right:
                four = [left if left == up else here, right if right == up else here,
                        left if left == down else here, right if right == down else here]
            for i, colour in enumerate(four):
                out.put(2 * x + i % 2, 2 * y + i // 2, here if CLEAR in (here, colour) else colour)
    return out


def lit(colour, light):
    """A colour under this much light, -1 to 1: shadow leans to blue, light to warm white."""
    return mix(colour, DAWN if light > 0 else DUSK, min(1, abs(light))) if light and colour != CLEAR else colour


def folds(wide, high, lines):
    """The light on a side this big: each line (x0, y0, x1, y1) is a fold, bright along its ridge, with its shadow
    to the right of it, or under it if it lies flatter than it stands. Both fade at the ends."""
    light = [[0.0] * wide for _ in range(high)]

    def add(x, y, much):
        if 0 <= x < wide and 0 <= y < high:
            light[y][x] += much
    for x0, y0, x1, y1 in lines:
        steep = abs(y1 - y0) >= abs(x1 - x0)
        length = max(abs(y1 - y0), abs(x1 - x0))
        for i in range(length + 1):
            x, y = (2 * (x0 * length + (x1 - x0) * i) + length) // (2 * length), \
                   (2 * (y0 * length + (y1 - y0) * i) + length) // (2 * length)
            much = min(1.0, (i + 1) / 3, (length + 1 - i) / 3)
            for step, share in ((0, 0.14), (1, -0.2), (2, -0.09)):
                add(x + step * steep, y + step * (not steep), share * much)
    return light


# The boxes of a worn layer (HumanoidArmorLayer's model): where each net starts, and its width, height and depth.
HEAD, BODY, ARM, LEG = (0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)
NONE = folds(16, 24, [])
# From the shoulders to the belt, and bunched above it.
CHEST = folds(16, 24, [(1, 7, 4, 19), (14, 6, 11, 18), (6, 14, 7, 23), (9, 17, 10, 23), (13, 19, 14, 23), (4, 12, 8, 14)])
SPINE = folds(16, 24, [(2, 4, 5, 17), (13, 5, 10, 17), (7, 9, 8, 23), (3, 18, 4, 23), (12, 17, 13, 23)])
FLANK = folds(8, 24, [(1, 6, 3, 18), (5, 10, 5, 23), (6, 3, 4, 8)])
# Bent at the elbow.
SLEEVE = folds(8, 24, [(0, 9, 6, 12), (1, 15, 7, 17), (5, 2, 6, 8), (2, 19, 3, 23)])
# Pressed pleats, all the way down.
PLEATS = folds(8, 24, [(1, 0, 1, 26), (5, 0, 5, 26)])
WAIST = folds(16, 24, [(x, 20, x, 26) for x in (1, 5, 9, 13)])


def side(box, across, trousers):
    """The folds on the side of a box this far across its net, and how far across that side it is."""
    if box == BODY:
        if trousers:
            return WAIST, across % 16
        if across >= 32:
            return SPINE, across - 32
        return (CHEST, across - 8) if 8 <= across < 24 else (FLANK, across % 8)
    if box == ARM:
        return SLEEVE, across % 8
    return (PLEATS if box == LEG and trousers else NONE), across % 8


def lights(flat, trousers=False):
    """The light on every pixel of a layer of clothes drawn from flat with twice the pixels: ((x, y), light) each."""
    for box in (HEAD, BODY, ARM, LEG):
        u, v, w, h, d = (2 * n for n in box)
        for y in range(v, v + d + h):
            for x in range(u, u + 2 * (w + d)):
                down = y - v - d
                if down < 0:                         # the top, and the underside
                    yield (x, y), 0.05 if x < u + d + w else -0.2
                    continue
                map_, at = side(box, x - u, trousers)
                light = map_[down][at] if box != HEAD else 0.0
                light += (cloud(x, y, 8, 3, 64, 32) - 0.5) * 0.2 + 0.07 - 0.14 * down / h
                if y % 2 == 0 and down > 0 and flat.get(x // 2, y // 2) != flat.get(x // 2, y // 2 - 1) != CLEAR:
                    light -= 0.16
                yield (x, y), light


def worn(draw, trousers=False, smooth=True):
    """A layer of clothes with folds, light from above, and a shadow under whatever lies over the cloth."""
    def finished():
        flat = draw()
        c = doubled(flat, smooth)
        for at, light in lights(flat, trousers):
            if c.get(*at) != CLEAR:
                c.put(*at, lit(c.get(*at), light))
        return c
    finished.__name__ = draw.__name__
    return finished


def held_light(flat, x, y):
    """The light on a pixel of a thing in the bag: from the upper left, with its lower right edge in shade."""
    colour = flat.get(x, y)
    light = (cloud(x, y, 4, 5) - 0.5) * 0.18
    if CLEAR in (flat.get(x + 1, y), flat.get(x, y + 1)):
        light -= 0.3
    elif CLEAR in (flat.get(x - 1, y), flat.get(x, y - 1)):
        light += 0.22
    elif flat.get(x, y - 1) != colour or flat.get(x - 1, y) != colour:
        light -= 0.14
    return light


def item(draw, smooth=None):
    """The picture of a thing in the bag, lit (held_light); drawn with twice the pixels if smooth is given, which is
    doubled()'s."""
    def finished():
        flat = draw() if smooth is None else doubled(draw(), smooth)
        c = Canvas(flat.width, flat.height)
        for y in range(flat.height):
            for x in range(flat.width):
                if flat.get(x, y) != CLEAR:
                    c.put(x, y, lit(flat.get(x, y), held_light(flat, x, y)))
        return c
    finished.__name__ = draw.__name__
    return finished


def blade_of(plain, steel):
    """Where the plain sword has its blade, by pixel, and of which of the three steels."""
    return {(x, y): plain.get(x, y) for y in range(plain.height) for x in range(plain.width) if plain.get(x, y) in steel}


def has_blade(flat, blade):
    """Whether a sheet of 16 by 16 is the plain sword with a hilt of its own. Its blade may be shorter, not another."""
    there = [flat.get(*at) == colour for at, colour in blade.items() if flat.get(*at) != CLEAR]
    return flat.width == 16 == flat.height and all(there) and 2 * len(there) > len(blade)


def forged(draw, blade, steel):
    """The plain sword, or one that differs from it in its hilt, with twice the pixels: a slender blade, a little bent,
    with a ground edge and a wavy temper line, and the hilt as it was drawn, lit from above. steel is spine, flat, edge."""
    def finished():
        flat = draw()
        spine, body, edge = steel
        c = Canvas(32, 32)
        mine = [at for at, colour in blade.items() if flat.get(*at) == colour]
        reach = 2 * max(x for x, y in mine) + 2
        first = 10
        for x in range(first - 2, reach):
            bend = 1 if 6 <= x - first <= 16 else 0                    # the back swells between its ends
            left = reach - 1 - x                                           # pixels to the point
            row = [mix(spine, DUSK, 0.45), spine, body, mix(body, DAWN, 0.35) if (x // 2) % 3 else body, edge]
            for step, colour in enumerate(row):
                if left < 3 and step < 3 - left:
                    continue
                c.put(x, 31 - x - 2 + step - bend + 1, colour)
        rest = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                if (x, y) not in mine:
                    rest.put(x, y, flat.get(x, y))
        hilt = doubled(rest)
        for y in range(32):
            for x in range(32):
                colour = hilt.get(x, y)
                if colour == CLEAR:
                    continue
                light = 0.0
                if CLEAR in (hilt.get(x + 1, y), hilt.get(x, y + 1)):
                    light = -0.28
                elif CLEAR in (hilt.get(x - 1, y), hilt.get(x, y - 1)):
                    light = 0.24
                c.put(x, y, lit(colour, light))
        return c
    finished.__name__ = draw.__name__
    return finished


CLOTHES = ("shihakusho", "academy_uniform", "academy_uniform_red", "quincy_garb", "wandenreich", "arrancar_uniform")
CLOTHES_HELD = ("shihakusho_kosode", "shihakusho_hakama", "waraji", "academy_kosode", "academy_kosode_red", "academy_hakama",
                "academy_hakama_red", "quincy_tunic", "quincy_trousers", "quincy_shoes", "wandenreich_cap",
                "wandenreich_coat", "wandenreich_trousers", "wandenreich_boots", "arrancar_jacket", "arrancar_hakama",
                "arrancar_zori")
# With small marks that lose their shape when their corners are cut.
STRAIGHT = ("quincy_garb", "wandenreich", "quincy_tunic", "wandenreich_cap", "wandenreich_coat")


def finish(textures, plain, steel):
    """The drawings of textures that get this touch: the clothes anyone may wear, a few plain things, and the plain sword
    with every sealed blade made from it. Released blades and the clothes of people with names stay as they are."""
    done = {}
    for name in CLOTHES:
        for layer in (1, 2):
            path = "models/armor/%s_layer_%d.png" % (name, layer)
            done[path] = worn(textures[path], layer == 2, name not in STRAIGHT)
    for name in CLOTHES_HELD:
        path = "item/%s.png" % name
        done[path] = item(textures[path], name not in STRAIGHT)
    for name in ("mask_fragment", "shoji_door", "wicket"):
        path = "item/%s.png" % name
        done[path] = item(textures[path])
    blade = blade_of(plain(), steel)
    for path, draw in textures.items():
        if path.startswith("item/") and not path.endswith("_shikai.png") and has_blade(draw(), blade):
            done[path] = forged(draw, blade, steel)
    return done
