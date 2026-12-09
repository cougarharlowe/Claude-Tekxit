"""Project Bench textures, drawn from scratch (own art). Usage: tex2.py OUT_ASSETS_DIR"""
import sys, os, math
from PIL import Image

OUT = sys.argv[1]

def rgba(c, a=255):
    return (c[0], c[1], c[2], a)

def from_map(rows, pal):
    im = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == len(rows[0]), (y, row)
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), rgba(pal[ch]) if len(pal[ch]) == 3 else pal[ch])
    return im

def save(im, rel):
    p = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)

# ---- shared palette -------------------------------------------------------
P = {
    'K': (34, 37, 44),     # frame / outline
    'D': (66, 72, 82),     # steel dark
    'S': (100, 107, 118),  # steel
    'L': (138, 146, 158),  # steel light
    'H': (182, 190, 202),  # steel highlight
    'g': (16, 31, 42),     # glass
    'G': (26, 58, 74),     # glass grid line
    'a': (30, 92, 118),    # holo left face
    'b': (22, 66, 88),     # holo right face
    'c': (52, 160, 200),   # cyan dim
    'C': (96, 226, 255),   # cyan
    'W': (214, 250, 255),  # cyan white
    'r': (214, 52, 52),    # red point
    'R': (255, 130, 120),
    'u': (52, 82, 220),    # blue point
    'U': (130, 160, 255),
    'e': (70, 205, 90),    # green led
    'y': (150, 112, 40),   # brass dark
    'Y': (214, 170, 64),   # brass
    'Z': (246, 214, 120),  # brass light
}

# ---- bench top: steel rim, glass with grid, hologram cube; animated scan line ----
CUBE = [
    "....CC....",
    "..CCttCC..",
    "CCttttttCC",
    "CaccttccbC",
    "Caaaccbbb C".replace(' ', ''),
    "CaaacbbbbC",
    "CaaacbbbbC",
    "CCaacbbbCC",
    "..CCcbCC..",
    "....CC....",
]
P['t'] = (40, 118, 150)
P['a'] = (26, 80, 104)
P['b'] = (20, 56, 76)

def bench_top_frame(scan_y, glow):
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = P['K']
            elif y == 1 or x == 1:
                c = P['H'] if (x, y) != (1, 14) and (x, y) != (14, 1) else P['S']
            elif y == 14 or x == 14:
                c = P['D']
            else:
                c = P['G'] if (x % 3 == 0 or y % 3 == 0) else P['g']
            im.putpixel((x, y), rgba(c))
    # rivets in the rim corners
    for (x, y) in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        im.putpixel((x, y), rgba(P['L']))
    # hologram cube, centred in the glass (glass is 2..13)
    for cy, row in enumerate(CUBE):
        for cx, ch in enumerate(row):
            if ch == '.':
                continue
            c = P[ch]
            c = tuple(min(255, int(v * glow)) for v in c)
            im.putpixel((3 + cx, 3 + cy), rgba(c))
    # scan line: brightens one glass row
    if 2 <= scan_y <= 13:
        for x in range(2, 14):
            r, g, b, a = im.getpixel((x, scan_y))
            im.putpixel((x, scan_y), (min(255, r + 40), min(255, g + 70), min(255, b + 80), 255))
    return im

frames = []
N = 16
for i in range(N):
    scan = 2 + i if i < 12 else -1          # line sweeps down, then a short pause
    glow = 0.9 + 0.1 * math.sin(i / N * 2 * math.pi)
    frames.append(bench_top_frame(scan, glow))
strip = Image.new('RGBA', (16, 16 * N))
for i, f in enumerate(frames):
    strip.paste(f, (0, 16 * i))
save(strip, 'textures/blocks/project_bench_top.png')
with open(os.path.join(OUT, 'textures/blocks/project_bench_top.png.mcmeta'), 'w') as fh:
    fh.write('{\n  "animation": {\n    "frametime": 3\n  }\n}\n')

