"""Pixel art for Advent's inventory sprites and block faces."""
from PIL import Image, ImageDraw

INK = '#332437'
GOLD = '#e5aa4d'
SUN = '#fff0ad'
BRASS = '#a5632d'
RED = '#cc394d'
ROSE = '#f77b7c'
BERRY = '#84253f'
CREAM = '#fff4de'
WOOL = '#c6b8ae'
PINE = '#245646'
GREEN = '#4e9b69'
MINT = '#9cdb9c'
NAVY = '#254261'
BLUE = '#477ca5'
ICE = '#8cdbed'
SNOW = '#e1fcfb'
LEATHER = '#93543b'
BREAD = '#cc8651'


def compass(tick=None):
    """North starts at twelve o'clock, with one frame per range dispatch entry."""
    import math

    image = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(image)
    d.ellipse((1, 2, 14, 14), fill=BRASS, outline=INK)
    d.ellipse((2, 3, 13, 12), fill=GOLD)
    d.ellipse((3, 4, 12, 12), fill=NAVY, outline=BRASS)
    d.line((6, 3, 9, 3), fill=SUN)
    d.point([(4, 8), (11, 8), (7, 5), (7, 11)], fill=ICE)
    if tick is None:
        d.polygon([(7, 6), (9, 8), (7, 10), (5, 8)], fill=BLUE)
        d.point((7, 7), fill=SNOW)
    else:
        angle = (tick / 32 - .25) * math.tau
        dx, dy = 4.5 * math.cos(angle), 3.5 * math.sin(angle)
        d.line((7, 8, round(7 - dx * .65), round(8 - dy * .65)), fill=SNOW)
        d.line((7, 8, round(7 + dx), round(8 + dy)), fill=ROSE)
        d.point((7, 8), fill=SUN)
    return image


