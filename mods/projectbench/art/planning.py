"""Planning Bench, Simulation Station and Planning Document textures, drawn from scratch (own art).
The look follows the refinery map page: a dark sheet with a faint grid, machines as white boxes,
pipes in the colour of what they carry, the bottleneck in red.
Usage: python3 art/planning.py src/main/resources/assets/projectbench"""
import sys, os
from PIL import Image

OUT = sys.argv[1]


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def save(im, rel):
    p = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def hexc(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


# The page's palette (artifact dark theme) plus wood and steel.
C = {
    'bg': hexc(0x131415), 'card': hexc(0x1C1D1F), 'grid': hexc(0x2A2C30), 'rule': hexc(0x34363B),
    'ink': hexc(0xECEBE6), 'soft': hexc(0xA9A69E), 'red': hexc(0xD62828), 'grow': hexc(0x7B4FD6),
    'heat': hexc(0xFF9F1C), 'hot': hexc(0xE03131), 'oil': hexc(0x3A3A3A), 'fuel': hexc(0xE8D44D),
    'water': hexc(0x3F76E4), 'engine': hexc(0x7D8894),
    'wk': (58, 38, 20), 'wd': (96, 66, 36), 'w': (134, 96, 54), 'wl': (168, 126, 76), 'wh': (196, 156, 100),
    'K': (34, 37, 44), 'D': (66, 72, 82), 'S': (100, 107, 118), 'L': (138, 146, 158), 'H': (182, 190, 202),
    'c': (52, 160, 200), 'C': (96, 226, 255), 'W': (214, 250, 255), 'g': (16, 31, 42),
    'y': (150, 112, 40), 'Y': (214, 170, 64), 'Z': (246, 214, 120),
}


def canvas(fill=None):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    if fill:
        for y in range(16):
            for x in range(16):
                im.putpixel((x, y), rgba(C[fill]))
    return im


def px(im, x, y, key):
    im.putpixel((x, y), rgba(C[key]))


def box(im, x0, y0, x1, y1, edge, fill=None):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x in (x0, x1) or y in (y0, y1):
                px(im, x, y, edge)
            elif fill:
                px(im, x, y, fill)


def hline(im, x0, x1, y, key):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        px(im, x, y, key)


def vline(im, x, y0, y1, key):
    for y in range(min(y0, y1), max(y0, y1) + 1):
        px(im, x, y, key)


def sheet_map(im, ox, oy, w, h):
    """A little plan like the page: dark sheet, grid, three machines, coloured pipes, one red."""
    for y in range(oy, oy + h):
        for x in range(ox, ox + w):
            on_grid = (x - ox) % 4 == 0 or (y - oy) % 4 == 0
            px(im, x, y, 'grid' if on_grid else 'bg')
    # scale the 12x12 drawing to the sheet
    sx = (w - 3) / 12.0
    sy = (h - 3) / 12.0

    def X(v):
        return ox + 1 + int(v * sx)

    def Y(v):
        return oy + 1 + int(v * sy)

    # pipes first, machines on top
    hline(im, X(3), X(8), Y(2), 'heat')          # heater -> distiller: hot oil
    vline(im, X(1.5), Y(4), Y(8), 'grow')         # heater -> tank below
    hline(im, X(5), X(9.5), Y(9.5), 'fuel')       # tank -> engine
    vline(im, X(9.5), Y(5), Y(9.5), 'fuel')
    box(im, X(0.5), Y(0.5), X(3), Y(3.5), 'ink', 'card')       # heat exchanger
    box(im, X(8), Y(0.5), X(11), Y(4), 'red', 'card')          # distiller: the bottleneck
    box(im, X(0.5), Y(8), X(4.5), Y(11), 'water', 'card')      # tank
    box(im, X(7.5), Y(10), X(11), Y(11.5), 'ink', 'engine')    # engine


# ---- Planning Document (item): a clipboard with the little plan on it, brass clip on top ----
doc = canvas()
box(doc, 1, 2, 14, 15, 'wk', 'w')
for y in range(3, 15):
    px(doc, 2, y, 'wl')
    px(doc, 13, y, 'wd')
hline(doc, 2, 13, 14, 'wd')
for y in range(4, 14):
    for x in range(3, 13):
        px(doc, x, y, 'grid' if (x + y) % 4 == 0 else 'bg')
hline(doc, 6, 9, 6, 'heat')          # heater -> distiller
vline(doc, 4, 8, 9, 'grow')          # heater -> tank
hline(doc, 6, 10, 12, 'fuel')        # tank -> distiller
vline(doc, 10, 8, 12, 'fuel')
box(doc, 3, 4, 6, 7, 'ink', 'card')     # heat exchanger
box(doc, 9, 4, 12, 7, 'red', 'card')    # distiller, the bottleneck
box(doc, 3, 10, 6, 13, 'water', 'card') # tank
box(doc, 5, 1, 10, 3, 'y', 'Y')
hline(doc, 6, 9, 1, 'Z')
px(doc, 7, 0, 'y')
px(doc, 8, 0, 'y')
save(doc, 'textures/items/planning_document.png')

# ---- Planning Bench: drafting table ----
# top of the board: dark drawing board in a wooden frame
top = canvas('wd')
box(top, 0, 0, 15, 15, 'wk')
for i in range(1, 15):
    px(top, i, 1, 'wl')
    px(top, 1, i, 'wl')
    px(top, i, 14, 'wk')
    px(top, 14, i, 'wk')
for y in range(2, 14):
    for x in range(2, 14):
        px(top, x, y, 'rule' if (x + y) % 7 == 0 else 'card')
# a brass ruler along the bottom edge
hline(top, 2, 13, 13, 'Y')
for x in range(2, 14, 2):
    px(top, x, 13, 'y')
save(top, 'textures/blocks/planning_bench_top.png')

# the plan sheet laid on the board when a document is on the bench
paper = canvas()
sheet_map(paper, 0, 0, 16, 16)
box(paper, 0, 0, 15, 15, 'rule')
save(paper, 'textures/blocks/planning_bench_paper.png')

# wood for legs, edges and the underside: planks with grain
wood = canvas('w')
for y in range(16):
    for x in range(16):
        if y % 4 == 3:
            px(wood, x, y, 'wd')
        elif (x * 7 + y * 3) % 11 == 0:
            px(wood, x, y, 'wl')
        elif (x * 5 + y) % 13 == 0:
            px(wood, x, y, 'wd')
for y in range(16):
    px(wood, 0, y, 'wk') if y % 8 == 0 else None
save(wood, 'textures/blocks/planning_bench_wood.png')

# ---- Simulation Station: steel case, cyan lens grid on top, vents on the sides ----
st_top = canvas('S')
box(st_top, 0, 0, 15, 15, 'K')
for i in range(1, 15):
    px(st_top, i, 1, 'H')
    px(st_top, 1, i, 'H')
    px(st_top, i, 14, 'D')
    px(st_top, 14, i, 'D')
for y in range(3, 13):
    for x in range(3, 13):
        d = abs(x - 7.5) + abs(y - 7.5)
        if d <= 5:
            px(st_top, x, y, 'c' if (x + y) % 2 == 0 else 'g')
        if d <= 2.5:
            px(st_top, x, y, 'C')
        if d <= 1:
            px(st_top, x, y, 'W')
for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
    px(st_top, x, y, 'L')
save(st_top, 'textures/blocks/simulation_station_top.png')

st_side = canvas('S')
# the station is 12 pixels tall, so the side is drawn on rows 4-15 (model uv 0,4,16,16)
box(st_side, 0, 4, 15, 15, 'K')
hline(st_side, 1, 14, 5, 'H')
hline(st_side, 1, 14, 14, 'D')
for x in range(2, 14):
    for y in (9, 11):
        px(st_side, x, y, 'g')
        px(st_side, x, y + 1, 'D')
# a strip of the page's colours: the flow
for i, k in enumerate(['heat', 'heat', 'grow', 'grow', 'fuel', 'fuel', 'water', 'water', 'red', 'red', 'C', 'C']):
    px(st_side, 2 + i, 7, k)
save(st_side, 'textures/blocks/simulation_station_side.png')
print('ok')
