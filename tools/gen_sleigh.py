"""Paints the sleigh texture (textures/entity/boat/sleigh.png).

The sleigh is drawn with the vanilla boat model, so its texture uses the boat's 128x64 UV layout.
uv_mask.txt records which pixels of that layout are used (one character per pixel); every colour here is our own.
"""
import os
import random

from PIL import Image

from pixel import hexrgb, shade, jitter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, 'src/main/resources/assets/christmas/textures/entity/boat/sleigh.png')

mask = [line.rstrip('\n') for line in open(os.path.join(HERE, 'boat_uv_mask.txt'))]
H, W = len(mask), len(mask[0])

RED = hexrgb('b71c1c')
GOLD = hexrgb('f2c230')
WOOD = hexrgb('6d4325')

rng = random.Random(7)
img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
px = img.load()


def used(x, y):
    return 0 <= x < W and 0 <= y < H and mask[y][x] == '#'


for y in range(H):
    for x in range(W):
        if not used(x, y):
            continue
        edge = not all(used(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if x >= 62:
            # paddle area: plain dark wood
            c = jitter(WOOD, rng, 0.08)
        elif edge:
            c = jitter(GOLD, rng, 0.05)
        else:
            c = RED
            if y % 6 == 5:
                c = shade(RED, 0.75)  # plank seams
            elif (x + (y // 6) * 7) % 16 == 0:
                c = shade(RED, 0.85)  # plank joints
            c = jitter(c, rng, 0.05)
        px[x, y] = c

os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT)
print('sleigh texture written')
