"""Paint Advent mob atlases on the exact UV layouts shared with the base mobs."""
from copy import deepcopy
from functools import partial

from gen_entities import elf_parts, krampus_parts, reindeer_parts, deer_nose, pack, render_texture, solid, fur
from pixel import hexrgb, jitter


def painted(rows, palette, other):
    colors = {key: hexrgb(value) for key, value in palette.items()}

    def face(name, x, y, w, h, rng):
        if name == 'front':
            color = colors.get(rows[y][x])
            if color:
                return color
        return other(name, x, y, w, h, rng)

    return face


def santa(parts):
    red, burgundy = hexrgb('c33c44'), hexrgb('842c39')
    cream, shade_fur = hexrgb('fff3df'), hexrgb('c8b8ac')
    gold, boot = hexrgb('edbb62'), hexrgb('382a36')
    skin = hexrgb('db9980')

    def fleece(face, x, y, w, h, rng):
        return jitter(cream if y == 0 or (x + y) % 3 == 0 else shade_fur, rng, .03)

    def velvet(face, x, y, w, h, rng):
        return jitter(red if x < w - 1 and face not in ('down', 'back') else burgundy, rng, .04)

    def jacket(face, x, y, w, h, rng):
        if y in (0, h - 1) or face in ('up', 'down'):
            return fleece(face, x, y, w, h, rng)
        if y == 4:
            return gold if face == 'front' and x in (2, 3) else boot
        if face == 'front' and x in (2, 3):
            return cream if x == 2 else shade_fur
        return velvet(face, x, y, w, h, rng)

    def sleeve(face, x, y, w, h, rng):
        if y == h - 1 or face == 'down':
            return boot
        if y == h - 2:
            return fleece(face, x, y, w, h, rng)
        return velvet(face, x, y, w, h, rng)

    def trousers(face, x, y, w, h, rng):
        return boot if y >= 3 or face == 'down' else velvet(face, x, y, w, h, rng)

    def hair(face, x, y, w, h, rng):
        if y in (1, 2) and face in ('left', 'right') and x in (0, w - 1):
            return skin
        return fleece(face, x, y, w, h, rng)

    head = parts[1]
    head.cubes[0].paint = painted(
        ('ffffff', 'bssssb', '.e..e.', 'frnnrf', 'ffmmff', 'bffffb'),
        dict(f='fff3df', b='c8b8ac', s='e7ac88', e='3c2933', r='e48a83', n='ca776b', m='926b68'), hair)
    head.cubes[1].paint = head.cubes[2].paint = solid(skin)
    head.cubes[3].paint = fleece
    head.cubes[4].paint = head.children[0].cubes[0].paint = velvet
    head.children[0].cubes[1].paint = fleece
    parts[0].cubes[0].paint = jacket
    for part in parts[2:4]:
        part.cubes[0].paint = sleeve
    for part in parts[4:6]:
        part.cubes[0].paint = trousers


