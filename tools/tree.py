"""Generate a stepped spruce with square foliage, a centered topper and a 16px icon."""
from pathlib import Path
from random import Random

from PIL import Image


def sprite(rows, palette):
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        assert len(row) == 16
        for x, key in enumerate(row):
            if key != '.':
                image.putpixel((x, y), tuple(bytes.fromhex(palette[key])))
    return image


def generate(assets, data, ns, write):
    assets, data = Path(assets), Path(data) / ns
    tree = f'{ns}:christmas_tree'
    colors = ['red', 'green', 'blue', 'gold']
    sides = ['north', 'east', 'south', 'west']
    rng = Random(26)
    greens = ['122e24', '193e2c', '235037', '2d603e', '387248', '4a8152']
    palette = dict(zip('012345', greens))
    palette.update(w='fffbd2', g='ffcf39', o='d78316', r='ef4436', b='79dcff', t='75492b', d='432b21')
    icon = sprite([
        '.......gg.......',
        '.....ggwwgg.....',
        '......goog......',
        '......g33g......',
        '......5442......',
        '.....54g331.....',
        '....45233100....',
        '.....354421.....',
        '....54r33b21....',
        '...4332211100...',
        '....45443221....',
        '...54g4332r21...',
        '..54332b322111..',
        '.32111121000000.',
        '.......td.......',
        '.......td.......',
    ], palette)
    icon.save(assets / 'textures/item/christmas_tree.png')

    # Short, irregular clusters of needles at the same pixel scale as vanilla leaves.
    leaves = Image.new('RGB', (16, 16))
    for y in range(16):
        for x in range(16):
            value = rng.choice([0, 1, 1, 2, 2, 3])
            leaves.putpixel((x, y), tuple(bytes.fromhex(greens[value])))
    for _ in range(40):
        x, y = rng.randrange(16), rng.randrange(16)
        for dx, dy, light in [(0, 0, 5), (1, 0, 4), (0, 1, 3), (-1, 1, 2)]:
            leaves.putpixel(((x+dx)%16, (y+dy)%16), tuple(bytes.fromhex(greens[light-rng.randrange(2)])))
    leaves.save(assets / 'textures/block/tree_needles.png')
    frames = Image.new('RGB', (16, 64))
    for frame in range(4):
        tile = leaves.copy()
        for i, (x, y) in enumerate([(1, 5), (5, 6), (10, 6), (14, 5), (3, 9), (8, 8), (12, 9)]):
            tile.putpixel((x, y), (255, 248, 177) if i % 4 != frame else (230, 146, 45))
        frames.paste(tile, (0, 16 * frame))
    path = assets / 'textures/block/tree_lights.png'
    frames.save(path)
    write(str(path) + '.mcmeta', {'animation': {'frametime': 8}})

    def layer(width, bottom, top, texture):
        lo = (16-width)/2
        hi = 16-lo
        faces = {}
        for side in sides + ['up', 'down']:
            horizontal = side in ('up', 'down')
            material = 'needles' if horizontal and texture == 'lights' else texture
            v = 4 if texture == 'lights' else 16-top
            uv = [lo, lo, hi, hi] if horizontal else [lo, v, hi, v+top-bottom]
            faces[side] = {'texture': '#' + material, 'uv': uv}
        return {'from': [lo, bottom, lo], 'to': [hi, top, hi], 'faces': faces}

    tiers = [
        [layer(4, 0, 4, 'wood'), layer(16, 4, 10, 'lights'),
         layer(14, 10, 14, 'needles'), layer(12, 14, 16, 'needles')],
        [layer(14, 0, 5, 'lights'), layer(12, 5, 10, 'needles'),
         layer(10, 10, 13, 'lights'), layer(8, 13, 16, 'needles')],
        [layer(10, 0, 4, 'lights'), layer(8, 4, 7, 'needles'), layer(4, 7, 8, 'needles'), layer(1, 8, 10, 'wood')],
    ]
    textures = {'particle': f'{ns}:block/tree_needles', 'needles': f'{ns}:block/tree_needles',
                'lights': f'{ns}:block/tree_lights', 'wood': 'minecraft:block/spruce_log'}
    variants = {}
    for tier, elements in enumerate(tiers):
        name = f'christmas_tree_{tier}'
        write(assets / f'models/block/{name}.json', {'textures': textures, 'elements': elements})
        variants[f'tier={tier}'] = {'model': f'{ns}:block/{name}'}
    write(assets / 'blockstates/christmas_tree.json', {'variants': variants})

    write(data / 'recipe/christmas_tree.json', {'type': 'minecraft:crafting_shaped', 'category': 'building',
          'pattern': [' T ', 'LFL', 'LWL'], 'key': {'T': f'{ns}:star_tree_topper', 'F': f'{ns}:fairy_lights',
          'L': 'minecraft:spruce_leaves', 'W': 'minecraft:spruce_log'}, 'result': {'id': tree, 'count': 1}})

    def drop(item, state):
        return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item}],
                'condition': {'type': 'minecraft:match_block', 'blocks': tree, 'state': state}}

    pools = [drop(tree, {'tier': '0'})]
    for side in sides:
        pools.extend(drop(f'{ns}:{color}_ornament', {side: str(i)}) for i, color in enumerate(colors, 1))
    write(data / 'loot_table/blocks/christmas_tree.json', {'type': 'minecraft:block', 'pools': pools})
