"""The garden's ornaments: a stone lantern, a bamboo fountain, raked sand, stepping stones, a red bridge and bonsai. Most of it is models;
what they wear is drawn here too. The bonsai are named as in Bonsai.java, and the bridge's parts stand as RedBridgeBlock.java counts them."""
import json

from garden import dump
from paint import cloud, grain, pick, scatter, tile, tones

STONE = tones("5c5c5a", "70706c", "84847e", "989890", "aeaea4")
MOSS = tones("3e5a2a", "4f7034", "648a42")
BAMBOO = tones("5c7a1e", "7c9c2e", "9cbc44", "bcd664", "d8ea92")
RED = tones("6c1410", "8c1c16", "ac281e", "c8382a", "de5440")
BOARD = tones("4c2a1c", "613825", "77482f", "8c5a3c")
SAND = tones("b7a877", "c9bb89", "dbcfa3", "e9dfb9", "f4edcf")
TRAY = tones("20304a", "2c4264", "3a5680", "4c6c9a")
NEEDLES = tones("173820", "215030", "2f6a3c", "418448", "5ea05a")
BARK = tones("3a2a1c", "50391f", "684c2e", "80623e")


def stone():
    """Old stone, with moss in its hollows."""
    c = tile(lambda x, y: grain(x, y, 501) * 0.9 + 0.1 * scatter(x, y, 502), STONE)
    for y in range(16):
        for x in range(16):
            if cloud(x, y, 4, 503) > 0.84:
                c.put(x, y, pick(MOSS, scatter(x, y, 504)))
    return c


def flame():
    return tile(lambda x, y: 0.5 + 0.5 * cloud(x, y, 8, 505), tones("f8a83c", "fcc45c", "ffdc84", "fff0b8"))


def bamboo():
    """Round canes side by side, three pixels each, with a knot every five."""
    def light(x, y):
        return (0.45, 0.95, 0.25)[x % 3] + (-0.3 if y % 5 == 4 else 0.12 if y % 5 == 0 else 0.0) + 0.1 * (scatter(x // 3, y // 5, 506) - 0.5)
    return tile(light, BAMBOO)


def lacquer():
    """Red paint on wood, that shines along its grain."""
    return tile(lambda x, y: 0.55 + 0.25 * (cloud(x, y, 8, 507, cell_y=2) - 0.5) - (0.25 if y % 8 == 7 else 0.0) + 0.1 * (scatter(x, y, 508) - 0.5), RED)


def boards():
    return tile(lambda x, y: (0.1 if y % 4 == 3 else 0.5 + 0.35 * (cloud(x, y, 8, 509, cell_y=4) - 0.3)) + 0.12 * (scatter(x, y, 510) - 0.5), BOARD)


def groove(far, x, y):
    """How light the sand is this far along from one furrow to the next, four pixels off."""
    return (0.16, 0.55, 0.88, 0.5)[int(far) % 4] + 0.2 * (scatter(x, y, 511) - 0.5)


def raked():
    return tile(lambda x, y: groove(x, x, y), SAND)


def raked_round():
    """Furrows about the top left corner, which meet straight ones on both sides."""
    return tile(lambda x, y: groove(((x + 0.5) ** 2 + (y + 0.5) ** 2) ** 0.5, x, y), SAND)


def needles():
    c = tile(lambda x, y: 0.2 + 0.6 * cloud(x, y, 4, 512) + 0.35 * (scatter(x, y, 513) - 0.5), NEEDLES)
    for i in range(16):
        x, y = int(16 * scatter(i, 1, 514)), int(16 * scatter(i, 2, 514))
        c.put(x, y, NEEDLES[4])
        c.put((x + 1) % 16, (y + 1) % 16, NEEDLES[3])
    return c


def tray():
    return tile(lambda x, y: 0.55 + 0.3 * (cloud(x, y, 8, 515) - 0.5) + (0.3 if y == 0 else 0.0), TRAY)


def bark():
    return tile(lambda x, y: 0.5 + 0.7 * (cloud(x, y, 2, 516, cell_y=4) - 0.5), BARK)


TEXTURES = {"block/garden_stone.png": stone, "block/stone_lantern_flame.png": flame, "block/bamboo_canes.png": bamboo, "block/red_lacquer.png": lacquer, "block/bridge_boards.png": boards,
            "block/raked_sand.png": raked, "block/raked_sand_round.png": raked_round, "block/pine_needles.png": needles, "block/bonsai_tray.png": tray, "block/bonsai_bark.png": bark}

SIDES = ("north", "south", "east", "west", "up", "down")


def box(x0, y0, z0, x1, y1, z1, what, turn=None, bright=False, without=()):
    """A box that wears its texture from the same corner whatever its place, at its true size."""
    wide, high, deep = x1 - x0, y1 - y0, z1 - z0
    spans = {"north": (wide, high), "south": (wide, high), "east": (deep, high), "west": (deep, high), "up": (wide, deep), "down": (wide, deep)}
    # It starts somewhere else for each box, so that no two beside each other look alike.
    at = int(x0 * 3 + y0 * 5 + z0 * 7)
    shown = {}
    for side in SIDES:
        if side not in without:
            u, v = spans[side]
            left, top = at % max(1, int(17 - min(16, u))), (at * 3) % max(1, int(17 - min(16, v)))
            shown[side] = {"uv": [left, top, min(16, left + u), min(16, top + v)], "texture": "#" + what}
    out = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": shown}
    if turn:
        out["rotation"] = {"origin": turn[0], "axis": turn[1], "angle": turn[2]}
    if bright:
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return out


def cane(x0, y0, z0, x1, y1, z1, along):
    """Three pixels of bamboo cane along this axis: its knots lie across it."""
    out = box(x0, y0, z0, x1, y1, z1, "cane")
    size = {"x": x1 - x0, "y": y1 - y0, "z": z1 - z0}
    ends = {"x": ("east", "west"), "y": ("up", "down"), "z": ("north", "south")}[along]
    for side, face in out["faces"].items():
        if side in ends:
            face["uv"] = [0, 0, 3, 3]
        else:
            face["uv"] = [0, 0, 3, min(16, size[along])]
            if along == "x" or along == "z" and side in ("east", "west"):
                face["rotation"] = 90
    return out


def model(textures, elements, **more):
    return dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, **more, "elements": elements})


