"""
Generates every texture, model, blockstate, item definition, recipe, loot table, tag and the
language file for the mod. All pixel art here is drawn from scratch by this script.

Run from anywhere:  python3 tools/gen_assets.py
"""
import json
import math
import os
import random

from PIL import Image

from pixel import Canvas, hexrgb, shade, jitter, outline

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/christmas')
DATA = os.path.join(RES, 'data')
NS = 'christmas'

OUTLINE = hexrgb('2a1a14')


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        json.dump(obj, fh, indent=2)
        fh.write('\n')


def tex_path(kind, name):
    p = os.path.join(ASSETS, 'textures', kind, name + '.png')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    return p


def from_ascii(rows, palette, seed=0, noise=0.04, do_outline=True):
    assert len(rows) == 16, len(rows)
    c = Canvas(16, 16, seed)
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != '.':
                col = palette[ch]
                c.set(x, y, jitter(col, c.rng, noise) if noise and col[3] == 255 else col)
    if do_outline:
        outline(c, OUTLINE)
    return c


# ============================================================================ item sprites

def candy_cane():
    rows = [
        "................",
        "......RRWW......",
        ".....WR..RW.....",
        "....RW....WR....",
        "....W......R....",
        "...........W....",
        "..........RW....",
        ".........RW.....",
        "........WR......",
        ".......WR.......",
        "......RW........",
        ".....RW.........",
        "....WR..........",
        "...WR...........",
        "...R............",
        "................",
    ]
    # Make the stripes diagonal by recolouring along the cane instead of using the letters directly.
    c = Canvas(16, 16, 1)
    red, white = hexrgb('d62828'), hexrgb('fbf6f0')
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                stripe = ((x + y) // 2) % 2 == 0
                col = red if stripe else white
                if ch == 'W' and stripe:
                    col = shade(red, 0.85)
                c.set(x, y, col)
    outline(c, OUTLINE)
    return c


def hot_cocoa():
    s = (235, 235, 240, 140)
    return from_ascii([
        "................",
        ".....s....s.....",
        "......s....s....",
        ".....s....s.....",
        "......s....s....",
        "................",
        "..LLLLLLLLLLLL..",
        ".LccmmcccccccCL.",
        ".LcmmmmcccccCCL.",
        ".BDDDDDDDDDDDDB.",
        "..BDDDDDDDDDDB..",
        "...BDDDDDDDDB...",
        "....BBBBBBBB....",
        "................",
        "................",
        "................",
    ], {'s': s, 'L': hexrgb('b98552'), 'c': hexrgb('6b3a1e'), 'C': hexrgb('552c16'),
        'm': hexrgb('fdf7ee'), 'D': hexrgb('94643a'), 'B': hexrgb('6e4626')}, seed=2)


def gingerbread_cookie():
    return from_ascii([
        "................",
        "......GGGG......",
        ".....GGGGGG.....",
        ".....GeGGeG.....",
        ".....GGGGGG.....",
        ".....GwwwwG.....",
        "..GGGGGGGGGGGG..",
        ".wGGGGGrrGGGGGw.",
        "..GGGGGGGGGGGG..",
        ".....GGrrGG.....",
        ".....GGGGGG.....",
        "....GGGGGGGG....",
        "....GGG..GGG....",
        "...GGG....GGG...",
        "...www....www...",
        "................",
    ], {'G': hexrgb('b5733a'), 'e': hexrgb('2b1a10'), 'w': hexrgb('fbf6f0'), 'r': hexrgb('d62828')}, seed=3)


def antler():
    return from_ascii([
        "................",
        "..A.......A.....",
        "..A...A...A.....",
        "..AA..A..AA.....",
        "...A..A..A......",
        "...AA.A.AA......",
        "....AAAAA...A...",
        "......AA...AA...",
        "......AAA.AA....",
        "......A.AAA.....",
        ".....AA..A......",
        ".....A..........",
        "....AA..........",
        "....BB..........",
        "...BBB..........",
        "................",
    ], {'A': hexrgb('dcc79c'), 'B': hexrgb('8a6a45')}, seed=4)


def krampus_chain():
    return from_ascii([
        "................",
        "..........LLL...",
        ".........L...L..",
        ".........L...L..",
        "........DDL.L...",
        ".......D..DL....",
        "......D...D.....",
        ".....LLDDD......",
        "....L..LL.......",
        "...L...L........",
        "..DDL.L.........",
        ".D..DL..........",
        ".D..D...........",
        "..DD............",
        "................",
        "................",
    ], {'L': hexrgb('a6a9ae'), 'D': hexrgb('5d6066')}, seed=5)


def frost_sword():
    return from_ascii([
        "................",
        ".............WI.",
        "............WII.",
        "...........WIB..",
        "..........WIB...",
        ".........WIB....",
        "........WIB.....",
        ".......WIB......",
        "..CC..WIB.......",
        "...CCWIB........",
        "....CCB.........",
        "....HCC.........",
        "...H..CC........",
        "..H.............",
        ".P..............",
        "................",
    ], {'W': hexrgb('eefaff'), 'I': hexrgb('9fdcf5'), 'B': hexrgb('4fa3d1'),
        'C': hexrgb('7d8188'), 'H': hexrgb('3b2a20'), 'P': hexrgb('9fdcf5')}, seed=6)


def sleigh_item():
    return from_ascii([
        "................",
        "................",
        "................",
        "..RR............",
        "..RRR...........",
        "..RRRR.....RR...",
        "...RRRRRRRRRR...",
        "...RRRRRRRRRRR..",
        "...RRRGGGRRRRR..",
        "....RRRRRRRRR...",
        ".....g....g.....",
        ".....g....g.....",
        "Y..YYYYYYYYYYY..",
        ".YYY............",
        "................",
        "................",
    ], {'R': hexrgb('c62828'), 'G': hexrgb('f2c230'), 'g': hexrgb('b08a2a'), 'Y': hexrgb('f2c230')}, seed=7)


def spawn_egg(base, spot, seed):
    rows = [
        "................",
        "................",
        "......BBBB......",
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "....BBSBBBBB....",
        "...BBBBBBSBBB...",
        "...BSBBBBBBBB...",
        "...BBBBBBBBBB...",
        "...BBBBSBBBBB...",
        "...BBBBBBBBSB...",
        "...BBSBBBBBBB...",
        "....BBBBBBBB....",
        ".....BBBBBB.....",
        "................",
        "................",
    ]
    c = from_ascii(rows, {'B': base, 'S': spot}, seed=seed)
    # A little highlight on the upper left so the egg looks round.
    for x, y in ((6, 3), (5, 4), (5, 5)):
        if c.get(x, y)[:3] != spot[:3]:
            c.set(x, y, shade(base, 1.25))
    return c


def fairy_lights_item():
    return from_ascii([
        "................",
        "................",
        "..........w.....",
        "......wwww.ww...",
        "...www.R....Y...",
        "..w....R....Y...",
        ".......w....w...",
        "....B..w....w...",
        "....B.w..G..w...",
        "....ww...G.ww...",
        ".....w...www....",
        "......www.......",
        "................",
        "................",
        "................",
        "................",
    ], {'w': hexrgb('2e5e2a'), 'R': hexrgb('ff5252'), 'Y': hexrgb('ffe066'),
        'B': hexrgb('64b5ff'), 'G': hexrgb('7dff8a')}, seed=8)


def ornament_item(color, seed):
    c = from_ascii([
        "................",
        ".......hh.......",
        "......h..h......",
        ".......hh.......",
        "......MMMM......",
        ".....OOOOOO.....",
        "....OOOOOOOO....",
        "...OOOOOOOOOO...",
        "...OOOOOOOOOO...",
        "...OOOOOOOOOO...",
        "...OOOOOOOOOO...",
        "....OOOOOOOO....",
        ".....OOOOOO.....",
        "......OOOO......",
        "................",
        "................",
    ], {'h': hexrgb('c9b26a'), 'M': hexrgb('d4af37'), 'O': color}, seed=seed, noise=0.0)
    # Shade the bauble so it reads as a sphere with a shine.
    cx, cy, r = 8.5, 9.5, 5.0
    for y in range(5, 14):
        for x in range(3, 13):
            p = c.get(x, y)
            if p[3] and p[:3] == color[:3]:
                d = math.hypot(x + 0.5 - cx + 1.2, y + 0.5 - cy + 1.2) / r
                c.set(x, y, shade(color, 1.35 - 0.55 * d))
    c.set(5, 7, hexrgb('ffffff'))
    c.set(6, 7, shade(hexrgb('ffffff'), 0.9))
    c.set(5, 8, shade(hexrgb('ffffff'), 0.9))
    return c


# ============================================================================ block textures

def gingerbread_block():
    c = Canvas(16, 16, 20)
    dough, dark, icing = hexrgb('a8652f'), hexrgb('86491f'), hexrgb('fbf6f0')
    for y in range(16):
        for x in range(16):
            col = dough
            if c.rng.random() < 0.12:
                col = dark  # baked speckles
            c.set(x, y, jitter(col, c.rng, 0.06))
    # Icing piped along the edges as a zigzag, with a dot in the middle of each side.
    for i in range(16):
        zig = 1 if i % 4 in (1, 2) else 0
        c.set(i, 1 + zig, icing)
        c.set(i, 14 - zig, icing)
        c.set(1 + zig, i, icing)
        c.set(14 - zig, i, icing)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        c.set(x, y, hexrgb('d62828'))  # a gumdrop in the centre
    c.set(7, 7, hexrgb('ff6b6b'))
    return c


PRESENTS = {
    'red': (hexrgb('c62828'), hexrgb('f2c230')),
    'green': (hexrgb('2e7d32'), hexrgb('d62828')),
    'blue': (hexrgb('1e5fb3'), hexrgb('f4f4f4')),
}


def present_side(paper, ribbon, seed):
    c = Canvas(16, 16, seed)
    for y in range(16):
        for x in range(16):
            col = paper
            if (x + y) % 6 == 0 and (x // 3 + y // 3) % 2 == 0:
                col = shade(paper, 1.25)  # little pattern on the wrapping paper
            if x in (7, 8):
                col = ribbon if x == 7 else shade(ribbon, 0.85)
            c.set(x, y, jitter(col, c.rng, 0.04))
    return c


def present_top(paper, ribbon, seed):
    c = present_side(paper, ribbon, seed)
    for x in range(16):
        c.set(x, 7, jitter(ribbon, c.rng, 0.04))
        c.set(x, 8, jitter(shade(ribbon, 0.85), c.rng, 0.04))
    return c


def present_bottom(paper, seed):
    c = Canvas(16, 16, seed)
    c.rect(0, 0, 16, 16, shade(paper, 0.8), noise=0.05)
    return c


def ribbon_tex(ribbon, seed):
    c = Canvas(16, 16, seed)
    for y in range(16):
        for x in range(16):
            c.set(x, y, jitter(shade(ribbon, 1.1 if (x + y) % 4 == 0 else 1.0), c.rng, 0.04))
    return c


def fairy_lights_block():
    c = Canvas(16, 16, 30)
    wire = hexrgb('2e5e2a')
    bulbs = [hexrgb('ff5252'), hexrgb('ffe066'), hexrgb('64b5ff'), hexrgb('7dff8a'), hexrgb('ff8ae2')]
    # Two strands that droop across the block, each with bulbs hanging off it.
    for strand, base in enumerate((3, 10)):
        pts = []
        for x in range(16):
            y = base + int(round(2.2 * math.sin(math.pi * x / 15)))
            c.set(x, y, wire)
            pts.append((x, y))
        for k, x in enumerate(range(1 + strand, 16, 4)):
            y = pts[x][1] + 1
            col = bulbs[(k + strand * 2) % len(bulbs)]
            c.set(x, y, col)
            c.set(x, y + 1, shade(col, 0.85))
            c.set(x, y, shade(col, 1.2))
    return c


def ornament_block(color, seed):
    """A radial gradient used on every face of the bauble's cube, so it looks shaded from any side."""
    c = Canvas(16, 16, seed)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 6.0, y - 6.0) / 10.0
            c.set(x, y, shade(color, 1.4 - 0.7 * min(d, 1.0)))
    c.set(5, 5, hexrgb('ffffff'))
    c.set(6, 5, shade(hexrgb('ffffff'), 0.9))
    return c


def ornament_cap():
    c = Canvas(16, 16, 40)
    for y in range(16):
        for x in range(16):
            c.set(x, y, jitter(shade(hexrgb('d4af37'), 1.15 if (x + y) % 3 == 0 else 0.95), c.rng, 0.05))
    return c


def icon():
    paper, ribbon = PRESENTS['red']
    c = Canvas(16, 16, 50)
    for y in range(6, 16):
        for x in range(2, 14):
            col = paper
            if x in (7, 8) or y in (9, 10):
                col = ribbon
            c.set(x, y, jitter(col, c.rng, 0.04))
    for x, y in ((4, 4), (5, 3), (6, 4), (5, 5), (11, 4), (10, 3), (9, 4), (10, 5), (7, 5), (8, 5)):
        c.set(x, y, ribbon)
    for x in range(2, 14):
        c.set(x, 6, shade(paper, 1.2))
    outline(c, OUTLINE)
    big = c.img.resize((128, 128), Image.NEAREST)
    big.save(os.path.join(ASSETS, 'icon.png'))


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

    for color, dye in (('red', 'red_dye'), ('green', 'green_dye'), ('blue', 'blue_dye'), ('gold', 'yellow_dye')):
        shaped(f'{color}_ornament', 'building', ['S', 'G', 'D'],
               {'S': 'minecraft:string', 'G': 'minecraft:glass', 'D': f'minecraft:{dye}'}, f'{NS}:{color}_ornament')
    for color, dye in (('red', 'red_dye'), ('green', 'green_dye'), ('blue', 'blue_dye')):
        shaped(f'{color}_present', 'building', ['PDP', 'DCD', 'PDP'],
               {'P': 'minecraft:paper', 'D': f'minecraft:{dye}', 'C': 'minecraft:chest'}, f'{NS}:{color}_present')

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
        'conditions': [{'condition': 'minecraft:survives_explosion'}],
    }], 'random_sequence': f'{NS}:blocks/{name}'}


