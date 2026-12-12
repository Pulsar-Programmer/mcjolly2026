"""
Generates every texture, model, blockstate, item definition, recipe, loot table, tag and the
language file for the mod. All pixel art here is drawn from scratch by this script.

Run from anywhere:  python3 tools/gen_assets.py
"""
import json
import math
import os

from PIL import Image

from pixel import Canvas, hexrgb, shade, jitter, outline

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/xmasjolly26')
DATA = os.path.join(RES, 'data')
NS = 'xmasjolly26'

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        json.dump(obj, fh, indent=2)
        fh.write('\n')


def tex_path(kind, name):
    p = os.path.join(ASSETS, 'textures', kind, name + '.png')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    return p


# ============================================================================ item sprites
def item_sprite(rows, palette, edge=None):
    assert len(rows) == 16
    colors = {key: hexrgb(value) for key, value in palette.items()}
    canvas = Canvas(16, 16)
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, key in enumerate(row):
            if key != '.':
                canvas.set(x, y, colors[key])
    if edge:
        outline(canvas, hexrgb(edge))
    return canvas


def candy_cane():
    return item_sprite([
        "................",
        "........HHrr....",
        "......rRHHsRR...",
        ".....RRp....WH..",
        ".....hp.....sWH.",
        ".....Wh......pR.",
        "......s......Rr.",
        "............Rp..",
        "...........pWh..",
        "..........HWh...",
        ".........rRp....",
        "........RRp.....",
        ".......HWh......",
        "......HWh.......",
        "......rp........",
        "................",
    ], {'H': 'fffcf0', 'W': 'f8e8d9', 'h': 'd6baca', 's': 'b990a4',
        'r': 'ff7980', 'R': 'd94355', 'p': 'a82b48'}, edge='5b2337')


def hot_cocoa():
    bowl = item_sprite([
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....gggggg.....",
        "...ggdCCkddgg...",
        "..gdkMCdCMkddg..",
        ".gdkddkkMCdkdgg.",
        ".awggggggggggwa.",
        "..ogwwowwgooao..",
        "..LoogooaoaoL...",
        "...LooooaoaL....",
        "....LLaaLLL.....",
        "......LLL.......",
        "................",
    ], {'C': 'f6eaeb', 'M': 'fff6e0', 'g': 'e6aa64',
        'd': '8a482b', 'k': '633025', 'w': 'c88448', 'o': 'ad6538',
        'a': '804527', 'L': '673529'}, edge='482731')
    for x, y, opacity in ((7, 1, 120), (6, 2, 160), (7, 3, 200),
                          (11, 2, 120), (10, 3, 160), (10, 4, 200)):
        bowl.set(x, y, hexrgb('f6eaeb', opacity))
    return bowl


def gingerbread_cookie():
    return item_sprite([
        "................",
        "......tttt......",
        ".....ttGGGt.....",
        ".....GeGGea.....",
        ".....GGtGGa.....",
        "......Gwwa......",
        "...tGttGGtaGGa..",
        "..twGGGgrGGGwa..",
        "..awaGaGbGaaag..",
        ".....GaGrGg.....",
        ".....GtGbGa.....",
        "....tGGaaGGa....",
        "....wGa..Gwa....",
        "...twGa..Gwag...",
        "...aaa....ggg...",
        "................",
    ], {'t': 'e6a057', 'G': 'c58142', 'a': 'a35b36', 'g': '84412e',
        'e': '61332e', 'w': 'fff1d7', 'r': 'e56b62', 'b': '537d5b'}, edge='542b26')


def antler():
    return item_sprite([
        "................",
        "...h.......h....",
        "...ht..h...ht...",
        "...ht..ht..ht...",
        "....ht..t.ht....",
        ".....ht.t.ht....",
        "......hthtb..h..",
        ".......htb..ht..",
        ".......htb.ht...",
        "......htbtbb....",
        "......htbb......",
        ".....htb........",
        "....htb.........",
        "...thb..........",
        "...ba...........",
        "................",
    ], {'h': 'f4d5a3', 't': 'd9aa76', 'b': 'ac764e', 'a': '815036'}, edge='614133')


def krampus_chain():
    return item_sprite([
        "................",
        "...........oo...",
        "..........osho..",
        ".........oh..so.",
        ".........ho..mo.",
        "........hs..smo.",
        "......ohmo.smo..",
        ".....oh..smoo...",
        ".....hs..mo.....",
        "....hm..soo.....",
        "...hmo.smo......",
        "..oh.smoo.......",
        ".oh..mo.........",
        ".om.so..........",
        "..omo...........",
        "................",
    ], {'o': '373042', 'm': '62556d', 's': '8c8099', 'h': 'c1afc5'})


def frost_sword():
    # Vanilla-style sword: ice blade with a light upper edge and a squared tip,
    # a short guard and a stick handle. 'o' fills the tip's top-right corner.
    return item_sprite([
        "...............o",
        ".............lW.",
        "............Wmd.",
        "...........lmd..",
        "..........Wmd...",
        ".........lmd....",
        "........Wmd.....",
        "....l..lmd......",
        "....mmlmD.......",
        ".....dm.........",
        ".....Ldd........",
        "....B..DD.......",
        "...L............",
        ".lm.............",
        ".dD.............",
        "................",
    ], {'W': 'ffffff', 'l': 'c8f4ff', 'm': '7fd8f0', 'd': '3ea5cf', 'D': '2a6fa3', 'L': '8a5a33', 'B': '5a3a1f', 'o': '16203d'},
        edge='16203d')


def sleigh_item():
    return item_sprite([
        "................",
        "................",
        "..GG............",
        ".gRRg...........",
        ".gRgGg.......GG.",
        ".grvvRG.....Ggg.",
        "..grvvrGGGGgRg..",
        "..gRrrrrrrrRgb..",
        "...gRRrRRrrgB...",
        "....BBBBBBBB....",
        ".....g....g..Gg.",
        ".....gg...gg..g.",
        "..GgGGGGGGGGGg..",
        "...ggggggggg....",
        "................",
        "................",
    ], {'G': 'ffe19a', 'g': 'cc8c4c', 'R': 'e46260', 'r': 'b73749',
        'B': '772739', 'b': '922d3d', 'v': '3b8d68'}, edge='4a2937')


