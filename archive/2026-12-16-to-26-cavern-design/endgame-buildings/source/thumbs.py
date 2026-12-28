from PIL import Image
import glob
f = sorted(glob.glob("/home/user/cavern/grand/web/img/gb*-hero.webp")); W, H = 336, 226; im = Image.new("RGB", (W, H * len(f)))
for i, p in enumerate(f):
    a = Image.open(p).convert("RGB").resize((357, H), Image.LANCZOS).crop((10, 0, 10 + W, H)); bg = a.getpixel((2, 2)); a.paste(bg, (0, 0, W, 4)); a.paste(bg, (0, H - 4, W, H)); im.paste(a, (0, H * i))
im.save("/home/user/cavern/grand/web/img/thumbs.webp", quality=76, method=6); print(len(f), im.size)