def sprite(name):
    if name == 'north_pole_compass':
        return compass()

    image = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(image)

    def poly(color, *points):
        d.polygon(points, fill=color)

    def shape(color, *points):
        d.polygon(points, fill=color, outline=INK)

    def rect(color, x, y, right, bottom):
        d.rectangle((x, y, right, bottom), fill=color)

    def line(color, *points):
        d.line(points, fill=color)

    def dots(color, *points):
        d.point(points, fill=color)

    def sparkle(color, x, y):
        line(color, (x - 1, y), (x + 1, y))
        line(color, (x, y - 1), (x, y + 1))

    if name == 'peppermint_crystal':
        shape(BERRY, (2, 12), (1, 8), (4, 4), (6, 6), (9, 1), (13, 3), (14, 8), (12, 13), (7, 14))
        poly(RED, (6, 12), (7, 6), (10, 2), (12, 4), (10, 11))
        poly(CREAM, (8, 6), (10, 2), (12, 4), (11, 6))
        poly(ROSE, (3, 10), (2, 8), (4, 5), (5, 8))
        line(WOOL, (7, 10), (10, 11), (11, 10))
    elif name == 'peppermint_shard':
        shape(RED, (2, 13), (3, 9), (9, 2), (13, 1), (13, 6), (10, 11), (5, 14))
        poly(CREAM, (4, 9), (6, 6), (11, 8), (9, 10))
        poly(CREAM, (9, 3), (12, 2), (12, 5))
        poly(ROSE, (3, 12), (5, 10), (8, 12), (5, 13))
    elif name == 'frosted_sugar':
        shape(ICE, (1, 12), (3, 10), (4, 8), (6, 8), (8, 4), (10, 5), (11, 8), (13, 9), (14, 12), (12, 14), (4, 14))
        poly(SNOW, (3, 11), (6, 9), (8, 5), (10, 7), (10, 9), (13, 11), (8, 12))
        dots(BLUE, (4, 13), (8, 12), (11, 13))
        sparkle(ICE, 3, 5)
        dots(SNOW, (12, 3), (14, 6))
    elif name == 'piping_bag':
        shape(WOOL, (7, 1), (14, 4), (13, 7), (5, 12), (3, 14), (1, 13), (3, 10), (4, 6))
        poly(CREAM, (7, 3), (12, 5), (11, 7), (4, 11), (6, 6))
        line(ROSE, (6, 3), (11, 6), (13, 6))
        line(BLUE, (2, 13), (4, 11), (5, 11))
        dots(SNOW, (7, 6), (7, 7), (6, 8))
    elif name == 'spiced_cocoa':
        shape(BERRY, (2, 6), (11, 6), (11, 7), (14, 7), (15, 9), (14, 11), (11, 12), (10, 14), (4, 14), (2, 12))
        rect(LEATHER, 3, 7, 10, 11)
        line(CREAM, (4, 7), (9, 7))
        line(ROSE, (3, 10), (5, 11), (8, 11))
        dots(CREAM, (12, 8), (13, 8), (14, 9), (13, 10), (12, 11))
        line(BREAD, (8, 6), (10, 2), (11, 2))
        line(WOOL, (5, 5), (4, 3), (5, 2))
    elif name == 'winter_spice':
        shape(LEATHER, (1, 12), (3, 9), (5, 9), (9, 3), (12, 3), (14, 5), (10, 11), (7, 14), (3, 14))
        line(BREAD, (3, 12), (5, 10), (11, 4), (12, 5))
        line(GOLD, (5, 13), (8, 10), (12, 6))
        dots(INK, (4, 12), (9, 8), (12, 4))
        dots(ROSE, (9, 12), (11, 12), (13, 11), (12, 13))
    elif name == 'workshop_coin':
        d.ellipse((2, 1, 13, 14), fill=BRASS, outline=INK)
        d.ellipse((3, 2, 12, 12), fill=GOLD)
        d.ellipse((4, 3, 11, 11), outline=BRASS)
        line(SUN, (5, 2), (9, 2))
        poly(SUN, (7, 4), (8, 6), (10, 7), (8, 8), (7, 10), (6, 8), (5, 7), (6, 6))
        dots(CREAM, (7, 7), (3, 6))
    elif name == 'wrapping_paper':
        shape(PINE, (1, 13), (3, 10), (3, 4), (5, 2), (13, 2), (14, 3), (14, 5), (12, 6), (11, 12), (9, 14), (2, 14))
        poly(GREEN, (4, 5), (12, 4), (10, 12), (3, 12))
        line(MINT, (5, 3), (12, 3), (13, 4))
        line(CREAM, (2, 13), (8, 13))
        dots(ROSE, (5, 6), (8, 8), (5, 10), (10, 5))
        dots(CREAM, (6, 6), (9, 8), (6, 10), (10, 10))
    elif name == 'ribbon':
        shape(BERRY, (1, 4), (3, 2), (6, 3), (8, 5), (11, 2), (14, 3), (15, 6), (13, 8), (10, 8), (13, 13), (10, 12), (9, 14), (7, 9), (4, 14), (4, 12), (1, 13), (5, 8), (2, 8))
        poly(RED, (2, 4), (4, 3), (7, 6), (4, 6), (3, 5))
        poly(RED, (9, 6), (12, 3), (14, 4), (13, 6))
        poly(RED, (3, 11), (6, 8), (7, 8), (5, 11))
        poly(RED, (9, 8), (10, 9), (11, 12), (10, 11))
        rect(ROSE, 7, 6, 8, 7)
        dots(ROSE, (3, 4), (4, 4), (12, 4), (13, 4))
    elif name == 'antler_crown':
        shape(LEATHER, (1, 1), (3, 2), (3, 5), (4, 6), (4, 3), (6, 4), (6, 8), (7, 10), (8, 10), (9, 8), (9, 4), (11, 3), (11, 6), (12, 5), (12, 2), (14, 1), (14, 7), (12, 12), (10, 14), (5, 14), (3, 12), (1, 7))
        line(BREAD, (2, 3), (2, 7), (5, 11))
        line(BREAD, (13, 3), (13, 7), (10, 11))
        line(GOLD, (4, 11), (6, 13), (9, 13), (11, 11))
        dots(SUN, (7, 12), (8, 12))
    elif name == 'starlight_carrot':
        shape(BRASS, (1, 14), (4, 8), (7, 4), (10, 4), (12, 6), (12, 9), (8, 12), (4, 14))
        poly(GOLD, (2, 13), (6, 6), (9, 5), (11, 7), (8, 10))
        line(SUN, (7, 6), (8, 8))
        line(LEATHER, (5, 9), (6, 10))
        poly(PINE, (9, 4), (10, 1), (12, 0), (11, 4), (14, 2), (15, 3), (12, 6))
        line(MINT, (11, 4), (14, 2))
        sparkle(SUN, 14, 10)
        dots(CREAM, (3, 5))
    elif name == 'reindeer_harness':
        d.polygon([(2, 5), (7, 2), (12, 3), (14, 7), (12, 12), (7, 14), (2, 11), (1, 8)], outline=INK, width=4)
        line(LEATHER, (2, 5), (7, 3), (12, 4), (13, 7), (11, 11), (7, 13), (3, 10), (2, 7), (2, 5))
        line(BREAD, (3, 5), (7, 4), (10, 4))
        line(INK, (5, 5), (10, 11))
        line(RED, (5, 6), (9, 10))
        d.rectangle((9, 9, 12, 12), outline=GOLD)
        dots(SUN, (9, 9), (10, 9))
    elif name == 'gift_sack':
        shape(BERRY, (4, 1), (11, 1), (12, 3), (10, 5), (13, 8), (14, 12), (12, 14), (4, 14), (1, 12), (2, 8), (5, 5))
        poly(RED, (4, 3), (10, 2), (9, 5), (12, 9), (12, 12), (5, 13), (3, 11), (4, 8), (6, 5))
        line(GOLD, (5, 5), (10, 5), (12, 7))
        line(ROSE, (4, 10), (5, 8), (6, 7))
        sparkle(CREAM, 8, 10)
    elif name == 'cryo_ingot':
        shape(BLUE, (1, 9), (5, 4), (12, 4), (14, 7), (14, 10), (10, 13), (2, 13))
        poly(ICE, (2, 9), (5, 5), (12, 5), (13, 7), (9, 10))
        poly(SNOW, (5, 5), (10, 5), (7, 7), (4, 8))
        poly(NAVY, (10, 11), (13, 8), (13, 10), (10, 12))
        line(ICE, (3, 11), (8, 11))
    elif name in ('cryo_helmet', 'cryo_chestplate', 'cryo_leggings', 'cryo_boots'):
        armor_icon(name, d)
    elif name == 'icicle_bow':
        shape(BLUE, (1, 11), (3, 9), (5, 10), (8, 8), (10, 5), (10, 2), (13, 1), (14, 3), (13, 7), (10, 11), (7, 13), (3, 14))
        line(SNOW, (3, 10), (11, 2))
        poly(ICE, (3, 12), (7, 11), (10, 9), (12, 6), (13, 3), (13, 6), (11, 10), (7, 12), (4, 13))
        dots(SNOW, (7, 11), (12, 6))
        line(NAVY, (8, 9), (9, 10))
    elif name == 'snowball_cannon':
        shape(NAVY, (1, 8), (3, 5), (10, 3), (13, 2), (15, 5), (15, 8), (12, 10), (8, 10), (7, 13), (4, 14), (3, 12), (4, 10))
        poly(BLUE, (2, 8), (4, 6), (10, 4), (12, 8), (5, 10))
        line(ICE, (4, 7), (10, 5))
        poly(ICE, (10, 4), (13, 3), (14, 5), (14, 8), (12, 9), (11, 7))
        poly(NAVY, (12, 5), (13, 5), (13, 7), (12, 7))
        line(BREAD, (5, 11), (5, 12))
    elif name == 'nutcracker_kit':
        shape(RED, (4, 1), (11, 1), (12, 6), (11, 9), (13, 10), (13, 14), (2, 14), (2, 10), (4, 9), (3, 6))
        rect(NAVY, 4, 2, 11, 5)
        line(GOLD, (4, 5), (11, 5))
        rect(BREAD, 4, 6, 11, 9)
        line(CREAM, (5, 8), (10, 8))
        dots(INK, (5, 6), (10, 6), (7, 9), (8, 9))
        line(GOLD, (3, 10), (5, 10))
        line(GOLD, (10, 10), (12, 10))
        dots(SUN, (7, 11), (7, 13))
    elif name == 'gingerbread_golem_kit':
        shape(LEATHER, (5, 2), (10, 2), (12, 4), (12, 6), (11, 7), (14, 7), (15, 9), (14, 11), (11, 10), (12, 13), (11, 14), (9, 14), (8, 12), (6, 14), (3, 14), (3, 12), (4, 10), (1, 11), (0, 9), (2, 7), (4, 7), (3, 5))
        poly(BREAD, (4, 5), (6, 3), (10, 3), (11, 5), (10, 7), (13, 8), (14, 9), (10, 9), (11, 13), (10, 13), (8, 11), (5, 13), (5, 9), (2, 10), (2, 8), (6, 7))
        dots(CREAM, (5, 5), (9, 5), (6, 7), (7, 8), (8, 7), (2, 9), (13, 9), (5, 12), (10, 12))
        dots(RED, (7, 9), (7, 11))
    elif name == 'chain_grapple':
        for box in [(1, 10, 6, 14), (4, 7, 9, 11), (7, 4, 12, 8)]:
            d.ellipse(box, outline=NAVY, width=2)
            d.arc(box, 160, 345, fill=BLUE)
            d.arc(box, 5, 130, fill='#3d4b66')
        shape(BLUE, (9, 3), (12, 1), (14, 1), (12, 3), (14, 3), (15, 5), (13, 8), (12, 8), (13, 5), (10, 5))
        line(ICE, (10, 3), (12, 2))
        dots(ICE, (3, 10), (6, 7), (8, 5))
    elif name == 'cursed_coal':
        shape('#493550', (1, 9), (4, 3), (8, 1), (10, 3), (13, 4), (14, 9), (11, 13), (5, 14), (2, 12))
        poly('#665071', (2, 9), (5, 4), (8, 2), (9, 5), (7, 8), (4, 10))
        line('#c984d5', (8, 4), (7, 6), (9, 7), (7, 10), (8, 11))
        dots('#f0b1da', (7, 6), (7, 10))
    elif name == 'frostbite_potion':
        shape(BLUE, (5, 1), (10, 1), (10, 6), (13, 8), (14, 11), (12, 14), (4, 14), (2, 12), (2, 9), (5, 6))
        rect(BREAD, 6, 2, 9, 3)
        rect(ICE, 6, 5, 9, 6)
        poly(ICE, (3, 9), (6, 8), (10, 9), (12, 8), (13, 11), (11, 13), (5, 13), (3, 12))
        sparkle(SNOW, 8, 11)
        line(SNOW, (3, 10), (4, 8), (6, 7))
    elif name == 'stardust':
        sparkle(GOLD, 4, 5)
        sparkle(SUN, 11, 3)
        sparkle(SUN, 12, 10)
        poly(BRASS, (2, 13), (5, 10), (7, 10), (10, 13), (8, 14), (4, 14))
        poly(GOLD, (3, 13), (6, 10), (9, 13))
        dots(CREAM, (4, 5), (11, 3), (12, 10), (6, 11), (8, 7), (14, 6), (3, 9))
    elif name == 'milk_and_cookies':
        d.ellipse((0, 7, 15, 14), fill=BLUE, outline=INK)
        d.ellipse((1, 7, 14, 12), fill=ICE)
        shape(BREAD, (6, 8), (8, 6), (12, 6), (14, 9), (12, 12), (8, 12), (6, 10))
        dots(LEATHER, (9, 8), (12, 8), (11, 10), (8, 10))
        shape(WOOL, (2, 2), (7, 2), (8, 3), (7, 9), (3, 9), (2, 7))
        rect(CREAM, 3, 4, 6, 7)
        line(SNOW, (3, 3), (6, 3))
    elif name == 'santa_hat':
        shape(BERRY, (1, 10), (3, 9), (4, 5), (7, 2), (11, 2), (14, 4), (15, 6), (13, 8), (11, 7), (12, 10), (13, 12), (11, 14), (3, 14), (1, 13))
        poly(RED, (4, 10), (5, 5), (7, 3), (11, 3), (13, 5), (10, 5), (11, 10))
        line(ROSE, (5, 7), (6, 5), (8, 4))
        poly(CREAM, (2, 11), (6, 10), (11, 10), (12, 12), (10, 13), (3, 13), (2, 12))
        dots(WOOL, (4, 13), (8, 13), (11, 12))
        rect(WOOL, 12, 5, 14, 7)
        rect(CREAM, 12, 5, 13, 6)
    elif name == 'santa_coat':
        shape(RED, (0, 7), (2, 2), (5, 1), (7, 3), (9, 3), (11, 1), (14, 2), (15, 7), (12, 9), (12, 14), (3, 14), (3, 9))
        line(CREAM, (5, 2), (7, 4), (9, 4), (11, 2))
        rect(CREAM, 7, 4, 8, 12)
        rect(BERRY, 4, 10, 11, 11)
        rect(GOLD, 7, 10, 8, 11)
        line(CREAM, (4, 13), (11, 13))
        dots(CREAM, (1, 7), (2, 7), (13, 7), (14, 7))
        line(ROSE, (3, 3), (2, 5))
    elif name == 'north_star_staff':
        shape(LEATHER, (1, 13), (9, 5), (11, 6), (3, 15), (1, 15))
        line(GOLD, (2, 13), (9, 6))
        shape(GOLD, (11, 0), (12, 3), (15, 4), (13, 6), (13, 9), (10, 7), (7, 8), (8, 5), (7, 3), (10, 3))
        sparkle(SUN, 11, 4)
        dots(ICE, (4, 5), (14, 11))
    elif name == 'starlight_blade':
        shape(BLUE, (1, 12), (4, 9), (3, 8), (5, 6), (7, 7), (11, 2), (15, 0), (14, 5), (9, 10), (10, 11), (8, 13), (6, 12), (3, 15), (1, 14))
        poly(ICE, (8, 8), (12, 3), (14, 2), (13, 5), (9, 9))
        line(SNOW, (8, 8), (13, 3))
        line(GOLD, (4, 8), (8, 12))
        dots(SUN, (6, 9), (3, 13), (10, 2))
        line(LEATHER, (2, 13), (5, 10))
    elif name in ('jingle_bell_bumper', 'golden_bell', 'miracle_bell'):
        bell_icon(name, d)
    elif name == 'gingerbread_door':
        shape(LEATHER, (3, 2), (5, 1), (10, 1), (12, 3), (12, 14), (3, 14))
        poly(BREAD, (4, 3), (6, 2), (10, 2), (11, 4), (11, 13), (4, 13))
        line(CREAM, (4, 4), (6, 2), (9, 2), (11, 4))
        d.rectangle((6, 5, 9, 8), outline=LEATHER)
        line(CREAM, (7, 6), (8, 6))
        dots(GOLD, (10, 10))
    elif name == 'peppermint_torch':
        shape(BERRY, (1, 13), (9, 5), (11, 7), (3, 15))
        line(ROSE, (2, 13), (9, 6))
        dots(CREAM, (4, 11), (6, 9), (8, 7))
        shape(GOLD, (7, 6), (8, 3), (11, 1), (14, 2), (15, 5), (13, 8), (10, 9))
        poly(CREAM, (8, 5), (10, 3), (13, 2), (14, 4), (11, 6), (12, 7), (10, 8))
        dots(ROSE, (11, 3), (12, 5), (13, 6))
    elif name == 'garland':
        shape(PINE, (0, 5), (3, 5), (5, 7), (8, 8), (11, 7), (13, 4), (15, 4),
              (15, 8), (13, 10), (11, 12), (7, 13), (4, 12), (2, 10), (0, 9))
        line(GREEN, (1, 6), (4, 8), (7, 10), (9, 10), (12, 8), (14, 6))
        dots(MINT, (2, 7), (5, 9), (9, 9), (13, 7))
        rect(RED, 3, 9, 4, 10)
        rect(GOLD, 7, 10, 8, 11)
        rect(ICE, 11, 9, 12, 10)
    elif name == 'garland_block':
        # The chain model samples two narrow columns from its sprite.
        for x in (0, 1, 2, 3, 4, 5):
            line(PINE, (x, 0), (x, 15))
        for y in range(0, 16, 4):
            for x in (0, 3):
                line(GREEN, (x, y), (x + 1, y + 1))
                dots(MINT, (x, y))
                dots(ROSE if y % 8 == 0 else SUN, (x + 1, y + 2))
    else:
        raise ValueError(f'Missing Advent sprite for {name}')
    return image


