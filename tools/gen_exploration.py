"""Generate the holiday landmark templates and their datapack entries."""
from gzip import compress
from pathlib import Path
from struct import pack
import json
import zipfile

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / 'src/main/resources/data/xmasjolly26'


def write_json(path, value):
    path = DATA / (path + '.json')
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n')


def nbt(value):
    if isinstance(value, int):
        return 3, pack('>i', value)
    if isinstance(value, float):
        return 6, pack('>d', value)
    if isinstance(value, str):
        encoded = value.encode()
        return 8, pack('>H', len(encoded)) + encoded
    if isinstance(value, list):
        elements = [nbt(item) for item in value]
        kind = elements[0][0] if elements else 0
        assert all(other == kind for other, _ in elements)
        return 9, pack('>Bi', kind, len(elements)) + b''.join(data for _, data in elements)
    if isinstance(value, dict):
        tags = []
        for key, item in value.items():
            kind, data = nbt(item)
            tags.append(bytes([kind]) + nbt(key)[1] + data)
        return 10, b''.join(tags) + b'\0'
    raise TypeError(value)


def block(name, **properties):
    return {'id': name if ':' in name else 'minecraft:' + name, **(
        {'properties': properties} if properties else {})}


class Template:
    def __init__(self, width, height, depth):
        self.size = [width, height, depth]
        self.blocks = {}
        self.entities = []

    def put(self, x, y, z, name, properties=None, data=None):
        assert all(0 <= coord < size for coord, size in zip((x, y, z), self.size)), (x, y, z)
        self.blocks[x, y, z] = (block(name, **(properties or {})), data)

    def fill(self, x1, y1, z1, x2, y2, z2, name):
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                for x in range(x1, x2 + 1):
                    self.put(x, y, z, name)

    def marker(self, x, y, z, *tags):
        self.entities.append({
            'pos': [x + .5, float(y), z + .5], 'blockPos': [x, y, z],
            'nbt': {'id': 'minecraft:marker', 'Tags': ['christmas.' + tag for tag in tags]},
        })

    def chest(self, x, y, z, loot):
        self.put(x, y, z, 'barrel', {'facing': 'up'}, {'id': 'minecraft:barrel', 'LootTable': 'xmasjolly26:chests/' + loot})

    def gift(self, x, y, z, color, loot):
        self.put(x, y, z, f'xmasjolly26:{color}_present', data={
            'id': 'xmasjolly26:present', 'advent_loot': loot,
        })

    def sign(self, x, y, z, *lines):
        text = list(lines) + [''] * (4 - len(lines))
        assert len(text) == 4
        self.put(x, y, z, 'spruce_sign', {'rotation': '0'}, {'id': 'minecraft:sign', 'front_text': {'messages': text}})

    def save(self, name, data_version):
        palette = []
        blocks = []
        for pos, (state, data) in sorted(self.blocks.items(), key=lambda item: (item[0][1], item[0][2], item[0][0])):
            if state not in palette:
                palette.append(state)
            entry = {'pos': list(pos), 'state': palette.index(state)}
            if data:
                entry['nbt'] = data
            blocks.append(entry)
        root = {'DataVersion': data_version, 'size': self.size, 'palette': palette,
                'blocks': blocks, 'entities': self.entities}
        path = DATA / 'structure' / (name + '.nbt')
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(compress(b'\x0a\0\0' + nbt(root)[1], mtime=0))


