"""The mod's blocks: stone, plaster, tiles, sand, paper and straw, sixteen pixels a side.

Light falls from the top left, as it does on the game's own blocks. What walls are made of keeps few marks that catch the
eye, for a mark is seen again on every block of a wall.
"""
from paint import Canvas, art, cloud, grain, mix, pick, scatter, tile, tones

# The whites read apart: sand and its stone are warm, quartz neutral, Las Noches cold and the brightest, plaster a cream.
SEKKISEKI = tones("8f8f8a", "a9a9a3", "c0c0b9", "cdcdc6", "d8d8d1", "e2e2dc", "ecece7")
PLASTER = tones("dcd9ce", "e3e0d6", "e9e6dd", "eeece4", "f2f0e9")
BLACK_PLASTER = tones("2f2f34", "35353a", "3a3a40", "404046", "46464d")
ROOF = tones("23272f", "2f343f", "3d4350", "4d5463", "5f6777", "747d8e", "8d96a6")
SAND = tones("cfcabb", "dcd8cb", "e5e2d7", "ebe9e0", "f1efe8", "f8f7f2")
SANDSTONE = tones("b3ad99", "c6c1ae", "d3cfbe", "dddacb", "e5e3d6", "edebe1")
QUARTZ = tones("a9adad", "c3c7c6", "d6d9d7", "e3e5e3", "edeeec", "f6f7f5")
LAS_NOCHES = tones("aab0c0", "c5cad7", "dbdfe8", "e8ebf1", "f1f3f7", "f8f9fb", "ffffff")
TRIM = tones("15151a", "1e1e24", "26262d", "2f2f38", "3c3c47", "50505e")
SKY = tones("76aae4", "79ace6", "7cafe7", "7fb1e8")
HELL = tones("120b0e", "1a1115", "24181c", "2e1f22", "3a282a", "483234")
EMBER = tones("5a1614", "8c2418", "c4401c")
IRON = tones("0f0f13", "18181d", "222228", "2c2c34", "3a3a44", "50505c", "6c6c7a")
RUST = tones("3c2219", "573020", "6e3f28")
SILBERN = tones("7d90ae", "9aacc7", "b4c3d9", "c8d4e5", "d7e0ed", "e4ebf5", "f2f6fc")
SILBERN_DARK = tones("4c5d7c", "5d6f90", "6d80a2", "7c90b1", "8c9fbf", "a0b2cf", "bccbe2")
CREST = tones("16357e", "2450a8", "3a6cc8", "6b9be8", "a9cbfa")
PALACE = tones("c2b590", "d6cbab", "e5dcc4", "eee8d6", "f4f0e3", "faf8f0", "ffffff")
GOLD = tones("6f4a12", "94681c", "ba8a2c", "daae44", "f0cd6a", "fbe7a2")
LACQUER = tones("4a0b10", "6a1015", "87161a", "a32020", "bd3128", "d44f3c", "ea7f62")
WOOD = tones("23170e", "2f2014", "3d2b1c", "4b3624", "5b432e", "6d5239", "826547")
PAPER = tones("cfc8b2", "ddd7c3", "e6e1d0", "ede9da", "f4f1e6")
STRAW = tones("8c8448", "a39b5a", "b5ad69", "c4bd79", "d1cb8b", "dfdaa2")
HEM = tones("151d1b", "1e2926", "2a3834", "7d6a30", "b39a4c")
CLOTH = tones("b9b4a6", "d3cfc3", "e4e1d7", "efede6", "f7f6f1")
INK = tones("16141a", "25222b", "3d3944")
CURRENT = tones("4a2a9c", "5f3bb4", "7650c8", "9470de", "b898f2", "dccafc", "f6efff")


def stone(c, x0, y0, x1, y1, row, seed, base=0.62, rough=0.30, wide=16, high=16):
    """One cut stone: its own shade of grey, lit along its top and left edges and dark along the other two."""
    own = base + 0.10 * (scatter(x0, y0, seed) - 0.5)
    for y in range(y0, y1):
        for x in range(x0, x1):
            light = own + rough * (grain(x % wide, y % high, seed + 3, wide, high) - 0.5)
            if y == y0 or x == x0:
                light += 0.16
            if y == y1 - 1 or x == x1 - 1:
                light -= 0.15
            c.put(x % wide, y % high, pick(row, light))


