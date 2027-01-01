"""The festival: its rockets, the tube they go up from and the sparkler, what its stalls are made of, and what is eaten there. Writes their models and recipes too. The fireworks are named as in
Firework.java."""
import json

import food
from food import ball, box, disc, round_solid, round_wall, solid
from paint import Canvas, art, mix, pick, scatter, tones

# What each firework is made of, beside paper and gunpowder.
FIREWORKS = {"chrysanthemum": "gold_nugget", "peony": "peony", "willow": "glowstone_dust", "saturn": "iron_nugget", "palm": "cocoa_beans", "meadow": "dandelion", "crackle": "redstone",
             "hollow_mask": "bone", "butterfly": "feather", "heart": "apple", "star": "quartz", "crescent": "blue_dye", "cat": "string"}

# A paper ball with its fuse. 1 and 2 are where its two colours go, which the game lays over it.
SHELL = ("..........kk....", ".........kffk...", "........kfk.fk..", "......kkkkk.....", "....kk1111wkk...", "...k1111111wwk..", "..k111222211wwk.", "..k112222221w1k.", ".k11222yy2221w1k", ".k1122yyyy22111k", ".k1122yyyy22111k",
         ".k11222yy2221d1k", "..k112222221ddk.", "..k111222211ddk.", "...kk11111ddkk..", ".....kkkkkkk....")
SPARKLER = ("............k...", "..........k.ys..", "...........kyyk.", "..........kywwys", "..........sywwyk", "..........ksyyk.", ".........kg.sk.k", "........kgk.....", ".......kgk......", "......kgk.......", ".....kgk........",
            "....ktk.........", "...ktk..........", "..ktk...........", ".ktk............", ".kk.............")


def shell(part):
    def draw():
        c = Canvas(16, 16)
        ink = {0: {"k": tones("3a2018")[0], "f": tones("c8a070")[0], "y": tones("fff2c0")[0], "w": tones("fffaf0")[0], "d": tones("b8a48c")[0], "1": tones("d8c8b0")[0], "2": tones("d8c8b0")[0]},
               1: {"1": tones("e8e8e8")[0], "w": tones("ffffff")[0], "d": tones("a8a8a8")[0]}, 2: {"2": tones("f0f0f0")[0]}}[part]
        art(c, 0, 0, ["".join(letter if letter in ink else "." for letter in row) for row in SHELL], ink)
        return c
    draw.__name__ = "firework_shell_%d" % part
    return draw


def sparkler():
    c = Canvas(16, 16)
    art(c, 0, 0, SPARKLER, {"k": tones("2c2420")[0], "g": tones("8a8f9c")[0], "t": tones("c49258")[0], "y": tones("ffc848")[0], "w": tones("fffbe0")[0], "s": tones("ff8a3c")[0]})
    return c


def tube_side():
    """Red paper about it with a gold band at the top and the foot, and a white flower of fire in the middle of each side."""
    c = Canvas(16, 16)
    red, gold, white = tones("8a1620", "a81e28", "c02a32", "d84648"), tones("a87a28", "c8973a", "e2b652", "f6d67c"), tones("f4ead2")[0]
    for y in range(16):
        for x in range(16):
            light = 0.55 + 0.3 * (scatter(x, y, 5) - 0.5)
            c.put(x, y, pick(gold if y in (2, 3, 13, 14) else red, light + (0.25 if y in (2, 13) else 0.0)))
    for x, y in ((8, 5), (7, 6), (8, 6), (5, 6), (10, 6), (8, 8), (7, 8), (5, 8), (6, 8), (9, 8), (10, 8), (7, 10), (8, 10), (8, 11), (5, 10), (10, 10), (7, 5), (7, 11)):
        c.put(x, y, white)
    return c


def tube_dark():
    """Soot, for the inside."""
    c = Canvas(16, 16)
    row = tones("0c0a0c", "151215", "1f1a1c", "2c2526")
    for y in range(16):
        for x in range(16):
            c.put(x, y, pick(row, 0.2 + 0.5 * scatter(x, y, 17)))
    return c


