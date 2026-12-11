"""Original armor icons and worn textures. Dots leave the underlying skin visible."""
from PIL import Image, ImageDraw

CRYO = dict(K='#18283f', D='#263e60', B='#355c84', M='#4793b3',
            I='#79cee0', L='#b4f2f4', W='#ebfffa')
SANTA = dict(K='#302130', D='#65152c', B='#91223c', R='#b92f46',
             H='#e04d58', V='#fa7775', S='#a9989b', C='#e9d8c1',
             W='#fff2d9', G='#c78b37', Y='#ffdc7b',
             P='#28604c', M='#74b178', A='#484052', J='#665967')
ANTLER = dict(K='#362637', D='#654233', B='#916044', T='#bc885e',
              C='#e4b187', S='#ffdbad', G='#bc7535', Y='#ecae54',
              W='#fff2b1', P='#317766', M='#87deaa')

ARMOR_ICONS = {
    'santa_hat': (SANTA, (
        '................', '.......KKKK.....', '.....KKRHHHKK...',
        '....KRHVHRRBBK..', '...KRHHHRBKKBK..', '...KHHHRK.KKCKK.',
        '..KRHRBK..KWWCK.', '..KRRBBK..KWCSK.', '..KRBBBK...KKK..',
        '..KWRBBBK.......', '.KWWWWWCSK......', '.KWWWCWWCK......',
        '.KCSCWCCSK......', '..KKKKKKK.......',
    )),
    'santa_coat': (SANTA, (
        '................', '....KK....KK....', '..KKCWK..KWCKK..',
        '..KHRCWKKWCBRK..', '.KHHBRCWCBRBRBK.', '.KHRBRCWCRRDRBK.',
        '.KRRDRCWCRBDRBK.', '.KWCDBWCCBBDCSK.', '..KKKKGYYKKKKK..',
        '....KDGKKGDK....', '....KKGGGGKK....', '....KBCWCRBK....',
        '....KWCCWCSK....', '....KKKKKKKK....',
    )),
    'santa_pants': (SANTA, (
        '................', '..KKKKKKKKKKKK..', '..KHHHRRRHHRBK..',
        '..KHRRBDDBRRDK..', '..KHRRBDDBHRDK..', '..KHRRBKKBRRDK..',
        '..KHRDK..KHRDK..', '..KRRDK..KRRDK..', '..KRRDK..KRRDK..',
        '..KRBK....KRBK..', '..KHBK....KRBK..', '..KBDK....KBDK..',
        '..KKKK....KKKK..', '................',
    )),
    'santa_boots': (SANTA, (
        '................', '................', '...KKKK..KKKK...',
        '...KWWK..KWWK...', '...KWCK..KCWK...', '...KJAK..KAJK...',
        '...KYGK..KGYK...', '...KAKK..KKAK...', '..KJAAK..KAAJK..',
        '.KJAJAK..KAJAJK.', '.KAAAAK..KAAAAK.', '.KKKKK....KKKKK.',
        '................', '................',
    )),
    'antler_crown': (ANTLER, (
        '................', '.KK..........KK.', '.KSK........KSK.',
        '.KCK.KK..KK.KCK.', '.KCTKTK..KTKTCK.', '..KTCTK..KTCTK..',
        '..KBTK....KTBK..', '...KTK.KK.KTK...', '...KBKKYYKKBK...',
        '..KYYYWMMWYYYK..', '..KWYYMMPMYYGK..', '..KGYGYMPYGYGK..',
        '...KKGGYYGGKK...', '.....KKKKKK.....',
    )),
    'cryo_helmet': (CRYO, (
        '................', '.....KKKKKK.....', '...KKMIWWBMKK...',
        '..KWLIILWBBDMK..', '..KMIILLWMBDBK..', '.KWLILMMIMBDMIK.',
        '.KILMIBBIBBDMDK.', '.KMIKKKKKKKKMDK.', '.KLBK......KIBK.',
        '.KIBK......KMBK.', '..KMWK....KIMK..', '..KIBK....KMBK..',
        '...KK......KK...', '................',
    )),
    'cryo_chestplate': (CRYO, (
        '................', '...KK......KK...', '..KWIK....KIMK..',
        '.KWLMMKKKKMIMBK.', 'KILMIILLLLMMIMBK', 'KMBIMLBWWBLMBMDK',
        '.KKKBBWLLWBBKKK.', '...KBBMLLMBDK...', '...KMMDWWDMBK...',
        '...KILMBBDMDK...', '...KBMIIMBBDK...', '...KDBBDBBDDK...',
        '...KMMBDDMMK....', '....KKKKKKKK....',
    )),
    'cryo_leggings': (CRYO, (
        '................', '..KKKKKKKKKKKK..', '..KWLLIWWIMIBK..',
        '..KMIIIBBMMBDK..', '..KMLMBBBBMMDK..', '..KIBDBKKDBIBK..',
        '..KMBIK..KMBMK..', '..KLIMK..KIMMK..', '..KWLMK..KWLBK..',
        '..KLMKK..KKMDK..', '..KIBK....KIBK..', '..KMBK....KMBK..',
        '...KKK....KKK...', '................',
    )),
    'cryo_boots': (CRYO, (
        '................', '................', '....KK....KK....',
        '...KLIK..KMIK...', '...KLWK..KLWK...', '...KLMK..KIMK...',
        '...KIMK..KMIBK..', '...KMBK..KMIBK..', '..KILMK..KLIMK..',
        '.KILMMK..KMLIMK.', '.KMMDBK..KBMMBK.', '.KKKKK....KKKKK.',
        '................', '................',
    )),
}