def ashlar(row, seed, joint=0, **look):
    """Two courses of long cut stones, the lower one half a stone along."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, row[joint])
    stone(c, 0, 0, 15, 7, row, seed, **look)
    stone(c, 8, 8, 23, 15, row, seed + 1, **look)
    return c


def sekkiseki():
    """Sekkiseki: big pale blocks, a chip out of one and a hair crack in the other."""
    c = ashlar(SEKKISEKI, 11, joint=1)
    for x, y, tone in ((11, 6, 1), (12, 6, 1), (12, 5, 2), (3, 9, 2), (4, 10, 2), (4, 11, 3), (5, 11, 2)):
        c.put(x, y, SEKKISEKI[tone])
    return c


def sekkiseki_whole():
    """Sekkiseki in one long stone to a course, which breaks up the rows of the first."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SEKKISEKI[1])
    stone(c, 0, 0, 15, 7, SEKKISEKI, 29)
    stone(c, 8, 8, 23, 15, SEKKISEKI, 37)
    return c


def white_plaster():
    """Lime plaster: almost even, with the slow clouds a trowel leaves."""
    return tile(lambda x, y: 0.15 + 0.75 * grain(x, y, 5), PLASTER)


def black_plaster():
    return tile(lambda x, y: 0.12 + 0.78 * grain(x, y, 7), BLACK_PLASTER)


def roof_tiles():
    """Kawara: round tiles over troughs, two of each across, in two courses. The foot of each round tile is a lit lip that
    throws a shadow on the one below; the trough's own lip lies half a course off."""
    c = Canvas(16, 16)
    course = ["23442011",
              "12331011",
              "23442022",
              "23442233",
              "23442000",
              "23441000",
              "34553011",
              "45664011"]
    foot = "11111011"
    for y in range(16):
        for x in range(16):
            row = foot if y % 8 == 0 else course[y % 8]
            tone = int(row[x % 8])
            if tone > 1 and scatter(x, y, 3) > 0.92:
                tone -= 1
            c.put(x, y, ROOF[tone])
    return c