def slab_drop(name):
    return {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'bonus_rolls': 0,
        'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}', 'functions': [
            {'function': 'minecraft:set_count', 'add': False, 'count': 2, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': f'{NS}:{name}',
                'properties': {'type': 'double'}}]},
            {'function': 'minecraft:explosion_decay'},
        ]}],
    }], 'random_sequence': f'{NS}:blocks/{name}'}


def entity_loot(name, pools):
    write_json(os.path.join(DATA, NS, 'loot_table/entities', name + '.json'),
               {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{NS}:entities/{name}'})


def count_pool(item, lo, hi, looting=True):
    functions = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    if looting:
        functions.append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                          'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    return {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': functions}]}


BLOCKS = ['red_present', 'green_present', 'blue_present', 'gingerbread_block', 'gingerbread_stairs',
          'gingerbread_slab', 'fairy_lights', 'red_ornament', 'green_ornament', 'blue_ornament', 'gold_ornament']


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
        [f'{NS}:{b}' for b in ('red_present', 'green_present', 'blue_present', 'gingerbread_block',
                                'gingerbread_stairs', 'gingerbread_slab')])
    tag('block', 'minecraft', 'mineable/pickaxe', [f'{NS}:{c}_ornament' for c in ('red', 'green', 'blue', 'gold')])
    tag('block', 'minecraft', 'stairs', [f'{NS}:gingerbread_stairs'])
    tag('item', 'minecraft', 'stairs', [f'{NS}:gingerbread_stairs'])
    tag('block', 'minecraft', 'slabs', [f'{NS}:gingerbread_slab'])
    tag('item', 'minecraft', 'slabs', [f'{NS}:gingerbread_slab'])
    # vanilla only lets a saddle go on entity types in this tag
    tag('entity_type', 'minecraft', 'can_equip_saddle', [f'{NS}:reindeer'])



