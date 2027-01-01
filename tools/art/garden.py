"""The garden: its plants as they grow, what is picked of them, the can that waters them, and its trees. Writes their models too. The
plants are named as in GardenPlant.java, the trees as in GardenTree.java."""
import json

from paint import Canvas, art, cloud, mix, pick, scatter, tones

GREEN = tones("1e4a1c", "2c6426", "3d8231", "55a03e", "76bd52", "a0d873")
DEEP = tones("143a22", "1d5030", "2a6a3e", "3a854c", "55a361", "7cc07f")
STRAW = tones("7c5a1c", "a47c2a", "c9a03c", "e4c35a", "f6de86")
WHITE = tones("b9bfae", "d5dacb", "ebeee4", "fbfcf7")
RED = tones("7c1020", "a8182a", "d12a36", "ec4a4c", "ff8a80")
EARTH = tones("4a2f1c", "5d3d25", "72502f")
COPPER = tones("5c2a1a", "8a4128", "b55c38", "d27c50", "eda476", "fcd0aa")


def blade(c, x, foot, height, lean, row, light, droop=0.0, wide=1):
    """A leaf from the ground up: it leans so many pixels over its height, and its tip bends down by droop."""
    last = None
    for step in range(height * 2 + 1):
        part = step / (height * 2)
        over = x + lean * part * part
        up = foot - height * (part - droop * part * part * part)
        px, py = int(over + 0.5), int(up + 0.5)
        if (px, py) != last:
            for i in range(wide):
                c.put(px + i, py, pick(row, light + 0.35 * part - 0.12 * i))
            last = px, py
    return last


def rice(stage):
    c = Canvas(16, 16)
    stalks = {0: ((4, 4, -1), (8, 5, 0), (12, 4, 1)), 1: ((2, 8, -1), (4, 9, 1), (7, 8, -1), (9, 10, 1), (12, 9, -1), (14, 8, 1)),
              2: ((1, 11, 1), (3, 13, -2), (5, 12, 1), (7, 14, -1), (9, 13, 2), (11, 14, 0), (13, 12, 2), (14, 11, -1)),
              3: ((1, 12, 1), (3, 13, -2), (5, 13, 1), (7, 14, -2), (9, 14, 2), (11, 13, -1), (13, 13, 2), (14, 11, -1))}[stage]
    row = GREEN if stage < 3 else tones("4d6a20", "6c8a2c", "8fa53c", "b4bd50", "d4d070")
    for i, (x, high, lean) in enumerate(stalks):
        blade(c, x, 15, high, lean, row, 0.15 + 0.3 * scatter(i, stage, 3))
    if stage == 3:
        # Ears that hang, heavy with grain.
        for x, y, side in ((3, 3, -1), (6, 1, 1), (9, 2, -1), (12, 1, 1), (14, 4, 1)):
            for i, (over, down) in enumerate(((0, 0), (1, 0), (1, 1), (2, 2), (2, 3), (2, 4))):
                c.put(x + side * over, y + down, pick(STRAW, 0.9 - 0.13 * i))
                if i in (2, 3, 4):
                    c.put(x + side * (over + 1), y + down, pick(STRAW, 0.55 - 0.1 * (i % 2)))
    return c


# How far the water of a paddy lifts rice of each age, so that it looks out.
LIFT = (11, 10, 8, 8)


