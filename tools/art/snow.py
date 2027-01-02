"""Snow days: the doll that calls the snow, the white that hangs down where a roof ends, and the snow in the face of who is hit. Writes the doll's model and recipe too."""
import json

from paint import Canvas, cloud, mix, scatter, tones
from treasure import flat, picture

# Head down, as one that is hung up for snow and not for sun.
DOLL = ({"k": "5a6478", "w": "fbfdff", "W": "ffffff", "d": "d4deec", "D": "b4c2d8", "s": "c8a878", "b": "3c88dc", "B": "7cc0ff", "e": "2c3040", "p": "ffb4c0", "m": "d86470"}, """
.......ss.......
......s..s......
.......ss.......
...kkk.ss.kkk...
..kwwWkwwkWwdk..
..kwWwwwwwwwdk..
...kwwwdwwdDk...
....kwwdwwDk....
.....kbBbbk.....
....kwwwwwdk....
...kWwwmmwwdk...
..kWwwmwwmwwdk..
..kwpwwwwwwpdk..
..kwwewwwwewdk..
...kwwwwwwddk...
....kkkkkkkk....
""")
HANGS = (3, 4, 3, 2, 3, 4, 4, 3, 2, 2, 3, 4, 3, 2, 3, 3)
WHITE, SHADE, EDGE = (tones(code)[0] for code in ("f9fefe", "e2eef8", "bfd4ea"))
BLOTS = ((31, 31, 15), (20, 24, 9), (43, 27, 10), (38, 44, 9), (24, 43, 8), (10, 33, 4), (53, 42, 4), (33, 10, 4), (50, 14, 3), (13, 50, 3), (41, 57, 3), (8, 18, 2), (58, 29, 2), (22, 57, 2))


def fringe():
    """White that hangs down in points, as deep as four pixels."""
    c = Canvas(16, 16)
    for x, deep in enumerate(HANGS):
        for y in range(deep):
            c.put(x, y, EDGE if y == deep - 1 else mix(WHITE, SHADE, 0.5 * scatter(x, y, 3) + 0.15 * y))
    return c


def splat():
    """A thrown ball's worth of snow on a pane: a big blot with lumps about it and a few that flew further."""
    c = Canvas(64, 64)
    for y in range(64):
        for x in range(64):
            most = max(1.0 - ((x - i) ** 2 + (y - j) ** 2) / (r * r * (0.72 + 0.56 * cloud(x, y, 8, 7, 64, 64))) for i, j, r in BLOTS)
            if most > 0.0:
                red, green, blue, _ = mix(mix(EDGE, SHADE, min(1.0, most * 5.0)), WHITE, min(1.0, most * 2.2) * (0.75 + 0.25 * scatter(x, y, 9)))
                c.put(x, y, (red, green, blue, min(255, 150 + int(most * 420))))
    return c


def recipe():
    return json.dumps({"type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": {"item": "minecraft:string"}, "P": {"item": "minecraft:paper"}, "W": {"item": "minecraft:white_wool"}},
                       "pattern": ["S", "P", "W"], "result": {"count": 1, "id": "bleach:snow_doll"}}, indent=2) + "\n"


TEXTURES = {"item/snow_doll.png": picture(DOLL), "block/snow_fringe.png": fringe, "gui/snow_splat.png": splat}
FILES = {"models/item/snow_doll.json": flat("snow_doll"), "../../data/bleach/recipe/snow_doll.json": recipe}
