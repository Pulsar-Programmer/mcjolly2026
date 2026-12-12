"""Build the Advent data pack, original item sprites and workshop template."""
import argparse
import copy
import gzip
import json
import struct
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw

from gen_assets import ORNAMENT_GLASS, PRESENTS
from advent_armor import wearable
from advent_art import block_art, compass, cozy, gold_present, icicle_bow, sprite
from advent_mobs import write_mobs
from nutcracker import kit as nutcracker_kit

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'src/main/resources'
DATA = RES / 'data/xmasjolly26'
ASSET = RES / 'assets/xmasjolly26'


def write(root, name, value):
    path = root / f'{name}.json'
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + '\n')


def read(root, name):
    return json.loads((root / f'{name}.json').read_text())


def christmas(name):
    return f'xmasjolly26:{name}'


def ingredient(name):
    if name.startswith('#') or ':' in name:
        return name
    return f'minecraft:{name}'


def recipe(name, materials, count=1):
    write(DATA, f'recipe/{name}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
          'ingredients': [ingredient(material) for material in materials],
          'result': {'id': christmas(name), 'count': count}})


def shaped(name, pattern, key, count=1):
    write(DATA, f'recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
          'pattern': pattern, 'key': {letter: ingredient(material) for letter, material in key.items()},
          'result': {'id': christmas(name), 'count': count}})


RECIPES = {
    'frosted_sugar': (['sugar', '#xmasjolly26:frosting_ice'], 2),
    'snowglobe': (['glass', 'glass', 'snow_block', christmas('peppermint_shard')], 1),
    'spiced_cocoa': ([christmas('hot_cocoa'), christmas('winter_spice'), christmas('peppermint_shard')], 1),
    'piping_bag': (['paper', christmas('frosted_sugar'), 'string'], 1),
    'peppermint_torch': ([christmas('peppermint_shard'), 'torch'], 4),
    'gumdrop_block': (['slime_ball', christmas('frosted_sugar'), 'lime_dye'], 2),
    'pine_wreath': (['spruce_leaves', 'spruce_leaves', 'red_dye', 'string'], 1),
    'garland': (['iron_chain', 'spruce_leaves', christmas('fairy_lights')], 3),
    'star_tree_topper': (['glowstone_dust', 'gold_ingot', 'gold_nugget', 'glass'], 1),
    'toymakers_workbench': (['crafting_table', christmas('workshop_coin'), christmas('gingerbread_block')], 1),
    'ribbon': (['string', 'string', 'red_dye'], 3),
    'holiday_stocking': (['red_wool', 'white_wool', christmas('ribbon')], 1),
    'starlight_carrot': (['golden_carrot', christmas('peppermint_shard'), 'glowstone_dust', christmas('winter_spice')], 1),
    'reindeer_harness': (['leather', 'leather', 'lead', christmas('antler')], 1),
    'jingle_bell_bumper': (['bell', 'iron_ingot', christmas('workshop_coin')], 1),
    'gift_sack': (['red_wool', 'red_wool', 'chest', christmas('ribbon')], 1),
    'cryo_ingot': ([christmas('permafrost_ore')], 1),
    'icicle_bow': (['bow', christmas('cryo_ingot'), 'packed_ice'], 1),
    'snowball_cannon': (['dispenser', 'packed_ice', 'iron_ingot', christmas('cryo_ingot')], 1),
    'nutcracker_kit': (['target', 'spruce_log', 'firework_rocket', christmas('workshop_coin'), christmas('cryo_ingot')], 1),
    'gingerbread_golem_kit': ([christmas('gingerbread_block'), christmas('gingerbread_cookie'), 'carved_pumpkin', christmas('workshop_coin')], 1),
    'chain_grapple': (['iron_chain', christmas('krampus_chain'), 'tripwire_hook'], 1),
    'north_pole_compass': (['compass', christmas('peppermint_shard'), christmas('cryo_ingot')], 1),
    'chimney': (['bricks', 'campfire', christmas('fireplace_brick')], 1),
    'fireplace_brick': (['bricks', 'charcoal', 'glowstone_dust'], 3),
    'gift_wrapper': (['hopper', 'redstone', '#xmasjolly26:wrapping_papers', christmas('toymakers_workbench')], 1),
    'milk_and_cookies': (['bowl', christmas('gingerbread_cookie'), 'milk_bucket'], 1),
}