def paint(draw, palette, x, y, *rows):
    for dy, row in enumerate(rows):
        for dx, color in enumerate(row):
            if color != '.':
                draw.point((x + dx, y + dy), fill=palette[color])


def armor_icon(name):
    palette, rows = ARMOR_ICONS[name]
    image = Image.new('RGBA', (16, 16))
    assert all(len(row) == image.width for row in rows)
    paint(ImageDraw.Draw(image), palette, 0, 1, *rows)
    return image


def cuboid(draw, palette, u, v, width, height, depth, colors):
    """Fill the top, bottom, west, front, east and back of a standard box UV."""
    faces = (
        (u + depth, v, width, depth), (u + depth + width, v, width, depth),
        (u, v + depth, depth, height), (u + depth, v + depth, width, height),
        (u + depth + width, v + depth, depth, height),
        (u + depth * 2 + width, v + depth, width, height),
    )
    for (x, y, w, h), color in zip(faces, colors, strict=True):
        if color != '.':
            draw.rectangle((x, y, x + w - 1, y + h - 1), fill=palette[color])


def santa_hat(d):
    # Custom headwear boxes follow the UVs in FestiveHeadwear.java.
    cuboid(d, SANTA, 0, 0, 8, 2, 8, 'CSCWSC')
    for face, top, bottom in (
        (0, 'CWWWCWCC', 'CSCCSCCS'), (8, 'WWCWWWCW', 'CWCCSCWC'),
        (16, 'CWCWWCWC', 'SCCSCCSC'), (24, 'CWCWCWWC', 'CSCCSCSC'),
    ):
        paint(d, SANTA, face, 8, top, bottom)
    paint(d, SANTA, 9, 7, 'PMPR')
    paint(d, SANTA, 9, 8, 'MPRC')
    cuboid(d, SANTA, 32, 0, 7, 3, 7, 'RDBHBR')
    paint(d, SANTA, 39, 7, 'HVVRRBB', 'HVRRRBD', 'HHRRBRB')
    cuboid(d, SANTA, 0, 10, 4, 2, 4, 'HDBRBR')
    paint(d, SANTA, 4, 14, 'HVHB', 'HRBD')
    cuboid(d, SANTA, 52, 10, 3, 3, 3, 'RDBHBB')
    # Keep the pom-pom clear of the boot faces at x=0–15, y=20–31.
    cuboid(d, SANTA, 56, 16, 2, 2, 2, 'WSCWCS')
    paint(d, SANTA, 58, 18, 'WW', 'CS')