def nutcracker(parts):
    navy, blue = hexrgb('27334a'), hexrgb('435879')
    brass, gold = hexrgb('b27532'), hexrgb('f2c66d')
    red, maroon = hexrgb('c84247'), hexrgb('87283c')

    def lacquer(face, x, y, w, h, rng):
        return red if x < w - 1 and face not in ('back', 'down') else maroon

    def hat(face, x, y, w, h, rng):
        if face == 'front' and x in (w // 2,) and y == h - 1:
            return gold
        return blue if face == 'up' or x == 0 else navy

    def coat(face, x, y, w, h, rng):
        if face in ('up', 'down') or y == h - 1:
            return navy
        if face == 'front' and x in (1, 2, 3, 4) and y in (1, 3):
            return gold if x in (1, 4) else brass
        return lacquer(face, x, y, w, h, rng)

    def arm(face, x, y, w, h, rng):
        if face == 'up' or y in (0, h - 2):
            return gold if x == 0 else brass
        if face == 'down' or y == h - 1:
            return hexrgb('c38a59')
        return lacquer(face, x, y, w, h, rng)

    def leg(face, x, y, w, h, rng):
        return navy if y >= 2 or face == 'down' else blue

    head = parts[1]
    head.cubes[0].paint = painted(('ssssss', 'sesses', 'mmsnmm', 'sbttbs', 'sbttbs', 'sbbbbs'),
        dict(s='d9a76f', e='263247', m='534050', n='ae694d', b='522b36', t='fff0cf'), solid(hexrgb('a67554')))
    head.cubes[1].paint = head.cubes[2].paint = solid(hexrgb('b87e58'))
    head.cubes[3].paint = solid(brass)
    head.cubes[4].paint = head.children[0].cubes[0].paint = hat
    head.children[0].cubes[1].paint = solid(gold)
    parts[0].cubes[0].paint = coat
    for part in parts[2:4]:
        part.cubes[0].paint = arm
    for part in parts[4:6]:
        part.cubes[0].paint = leg


def gingerbread(parts):
    baked, dark = hexrgb('b97243'), hexrgb('7d4937')
    icing, sugar = hexrgb('fff0d3'), hexrgb('d6b395')

    def dough(face, x, y, w, h, rng):
        if y == h - 1 or face in ('back', 'down'):
            return jitter(dark, rng, .07)
        return jitter(baked, rng, .10)

    def iced_limbs(face, x, y, w, h, rng):
        if y == h - 2 and face not in ('up', 'down'):
            return icing if x == 0 else sugar
        return dough(face, x, y, w, h, rng)

    head = parts[1]
    head.cubes[0].paint = painted(('f.ff.f', '......', '.e..e.', '......', '.f..f.', '..ff..'),
        dict(f='fff0d3', e='44313d'), dough)
    head.cubes[1].paint = head.cubes[2].paint = dough
    head.cubes[3].paint = solid(sugar)
    head.cubes[4].paint = dough
    head.children[0].cubes[0].paint = solid(hexrgb('a8424c'))
    head.children[0].cubes[1].paint = solid(icing)
    parts[0].cubes[0].paint = painted(('......', '..mm..', '......', '..rr..', '......', 'f.ff.f'),
        dict(f='fff0d3', m='9cdb9c', r='dd575c'), dough)
    for part in parts[2:6]:
        part.cubes[0].paint = iced_limbs


def krampus_rex(parts):
    brass, gold = hexrgb('a67143'), hexrgb('ecc075')
    dark = hexrgb('382c48')
    violet_fur = fur(hexrgb('51405e'), .04, .13)
    body, head = parts[:2]

    def horns(old):
        def paint(face, x, y, w, h, rng):
            if y == h - 2:
                return jitter(brass, rng, .06)
            if y == h - 1:
                return jitter(gold, rng, .05)
            return old(face, x, y, w, h, rng)
        return paint

    def chest(face, x, y, w, h, rng):
        if face in ('front', 'back'):
            link = y * (w - 2) // (h - 1)
            if face == 'back':
                link = w - 2 - link
            if x - link in (0, 1, 2):
                return [gold, brass, dark][y % 3]
        return violet_fur(face, x, y, w, h, rng)

    body.cubes[0].paint = chest
    body.cubes[1].paint = body.cubes[6].paint = body.cubes[7].paint = violet_fur
    body.cubes[2].paint = solid(hexrgb('743b59'))
    body.cubes[3].paint = solid(brass)
    body.cubes[4].paint = solid(gold)
    head.cubes[0].paint = painted(
        ('...gag...', '..ga.ag..', '.sppSpps.', '.sEeSeEs.', '..ssSss..', '..ssnss..', '...nnn...', '.........'),
        dict(g='f1c375', a='a66f4b', s='755770', S='a17d92', p='322438', E='fbe69a', e='da7953', n='443247'),
        violet_fur)
    for horn in head.children[:2]:
        for part in horn.walk():
            for cube in part.cubes:
                cube.paint = horns(cube.paint)
    for part in parts[2:4]:
        part.cubes[0].paint = violet_fur
        part.cubes[2].paint = solid(brass)


def plain_reindeer(parts):
    parts[2].cubes[2].paint = partial(deer_nose, rudolph=False)


def write_mobs(path):
    for name, source, size, seed, painter in [
        ('santa', elf_parts, (64, 64), 11, santa),
        ('nutcracker_sentinel', elf_parts, (64, 64), 11, nutcracker),
        ('gingerbread_golem', elf_parts, (64, 64), 11, gingerbread),
        ('krampus_rex', krampus_parts, (128, 128), 33, krampus_rex),
        ('reindeer', reindeer_parts, (128, 64), 22, None),
        ('reindeer_plain', reindeer_parts, (128, 64), 22, plain_reindeer),
    ]:
        parts = deepcopy(source)
        if painter:
            painter(parts)
        pack(parts, *size)
        render_texture(parts, *size, seed).save(path / f'{name}.png')