def exploration_items():
    palette = {'g': hexrgb('e0a832'), 'h': hexrgb('ffe78c'), 'd': hexrgb('794418'), 'r': hexrgb('b63532')}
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
    for seed, (name, rows) in enumerate(sprites.items(), 125):
        from_ascii(['.' * 16, *rows, *(['.' * 16] * (15 - len(rows)))], palette, seed).save(tex_path('item', name))
        item_model(name)


def lang():
    entries = {
        'itemGroup.christmas': 'Christmas',
        'item.christmas.sleigh_bell': 'Sleigh Bell',
        'item.christmas.festive_harness': 'Festive Harness',
        'item.christmas.christmas_parcel': 'Christmas Parcel',
        'item.christmas.lost_sack': 'Lost Sack',
        'item.christmas.candy_cane': 'Candy Cane',
        'item.christmas.hot_cocoa': 'Hot Cocoa',
        'item.christmas.gingerbread_cookie': 'Gingerbread Cookie',
        'item.christmas.antler': 'Antler',
        'item.christmas.krampus_chain': 'Krampus Chain',
        'item.christmas.frost_sword': 'Frost Sword',
        'item.christmas.sleigh': 'Sleigh',
        'item.christmas.elf_spawn_egg': 'Elf Spawn Egg',
        'item.christmas.reindeer_spawn_egg': 'Reindeer Spawn Egg',
        'item.christmas.krampus_spawn_egg': 'Krampus Spawn Egg',
        'block.christmas.red_present': 'Red Present',
        'block.christmas.green_present': 'Green Present',
        'block.christmas.blue_present': 'Blue Present',
        'block.christmas.gingerbread_block': 'Gingerbread Block',
        'block.christmas.gingerbread_stairs': 'Gingerbread Stairs',
        'block.christmas.gingerbread_slab': 'Gingerbread Slab',
        'block.christmas.fairy_lights': 'Fairy Lights',
        'block.christmas.red_ornament': 'Red Ornament',
        'block.christmas.green_ornament': 'Green Ornament',
        'block.christmas.blue_ornament': 'Blue Ornament',
        'block.christmas.gold_ornament': 'Gold Ornament',
        'entity.christmas.elf': 'Elf',
        'entity.christmas.reindeer': 'Reindeer',
        'entity.christmas.krampus': 'Krampus',
        'entity.christmas.sleigh': 'Sleigh',
        'subtitles.christmas.block.present.open': 'Present bursts open',
        'subtitles.christmas.entity.elf.jingle': 'Bells jingle',
        'exploration.christmas.sleigh_wreck_map': 'Map to Santa’s Lost Sack',
        'exploration.christmas.reindeer_rescue_map': 'Stranded Reindeer Map',
        'exploration.christmas.post_map': 'Christmas Post Route',
        'exploration.christmas.elf_help': 'Elf: Bring me a blank map for Santa’s lost sack, a compass for a reindeer rescue, or paper for a postal route!',
        'exploration.christmas.sleigh_wreck_hint': 'Elf: Follow the scattered presents to the wreck at %s, %s. Show this map at the sleigh’s barrel.',
        'exploration.christmas.reindeer_rescue_hint': 'Elf: Look for hoofprints and listen for jingling near %s, %s. Lead the reindeer to an elf and show the elf a carrot.',
        'exploration.christmas.no_landmark': 'Elf: I couldn’t find that landmark near here.',
        'exploration.christmas.sack_needs_map': 'Use the elf’s map to open Santa’s sack.',
        'exploration.christmas.sack_recovered': 'You recovered Santa’s sack! Return it to an elf.',
        'exploration.christmas.sack_returned': 'Elf: You found it! This Sleigh Bell is for your tamed reindeer.',
        'exploration.christmas.bring_reindeer': 'Elf: Lead the stranded reindeer close to me and show me a carrot.',
        'exploration.christmas.reindeer_returned': 'Elf: You brought the reindeer home! Try this Festive Harness on a reindeer you’ve tamed.',
        'exploration.christmas.no_post_office': 'Elf: There’s no other snowy village on my route from here.',
        'exploration.christmas.addressed_parcel': 'Christmas Parcel for %s, %s',
        'exploration.christmas.parcel_issued': 'Elf: Take this parcel to an elf or villager near %s, %s. The red X marks the village.',
        'exploration.christmas.parcel_wrong_village': 'This parcel is addressed to the snowy village near %s, %s.',
        'exploration.christmas.parcel_unaddressed': 'This parcel needs an address from a Christmas Post elf.',
        'exploration.christmas.parcel_next_stop': 'Parcel delivered! Take the next one to the village near %s, %s.',
        'exploration.christmas.parcel_last_stop': 'Parcel delivered! You’ve reached the end of this route.',
        'exploration.christmas.tree_needs_ornaments': 'The tree needs %s more ornament colors. Use each color on the bell.',
        'exploration.christmas.tree_socket_occupied': 'That branch’s ornament spot is occupied or missing.',
        'exploration.christmas.tree_clear_space': 'Make room for the gift under the tree and leave the lamp on top.',
        'exploration.christmas.tree_lit': 'You lit the village tree! There’s a present under the branches.',
        'exploration.christmas.tree_already_lit': 'The village tree is already lit.',
        'exploration.christmas.hideout_peaceful': 'Krampus won’t answer in Peaceful difficulty.',
        'exploration.christmas.hideout_blocked': 'Clear the middle of the hideout so Krampus can enter.',
        'exploration.christmas.hideout_active': 'Krampus has already answered this bell.',
        'exploration.christmas.hideout_challenged': 'Krampus heard the bell!',
        'exploration.christmas.stolen_present': 'Krampus’s Stolen Present',
        'exploration.christmas.course_reset': 'Sleigh run reset. Return to the first gate.',
        'exploration.christmas.course_gate': 'Gate %s of %s · Head %s',
        'exploration.christmas.course_driver_gate': 'Gate %s of %s',
        'exploration.christmas.course_finished': 'You finished the Frozen Lake Run! Hang your pennant at home.',
        'exploration.christmas.sleigh_pennant': 'Frozen Lake Run Pennant',
        'exploration.christmas.direction_north': 'north',
        'exploration.christmas.direction_east': 'east',
        'exploration.christmas.direction_south': 'south',
        'exploration.christmas.direction_west': 'west',
        'advancements.christmas.root.title': 'Christmas',
        'advancements.christmas.root.description': 'Get your hands on a festive item.',
        'advancements.christmas.holiday_sampler.title': 'Holiday Sampler',
        'advancements.christmas.holiday_sampler.description': 'Try a candy cane, a gingerbread cookie, and a cup of hot cocoa.',
        'advancements.christmas.home_sweet_home.title': 'Home Sweet Home',
        'advancements.christmas.home_sweet_home.description': 'Place a gingerbread block, stair, and slab.',
        'advancements.christmas.deck_the_halls.title': 'Deck the Halls',
        'advancements.christmas.deck_the_halls.description': 'Place all four colors of ornaments and a strand of fairy lights.',
        'advancements.christmas.no_peeking.title': 'No Peeking!',
        'advancements.christmas.no_peeking.description': 'Open a wrapped present.',
        'advancements.christmas.workshop_currency.title': 'Workshop Currency',
        'advancements.christmas.workshop_currency.description': 'Trade an emerald to an elf for a festive gift.',
        'advancements.christmas.reindeer_games.title': 'Reindeer Games',
        'advancements.christmas.reindeer_games.description': 'Tame a reindeer with a carrot or golden carrot.',
        'advancements.christmas.a_new_recruit.title': 'A New Recruit',
        'advancements.christmas.a_new_recruit.description': 'Breed two reindeer with golden carrots.',
        'advancements.christmas.hoofing_it.title': 'Hoofing It',
        'advancements.christmas.hoofing_it.description': 'Climb aboard a reindeer.',
        'advancements.christmas.sleigh_bells_ring.title': 'Sleigh Bells Ring',
        'advancements.christmas.sleigh_bells_ring.description': 'Hop in a sleigh.',
        'advancements.christmas.coal_for_krampus.title': 'Coal for Krampus',
        'advancements.christmas.coal_for_krampus.description': 'Defeat Krampus.',
        'advancements.christmas.forged_in_frost.title': 'Forged in Frost',
        'advancements.christmas.forged_in_frost.description': 'Craft a Frost Sword from Krampus chains.',
    }
    write_json(os.path.join(ASSETS, 'lang/en_us.json'), entries)