GREY = {"particle": "bleach:block/garden_stone", "stone": "bleach:block/garden_stone", "flame": "bleach:block/stone_lantern_flame"}


def lantern():
    out = [box(3, 0, 3, 13, 2, 13, "stone"), box(6, 2, 6, 10, 6, 10, "stone"), box(4, 6, 4, 12, 7, 12, "stone"), box(1.5, 11, 1.5, 14.5, 12, 14.5, "stone"), box(3, 12, 3, 13, 13.5, 13, "stone"),
           box(5.5, 13.5, 5.5, 10.5, 14.5, 10.5, "stone"), box(7, 14.5, 7, 9, 16, 9, "stone"), box(5.5, 7, 5.5, 10.5, 11, 10.5, "flame", bright=True, without=("up", "down"))]
    out += [box(x, 7, z, x + 1.5, 11, z + 1.5, "stone") for x in (4.5, 10) for z in (4.5, 10)]
    # The corners of its roof turn up.
    out += [box(x, 12, z, x + 1.5, 13, z + 1.5, "stone") for x in (1.5, 13) for z in (1.5, 13)]
    return model(GREY, out)


CANES = {"particle": "bleach:block/bamboo_canes", "cane": "bleach:block/bamboo_canes", "stone": "bleach:block/garden_stone", "water": "bleach:block/goldfish_bowl_water"}


