"""python3 sheet.py cam out.jpg slugprefix...  contact sheet"""
import sys, glob, os
from PIL import Image, ImageDraw
cam, out = sys.argv[1:3]; W, H = 640, 410; fs = []
for s in sys.argv[3:]: fs += sorted(glob.glob(f"/home/user/cavern/rooms/pics/{s}*-{cam}.png"))
n = len(fs); c = 3 if n > 4 else 2; im = Image.new("RGB", (W * c, H * ((n + c - 1) // c)))
for i, f in enumerate(fs):
    a = Image.open(f).convert("RGB").resize((W, H), Image.LANCZOS); d = ImageDraw.Draw(a); d.text((8, 6), os.path.basename(f)[:-4], fill=(255, 255, 255)); im.paste(a, (W * (i % c), H * (i // c)))
im.save(out, quality=88); print(out, n)
