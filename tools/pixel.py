"""Small helpers for drawing original pixel art with Pillow, shared by the texture scripts."""
import random

from PIL import Image


def hexrgb(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, f):
    """Lighten (f > 1) or darken (f < 1) a colour."""
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def jitter(c, rng, amount=0.06):
    """A little brightness noise so flat areas read as pixel art rather than flat fills."""
    return shade(c, 1.0 + rng.uniform(-amount, amount))


class Canvas:
    def __init__(self, w, h, seed=1):
        self.img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.w, self.h = w, h
        self.rng = random.Random(seed)

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = c

    def get(self, x, y):
        return self.px[x, y]

    def rect(self, x, y, w, h, c, noise=0.0):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.set(xx, yy, jitter(c, self.rng, noise) if noise else c)

    def save(self, path):
        self.img.save(path)


def outline(canvas, color, inside_only=True):
    """Adds a 1px dark outline around opaque pixels (for item sprites)."""
    w, h = canvas.w, canvas.h
    src = canvas.img.copy().load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 0 and src[nx, ny] != color:
                        canvas.set(x, y, color)
                        break