def santa_coat(d):
    cuboid(d, SANTA, 16, 16, 8, 12, 4, 'BDRRDB')
    cuboid(d, SANTA, 40, 16, 4, 12, 4, 'HDBRRB')
    paint(d, SANTA, 20, 20,
          'WCRRRRCW', 'HWCCWCRH', 'HRRWCBRR', 'HRRYCRRB',
          'RRBWCRBR', 'RBRYCRBR', 'RRRWCBRD', 'KKGYYGKK',
          'KKYDDGKK', 'BBGGGGBD', 'WCWCCWWC', 'CSCCSCCS')
    paint(d, SANTA, 32, 20,
          'RHRRBRBD', 'BRHHHRBD', 'BRRHRBDD', 'BRRGRRBD',
          'BRGYGRBD', 'BRRGRRDD', 'DBRHRBDD', 'KKKKKKKK',
          'DKKKKKKD', 'DBBBRBDD', 'CWCWCCWC', 'SCCSCCSS')
    for x in (16, 28):
        paint(d, SANTA, x, 20,
              'RRBD', 'HRBD', 'RRDB', 'BRRD', 'BRBD', 'BRBD',
              'RBBD', 'KKKK', 'KKKK', 'BRBD', 'CWWC', 'SCCS')
    for x, shoulder, fold in ((40, 'RHHB', 'RBRD'), (44, 'HVHR', 'RRBD'),
                              (48, 'RHHB', 'RBRD'), (52, 'RHRB', 'BRBD')):
        paint(d, SANTA, x, 20, shoulder, 'HRRB', 'RRDB', 'HRBD',
              fold, 'RRDB', 'RRBD', 'BRBD', 'HRBB', 'CWCW', 'WCCW', 'CSSC')
    paint(d, SANTA, 44, 16, 'HHHR', 'HVHR', 'RRRB', 'BRRR')
    paint(d, SANTA, 48, 16, 'WCCW', 'CCSC', 'WCCC', 'CCWS')


def santa_pants(d):
    cuboid(d, SANTA, 16, 16, 8, 4, 4, 'BDRBRD')
    paint(d, SANTA, 20, 20, 'BRHRRHRB', 'HRRDDRRB', 'HRRBBRRB', 'BRRBBRRD')
    paint(d, SANTA, 32, 20, 'RBBDBBRB', 'BBRDBRBD', 'BRBDBBBD', 'BRBDBBBD')
    for x, seam, fold in ((0, 'HRBD', 'RBRD'), (4, 'HRRB', 'RHRB'),
                          (8, 'RRHD', 'BRRB'), (12, 'BRBD', 'RBRD')):
        paint(d, SANTA, x, 20, seam, fold, 'BRBD', seam, 'BRRB', 'BBBB',
              'BBBB', 'BRBD', 'RRBD', 'BRBD', 'RRBD', 'BBDD')


def santa_boots(d):
    d.rectangle((8, 16, 11, 19), fill=SANTA['K'])
    for x, fur, strap, vamp in ((0, 'CWCS', 'KKYG', 'AJAK'), (4, 'WWCW', 'KYGK', 'JAAK'),
                                (8, 'CWWC', 'KKKK', 'AAAK'), (12, 'CSWC', 'KKKK', 'AAKK')):
        paint(d, SANTA, x, 25, 'BBBB', fur, 'CCSS', strap, 'AAAK', vamp, 'KKKK')


def antler_crown(d):
    cuboid(d, ANTLER, 0, 0, 8, 1, 8, '..YGYY')
    paint(d, ANTLER, 8, 8, 'WYYMMYYW')
    paint(d, ANTLER, 24, 8, 'YGGWWGGY')
    cuboid(d, ANTLER, 32, 0, 2, 4, 2, 'CDBTBB')
    paint(d, ANTLER, 34, 2, 'ST', 'CT', 'TB', 'CB')
    cuboid(d, ANTLER, 40, 0, 1, 4, 2, 'SDTCTB')
    paint(d, ANTLER, 42, 2, 'S', 'C', 'T', 'B')
    cuboid(d, ANTLER, 46, 0, 1, 3, 1, 'SDTCTB')
    cuboid(d, ANTLER, 50, 0, 2, 1, 2, 'CDBTBB')
    cuboid(d, ANTLER, 58, 0, 2, 2, 1, 'WYGMGP')
    paint(d, ANTLER, 59, 1, 'WM', 'MP')