def landmark(name, template, biomes, data_version, salt, spacing, offset=-1):
    template.save(name, data_version)
    write_json('tags/worldgen/biome/has_structure/' + name, {'values': ['minecraft:' + biome for biome in biomes]})
    write_json('tags/worldgen/structure/' + name, {'values': ['xmasjolly26:' + name]})
    # A jigsaw depth of zero returns before Minecraft adds the starting piece.
    write_json('worldgen/structure/' + name, {
        'type': 'minecraft:jigsaw', 'biomes': '#xmasjolly26:has_structure/' + name,
        'step': 'surface_structures', 'terrain_adaptation': 'beard_thin', 'spawn_overrides': {},
        'start_pool': 'xmasjolly26:' + name, 'size': 1, 'start_height': {'absolute': offset},
        'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 48,
        'use_expansion_hack': False,
    })
    write_json('worldgen/template_pool/' + name, {
        'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {
            'element_type': 'minecraft:single_pool_element', 'location': 'xmasjolly26:' + name,
            'processors': {'processors': []}, 'projection': 'rigid',
        }}],
    })
    write_json('worldgen/structure_set/' + name, {
        'structures': [{'structure': 'xmasjolly26:' + name, 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'salt': salt,
                      'spacing': spacing, 'separation': spacing // 2},
    })


def cabin_materials(t, x, z, gingerbread=False):
    wall = 'xmasjolly26:gingerbread_block' if gingerbread else 'spruce_planks'
    roof = 'xmasjolly26:gingerbread_stairs' if gingerbread else 'spruce_stairs'
    t.fill(x, 0, z, x + 6, 0, z + 6, 'spruce_planks')
    t.fill(x, 1, z, x + 6, 3, z + 6, wall)
    t.fill(x + 1, 1, z + 1, x + 5, 3, z + 5, 'air')
    for dx in (0, 6):
        for dz in (0, 6):
            t.fill(x + dx, 0, z + dz, x + dx, 3, z + dz, 'stripped_spruce_log')
    for y, inset in ((4, 0), (5, 1), (6, 2)):
        for dz in range(-1, 8):
            t.put(x + inset, y, z + dz, roof, {'facing': 'east'})
            t.put(x + 6 - inset, y, z + dz, roof, {'facing': 'west'})
        t.fill(x + inset + 1, y, z, x + 5 - inset, y, z + 6, wall)
    for dz in range(-1, 8):
        t.put(x + 3, 7, z + dz, 'snow_block' if gingerbread else 'spruce_slab')
    for dx in (0, 6):
        for dz in (-1, 7):
            t.put(x + dx, 3, z + dz, 'icicle', {'vertical_direction': 'down', 'thickness': 'tip'})
    t.put(x + 3, 1, z + 6, 'spruce_door', {'facing': 'south', 'half': 'lower'})
    t.put(x + 3, 2, z + 6, 'spruce_door', {'facing': 'south', 'half': 'upper'})
    t.put(x + 3, 0, z + 7, 'spruce_stairs', {'facing': 'north'})
    t.put(x + 1, 1, z + 2, 'red_bed', {'facing': 'north', 'part': 'foot'})
    t.put(x + 1, 1, z + 1, 'red_bed', {'facing': 'north', 'part': 'head'})
    t.put(x + 1, 2, z + 6, 'white_stained_glass')
    t.put(x + 5, 2, z + 6, 'white_stained_glass')
    t.put(x + 3, 2, z, 'white_stained_glass')
    t.put(x + 3, 3, z + 3, 'lantern', {'hanging': 'true'})
    t.put(x + 1, 3, z + 5, 'xmasjolly26:fairy_lights', {'facing': 'north'})
    t.put(x + 5, 3, z + 5, 'xmasjolly26:fairy_lights', {'facing': 'north'})


def cabin(hidden):
    t = Template(9, 8, 10)
    cabin_materials(t, 1, 1, gingerbread=True)
    t.chest(6, 1, 2, 'gingerbread_cabin')
    t.put(5, 1, 5, 'xmasjolly26:gingerbread_stairs', {'facing': 'east'})
    if hidden:
        t.gift(6, 1, 5, 'green', 'cabin_gift')
    return t


def crash():
    t = Template(15, 5, 15)
    for x, z in ((2, 12), (4, 10), (5, 8), (7, 7), (9, 6), (10, 5), (12, 3)):
        t.put(x, 0, z, 'packed_ice')
        t.put(x, 1, z, 'air')
    for x, z, color in ((2, 12, 'red'), (5, 8, 'blue'), (7, 7, 'green')):
        t.put(x, 1, z, 'xmasjolly26:' + color + '_present')
    t.fill(8, 0, 2, 13, 0, 6, 'packed_ice')
    # Fractures radiate from the runners, leaving the wreck and presents on solid ice.
    for x, z, age in ((8, 6, 2), (8, 5, 1), (8, 3, 0), (13, 4, 1), (13, 5, 2), (12, 6, 1)):
        t.put(x, 0, z, 'brittle_ice', {'age': str(age)})
    t.fill(8, 1, 2, 13, 4, 6, 'air')
    t.fill(9, 1, 2, 9, 1, 6, 'dark_oak_slab')
    t.fill(12, 1, 2, 12, 1, 5, 'dark_oak_slab')
    t.fill(9, 2, 3, 12, 2, 5, 'red_wool')
    t.put(9, 3, 4, 'red_wool')
    t.put(12, 3, 5, 'red_wool')
    t.put(11, 3, 3, 'spruce_trapdoor', {'facing': 'west', 'open': 'true'})
    t.put(11, 3, 5, 'barrel', data={'id': 'minecraft:barrel', 'CustomName': 'Santa’s Lost Sack'})
    t.marker(11, 3, 5, 'lost_sack')
    t.put(10, 3, 3, 'lantern')
    return t


GATES = [(8, 35), (8, 25), (19, 25), (19, 14), (28, 8)]


def course():
    t = Template(36, 6, 44)
    for z in range(44):
        for x in range(36):
            if ((x - 17.5) / 19) ** 2 + ((z - 21.5) / 24) ** 2 <= 1:
                t.put(x, 0, z, 'packed_ice')
                t.fill(x, 1, z, x, 4, z, 'air')
    for index, (x, z) in enumerate(GATES):
        for offset in range(-3, 4):
            if index == 2:
                post_x, post_z, facing = x, z + offset, 'east'
            else:
                post_x, post_z, facing = x + offset, z, 'south'
            tile = 'chiseled_packed_ice' if offset == 0 else 'packed_ice_bricks'
            t.put(post_x, 0, post_z, tile)
            t.put(post_x, 4, post_z, 'spruce_planks')
            if abs(offset) == 3:
                t.put(post_x, 1, post_z, 'chiseled_packed_ice')
                t.fill(post_x, 2, post_z, post_x, 3, post_z, 'packed_ice_bricks')
                t.put(post_x, 5, post_z, 'ice_crystal', {'facing': 'up'})
            else:
                dx, dz = (1, 0) if facing == 'east' else (0, 1)
                t.put(post_x + dx, 4, post_z + dz, 'xmasjolly26:fairy_lights', {'facing': facing})
        t.marker(x, 1, z, 'gate_' + str(index))
    t.sign(11, 1, 37, 'Frozen Lake Run', 'Ride through the', 'five lit gates', 'in order')
    t.gift(5, 1, 37, 'blue', 'sleigh_course')
    return t


def hideout():
    t = Template(15, 8, 18)
    t.fill(1, 0, 1, 13, 6, 12, 'stone')
    t.fill(2, 1, 2, 12, 4, 11, 'air')
    t.fill(3, 5, 3, 11, 5, 10, 'air')
    t.fill(3, 7, 3, 11, 7, 10, 'snow_block')
    t.fill(6, 1, 11, 8, 3, 12, 'air')
    for x in (5, 9):
        t.fill(x, 1, 12, x, 4, 12, 'packed_ice_bricks')
        t.put(x, 5, 12, 'chiseled_packed_ice')
        t.put(x, 1, 13, 'packed_ice_brick_stairs', {'facing': 'north'})
    t.fill(6, 5, 12, 8, 5, 12, 'packed_ice_bricks')
    for x in (6, 8):
        t.put(x, 4, 12, 'icicle', {'vertical_direction': 'down', 'thickness': 'tip'})
    for x in (2, 5, 9, 12):
        t.put(x, 0, 11, 'coal_block')
    for x, z in ((6, 14), (8, 15), (7, 17)):
        t.put(x, 0, z, 'coal_block')
        t.put(x, 1, z, 'air')
    for x, z, color in ((8, 13, 'red'), (6, 16, 'blue')):
        t.put(x, 0, z, 'stone')
        t.put(x, 1, z, 'xmasjolly26:' + color + '_ornament', {'hanging': 'false'})
    t.put(4, 1, 5, 'soul_lantern')
    t.put(10, 1, 5, 'soul_lantern')
    t.put(7, 1, 3, 'bell', {'facing': 'south', 'attachment': 'floor'})
    t.marker(7, 1, 3, 'challenge')
    t.marker(7, 1, 7, 'krampus_spawn')
    t.sign(3, 1, 10, 'Krampus', 'Ring the bell', 'to challenge him')
    return t


def rex_arena():
    t = Template(41, 13, 41)
    # Keep the entire 13-block ritual radius clear, with room to escape beyond it.
    for x in range(41):
        for z in range(41):
            a, b = sorted((abs(x - 20), abs(z - 20)))
            radius = round((a*a + b*b) ** .5)
            if radius > 20:
                continue
            t.fill(x, 0, z, x, 1, z, 'deepslate_bricks')
            t.fill(x, 3, z, x, 12, z, 'air')
            tile = 'polished_deepslate' if (x + z) % 2 else 'deepslate_tiles'
            if radius in (5, 13, 17):
                tile = 'chiseled_packed_ice' if a == 0 or a == b else 'packed_ice_bricks'
            elif radius in (16, 18):
                tile = 'polished_blackstone_bricks'
            elif radius <= 11 and (a == 0 or a == b or a + b == 9 and a <= 2):
                tile = 'snow_block'
            if radius == 0 or radius == 13 and (a == 0 or a == b):
                tile = 'sea_lantern'
            t.put(x, 2, z, tile)
            if radius >= 18 and a > 2:
                t.fill(x, 3, z, x, 4, z, 'deepslate_tiles')
                t.put(x, 5, z, 'packed_ice_bricks')
                if (x + z) % 3 == 0:
                    t.put(x, 6, z, 'chiseled_packed_ice')

    # Four open gates framed by buttresses and blue-flame beacons.
    for side in (-1, 1):
        for offset in (-4, 4, -12, 12):
            depth = 18 if abs(offset) == 4 else 14
            for x, z in ((20 + offset, 20 + side*depth), (20 + side*depth, 20 + offset)):
                h = 10 if abs(offset) == 4 else 8
                t.fill(x-1, 3, z-1, x+1, 6, z+1, 'polished_blackstone_bricks')
                t.fill(x-1, 7, z-1, x+1, h, z+1, 'packed_ice_bricks')
                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    t.fill(x+dx, 5, z+dz, x+dx, h-1, z+dz, 'red_glazed_terracotta')
                    t.put(x+dx, h, z+dz, 'sea_lantern')
                t.put(x, h+1, z, 'soul_campfire')

    # A gold crown above the far gate, facing the challenge bell.
    for i, height in enumerate((3, 2, 1, 2, 4, 2, 1, 2, 3)):
        x = 16 + i
        t.put(x, 8, 2, 'polished_blackstone_bricks')
        t.fill(x, 9, 2, x, 8 + height, 2, 'yellow_glazed_terracotta')
        if height > 2:
            t.put(x, 8 + height, 2, 'shroomlight')
    t.put(20, 3, 35, 'bell', {'facing': 'south', 'attachment': 'floor'})
    t.marker(20, 3, 35, 'challenge', 'rex_arena')
    t.marker(20, 3, 20, 'rex_spawn')
    t.sign(22, 3, 35, 'Krampus Rex', 'Christmas Day', 'Ring the bell', 'to challenge him')
    return t


def rescue():
    t = Template(13, 5, 13)
    t.fill(3, 0, 2, 9, 0, 8, 'snow_block')
    t.fill(3, 1, 2, 9, 4, 8, 'air')
    for x in range(3, 10):
        for z in (2, 8):
            t.put(x, 1, z, 'spruce_fence')
    for z in range(3, 8):
        for x in (3, 9):
            t.put(x, 1, z, 'spruce_fence')
    t.put(6, 1, 8, 'spruce_fence_gate', {'facing': 'south'})
    t.put(4, 1, 3, 'hay_block')
    t.put(8, 1, 3, 'lantern')
    t.chest(8, 1, 7, 'reindeer_rescue')
    for x, z in ((4, 12), (6, 11), (6, 10), (6, 9)):
        t.put(x, 0, z, 'packed_ice')
        t.put(x, 1, z, 'air')
    for x in (5, 7):
        t.put(x, 0, 9, 'chiseled_packed_ice')
        t.put(x, 1, 9, 'packed_ice_brick_wall')
        t.put(x, 2, 9, 'lantern')
    t.sign(4, 1, 9, 'Stranded reindeer', 'Open the gate', 'and lead it', 'to a village elf')
    t.marker(6, 1, 5, 'rescue_spawn')
    return t


def village():
    t = Template(25, 10, 19)
    cabin_materials(t, 1, 3)
    cabin_materials(t, 17, 3)
    t.fill(8, 0, 4, 16, 0, 16, 'stone_bricks')
    t.fill(8, 1, 4, 16, 8, 16, 'air')
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            if abs(dx) + abs(dz) == 3:
                tile = 'chiseled_packed_ice' if dx == 0 or dz == 0 else 'packed_ice_bricks'
                t.put(12 + dx, 0, 9 + dz, tile)
    t.fill(11, 1, 8, 13, 1, 10, 'spruce_planks')
    t.fill(12, 2, 9, 12, 7, 9, 'spruce_log')
    for y, extent in ((4, 3), (5, 2), (6, 2), (7, 1)):
        for x in range(-extent, extent + 1):
            for z in range(-extent, extent + 1):
                if 0 < abs(x) + abs(z) <= extent + 1:
                    t.put(12 + x, y, 9 + z, 'spruce_leaves', {'persistent': 'true'})
    t.put(12, 8, 9, 'redstone_lamp')
    t.marker(12, 8, 9, 'tree_star')
    for x, z, color in ((9, 9, 'red'), (12, 6, 'green'), (15, 9, 'blue'), (12, 12, 'gold')):
        t.put(x, 4, z, 'spruce_log')
        t.marker(x, 3, z, 'socket_' + color)
    t.marker(12, 1, 7, 'tree_gift')
    t.put(12, 1, 14, 'bell', {'facing': 'south', 'attachment': 'floor'})
    t.marker(12, 1, 14, 'tree')
    t.sign(9, 1, 15, 'Village Tree', 'Red, green, blue', 'and gold ornaments', 'at the bell')
    t.sign(15, 1, 15, 'Christmas Post', 'Give an elf paper', 'to start a', 'delivery route')
    t.marker(15, 1, 13, 'village_elf')
    t.chest(3, 1, 4, 'holiday_village')
    return t


def outpost():
    t = Template(13, 8, 13)
    t.fill(0, 1, 0, 12, 6, 12, 'air')
    for x in range(13):
        for z in range(13):
            t.put(x, 0, z, 'spruce_planks')
            at_wall = x in (0, 12) or z in (0, 12)
            for y in range(1, 5):
                door = z == 12 and x in (5, 6, 7) and y < 4
                divider = x == 6 and z <= 7 and z not in (3, 6)
                window = at_wall and y in (2, 3) and ((x in (3, 9)) or (z in (3, 9)))
                if door:
                    continue
                if window:
                    t.put(x, y, z, 'glass')
                elif x in (0, 12) and z in (0, 12):
                    t.put(x, y, z, 'spruce_log')
                elif at_wall or divider:
                    t.put(x, y, z, 'stripped_spruce_log' if y == 4 else 'spruce_planks')
            t.put(x, 5 + (1 if 3 <= x <= 9 else 0), z, 'dark_oak_planks')
            if z == 12 and 4 <= x <= 8:
                t.put(x, 7, z, 'packed_ice_brick_slab', {'type': 'bottom'})
            elif (x + z) % 2 == 0:
                t.put(x, 6 + (1 if 3 <= x <= 9 else 0), z, 'snow')
    for x in (4, 8):
        t.fill(x, 1, 12, x, 3, 12, 'packed_ice_bricks')
        t.put(x, 4, 12, 'chiseled_packed_ice')
    t.fill(5, 4, 12, 7, 4, 12, 'packed_ice_bricks')
    for x in (0, 12):
        for z in (0, 12):
            t.put(x, 5, z, 'chiseled_packed_ice')
            t.put(x, 6, z, 'ice_crystal', {'facing': 'up'})
    for x, y, z, name in [
        (2, 1, 2, 'xmasjolly26:toymakers_workbench'), (10, 1, 2, 'chest'), (4, 1, 3, 'barrel'),
        (8, 1, 3, 'xmasjolly26:gift_wrapper'), (2, 1, 8, 'xmasjolly26:fireplace_brick'), (2, 2, 8, 'xmasjolly26:chimney'),
        (2, 3, 8, 'xmasjolly26:chimney'), (8, 4, 10, 'lantern'),
        (4, 4, 10, 'lantern'), (3, 4, 4, 'lantern'), (9, 4, 4, 'lantern')
    ]:
        t.put(x, y, z, name, {'hanging': 'true', 'waterlogged': 'false'} if name == 'lantern' else None)
    t.gift(10, 1, 9, 'golden', 'north_pole_outpost')
    t.marker(6, 1, 6, 'outpost')
    t.marker(3, 1, 3, 'outpost_baker')
    t.marker(9, 1, 3, 'outpost_tinker')
    t.marker(3, 1, 9, 'outpost_guard')
    return t


def ore(name, count, low, high):
    write_json('worldgen/feature/' + name, {
        'type': 'minecraft:ore', 'size': 6, 'discard_chance_on_air_exposure': 0.0,
        'targets': [{'state': 'xmasjolly26:' + name, 'target': {
            'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:' + rock + '_ore_replaceables',
        }} for rock in ['stone', 'deepslate']],
    })
    write_json('worldgen/placed_feature/' + name, {
        'feature': 'xmasjolly26:' + name,
        'placement': [
            {'type': 'minecraft:count', 'count': count},
            {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {
                'type': 'minecraft:uniform', 'min_inclusive': {'absolute': low},
                'max_inclusive': {'absolute': high},
            }},
            {'type': 'minecraft:biome'},
        ],
    })


def loot(name, supplies, maps=()):
    pools = [{
        'rolls': 1,
        'entries': [{'type': 'minecraft:item', 'name': item, **(
            {'modifier': [{'type': 'minecraft:set_count', 'count': count}]} if count != 1 else {})}],
    } for item, count in supplies]
    if maps:
        pools.append({'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:map',
            'modifier': [{
                'type': 'minecraft:exploration_map', 'decoration': 'minecraft:red_x',
                'destination': '#xmasjolly26:' + destination, 'skip_existing_chunks': False, 'zoom': 2, 'search_radius': 16,
            }, {'type': 'minecraft:filtered', 'item_filter': {'predicates': {'minecraft:map_id': {}}},
                'on_fail': {'type': 'minecraft:discard'}}],
        } for destination in maps]})
    write_json('loot_table/chests/' + name, {'type': 'minecraft:chest', 'pools': pools})


