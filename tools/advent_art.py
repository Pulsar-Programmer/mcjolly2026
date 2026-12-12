"""Pixel art for Advent's inventory sprites and block faces."""
from PIL import Image, ImageDraw

from advent_armor import ARMOR_ICONS, armor_icon
from pixel import Canvas, hexrgb, outline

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


def icicle_bow(stage=0):
    """Idle, then five 16x16 draw poses. Mirror each crystal limb around the arrow."""
    image = Image.new('RGBA', (16, 16))
    px = image.load()
    d = ImageDraw.Draw(image)
    full = stage == 5
    tips = [(14, 2), (14, 2), (13, 3), (13, 3), (12, 4), (12, 4)]
    tx, ty = tips[stage]
    nock = (8, 9, 10, 11, 12, 13)[stage]
    bend = (0, 0, 1, 1, 2, 2)[stage]

    # 1. Bowstring
    d.line([(tx - 1, ty + 1), (nock, nock), (ty + 1, tx - 1)], fill=SNOW if full else ICE)

    # 2. Crystal limbs (mirrored around x = y)
    def rgb(color):
        return Image.new('RGBA', (1, 1), color).getpixel((0, 0))

    for mirror in (False, True):
        def put(x, y, color):
            if 0 <= x < 16 and 0 <= y < 16:
                px[(y, x) if mirror else (x, y)] = rgb(color)

        # Dark ice outline
        for x, y in [
            (6, 3), (7, 2), (8, 1 + (bend > 1)), (9, 1 + (bend > 0)),
            (10, 2 + (bend > 1)), (11, 2 + (bend > 0)),
            (tx - 1, ty), (tx, ty), (tx, ty + 1),
            (6, 5), (7, 4), (8, 3), (9, 3 + (bend > 0)),
            (10, 3 + (bend > 0)), (11, 3 + (bend > 1)),
            (tx - 2, ty + 1), (tx - 1, ty + 1),
        ]:
            put(x, y, NAVY)

        # Midtone & bright crystal facets
        for x, y in [
            (7, 3), (8, 2), (9, 2 + (bend > 1)),
            (10, 2 + (bend > 0)), (11, 2 + (bend > 0)),
            (tx - 2, ty), (tx - 1, ty),
        ]:
            put(x, y, BLUE)
        for x, y in [
            (7, 3), (8, 2), (9, 2 + (bend > 1)),
            (10, 2 + (bend > 0)), (tx - 1, ty),
        ]:
            put(x, y, ICE)

        # Crisp snow ridge highlight
        put(8, 2, SNOW)
        put(9, 2 + (bend > 1), SNOW if full else ICE)
        if full:
            put(10, 3, SNOW)

        # Gold tip cap
        put(tx, ty, SUN)
        put(tx - 1, ty, GOLD)
        put(tx, ty + 1, GOLD)

    # 3. Arrow (stages 1..5)
    if stage:
        pt = (0, 0, 1, 1, 2, 3)[stage]
        for i in range(pt + 1, nock):
            px[i, i] = rgb(SNOW if full else CREAM)
        fletch = ICE if full else ROSE
        for k in (nock, nock - 1):
            px[k - 1, k] = rgb(fletch)
            px[k, k - 1] = rgb(fletch)
        px[nock, nock] = rgb(BLUE if full else RED)
        for dx, dy, color in [
            (0, 0, SNOW),
            (1, 0, ICE), (0, 1, ICE),
            (2, 0, NAVY), (0, 2, NAVY),
            (1, 1, SNOW),
        ]:
            px[pt + dx, pt + dy] = rgb(color)

    # 4. Festive red & gold grip
    for x, y, color in [
        (4, 6, GOLD), (6, 4, GOLD),
        (5, 6, INK), (6, 5, INK),
        (5, 5, RED),
        (4, 5, BERRY), (5, 4, BERRY),
    ]:
        px[x, y] = rgb(color)

    # 5. Full charge frost sparkles
    if full:
        for sx, sy in [(11, 1), (1, 11)]:
            px[sx, sy] = rgb('#ffffff')
            for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                if 0 <= sx + dx < 16 and 0 <= sy + dy < 16 and px[sx + dx, sy + dy][3] == 0:
                    px[sx + dx, sy + dy] = rgb(ICE)
    return image