def tube_wood():
    c = Canvas(16, 16)
    row = tones("6a4426", "80552f", "96683c", "ad7e4c")
    for y in range(16):
        for x in range(16):
            c.put(x, y, mix(pick(row, 0.5 + 0.4 * (scatter(x // 5, y, 23) - 0.5)), row[0], 0.5 if y % 4 == 3 else 0.0))
    return c


def tube_model(loaded):
    """Three tubes of paper tied to a board, the middle one the highest; the rocket's head looks out of that while its fuse burns."""
    boxes = [solid(3, 0, 3, 13, 2, 13, "wood"), solid(2, 0, 6.5, 14, 1.5, 9.5, "wood")]
    boxes += round_wall(2, 15, 3.6, "side") + round_solid(2, 3, 2.8, "dark")
    for x in (4.3, 11.7):
        boxes += [solid(x - 1.3, 2, 6.7, x + 1.3, 11, 9.3, "side", ("up",)), solid(x - 0.8, 10.99, 7.2, x + 0.8, 11.01, 8.8, "dark", ("north", "south", "east", "west", "down"))]
    if loaded:
        boxes += round_solid(11, 14.4, 2.3, "gold") + [solid(7.7, 14.4, 7.7, 8.3, 16, 8.3, "wood", glow=True)]
    textures = {"side": "bleach:block/firework_tube", "dark": "bleach:block/firework_tube_inside", "wood": "bleach:block/firework_tube_board", "gold": "minecraft:block/honeycomb_block", "particle": "bleach:block/firework_tube"}
    return json.dumps({"parent": "minecraft:block/block", "textures": textures, "elements": boxes}, indent=2) + "\n"


def tube_states():
    return json.dumps({"variants": {"rocket=%d" % rocket: {"model": "bleach:block/firework_tube" + ("_lit" if rocket else "")} for rocket in range(len(FIREWORKS) + 1)}}, indent=2) + "\n"


def flat(name, layers):
    return lambda: json.dumps({"parent": name, "textures": {"layer%d" % i: "bleach:item/" + layer for i, layer in enumerate(layers)}}, indent=2) + "\n"


def shell_recipe(kind):
    return lambda: json.dumps({"type": "minecraft:crafting_shapeless", "category": "misc", "group": "bleach:firework_shell",
                               "ingredients": [{"item": "minecraft:paper"}, {"item": "minecraft:gunpowder"}, {"item": "minecraft:" + FIREWORKS[kind]}],
                               "result": {"id": "bleach:firework_shell", "count": 3, "components": {"bleach:firework": kind}}}, indent=2) + "\n"


# ---- The stalls, the lanterns, the gate and the drum: patches of sixteen pixels, in the order of FestivalPropRenderer.Patch ----

PATCHES = ("plain", "wood", "dark", "plank", "rope", "lantern", "pale", "cap", "drum", "skin", "glow", "iron")
# The pictures on the boards, two patches wide each, from the third row on, in the order of FestivalThing.
SIGNS = ("food", "fireworks", "gate")
WIDE = 8
# The sign for a festival.
MATSURI = ("...#...######.", "..####...#..#.", ".#..#.#.#.##..", "#.##.#...#....", "...##.#.#.##..", "..#.######..#.", "##...........#", "...########...", "..............", ".############.", "......##......", "...#..##..#...", ".##..###...##.")
CANDY = ("....ww............ppp...", "...rrrr..........ppppp..", "..rwrrrr...ooo..pppwppp.", "..rrrrrr..onnno.ppppppp.", "..rrrrrr..ommmo.ppppppp.", "...rrrr....ooo...ppppp..", "....ss....ooooo...sss...", "....ss...onnnnno...s....", "....ss...ommmmmo...s....", "....ss....ooooo....s....")
BURST = (".....y.....r.......b....", "..y..y..y...r.r..b...b..", "...y.y.y..r.....r..w....", ".....w......rwr...b.b...", "yyyywwwyyyr.www.r.......", ".....w......rwr..b...b..", "...y.y.y..r.....r..b....", "..y..y..y...r.r.........", ".....y.....r............")


def patch_light(name, x, y):
    if name == "plain":
        return 0.72 + 0.2 * scatter(x, y, 3)
    if name in ("wood", "dark", "plank"):
        return 0.15 if y % 8 == 7 else 0.5 + 0.35 * (scatter(x // 5, y, 7) - 0.5) + 0.1 * scatter(x, y, 9)
    if name == "rope":
        return 0.3 + 0.5 * ((x + y) % 4 < 2)
    return 0.55 + 0.25 * (scatter(x, y, 11) - 0.5)


PATCH_TONES = {"plain": ("c4c4c4", "dadada", "ececec", "ffffff"), "wood": ("7a4c28", "935e34", "a87042", "be8654"), "dark": ("3a2418", "4a3020", "5a3c28", "6c4a32"), "plank": ("b08650", "c69a62", "d8b07a", "e8c694"),
               "rope": ("a88c54", "c0a268", "d4ba80", "e6d09c"), "cap": ("1a1618", "241e20", "2e2628", "3c3234"), "drum": ("6c1418", "861c20", "a0262a", "b83638"), "iron": ("2a2c34", "363842", "444754", "5a5e6c")}


def sheet():
    c = Canvas(128, 128)
    for i, name in enumerate(PATCHES):
        left, top = i % WIDE * 16, i // WIDE * 16
        for y in range(16):
            for x in range(16):
                if name in PATCH_TONES:
                    shade = pick(tones(*PATCH_TONES[name]), patch_light(name, x, y))
                elif name in ("lantern", "pale", "glow"):
                    row = {"lantern": tones("c81e1a", "e8382a", "ff5a3c", "ff8a5a"), "pale": tones("f0b860", "fcd080", "ffe4a4", "fff4cc"), "glow": tones("ffb040", "ffcc60", "ffe48c", "fff8d0")}[name]
                    shade = pick(row, 0.95 - abs(x - 7.5) / 11.0 - (0.28 if y % 3 == 2 else 0.0))
                else:
                    far = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                    shade = pick(tones("d8c49c", "e8d8b4", "f4e8cc", "fcf4e0"), 0.9 - far / 16.0)
                c.put(left + x, top + y, shade)
        ink = tones("20140e")[0]
        if name in ("lantern", "pale"):
            art(c, left + 1, top + 2, MATSURI, {"#": ink})
        if name == "drum":
            for x in range(1, 16, 3):
                for y in (1, 14):
                    c.put(left + x, top + y, tones("e2b652")[0])
        if name == "skin":
            # Three commas that turn about each other.
            art(c, left + 3, top + 3, ("...###....", "..#####...", "..##..#...", "..##......", "...#...##.", "##....####", "###..##.##", ".##..#..##", "..##...##.", "....##...."), {"#": ink})
    boards = {"food": (CANDY, {"r": "d82c34", "w": "ffffff", "s": "a87042", "o": "7a3c14", "n": "c8742c", "m": "e8a050", "p": "ff9cc4"}), "fireworks": (BURST, {"y": "ffd84a", "r": "ff5a6a", "b": "6ac8ff", "w": "ffffff"}), "gate": (MATSURI, {"#": "fff4d8"})}
    grounds = {"food": tones("f4e4c0", "fff0d0", "fff6de", "fffaea"), "fireworks": tones("141830", "1a2040", "222a52", "2c3666"), "gate": tones("8a1a1c", "a02224", "b42c2c", "c83c38")}
    for i, name in enumerate(SIGNS):
        left, top = i % 4 * 32, 32 + i // 4 * 16
        for y in range(16):
            for x in range(32):
                edge = x in (0, 31) or y in (0, 15)
                c.put(left + x, top + y, pick(tones("7a4c28", "935e34", "a87042", "be8654"), 0.5) if edge else pick(grounds[name], 0.5 + 0.4 * (scatter(x, y, i) - 0.5)))
        rows, ink = boards[name]
        art(c, left + (32 - len(rows[0])) // 2, top + (16 - len(rows)) // 2, rows, {letter: tones(code)[0] for letter, code in ink.items()})
    return c


# ---- What is eaten there, as the kitchen's dishes are made ----

def candy_apple():
    return ball(8, 8.5, 8, 4.2, "berry") + [box(6, 11.6, 6.6, 7.4, 12.4, 8, "porcelain"), box(7.4, 0, 7.4, 8.6, 15, 8.6, "wood"), box(6.8, 12.2, 6.8, 9.2, 13, 9.2, "syrup")]


def cotton_candy():
    return [box(7.4, 0, 7.4, 8.6, 7, 8.6, "cream")] + ball(8, 9.6, 8, 4.6, "pink") + ball(6, 7.6, 8.6, 2.8, "pink") + ball(10.2, 8, 7.2, 2.9, "pink") + ball(8.4, 13, 8.2, 2.9, "porcelain")


def takoyaki():
    boat = [box(1.6, 0, 4, 14.4, 0.8, 12, "wood"), box(1.6, 0.8, 3.4, 14.4, 2.2, 4, "wood"), box(1.6, 0.8, 12, 14.4, 2.2, 12.6, "wood"), box(1.2, 0.4, 4, 1.8, 2.6, 12, "wood"), box(14.2, 0.4, 4, 14.8, 2.6, 12, "wood")]
    balls = []
    for x in (3.8, 8, 12.2):
        for z in (6, 10):
            balls += ball(x, 2.7, z, 1.95, "cake") + [box(x - 1.3, 4.4, z - 1.2, x + 1.3, 4.8, z + 1.2, "crust"), box(x - 0.9, 4.75, z - 0.3, x + 1.0, 5.0, z + 0.3, "cream"), box(x - 0.2, 4.8, z + 0.5, x + 0.5, 5.05, z + 1.0, "green")]
    return boat + balls + [box(7.7, 4.4, 9.7, 8.3, 9.4, 10.3, "rice")]


SNACKS = {"candy_apple": (candy_apple, (20, 225)), "cotton_candy": (cotton_candy, (16, 225)), "takoyaki": (takoyaki, (34, 225))}


def snack_model(name):
    boxes, tipped = SNACKS[name]
    elements = boxes()
    return lambda: food.lines({"parent": "bleach:item/dish", "textures": {"particle": "bleach:item/crumbs", "stuff": "bleach:item/dish"}, "display": {"gui": food.in_the_bag(elements, *tipped)}}, elements)


POSTER = ("..ww........ww..", ".wrrrrrrrrrrrrw.", ".rRRRRRRRRRRRRr.", ".rRyRRRkkRRRyRr.", ".rRRRkkkkkkRRRr.", ".rRRRRkkkkRRRRr.", ".rRRkkkkkkkkRRr.", ".rRRRRRkkRRRRRr.", ".rRyRRkkkkRRyRr.", ".rRRRRRRRRRRRRr.", ".rbbbBbbbBbbbBr.", ".rBbBbBbBbBbBbr.", ".rrrrrrrrrrrrrr.",
          ".wwwwwwwwwwwwww.", "...w........w...", "................")


def poster():
    c = Canvas(16, 16)
    art(c, 0, 0, POSTER, {"w": tones("e8dcc0")[0], "r": tones("8a1a1c")[0], "R": tones("d8402e")[0], "k": tones("fff4d8")[0], "y": tones("ffd84a")[0], "b": tones("3c78c8")[0], "B": tones("8cc0f0")[0]})
    return c


TEXTURES = {"entity/festival.png": sheet, "item/festival_poster.png": poster, "item/firework_shell.png": shell(0), "item/firework_shell_first.png": shell(1), "item/firework_shell_second.png": shell(2), "item/sparkler.png": sparkler,
            "block/firework_tube.png": tube_side, "block/firework_tube_inside.png": tube_dark, "block/firework_tube_board.png": tube_wood}
# Every other file made here, by its path under assets/bleach; and the recipes, under data/bleach.
FILES = {"models/item/firework_shell.json": flat("minecraft:item/generated", ("firework_shell", "firework_shell_first", "firework_shell_second")), "models/item/sparkler.json": flat("minecraft:item/handheld", ("sparkler",)),
         "models/block/firework_tube.json": lambda: tube_model(False), "models/block/firework_tube_lit.json": lambda: tube_model(True), "blockstates/firework_tube.json": tube_states,
         "models/item/firework_tube.json": lambda: json.dumps({"parent": "bleach:block/firework_tube"}, indent=2) + "\n"}
FILES["models/item/festival_poster.json"] = flat("minecraft:item/generated", ("festival_poster",))
FILES["blockstates/festival_light.json"] = lambda: json.dumps({"variants": {"": {"model": "minecraft:block/air"}}}, indent=2) + "\n"
FILES.update({"models/item/%s.json" % name: snack_model(name) for name in SNACKS})
FILES.update({"../../data/bleach/recipe/firework_shell_%s.json" % kind: shell_recipe(kind) for kind in FIREWORKS})
