"""Draws the mod icon: a lit tree and a present on a snowy night, 32x32 pixel art scaled to 128x128.

Writes the Fabric/Mod Menu icon and the repo-root copy T3 Code shows (assets/icon.png).
"""
import os
import shutil

from PIL import Image

from pixel import Canvas, hexrgb, shade

N = 32
c = Canvas(N, N, seed=7)

# Night sky: rounded square with a vertical gradient.
top, bot = hexrgb('#0b1430'), hexrgb('#24427a')
R = 5
for y in range(N):
    t = y / (N - 1)
    col = tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)) + (255,)
    for x in range(N):
        dx = max(R - x, x - (N - 1 - R), 0)
        dy = max(R - y, y - (N - 1 - R), 0)
        if dx * dx + dy * dy <= R * R:
            c.set(x, y, col)

# Falling snow.
for x, y in [(4, 5), (9, 3), (26, 4), (28, 10), (3, 12), (24, 13), (6, 19), (29, 17), (12, 7), (21, 8)]:
    c.set(x, y, hexrgb('#dfe9ff'))
for x, y in [(5, 9), (27, 7), (2, 16), (23, 3)]:
    c.set(x, y, hexrgb('#8fa8d8'))

# Snowy ground with a bumpy top edge.
snow, snow_dk = hexrgb('#f2f7ff'), hexrgb('#b9cbe8')
heights = [26, 26, 25, 25, 25, 26, 26, 26, 25, 25, 26, 26, 26, 26, 25, 25,
           25, 25, 26, 26, 26, 25, 25, 25, 26, 26, 26, 26, 25, 25, 26, 26]
for x in range(N):
    for y in range(heights[x], N):
        if c.get(x, y)[3]:
            c.set(x, y, snow_dk if y == heights[x] + 3 or (x + y) % 7 == 0 else snow)

# Tree: three tiers, light on the left, dark on the right.
green, green_lt, green_dk = hexrgb('#1f8a43'), hexrgb('#35b45c'), hexrgb('#11592b')
cx = 13
tiers = [(6, 11, 2, 5), (10, 17, 3, 8), (15, 23, 4, 11)]  # (y0, y1, start half-width, end half-width)
for y0, y1, w0, w1 in tiers:
    for y in range(y0, y1 + 1):
        hw = w0 + (w1 - w0) * (y - y0) // max(1, y1 - y0)
        for x in range(cx - hw, cx + hw + 1):
            col = green_lt if x < cx - hw + 2 else green_dk if x > cx + hw - 2 or y == y1 else green
            c.set(x, y, col)
# Trunk.
c.rect(cx - 1, 24, 3, 2, hexrgb('#6b3e1f'))

# Fairy lights.
for (x, y), h in zip([(12, 9), (15, 11), (10, 13), (14, 15), (17, 16), (9, 18), (13, 19), (17, 21), (7, 22), (11, 22), (20, 22)],
                     ['#ff4d4d', '#ffd23f', '#4dc3ff', '#ff4d4d', '#ffd23f', '#ff7af0', '#4dc3ff', '#ff4d4d', '#ffd23f', '#ff7af0', '#4dc3ff']):
    c.set(x, y, hexrgb(h))

# Star with a soft glow.
gold, gold_lt = hexrgb('#ffd23f'), hexrgb('#fff3b0')
for x, y in [(cx, 2), (cx - 1, 3), (cx, 3), (cx + 1, 3), (cx - 2, 4), (cx - 1, 4), (cx, 4), (cx + 1, 4), (cx + 2, 4),
             (cx - 1, 5), (cx, 5), (cx + 1, 5)]:
    c.set(x, y, gold)
c.set(cx, 3, gold_lt)
for x, y in [(cx - 1, 6), (cx + 1, 6)]:
    c.set(x, y, shade(gold, 0.75))
glow = hexrgb('#ffe680', 90)
for x, y in [(cx, 1), (cx - 3, 4), (cx + 3, 4), (cx - 2, 2), (cx + 2, 2)]:
    if c.get(x, y)[3]:
        base = c.get(x, y)
        c.set(x, y, tuple((base[i] * 2 + glow[i]) // 3 for i in range(3)) + (255,))

# Present, front right.
red, red_dk, red_lt = hexrgb('#d42a2a'), hexrgb('#8f1717'), hexrgb('#f04848')
px0, py0, pw, ph = 19, 21, 10, 7
c.rect(px0, py0, pw, ph, red)
c.rect(px0, py0, pw, 2, red_lt)                    # lid
c.rect(px0, py0 + 2, pw, 1, red_dk)                # lid shadow
c.rect(px0 + pw - 1, py0, 1, ph, red_dk)           # right side shade
c.rect(px0 + 4, py0, 2, ph, gold)                  # ribbon
c.rect(px0 + 5, py0, 1, ph, shade(gold, 0.8))
# Bow.
for x, y in [(21, 19), (22, 19), (22, 20), (23, 20), (26, 19), (27, 19), (25, 20), (26, 20)]:
    c.set(x, y, gold)
c.set(24, 20, shade(gold, 0.8))
c.set(23, 19, gold_lt)

# Dark outline on the present so it pops off the snow.
ink = hexrgb('#3d0b0b')
for x in range(px0 - 1, px0 + pw + 1):
    c.set(x, py0 + ph, ink)
for y in range(py0, py0 + ph):
    c.set(px0 - 1, y, ink)

img = c.img.resize((128, 128), Image.NEAREST)
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
out = os.path.join(ROOT, 'src/main/resources/assets/xmasjolly26/icon.png')
img.save(out)
shutil.copy(out, os.path.join(ROOT, 'assets/icon.png'))
print('wrote', out, 'and assets/icon.png')