def spawn_egg(shell, markings):
    return item_sprite([
        "................",
        "......lll.......",
        ".....lllbs......",
        ".....lbmbbs.....",
        "....llMMbbsd....",
        "....lbMbbsdd....",
        "....lbbbsMsd....",
        "...lbbbbsMMsd...",
        "...lmbbbbsbsd...",
        "...lMbbbssssd...",
        "...bbMbsmsddd...",
        "...sbssMMdddd...",
        "....sssdmddd....",
        ".....sddddd.....",
        "................",
        "................",
    ], dict(zip('dlbsMm', (*shell, *markings), strict=True)), edge=shell[0])


def fairy_lights_item():
    return item_sprite([
        "................",
        "................",
        "................",
        ".g............g.",
        "..wg........gw..",
        "...wwg....gww...",
        "...d..wwgww.d...",
        "..kRr.d..d.kYy..",
        "..krr.CB.Gnkyy..",
        "...r..BB.GN.y...",
        "......b..nN.....",
        "..........n.....",
        "................",
        "................",
        "................",
        "................",
    ], {'g': '568879', 'w': '315c53', 'd': '24434b', 'k': '553343',
        'R': 'ffe0b2', 'r': 'ea6061', 'C': 'def6ff', 'B': '76cce5',
        'b': '4b80b1', 'Y': 'fff5c9', 'y': 'ecac52', 'G': 'd8ffba',
        'N': '75c995', 'n': '4f9b7d'})


def ornament_item(color):
    glass = dict(zip('dsmbl', ORNAMENT_GLASS[color], strict=True))
    return item_sprite([
        "................",
        ".......gg.......",
        "......g..a......",
        "......Ggag......",
        ".....agGgda.....",
        ".....bbbmms.....",
        "....blWlbmss....",
        "...blllbmbmss...",
        "...blWbmmGmss...",
        "...bblmmGWgsd...",
        "...mbmmmsgsdd...",
        "....mmsssds.....",
        ".....ssddds.....",
        "......dddd......",
        "................",
        "................",
    ], {**glass, 'a': '986039', 'g': 'daa657', 'G': 'ffe09a', 'W': 'fff4d9'},
        edge=glass['d'])


# ============================================================================ block textures

def save_block(name, canvas):
    image = canvas.img.resize((16, 16), Image.Resampling.BOX)
    # Preserve one-pixel details on the cutout light strands after downsampling.
    image.putalpha(image.getchannel('A').point([0] * 64 + [255] * 192))
    image.save(tex_path('block', name))


def gingerbread_block():
    c = Canvas(32, 32, 20)
    crust, dough, crumb = map(hexrgb, ('7f351f', 'b96d37', 'e5a45f'))
    for y in range(32):
        for x in range(32):
            edge = min(x, y, 31 - x, 31 - y)
            color = crust if edge < 2 else dough
            glaze = 1.12 if x < 5 or y < 5 else 0.96 if x > 25 or y > 25 else 1
            c.set(x, y, jitter(shade(color, glaze), c.rng, 0.075))
    for _ in range(75):
        x, y = c.rng.randrange(2, 30), c.rng.randrange(2, 30)
        c.set(x, y, shade(crust, 0.90))
        c.set(x, y + 1, shade(crumb, 0.91))

    # Each half carries its own piping so slab edges and stair risers keep the pattern.
    curls = [(x, 1 + (0, 0, 1, 1)[(x - 2) % 4]) for x in range(2, 14)]
    drops = [(x, 5) for x in (2, 5, 10, 13)]
    flake = [(7 + dx, 5 + dy) for dx, dy in ((0, -1), (-1, 0), (0, 0), (1, 0), (0, 1))]
    piping = curls + drops + flake
    for points in (piping, [(15 - x, 15 - y) for x, y in piping]):
        for x, y in points:
            c.rect(x * 2, y * 2 + 1, 2, 2, hexrgb('944528'))
        for x, y in points:
            icing = 'fff1cf' if (x, y - 1) not in points else 'dcb688'
            c.rect(x * 2, y * 2, 2, 2, hexrgb(icing))
    return c


# Shadow, midtone, highlight and thread colors for each ribbon.
RIBBONS = {
    'red': ('955022', 'd78d32', 'ffe193', 'fff0ba'),
    'green': ('771c39', 'bc3653', 'fa8992', 'ffd1ba'),
    'blue': ('426385', '89a9c4', 'dfedf3', 'ffffee'),
}

WRAPPING = {
    'red': ('942b3d', 'dc795b'),
    'green': ('276749', '91b980'),
    'blue': ('294b83', '769eb9'),
}

# A repeat of eight pixels keeps the wrapping aligned across the top and sides.
WRAP_PATTERNS = {
    'red': (
        '...*....',
        '...+....',
        '...+....',
        '*++*++*.',
        '...+....',
        '...+....',
        '...*....',
        '.......+',
    ),
    'green': (
        '++......',
        '+.+.....',
        '.+.+....',
        '..+.***.',
        '...*++*.',
        '..***...',
        '........',
        '......+.',
    ),
    'blue': (
        '*..+..*.',
        '.+.+.+..',
        '..+++...',
        '+++++++.',
        '..+++...',
        '.+.+.+..',
        '*..+..*.',
        '.......+',
    ),
}


def wrap_paper(color, seed):
    c = Canvas(32, 32, seed)
    paper, print_ink = map(hexrgb, WRAPPING[color])
    motif = WRAP_PATTERNS[color]
    for y in range(32):
        for x in range(32):
            mark = motif[y % 8][x % 8]
            tone = print_ink if mark == '*' else shade(print_ink, 0.78) if mark == '+' else paper
            edge = 1.22 if min(x, y) == 0 else 0.76 if max(x, y) >= 30 else 1
            c.set(x, y, jitter(shade(tone, edge), c.rng, 0.045))
    return c


