"""Paint Advent mob atlases on the exact UV layouts shared with the base mobs."""
from copy import deepcopy
from functools import partial

from gen_entities import elf_parts, krampus_parts, reindeer_parts, deer_nose, deer_neck, deer_body, GOLD, COLLAR, pack, render_texture, solid, fur
from nutcracker import write_sentinel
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


def bell_collar(face, i, j, w, h, rng):
    base = deer_neck(face, i, j, w, h, rng)
    if face == 'front' and h - 4 <= j <= h - 1 and (j == h - 2 or i in (1, 2)):
        return jitter(GOLD, rng, 0.08)
    return base


def festive_straps(face, i, j, w, h, rng):
    base = deer_body(face, i, j, w, h, rng)
    if face == 'up' and (j in (3, 4, 12, 13) or i in (4, 5)):
        return jitter(COLLAR, rng, 0.08)
    if face in ('left', 'right') and i in (3, 4, 5, 12, 13, 14) and j < h - 2:
        return jitter(GOLD if j in (1, 2) or i in (3, 14) else COLLAR, rng, 0.08)
    return base


def accessories(path, name, parts):
    for index, paint, variant in [(1, bell_collar, 'bell'), (0, festive_straps, 'harness')]:
        accessory = deepcopy(parts)
        accessory[index].cubes[0].paint = paint
        render_texture(accessory, 128, 64, 22).save(path / f'{name}_{variant}.png')


def write_mobs(path):
    write_sentinel(path)
    for name, source, size, seed, painter in [
        ('gingerbread_golem', elf_parts, (64, 64), 11, gingerbread),
        ('krampus_rex', krampus_parts, (128, 128), 33, krampus_rex),
        ('reindeer', reindeer_parts, (128, 64), 22, None),
        ('reindeer_plain', reindeer_parts, (128, 64), 22, plain_reindeer),
    ]:
        parts = deepcopy(source)
        if painter:
            painter(parts)
        pack(parts, *size)
        if source is reindeer_parts:
            accessories(path, name, parts)
        render_texture(parts, *size, seed).save(path / f'{name}.png')
