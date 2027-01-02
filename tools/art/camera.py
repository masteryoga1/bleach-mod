"""The camera: itself, and the round button on its page that takes the picture."""
from paint import CLEAR, Canvas, mix, tones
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


TEXTURES = {"item/camera.png": picture(CAMERA), "gui/sprites/page/shutter.png": lambda: shutter(False), "gui/sprites/page/shutter_over.png": lambda: shutter(True)}
FILES = {"models/item/camera.json": flat("camera")}
