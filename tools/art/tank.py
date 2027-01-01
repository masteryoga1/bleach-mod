"""The fish tank: a dark frame with a bed of sand and a lamp in its lid, glass where no other tank is beside it, and what stands on its bed."""
import json

import food
from food import box
from paint import Canvas, mix, tones

SIDES = ("north", "east", "south", "west")
TEX = {"wood": "bleach:block/fish_tank_frame", "sand": "bleach:block/fish_tank_sand", "lamp": "bleach:block/fish_tank_lamp", "glass": "bleach:block/fish_tank_glass", "stuff": "bleach:item/dish",
       "particle": "bleach:block/fish_tank_glass"}


def rgb(code):
    return tones(code)[0]


# ---- Textures ----

def frame():
    c = Canvas(16, 16)
    low, mid, high, brass = (rgb(code) for code in ("1c151c", "2c222b", "40323e", "b98a3c"))
    for y in range(16):
        for x in range(16):
            c.put(x, y, mid if (x * 7 + y * 3) % 11 else high)
    for x in range(16):
        c.put(x, 0, high)
        c.put(x, 13, brass)
        c.put(x, 15, low)
    return c


def sand():
    c = Canvas(16, 16)
    shades = [rgb(code) for code in ("d9c48e", "e6d3a0", "f0e0b4", "cbb37a")]
    for y in range(16):
        for x in range(16):
            c.put(x, y, shades[(x * 5 + y * 11 + (x * y) % 7) % 9 % 4])
    return c


def lamp():
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            out = max(abs(x - 7.5), abs(y - 7.5))
            c.put(x, y, rgb("2c222b") if out > 7 else mix(rgb("fffbe6"), rgb("bfe8ff"), min(1.0, out / 7.0)))
    return c