def armor_icon(name, d):
    shapes = {
        'cryo_helmet': [(1, 6), (3, 3), (6, 1), (9, 1), (12, 3), (14, 6), (14, 13), (11, 13),
                        (11, 9), (4, 9), (4, 13), (1, 13)],
        'cryo_chestplate': [(0, 6), (2, 2), (5, 1), (7, 3), (8, 3), (10, 1), (13, 2), (15, 6),
                            (12, 8), (12, 14), (3, 14), (3, 8)],
        'cryo_leggings': [(2, 2), (13, 2), (14, 6), (13, 14), (9, 14), (8, 8), (7, 8), (6, 14),
                          (2, 14), (1, 6)],
        'cryo_boots': [(2, 4), (6, 4), (6, 9), (7, 10), (8, 10), (9, 9), (9, 4), (13, 4),
                       (13, 8), (15, 10), (15, 13), (9, 13), (8, 12), (7, 13), (0, 13), (0, 10), (2, 8)],
    }
    highlights = {
        'cryo_helmet': [[(2, 6), (6, 2), (9, 2), (12, 5), (11, 7), (4, 7)], [(2, 8), (3, 9), (2, 12)]],
        'cryo_chestplate': [[(1, 6), (3, 3), (5, 2), (6, 4), (4, 7)], [(9, 4), (11, 2), (13, 3), (14, 6), (11, 7)],
                            [(4, 8), (6, 5), (9, 5), (11, 8), (8, 11), (7, 11)]],
        'cryo_leggings': [[(3, 3), (12, 3), (13, 5), (2, 5)], [(3, 7), (6, 7), (5, 11), (3, 12)],
                          [(9, 7), (12, 7), (12, 12), (10, 11)]],
        'cryo_boots': [[(3, 5), (5, 5), (5, 9), (3, 11), (1, 11)], [(10, 5), (12, 5), (12, 8), (14, 11), (10, 11)]],
    }
    d.polygon(shapes[name], fill=BLUE, outline=NAVY)
    for facet in highlights[name]:
        d.polygon(facet, fill=ICE)
        d.line((facet[0], facet[1]), fill=SNOW)