def cryo_outer(d):
    cuboid(d, CRYO, 0, 0, 8, 8, 8, 'MDMBBD')
    paint(d, CRYO, 8, 0,
          'MILLMIIB', 'ILWLILMB', 'MLWLIMBD', 'MMLWLMBD',
          'BIMLWLMB', 'BMMILMBD', 'MIMMMBBD', 'MBBMBDDB')
    paint(d, CRYO, 8, 8,
          'MIMMIMMB', 'ILLWLIMB', 'LILWLMMD', 'LIMWIMBI',
          'MIKKKKIB', 'MK....KB', 'IB....MB', 'BK....DK')
    d.rectangle((10, 13, 13, 15), fill=(0, 0, 0, 0))
    for x, shine in ((0, 'LIMLMBBD'), (16, 'ILMLMBBD'), (24, 'MIILMBDD')):
        paint(d, CRYO, x, 8, 'MMIIMMBB', shine, 'ILIMBMMB', 'IMMBMMBD',
              'BMMDDMBD', 'IMDDMMBK', 'MMBIBDDK', 'BDMBDDKK')

    cuboid(d, CRYO, 16, 16, 8, 12, 4, 'MDMBBD')
    paint(d, CRYO, 20, 20,
          'LKBBBBKI', 'ILMBBMMI', 'MILWWLMB', 'BMMLLIMD',
          'DBMLLMDK', 'MBMWWMBD', 'IMBDDBMB', 'BMIMBMBD',
          'DMBDDBDK', 'BBMLLMBD', 'DBBMMBDD', 'KMMDDMMK')
    paint(d, CRYO, 32, 20,
          'LMBBBBMI', 'BILLILMB', 'DBMIMBDK', 'KDLWLDKD',
          'DBMLLBDK', 'DBMLMBDK', 'DBMIMBDK', 'DBMMBBDK',
          'DBBDDBDK', 'DBMIIMDK', 'KDBBBBDK', 'KMMDDMMK')
    for x in (16, 28):
        paint(d, CRYO, x, 20, 'MIIB', 'IMMB', 'BIMD', 'DBMD', 'BDDK', 'DIMB',
              'BMMK', 'IBDK', 'MMBK', 'DBMD', 'DDDK', 'MMDK')
    cuboid(d, CRYO, 40, 16, 4, 12, 4, 'IDMBBD')
    for x, facet in ((40, 'ILMB'), (44, 'WLIM'), (48, 'LIIM'), (52, 'ILMD')):
        paint(d, CRYO, x, 20, 'MIIM', facet, 'ILMB', 'LMBD', 'MBDK', 'BDDK',
              'MBMD', 'MILB', 'ILMB', 'MMBD', 'IBDK', 'MMBK')
    paint(d, CRYO, 44, 16, 'IILM', 'LWWI', 'WLIM', 'IIMB')

    # Boots occupy the bottom six rows of the shared outer leg UV.
    d.rectangle((8, 16, 11, 19), fill=CRYO['K'])
    for x, shaft, toe in ((0, 'IMBD', 'MIBD'), (4, 'WLMB', 'ILLM'),
                          (8, 'IMBD', 'MIBD'), (12, 'MMBD', 'MBBD')):
        paint(d, CRYO, x, 26, 'BBBB', shaft, 'IMBD', toe, 'MMBD', 'DDKK')


def cryo_leggings(d):
    cuboid(d, CRYO, 16, 16, 8, 4, 4, 'BDMBBD')
    paint(d, CRYO, 20, 20, 'ILMWWMLI', 'MMBLLBMM', 'BDDBBDDB', 'KKKDDKKK')
    paint(d, CRYO, 32, 20, 'IMMLLMMI', 'MBDDDBMM', 'BDDBBDDB', 'KKKDDKKK')
    for x, seam, knee in ((0, 'BMMD', 'IMBD'), (4, 'MLMB', 'WLIM'),
                          (8, 'IMMB', 'LWIM'), (12, 'BMMD', 'IMBD')):
        paint(d, CRYO, x, 20, 'MMIB', 'BMMB', 'BDDK', seam,
              knee, 'BBBB', 'BBBB', 'ILMB', 'MBBD', 'DBDK', 'DBBK', 'MMBK')


def wearable(name, layer):
    image = Image.new('RGBA', (64, 32))
    draw = ImageDraw.Draw(image)
    if name == 'santa' and layer == 'humanoid_leggings':
        santa_pants(draw)
    elif name == 'santa':
        santa_hat(draw)
        santa_coat(draw)
        santa_boots(draw)
        assert image.getchannel('A').crop((0, 20, 16, 25)).getbbox() is None
    elif name == 'antler':
        antler_crown(draw)
    elif layer == 'humanoid_leggings':
        cryo_leggings(draw)
    else:
        cryo_outer(draw)
    return image
