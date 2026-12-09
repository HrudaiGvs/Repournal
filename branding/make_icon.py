"""Builds the launcher icon from branding/repournal-logo.png: the white line mark becomes the adaptive-icon
foreground (white on transparent, anti-aliased edges kept) and the tile colour becomes the background.
usage: python make_icon.py <logo.png> <app/src/main/res>"""
import sys, os, numpy as np
from PIL import Image
im = np.asarray(Image.open(sys.argv[1]).convert('RGB')).astype(float)
coral = (im[..., 0] > 200) & (im[..., 1] < 90) & (im[..., 2] > 50) & (im[..., 2] < 140)
ys, xs = np.where(coral); tile = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
bg = np.median(tile[(tile[..., 1] < 90)], axis=0)
# coverage of white over the tile colour, from the green channel (white 255, tile ~45)
a = np.clip((tile[..., 1] - bg[1] - 6) / (255 - bg[1] - 6), 0, 1)
wy, wx = np.where(a > 0.5); m = 6
a = a[wy.min() - m:wy.max() + m + 1, wx.min() - m:wx.max() + m + 1]
glyph_frac = (wx.max() - wx.min()) / tile.shape[1]          # mark width relative to the tile (~0.61)
res = sys.argv[2]
for dens, scale in [('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)]:
    canvas = int(108 * scale); target = 72 * scale * glyph_frac  # the 72dp visible area plays the role of the tile
    h, w = a.shape; k = target / (w - 2 * m)
    g = Image.fromarray((a * 255).astype(np.uint8), 'L').resize((max(1, round(w * k)), max(1, round(h * k))), Image.LANCZOS)
    out = Image.new('RGBA', (canvas, canvas), (255, 255, 255, 0))
    white = Image.new('RGBA', g.size, (255, 255, 255, 255)); white.putalpha(g)
    out.alpha_composite(white, ((canvas - g.size[0]) // 2, (canvas - g.size[1]) // 2))
    d = os.path.join(res, f'mipmap-{dens}'); os.makedirs(d, exist_ok=True)
    out.save(os.path.join(d, 'ic_launcher_fg.png'), optimize=True)
print('background #%02X%02X%02X' % tuple(int(round(v)) for v in bg), 'mark width', round(glyph_frac, 3))