def glass():
    """Water behind glass: blue that can be seen through, darker below, with two streaks of light."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            blue = mix(rgb("6cc6f0"), rgb("2c78c0"), y / 15.0)
            shine = (x + y) % 16 in (3, 4) or (x + y) % 16 == 7
            tone = mix(blue, rgb("ffffff"), 0.55) if shine else blue
            c.put(x, y, (tone[0], tone[1], tone[2], 92 if shine else 74))
    return c


TEXTURES = {"block/fish_tank_frame.png": frame, "block/fish_tank_sand.png": sand, "block/fish_tank_lamp.png": lamp, "block/fish_tank_glass.png": glass}


# ---- Models ----

def part(low, high, **faces):
    """A box with these faces only, each of what is named and, with a side after it, left out where a block covers that."""
    out = {}
    for side, what in faces.items():
        name, _, cull = what.partition(" ")
        out[side] = {"texture": "#" + name, **({"cullface": cull} if cull else {})}
    return {"from": list(low), "to": list(high), "faces": out}


def base():
    return [part((0, 0, 0), (16, 3, 16), up="sand", down="wood down", **{side: "wood " + side for side in SIDES})]


def lid():
    return [part((0, 14, 0), (16, 16, 16), up="wood up", down="lamp", **{side: "wood " + side for side in SIDES})]


def pane():
    return [part((0, 0, 0.4), (16, 16, 0.4), north="glass north", south="glass north")]


def post():
    """In the corner between north and west."""
    return [part((0, 0, 0), (1, 16, 1), north="wood north", west="wood west", south="wood", east="wood")]


def weeds(places):
    out = []
    for x, z, high, what in places:
        for i in range(high):
            shift = (0.0, 0.5, 0.0, -0.5)[i % 4]
            out.append(box(x + shift, 3 + 1.5 * i, z, x + shift + 0.8, 4.5 + 1.5 * i, z + 0.8, what))
            if i % 2:
                out.append(box(x + shift - 0.7, 3.4 + 1.5 * i, z + 0.2, x + shift + 1.5, 4.0 + 1.5 * i, z + 0.6, what))
    return out


def gate():
    """A little red gate, as before a shrine."""
    return [box(4.6, 3, 7.6, 5.6, 8, 8.6, "red"), box(10.4, 3, 7.6, 11.4, 8, 8.6, "red"), box(3.4, 8, 7.4, 12.6, 9, 8.8, "red"), box(3.0, 9, 7.2, 13.0, 9.5, 9.0, "black"), box(4.4, 6.4, 7.8, 11.6, 7.1, 8.4, "red"),
            box(4.4, 3, 7.4, 5.8, 3.6, 8.8, "black"), box(10.2, 3, 7.4, 11.6, 3.6, 8.8, "black")]


def stones(places):
    return [box(x - r, 3, z - r, x + r, 3 + r, z + r, what) for x, z, r, what in places]


DECORS = (weeds(((3, 12, 5, "leaf"), (12.4, 11.6, 4, "green"), (11, 12.8, 2, "leaf"))) + stones(((5.4, 11.4, 1.0, "stone"), (10.4, 4, 0.7, "stone"))),
          gate() + weeds(((13.2, 12.4, 3, "leaf"), (2.2, 12.8, 4, "green"))),
          stones(((7, 10, 1.8, "stone"), (9.6, 11.4, 1.3, "stone"), (4.6, 12.2, 0.8, "clay"))) + weeds(((12.6, 10.4, 5, "green"), (3, 9.4, 2, "leaf"))),
          stones(((12, 11.6, 1.5, "stone"), (3.6, 4.2, 0.8, "stone"))) + weeds(((4, 11.8, 4, "pink"), (5.6, 12.8, 3, "berry"), (11, 9.6, 2, "pink"))))


def model(elements):
    return lambda: food.lines({"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False, "textures": TEX}, elements)


def item():
    """All of one that stands alone, with a fish in it, since the real ones are drawn by the game."""
    turned = []
    for x, z in ((0, 0), (15, 0), (0, 15), (15, 15)):
        turned.append(part((x, 0, z), (x + 1, 16, z + 1), **{side: "wood" for side in SIDES}))
    panes = [part((0, 0, 0.4), (16, 16, 0.4), north="glass", south="glass"), part((0, 0, 15.6), (16, 16, 15.6), north="glass", south="glass"), part((0.4, 0, 0), (0.4, 16, 16), west="glass", east="glass"), part((15.6, 0, 0), (15.6, 16, 16), west="glass", east="glass")]
    fish = [box(5, 7.4, 6, 10, 10.6, 7.4, "carrot"), box(10, 8.2, 6.4, 11.2, 9.8, 7, "carrot"), box(11.2, 7.2, 6.4, 12.4, 10.8, 7, "salmon"), box(5.8, 9.2, 5.8, 6.6, 10, 7.6, "eye"), box(7.6, 7.4, 5.9, 8.6, 10.6, 7.5, "porcelain")]
    return food.lines({"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": TEX}, base() + lid() + turned + fish + DECORS[0] + panes)


def states():
    """A lid where none is above, a bed where none is below, glass to each side without another, and a post where two such sides meet."""
    turns = {side: i * 90 for i, side in enumerate(SIDES)}

    def named(name, turn=0):
        return {"model": "bleach:block/fish_tank_" + name, **({"y": turn, "uvlock": False} if turn else {})}
    parts = [{"when": {"up": "false"}, "apply": named("lid")}, {"when": {"down": "false"}, "apply": named("base")}, {"when": {"down": "false"}, "apply": [named("decor_%d" % i) for i in range(len(DECORS))]}]
    for side in SIDES:
        parts.append({"when": {side: "false"}, "apply": named("pane", turns[side])})
    for side, left in zip(SIDES, ("west", "north", "east", "south")):
        parts.append({"when": {side: "false", left: "false"}, "apply": named("post", turns[side])})
    return json.dumps({"multipart": parts}, indent=2) + "\n"


FILES = {"blockstates/fish_tank.json": states, "models/item/fish_tank.json": item}
FILES.update({"models/block/fish_tank_%s.json" % name: model(make()) for name, make in (("base", base), ("lid", lid), ("pane", pane), ("post", post))})
FILES.update({"models/block/fish_tank_decor_%d.json" % i: model(decor) for i, decor in enumerate(DECORS)})
