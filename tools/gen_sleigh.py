"""Paint the sleigh's material atlas. The swatch origins match SleighModel.Material."""
from pathlib import Path
import random

from PIL import Image

from pixel import hexrgb, jitter, shade

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/xmasjolly26/textures/entity/sleigh.png'

# Atlas cells leave padding around the biggest cuboid that uses each material.
SWATCHES = [
    (0, 0, 64, 'b73740', 'lacquer'),
    (64, 0, 64, '722932', 'lacquer'),
    (0, 32, 128, '63412f', 'wood'),
    (0, 64, 64, '246249', 'velvet'),
    (0, 96, 64, 'ad7238', 'metal'),
    (64, 96, 64, 'edbd64', 'metal'),
    (64, 64, 64, 'fff0d3', 'enamel'),
]

image = Image.new('RGBA', (128, 128))
pixels = image.load()
rng = random.Random(7)
for u, v, width, color, material in SWATCHES:
    base = hexrgb(color)
    for y in range(32):
        for x in range(width):
            if material == 'lacquer':
                # The five-pixel side wall reads as lacquer, with a lit shoulder and a dark base.
                strength = (1.08, 1.13, 1.00, 0.94, 0.85, 0.96, 1.00)[y % 7]
            elif material == 'wood':
                strength = 0.76 if y % 4 == 3 else 1.04
                if (x + (y // 4) * 9) % 19 < 2:
                    strength *= 0.89
            elif material == 'velvet':
                strength = 0.81 if (x + y) % 6 == 0 or (x - y) % 6 == 0 else 1.04
            elif material == 'metal':
                strength = (1.00, 1.17, 0.93, 0.79)[y % 4]
            else:
                strength = 1.0
            pixels[u + x, v + y] = jitter(shade(base, strength), rng, 0.035)

image.save(OUT)