SHAPED = {
    'gingerbread_door': (['GG', 'GG', 'GG'], {'G': christmas('gingerbread_block')}, 3),
    'gingerbread_trapdoor': (['GGG', 'GGG'], {'G': christmas('gingerbread_block')}, 2),
    'gingerbread_fence': (['GSG', 'GSG'], {'G': christmas('gingerbread_block'), 'S': 'stick'}, 3),
    'candy_cane_pillar': (['CRC', 'RCR', 'CRC'], {'C': christmas('candy_cane'), 'R': 'smooth_quartz'}, 4),
    'antler_crown': (['A A', 'AGA'], {'A': christmas('antler'), 'G': 'gold_ingot'}, 1),
    'cryo_helmet': (['CCC', 'C C'], {'C': christmas('cryo_ingot')}, 1),
    'cryo_chestplate': (['C C', 'CCC', 'CCC'], {'C': christmas('cryo_ingot')}, 1),
    'cryo_leggings': (['CCC', 'C C', 'C C'], {'C': christmas('cryo_ingot')}, 1),
    'cryo_boots': (['C C', 'C C'], {'C': christmas('cryo_ingot')}, 1),
}


def loot(name, result, day, tool=False):
    entry = {'type': 'minecraft:item', 'name': christmas(result)}
    conditions = [{'type': 'minecraft:survives_explosion'}, {'type': 'xmasjolly26:advent_day', 'min_day': day}]
    if tool:
        conditions.append({'type': 'minecraft:match_tool', 'predicate': {'items': '#minecraft:pickaxes'}})
    write(DATA, f'loot_table/blocks/{name}', {'type': 'minecraft:block',
          'pools': [{'rolls': 1, 'entries': [entry], 'condition': {'type': 'minecraft:all_of', 'terms': conditions}}]})


def bow_models():
    def frame(stage):
        name = 'icicle_bow' if stage == 0 else f'icicle_bow_pulling_{stage - 1}'
        icicle_bow(stage).save(ASSET / f'textures/item/{name}.png')
        reference = christmas(f'item/{name}')
        write(ASSET, f'models/item/{name}', {'parent': 'minecraft:item/bow', 'textures': {'layer0': reference}})
        return {'type': 'minecraft:model', 'model': reference}

    write(ASSET, 'items/icicle_bow', {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:using_item',
        'on_false': frame(0),
        'on_true': {
            'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration',
            'fallback': frame(1),
            'entries': [{'threshold': ticks, 'model': frame(stage)}
                        for stage, ticks in enumerate((5, 10, 15, 20), start=2)],
        },
    }})


