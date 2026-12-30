"""python3 join.py gb11 hero front in back : up to four pictures on one sheet"""
import sys
from PIL import Image
ims = [Image.open(f"/tmp/g-{sys.argv[1]}-{c}.jpg") for c in sys.argv[2:]]; w, h = ims[0].size; r = (len(ims) + 1) // 2
W = Image.new("RGB", (w * 2, h * r))
for i, im in enumerate(ims): W.paste(im, ((i % 2) * w, (i // 2) * h))
W.save("/tmp/q.jpg", quality=88)