def main():
    settings = dict(line.split('=', 1) for line in
                    (ROOT / 'gradle.properties').read_text().splitlines() if '=' in line and not line.startswith('#'))
    game_version = settings['minecraft_version']
    jar = Path.home() / '.gradle/caches/fabric-loom' / game_version / 'minecraft-common.jar'
    with zipfile.ZipFile(jar) as game:
        version = json.loads(game.read('version.json'))['world_version']
    snow = ['snowy_plains', 'snowy_taiga', 'grove']
    ore('peppermint_ore', 9, 8, 54)
    ore('permafrost_ore', 5, -22, 34)
    landmark('north_pole_outpost', outpost(), ['snowy_plains', 'ice_spikes'], version, 7246107, 8)
    landmark('gingerbread_cabin', cabin(True), ['snowy_taiga', 'grove'], version, 7246101, 14)
    cabin(False).save('gingerbread_cabin_plain', version)
    pool = DATA / 'worldgen/template_pool/gingerbread_cabin.json'
    values = json.loads(pool.read_text())
    plain = values['elements'][0]['element'] | {'location': 'xmasjolly26:gingerbread_cabin_plain'}
    values['elements'].append({'weight': 2, 'element': plain})
    write_json('worldgen/template_pool/gingerbread_cabin', values)
    landmark('sleigh_wreck', crash(), ['frozen_river'], version, 7246102, 12)
    landmark('frozen_lake_run', course(), ['snowy_plains', 'frozen_river'], version, 7246103, 24)
    landmark('krampus_rex_arena', rex_arena(), ['snowy_plains', 'ice_spikes'], version, 7246108, 32, offset=-3)
    landmark('krampus_hideout', hideout(), ['snowy_slopes', 'frozen_peaks', 'grove'], version, 7246104, 18)
    landmark('reindeer_rescue', rescue(), snow, version, 7246105, 18)
    landmark('holiday_village', village(), ['snowy_plains', 'snowy_taiga'], version, 7246106, 24)
    write_json('tags/worldgen/structure/post_offices', {'values': ['xmasjolly26:holiday_village', 'minecraft:village_snowy']})
    loot('cabin_gift', [('xmasjolly26:candy_cane', 4), ('xmasjolly26:hot_cocoa', 1), ('xmasjolly26:gingerbread_cookie', 4)])
    loot('gingerbread_cabin', [('minecraft:cookie', 4)],
         ['frozen_lake_run', 'krampus_hideout', 'holiday_village', 'reindeer_rescue'])
    loot('sleigh_course', [('xmasjolly26:sleigh', 1), ('xmasjolly26:hot_cocoa', 1), ('minecraft:ice_crystal', 2)])
    loot('reindeer_rescue', [('minecraft:carrot', 6), ('minecraft:lead', 1)])
    loot('holiday_village', [('minecraft:paper', 3), ('minecraft:map', 1), ('minecraft:compass', 1)],
         ['gingerbread_cabin'])


if __name__ == '__main__':
    main()
