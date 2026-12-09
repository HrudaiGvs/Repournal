"""Writes body.bin (version 2, shared vertices):
  'BODY' u32 version=2 u32 vertexCount u32 indexCount f32 half
  vertexCount * 12-byte records: i16 x,y,z (pos/half*32767) ; u8 muscle (0 none, else Muscle.ordinal+1) ; u8 groove (crease depth, line-art) ; i8 nx,ny,nz ; pad
  indexCount * u16
"""
import sys, struct, numpy as np
d = np.load(sys.argv[1]); V = d['V'].astype(np.float64); F = d['F'].astype(np.int64)
L = np.load(sys.argv[2])['L'].astype(np.uint8)
G = np.load(sys.argv[4]) if len(sys.argv) > 4 else np.zeros(len(V))
V -= (V.min(0) + V.max(0)) / 2
V /= (V[:, 1].max() - V[:, 1].min()) / 2          # height spans -1..1
T = V[F]; fn = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0])
N = np.zeros_like(V)
for k in range(3): np.add.at(N, F[:, k], fn)
N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-12
assert len(V) < 65536
half = np.abs(V).max()
rec = np.zeros(len(V), dtype=[('p', '<i2', 3), ('l', 'u1'), ('_a', 'u1'), ('n', 'i1', 3), ('_b', 'u1')])
rec['p'] = np.round(V / half * 32767); rec['n'] = np.round(N * 127); rec['l'] = L; rec['_a'] = np.round(np.clip(G, 0, 1) * 255)
with open(sys.argv[3], 'wb') as f:
    f.write(b'BODY'); f.write(struct.pack('<IIIf', 2, len(V), F.size, half))
    f.write(rec.tobytes()); f.write(F.astype('<u2').tobytes())
print('verts', len(V), 'tris', len(F), 'bytes', 20 + rec.nbytes + F.size * 2)
