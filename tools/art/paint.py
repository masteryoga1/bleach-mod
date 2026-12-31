"""What the textures of blocks.py and the other sheets are painted with: tones, noise that repeats, light and shade.

Whole numbers and plain division only, never sine or a random generator, so every machine draws the same pixels.
Uses only the standard library.
"""

CLEAR = (0, 0, 0, 0)


class Canvas:
    """A sheet of pixels, each (red, green, blue, alpha), clear at first."""

    def __init__(self, width, height):
        self.width = width
        self.height = height
        self.rows = [[CLEAR] * width for _ in range(height)]

    def put(self, x, y, colour):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.rows[y][x] = colour

    def rect(self, x0, y0, x1, y1, colour):
        """Fills x0 <= x < x1, y0 <= y < y1."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, colour)

    def get(self, x, y):
        return self.rows[y][x] if 0 <= x < self.width and 0 <= y < self.height else CLEAR


def tones(*codes):
    """A row of colours from darkest to lightest, each written RRGGBB."""
    return [(int(code[0:2], 16), int(code[2:4], 16), int(code[4:6], 16), 255) for code in codes]


def pick(row, light):
    """The colour of a row of tones for this much light, 0 (its first) to 1 (its last)."""
    return row[max(0, min(len(row) - 1, int(light * len(row))))]


def mix(a, b, share):
    """a with this share of b in it, rounded; alpha too."""
    return tuple(int(p + (q - p) * share + 0.5) for p, q in zip(a, b))


def scatter(x, y, seed=0):
    """A number from 0 up to 1 for a pixel, always the same one, that looks like chance."""
    n = (x * 374761393 + y * 668265263 + seed * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    n = ((n ^ (n >> 16)) * 2654435761) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFF) / 65536.0


def cloud(x, y, cell, seed=0, wide=16, high=16, cell_y=None):
    """Soft noise from 0 to 1 in lumps of about cell pixels, which runs on over the edges of a sheet wide by high (each a
    whole number of cells)."""
    tall = cell_y or cell
    over, down = wide // cell, high // tall
    i, j = x // cell, y // tall
    fx, fy = (x % cell + 0.5) / cell, (y % tall + 0.5) / tall
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = scatter(i % over, j % down, seed), scatter((i + 1) % over, j % down, seed)
    c, d = scatter(i % over, (j + 1) % down, seed), scatter((i + 1) % over, (j + 1) % down, seed)
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


def grain(x, y, seed=0, wide=16, high=16):
    """Three sizes of soft noise laid over each other, from 0 to 1: stone, sand, plaster."""
    return (0.45 * cloud(x, y, 8, seed, wide, high) + 0.33 * cloud(x, y, 4, seed + 1, wide, high)
            + 0.22 * cloud(x, y, 2, seed + 2, wide, high))


def tile(light, row, size=16):
    """A square sheet where each pixel takes the tone of light(x, y)."""
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            c.put(x, y, pick(row, light(x, y)))
    return c


def art(c, x, y, lines, colours):
    """Lays a small picture down with its top left corner at (x, y): a letter a pixel, a space or a dot for none."""
    for down, text in enumerate(lines):
        for over, letter in enumerate(text):
            if letter not in " .":
                c.put(x + over, y + down, colours[letter])


# Entity models wrap each box in a net laid out from its texture offset (u, v), for a box w wide,
# h high and d deep. Seen from in front of the creature, "right" is the creature's own right.
def faces(u, v, w, h, d):
    """The six faces of a model box's net as (x0, y0, x1, y1) rectangles, ends exclusive."""
    return [
        (u + d, v, u + d + w, v + d),                    # top: the row nearest v + d is the front edge
        (u + d + w, v, u + d + 2 * w, v + d),            # bottom
        (u, v + d, u + d, v + d + h),                    # right: the column nearest u + d is the front edge
        (u + d, v + d, u + d + w, v + d + h),            # front
        (u + d + w, v + d, u + 2 * d + w, v + d + h),    # left: the column nearest u + d + w is the front edge
        (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),  # back
    ]