# ---- bench side: glass slab edge on top, steel casing with a blueprint screen and LEDs ----
SIDE = [
    "KKKKKKKKKKKKKKKK",
    "KCWCCCCCCCCCCCcK",
    "KcgggggggggggggK",
    "KKKKKKKKKKKKKKKK",
    "KHHHHHHHHHHHHHLK",
    "KHLSSSSSSSSSSLDK",
    "KHSKKKKKKKKKKSDK",
    "KHSKbbbbbbbbKSDK",
    "KHSKbVVVbbVbKSDK",
    "KHSKbVbVVVVbKSDK",
    "KHSKbVVVbbVbKSDK",
    "KHSKKKKKKKKKKSDK",
    "KHSSSSSSSSSSSSDK",
    "KHLSeSrSSSDDLSDK",
    "KLDDDDDDDDDDDDDK",
    "KKKKKKKKKKKKKKKK",
]
SP = dict(P)
SP['b'] = (30, 70, 150)
SP['V'] = (200, 222, 255)
save(from_map(SIDE, SP), 'textures/blocks/project_bench_side.png')

# ---- bench bottom: steel plate with cross brace and rivets ----
bot = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        if x in (0, 15) or y in (0, 15):
            c = P['K']
        elif x in (1, 14) or y in (1, 14):
            c = P['D']
        else:
            c = P['S']
            if x == y or x + y == 15:
                c = P['L']
            elif x == y + 1 or x + y == 16:
                c = P['D']
        bot.putpixel((x, y), rgba(c))
for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
    bot.putpixel((x, y), rgba(P['H']))
save(bot, 'textures/blocks/project_bench_bottom.png')

# ---- Surveyor's Tool: brass grip, steel shaft with red and blue point gems, cyan lens head ----
SURV = [
    "................",
    "..........KKKK..",
    ".........KLHHLK.",
    "........KLCWWCK.",
    "........KSCWCcK.",
    ".......KLScccDK.",
    "......KLSSDKKK..",
    ".....KLSrSK.....",
    "....KLSRrDK.....",
    "...KLSSSDK......",
    "..KLSuSDK.......",
    ".KZYSUuDK.......",
    "KZYyDDDK........",
    "KYyyK...........",
    "KyyK............",
    ".KK.............",
]
save(from_map(SURV, P), 'textures/items/surveyor.png')

# ---- blueprints: blue sheet with a folded corner ----
def sheet(drawing):
    B = {
        'K': (18, 38, 92), 'b': (36, 86, 170), 'B': (58, 116, 200), 'f': (120, 160, 225), 'F': (90, 130, 200),
        'W': (232, 242, 255), 'w': (170, 200, 245), 'Y': (214, 170, 64), 'y': (150, 112, 40), 'e': (70, 170, 80),
    }
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if y == 0 or y == 15 or x == 0 or x == 15:
                ch = '.'
            elif y == 1 or y == 14 or x == 1 or x == 14:
                ch = 'K'
            else:
                ch = 'B' if (x % 3 == 1 or y % 3 == 1) else 'b'
            row += ch
        rows.append(list(row))
    # folded corner bottom-right: cut corner, show the back of the sheet
    for y in range(11, 15):
        for x in range(11, 15):
            d = (x - 11) + (y - 11)
            if d > 4:
                rows[y][x] = '.'
            elif d == 4:
                rows[y][x] = 'K'
            elif d >= 3 or x == 11 or y == 11:
                rows[y][x] = 'K' if (x == 11 and y >= 11) or (y == 11 and x >= 11) else 'f'
            else:
                rows[y][x] = 'F' if d < 2 else 'f'
    rows[11][11] = 'K'
    for (x, y, ch) in drawing:
        rows[y][x] = ch
    return from_map([''.join(r) for r in rows], B)

save(sheet([]), 'textures/items/blank_blueprint.png')

# blueprint: white outline of a block build seen at an angle, with a dimension line
PLAN = []
ISO = [
    "....WW....",
    "..WW..WW..",
    "WW......WW",
    "W.WW..WW.W",
    "W...WW...W",
    "W...WW...W",
    "W...WW...W",
    "WW..WW..WW",
    "..WWWWWW..",
    "....WW....",
]
for y, row in enumerate(ISO):
    for x, ch in enumerate(row):
        if ch != '.':
            PLAN.append((3 + x, 2 + y, ch))
for x in range(3, 10):
    PLAN.append((x, 13, 'w'))
PLAN.append((3, 12, 'w')); PLAN.append((9, 12, 'w'))
save(sheet(PLAN), 'textures/items/blueprint.png')
print('ok')
