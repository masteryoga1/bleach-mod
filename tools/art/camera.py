"""The camera: itself, and the round button on its page that takes the picture."""
import json

from paint import CLEAR, Canvas, cloud, mix, scatter, tones
from treasure import flat, picture

CAMERA = ({"k": "1c1c26", "b": "3a3c4c", "B": "54586c", "d": "2a2c3a", "s": "c8ccd4", "S": "f2f4f8", "g": "8a90a0", "l": "2a5a9c", "L": "5aa0e0", "w": "e8f6ff", "n": "14203c",
           "r": "e03c34", "y": "ffe27a", "Y": "fff6c8"}, """
................
................
....kkkkk..kkk..
.kkkgSSSgkkyYyk.
krrkkkkkkkksssk.
kSSSSSSSSSSSSSSk
ksssskkkkkssssgk
kkkkksSSSgkkkkkk
kBBBkSlLlgkBBBBk
kbbkSlLwLlgkbbbk
kbbkSlLLllgkbbbk
kbbkSnlllngkbbdk
kbbbkgnnngkbbddk
kdddbkkkkkbddddk
.kkkkkkkkkkkkkk.
................
""")
RING, DARK, RED, REDDER, SHINE = (tones(code)[0] for code in ("f2eee2", "15151c", "d8342e", "8c1a20", "ff8c78"))


def shutter(over):
    """A red button in a white ring; lit where the mouse is on it."""
    c = Canvas(24, 24)
    for y in range(24):
        for x in range(24):
            off = ((x - 11.5) ** 2 + (y - 11.5) ** 2) ** 0.5
            if off > 11.9:
                continue
            if off > 10.8 or 7.6 < off <= 8.6:
                colour = DARK
            elif off > 8.6:
                colour = mix(RING, tones("a8a294")[0], y / 30)
            else:
                colour = mix(RED, REDDER, max(0.0, (y - 5) / 17))
                if ((x - 9) ** 2 + (y - 8) ** 2) ** 0.5 < 2.3:
                    colour = SHINE
                if over:
                    colour = mix(colour, tones("ffd27f")[0], 0.35)
            c.put(x, y, colour)
    return c


# A frame of a printed picture is one strip, sixteen pixels along it and as many across, its outer edge above and its inner one below, which goes round the picture.
FRAMES = {"paper": ("d8d2c4", "f6f2e8", "fffdf6"), "wood": ("6a4322", "9a6a38", "c0904e"), "dark": ("1c130e", "3a281c", "5c4430"), "gold": ("8a5a14", "d8a83c", "fff0a0"),
          "red": ("5c100c", "b42c24", "ec6a50"), "blue": ("14204c", "2f5cb4", "7cc0f4"), "pink": ("b04a78", "f08cb8", "ffd0e4"), "bone": ("8c8468", "e2d9be", "fffaea")}
# How light each row across a frame is, from its outer edge in, 0 to 1.
ROUND = (0.15, 0.45, 0.7, 0.9, 1.0, 0.85, 0.65, 0.5, 0.45, 0.4, 0.5, 0.65, 0.5, 0.35, 0.2, 0.05)
FLAT = (0.35, 0.55, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.6, 0.55, 0.45, 0.3)


def frame(name):
    dark, plain, light = tones(*FRAMES[name])
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            lit = (FLAT if name in ("paper", "dark", "pink") else ROUND)[y]
            if name in ("wood", "dark"):
                # The grain runs along it.
                lit += (cloud(x, y * 4 % 16, 8, 7) - 0.5) * 0.35 + (-0.18 if scatter(x // 5, y, 3) > 0.8 else 0.0)
            elif name == "gold":
                # Beads along its outer side, a hollow, and a fine line within.
                lit += 0.3 if 2 <= y <= 5 and x % 4 in (1, 2) else -0.3 if 2 <= y <= 5 and x % 4 == 3 else 0.35 if y == 12 else 0.0
            elif name == "bone":
                lit += (cloud(x, y, 4, 11) - 0.5) * 0.25
                if scatter(x, 0, 5) > 0.72 and 6 < y < 6 + scatter(x, 1, 5) * 9:
                    lit -= 0.55
            lit = max(0.0, min(1.0, lit))
            colour = mix(dark, plain, lit * 2) if lit < 0.5 else mix(plain, light, lit * 2 - 1)
            if name == "pink" and ((x % 8 - 3.5) ** 2 + (y - 7.5) ** 2) < 5:
                colour = tones("fffafc")[0]
            if name == "red" and y in (11, 12):
                colour = tones("e8bc4c", "b07c1c")[y - 11]
            if name == "blue" and y in (3, 11):
                colour = tones("c8f0ff")[0]
            c.put(x, y, colour)
    return c


def sheet(lost):
    """What is seen of a picture that is on its way, a dim grey, or of one that is gone, a pale sheet with a cross."""
    c = Canvas(64, 48)
    for y in range(48):
        for x in range(64):
            colour = mix(*tones("b4ae9e" if lost else "3a3a44", "ccc6b6" if lost else "484854"), cloud(x % 16, y % 16, 8, 2))
            if lost and min(abs((x - 32) - (y - 24)), abs((x - 32) + (y - 24))) < 2 and abs(y - 24) < 9:
                colour = tones("8a8474")[0]
            c.put(x, y, colour)
    return c


TEXTURES = {"item/camera.png": picture(CAMERA), "gui/sprites/page/shutter.png": lambda: shutter(False), "gui/sprites/page/shutter_over.png": lambda: shutter(True),
            "entity/picture/waits.png": lambda: sheet(False), "entity/picture/lost.png": lambda: sheet(True)}
TEXTURES.update({"entity/picture/%s.png" % name: (lambda name=name: frame(name)) for name in FRAMES})
# A printed picture is drawn by the game's own code; here is only how it is held.
HELD = {"ground": ([0, 0, 0], [0, 2, 0], 0.5), "head": ([0, 180, 0], [0, 13, 7], 1.0), "fixed": ([0, 180, 0], [0, 0, 0], 1.0),
        "thirdperson_righthand": ([-90, 0, 0], [0, 2, 3], 0.6), "thirdperson_lefthand": ([-90, 0, 0], [0, 2, 3], 0.6),
        "firstperson_righthand": ([0, 8, 0], [-1, 5, 0], 0.55), "firstperson_lefthand": ([0, -8, 0], [-1, 5, 0], 0.55)}
PICTURE = {"parent": "builtin/entity", "gui_light": "front", "display": {where: {"rotation": turn, "translation": at, "scale": [size] * 3} for where, (turn, at, size) in HELD.items()}}
FILES = {"models/item/camera.json": flat("camera"), "models/item/picture.json": lambda: json.dumps(PICTURE, indent=2) + "\n"}