def rice_stalks(stage):
    """What of it stands under water: each blade straight on down."""
    c, above = Canvas(16, 16), rice(stage)
    for x in range(16):
        if above.get(x, 15)[3]:
            for y in range(16):
                c.put(x, y, pick(GREEN, 0.12 + 0.3 * scatter(x, y // 3, 9)))
    return c


def daikon(stage):
    c = Canvas(16, 16)
    leaves = {0: ((7, 3, -2), (8, 4, 1)), 1: ((7, 6, -3), (8, 7, 0), (9, 6, 3)), 2: ((6, 9, -4), (7, 10, -1), (8, 10, 2), (9, 9, 5)), 3: ((6, 9, -5), (7, 11, -3), (8, 12, 0), (9, 11, 3), (9, 9, 6))}[stage]
    foot = 15 if stage < 3 else 12
    for i, (x, high, lean) in enumerate(leaves):
        last = None
        for step in range(high * 2 + 1):
            part = step / (high * 2)
            px, py = int(x + lean * part * (0.4 + 0.6 * part) + 0.5), int(foot - high * part + 0.5)
            if (px, py) == last:
                continue
            last = px, py
            # A pale rib with lobes to both sides, longer towards the tip.
            c.put(px, py, pick(DEEP, 0.75 + 0.2 * part))
            if part > 0.3 and (py + i) % 2 == 0 or part > 0.75:
                c.put(px - 1, py, pick(DEEP, 0.35 + 0.3 * part))
                c.put(px + 1, py, pick(DEEP, 0.2 + 0.3 * part))
                if 0.5 < part < 0.95 and stage > 1:
                    c.put(px - 2, py, pick(DEEP, 0.25))
                    c.put(px + 2, py, pick(DEEP, 0.1))
    if stage == 3:
        # The radish's own shoulders, out of the ground.
        art(c, 5, 11, (".gwwg.", "gwWWws", "wWWWws", "wWWWss", "wWWwss"), {"g": GREEN[5], "w": WHITE[2], "W": WHITE[3], "s": WHITE[0]})
    return c


def edamame(stage):
    c = Canvas(16, 16)
    bushes = {0: ((8, 13, 2),), 1: ((6, 12, 2), (9, 10, 2), (8, 13, 2)), 2: ((4, 10, 2), (8, 7, 3), (12, 10, 2), (6, 12, 2), (10, 12, 2)),
              3: ((4, 9, 2), (8, 5, 3), (12, 8, 2), (6, 11, 2), (10, 11, 3), (3, 12, 1), (13, 12, 1))}[stage]
    top = min(y for _, y, _ in bushes)
    for x, y, _ in bushes:
        # A twig up to each tuft of leaves.
        for step in range(15 - y):
            c.put(8 + (x - 8) * step // max(1, 15 - y), 15 - step, pick(GREEN, 0.25))
    for i, (x, y, r) in enumerate(bushes):
        for dy in range(-r, r + 1):
            for dx in range(-r, r + 1):
                if abs(dx) + abs(dy) <= r + (1 if r > 1 else 0) and scatter(x + dx, y + dy, 5) > 0.08:
                    c.put(x + dx, y + dy, pick(GREEN, 0.5 - 0.13 * dy + 0.3 * (scatter(x + dx, y + dy, 7) - 0.5) - 0.02 * (y - top)))
    if stage == 3:
        for x, y in ((3, 9), (10, 8), (6, 11), (12, 11)):
            art(c, x, y, ("po", "Po", "po", "Po", ".o"), {"p": tones("b8dc62")[0], "P": tones("d8f08c")[0], "o": tones("6c9a34")[0]})
    return c


def strawberry(stage):
    c = Canvas(16, 16)
    leaves = {0: ((8, 12, 1),), 1: ((5, 11, 2), (10, 10, 2), (8, 13, 1)), 2: ((4, 10, 2), (8, 8, 2), (12, 10, 2), (6, 12, 2), (11, 13, 1)), 3: ((4, 9, 2), (8, 7, 2), (12, 9, 2), (6, 11, 2), (10, 12, 2))}[stage]
    for x, y, _ in leaves:
        for step in range(15 - y):
            c.put(8 + (x - 8) * step // max(1, 15 - y), 15 - step, pick(DEEP, 0.45))
    for x, y, r in leaves:
        # Three leaflets to a leaf, each with a light rib.
        for ox, oy in ((-r, 0), (r, 0), (0, -r)):
            for dy in range(-1, 2):
                for dx in range(-1, 2):
                    if abs(dx) + abs(dy) < 2:
                        c.put(x + ox + dx, y + oy + dy, pick(DEEP, 0.78 if dx == 0 and dy == 0 else 0.5 - 0.16 * dy - 0.06 * dx))
    flower = {"w": WHITE[3], "s": WHITE[1], "y": STRAW[3]}
    berry = {"g": GREEN[4], "r": RED[2], "R": RED[3], "d": RED[1], "y": STRAW[4]}
    if stage == 2:
        for x, y in ((2, 11), (8, 10), (12, 6)):
            art(c, x, y, (".w.", "wyw", ".s."), flower)
    if stage == 3:
        for x, y in ((1, 11), (6, 11), (11, 11), (8, 8)):
            art(c, x, y, ("ggg.", "rRyr", "Ryrd", ".rd."), berry)
        art(c, 12, 4, (".w.", "wyw", ".s."), flower)
    return c


def tea(young):
    """The leaves of a tea bush, a whole block's side of them; young ones are light, and are what is picked."""
    def draw():
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                light = 0.30 + 0.40 * cloud(x, y, 4, 71) + 0.35 * (scatter(x, y, 72) - 0.5)
                c.put(x, y, pick(DEEP, light))
        # Single leaves that catch the light.
        for i in range(14):
            x, y = int(scatter(i, 1, 73) * 16), int(scatter(i, 2, 74) * 16)
            row, light = (GREEN, 0.95) if young and i % 2 == 0 else (DEEP, 0.85)
            for over, down, less in ((0, 0, 0), (1, 0, 0.1), (1, 1, 0.3), (2, 1, 0.35)):
                c.put((x + over) % 16, (y + down) % 16, pick(row, light - less))
        return c
    draw.__name__ = "tea_young" if young else "tea"
    return draw


INK = {"k": "20301a", "g": "3d8231", "G": "76bd52", "h": "a0d873", "w": "fbfcf7", "W": "ffffff", "s": "d5dacb", "S": "a9b19c", "r": "d12a36", "R": "ec4a4c", "P": "ff8a80", "d": "8c1422", "y": "f6de86", "Y": "e4c35a",
       "b": "a47c2a", "B": "6a4a16", "D": "1d5030", "L": "55a361", "l": "7cc07f", "p": "9ccb50", "q": "c9e67c", "o": "5c8a2c", "n": "33501c"}
ICONS = {
    "rice": ("................", "............nn...", "..........nooGn..", "........YYngn....", "......YyyYbn.....", ".....YyyYbn......", "...bYyyYbn.YYY...", "..bYyYYbnbYyyYb..", "..bYYbb.nbyyYbb..", "...bbwWsn.bYbb...",
             "....wWsSwWs.b....", "..wWsSwWswWs.....", ".wWsWWsSWsSwWs...", "..SSwWswWsWsSS...", "....SSSSSSSS.....", "................"),
    "daikon": ("..........D.DD..", ".......D.DlDlLD.", "......DlDLlLlLD.", ".......DLlLlLDD.", "......DDLlLlDlLD", ".......SlhlDLlD.", "......SwhhsDDD..", ".....SwWwsS.....", "....SwWWwsS.....", "...SwWWwsS......",
               "..SwWWwsS.......", "..SwWwsS........", "..SwwsS.........", "..SwsS..........", ".SsS............", ".S.............."),
    "edamame": ("................", "...........nn...", "..........nqon..", ".........nqqpn..", "........nqWqpn..", ".......nqqqpon..", "......nqWqpon...", ".....nqqqpon.nn.", "....nqWqpon.nqn.", "....nqqpon.nqpn.",
                "....npponnnqWpn.", ".....nnnqqqqpon.", ".....nqqWqppon..", "......nppponn...", ".......nnnn.....", "................"),
    "strawberry": ("................", "........Dg......", "...gg..Dg.gg....", "..gGGgDgGGGhg...", "...gGhGGhGgg....", "..dRgGrgGgRrd...", ".dRRRrRRrRrrrd..", ".dRyRRRyRRryrd..", ".dRRRPRRRrRrrd..", ".dRRyRRRyrrrdd..",
                   "..dRRRyRRryrd...", "..drRRRRrrrrd...", "...dryRRyrdd....", "....drrrrrd.....", ".....ddrdd......", ".......d........"),
    "tea_leaves": ("................", "........D.......", ".......DhD......", "......DhGD......", "......DhGD..DD..", "..DD..DhGDDDhGD.", ".DhGDDDhGDhhGD..", ".DGhGGDGgDhGgD..", "..DGGhGDDhGgD...", "...DDGGhDGgD....",
                   ".....DDGgGD.....", ".......DgD......", ".......DgD......", "........D.......", "........D.......", "................"),
}
CAN = ("................", "................", ".....khhhk......", "....khkkkhk.....", "...khk...khk..kk", "..khkkkkkkhk.koc", "..khohhhhoohkoc.", "..kcoooooocckoc.", "..kcohoooock.kc.", "...kohooooockc..", "...kohoooocck...", "...kohoooock....",
       "...kooooocck....", "...kcoooccck....", "....kkkkkkk.....", "................")


def icon(name):
    def draw():
        c = Canvas(16, 16)
        rows = CAN if name == "watering_can" else ICONS[name]
        if name == "watering_can":
            # A spout with a rose on it to the right, a handle over the top.
            inks = {"k": COPPER[0], "c": COPPER[1], "o": COPPER[2], "h": COPPER[4]}
        else:
            inks = {letter: tones(code)[0] for letter, code in INK.items()}
        art(c, 0, 0, [row[:16] for row in rows], inks)
        return c
    draw.__name__ = name
    return draw


DRAWN = {"rice": rice, "daikon": daikon, "edamame": edamame, "strawberry": strawberry}


def stage(draw, age):
    def drawn():
        return draw(age)
    drawn.__name__ = "%s %d" % (draw.__name__, age)
    return drawn


TEXTURES = {"block/%s_plant_%d.png" % (name, age): stage(draw, age) for name, draw in DRAWN.items() for age in range(4)}
TEXTURES.update({"block/rice_stalks_%d.png" % age: stage(rice_stalks, age) for age in range(4)})
TEXTURES.update({"block/tea_bush.png": tea(False), "block/tea_bush_young.png": tea(True)})
TEXTURES.update({"item/%s.png" % name: icon(name) for name in (*ICONS, "watering_can")})


# The trees. Each leaf is laid down whole, and a leaf that runs over the edge comes in again at the other side.
SCARLET = tones("6a0f16", "8e1a1c", "b52a22", "d63f2a", "ec6338", "fb9252")
GOLD = tones("8a5c0e", "b07e12", "d29d1a", "eebc2a", "fbd64c", "fff08a")
LILAC = tones("4a2c86", "6440a8", "8159c8", "a07ade", "c0a0ee", "e2cdfb")
BARK = tones("2e2118", "45331f", "5e472c", "7a5f3e")
LEAF = {"maple": ("o.o.o", ".ohO.", "oHhHo", ".ohO.", "..k.."), "ginkgo": (".oHo.", "ohHhO", "OhhhO", ".Oho.", "..k.."), "wisteria": (".oH.", "ohhO", "OhhO", ".Oo.")}
LEAF_TONES = {"maple": SCARLET, "ginkgo": GOLD, "wisteria": LILAC}


def leaf(c, name, x, y, light, turn=0, row=None, wrap=True):
    """One leaf with its top left corner here, turned by quarters. Light goes from 0 to 1."""
    lines, row = LEAF[name], row or LEAF_TONES[name]
    for _ in range(turn):
        lines = ["".join(line[i] for line in reversed(lines)) for i in range(len(lines[0]))]
    for down, line in enumerate(lines):
        for over, letter in enumerate(line):
            if letter != ".":
                less = {"H": 0.16, "h": 0.06, "o": -0.08, "O": -0.18, "k": -0.34}[letter]
                px, py = x + over, y + down
                c.put(px % 16 if wrap else px, py % 16 if wrap else py, pick(row, max(0.0, min(0.999, light + less))))


def leaves(name):
    """A whole side of leaves, with a few holes to look through: dark ones behind, light ones before them."""
    def draw():
        c, seed = Canvas(16, 16), {"maple": 301, "ginkgo": 311, "wisteria": 321}[name]
        # Four by four of them to a layer, each a little off its place, and some left out.
        for layer, light in enumerate((0.2, 0.45, 0.7)):
            for i in range(16):
                x = int(4 * (i % 4 + 0.95 * scatter(i, layer, seed))) + 2 * layer
                y = int(4 * (i // 4 + 0.95 * scatter(i, layer, seed + 1))) + layer
                if scatter(i, layer, seed + 2) < (0.12, 0.25, 0.45)[layer]:
                    continue
                row = DEEP if name == "wisteria" and scatter(i, layer, seed + 3) > 0.66 else None
                leaf(c, name, x, y, light + 0.24 * (scatter(i, layer, seed + 4) - 0.5), int(4 * scatter(i, layer, seed + 5)), row)
        return c
    draw.__name__ = name + "_leaves"
    return draw


def sapling(name):
    def draw():
        c = Canvas(16, 16)
        trunk = {"maple": ((7, 15), (7, 14), (7, 13), (8, 12), (8, 11), (7, 10), (6, 9), (5, 8), (9, 10), (10, 9), (11, 8), (7, 9), (7, 8), (7, 7)),
                 "ginkgo": ((7, 15), (7, 14), (7, 13), (7, 12), (8, 11), (8, 10), (8, 9), (7, 8), (7, 7), (7, 6), (6, 10), (9, 8), (5, 9), (10, 7)),
                 "wisteria": ((6, 15), (6, 14), (7, 13), (8, 12), (8, 11), (8, 10), (7, 9), (6, 8), (6, 7), (9, 9), (10, 8), (11, 7), (5, 6), (7, 6))}[name]
        for x, y in trunk:
            c.put(x, y, pick(BARK, 0.7))
            if y > 10:
                c.put(x + 1, y, pick(BARK, 0.25))
        crown = {"maple": ((1, 6), (9, 6), (5, 7), (3, 3), (8, 2), (5, 0), (5, 4), (10, 4)), "ginkgo": ((2, 8), (9, 7), (4, 5), (8, 4), (3, 2), (7, 1), (5, -1), (6, 7)),
                 "wisteria": ((1, 4), (11, 4), (3, 2), (8, 2), (5, 1), (6, 4), (3, 5), (9, 5))}[name]
        for i, (x, y) in enumerate(crown):
            row = DEEP if name == "wisteria" and i < 5 else None
            leaf(c, name, x, y, (0.42, 0.55, 0.7)[i % 3], i % 4 if name == "maple" else 0, row, wrap=False)
        if name == "wisteria":
            for x, y, high in ((2, 7, 5), (5, 8, 4), (10, 8, 5), (13, 7, 6)):
                raceme(c, x, y, high, 1)
        return c
    draw.__name__ = name + "_sapling"
    return draw


def raceme(c, x, top, high, wide, seed=0):
    """A bunch of wisteria that hangs: pale and broad at the top, dark and thin at the tip."""
    for down in range(high):
        part = down / max(1, high - 1)
        half = wide * (0.65 + 0.35 * min(1.0, 4 * part)) * (1 - part) ** 0.6
        for over in range(-wide, wide + 1):
            if abs(over) <= half + 0.3 and (over == 0 or scatter(x + over, top + down, 340 + seed) > 0.14):
                c.put(x + over, top + down, pick(LILAC, 0.92 - 0.62 * part - 0.1 * abs(over) + 0.3 * (scatter(x + over, top + down, 341 + seed) - 0.5)))


HANGS = {1: ((3, 1, 8), (7, 0, 10), (11, 1, 7), (14, 0, 9), (1, 0, 6)), 2: ((2, 0, 13), (6, 0, 16), (10, 0, 12), (14, 0, 15), (12, 0, 9)), 3: ((2, 0, 20), (6, 0, 26), (10, 0, 22), (14, 0, 17), (4, 0, 14), (12, 0, 25))}


def blossoms(length, lower=False):
    """Bunches from the top of the block down, the longest of them into the block below."""
    def draw():
        c = Canvas(16, 32)
        for i, (x, top, high) in enumerate(HANGS[length]):
            raceme(c, x, top, high, 1 if high < 9 else 2, i)
        for x in range(16):
            if scatter(x, 1, 350) > 0.3:
                c.put(x, 0, pick(DEEP, 0.4 + 0.4 * scatter(x, 2, 350)))
        out = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                out.put(x, y, c.get(x, y + (16 if lower else 0)))
        return out
    draw.__name__ = "wisteria blossoms %d" % length
    return draw


# Where the leaves of each of the four lots lie in their quarter.
LOTS = ((8, 8), (0, 8), (0, 0), (8, 0))


def fallen(name):
    def draw():
        c, size = Canvas(16, 16), len(LEAF[name])
        for lot, (ox, oy) in enumerate(LOTS):
            for i in range(4):
                # One in each corner of the quarter but one, as far as they go.
                if i == (lot * 3 + len(name)) % 4:
                    continue
                x, y = ox + (i % 2) * (8 - size), oy + (i // 2) * (8 - size)
                leaf(c, name, x, y, 0.4 + 0.5 * scatter(lot, i, 380), int(4 * scatter(lot, i, 381)), wrap=False)
        return c
    draw.__name__ = "fallen " + name
    return draw


def falling(name, turn):
    def draw():
        c = Canvas(8, 8)
        leaf(c, name, 1, 1, 0.55 + 0.1 * turn, turn, wrap=False)
        return c
    draw.__name__ = "falling %s %d" % (name, turn)
    return draw


FALLEN = {"maple": "fallen_maple_leaves", "ginkgo": "fallen_ginkgo_leaves", "wisteria": "fallen_wisteria_petals"}
for _name, _fallen in FALLEN.items():
    TEXTURES.update({"block/%s_leaves.png" % _name: leaves(_name), "block/%s_sapling.png" % _name: sapling(_name), "block/%s.png" % _fallen: fallen(_name)})
    TEXTURES.update({"particle/falling_%s_%d.png" % (_name, _turn): falling(_name, _turn) for _turn in range(4)})
TEXTURES.update({"block/wisteria_blossoms_%d.png" % length: blossoms(length) for length in HANGS})
TEXTURES["block/wisteria_blossoms_tip.png"] = blossoms(3, lower=True)


def dump(data):
    return json.dumps(data, indent=2) + "\n"


def cube(x0, y0, z0, x1, y1, z1, what):
    """A box that wears its texture as a whole block would."""
    uvs = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {side: {"uv": [max(0, min(16, v)) for v in uv], "texture": "#" + what} for side, uv in uvs.items()}}


TEA = {0: [(6, -1, 6, 10, 3, 10, "leaf")], 1: [(4, 1, 4, 12, 7, 12, "leaf"), (7, -1, 7, 9, 1, 9, "wood")],
       2: [(2, 2, 2, 14, 10, 14, "leaf"), (4, 10, 4, 12, 12, 12, "leaf"), (6, -1, 7, 8, 2, 9, "wood"), (9, -1, 6, 11, 2, 8, "wood")],
       3: [(2, 2, 2, 14, 11, 14, "leaf"), (1.5, 5, 3, 14.5, 10, 13, "young"), (3, 5, 1.5, 13, 10, 14.5, "young"), (3, 11, 3, 13, 14, 13, "young"), (6, -1, 7, 8, 2, 9, "wood"), (9, -1, 6, 11, 2, 8, "wood")]}


def tea_model(age):
    return dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": "bleach:block/tea_bush", "leaf": "bleach:block/tea_bush", "young": "bleach:block/tea_bush_young", "wood": "minecraft:block/oak_log"},
                 "elements": [cube(*each) for each in TEA[age]]})


def crop_model(name, age):
    return dump({"parent": "minecraft:block/crop", "render_type": "minecraft:cutout", "textures": {"crop": "bleach:block/%s_plant_%d" % (name, age)}})


def paddy_model(age):
    """Rice in water: the crop's four planes, lifted, on stalks."""
    up, elements = LIFT[age], []
    for low, high, what, top in ((0, up, "stalks", 16 - up), (up, up + 16, "crop", 0)):
        for at in (4, 12):
            for sides, lo, hi in ((("west", "east"), (at, low, 0), (at, high, 16)), (("north", "south"), (0, low, at), (16, high, at))):
                elements.append({"from": list(lo), "to": list(hi), "shade": False, "faces": {side: {"uv": [0, top, 16, 16] if i == 0 else [16, top, 0, 16], "texture": "#" + what} for i, side in enumerate(sides)}})
    return dump({"ambientocclusion": False, "render_type": "minecraft:cutout", "textures": {"particle": "#crop", "crop": "bleach:block/rice_plant_%d" % age, "stalks": "bleach:block/rice_stalks_%d" % age}, "elements": elements})


def rice_states():
    return dump({"variants": {"age=%d,waterlogged=%s" % (age, wet): {"model": "bleach:block/rice_%s_%d" % ("paddy" if wet == "true" else "plant", age)} for age in range(4) for wet in ("false", "true")}})


def crop_states(name):
    return dump({"variants": {"age=%d" % age: {"model": "bleach:block/%s_plant_%d" % (name, age)} for age in range(4)}})


def flat(name):
    return dump({"parent": "minecraft:item/generated", "textures": {"layer0": "bleach:item/" + name}})


# Every other file made here, by its path under assets/bleach.
FILES = {"models/block/%s_plant_%d.json" % (name, age): (lambda name=name, age=age: crop_model(name, age)) for name in DRAWN for age in range(4)}
FILES.update({"models/block/tea_plant_%d.json" % age: (lambda age=age: tea_model(age)) for age in range(4)})
FILES.update({"blockstates/%s_plant.json" % name: (lambda name=name: crop_states(name)) for name in (*DRAWN, "tea")})
FILES.update({"models/block/rice_paddy_%d.json" % age: (lambda age=age: paddy_model(age)) for age in range(4)})
FILES["blockstates/rice_plant.json"] = rice_states
FILES.update({"models/item/%s.json" % name: (lambda name=name: flat(name)) for name in (*ICONS, "watering_can")})


def block(parent, **textures):
    return dump({"parent": "minecraft:block/" + parent, **({"render_type": "minecraft:cutout"} if parent != "leaves" else {}), "textures": textures})


def only(model):
    return dump({"variants": {"": {"model": "bleach:block/" + model}}})


def turned(model):
    """A cube that is the same on all sides, turned in all ways, so that a wall of them shows no pattern."""
    return dump({"variants": {"": [{"model": "bleach:block/" + model, **({"x": x} if x else {}), **({"y": y} if y else {})} for x, y in ((0, 0), (180, 0), (90, 0), (270, 0), (90, 90), (270, 90))]}})


def of_block(model):
    return dump({"parent": "bleach:block/" + model})


def drawn_as(block):
    return dump({"parent": "minecraft:item/generated", "textures": {"layer0": "bleach:block/" + block}})


def fallen_model(name, amount):
    """The quarters of the ground that so many lots of leaves lie on."""
    elements = []
    for i, (x, z) in enumerate(LOTS[:amount]):
        high, uv = 0.25 + 0.05 * i, [x, z, x + 8, z + 8]
        elements.append({"from": [x, high, z], "to": [x + 8, high, z + 8], "shade": False, "faces": {"up": {"uv": uv, "texture": "#leaves"}, "down": {"uv": [uv[0], uv[3], uv[2], uv[1]], "texture": "#leaves"}}})
    return dump({"ambientocclusion": False, "render_type": "minecraft:cutout", "textures": {"particle": "#leaves", "leaves": "bleach:block/" + name}, "elements": elements})


def fallen_states(name):
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    return dump({"variants": {"facing=%s,flower_amount=%d" % (side, amount): {"model": "bleach:block/%s_%d" % (name, amount), **({"y": y} if y else {})} for side, y in turns.items() for amount in range(1, 5)}})


def blossoms_model(length):
    """Two planes crossed, as a flower's; those of the longest go on into the block below."""
    elements = []
    for low, high, what in ((0, 16, "top"), (-16, 0, "tip"))[:2 if length == 3 else 1]:
        turn = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
        for lo, hi, sides in (([0.8, low, 8], [15.2, high, 8], ("north", "south")), ([8, low, 0.8], [8, high, 15.2], ("west", "east"))):
            elements.append({"from": lo, "to": hi, "rotation": turn, "shade": False, "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#" + what} for side in sides}})
    textures = {"particle": "#top", "top": "bleach:block/wisteria_blossoms_%d" % length, **({"tip": "bleach:block/wisteria_blossoms_tip"} if length == 3 else {})}
    return dump({"ambientocclusion": False, "render_type": "minecraft:cutout", "textures": textures, "elements": elements})


def blossoms_states():
    return dump({"variants": {"length=%d" % length: {"model": "bleach:block/wisteria_blossoms_%d" % length} for length in HANGS}})


def particles(name):
    return dump({"textures": ["bleach:falling_%s_%d" % (name, turn) for turn in (0, 1, 2, 3, 3)]})


for _name, _fallen in FALLEN.items():
    FILES.update({
        "models/block/%s_leaves.json" % _name: lambda n=_name: block("leaves", all="bleach:block/%s_leaves" % n),
        "models/block/%s_sapling.json" % _name: lambda n=_name: block("cross", cross="bleach:block/%s_sapling" % n),
        "models/block/potted_%s_sapling.json" % _name: lambda n=_name: block("flower_pot_cross", plant="bleach:block/%s_sapling" % n),
        "models/item/%s_leaves.json" % _name: lambda n=_name: of_block(n + "_leaves"),
        "models/item/%s_sapling.json" % _name: lambda n=_name: drawn_as(n + "_sapling"),
        "models/item/%s.json" % _fallen: lambda n=_fallen: drawn_as(n),
        "blockstates/%s_leaves.json" % _name: lambda n=_name: turned(n + "_leaves"),
        "blockstates/%s_sapling.json" % _name: lambda n=_name: only(n + "_sapling"),
        "blockstates/potted_%s_sapling.json" % _name: lambda n=_name: only("potted_%s_sapling" % n),
        "blockstates/%s.json" % _fallen: lambda n=_fallen: fallen_states(n),
        "particles/falling_%s.json" % _name: lambda n=_name: particles(n)})
    FILES.update({"models/block/%s_%d.json" % (_fallen, amount): (lambda n=_fallen, amount=amount: fallen_model(n, amount)) for amount in range(1, 5)})
FILES.update({"models/block/wisteria_blossoms_%d.json" % length: (lambda length=length: blossoms_model(length)) for length in HANGS})
FILES["blockstates/wisteria_blossoms.json"] = blossoms_states
FILES["models/item/wisteria_blossoms.json"] = lambda: drawn_as("wisteria_blossoms_2")