def bell_icon(name, d):
    if name == 'jingle_bell_bumper':
        d.polygon([(1, 7), (3, 3), (12, 3), (14, 7), (14, 12), (11, 14), (4, 14), (1, 12)], fill=NAVY, outline=INK)
        d.line([(2, 7), (4, 4), (11, 4), (13, 6)], fill=ICE)
        d.ellipse((4, 5, 11, 12), fill=GOLD, outline=BRASS)
        d.line((6, 10, 9, 10), fill=INK)
        d.point([(6, 7), (7, 6)], fill=SUN)
        d.point([(3, 11), (12, 11)], fill=ICE)
    else:
        d.polygon([(6, 1), (9, 1), (9, 3), (11, 4), (12, 9), (14, 11), (14, 12),
                   (10, 13), (9, 15), (6, 15), (5, 13), (1, 12), (1, 11), (3, 9), (4, 4), (6, 3)],
                  fill=BRASS, outline=INK)
        d.polygon([(4, 9), (5, 4), (7, 3), (10, 4), (11, 9), (13, 11), (2, 11)], fill=GOLD)
        d.line([(5, 8), (6, 5), (8, 4)], fill=SUN)
        d.line((4, 10, 10, 10), fill=SUN)
        d.point([(7, 14), (8, 14)], fill=GOLD)
        if name == 'miracle_bell':
            d.line([(2, 3), (2, 5)], fill=ICE)
            d.line([(1, 4), (3, 4)], fill=SNOW)
            d.point([(13, 4), (14, 6), (7, 6)], fill=SNOW)