def fountain():
    """All of it that stands still, its bowl to the north."""
    out = [box(3, 0, 0.5, 13, 1, 7.5, "stone"), box(3, 1, 0.5, 13, 4, 2, "stone"), box(3, 1, 6, 13, 4, 7.5, "stone"), box(3, 1, 2, 4.5, 4, 6, "stone"), box(11.5, 1, 2, 13, 4, 6, "stone"), box(4.5, 1, 2, 11.5, 3, 6, "water", without=("down",))]
    # Two posts with a bar between them, on which the tube turns, and the stone it knocks on.
    out += [cane(3.2, 0, 8.8, 5.4, 10.5, 11, "y"), cane(10.6, 0, 8.8, 12.8, 10.5, 11, "y"), cane(3, 8, 9.5, 13, 9, 10.5, "x"), box(6, 0, 12.5, 10, 4.6, 15.8, "stone")]
    # The pipe the water comes out of.
    out += [cane(11, 0, 13, 14, 15, 16, "y"), cane(7, 13.2, 13.4, 11.2, 15.4, 15.6, "x"), cane(6.9, 13.2, 5, 9.1, 15.4, 15.6, "z")]
    return model(CANES, out)


def tube():
    """Its turning tube about the middle of the block, the open end to the north, where it is cut slantwise."""
    return model(CANES, [cane(6.5, 6.5, 2, 9.5, 9.5, 13.5, "z"), cane(6.5, 6.5, -1, 9.5, 7.5, 2, "z"), cane(6.5, 7.5, 0, 7.3, 8.6, 2, "z"), cane(8.7, 7.5, 0, 9.5, 8.6, 2, "z")])


def raked_model(what):
    return dump({"parent": "minecraft:block/cube_bottom_top", "textures": {"top": "bleach:block/" + what, "side": "minecraft:block/sand", "bottom": "minecraft:block/sand"}})


def raked_states():
    way = {"north_south": ("raked_sand", 0), "east_west": ("raked_sand", 90), "north_west": ("raked_sand_round", 0), "north_east": ("raked_sand_round", 90), "south_east": ("raked_sand_round", 180), "south_west": ("raked_sand_round", 270)}
    return dump({"variants": {"lines=" + name: {"model": "bleach:block/" + what, **({"y": y} if y else {})} for name, (what, y) in way.items()}})


STEPS = {"a": [(1.5, 2, 9.5, 11), (2.5, 1, 8, 12), (10.5, 8.5, 15, 14), (11, 7.5, 14, 15)], "b": [(2, 3, 14, 13), (3, 2, 12.5, 14)], "c": [(1, 1.5, 7, 8), (8, 4, 14.5, 12), (9, 3, 13.5, 13), (3, 10, 7.5, 14.5)]}


def steps(name):
    # No two lie equally high, or their tops would flicker where they meet.
    return model(GREY, [box(x0, 0, z0, x1, 1.7 + 0.08 * i, z1, "stone") for i, (x0, z0, x1, z1) in enumerate(STEPS[name])])


def steps_in_water():
    return model(GREY, [box(2.5, 0, 2.5, 13.5, 13, 13.5, "stone"), box(1.5, 13, 2.5, 14.5, 16, 13.5, "stone"), box(2.5, 13, 1.5, 13.5, 15.95, 14.5, "stone")])


def steps_states():
    dry = [{"model": "bleach:block/stepping_stone_" + name, **({"y": y} if y else {})} for name in STEPS for y in (0, 90, 180, 270)]
    return dump({"variants": {"waterlogged=false": dry, "waterlogged=true": {"model": "bleach:block/stepping_stone_wet"}}})


WOOD = {"particle": "bleach:block/red_lacquer", "red": "bleach:block/red_lacquer", "board": "bleach:block/bridge_boards", "gold": "minecraft:block/gold_block"}


def rail(x, tops, post):
    """A handrail along the whole of a piece at this x, over boards that lie so high at each quarter of it."""
    out = []
    for i, top in enumerate(tops):
        z = 4 * i
        out += [box(x, top + 7, z, x + 1.5, top + 8.5, z + 4, "red"), box(x + 0.25, top + 3.5, z, x + 1.25, top + 4.5, z + 4, "red")]
        if i in post:
            out.append(box(x, top - 1, z + 1.25, x + 1.5, top + 7, z + 2.75, "red"))
    return out