def present_texture(color, side, seed):
    c = wrap_paper(color, seed)
    shadow, mid, light, thread = map(hexrgb, RIBBONS[color])
    if side == 'bottom':
        for y in range(32):
            for x in range(32):
                fold = min(x, 31 - x) - min(y, 31 - y)
                factor = 0.63 if fold in (-1, 0) else 0.97 if fold == 1 else 0.82 if fold > 1 else 0.90
                c.set(x, y, shade(c.get(x, y), factor))
        c.rect(14, 13, 4, 6, shadow)
        c.rect(14, 13, 3, 5, mid)
        c.rect(15, 14, 1, 2, light)
        return c

    trim = (shadow, thread, light, mid, mid, shadow)
    for y in range(32):
        glint = 1.0 + 0.13 * math.cos((y - 5) * math.tau / 32)
        for x, tone in enumerate(trim, 13):
            c.set(x, y, shade(tone, glint))
    if side == 'top':
        for x in range(32):
            glint = 1.0 + 0.13 * math.cos((x - 5) * math.tau / 32)
            for y, tone in enumerate(trim, 13):
                c.set(x, y, shade(tone, glint))
    else:
        for y in (2, 29):
            for x in (*range(13), *range(19, 32)):
                c.set(x, y, shade(c.get(x, y), 1.20))
    return c


def ribbon_tex(color, seed):
    c = Canvas(32, 32, seed)
    shadow, mid, light, thread = map(hexrgb, RIBBONS[color])
    for y in range(32):
        for x in range(32):
            fold = min(abs(x - 10), abs(x - 21))
            tone = shadow if y % 16 in (4, 5, 6) or fold == 0 else mid
            if y % 16 in (2, 15):
                tone = light
            if y % 16 == 1 or (y % 16 == 3 and x % 3 == 0):
                tone = thread
            c.set(x, y, jitter(tone, c.rng, 0.035))
    return c


def fairy_lights_block():
    c = Canvas(32, 32, 30)
    wire, wire_light, socket = map(hexrgb, ('183c36', '568064', '29493b'))
    bulbs = [
        ('80223c', 'eb4c5b', 'ffafa1'),
        ('91602f', 'ffb649', 'ffeda2'),
        ('2d487d', '569ff1', 'b4edff'),
        ('22645b', '47c99a', 'c0ffba'),
        ('753e80', 'd86db3', 'ffc8ea'),
    ]
    for strand, base in enumerate((5, 17)):
        cord = [base + round(4 * math.sin(math.pi * x / 31)) for x in range(32)]
        for x, y in enumerate(cord):
            c.set(x, y + 1, wire)
            c.set(x, y, wire_light if x % 4 in (0, 1) else wire)
        for n, x in enumerate(range(3 + strand * 2, 30, 8)):
            y = cord[x] + 2
            dark, glow, glass = map(hexrgb, bulbs[(n + strand * 3) % len(bulbs)])
            c.rect(x - 1, y, 3, 1, socket)
            c.rect(x - 1, y + 1, 3, 1, dark)
            c.rect(x - 2, y + 2, 5, 2, dark)
            c.rect(x - 1, y + 1, 3, 4, glow)
            c.set(x + 1, y + 4, dark)
            c.set(x - 1, y + 4, dark)
            c.set(x, y + 5, dark)
            c.set(x - 1, y + 2, glass)
            c.set(x, y + 2, hexrgb('fff7dc'))
            c.set(x - 1, y + 3, glass)
    return c


ORNAMENT_GLASS = {
    'red': ('581b33', '8f2541', 'bc354f', 'e36765', 'ffac90'),
    'green': ('143b3b', '1c6452', '2c8c69', '5db78b', 'a6e4b0'),
    'blue': ('203459', '2b5192', '3b73be', '61a1d8', 'a0daed'),
    'white': ('8498b0', 'afc2d5', 'd7e5ee', 'f4fcff', 'ffffff'),
    'orange': ('80301e', 'b5481d', 'e86e21', 'ff9e3c', 'ffd594'),
    'magenta': ('622055', '952283', 'c93eb3', 'ed74d4', 'ffb6ed'),
    'light_blue': ('235880', '3388b9', '52baf1', '8adaff', 'd3f6ff'),
    'yellow': ('92701c', 'cfa817', 'f3df24', 'fff56b', 'fffdb6'),
    'lime': ('3c601d', '6c9420', '99cf32', 'c0ed55', 'ecff9c'),
    'pink': ('933e61', 'c56184', 'f28eaf', 'ffb7cc', 'ffe1e6'),
    'gray': ('232737', '353a48', '505664', '737e8c', 'b1bdc9'),
    'light_gray': ('525566', '787e8b', '9da4ad', 'c1c8ce', 'e8edef'),
    'cyan': ('0a3946', '0e6070', '13949f', '41c8c6', '96efdc'),
    'purple': ('371951', '592497', '843cc4', 'b478e8', 'e0b1ff'),
    'brown': ('3a2023', '5e352b', '895238', 'b37a4e', 'e3ae79'),
    'black': ('080914', '10121d', '222432', '383e50', '666f87'),
    'gold': ('6b3b25', 'a7612d', 'd08b34', 'edb950', 'ffe28c'),
}


# Use the same color families as the ornaments, with contrasting ribbon and print.
for color, (_, shadow, mid, light, highlight) in ORNAMENT_GLASS.items():
    if color in WRAPPING or color == 'gold':
        continue
    WRAPPING[color] = (mid, shadow if color in ('white', 'yellow', 'lime', 'light_gray') else light)
    trim = ('green' if color in ('white', 'lime', 'yellow', 'light_blue') else
            'blue' if color in ('orange', 'magenta', 'pink', 'cyan', 'brown') else 'red')
    RIBBONS[color] = RIBBONS[trim]
    WRAP_PATTERNS[color] = WRAP_PATTERNS[trim]


def ornament_block(color):
    c = Canvas(32, 32)
    glass = tuple(map(hexrgb, ORNAMENT_GLASS[color]))
    for y in range(32):
        for x in range(32):
            # The horizontal faces sample rows 10–21. The sides sample rows 20–31.
            cy = 23 if y >= 20 else 13
            distance = math.hypot((x - 14) * 0.9, y - cy)
            index = max(0, 4 - int(distance / 2))
            rim = y >= 29 and 12 <= x <= 19
            c.set(x, y, glass[max(index, 1) if rim else index])
    for x, y in ((12, 12), (12, 22)):
        c.rect(x, y, 2, 2, hexrgb('fff6de'))
    # Align the painted star to the final texel grid so it reads on the small side faces.
    for x, y in ((16, 24), (16, 28), (14, 26), (18, 26)):
        c.rect(x, y, 2, 2, hexrgb('dca760'))
    c.rect(16, 26, 2, 2, hexrgb('fff1c4'))
    return c


