"""Builds 'Muscle Painter.html': a self-contained page with the app's body model, the Z-Anatomy
reference model and an automatic first guess at the markings embedded.
usage: python make_painter.py <body.bin> <reference body.bin> <auto labels .json> <out.html>"""
import sys, json, base64, pathlib
here = pathlib.Path(__file__).parent
html = (here / 'painter_template.html').read_text(encoding='utf-8')
b64 = lambda p: base64.b64encode(open(p, 'rb').read()).decode()
auto = json.load(open(sys.argv[3]))['labels']
html = html.replace('__BODY_B64__', b64(sys.argv[1])).replace('__REF_B64__', b64(sys.argv[2])).replace('__AUTO_B64__', auto)
pathlib.Path(sys.argv[4]).write_text(html, encoding='utf-8')
print('wrote', sys.argv[4])
