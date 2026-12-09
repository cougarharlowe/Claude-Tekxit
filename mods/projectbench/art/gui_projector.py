"""Projection Bench screen background (own art, vanilla style). Usage: gui_projector.py OUT.png"""
import sys
from PIL import Image, ImageDraw

W, H = 248, 180
im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
px = im.load()

BLACK = (0, 0, 0, 255)
WHITE = (255, 255, 255, 255)
SHADOW = (85, 85, 85, 255)
FILL = (198, 198, 198, 255)

# vanilla panel: black outline with rounded corners, 2 px white top/left, 2 px grey bottom/right
for y in range(H):
    for x in range(W):
        cut = min(x, W - 1 - x) + min(y, H - 1 - y)
        if (x < 3 or x > W - 4) and (y < 3 or y > H - 4):
            # corner zone
            dx = x if x < 3 else W - 1 - x
            dy = y if y < 3 else H - 1 - y
            if dx + dy < 2:
                continue
            if dx + dy == 2 or dx == 0 or dy == 0:
                px[x, y] = BLACK
                continue
        if x == 0 or y == 0 or x == W - 1 or y == H - 1:
            px[x, y] = BLACK
        elif x <= 2 and y < H - 3 or y <= 2 and x < W - 3:
            px[x, y] = WHITE
        elif x >= W - 3 or y >= H - 3:
            px[x, y] = SHADOW
        else:
            px[x, y] = FILL
# corner pixels where highlight meets shadow
for (x, y) in [(W - 3, 2), (2, H - 3), (W - 2, 1), (1, H - 2)]:
    px[x, y] = FILL

def inset(x0, y0, x1, y1, inner):
    """Sunken box like a vanilla slot: dark top/left, white bottom/right."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if x == x0 or y == y0:
                c = (55, 55, 55, 255)
            elif x == x1 - 1 or y == y1 - 1:
                c = WHITE
            else:
                c = inner(x, y)
            px[x, y] = c
    px[x1 - 1, y0] = (139, 139, 139, 255)
    px[x0, y1 - 1] = (139, 139, 139, 255)

def slot(x, y):
    inset(x - 1, y - 1, x + 17, y + 17, lambda a, b: (139, 139, 139, 255))

def glass(x0, y0):
    def f(x, y):
        gx, gy = x - x0, y - y0
        if gx % 8 == 0 or gy % 8 == 0:
            return (20, 41, 53, 255)
        return (16, 31, 42, 255)
    return f


inset(7, 19, 119, 164, glass(7, 19))
im.save(sys.argv[1])
print('ok')
