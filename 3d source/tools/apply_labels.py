"""Writes the labels painted in Muscle Painter into the app model.
usage: python apply_labels.py <body.bin in> <repournal-muscles.json> <body.bin out>"""
import sys, json, base64, struct, numpy as np
b = bytearray(open(sys.argv[1], 'rb').read())
d = json.load(open(sys.argv[2], encoding='utf-8'))
_, ver, vc, ic, half = struct.unpack('<4sIIIf', bytes(b[:20]))
assert d['vertexCount'] == vc, 'labels were painted on a different model'
L = np.frombuffer(base64.b64decode(d['labels']), np.uint8); assert len(L) == vc and L.max() <= 18
off = 20 if ver < 3 else 24 + 16 * struct.unpack('<I', bytes(b[20:24]))[0]
rec = np.frombuffer(b, np.uint8, vc * 12, off).reshape(vc, 12).copy(); rec[:, 6] = L; rec[:, 7] = 0   # label; no groove lines
b[off:off + vc * 12] = rec.tobytes()
open(sys.argv[3], 'wb').write(b)
print('muscles painted:', int((np.bincount(L, minlength=19)[1:] > 0).sum()), 'of 18; vertices labelled', int((L > 0).sum()), 'of', vc)