def knob(x, top, z):
    """The thick post at a bridge's end, with its golden cap."""
    return [box(x - 0.25, 0, z, x + 1.75, top + 9.5, z + 2, "red"), box(x - 0.5, top + 9.5, z - 0.25, x + 2, top + 10.5, z + 2.25, "gold"), box(x + 0.15, top + 10.5, z + 0.4, x + 1.35, top + 12, z + 1.6, "gold")]


FLAT, SLOPE = (8, 8, 8, 8), (2, 4, 6, 8)
BRIDGE = {
    "flat": lambda: [box(0, 6.5, 0, 16, 8, 16, "board"), box(1, 4.5, 0, 3, 6.5, 16, "red"), box(13, 4.5, 0, 15, 6.5, 16, "red")],
    "slope": lambda: [box(0, top - 1.5, 4 * i, 16, top, 4 * i + 4, "board") for i, top in enumerate(SLOPE)] + [box(x, max(0, top - 3.5), 4 * i, x + 2, top - 1.5, 4 * i + 4, "red") for x in (1, 13) for i, top in enumerate(SLOPE)],
    "rail_left": lambda: rail(0, FLAT, (0, 2)), "rail_right": lambda: rail(14.5, FLAT, (0, 2)),
    "slope_rail_left": lambda: rail(0, SLOPE, (2,)) + knob(0, 2, 0.5), "slope_rail_right": lambda: rail(14.5, SLOPE, (2,)) + knob(14.5, 2, 0.5)}


def bridge_states():
    parts = []
    for axis, turn in (("z", 0), ("x", 270)):
        def part(name, y=0, **when):
            y = (turn + y) % 360
            parts.append({"when": {"axis": axis, **when}, "apply": {"model": "bleach:block/red_bridge_" + name, **({"y": y} if y else {})}})
        for both in ("true", "false"):
            part("flat", front=both, back=both)
            part("rail_left", front=both, back=both, left="true")
            part("rail_right", front=both, back=both, right="true")
        part("slope", front="false", back="true")
        part("slope_rail_left", front="false", back="true", left="true")
        part("slope_rail_right", front="false", back="true", right="true")
        # The other end is the same turned about, and so its left is its right.
        part("slope", 180, front="true", back="false")
        part("slope_rail_right", 180, front="true", back="false", left="true")
        part("slope_rail_left", 180, front="true", back="false", right="true")
    return dump({"multipart": parts})


def bridge_item():
    return model(WOOD, [each for name in ("flat", "rail_left", "rail_right") for each in BRIDGE[name]()])


# Trunks as boxes from the soil up, and the cushions of leaves on them: x0, y0, z0, x1, y1, z1.
SHAPES = {1: ([(7, 3, 7, 9, 6, 9), (8, 5.5, 7, 10, 8, 9), (7, 7.5, 7, 9, 10, 9), (9, 6.5, 7.4, 12, 7.5, 8.4)], [(4.5, 9.5, 5, 11, 12, 11), (6, 12, 6.2, 9.8, 13.6, 9.8), (10, 7, 5.5, 14, 9, 10)]),
          2: ([(6, 3, 7, 8, 5.5, 9), (4.5, 5, 7, 6.5, 7.5, 9), (6, 7, 7, 8, 9.5, 9), (8, 8, 7.3, 11, 9, 8.3), (3, 6, 7.4, 5, 7, 8.4)], [(1.5, 6.6, 5.8, 5, 8.4, 10), (5, 9.3, 5.4, 10, 11.8, 10.6), (9.5, 8.6, 5.6, 14, 10.6, 10.2), (6, 11.8, 6.4, 8.8, 13, 9.6)]),
          3: ([(8, 3, 7, 10, 7, 9), (6.5, 6, 7, 8.5, 8, 9), (4, 6.8, 7.2, 7, 8.2, 8.8), (2.5, 4.5, 7.2, 4.2, 7.6, 8.8)], [(0.8, 2.6, 5.8, 5, 5, 10.2), (4, 8, 5.4, 9.6, 10.4, 10.6), (8.5, 7.4, 5.8, 12.5, 9.2, 10)])}
LEAVES = {"pine": "bleach:block/pine_needles", "maple": "bleach:block/maple_leaves", "ginkgo": "bleach:block/ginkgo_leaves", "wisteria": "bleach:block/wisteria_leaves"}