def ornament_cap():
    c = Canvas(32, 32, 40)
    bronze, gold, highlight = map(hexrgb, ('8d552e', 'c88a40', 'ffe6a2'))
    for y in range(32):
        for x in range(32):
            tone = (bronze, gold, highlight, gold)[x % 4]
            if y == 17 or (y == 18 and x % 2 == 0):
                tone = highlight
            c.set(x, y, jitter(tone, c.rng, 0.04))
    return c


# ============================================================================ models and blockstates

def item_def(name, model):
    write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': model}})


def item_model(name, parent='minecraft:item/generated', texture=None):
    write_json(os.path.join(ASSETS, 'models/item', name + '.json'),
               {'parent': parent, 'textures': {'layer0': texture or f'{NS}:item/{name}'}})
    item_def(name, f'{NS}:item/{name}')


def block_model(name, obj):
    write_json(os.path.join(ASSETS, 'models/block', name + '.json'), obj)


def blockstate(name, variants):
    write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': variants})


def face(tex, uv=None, cull=None):
    f = {'texture': tex}
    if uv:
        f['uv'] = uv
    if cull:
        f['cullface'] = cull
    return f


def box(frm, to, tex, uv_from_pos=True, cull=False):
    """An element whose faces all use `tex`, with UVs taken from the element's position (like vanilla's default)."""
    x1, y1, z1 = frm
    x2, y2, z2 = to
    uvs = {
        'down': [x1, 16 - z2, x2, 16 - z1], 'up': [x1, z1, x2, z2],
        'north': [16 - x2, 16 - y2, 16 - x1, 16 - y1], 'south': [x1, 16 - y2, x2, 16 - y1],
        'west': [z1, 16 - y2, z2, 16 - y1], 'east': [16 - z2, 16 - y2, 16 - z1, 16 - y1],
    }
    faces = {}
    for d, uv in uvs.items():
        uv = [max(0, min(16, v)) for v in uv]
        faces[d] = face(tex, uv, d if cull else None)
    return {'from': list(frm), 'to': list(to), 'faces': faces}


def present_model(color):
    name = f'{color}_present'
    full = {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {
        'down': face('#bottom', cull='down'), 'up': face('#top', cull='up'),
        'north': face('#side', cull='north'), 'south': face('#side', cull='south'),
        'west': face('#side', cull='west'), 'east': face('#side', cull='east')}}
    bow = [
        box((3.5, 16, 7), (7, 18.5, 9), '#ribbon'),
        box((9, 16, 7), (12.5, 18.5, 9), '#ribbon'),
        box((7, 16, 6.5), (9, 17.5, 9.5), '#ribbon'),
    ]
    # The bow sits above the block, so position-based UVs collapse its vertical faces.
    for loop in bow:
        height = loop['to'][1] - loop['from'][1]
        for side in ('north', 'south', 'east', 'west'):
            loop['faces'][side]['uv'][3] = height
    block_model(name, {
        'parent': 'minecraft:block/block',
        'textures': {
            'particle': f'{NS}:block/present_{color}_side',
            'side': f'{NS}:block/present_{color}_side',
            'top': f'{NS}:block/present_{color}_top',
            'bottom': f'{NS}:block/present_{color}_bottom',
            'ribbon': f'{NS}:block/present_{color}_ribbon',
        },
        'elements': [full] + bow,
    })
    blockstate(name, {'': {'model': f'{NS}:block/{name}'}})
    item_def(name, f'{NS}:block/{name}')


