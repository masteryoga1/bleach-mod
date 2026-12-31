"""The faces of those who have no name: Shinigami on duty, officers of the divisions, the lower Arrancar and soldiers.

The player skin's layout with wide arms and twice its pixels. Their clothes are worn over it, so what counts is the
head, the hands and a bare chest.
"""

from finish import DAWN, DUSK, doubled, lit
from paint import CLEAR, Canvas, cloud, faces, mix, scatter, tones

WHITE, LID = tones("ECEAE4", "241C22")
# Head, body, right arm, left arm, right leg, left leg: where each net starts, and the box's size, in the finer pixels.
HEAD = (0, 0, 16, 16, 16)
LIMBS = ((32, 32, 16, 24, 8), (80, 32, 8, 24, 8), (64, 96, 8, 24, 8), (0, 32, 8, 24, 8), (32, 96, 8, 24, 8))
# The face, from the brows down, of 16 by 16: b brow, k lid, w white, i iris, s shade, d deeper shade, m mouth, l light.
FACE = (
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "...bbb....bbb...",
    "..kkkk....kkkk..",
    "..wwik....kiww..",
    "..swis....siws..",
    ".......l........",
    ".......ld.......",
    "l.....sds......l",
    "......mmmm......",
    ".s.....ss.....s.",
    "ssss........ssss",
)


def strand(x, y, seed):
    """The light on hair that falls down: streaks, a sheen across them and dark gaps."""
    return ((cloud(x, y, 2, seed, 64, 32, 8) - 0.5) * 0.5 + (0.16 if 5 <= y % 16 <= 6 and scatter(x, 0, seed) > 0.3 else 0.0)
            - (0.22 if scatter(x, y // 9, seed + 1) < 0.16 else 0.0))


def person(skin, hair, iris, fringe, seed, mouth=True, locks=(), beard=False):
    """Somebody: skin, hair and eyes in these colours. fringe is how far the hair hangs down each column of the face, and
    locks the columns where it hangs down beside the eyes."""
    def draw():
        c = Canvas(128, 128)
        for u, v, w, h, d in LIMBS:
            for x0, y0, x1, y1 in faces(u, v, w, h, d):
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        light = (cloud(x, y, 8, seed, 128, 128) - 0.5) * 0.16 + (0.05 - 0.14 * (y - y0) / 24 if y1 - y0 > 8 else 0)
                        if x in (x0, x1 - 1):
                            light -= 0.06
                        c.put(x, y, lit(skin, light))
        top, under, right, front, left, back = faces(*HEAD)
        for face in (top, right, left, back):
            x0, y0, x1, y1 = face
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c.put(x, y, lit(hair, strand(x, y, seed) + 0.06))
        # Beside the face the hair ends over the jaw, and an ear shows.
        for x0, ahead in ((right[0] + 15, -1), (left[0], 1)):
            for k in range(8):
                x = x0 + ahead * k
                for y in range(25 + (k > 5) * 3, 32):
                    c.put(x, y, lit(skin, -0.12 if y < 30 else -0.22))
                if 4 <= k <= 6:
                    for y in range(22, 27):
                        c.put(x, y, lit(skin, -0.3 if k == 5 and y in (23, 24) else 0.04 if k == 6 else -0.05))
        for y in range(under[1], under[3]):
            for x in range(under[0], under[2]):
                c.put(x, y, lit(skin, -0.24))
        x0, y0 = front[:2]
        paint = {"b": mix(hair, DUSK, 0.3), "k": LID, "w": WHITE, "i": iris, "s": lit(skin, -0.14), "d": lit(skin, -0.26),
                 "m": mix(skin, (150, 62, 58, 255), 0.55), "l": lit(skin, 0.2)}
        for y in range(16):
            for x in range(16):
                letter = FACE[y][x] if mouth or FACE[y][x] != "m" else "."
                colour = paint.get(letter, lit(skin, (cloud(x, y, 8, seed) - 0.5) * 0.12))
                hangs = 11 + scatter(x, 5, seed) * 3 if x in locks else fringe[x]
                if y < hangs:
                    colour = lit(hair, strand(x, y, seed) - (0.14 if y + 1 >= hangs else 0.0) + 0.04)
                elif y < hangs + 1 and letter in ".sl":
                    colour = lit(skin, -0.2)                     # the hair's shadow
                elif beard and (y > 13 or y == 13 and letter != "m" or y == 12 and (x < 3 or 5 < x < 10 or x > 12)):
                    colour = lit(hair, strand(x, y + 3, seed) - 0.05)
                c.put(x0 + x, y0 + y, colour)
        return c
    return draw


def soldier(draw):
    """The Wandenreich's masked soldier with twice the pixels: folds in the mask, seams on the gloves."""
    def finished():
        c = doubled(draw(), False)
        for y in range(c.height):
            for x in range(c.width):
                colour = c.get(x, y)
                if colour == CLEAR:
                    continue
                light = (cloud(x, y, 8, 2, 128, 128) - 0.5) * 0.22
                if y < 32 and sum(colour[:3]) > 500:
                    light -= 0.12 if x % 16 in (0, 15) or y in (16, 31) else 0.0      # where its pieces are sewn
                elif sum(colour[:3]) < 200 and (x % 4 == 0 or y % 32 in (26, 27)):
                    light += 0.12
                c.put(x, y, mix(colour, DAWN if light > 0 else DUSK, abs(light)))
        return c
    return finished


SHORT = (5, 4, 5, 6, 5, 4, 5, 5, 4, 5, 6, 5, 4, 5, 5, 6)
SWEPT = (4, 4, 4, 5, 4, 4, 5, 5, 6, 6, 7, 6, 8, 8, 12, 13)
PARTED = (9, 7, 6, 5, 5, 4, 3, 2, 3, 4, 5, 5, 6, 6, 8, 9)
THIN = (4, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 4)
LONG = (7, 6, 5, 6, 6, 5, 6, 5, 6, 6, 5, 6, 6, 5, 6, 8)

FAIR, TANNED, DARK, PALE, ROSY, ASHEN = tones("DEB896", "CCA07A", "A47654", "ECCCB0", "F0D6C2", "E2D6C8")
BROWN, INK, EARTH, GREY, COPPER, NIGHT = tones("35281F", "1D1B24", "3C281C", "8A8A90", "78401F", "201E26")
HAZEL, SLATE, UMBER, STEEL, MOSS, AMBER = tones("6A4A2A", "4A5568", "4A3020", "6C7888", "4E6A44", "8C6A2E")


def finish(textures):
    """These people, by the path of each one's skin."""
    return {
        "entity/duty_shinigami.png": person(FAIR, BROWN, HAZEL, SHORT, 11),
        "entity/division_officer_1.png": person(PALE, INK, SLATE, PARTED, 12),
        "entity/division_officer_2.png": person(DARK, EARTH, UMBER, SHORT, 13, locks=(0, 15)),
        "entity/division_officer_3.png": person(TANNED, GREY, STEEL, THIN, 14, beard=True),
        "entity/division_officer_4.png": person(ROSY, COPPER, MOSS, SWEPT, 15),
        # No mouth: what is left of the mask is drawn there.
        "entity/arrancar.png": person(ASHEN, NIGHT, AMBER, LONG, 16, mouth=False),
        "entity/soldat.png": soldier(textures["entity/soldat.png"]),
    }