def starlight_blade():
    """Vanilla-style sword: night-blue blade with a squared tip and two star glints, a gold
    tapered guard and pommel, and a stick handle. 'o' fills the tip's top-right corner."""
    rows = [
        "...............o",
        ".............WW.",
        "............Wmd.",
        "...........Wmd..",
        "..........WSd...",
        ".........Wmd....",
        "...a....lmd.....",
        "....a..lSD......",
        "....bblmD.......",
        ".....cb.........",
        ".....Lcc........",
        "....B..ec.......",
        "...L.....e......",
        ".ab.............",
        ".ce.............",
        "................",
    ]
    palette = {'W': 'eef0ff', 'l': 'b4bcff', 'm': '4650c8', 'd': '2a2f8a', 'D': '181a52', 'S': 'fff1a0', 'a': 'fff0a8', 'b': 'f2c14e', 'c': 'c98a2c', 'e': '8f5a1c', 'L': '8a5a33', 'B': '5a3a1f', 'o': '0e0b24'}
    canvas = Canvas(16, 16)
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key != '.':
                canvas.set(x, y, hexrgb(palette[key]))
    outline(canvas, hexrgb('0e0b24'))
    return canvas.img


def sprite(name, paper_palette=None):
    if name == 'north_pole_compass':
        return compass()
    if name in ARMOR_ICONS:
        return armor_icon(name)
    if name == 'starlight_blade':
        return starlight_blade()

    image = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(image)

    def pixels(rows, colors):
        assert len(rows) == 16 and all(len(row) == 16 for row in rows)
        colors['#'] = INK
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if key != '.':
                    d.point((x, y), fill=colors[key])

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
        pixels([
            "................",
            ".........###....",
            "........#gbc#...",
            ".......#gb#c###.",
            "......#gbcc#gbc#",
            ".....#gbcc#gb#c#",
            "....#grbc#gbcc#.",
            "...#gbrR#gbcc#..",
            "..#gbccrRbc#pp..",
            ".#gbcc#brRpmm#..",
            ".#bcc#gbcpGpp...",
            "..###gbcc#RR#...",
            "...#gbcc#rR#....",
            "...#bcc#.##.....",
            "....###.........",
            "................",
        ], {'g': GOLD, 'b': BREAD, 'c': LEATHER, 'r': ROSE, 'R': RED, 'p': PINE, 'm': MINT, 'G': GREEN})
    elif name == 'workshop_coin':
        d.ellipse((2, 1, 13, 14), fill=BRASS, outline=INK)
        d.ellipse((3, 2, 12, 12), fill=GOLD)
        d.ellipse((4, 3, 11, 11), outline=BRASS)
        line(SUN, (5, 2), (9, 2))
        poly(SUN, (7, 4), (8, 6), (10, 7), (8, 8), (7, 10), (6, 8), (5, 7), (6, 6))
        dots(CREAM, (7, 7), (3, 6))
    elif paper_palette:
        _, edge, base, glint, accent = ('#' + shade for shade in paper_palette)
        shape(edge, (1, 13), (3, 10), (3, 4), (5, 2), (13, 2), (14, 3), (14, 5), (12, 6), (11, 12), (9, 14), (2, 14))
        poly(base, (4, 5), (12, 4), (10, 12), (3, 12))
        line(glint, (5, 3), (12, 3), (13, 4))
        line(CREAM, (2, 13), (8, 13))
        dots(accent, (5, 6), (8, 8), (5, 10), (10, 5))
        dots(CREAM, (6, 6), (9, 8), (6, 10), (10, 10))
    elif name == 'ribbon':
        shape(BERRY, (1, 4), (3, 2), (6, 3), (8, 5), (11, 2), (14, 3), (15, 6), (13, 8), (10, 8), (13, 13), (10, 12), (9, 14), (7, 9), (4, 14), (4, 12), (1, 13), (5, 8), (2, 8))
        poly(RED, (2, 4), (4, 3), (7, 6), (4, 6), (3, 5))
        poly(RED, (9, 6), (12, 3), (14, 4), (13, 6))
        poly(RED, (3, 11), (6, 8), (7, 8), (5, 11))
        poly(RED, (9, 8), (10, 9), (11, 12), (10, 11))
        rect(ROSE, 7, 6, 8, 7)
        dots(ROSE, (3, 4), (4, 4), (12, 4), (13, 4))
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
        shape(BERRY, (3, 1), (6, 1), (8, 2), (11, 1), (12, 2), (10, 5),
              (13, 8), (14, 11), (13, 13), (11, 14), (4, 14), (1, 12), (2, 9), (5, 5))
        poly(RED, (4, 2), (6, 2), (7, 4), (10, 3), (9, 5), (10, 8),
             (11, 11), (9, 13), (4, 13), (2, 11), (4, 8), (6, 5))
        line(ROSE, (4, 3), (6, 4))
        line(ROSE, (3, 11), (4, 9), (6, 7))
        line(GOLD, (5, 5), (10, 5), (12, 4), (13, 5), (12, 6), (10, 5), (11, 7))
        dots(SUN, (6, 5), (10, 5))
        shape(GOLD, (11, 7), (13, 7), (15, 9), (13, 11), (10, 10), (10, 8))
        poly(CREAM, (11, 8), (13, 8), (14, 9), (13, 10), (11, 9))
        dots(BRASS, (11, 8))
    elif name == 'cryo_ingot':
        shape(BLUE, (1, 9), (5, 4), (12, 4), (14, 7), (14, 10), (10, 13), (2, 13))
        poly(ICE, (2, 9), (5, 5), (12, 5), (13, 7), (9, 10))
        poly(SNOW, (5, 5), (10, 5), (7, 7), (4, 8))
        poly(NAVY, (10, 11), (13, 8), (13, 10), (10, 12))
        line(ICE, (3, 11), (8, 11))
    elif name == 'snowball_cannon':
        pixels([
            "................",
            "................",
            "..........####..",
            "......####siii#.",
            "...###ssibinndi#",
            "..#isibbbinssnd#",
            ".#sibbbiibnssnd#",
            ".#ibbsbbbdinnid#",
            ".#dbsssbbdiiid#.",
            "..#dbsbddd####..",
            "...#dd####......",
            "...#cb#.........",
            "..#cb#..........",
            "..#cc#..........",
            "...##...........",
            "................",
        ], {'s': SNOW, 'i': ICE, 'b': BLUE, 'd': NAVY, 'n': INK, 'c': BREAD})
    elif name == 'gingerbread_golem_kit':
        shape(PINE, (1, 7), (4, 4), (12, 4), (14, 7), (14, 12), (11, 14), (1, 14))
        poly(LEATHER, (2, 7), (4, 5), (12, 5), (13, 7), (11, 9), (2, 9))
        dots(BREAD, (3, 7), (12, 7))
        shape(LEATHER, (4, 7), (4, 4), (6, 2), (9, 2), (11, 4), (11, 7), (10, 8), (5, 8))
        poly(BREAD, (5, 4), (6, 3), (9, 3), (10, 4), (10, 6), (9, 7), (6, 7), (5, 6))
        dots(CREAM, (6, 4), (9, 4), (6, 6), (7, 7), (8, 7), (9, 6))
        line(MINT, (2, 8), (11, 8), (13, 7))
        rect(GREEN, 2, 9, 10, 12)
        line(PINE, (11, 9), (11, 13))
        line(GREEN, (12, 9), (13, 8))
        rect(CREAM, 5, 10, 8, 12)
        line(BRASS, (6, 11), (7, 11))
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
    elif name == 'north_star_staff':
        shape(LEATHER, (1, 13), (9, 5), (11, 6), (3, 15), (1, 15))
        line(GOLD, (2, 13), (9, 6))
        shape(GOLD, (11, 0), (12, 3), (15, 4), (13, 6), (13, 9), (10, 7), (7, 8), (8, 5), (7, 3), (10, 3))
        sparkle(SUN, 11, 4)
        dots(ICE, (4, 5), (14, 11))
    elif name == 'miracle_bell':
        shape(BRASS, (6, 4), (6, 2), (7, 1), (9, 1), (10, 2), (10, 4))
        dots(SUN, (7, 2))
        dots(INK, (8, 2))
        shape(BLUE, (6, 4), (10, 4), (12, 6), (12, 8), (14, 10), (14, 12),
              (10, 13), (9, 15), (7, 15), (6, 13), (2, 12), (2, 10), (4, 8), (4, 6))
        poly(ICE, (5, 6), (7, 4), (9, 4), (11, 6), (11, 8), (5, 8))
        line(SNOW, (5, 7), (6, 5), (8, 4))
        poly(NAVY, (5, 8), (11, 8), (13, 10), (10, 11), (6, 11), (3, 10))
        line(BLUE, (5, 9), (11, 9))
        dots(SNOW, (8, 8), (7, 9), (9, 9), (8, 10))
        line(GOLD, (3, 11), (6, 12), (10, 12), (13, 11))
        dots(SUN, (4, 11), (5, 11), (8, 14))
        sparkle(ICE, 2, 4)
        dots(SNOW, (2, 4), (13, 3))
    elif name in ('jingle_bell_bumper', 'golden_bell'):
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
        poly(PINE, (0, 3), (3, 5), (3, 3), (5, 7), (7, 8), (9, 8), (11, 6),
             (13, 3), (13, 5), (15, 3), (15, 8), (13, 9), (14, 10), (11, 11),
             (11, 12), (8, 13), (5, 12), (4, 11), (2, 11), (3, 9), (0, 8))
        line(GREEN, (1, 5), (4, 8), (7, 10), (9, 10), (12, 8), (14, 5))
        line(GREEN, (3, 5), (4, 8), (2, 8))
        line(GREEN, (12, 6), (12, 8), (14, 7))
        line(GREEN, (5, 8), (5, 10), (4, 10))
        line(GREEN, (11, 8), (11, 10), (12, 10))
        dots(MINT, (1, 5), (2, 6), (4, 8), (11, 8), (13, 6), (14, 5))
        shape(BERRY, (4, 7), (5, 6), (7, 7), (8, 8), (10, 6), (11, 6), (12, 7),
              (12, 10), (10, 10), (11, 13), (9, 12), (9, 14), (8, 13), (7, 11),
              (6, 14), (5, 13), (4, 13), (6, 10), (4, 10))
        poly(RED, (5, 7), (6, 7), (8, 9), (5, 9))
        poly(RED, (8, 9), (10, 7), (11, 7), (11, 9))
        line(RED, (7, 10), (5, 12))
        line(RED, (8, 10), (9, 12))
        dots(ROSE, (5, 7), (7, 9), (8, 9), (10, 7))
    elif name == 'garland_block':
        # Both crossed planes sample the same nine-pixel strip.
        pixels([
            "......pgp.......",
            "....pgmgp.......",
            "...ppgmpp.p.....",
            "....pmgpgp......",
            "...p.pggmp......",
            "...bp.gpp.b.....",
            "...brbppbhb.....",
            "...bhrrbrhb.....",
            "....bbhrbb......",
            ".....brbrb......",
            "....brbprb......",
            "....bbgpbp......",
            "...p.pmgppp.....",
            "....pgmgmp......",
            ".....ppgg.p.....",
            "......pgp.......",
        ], {'p': PINE, 'g': GREEN, 'm': MINT, 'b': BERRY, 'r': RED, 'h': ROSE})
    else:
        raise ValueError(f'Missing Advent sprite for {name}')
    return image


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
    elif name in ('snowglobe', 'snowglobe_top'):
        image.paste((84, 177, 209, 32), (0, 0, 16, 16))
        d.rectangle((0, 0, 15, 15), outline=(140, 217, 233, 162))
        for x, y in [(1, 1), (14, 1), (1, 14), (14, 14)]:
            d.point((x, y), fill=(206, 247, 255, 182))
        d.line((2, 5, 5, 2), fill=(239, 255, 255, 210))
        d.line((2, 8, 4, 6), fill=(196, 246, 255, 116))
        d.line((11, 13, 13, 11), fill=(197, 246, 255, 144))
        if name == 'snowglobe':
            d.point([(3, 11), (6, 4), (10, 2), (13, 6), (11, 9), (5, 13)], fill=SNOW)
    elif name == 'snowglobe_scene':
        # UV regions used by the pedestal, fir, snow and star.
        image.paste(LEATHER, (0, 0, 16, 16))
        for y, color in enumerate([GOLD, LEATHER, '#673343', INK]):
            d.line((0, y, 15, y), fill=color)
        for x in (1, 7, 13):
            d.rectangle((x, 0, x + 1, 2), fill=BRASS)
            d.line((x, 0, x, 1), fill=SUN)
            d.point((x + 1, 1), fill=GOLD)
        d.rectangle((0, 4, 15, 7), fill=PINE)
        for x in range(16):
            d.line((x, 4, x, 5 + x % 2), fill=GREEN)
            d.line((x, 4, x, 4 + (x % 3 == 1)), fill=SNOW)
        d.point([(2, 6), (10, 6)], fill=ROSE)
        d.point([(5, 5), (13, 5)], fill=SUN)
        d.rectangle((0, 8, 7, 15), fill=SNOW)
        d.point([(1, 9), (6, 10), (2, 13), (5, 14)], fill='#b6e3ef')
        d.rectangle((8, 8, 11, 11), fill=GOLD)
        d.rectangle((9, 8, 10, 10), fill=SUN)
        d.rectangle((12, 8, 15, 11), fill=INK, outline='#673343')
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