def gingerbread_models():
    tex = f'{NS}:block/gingerbread_block'
    block_model('gingerbread_block', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
    blockstate('gingerbread_block', {'': {'model': f'{NS}:block/gingerbread_block'}})
    item_def('gingerbread_block', f'{NS}:block/gingerbread_block')

    t3 = {'bottom': tex, 'side': tex, 'top': tex}
    block_model('gingerbread_slab', {'parent': 'minecraft:block/slab', 'textures': t3})
    block_model('gingerbread_slab_top', {'parent': 'minecraft:block/slab_top', 'textures': t3})
    blockstate('gingerbread_slab', {
        'type=bottom': {'model': f'{NS}:block/gingerbread_slab'},
        'type=double': {'model': f'{NS}:block/gingerbread_block'},
        'type=top': {'model': f'{NS}:block/gingerbread_slab_top'},
    })
    item_def('gingerbread_slab', f'{NS}:block/gingerbread_slab')

    block_model('gingerbread_stairs', {'parent': 'minecraft:block/stairs', 'textures': t3})
    block_model('gingerbread_stairs_inner', {'parent': 'minecraft:block/inner_stairs', 'textures': t3})
    block_model('gingerbread_stairs_outer', {'parent': 'minecraft:block/outer_stairs', 'textures': t3})
    write_stairs_blockstate('gingerbread_stairs')
    item_def('gingerbread_stairs', f'{NS}:block/gingerbread_stairs')


def write_stairs_blockstate(name):
    """The same 40 variants vanilla uses for every stair block."""
    base = f'{NS}:block/{name}'
    facing_y = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
    variants = {}
    for facing in ('east', 'north', 'south', 'west'):
        for half in ('bottom', 'top'):
            for shape in ('inner_left', 'inner_right', 'outer_left', 'outer_right', 'straight'):
                model = base + ('_inner' if shape.startswith('inner') else '_outer' if shape.startswith('outer') else '')
                y = facing_y[facing]
                if shape != 'straight':
                    # Corner pieces are turned a quarter left for *_left; upside-down ones a quarter further.
                    y += (-90 if shape.endswith('left') else 0) + (90 if half == 'top' else 0)
                v = {'model': model}
                if half == 'top':
                    v['x'] = 180
                y %= 360
                if y:
                    v['y'] = y
                if y or half == 'top':
                    v['uvlock'] = True
                variants[f'facing={facing},half={half},shape={shape}'] = v
    blockstate(name, variants)


def fairy_lights_models():
    tex = f'{NS}:block/fairy_lights'
    block_model('fairy_lights', {
        'ambientocclusion': False,
        'textures': {'particle': tex, 'lights': tex},
        'elements': [{
            'from': [0, 0, 15.2], 'to': [16, 16, 15.2], 'shade': False,
            'faces': {'north': face('#lights', [0, 0, 16, 16]), 'south': face('#lights', [16, 0, 0, 16])},
        }],
    })
    blockstate('fairy_lights', {
        'facing=north': {'model': f'{NS}:block/fairy_lights'},
        'facing=east': {'model': f'{NS}:block/fairy_lights', 'y': 90},
        'facing=south': {'model': f'{NS}:block/fairy_lights', 'y': 180},
        'facing=west': {'model': f'{NS}:block/fairy_lights', 'y': 270},
    })
    item_model('fairy_lights')


def ornament_models(color):
    name = f'{color}_ornament'
    tex = {'particle': f'{NS}:block/{name}', 'ball': f'{NS}:block/{name}', 'cap': f'{NS}:block/ornament_cap'}
    block_model(name, {'textures': tex, 'elements': [
        box((5, 0, 5), (11, 6, 11), '#ball'),
        box((7, 6, 7), (9, 7, 9), '#cap'),
        box((7.5, 7, 7.5), (8.5, 8, 8.5), '#cap'),
    ]})
    block_model(name + '_hanging', {'textures': tex, 'elements': [
        box((5, 3, 5), (11, 9, 11), '#ball'),
        box((7, 9, 7), (9, 10, 9), '#cap'),
        box((7.5, 10, 7.5), (8.5, 16, 8.5), '#cap'),
    ]})
    blockstate(name, {
        'hanging=false': {'model': f'{NS}:block/{name}'},
        'hanging=true': {'model': f'{NS}:block/{name}_hanging'},
    })
    item_model(name)


# ============================================================================ data

def recipe(name, obj):
    write_json(os.path.join(DATA, NS, 'recipe', name + '.json'), obj)


def shaped(name, category, pattern, key, result, count=1):
    recipe(name, {'type': 'minecraft:crafting_shaped', 'category': category, 'key': key,
                  'pattern': pattern, 'result': {'count': count, 'id': result}})


def shapeless(name, category, ingredients, result, count=1):
    recipe(name, {'type': 'minecraft:crafting_shapeless', 'category': category,
                  'ingredients': ingredients, 'result': {'count': count, 'id': result}})


def recipes():
    shapeless('candy_cane', 'misc', ['minecraft:sugar', 'minecraft:sugar', 'minecraft:red_dye'], f'{NS}:candy_cane')
    shapeless('hot_cocoa', 'misc', ['minecraft:cocoa_beans', 'minecraft:milk_bucket', 'minecraft:bowl'], f'{NS}:hot_cocoa')
    shapeless('gingerbread_cookie', 'misc',
              ['minecraft:wheat', 'minecraft:wheat', 'minecraft:sugar', 'minecraft:honey_bottle'],
              f'{NS}:gingerbread_cookie', 4)

    for color in ORNAMENT_GLASS:
        dye = 'gold_nugget' if color == 'gold' else f'{color}_dye'
        if color != 'gold':
            shapeless(f'recolor/{color}_ornament', 'building',
                      [f'#{NS}:dyeable_ornaments', f'minecraft:{dye}'], f'{NS}:{color}_ornament')
        shaped(f'{color}_ornament', 'building', ['S', 'G', 'D'],
               {'S': 'minecraft:string', 'G': 'minecraft:glass', 'D': f'minecraft:{dye}'}, f'{NS}:{color}_ornament')
    shaped('gingerbread_block', 'building', ['CC', 'CC'], {'C': f'{NS}:gingerbread_cookie'}, f'{NS}:gingerbread_block')
    shaped('gingerbread_stairs', 'building', ['G  ', 'GG ', 'GGG'], {'G': f'{NS}:gingerbread_block'},
           f'{NS}:gingerbread_stairs', 4)
    shaped('gingerbread_slab', 'building', ['GGG'], {'G': f'{NS}:gingerbread_block'}, f'{NS}:gingerbread_slab', 6)

    shaped('fairy_lights', 'building', ['SSS', 'GGG', 'DDD'],
           {'S': 'minecraft:string', 'G': 'minecraft:glowstone_dust', 'D': '#c:dyes'}, f'{NS}:fairy_lights', 3)

    shaped('frost_sword', 'equipment', ['K', 'K', 'S'],
           {'K': f'{NS}:krampus_chain', 'S': 'minecraft:stick'}, f'{NS}:frost_sword')
    shaped('sleigh', 'misc', ['A A', 'PWP', 'PPP'],
           {'A': f'{NS}:antler', 'P': '#minecraft:planks', 'W': 'minecraft:red_wool'}, f'{NS}:sleigh')


def self_drop(name):
    return {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'bonus_rolls': 0,
        'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}],
        'condition': {'type': 'minecraft:survives_explosion'},
    }], 'random_sequence': f'{NS}:blocks/{name}'}


def slab_drop(name):
    return {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'bonus_rolls': 0,
        'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}', 'modifier': [
            {'type': 'minecraft:set_count', 'count': 2, 'condition': {
                'type': 'minecraft:match_block', 'blocks': f'{NS}:{name}', 'state': {'type': 'double'}}},
            {'type': 'minecraft:explosion_decay'},
        ]}],
    }], 'random_sequence': f'{NS}:blocks/{name}'}


