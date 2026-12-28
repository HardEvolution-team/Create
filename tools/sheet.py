"""Puts screenshots side by side: sheet.py out.png name name ..."""
import os, sys
from PIL import Image
D = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'run', 'client', 'screenshots')
im = [Image.open(os.path.join(D, n + '.png')).convert('RGB') for n in sys.argv[2:]]
w = 900; im = [i.resize((w, i.height * w // i.width), Image.LANCZOS) for i in im]
h = im[0].height; o = Image.new('RGB', (w * 2, h * ((len(im) + 1) // 2)))
for k, i in enumerate(im): o.paste(i, (k % 2 * w, k // 2 * h))
o.save(sys.argv[1])
