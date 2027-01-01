"""The festival: its rockets, the tube they go up from and the sparkler. Writes their models and recipes too. The fireworks are named as in
Firework.java."""
import json

from food import number, round_solid, round_wall, solid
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


TEXTURES = {"item/firework_shell.png": shell(0), "item/firework_shell_first.png": shell(1), "item/firework_shell_second.png": shell(2), "item/sparkler.png": sparkler,
            "block/firework_tube.png": tube_side, "block/firework_tube_inside.png": tube_dark, "block/firework_tube_board.png": tube_wood}
# Every other file made here, by its path under assets/bleach; and the recipes, under data/bleach.
FILES = {"models/item/firework_shell.json": flat("minecraft:item/generated", ("firework_shell", "firework_shell_first", "firework_shell_second")), "models/item/sparkler.json": flat("minecraft:item/handheld", ("sparkler",)),
         "models/block/firework_tube.json": lambda: tube_model(False), "models/block/firework_tube_lit.json": lambda: tube_model(True), "blockstates/firework_tube.json": tube_states,
         "models/item/firework_tube.json": lambda: json.dumps({"parent": "bleach:block/firework_tube"}, indent=2) + "\n"}
FILES.update({"../../data/bleach/recipe/firework_shell_%s.json" % kind: shell_recipe(kind) for kind in FIREWORKS})