def icon(name):
    if name == 'icicle_bow':
        return bow_models()
    if name == 'nutcracker_kit':
        write(ASSET, f'models/item/{name}', nutcracker_kit(ASSET / 'textures/item'))
        return item_model(name, f'item/{name}')
    palette = ORNAMENT_GLASS[name.removesuffix('_wrapping_paper')] if name.endswith('_wrapping_paper') else None
    sprite(name, palette).save(ASSET / f'textures/item/{name}.png')
    item = {'parent': 'minecraft:item/generated', 'textures': {'layer0': christmas(f'item/{name}')}}
    if name == 'snowball_cannon':
        # The barrel points toward the sprite's upper-right corner. Minecraft
        # negates left-hand yaw and roll, so counter that for this sprite.
        item['display'] = {
            'firstperson_righthand': {'rotation': [0, 65, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
            'firstperson_lefthand': {'rotation': [0, -65, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
            'thirdperson_righthand': {'rotation': [0, 0, 70], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
            'thirdperson_lefthand': {'rotation': [0, 0, -70], 'translation': [0, 3, 1], 'scale': [0.55, 0.55, 0.55]},
        }
    write(ASSET, f'models/item/{name}', item)
    item_model(name, f'item/{name}')


ICONS = (
    'peppermint_crystal', 'peppermint_shard', 'frosted_sugar', 'piping_bag',
    'spiced_cocoa', 'workshop_coin', 'winter_spice', *(f'{color}_wrapping_paper' for color in ORNAMENT_GLASS),
    'ribbon', 'antler_crown', 'starlight_carrot', 'reindeer_harness',
    'jingle_bell_bumper', 'gift_sack', 'cryo_ingot', 'cryo_helmet',
    'cryo_chestplate', 'cryo_leggings', 'cryo_boots', 'icicle_bow',
    'snowball_cannon', 'nutcracker_kit', 'gingerbread_golem_kit', 'chain_grapple',
    'cursed_coal', 'frostbite_potion', 'north_pole_compass', 'stardust',
    'milk_and_cookies', 'santa_hat', 'santa_coat', 'santa_pants', 'santa_boots', 'north_star_staff',
    'starlight_blade', 'miracle_bell', 'golden_bell',
)


def model(name, parent, **textures):
    write(ASSET, f'models/block/{name}', {'parent': f'minecraft:block/{parent}',
          'textures': {key: (value if isinstance(value, dict) else christmas(f'block/{value}'))
                       for key, value in textures.items()}})


def garland_model():
    elements = []
    for start, end, sides in (
        ([3.5, 0, 8], [12.5, 16, 8], ('north', 'south')),
        ([8, 0, 3.5], [8, 16, 12.5], ('west', 'east')),
    ):
        elements.append({
            'from': start,
            'to': end,
            'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45},
            'shade_direction_override': 'up',
            'faces': {side: {'uv': [3, 0, 12, 16], 'texture': '#texture'} for side in sides},
        })
    return {
        'parent': 'minecraft:block/block',
        'ambientocclusion': False,
        'textures': {'texture': christmas('block/garland'), 'particle': '#texture'},
        'elements': elements,
    }


def item_model(name, reference):
    write(ASSET, f'items/{name}', {'model': {'type': 'minecraft:model', 'model': christmas(reference)}})


def cube(name, image, translucent=False, top=None):
    image.save(ASSET / f'textures/block/{name}.png')
    texture = {'sprite': christmas(f'block/{name}'), 'force_translucent': True} if translucent else name
    if top:
        block_art(top).save(ASSET / f'textures/block/{top}.png')
        model(name, 'cube_bottom_top', side=texture, bottom=texture, top=top)
    else:
        model(name, 'cube_all', all=texture)
    block_variants_and_item(name)


def block_variants_and_item(name):
    write(ASSET, f'blockstates/{name}', {'variants': {'': {'model': christmas(f'block/{name}')}}})
    item_model(name, f'block/{name}')


def snowglobe():
    textures = {'particle': '#glass'}
    for key, suffix in [('glass', ''), ('top', '_top'), ('scene', '_scene')]:
        name = 'snowglobe' + suffix
        block_art(name).save(ASSET / f'textures/block/{name}.png')
        sprite_id = christmas(f'block/{name}')
        textures[key] = sprite_id if key == 'scene' else {'sprite': sprite_id, 'force_translucent': True}

    elements = []
    snow = [0, 8, 8, 16]
    wood = [12, 12, 16, 16]
    gold = [8, 8, 12, 12]

    def box(start, end, side, top=None, bottom=None):
        faces = {direction: {'texture': '#scene', 'uv': side}
                 for direction in ('north', 'south', 'east', 'west')}
        if top:
            faces['up'] = {'texture': '#scene', 'uv': top}
        if bottom:
            faces['down'] = {'texture': '#scene', 'uv': bottom}
        elements.append({'from': start, 'to': end, 'faces': faces})

    box([0, 0, 0], [16, 3, 16], [0, 0, 16, 4], snow, [12, 8, 16, 12])
    box([7, 3, 7], [9, 5, 9], wood)
    for inset, y, width in [(3, 5, 16), (4.5, 7.5, 12), (6, 10, 8)]:
        box([inset, y, inset], [16 - inset, y + 2.5, 16 - inset],
            [0, 4, width, 8], snow, [0, 7, 8, 8])
    box([7.5, 12.5, 7.5], [8.5, 15.5, 8.5], gold, gold)
    for axis in (0, 2):
        for offset in (6.5, 8.5):
            start, end = [7.5, 13.5, 7.5], [8.5, 14.5, 8.5]
            start[axis], end[axis] = offset, offset + 1
            box(start, end, gold, gold, gold)

    glass = {direction: {'texture': '#glass', 'uv': [0, 0, 16, 16]}
             for direction in ('north', 'south', 'east', 'west')}
    glass['up'] = {'texture': '#top', 'uv': [0, 0, 16, 16]}
    elements.append({'from': [0, 3, 0], 'to': [16, 16, 16], 'faces': glass})
    write(ASSET, 'models/block/snowglobe', {'parent': 'minecraft:block/block',
          'textures': textures, 'elements': elements})
    block_variants_and_item('snowglobe')


def blocks(vanilla):
    extra = {'peppermint_ore': 1, 'permafrost_ore': 8, 'snowglobe': 1,
             'candy_cane_pillar': 2, 'gumdrop_block': 2}
    for name in extra:
        if name == 'snowglobe':
            snowglobe()
        else:
            cube(name, block_art(name, vanilla), translucent=name == 'gumdrop_block')

    def template(name):
        return json.loads(vanilla.read(f'assets/minecraft/{name}.json'))

    ginger = Image.open(ASSET / 'textures/block/gingerbread_block.png').convert('RGBA')
    for style in [1, 2]:
        image = ginger.copy()
        d = ImageDraw.Draw(image)
        d.rectangle((0, 0, 15, 2), fill='#fff2d7')
        for x in [1, 4, 7, 11, 14]:
            d.rectangle((x, 2, x + 1, 3 + x % 2), fill='#fff2d7')
        if style == 2:
            for x, y, color in [(4, 7, '#ed5668'), (11, 8, '#74c58f'), (6, 12, '#86c4e3')]:
                d.rectangle((x, y, x + 2, y + 2), fill=color)
                d.point((x, y), fill='#fff2d7')
        image.save(ASSET / f'textures/block/gingerbread_icing_{style}.png')

    for name, default in [('gingerbread_block', None), ('gingerbread_slab', None), ('gingerbread_stairs', None),
                          ('gingerbread_door', 'oak_door'), ('gingerbread_trapdoor', 'oak_trapdoor'),
                          ('gingerbread_fence', 'oak_fence')]:
        state = template(f'blockstates/{default}') if default else read(ASSET, f'blockstates/{name}')
        if 'variants' in state and any('frosted=' in key for key in state['variants']):
            state['variants'] = {key.removeprefix('frosted=0,').removeprefix('frosted=0'): value
                                 for key, value in state['variants'].items() if key.startswith('frosted=0')}
        forjson = copy.deepcopy(state)
        original = {}
        def apply_variant(apply, style):
            name_from = apply['model'].split('/')[-1]
            final = name_from.replace(default, name) if default else name_from
            if style:
                final += f'_icing_{style}'
            if name_from not in original:
                if default:
                    original[name_from] = template(f'models/block/{name_from}')
                else:
                    original[name_from] = read(ASSET, f'models/block/{name_from}')
            if style or default:
                spec = copy.deepcopy(original[name_from])
                texture = christmas(f'block/gingerbread_icing_{style}' if style else 'block/gingerbread_block')
                spec['textures'] = {key: texture for key in spec['textures']}
                write(ASSET, f'models/block/{final}', spec)
            return {**apply, 'model': christmas(f'block/{final}')}
        if 'variants' in state:
            forjson['variants'] = {f'frosted={style}' + (f',{key}' if key else ''): apply_variant(value, style)
                                   for style in range(3) for key, value in state['variants'].items()}
        else:
            forjson['multipart'] = [{**part, 'when': {**part.get('when', {}), 'frosted': str(style)},
                                     'apply': apply_variant(part['apply'], style)}
                                    for style in range(3) for part in state['multipart']]
        write(ASSET, f'blockstates/{name}', forjson)
        if default:
            extra[name] = 2
            if name == 'gingerbread_fence':
                model(f'{name}_inventory', 'fence_inventory', texture='gingerbread_block')
                item_model(name, f'block/{name}_inventory')
            elif name == 'gingerbread_door':
                icon(name)
            else:
                item_model(name, f'block/{name}_bottom')

    icon('peppermint_torch')
    block_art('peppermint_torch').save(ASSET / 'textures/block/peppermint_torch.png')
    model('peppermint_torch', 'template_torch', torch='peppermint_torch')
    write(ASSET, 'blockstates/peppermint_torch', {'variants': {'': {'model': christmas('block/peppermint_torch')}}})
    extra['peppermint_torch'] = 2

    for name, day in [('pine_wreath', 3), ('holiday_stocking', 5), ('star_tree_topper', 3)]:
        pic = block_art(name)
        pic.save(ASSET / f'textures/block/{name}.png')
        pic.save(ASSET / f'textures/item/{name}.png')
        basis = read(ASSET, 'models/block/fairy_lights')
        if name == 'star_tree_topper':
            basis['elements'][0]['from'][2] = 8
            basis['elements'][0]['to'][2] = 8
        basis['textures'] = {key: christmas(f'block/{name}') for key in basis['textures']}
        write(ASSET, f'models/block/{name}', basis)
        variants = read(ASSET, 'blockstates/fairy_lights') if name != 'star_tree_topper' else {'variants': {'': {'model': ''}}}
        for val in variants['variants'].values():
            val['model'] = christmas(f'block/{name}')
        write(ASSET, f'blockstates/{name}', variants)
        write(ASSET, f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': christmas(f'item/{name}')}})
        item_model(name, f'item/{name}')
        extra[name] = day

    icon('garland')
    block_art('garland').save(ASSET / 'textures/block/garland.png')
    write(ASSET, 'models/block/garland', garland_model())
    variants = template('blockstates/iron_chain')
    for variant in variants['variants'].values():
        variant['model'] = christmas('block/garland')
    write(ASSET, 'blockstates/garland', variants)
    extra['garland'] = 3

    for name, day in [('toymakers_workbench', 4), ('chimney', 11), ('fireplace_brick', 11), ('gift_wrapper', 11)]:
        cube(name, block_art(name), top=f'{name}_top' if name != 'fireplace_brick' else None)
        extra[name] = day

    for part in ['top', 'bottom', 'side', 'ribbon']:
        image = Image.open(ASSET / f'textures/block/present_red_{part}.png').convert('RGBA')
        gold_present(image).save(ASSET / f'textures/block/present_gold_{part}.png')
    present = read(ASSET, 'models/block/red_present')
    present['textures'] = {key: value.replace('present_red_', 'present_gold_') for key, value in present['textures'].items()}
    write(ASSET, 'models/block/golden_present', present)
    write(ASSET, 'blockstates/golden_present', {'variants': {'': {'model': christmas('block/golden_present')}}})
    item_model('golden_present', 'block/golden_present')
    extra['golden_present'] = 5
    plate = 'milk_and_cookies'
    ico = {'parent': 'minecraft:block/block', 'textures': {
        'particle': christmas('block/treat_plate'), 'treats': christmas('block/treat_plate')
    }, 'elements': [{
        'from': [2, 0, 2], 'to': [14, 2, 14],
        'faces': {face: {'texture': '#treats'} for face in ('up', 'down', 'north', 'south', 'west', 'east')},
    }]}
    block_art('treat_plate').save(ASSET / 'textures/block/treat_plate.png')
    write(ASSET, f'models/block/{plate}', ico)
    write(ASSET, f'blockstates/{plate}', {'variants': {'': {'model': christmas(f'block/{plate}')}}})
    extra[plate] = 12
    return extra


def advancements(calendar):
    advancements = {
        'sweet_tooth': ('Sweet Tooth', 'Mine Peppermint Ore and craft Frosted Sugar.', [('mine', None), ('sugar', ['frosted_sugar'])]),
        'sugarcoated_fortress': ('Sugarcoated Fortress', 'Ice a gingerbread block and bounce on a gumdrop.', [('frost', None), ('bounce', None)]),
        'o_christmas_tree': ('O Christmas Tree', 'Activate Cozy beside a decorated spruce.', [('cozy', None)]),
        'north_pole_economy': ('North Pole Economy', 'Use a Toymaker’s Workbench and collect 16 Workshop Coins.', [('bench', None), ('coins', None)]),
        'signed_sealed_delivered': ('Signed, Sealed, Delivered', 'Wrap a named gift for another player or open a filled stocking.', [('wrap', None), ('stocking', None)]),
        'rudolphs_lineage': ('Rudolph’s Lineage', 'Find or breed a red-nosed reindeer.', [('discover', None)]),
        'dasher_and_dancer': ('Dasher & Dancer', 'Hitch a reindeer to an upgraded sleigh.', [('hitch', None)]),
        'cryo_crafted': ('Cryo-Crafted', 'Forge Cryo armor or an Icicle Bow.', [('forge', ['cryo_helmet', 'cryo_chestplate', 'cryo_leggings', 'cryo_boots', 'icicle_bow'])]),
        'march_of_the_nutcrackers': ('March of the Nutcrackers', 'Summon a Nutcracker Sentinel during a blizzard.', [('summon', None)]),
        'on_the_naughty_list': ('On the Naughty List', 'Defeat an ambushing Krampus or craft a Chain Grapple.', [('survive', None), ('grapple', ['chain_grapple'])]),
        'secret_of_the_north': ('Secret of the North', 'Enter a North Pole Outpost.', [('enter', None)]),
        'up_on_the_housetop': ('Up on the Housetop', 'Pilot a Stardust sleigh above cloud level (Y 192).', [('fly', None)]),
        'believe': ('Believe', 'Meet Santa Claus.', [('meet', None)]),
        'christmas_miracle': ('Christmas Miracle', 'Complete all thirteen daily Advent challenges.', [('complete', None)]),
    }
    for day, row in enumerate(calendar, 1):
        for name in row['advancements'].split():
            if name in advancements:
                title, desc, goals = advancements[name]
                adv = {'parent': christmas('believe' if name == 'christmas_miracle' else 'root'),
                       'display': {'title': title, 'description': desc, 'icon': {'id': christmas(row['icon'])},
                                   'announce_to_chat': name in ('believe', 'christmas_miracle')},
                       'criteria': {}}
                for key, recipes in goals:
                    adv['criteria'][key] = {'trigger': 'minecraft:impossible'} if not recipes else {
                        'trigger': 'minecraft:recipe_crafted',
                        'conditions': {'recipes': [christmas(r) for r in recipes] if len(recipes) > 1 else christmas(recipes[0])}}
                if name in ('signed_sealed_delivered', 'on_the_naughty_list'):
                    adv['requirements'] = [list(adv['criteria'])]
            else:
                adv = read(DATA, f'advancement/{name}')
            if name == 'no_peeking':
                adv['criteria']['open_present']['conditions']['location']['blocks'] = [
                    christmas(block) for block in [*PRESENTS, 'golden_present']]
            if name == 'root':
                obtainable = [christmas(item) for date in calendar for item in date['items'].split()
                              if (ASSET / f'items/{item}.json').exists()]
                adv['criteria']['festive_item']['conditions']['items'][0]['items'] = obtainable
            adv['criteria']['advent_day'] = {'trigger': 'xmasjolly26:advent_day', 'conditions': {'min_day': day}}
            requirements = [group for group in adv.get('requirements', [[key] for key in adv['criteria']])
                            if group != ['advent_day']]
            adv['requirements'] = [*requirements, ['advent_day']]
            write(DATA, f'advancement/{name}', adv)


def structure(version):
    def tag(kind, name, value):
        return bytes([kind]) + string(name) + value
    def string(value):
        data = value.encode()
        return struct.pack('>H', len(data)) + data
    def number(value):
        return struct.pack('>i', value)
    def list_tag(kind, values):
        return bytes([kind]) + number(len(values)) + b''.join(values)
    def compound(*values):
        return b''.join(values) + b'\0'
    positions = {}
    def block(x, y, z, name, properties=None):
        positions[(x, y, z)] = (ingredient(name), tuple(sorted((properties or {}).items())))
    for x in range(13):
        for z in range(13):
            block(x, 0, z, 'spruce_planks')
            at_wall = x in (0, 12) or z in (0, 12)
            for y in range(1, 5):
                door = z == 12 and x in (5, 6, 7) and y < 4
                divider = x == 6 and z <= 7 and z not in (3, 6)
                window = at_wall and y in (2, 3) and ((x in (3, 9)) or (z in (3, 9)))
                if door: continue
                if window: block(x, y, z, 'glass')
                elif x in (0, 12) and z in (0, 12): block(x, y, z, 'spruce_log')
                elif at_wall or divider: block(x, y, z, 'stripped_spruce_log' if y == 4 else 'spruce_planks')
            block(x, 5 + (1 if 3 <= x <= 9 else 0), z, 'dark_oak_planks')
            if (x + z) % 2 == 0: block(x, 6 + (1 if 3 <= x <= 9 else 0), z, 'snow')
    for x, y, z, name in [
        (2, 1, 2, christmas('toymakers_workbench')), (10, 1, 2, 'chest'), (4, 1, 3, 'barrel'),
        (8, 1, 3, christmas('gift_wrapper')), (2, 1, 8, christmas('fireplace_brick')), (2, 2, 8, christmas('chimney')),
        (2, 3, 8, christmas('chimney')), (10, 1, 9, christmas('golden_present')), (8, 4, 10, 'lantern'),
        (4, 4, 10, 'lantern'), (3, 4, 4, 'lantern'), (9, 4, 4, 'lantern')
    ]:
        block(x, y, z, name, {'hanging': 'true', 'waterlogged': 'false'} if name == 'lantern' else None)
    palette = list(dict.fromkeys(positions.values()))
    encoded_palette = [compound(tag(8, 'id', string(name)),
                                *( [tag(10, 'properties', compound(*(tag(8, key, string(val)) for key, val in props)))] if props else []))
                       for name, props in palette]
    entities = {'minecraft:chest': 'minecraft:chest', 'minecraft:barrel': 'minecraft:barrel',
                'xmasjolly26:golden_present': 'xmasjolly26:present', 'xmasjolly26:gift_wrapper': 'xmasjolly26:present'}
    encoded_blocks = []
    for pos, state in sorted(positions.items(), key=lambda item: (item[0][1], item[0][0], item[0][2])):
        fields = [tag(9, 'pos', list_tag(3, list(map(number, pos)))), tag(3, 'state', number(palette.index(state)))]
        if state[0] in entities: fields.append(tag(10, 'nbt', compound(tag(8, 'id', string(entities[state[0]])))))
        encoded_blocks.append(compound(*fields))
    dest = DATA / 'structure/north_pole_outpost.nbt'
    dest.parent.mkdir(parents=True, exist_ok=True)
    content = tag(10, '', compound(tag(3, 'DataVersion', number(version)),
                  tag(9, 'size', list_tag(3, [number(13), number(8), number(13)])),
                  tag(9, 'palette', list_tag(10, encoded_palette)), tag(9, 'blocks', list_tag(10, encoded_blocks)),
                  tag(9, 'entities', list_tag(10, []))))
    dest.write_bytes(gzip.compress(content, mtime=0))


def entities(calendar):
    write_mobs(ASSET / 'textures/entity')

    days = {name: day for day, row in enumerate(calendar, 1) for name in row['items'].split()}
    for name in ['elf', 'reindeer', 'krampus', 'krampus_rex']:
        path = f'loot_table/entities/{name}'
        if name == 'krampus_rex':
            table = {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries':
                     [{'type': 'minecraft:item', 'name': christmas('golden_bell')}]}]}
        else:
            table = read(DATA, path)
        if name == 'krampus' and all(entry.get('name') != christmas('cursed_coal')
                                     for pool in table['pools'] for entry in pool['entries']):
            table['pools'].append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': christmas('cursed_coal')}]})
        for pool in table['pools']:
            pool['condition'] = {'type': 'xmasjolly26:advent_day', 'min_day': days[name]}
        write(DATA, path, table)


def compass_assets():
    name = 'north_pole_compass'
    entries = []
    for tick in range(32):
        sprite = compass(tick)
        frame = f'{name}_{tick:02d}'
        sprite.save(ASSET / f'textures/item/{frame}.png')
        write(ASSET, f'models/item/{frame}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': christmas(f'item/{frame}')}})
        entries.append({'threshold': max(0, tick - .5), 'model': {'type': 'minecraft:model', 'model': christmas(f'item/{frame}')}})
    write(ASSET, f'items/{name}', {'model': {'type': 'minecraft:condition',
        'property': 'minecraft:has_component', 'component': 'minecraft:lodestone_tracker',
        'on_false': {'type': 'minecraft:model', 'model': christmas(f'item/{name}')},
        'on_true': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:compass',
                    'target': 'lodestone', 'scale': 32, 'entries': entries}}})


def armor_assets():
    for name, repair in [('cryo', christmas('cryo_ingot')), ('santa', 'minecraft:red_wool'),
                         ('antler', christmas('antler'))]:
        layers = {}
        for layer in ('humanoid', 'humanoid_leggings') if name != 'antler' else ('humanoid',):
            image = wearable(name, layer)
            path = ASSET / f'textures/entity/equipment/{layer}/{name}.png'
            path.parent.mkdir(parents=True, exist_ok=True)
            image.save(path)
            layers[layer] = [{'texture': christmas(name)}]
        write(ASSET, f'equipment/{name}', {'layers': layers})
        write(DATA, f'tags/item/repairs_{name}', {'values': [repair]})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('minecraft_client_jar', type=Path)
    args = parser.parse_args()
    calendar = read(ASSET, 'advent_calendar')
    with ZipFile(args.minecraft_client_jar) as vanilla:
        block_days = blocks(vanilla)
        structure(json.loads(vanilla.read('version.json'))['world_version'])
    for name in ICONS:
        icon(name)
    item_model('wrapping_paper', 'item/red_wrapping_paper')
    papers = []
    for color in ORNAMENT_GLASS:
        paper = f'{color}_wrapping_paper'
        dye = 'gold_ingot' if color == 'gold' else f'{color}_dye'
        present = 'golden_present' if color == 'gold' else f'{color}_present'
        papers.append(christmas(paper))
        recipe(paper, ['paper', 'paper', dye, christmas('frosted_sugar')], 4)
        recipe(present, [christmas(paper), christmas('ribbon'), 'chest'])
    write(DATA, 'tags/item/wrapping_papers', {'values': papers + [christmas('wrapping_paper')]})
    for name, (materials, count) in RECIPES.items():
        recipe(name, materials, count)
    for name, (pattern, key, count) in SHAPED.items():
        shaped(name, pattern, key, count)
    write(DATA, 'tags/item/frosting_ice', {'values': ['minecraft:ice', 'minecraft:snowball']})
    write(DATA, 'tags/item/repairs_frost_sword', {'replace': False,
          'values': [christmas('krampus_chain'), christmas('cryo_ingot')]})
    write(DATA, 'recipe/peppermint_shard', {'type': 'minecraft:smelting', 'experience': .2, 'cookingtime': 120,
          'ingredient': christmas('peppermint_crystal'), 'result': {'id': christmas('peppermint_shard')}})
    write(DATA, 'recipe/frostbite_potion', {'type': 'minecraft:brewing', 'input': {'item': 'minecraft:potion',
          'potion_contents': {'potions': 'minecraft:awkward'}}, 'reagent': {'item': christmas('cursed_coal')},
          'output': {'id': christmas('frostbite_potion')}})

    for name, day in block_days.items():
        loot(name, 'peppermint_crystal' if name == 'peppermint_ore' else name, day, name.endswith('_ore'))
    door = read(DATA, 'loot_table/blocks/gingerbread_door')
    door['pools'][0]['condition']['terms'].append({'type': 'minecraft:match_block',
                                                 'blocks': christmas('gingerbread_door'), 'state': {'half': 'lower'}})
    write(DATA, 'loot_table/blocks/gingerbread_door', door)

    for tag, additions in {
        'mineable/pickaxe': ['peppermint_ore', 'permafrost_ore', 'fireplace_brick', 'chimney'],
        'needs_iron_tool': ['permafrost_ore'], 'mineable/axe': ['gingerbread_door', 'gingerbread_trapdoor', 'gingerbread_fence',
        'toymakers_workbench', 'gift_wrapper', 'golden_present'], 'fences': ['gingerbread_fence'],
        'wooden_fences': ['gingerbread_fence'], 'wooden_doors': ['gingerbread_door'],
        'wooden_trapdoors': ['gingerbread_trapdoor']
    }.items():
        path = f'tags/block/{tag}'
        previous = read(RES / 'data/minecraft', path) if (RES / 'data/minecraft' / f'{path}.json').exists() else {'values': []}
        previous['values'] = list(dict.fromkeys(previous['values'] + [christmas(name) for name in additions]))
        write(RES / 'data/minecraft', path, previous)
    advancements(calendar)
    entities(calendar)
    armor_assets()
    effect = ASSET / 'textures/mob_effect/cozy.png'
    effect.parent.mkdir(parents=True, exist_ok=True)
    cozy().save(effect)
    compass_assets()
    write(DATA, 'loot_table/chests/north_pole_outpost', {'type': 'minecraft:chest', 'pools': [
        {'rolls': 2, 'entries': [{'type': 'minecraft:item', 'name': christmas(name)}
                                for name in ['cryo_ingot', 'workshop_coin', 'golden_present']]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': christmas('stardust')}],
         'condition': {'type': 'minecraft:all_of', 'terms': [
             {'type': 'xmasjolly26:advent_day', 'min_day': 12},
             {'type': 'minecraft:random_chance', 'chance': .45}]}},
    ]})
    lang = read(ASSET, 'lang/en_us')
    labels = {'toymakers_workbench': 'Toymaker’s Workbench', 'gift_wrapper': 'Gift Wrapper',
              'gumdrop_block': 'Gumdrop Block', 'santa': 'Santa Claus', 'santa_hat': 'Santa’s Hat',
              'santa_coat': 'Santa’s Coat', 'santa_pants': 'Santa’s Pants', 'santa_boots': 'Santa’s Boots',
              'cryo_ingot': 'Cryo-Ingot', 'red_nose': 'Red-Nosed Reindeer',
              'starlight_carrot': 'Starlight Carrot'}
    for category, names in [('block', block_days), ('item', ICONS), ('entity', ['santa', 'nutcracker_sentinel',
                             'gingerbread_golem', 'krampus_rex'])]:
        for name in names:
            lang[f'{category}.xmasjolly26.{name}'] = labels.get(name, name.replace('_', ' ').title())
    lang.pop('gui.xmasjolly26.wrapper.change', None)
    lang['item.xmasjolly26.wrapping_paper'] = 'Red Wrapping Paper (Legacy)'
    lang['tag.item.xmasjolly26.wrapping_papers'] = 'Wrapping Papers'
    lang.update({'effect.xmasjolly26.cozy': 'Cozy', 'item.xmasjolly26.advent.locked': 'Unlocks Dec %s',
                 'item.xmasjolly26.present.recipient': 'For %s', 'tag.item.xmasjolly26.frosting_ice': 'Frosting Ice',
                 'tag.item.xmasjolly26.repairs_frost_sword': 'Frost Sword Repair Materials'})
    lang['entity.xmasjolly26.tinker_elf'] = 'Tinker Elf'
    lang['entity.xmasjolly26.baker_elf'] = 'Baker Elf'
    lang.update({
        "gui.xmasjolly26.wrapper.gifts": "Gift contents",
        "gui.xmasjolly26.wrapper.paper": "Paper",
        "gui.xmasjolly26.wrapper.result": "Present",
        "gui.xmasjolly26.wrapper.color": "Pick a paper",
        "gui.xmasjolly26.wrapper.name": "Optional name",
        "gui.xmasjolly26.wrapper.name_hint": "A username locks the gift to that player. Use spaces for a public label.",
        "gui.xmasjolly26.wrapper.wrap": "Wrap gift",
        "gui.xmasjolly26.wrapper.collect": "Take your gift!",
        "gui.xmasjolly26.wrapper.invalid": "Remove invalid item",
        "gui.xmasjolly26.wrapper.empty": "Add gifts to start",
        "gui.xmasjolly26.wrapper.need_paper": "Need wrap paper",
        "gui.xmasjolly26.wrapper.ready": "Uses 1 paper",
        "gui.xmasjolly26.wrapper.from_inventory": "Uses 1 from bag",
        "gui.xmasjolly26.wrapper.hint": "Shift-click to move"
    })
    lang['gui.xmasjolly26.catalyst'] = 'Catalyst'
    lang['item.xmasjolly26.workbench_recipe'] = 'Crafted at a Toymaker’s Workbench'
    write(ASSET, 'lang/en_us', lang)
    assert len(calendar) == 13 and all((ASSET / f'items/{row["icon"]}.json').exists() for row in calendar)


if __name__ == '__main__':
    main()