def bonsai(name, shape):
    trunk, crowns = SHAPES[shape]
    out = [box(2.5, 1, 4, 13.5, 3.2, 12, "tray"), box(3.5, 0, 5, 5.5, 1, 11, "tray"), box(10.5, 0, 5, 12.5, 1, 11, "tray"), box(3, 3, 4.5, 13, 3.5, 11.5, "moss")]
    out += [box(*each, "bark") for each in trunk] + [box(*each, "leaf") for each in crowns]
    if name == "wisteria":
        # Blossoms hang from every cushion.
        for x0, y0, z0, x1, _, z1 in crowns:
            low = max(3.6, y0 - 3)
            for z in (z0 + 0.4, z1 - 0.4):
                out.append({"from": [x0, low, z], "to": [x1, y0, z], "shade": False, "faces": {side: {"uv": [x0, 1, x1, 9], "texture": "#hang"} for side in ("north", "south")}})
    return model({"particle": LEAVES[name], "tray": "bleach:block/bonsai_tray", "moss": "minecraft:block/moss_block", "bark": "bleach:block/bonsai_bark", "leaf": LEAVES[name], **({"hang": "bleach:block/wisteria_blossoms_1"} if name == "wisteria" else {})}, out)


TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def turned(key):
    """States of a block that has a front: key says the model for the rest of its state."""
    return dump({"variants": {"facing=%s%s" % (side, rest): {"model": "bleach:block/" + name, **({"y": y} if y else {})} for side, y in TURNS.items() for rest, name in key.items()}})


def as_block(name):
    return dump({"parent": "bleach:block/" + name})


FILES = {"models/block/stone_lantern.json": lantern, "models/item/stone_lantern.json": lambda: as_block("stone_lantern"), "blockstates/stone_lantern.json": lambda: dump({"variants": {"": {"model": "bleach:block/stone_lantern"}}}),
         "models/block/bamboo_fountain.json": fountain, "models/block/bamboo_fountain_tube.json": tube, "blockstates/bamboo_fountain.json": lambda: turned({",running=true": "bamboo_fountain", ",running=false": "bamboo_fountain"}),
         "models/block/raked_sand.json": lambda: raked_model("raked_sand"), "models/block/raked_sand_round.json": lambda: raked_model("raked_sand_round"), "blockstates/raked_sand.json": raked_states, "models/item/raked_sand.json": lambda: as_block("raked_sand"),
         "models/block/stepping_stone_wet.json": steps_in_water, "blockstates/stepping_stone.json": steps_states, "models/item/stepping_stone.json": lambda: as_block("stepping_stone_a"),
         "blockstates/red_bridge.json": bridge_states, "models/item/red_bridge.json": bridge_item}
FILES.update({"models/block/stepping_stone_%s.json" % name: (lambda name=name: steps(name)) for name in STEPS})
FILES.update({"models/block/red_bridge_%s.json" % name: (lambda make=make: model(WOOD, make())) for name, make in BRIDGE.items()})
for _name in LEAVES:
    FILES.update({"models/block/%s_bonsai_%d.json" % (_name, shape): (lambda name=_name, shape=shape: bonsai(name, shape)) for shape in SHAPES})
    FILES["blockstates/%s_bonsai.json" % _name] = lambda name=_name: turned({",shape=%d" % shape: "%s_bonsai_%d" % (name, shape) for shape in SHAPES})
    FILES["models/item/%s_bonsai.json" % _name] = lambda name=_name: as_block(name + "_bonsai_1")


def fountain_item():
    """With its tube, as it stands while it fills."""
    still, turning = json.loads(fountain()), json.loads(tube())
    for each in turning["elements"]:
        for end in ("from", "to"):
            each[end] = [each[end][0], each[end][1] + 0.5, each[end][2] + 2]
        each["rotation"] = {"origin": [8, 8.5, 10], "axis": "x", "angle": 22.5}
    still["elements"] += turning["elements"]
    return dump(still)


FILES["models/item/bamboo_fountain.json"] = fountain_item