def sounds_json():
    write_json(os.path.join(ASSETS, 'sounds.json'), {
        'block.present.open': {'subtitle': 'subtitles.christmas.block.present.open',
                               'sounds': [f'{NS}:present_open']},
        'entity.elf.jingle': {'subtitle': 'subtitles.christmas.entity.elf.jingle',
                              'sounds': [f'{NS}:jingle']},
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
    spawn_egg(hexrgb('2f8f3a'), hexrgb('d32f2f'), 60).save(tex_path('item', 'elf_spawn_egg'))
    spawn_egg(hexrgb('8a5a32'), hexrgb('d8c39a'), 61).save(tex_path('item', 'reindeer_spawn_egg'))
    spawn_egg(hexrgb('3a2a22'), hexrgb('ffd54a'), 62).save(tex_path('item', 'krampus_spawn_egg'))
    fairy_lights_item().save(tex_path('item', 'fairy_lights'))
    ornament_colors = {'red': hexrgb('d32f2f'), 'green': hexrgb('2e9d3a'), 'blue': hexrgb('1e6fd9'), 'gold': hexrgb('e8b923')}
    for i, (name, col) in enumerate(ornament_colors.items()):
        ornament_item(col, 70 + i).save(tex_path('item', f'{name}_ornament'))
        ornament_block(col, 80 + i).save(tex_path('block', f'{name}_ornament'))
    ornament_cap().save(tex_path('block', 'ornament_cap'))

    # block textures
    gingerbread_block().save(tex_path('block', 'gingerbread_block'))
    for i, (color, (paper, ribbon)) in enumerate(PRESENTS.items()):
        present_side(paper, ribbon, 90 + i).save(tex_path('block', f'present_{color}_side'))
        present_top(paper, ribbon, 90 + i).save(tex_path('block', f'present_{color}_top'))
        present_bottom(paper, 95 + i).save(tex_path('block', f'present_{color}_bottom'))
        ribbon_tex(ribbon, 98 + i).save(tex_path('block', f'present_{color}_ribbon'))
    fairy_lights_block().save(tex_path('block', 'fairy_lights'))
    icon()

    # models, blockstates, item definitions
    for name in ('candy_cane', 'hot_cocoa', 'gingerbread_cookie', 'antler', 'krampus_chain', 'sleigh',
                 'elf_spawn_egg', 'reindeer_spawn_egg', 'krampus_spawn_egg'):
        item_model(name)
    exploration_items()
    item_model('frost_sword', parent='minecraft:item/handheld')
    for color in PRESENTS:
        present_model(color)
    gingerbread_models()
    fairy_lights_models()
    for color in ornament_colors:
        ornament_models(color)

    recipes()
    loot()
    tags()
    lang()
    sounds_json()
    print('assets and data written')


if __name__ == '__main__':
    main()