def timber(x, y, seed=0, across=False):
    """The light on a wooden bar whose grain runs up, or across."""
    a, b = (y, x) if across else (x, y)
    return 0.34 + 0.5 * (cloud(a, b, 1, seed, 16, 16, 8) - 0.5) + 0.25 * (scatter(a, b // 4, seed + 1) - 0.5)


def pane(c, x, y, edge):
    """Shōji paper, a little darker where the lattice shades it, let through by the light."""
    light = 0.86 - 0.22 * edge + 0.22 * (cloud(x, y, 4, 41) - 0.5)
    red, green, blue, _ = pick(PAPER, light)
    c.put(x, y, (red, green, blue, 214))


def lattice(c, posts, bars, y0=0, y1=16):
    """Paper on a lattice with upright posts and level bars at these pixels, each bar lit on top."""
    for y in range(y0, y1):
        for x in range(16):
            if x in posts:
                c.put(x, y, pick(WOOD, timber(x, y, 17) + (0.10 if x - 1 not in posts else -0.02)))
            elif y in bars:
                c.put(x, y, pick(WOOD, timber(x, y, 19, True) + 0.06))
            else:
                pane(c, x, y, 1 if y - 1 in bars or x - 1 in posts else 0)


def shoji():
    """Shōji: see-through paper on a dark wooden lattice of three by three panes, its frame on every edge, so shōji in a
    row read as one screen through the pane's cut-out."""
    c = Canvas(16, 16)
    lattice(c, (0, 5, 10, 15), (0, 5, 10, 15))
    return c


def shoji_top():
    """The top and bottom edge of a shōji pane, and its post: the frame's bare wood."""
    return tile(lambda x, y: timber(x, y, 17) + 0.04, WOOD)


def shoji_door(lower):
    """A half of the shōji door: a shōji panel in a frame two pixels wide, its lattice running on from half to half;
    the lower half ends in a wooden kick panel, with the pull above it."""
    def draw():
        c = Canvas(16, 16)
        lattice(c, (0, 1, 5, 10, 14, 15), (0, 5, 10) if lower else (0, 1, 5, 10, 15))
        if lower:
            for y in range(10, 16):
                for x in range(2, 14):
                    rim = 0.16 if y == 11 else -0.16 if y in (10, 15) else 0
                    c.put(x, y, pick(WOOD, 0.62 + rim + 0.35 * (cloud(x, y, 4, 23, 16, 16, 1) - 0.5)))
            for y in (6, 7, 8):
                c.put(12, y, WOOD[1])
                c.put(13, y, GOLD[2 if y < 8 else 1])
        return c
    draw.__name__ = "shoji_door_" + ("bottom" if lower else "top")
    return draw


def tatami():
    """Tatami's face: rush woven in fine ribs across the mat, with a dark cloth hem down its two long sides, a gold thread
    worked into it."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            rib = 0.10 if y % 2 else -0.08
            strand = 0.16 * (scatter(x // 2, y, 9) - 0.5) + 0.16 * (cloud(x, y, 8, 13) - 0.5)
            c.put(x, y, pick(STRAW, 0.62 + rib + strand))
    for side in (0, 14):
        for y in range(16):
            for x in (0, 1):
                c.put(side + x, y, HEM[1 + (x + y) % 2])
        for y in range(1, 16, 4):
            c.put(side + (0 if side else 1), y, HEM[4])
            c.put(side + (0 if side else 1), y + 1, HEM[3])
    return c


def tatami_side():
    """Tatami's sides: the pressed straw of its core in layers, stitched through."""
    return tile(lambda x, y: 0.42 + (0.20 if y % 4 in (1, 2) else -0.10) + 0.34 * (scatter(x // 3 + y * 5, y, 21) - 0.5)
                - (0.22 if x % 8 == 3 and y % 4 != 3 else 0), STRAW)


def white_sand():
    """Hueco Mundo's sand: fine and pale, in soft drifts."""
    return tile(lambda x, y: 0.10 + 0.42 * grain(x, y, 31) + 0.42 * scatter(x, y, 33), SAND)


def white_sandstone():
    """White sandstone's side: a smooth cap, then beds the wind laid down, then a rough foot."""
    def light(x, y):
        if y < 3:
            return (0.92, 0.74, 0.40)[y] + 0.10 * (scatter(x, y, 3) - 0.5)
        wave = (y + (1 if cloud(x, 0, 4, 45) > 0.5 else 0)) % 16
        bed = {3: 0.80, 4: 0.66, 5: 0.60, 6: 0.44, 7: 0.72, 8: 0.70, 9: 0.58, 10: 0.34, 11: 0.70, 12: 0.62}.get(wave, 0.5)
        return bed + (0.30 if y > 12 else 0.16) * (scatter(x // 2, y, 47) - 0.5) - (0.22 if y == 15 else 0)
    return tile(light, SANDSTONE)


def white_sandstone_top():
    """The cap of white sandstone, and all of the smooth one: even, with a worn edge."""
    def light(x, y):
        rim = 0.12 if x == 0 or y == 0 else -0.16 if x == 15 or y == 15 else 0
        return 0.70 + rim + 0.20 * (grain(x, y, 51) - 0.5) + 0.12 * (scatter(x, y, 53) - 0.5)
    return tile(light, SANDSTONE)


def hueco_quartz():
    """Hueco quartz: a column of white crystal cut in flutes, clear veins running down it."""
    across = (0.42, 0.86, 0.97, 0.82, 0.66, 0.30, 0.70, 0.94, 0.88, 0.72, 0.30, 0.74, 0.97, 0.86, 0.68, 0.34)
    return tile(lambda x, y: across[x] + 0.22 * (cloud(x, y, 2, 61, 16, 16, 8) - 0.5), QUARTZ)


def hueco_quartz_top():
    """A quartz column's end: rings of growth about its heart."""
    def light(x, y):
        ring = max(abs(2 * x - 15), abs(2 * y - 15)) // 2
        lit = 0.05 if x + y < 15 else -0.05
        return (0.98, 0.80, 0.52, 0.90, 0.84, 0.50, 0.90, 0.36)[ring] + lit + 0.10 * (scatter(x, y, 63) - 0.5)
    return tile(light, QUARTZ)


def hueco_quartz_bricks():
    """Small bricks of the same crystal, four courses to a block."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, QUARTZ[1])
    for course in range(4):
        x = 0 if course % 2 == 0 else 4
        for brick in range(2):
            x0, y0 = x + 8 * brick, 4 * course
            stone(c, x0, y0, x0 + 7, y0 + 3, QUARTZ, 71 + 2 * course + brick, base=0.74, rough=0.2)
    return c


def las_noches_stone():
    """Las Noches' stone: great slabs cut so true that only the joints show."""
    return ashlar(LAS_NOCHES, 83, joint=1, base=0.74, rough=0.14)


def las_noches_tiles():
    """Las Noches' floor: four polished tiles to a block, a gleam across each."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            i, j = x % 8, y % 8
            light = 0.74 + 0.07 * (scatter(x // 8, y // 8, 91) - 0.5)
            if i == 7 or j == 7:
                light = 0.20
            elif i == 0 or j == 0:
                light = 0.92
            elif i == 6 or j == 6:
                light = 0.58
            elif 5 <= i + j <= 6:
                light += 0.14
            c.put(x, y, pick(LAS_NOCHES, light))
    return c


def las_noches_trim():
    """The dark band about Las Noches' walls: polished black stone between two cut lines."""
    def light(x, y):
        line = {0: 0.72, 1: 0.50, 2: 0.06, 3: 0.60, 12: 0.24, 13: 0.04, 14: 0.55, 15: 0.16}.get(y, 0.44)
        return line + 0.08 * (scatter(x // 2, y, 95) - 0.5)
    return tile(light, TRIM)


def las_noches_sky():
    """The day that lines the dome: clear blue, so nearly even that no seam shows from below."""
    return tile(lambda x, y: 0.10 + 0.80 * (0.6 * cloud(x, y, 8, 101) + 0.4 * cloud(x, y, 4, 103)), SKY)


def las_noches_screen():
    """A screen of Las Noches' control rooms: in a dark frame, a hall in violet light seen from above, lined as a picture
    sent."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c.put(x, y, TRIM[4 if x == 0 or y == 0 else 1])
                continue
            colour = mix((44, 32, 78, 255), (92, 70, 146, 255), (y - 1) / 13.0)
            if y >= 10:
                colour = mix((112, 90, 170, 255), (168, 146, 218, 255), (y - 10) / 5.0)
                if (x - 7) * 3 % (y - 6) == 0:
                    colour = mix(colour, (222, 208, 250, 255), 0.4)
            for pillar in (3, 7, 11):
                if 3 <= y <= 10 and pillar <= x < pillar + 2:
                    colour = (218, 206, 246, 255) if x == pillar else (158, 138, 208, 255)
            if y % 3 == 2:
                colour = mix(colour, (20, 14, 40, 255), 0.28)
            c.put(x, y, colour)
    return c


def hell_stone_whole():
    """Hell's rock, black and lumpy."""
    return tile(lambda x, y: 0.05 + 0.72 * grain(x, y, 111) + 0.24 * (scatter(x, y, 113) - 0.3), HELL)


def hell_stone():
    """Hell's rock broken by a crack, with an ember here and there down in it."""
    c = hell_stone_whole()
    cracks = [(2, 0), (2, 1), (3, 2), (4, 3), (4, 4), (3, 5), (5, 4), (6, 4), (7, 5), (8, 6), (8, 7), (9, 8), (11, 8), (10, 8),
              (12, 9), (13, 10), (13, 11), (7, 8), (6, 9), (5, 10), (5, 11), (4, 12), (3, 13), (2, 14), (2, 15), (14, 12),
              (15, 12), (0, 12), (1, 13)]
    for x, y in cracks:
        c.put(x, y, HELL[0])
        if c.get(x - 1, y) != HELL[0]:
            c.put(x - 1, y, HELL[4])
    for x, y, tone in ((4, 4, 1), (5, 4, 0), (8, 7, 1), (9, 8, 2), (10, 8, 1), (11, 8, 0), (5, 11, 0), (4, 12, 1), (3, 13, 0)):
        c.put(x, y, EMBER[tone])
    return c


def black_iron():
    """Hell's black iron: a plate with a raised rim, a rivet in each corner, rust run down from two of them."""
    def light(x, y):
        rim = 0.40 if x == 0 or y == 0 else -0.34 if x == 15 or y == 15 else 0
        inner = -0.20 if x == 1 or y == 1 else 0.16 if x == 14 or y == 14 else 0
        return 0.42 + rim + (inner if rim == 0 else 0) + 0.26 * (grain(x, y, 121) - 0.5)
    c = tile(light, IRON)
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.rect(x, y, x + 2, y + 2, IRON[4])
        c.put(x, y, IRON[6])
        c.put(x + 1, y + 1, IRON[1])
        c.put(x + 2, y + 2, IRON[0])
    for x, y, tone in ((3, 5, 2), (3, 6, 1), (4, 6, 0), (3, 7, 0), (12, 5, 1), (12, 6, 1), (12, 7, 0), (11, 13, 1), (7, 9, 0), (8, 9, 0)):
        c.put(x, y, RUST[tone])
    return c


def silbern_stone():
    """Silbern's stone: slabs of frozen reishi, a cold gleam inside them."""
    c = ashlar(SILBERN, 131, joint=0, base=0.62, rough=0.2)
    for x, y in ((3, 4), (4, 3), (5, 2), (12, 12), (13, 11), (14, 10), (5, 4), (4, 5)):
        c.put(x, y, SILBERN[6])
    return c


def silbern_tiles():
    """Silbern's floor: a dark tile with a paler diamond let into it."""
    def light(x, y):
        rim = 0.34 if x == 0 or y == 0 else -0.40 if x == 15 or y == 15 else 0
        out = abs(2 * x - 15) + abs(2 * y - 15)
        gem = 0.40 if out in (12, 14) and x + y < 15 else 0.10 if out in (12, 14) else 0.20 if out < 12 else 0
        return 0.36 + rim + (gem if rim == 0 else 0) + 0.14 * (grain(x, y, 141) - 0.5)
    return tile(light, SILBERN_DARK)


def silbern_pillar():
    """Silbern's pillars: flutes, each round and lit from the left."""
    across = (0.30, 0.78, 0.97, 0.62, 0.30, 0.74, 0.98, 0.64, 0.30, 0.78, 0.97, 0.62, 0.30, 0.72, 0.95, 0.56)
    return tile(lambda x, y: across[x] + 0.10 * (cloud(x, y, 1, 151, 16, 16, 8) - 0.5), SILBERN)


def silbern_pillar_top():
    def light(x, y):
        ring = max(abs(2 * x - 15), abs(2 * y - 15)) // 2
        lit = 0.08 if x + y < 15 else -0.08
        return (0.92, 0.90, 0.88, 0.84, 0.34, 0.66, 0.74, 0.40)[ring] + lit
    return tile(light, SILBERN)


def silbern_crest():
    """Silbern's crest: the Quincy's star with five points, cut in blue into a slab, its left edges lit."""
    def light(x, y):
        rim = 0.22 if x == 0 or y == 0 else -0.34 if x == 15 or y == 15 else 0
        return 0.68 + rim + 0.12 * (grain(x, y, 161) - 0.5)
    c = tile(light, SILBERN)
    star = ["......ab......",
            "......ab......",
            ".....aabb.....",
            ".....aabb.....",
            "aaaaaaabbbbbbb",
            ".aaaaeebbbbbd.",
            "..aaaeebbbdd..",
            "...aaabbbdd...",
            "...aaabbbbd...",
            "..aaaabbbbdd..",
            "..aaaddddbbd..",
            ".aaadd..ddbbd.",
            ".aad......dbd.",
            "ad..........dd"]
    art(c, 1, 1, star, {"a": CREST[3], "b": CREST[2], "d": CREST[1], "e": CREST[4]})
    return c


def reiokyu_stone():
    """The Soul King Palace's stone: warm white slabs with a thread of gold let into them."""
    c = ashlar(PALACE, 171, joint=1, base=0.66, rough=0.2)
    for x, y, tone in ((9, 2, 4), (10, 3, 3), (11, 3, 4), (12, 4, 3), (1, 11, 3), (2, 12, 4), (3, 12, 3)):
        c.put(x, y, GOLD[tone])
    return c


def reiokyu_tiles():
    """The palace's floor: four white tiles about a gold stud, gold run into the joints."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            i, j = (x + 8) % 16, (y + 8) % 16
            if x in (7, 8) and y in (7, 8) or i in (7, 8) and j in (7, 8):
                c.put(x, y, GOLD[5 if (x + y) % 16 in (14, 0) else 3])
            elif x % 8 == 7 or y % 8 == 7:
                c.put(x, y, GOLD[2 if scatter(x, y, 181) > 0.4 else 1])
            else:
                light = 0.68 + (0.22 if x % 8 == 0 or y % 8 == 0 else -0.10 if x % 8 == 6 or y % 8 == 6 else 0)
                c.put(x, y, pick(PALACE, light + 0.12 * (grain(x, y, 183) - 0.5)))
    return c


def reiokyu_pillar():
    """The palace's pillars: round and lacquered red, with a gold ring."""
    across = (0.10, 0.22, 0.36, 0.55, 0.78, 0.92, 0.76, 0.62, 0.54, 0.48, 0.44, 0.38, 0.32, 0.24, 0.16, 0.08)
    c = tile(lambda x, y: across[x] + 0.08 * (cloud(x, y, 1, 191, 16, 16, 8) - 0.5), LACQUER)
    for x in range(16):
        c.put(x, 12, LACQUER[max(0, int(across[x] * 7) - 2)])
        c.put(x, 13, pick(GOLD, across[x] + 0.25))
        c.put(x, 14, pick(GOLD, across[x]))
        c.put(x, 15, LACQUER[max(0, int(across[x] * 7) - 2)])
    return c


def reiokyu_pillar_top():
    def light(x, y):
        return max(abs(2 * x - 15), abs(2 * y - 15)) // 2
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring, lit = light(x, y), x + y < 15
            c.put(x, y, LACQUER[4 if lit else 2] if ring >= 6 else LACQUER[1] if ring == 5
                  else GOLD[4 if lit else 1] if ring == 4 else GOLD[3 if scatter(x, y, 193) > 0.25 else 2])
    return c


def reiokyu_crest():
    """The palace's crest: a gold flower with eight petals on white, in a gold frame."""
    def light(x, y):
        return 0.74 + 0.12 * (grain(x, y, 201) - 0.5)
    c = tile(light, PALACE)
    for i in range(16):
        c.put(i, 0, GOLD[4])
        c.put(0, i, GOLD[4])
        c.put(i, 15, GOLD[1])
        c.put(15, i, GOLD[1])
    flower = ["....bccb....",
              "..b.bddb.b..",
              ".bdbbddbbda.",
              "..bddccdda..",
              "bbbdceecdbba",
              "cddceffecdda",
              "cddceffecdda",
              "bbbdceecdaaa",
              "..bddccdda..",
              ".bdbaddabda.",
              "..a.addba...",
              "....aaaa...."]
    art(c, 2, 2, flower, {"a": GOLD[1], "b": GOLD[2], "c": GOLD[2], "d": GOLD[3], "e": GOLD[4], "f": GOLD[5]})
    return c


def great_gate():
    """A great gate's face: pale Sekkiseki boards, a joint down the middle, crossed by an iron band with two studs, so a
    gate ten blocks across reads as boards banded at every block."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SEKKISEKI[1])
    stone(c, 0, 0, 7, 16, SEKKISEKI, 211)
    stone(c, 8, 0, 15, 16, SEKKISEKI, 213)
    for y in (0, 15):                               # the boards run on from block to block
        for x in range(16):
            if x not in (7, 15):
                c.put(x, y, pick(SEKKISEKI, 0.62 + (0.16 if x in (0, 8) else -0.15 if x in (6, 14) else 0)))
    for x in range(16):
        for y, tone in ((5, 5), (6, 3), (7, 3), (8, 2), (9, 0)):
            c.put(x, y, IRON[tone])
        c.put(x, 10, pick(SEKKISEKI, 0.30))
    for x in (3, 11):
        c.put(x, 6, IRON[6])
        c.put(x + 1, 6, IRON[5])
        c.put(x, 7, IRON[5])
        c.put(x + 1, 7, IRON[1])
    return c


def wicket(lower):
    """A half of the wicket: dark oak boards with joints between them, an iron strap across each half; the lower one has a
    ring to pull it by."""
    def draw():
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                if x in (0, 5, 10, 15):
                    c.put(x, y, WOOD[0])
                else:
                    edge = 0.14 if x % 5 == 1 else -0.08 if x % 5 == 4 else 0
                    c.put(x, y, pick(WOOD, 0.44 + edge + 0.44 * (cloud(x, y, 1, 221 + lower, 16, 16, 4) - 0.5)))
        top = 11 if lower else 3
        for x in range(16):
            c.put(x, top, IRON[5])
            c.put(x, top + 1, IRON[3])
            c.put(x, top + 2, WOOD[0])
        for x in (2, 7, 12):
            c.put(x, top, IRON[6])
            c.put(x, top + 1, IRON[1])
        c.rect(0, 15 if lower else 0, 16, 16 if lower else 1, WOOD[0])
        if lower:
            art(c, 11, 3, ["bab", "b.d", "bcd"], {"a": IRON[6], "b": IRON[5], "c": IRON[3], "d": IRON[1]})
        return c
    draw.__name__ = "wicket_" + ("bottom" if lower else "top")
    return draw


def koryu():
    """The Kōryū, one sheet of eight that follow each other: a see-through violet current, brighter ropes of it wavering up
    the block, a spark carried along."""
    c = Canvas(16, 128)
    sway = (0, 1, 1, 2, 2, 1, 1, 0, 0, -1, -1, -2, -2, -1, -1, 0)
    for frame in range(8):
        for y in range(16):
            for x in range(16):
                up = (y + 2 * frame) % 16
                light = 0.06 + 0.50 * cloud(x, up, 4, 231, 16, 16, 8)
                for at, turn, glow in ((4, 0, 0.40), (12, 3, 0.26)):
                    off = abs((x - at - sway[(up + turn) % 16] + 8) % 16 - 8)
                    light += (glow, glow * 0.45, glow * 0.15)[off] if off < 3 else 0
                spark = scatter(x, up, 233) > 0.975
                red, green, blue, _ = CURRENT[6] if spark else pick(CURRENT, light)
                c.put(x, frame * 16 + y, (red, green, blue, 205 if spark else int(118 + 62 * min(1.0, light))))
    return c


def tailoring_table_top():
    """The Tailoring Table's top: a cutting mat of green cloth with black cloth spread on it, scissors and a needle."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            rim = x in (0, 15) or y in (0, 15)
            light = timber(x, y, 241, True) + (0.38 if y == 0 or x == 0 else 0.14)
            c.put(x, y, pick(WOOD, light) if rim else (58 + 6 * ((x + y) % 2), 92 + 6 * ((x + y) % 2), 74, 255))
    for y in range(2, 14):                          # a kosode's back, laid out to be cut
        for x in range(2, 9):
            c.put(x, y, (36, 36, 42, 255) if (x + y) % 5 else (52, 52, 60, 255))
        c.put(9, y, (20, 28, 24, 255))
    for y in range(3, 13, 2):                       # the chalk line, and the pins along it
        c.put(7, y, (226, 226, 220, 255))
    scissors = ["a...a",
                "ab.ab",
                ".aba.",
                "..a..",
                ".r.r.",
                "r.r.r",
                "rr.rr"]
    art(c, 10, 2, scissors, {"a": (222, 226, 232, 255), "b": (150, 156, 168, 255), "r": (178, 44, 40, 255)})
    for x, y, colour in ((11, 11, GOLD[4]), (12, 11, GOLD[3]), (13, 11, GOLD[3]), (11, 12, GOLD[3]), (12, 12, GOLD[2]),
                         (13, 12, GOLD[1]), (11, 13, WOOD[5]), (12, 13, WOOD[4]), (13, 13, WOOD[3]), (11, 10, WOOD[6]),
                         (12, 10, WOOD[5]), (13, 10, WOOD[4])):
        c.put(x, y, colour)
    return c


def tailoring_table_side():
    """Its sides: a frame of dark wood about two drawers, a hem of cloth hanging over the edge."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(WOOD, timber(x, y, 243, True) + 0.12))
    for x0, x1 in ((0, 2), (14, 16)):
        for y in range(16):
            for x in range(x0, x1):
                c.put(x, y, pick(WOOD, timber(x, y, 245) + (0.02 if x == x0 else -0.12)))
    for x in range(16):
        c.put(x, 0, pick(WOOD, 0.78))
        c.put(x, 1, WOOD[1])
        c.put(x, 15, WOOD[0])
    for y0 in (5, 10):
        for y in range(y0, y0 + 4):
            for x in range(3, 13):
                rim = 0.18 if y == y0 or x == 3 else -0.20 if y == y0 + 3 or x == 12 else 0
                c.put(x, y, pick(WOOD, 0.62 + rim + 0.24 * (cloud(x, y, 4, 247 + y0, 16, 16, 1) - 0.5)))
        c.put(7, y0 + 1, GOLD[4])
        c.put(8, y0 + 1, GOLD[3])
        c.put(7, y0 + 2, GOLD[1])
        c.put(8, y0 + 2, GOLD[1])
    for x in range(3, 9):                           # the cloth on top hangs down here
        for y in range(0, 4 - (1 if x in (3, 8) else 0)):
            c.put(x, y, (52, 52, 60, 255) if x in (4, 6) else (34, 34, 40, 255))
        c.put(x, 3 if x not in (3, 8) else 2, (226, 226, 220, 255))
    return c


def tailoring_table_bottom():
    return tile(lambda x, y: timber(x, y, 249) + 0.04 - (0.2 if x % 4 == 3 else 0), WOOD)


def banner_cloth(c):
    """The division banner's cloth, hung from a dark rod: two slow folds down it, its foot in shade."""
    for y in range(2):
        for x in range(1, 14):
            c.put(x, y, WOOD[(5 if y == 0 else 2) - (1 if x in (1, 13) else 0)])
    fold = (0.50, 0.78, 0.92, 0.97, 0.90, 0.80, 0.86, 0.96, 0.92, 0.76, 0.52)
    for y in range(2, 16):
        for x in range(2, 13):
            c.put(x, y, pick(CLOTH, fold[x - 2] - (0.30 if y == 2 else 0.22 if y == 15 else 0) + 0.06 * (scatter(x, y, 251) - 0.5)))


TEXTURES = {
    "block/sekkiseki.png": sekkiseki,
    "block/sekkiseki_whole.png": sekkiseki_whole,
    "block/koryu.png": koryu,
    "block/white_sand.png": white_sand,
    "block/white_sandstone.png": white_sandstone,
    "block/white_sandstone_top.png": white_sandstone_top,
    "block/hueco_quartz.png": hueco_quartz,
    "block/hueco_quartz_top.png": hueco_quartz_top,
    "block/hueco_quartz_bricks.png": hueco_quartz_bricks,
    "block/las_noches_stone.png": las_noches_stone,
    "block/las_noches_tiles.png": las_noches_tiles,
    "block/las_noches_trim.png": las_noches_trim,
    "block/las_noches_sky.png": las_noches_sky,
    "block/las_noches_screen.png": las_noches_screen,
    "block/hell_stone.png": hell_stone,
    "block/hell_stone_whole.png": hell_stone_whole,
    "block/black_iron.png": black_iron,
    "block/silbern_stone.png": silbern_stone,
    "block/silbern_tiles.png": silbern_tiles,
    "block/silbern_pillar.png": silbern_pillar,
    "block/silbern_pillar_top.png": silbern_pillar_top,
    "block/silbern_crest.png": silbern_crest,
    "block/reiokyu_stone.png": reiokyu_stone,
    "block/reiokyu_tiles.png": reiokyu_tiles,
    "block/reiokyu_pillar.png": reiokyu_pillar,
    "block/reiokyu_pillar_top.png": reiokyu_pillar_top,
    "block/reiokyu_crest.png": reiokyu_crest,
    "block/white_plaster.png": white_plaster,
    "block/black_plaster.png": black_plaster,
    "block/roof_tiles.png": roof_tiles,
    "block/shoji.png": shoji,
    "block/shoji_top.png": shoji_top,
    "block/shoji_door_top.png": shoji_door(False),
    "block/shoji_door_bottom.png": shoji_door(True),
    "block/tatami.png": tatami,
    "block/tatami_side.png": tatami_side,
    "block/great_gate.png": great_gate,
    "block/wicket_top.png": wicket(False),
    "block/wicket_bottom.png": wicket(True),
    "block/tailoring_table_top.png": tailoring_table_top,
    "block/tailoring_table_side.png": tailoring_table_side,
    "block/tailoring_table_bottom.png": tailoring_table_bottom,
}