def block_art(name, vanilla=None):
    image = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(image)
    if name in ('peppermint_ore', 'permafrost_ore'):
        with vanilla.open('assets/minecraft/textures/block/stone.png') as stone:
            image = Image.open(stone).convert('RGBA')
        d = ImageDraw.Draw(image)
        peppermint = name == 'peppermint_ore'
        middle, light, dark = (RED, CREAM, BERRY) if peppermint else (ICE, SNOW, NAVY)
        clusters = [(2, 2), (10, 1), (6, 8), (11, 11), (1, 11)] if peppermint else [(3, 1), (10, 6), (4, 11)]
        for x, y in clusters:
            points = [(x, y + 2), (x + 2, y), (x + 4, y + 1), (x + 3, y + 4), (x + 1, y + 4)]
            if not peppermint:
                points = [(x, y + 5), (x + 1, y + 2), (x + 4, y), (x + 4, y + 3), (x + 2, y + 5)]
            d.polygon(points, fill=middle, outline=dark)
            d.line([(x + 1, y + 2), (x + 2, y + 1 if peppermint else y + 2)], fill=light)
            d.point((x + 2, y + 3), fill=ROSE if peppermint else BLUE)
    elif name == 'snowglobe':
        image.paste((64, 128, 161, 57), (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline=(156, 216, 229, 205))
        d.line([(2, 5), (2, 2), (5, 2)], fill=(220, 251, 247, 214))
        d.line([(13, 5), (13, 8)], fill=(167, 224, 229, 115))
        d.polygon([(1, 12), (5, 11), (9, 12), (14, 10), (14, 13), (1, 13)], fill=SNOW)
        d.polygon([(7, 5), (10, 8), (9, 8), (12, 11), (4, 11), (6, 8), (5, 8)], fill=PINE)
        d.line([(7, 6), (6, 8), (8, 8)], fill=MINT)
        d.point([(4, 4), (8, 3), (11, 5), (3, 8), (12, 9)], fill=SNOW)
        d.line((0, 13, 15, 13), fill=GOLD)
        d.line((0, 14, 15, 14), fill=LEATHER)
        d.line((0, 15, 15, 15), fill=INK)
    elif name == 'candy_cane_pillar':
        stripe = [BERRY, RED, RED, ROSE, CREAM, CREAM, CREAM, WOOL]
        for y in range(16):
            for x in range(16):
                d.point((x, y), fill=stripe[(x + y) % 8])
    elif name == 'gumdrop_block':
        image.paste((58, 159, 107, 173), (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline=(35, 105, 73, 224))
        d.line([(1, 13), (1, 1), (14, 1)], fill=(137, 223, 146, 208))
        d.line([(2, 14), (14, 14), (14, 2)], fill=(38, 120, 83, 215))
        for x, y in [(3, 5), (4, 3), (6, 4), (7, 7), (9, 3), (10, 8), (11, 5), (12, 11), (3, 10), (5, 13), (8, 11)]:
            d.point((x, y), fill=(215, 245, 178, 230))
            d.point((x + 1, y + 1), fill=(70, 174, 98, 173))
    elif name in ('chimney', 'fireplace_brick'):
        from random import Random

        rng = Random(7)
        mortar = '#352a37' if name == 'chimney' else '#57332e'
        shades = ('#75484b', '#8e5354', '#865052') if name == 'chimney' else ('#a15240', '#b86a4d', '#a75e44')
        image.paste(mortar, (0, 0, 16, 16))
        for y in range(0, 16, 4):
            for column in range(2):
                x = (column * 8 + (4 if y % 8 else 0)) % 16
                main = rng.choice(shades)
                for dx in range(7):
                    d.line(((x + dx) % 16, y, (x + dx) % 16, y + 2), fill=main)
                    if dx < 5:
                        d.point(((x + dx) % 16, y), fill=shades[1])
                d.point(((x + 2) % 16, y + 1), fill=shades[0])
        if name == 'chimney':
            d.line((0, 0, 15, 0), fill=INK)
            d.point([(1, 1), (6, 2), (10, 1), (15, 2)], fill=mortar)
        else:
            d.point([(2, 3), (3, 3), (11, 7), (8, 11), (9, 11), (14, 15)], fill='#d18459')
    elif name in ('toymakers_workbench', 'gift_wrapper'):
        bench = name == 'toymakers_workbench'
        body, edge, bevel = (LEATHER, INK, BREAD) if bench else (PINE, '#233a3e', GREEN)
        image.paste(body, (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline=edge)
        d.line((1, 1, 14, 1), fill=bevel)
        d.line((1, 3, 14, 3), fill=edge)
        d.line((1, 13, 14, 13), fill=edge)
        d.line((1, 14, 14, 14), fill=bevel)
        for x in (2, 13):
            d.line((x, 4, x, 12), fill=bevel)
            d.point([(x, 2), (x, 14)], fill=GOLD)
        if bench:
            d.rectangle((4, 5, 11, 11), fill='#683f3c', outline=edge)
            d.line((5, 6, 10, 6), fill=BREAD)
            d.line((6, 8, 9, 8), fill=GOLD)
            d.line((6, 10, 9, 10), fill=GOLD)
            d.point([(4, 12), (11, 12)], fill=BREAD)
        else:
            d.polygon([(4, 5), (11, 5), (11, 8), (9, 12), (6, 12), (4, 8)], fill='#376454', outline=edge)
            d.rectangle((5, 6, 10, 7), fill=INK)
            d.line((6, 8, 9, 8), fill=GOLD)
            d.rectangle((7, 9, 8, 11), fill=RED)
            d.point([(3, 6), (12, 6)], fill=ROSE)
    elif name == 'chimney_top':
        image.paste('#8e5354', (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline='#503c44')
        d.rectangle((2, 2, 13, 13), fill='#81464b', outline='#a96a64')
        d.rectangle((3, 3, 12, 12), fill='#3b2b35')
        d.rectangle((5, 4, 11, 10), fill='#251f2a')
        d.line((4, 11, 11, 11), fill='#5d3842')
        d.line((4, 4, 4, 10), fill='#5d3842')
        for point in [(0, 7), (1, 7), (7, 0), (7, 1), (14, 8), (15, 8), (9, 14), (9, 15)]:
            d.point(point, fill='#503c44')
    elif name == 'toymakers_workbench_top':
        image.paste(LEATHER, (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline=INK)
        d.rectangle((1, 1, 14, 14), outline=BREAD)
        d.rectangle((2, 2, 13, 13), fill=PINE, outline='#213f38')
        d.line((3, 3, 12, 3), fill=GREEN)
        d.line((3, 3, 3, 12), fill=GREEN)
        # Short mallet and a wooden toy wheel sit on the felt.
        d.line((4, 11, 8, 7), fill=INK, width=3)
        d.line((4, 11, 8, 7), fill=GOLD)
        d.polygon([(5, 6), (7, 4), (11, 8), (9, 10)], fill=LEATHER, outline=INK)
        d.line([(6, 6), (7, 5), (10, 8)], fill=BREAD)
        d.rectangle((9, 10, 12, 12), fill=BRASS, outline=GOLD)
        d.point((10, 11), fill=LEATHER)
    elif name == 'gift_wrapper_top':
        image.paste(PINE, (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline='#233a3e')
        d.rectangle((1, 1, 14, 14), outline=GREEN)
        d.rectangle((3, 3, 12, 9), fill=INK)
        d.rectangle((5, 7, 10, 12), fill=BERRY)
        d.rectangle((6, 8, 9, 11), fill=RED)
        d.point([(6, 9), (8, 8), (9, 10), (7, 11)], fill=CREAM)
        for y in (4, 6):
            d.line((4, y, 11, y), fill=BRASS)
            d.line((5, y, 10, y), fill=GOLD)
        d.point([(2, 2), (13, 2), (2, 13), (13, 13)], fill=ROSE)
    elif name == 'pine_wreath':
        d.ellipse((1, 1, 14, 14), fill=PINE, outline='#1a3a39')
        d.ellipse((4, 4, 11, 11), fill=(0, 0, 0, 0))
        for points in [[(2, 6), (4, 4)], [(4, 3), (6, 2)], [(8, 2), (10, 3)], [(11, 4), (13, 6)],
                       [(13, 8), (12, 10)], [(5, 12), (3, 10)], [(2, 8), (3, 9)]]:
            d.line(points, fill=GREEN)
        d.point([(3, 6), (6, 2), (10, 3), (12, 8), (3, 10)], fill=MINT)
        d.point([(3, 5), (9, 3), (12, 9)], fill=ROSE)
        bow = sprite('ribbon').crop((1, 2, 16, 15)).resize((10, 6), Image.Resampling.NEAREST)
        image.alpha_composite(bow, (3, 10))
    elif name == 'holiday_stocking':
        d.polygon([(6, 2), (13, 2), (13, 10), (12, 13), (9, 15), (3, 15), (1, 13), (2, 10), (6, 8)],
                  fill=BERRY, outline=INK)
        d.polygon([(7, 5), (11, 5), (11, 10), (9, 13), (3, 13), (2, 12), (4, 10), (7, 9)], fill=RED)
        d.polygon([(5, 2), (12, 1), (14, 2), (14, 4), (12, 5), (5, 5)], fill=WOOL, outline=INK)
        d.line((6, 3, 12, 2), fill=CREAM, width=2)
        d.line([(2, 12), (4, 10), (5, 11)], fill=ROSE)
        d.point([(8, 7), (9, 8), (8, 9), (7, 8)], fill=CREAM)
    elif name == 'star_tree_topper':
        d.polygon([(8, 0), (10, 5), (15, 5), (11, 9), (13, 14), (8, 11), (3, 14), (4, 9), (0, 5), (6, 5)],
                  fill=GOLD, outline=BRASS)
        d.polygon([(8, 2), (9, 6), (13, 6), (8, 8), (4, 11), (6, 8), (3, 6), (7, 6)], fill=SUN)
        d.line([(8, 9), (10, 9), (11, 12)], fill=BRASS)
        d.point((8, 7), fill=CREAM)
    elif name == 'treat_plate':
        image.paste('#88aab5', (0, 0, 16, 16))
        d.rectangle((2, 2, 13, 13), fill='#ccdede', outline=BLUE)
        d.ellipse((3, 3, 12, 12), outline='#eff9f5')
        d.ellipse((3, 4, 9, 10), fill=BREAD, outline=LEATHER)
        d.point([(5, 6), (7, 6), (6, 8)], fill=INK)
        d.ellipse((8, 7, 12, 11), fill=CREAM, outline='#91abb5')
    elif name == 'peppermint_torch':
        d.line((7, 6, 7, 15), fill=BERRY)
        d.line((8, 6, 8, 15), fill=RED)
        d.point([(7, 6), (8, 6), (7, 9), (8, 10), (7, 12), (8, 13)], fill=CREAM)
        d.point([(7, 7), (8, 7)], fill=GOLD)
    elif name == 'garland':
        return sprite('garland_block')
    else:
        raise ValueError(f'Missing Advent block art for {name}')
    return image


def cozy():
    image = Image.new('RGBA', (18, 18))
    d = ImageDraw.Draw(image)
    d.polygon([(3, 12), (3, 8), (6, 6), (7, 8), (10, 2), (11, 6), (14, 8), (15, 11), (13, 15), (9, 16),
               (5, 15)], fill=RED, outline=INK)
    d.polygon([(5, 12), (6, 9), (7, 11), (10, 6), (11, 9), (13, 11), (12, 14), (8, 15), (6, 14)], fill=GOLD)
    d.polygon([(7, 13), (9, 10), (11, 13), (10, 14), (8, 14)], fill=SUN)
    d.point([(3, 4), (4, 5), (14, 5), (15, 6), (16, 3)], fill=GOLD)
    return image


def wearable(name, layer):
    """Paint the standard 64×32 armor UVs shared by player models."""
    image = Image.new('RGBA', (64, 32))
    d = ImageDraw.Draw(image)
    if name == 'antler':
        if layer == 'humanoid':
            for x in (0, 8, 16, 24):
                d.line((x, 13, x + 7, 13), fill=BRASS)
                d.line((x, 12, x + 7, 12), fill=GOLD)
            for x, direction in ((6, -1), (8, 1), (15, -1), (17, 1)):
                d.line([(x, 12), (x, 8)], fill=LEATHER)
                d.line([(x + direction, 9), (x + direction, 10), (x, 11)], fill=BREAD)
                d.point((x, 8), fill=CREAM)
            d.polygon([(11, 12), (12, 10), (13, 12), (12, 13)], fill=SUN)
        return image

    cryo = name == 'cryo'
    base, shade, edge, light = (BLUE, NAVY, ICE, SNOW) if cryo else (RED, BERRY, WOOL, CREAM)
    if layer == 'humanoid':
        if cryo:
            d.rectangle((0, 0, 31, 15), fill=base)
            for x in (0, 8, 16, 24):
                d.line((x, 13, x + 7, 13), fill=edge)
                d.line((x + 7, 9, x + 7, 15), fill=shade)
                d.line((x + 1, 9, x + 5, 8), fill=light)
            d.rectangle((9, 12, 14, 15), fill=(0, 0, 0, 0))
            d.line((9, 11, 14, 11), fill=shade)
        else:
            d.rectangle((0, 0, 31, 12), fill=base)
            for x in (0, 8, 16, 24):
                d.line((x + 6, 9, x + 6, 12), fill=shade)
                d.line((x, 12, x + 7, 12), fill=edge)
                d.line((x, 11, x + 7, 11), fill=light)
            d.rectangle((27, 8, 30, 9), fill=edge)
            d.line((27, 8, 29, 8), fill=light)
        d.rectangle((16, 16, 55, 31), fill=base)
        if cryo:
            for x, width in ((16, 4), (20, 8), (28, 4), (32, 8), (40, 4), (44, 4), (48, 4), (52, 4)):
                d.polygon([(x, 21), (x + width - 2, 20), (x + width - 1, 23), (x + 1, 26), (x, 25)], fill=edge)
                d.line((x + width - 1, 25, x + width - 1, 30), fill=shade)
                d.line((x + 1, 21, x + width - 2, 21), fill=light)
                d.line((x, 30, x + width - 1, 30), fill=edge)
            d.rectangle((0, 25, 15, 31), fill=shade)
            for x in (0, 4, 8, 12):
                d.line((x, 25, x + 3, 25), fill=edge)
                d.line((x + 1, 26, x + 1, 28), fill=base)
        else:
            for x, width in ((16, 4), (20, 8), (28, 4), (32, 8), (40, 4), (44, 4), (48, 4), (52, 4)):
                d.line((x + width - 1, 21, x + width - 1, 29), fill=shade)
                d.line((x, 30, x + width - 1, 30), fill=light)
                d.line((x, 31, x + width - 1, 31), fill=edge)
            d.line((23, 20, 23, 29), fill=light)
            d.line((24, 20, 24, 29), fill=edge)
            d.rectangle((16, 27, 39, 28), fill=INK)
            d.rectangle((23, 27, 24, 28), fill=GOLD)
    elif cryo:
        d.rectangle((0, 16, 39, 31), fill=base)
        d.line((0, 20, 39, 20), fill=edge)
        d.line((0, 22, 39, 22), fill=shade)
        for x in (0, 4, 8, 12):
            d.polygon([(x, 25), (x + 2, 24), (x + 3, 25), (x + 2, 28), (x, 30)], fill=edge)
            d.point((x + 1, 25), fill=light)
            d.line((x + 3, 26, x + 3, 31), fill=shade)
    return image


def gold_present(image):
    from PIL import ImageColor

    gold_colors = [ImageColor.getrgb(c) for c in ('#653841', '#9b542f', BRASS, GOLD, SUN)]
    ribbon_colors = [ImageColor.getrgb(c) for c in ('#362442', '#552f58', '#784269', '#aa5f87', '#e5a0ad')]
    result = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, alpha = image.getpixel((x, y))
            if not alpha:
                continue
            if r > g * 1.25 and r > 40:
                colors, level = gold_colors, (r - 40) / 215
            else:
                colors, level = ribbon_colors, (max(r, g, b) - 30) / 225
            position = max(0, min(4, level * 4))
            low = int(position)
            high = min(4, low + 1)
            blend = position - low
            rgb = tuple(round(a + (b - a) * blend) for a, b in zip(colors[low], colors[high]))
            result.putpixel((x, y), (*rgb, alpha))
    return result