def entity_loot(name, pools):
    write_json(os.path.join(DATA, NS, 'loot_table/entities', name + '.json'),
               {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{NS}:entities/{name}'})


def count_pool(item, lo, hi, looting=True):
    modifiers = [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    if looting:
        modifiers.append({'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                          'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    return {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': item, 'modifier': modifiers}]}


PRESENTS = [f'{c}_present' for c in WRAPPING]
BLOCKS = PRESENTS + ['gingerbread_block', 'gingerbread_stairs',
          'gingerbread_slab', 'fairy_lights'] + [f'{c}_ornament' for c in ORNAMENT_GLASS]


def loot():
    for b in BLOCKS:
        obj = slab_drop(b) if b.endswith('_slab') else self_drop(b)
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', b + '.json'), obj)
    entity_loot('elf', [count_pool(f'{NS}:candy_cane', 0, 2)])
    entity_loot('reindeer', [count_pool(f'{NS}:antler', 1, 2)])
    entity_loot('krampus', [count_pool(f'{NS}:krampus_chain', 2, 3), count_pool('minecraft:coal', 3, 6)])


def tag(registry, ns, path, values):
    write_json(os.path.join(DATA, ns, 'tags', registry, path + '.json'), {'replace': False, 'values': values})


def tags():
    tag('item', NS, 'repairs_frost_sword', [f'{NS}:krampus_chain'])
    tag('item', 'minecraft', 'swords', [f'{NS}:frost_sword'])
    tag('block', 'minecraft', 'mineable/axe',
        [f'{NS}:{b}' for b in [*PRESENTS, 'gingerbread_block', 'gingerbread_stairs', 'gingerbread_slab', 'christmas_tree']])
    tag('block', 'minecraft', 'mineable/pickaxe', [f'{NS}:{c}_ornament' for c in ORNAMENT_GLASS])
    tag('item', NS, 'dyeable_ornaments', [f'{NS}:{c}_ornament' for c in ORNAMENT_GLASS if c != 'gold'])
    tag('block', 'minecraft', 'stairs', [f'{NS}:gingerbread_stairs'])
    tag('item', 'minecraft', 'stairs', [f'{NS}:gingerbread_stairs'])
    tag('block', 'minecraft', 'slabs', [f'{NS}:gingerbread_slab'])
    tag('item', 'minecraft', 'slabs', [f'{NS}:gingerbread_slab'])
    # vanilla only lets a saddle go on entity types in this tag
    tag('entity_type', 'minecraft', 'can_equip_saddle', [f'{NS}:reindeer'])


def exploration_items():
    palette = {'g': 'e0a832', 'h': 'ffe78c', 'd': '794418', 'r': 'b63532'}
    sprites = {
        'sleigh_bell': [
            '.......rr.......',
            '......rrrr......',
            '.....rr..rr.....',
            '.......gg.......',
            '......ghgg......',
            '.....ghgggg.....',
            '.....ghgggg.....',
            '....ghgggggd....',
            '....ghgggggd....',
            '...ghgggggggd...',
            '..ghgggggggggd..',
            '..dddddddddddd..',
            '......gggd......',
            '.......dd.......',
        ],
        'festive_harness': [
            '..rr........rr..',
            '..rgr......rgr..',
            '..rrgr....rgrr..',
            '...rrgr..rgrr...',
            '....rrgrrgrr....',
            '.....rrggrr.....',
            '.....rghhgr.....',
            '.....rghhgr.....',
            '.....rrggrr.....',
            '....rrgrrgrr....',
            '...rrgr..rgrr...',
            '..rrgr....rgrr..',
            '..rgr......rgr..',
            '..rr........rr..',
        ],
        'christmas_parcel': [
            '................',
            '................',
            '....ggggggg.....',
            '...gghgggggd....',
            '..gghgrrggggd...',
            '..gggrrrggggd...',
            '..gggrrrggggd...',
            '..ddrrrrddddd...',
            '..gddrrrgggdd...',
            '..gddrrrghhdd...',
            '..gddrrrghhdd...',
            '..gddrrrgggdd...',
            '..ddddddddddd...',
        ],
        'lost_sack': [
            '................',
            '.....rrr.rr.....',
            '.....rrrrrr.....',
            '......rrrd......',
            '......gggd......',
            '.....gghggd.....',
            '.....rhrgrd.....',
            '....rhrrrrrd....',
            '...rrhrrrrrrd...',
            '...rhrrrrrrrd...',
            '..rrhrrrrrrrrd..',
            '..rhrrrrrrrrrd..',
            '..rrhrrrrrrrrd..',
            '...dddddddddd...',
        ],
    }
    for name, rows in sprites.items():
        item_sprite(['.' * 16, *rows, *(['.' * 16] * (15 - len(rows)))], palette).save(tex_path('item', name))
        item_model(name)


def lang():
    entries = {
        'itemGroup.christmas': 'Christmas',
        'item.xmasjolly26.sleigh_bell': 'Sleigh Bell',
        'item.xmasjolly26.festive_harness': 'Festive Harness',
        'item.xmasjolly26.christmas_parcel': 'Christmas Parcel',
        'item.xmasjolly26.lost_sack': 'Lost Sack',
        'exploration.xmasjolly26.sleigh_wreck_map': 'Map to Santa’s Lost Sack',
        'exploration.xmasjolly26.reindeer_rescue_map': 'Stranded Reindeer Map',
        'exploration.xmasjolly26.post_map': 'Christmas Post Route',
        'exploration.xmasjolly26.elf_help': 'Elf: Bring me a blank map for Santa’s lost sack, a compass for a reindeer rescue, or paper for a postal route!',
        'exploration.xmasjolly26.sleigh_wreck_hint': 'Elf: Follow the scattered presents to the wreck at %s, %s. Show this map at the sleigh’s barrel.',
        'exploration.xmasjolly26.reindeer_rescue_hint': 'Elf: Look for hoofprints and listen for jingling near %s, %s. Lead the reindeer to an elf and show the elf a carrot.',
        'exploration.xmasjolly26.no_landmark': 'Elf: I couldn’t find that landmark near here.',
        'exploration.xmasjolly26.sack_needs_map': 'Use the elf’s map to open Santa’s sack.',
        'exploration.xmasjolly26.sack_recovered': 'You recovered Santa’s sack! Return it to an elf.',
        'exploration.xmasjolly26.sack_returned': 'Elf: You found it! This Sleigh Bell is for your tamed reindeer.',
        'exploration.xmasjolly26.bring_reindeer': 'Elf: Lead the stranded reindeer close to me and show me a carrot.',
        'exploration.xmasjolly26.reindeer_returned': 'Elf: You brought the reindeer home! Try this Festive Harness on a reindeer you’ve tamed.',
        'exploration.xmasjolly26.no_post_office': 'Elf: There’s no other snowy village on my route from here.',
        'exploration.xmasjolly26.addressed_parcel': 'Christmas Parcel for %s, %s',
        'exploration.xmasjolly26.parcel_issued': 'Elf: Take this parcel to an elf or villager near %s, %s. The red X marks the village.',
        'exploration.xmasjolly26.parcel_wrong_village': 'This parcel is addressed to the snowy village near %s, %s.',
        'exploration.xmasjolly26.parcel_unaddressed': 'This parcel needs an address from a Christmas Post elf.',
        'exploration.xmasjolly26.parcel_next_stop': 'Parcel delivered! Take the next one to the village near %s, %s.',
        'exploration.xmasjolly26.parcel_last_stop': 'Parcel delivered! You’ve reached the end of this route.',
        'exploration.xmasjolly26.tree_needs_ornaments': 'The tree needs %s more ornament colors. Use each color on the bell.',
        'exploration.xmasjolly26.tree_socket_occupied': 'That branch’s ornament spot is occupied or missing.',
        'exploration.xmasjolly26.tree_clear_space': 'Make room for the gift under the tree and leave the lamp on top.',
        'exploration.xmasjolly26.tree_lit': 'You lit the village tree! There’s a present under the branches.',
        'exploration.xmasjolly26.tree_already_lit': 'The village tree is already lit.',
        'exploration.xmasjolly26.hideout_peaceful': 'Krampus won’t answer in Peaceful difficulty.',
        'exploration.xmasjolly26.hideout_blocked': 'Clear the middle of the hideout so Krampus can enter.',
        'exploration.xmasjolly26.hideout_active': 'Krampus has already answered this bell.',
        'exploration.xmasjolly26.hideout_challenged': 'Krampus heard the bell!',
        'exploration.xmasjolly26.stolen_present': 'Krampus’s Stolen Present',
        'exploration.xmasjolly26.course_reset': 'Sleigh run reset. Return to the first gate.',
        'exploration.xmasjolly26.course_gate': 'Gate %s of %s · Head %s',
        'exploration.xmasjolly26.course_driver_gate': 'Gate %s of %s',
        'exploration.xmasjolly26.course_finished': 'You finished the Frozen Lake Run! Hang your pennant at home.',
        'exploration.xmasjolly26.sleigh_pennant': 'Frozen Lake Run Pennant',
        'exploration.xmasjolly26.direction_north': 'north',
        'exploration.xmasjolly26.direction_east': 'east',
        'exploration.xmasjolly26.direction_south': 'south',
        'exploration.xmasjolly26.direction_west': 'west',
        'exploration.xmasjolly26.locked': 'Opens December %s · %s',
        'item.xmasjolly26.candy_cane': 'Candy Cane',
        'item.xmasjolly26.hot_cocoa': 'Hot Cocoa',
        'item.xmasjolly26.gingerbread_cookie': 'Gingerbread Cookie',
        'item.xmasjolly26.antler': 'Antler',
        'item.xmasjolly26.krampus_chain': 'Krampus Chain',
        'item.xmasjolly26.frost_sword': 'Frost Sword',
        'item.xmasjolly26.sleigh': 'Sleigh',
        'item.xmasjolly26.elf_spawn_egg': 'Elf Spawn Egg',
        'item.xmasjolly26.reindeer_spawn_egg': 'Reindeer Spawn Egg',
        'item.xmasjolly26.krampus_spawn_egg': 'Krampus Spawn Egg',
        **{f'block.{NS}.{name}': name.replace('_', ' ').title() for name in PRESENTS},
        'block.xmasjolly26.gingerbread_block': 'Gingerbread Block',
        'block.xmasjolly26.gingerbread_stairs': 'Gingerbread Stairs',
        'block.xmasjolly26.gingerbread_slab': 'Gingerbread Slab',
        'block.xmasjolly26.christmas_tree': 'Deluxe Christmas Tree',
        'block.xmasjolly26.fairy_lights': 'Fairy Lights',
        'tag.item.xmasjolly26.dyeable_ornaments': 'Dyeable Ornaments',
        **{f'block.{NS}.{c}_ornament': c.replace('_', ' ').title() + ' Ornament' for c in ORNAMENT_GLASS},
        'entity.xmasjolly26.elf': 'Elf',
        'entity.xmasjolly26.reindeer': 'Reindeer',
        'entity.xmasjolly26.krampus': 'Krampus',
        'boss.xmasjolly26.krampus.chain': 'Chain Snare · Dodge or block!',
        'boss.xmasjolly26.krampus.quake': 'Hoarfrost · Jump the wave!',
        'boss.xmasjolly26.krampus.charge': 'Horn Rush · Sidestep!',
        'boss.xmasjolly26.krampus.coal': 'Coal Rain · Leave the rings!',
        'boss.xmasjolly26.krampus.toll_out': 'Death Knell · Move OUT!',
        'boss.xmasjolly26.krampus.toll_in': 'Death Knell · Move IN!',
        'boss.xmasjolly26.krampus.ritual': 'Black Mass · Deal %s damage or flee!',
        'boss.xmasjolly26.krampus.stagger': 'Staggered · Strike!',
        'boss.xmasjolly26.krampus.fury': 'Winter’s Fury',
        'boss.xmasjolly26.krampus.midnight': 'Midnight',
        'subtitles.xmasjolly26.entity.krampus.chain': 'Krampus rattles his chains',
        'subtitles.xmasjolly26.entity.krampus.toll': 'Midnight bell tolls',
        'subtitles.xmasjolly26.entity.krampus.fall': 'Krampus falls',
        'entity.xmasjolly26.sleigh': 'Sleigh',
        'entity.xmasjolly26.sleigh.controls': '%s to glide · %s/%s to steer · %s to brake/reverse · %s to hop · %s to dismount',
        'subtitles.xmasjolly26.block.present.open': 'Present bursts open',
        'subtitles.xmasjolly26.entity.elf.jingle': 'Elf jingles',
        'subtitles.xmasjolly26.entity.santa.laugh': 'Santa laughs “Ho ho ho!”',
        'subtitles.xmasjolly26.entity.sleigh.hop': 'Sleigh bells jingle',
        'advancements.xmasjolly26.root.title': 'Christmas',
        'advancements.xmasjolly26.root.description': 'Get your hands on a festive item.',
        'advancements.xmasjolly26.holiday_sampler.title': 'Holiday Sampler',
        'advancements.xmasjolly26.holiday_sampler.description': 'Try a candy cane, a gingerbread cookie, and a cup of hot cocoa.',
        'advancements.xmasjolly26.home_sweet_home.title': 'Home Sweet Home',
        'advancements.xmasjolly26.home_sweet_home.description': 'Place a gingerbread block, stair, and slab.',
        'advancements.xmasjolly26.deck_the_halls.title': 'Deck the Halls',
        'advancements.xmasjolly26.deck_the_halls.description': 'Place red, green, blue and gold ornaments and a strand of fairy lights.',
        'advancements.xmasjolly26.no_peeking.title': 'No Peeking!',
        'advancements.xmasjolly26.no_peeking.description': 'Open a wrapped present.',
        'advancements.xmasjolly26.workshop_currency.title': 'Workshop Currency',
        'advancements.xmasjolly26.workshop_currency.description': 'Trade an emerald to an elf for a festive gift.',
        'advancements.xmasjolly26.reindeer_games.title': 'Reindeer Games',
        'advancements.xmasjolly26.reindeer_games.description': 'Tame a reindeer with a carrot or golden carrot.',
        'advancements.xmasjolly26.a_new_recruit.title': 'A New Recruit',
        'advancements.xmasjolly26.a_new_recruit.description': 'Breed two reindeer with golden carrots.',
        'advancements.xmasjolly26.hoofing_it.title': 'Hoofing It',
        'advancements.xmasjolly26.hoofing_it.description': 'Climb aboard a reindeer.',
        'advancements.xmasjolly26.sleigh_bells_ring.title': 'Sleigh Bells Ring',
        'advancements.xmasjolly26.sleigh_bells_ring.description': 'Hop in a sleigh.',
        'advancements.xmasjolly26.coal_for_krampus.title': 'Coal for Krampus',
        'advancements.xmasjolly26.coal_for_krampus.description': 'Defeat Krampus.',
        'advancements.xmasjolly26.forged_in_frost.title': 'Forged in Frost',
        'advancements.xmasjolly26.forged_in_frost.description': 'Craft a Frost Sword from Krampus chains.',
    }
    write_json(os.path.join(ASSETS, 'lang/en_us.json'), entries)


def sounds_json():
    write_json(os.path.join(ASSETS, 'sounds.json'), {
        'block.present.open': {'subtitle': 'subtitles.xmasjolly26.block.present.open',
                               'sounds': [f'{NS}:present_open']},
        'entity.elf.jingle': {'subtitle': 'subtitles.xmasjolly26.entity.elf.jingle',
                              'sounds': [f'{NS}:jingle']},
        'entity.santa.laugh': {'subtitle': 'subtitles.xmasjolly26.entity.santa.laugh',
                               'sounds': [f'{NS}:santa_laugh']},
        **{f'entity.krampus.{name}': {'subtitle': f'subtitles.xmasjolly26.entity.krampus.{name}',
                                     'sounds': [f'{NS}:krampus_{name}']}
           for name in ('chain', 'toll', 'fall')},
        'entity.sleigh.hop': {'subtitle': 'subtitles.xmasjolly26.entity.sleigh.hop',
                              'sounds': [f'{NS}:sleigh_hop']},
    })


# ============================================================================ main

def main():
    # item sprites
    candy_cane().save(tex_path('item', 'candy_cane'))
    hot_cocoa().save(tex_path('item', 'hot_cocoa'))
    gingerbread_cookie().save(tex_path('item', 'gingerbread_cookie'))
    antler().save(tex_path('item', 'antler'))
    krampus_chain().save(tex_path('item', 'krampus_chain'))
    frost_sword().save(tex_path('item', 'frost_sword'))
    sleigh_item().save(tex_path('item', 'sleigh'))
    eggs = {
        'elf': (('1e4039', 'a9dd94', '5c9b60', '327251'), ('e77a6f', 'fbb19a')),
        'reindeer': (('583830', 'efc689', 'b77a49', '8b523c'), ('f4ddaa', 'd9ad7c')),
        'krampus': (('322439', 'a38894', '675165', '4e3a51'), ('d4a55d', 'f7d385')),
    }
    for name, (shell, markings) in eggs.items():
        spawn_egg(shell, markings).save(tex_path('item', f'{name}_spawn_egg'))
    fairy_lights_item().save(tex_path('item', 'fairy_lights'))
    for name in ORNAMENT_GLASS:
        ornament_item(name).save(tex_path('item', f'{name}_ornament'))
        save_block(f'{name}_ornament', ornament_block(name))
    save_block('ornament_cap', ornament_cap())

    # block textures
    save_block('gingerbread_block', gingerbread_block())
    for i, color in enumerate(WRAPPING):
        for side in ('side', 'top', 'bottom'):
            save_block(f'present_{color}_{side}', present_texture(color, side, 90 + i))
        save_block(f'present_{color}_ribbon', ribbon_tex(color, 98 + i))
    save_block('fairy_lights', fairy_lights_block())

    # models, blockstates, item definitions
    for name in ('candy_cane', 'hot_cocoa', 'gingerbread_cookie', 'antler', 'krampus_chain', 'sleigh',
                 'elf_spawn_egg', 'reindeer_spawn_egg', 'krampus_spawn_egg'):
        item_model(name)
    exploration_items()
    item_model('frost_sword', parent='minecraft:item/handheld')
    for color in WRAPPING:
        present_model(color)
    gingerbread_models()
    fairy_lights_models()
    import tree
    tree.generate(ASSETS, DATA, NS, write_json)
    item_model('christmas_tree')
    for color in ORNAMENT_GLASS:
        ornament_models(color)

    recipes()
    loot()
    tags()
    lang()
    sounds_json()
    print('assets and data written')


if __name__ == '__main__':
    main()
