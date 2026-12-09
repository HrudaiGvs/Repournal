"""Per-vertex groove strength (0..1): how deep a crease the vertex sits in. Drives the white line-art."""
import sys, numpy as np, scipy.sparse as sp
d = np.load(sys.argv[1]); V = d['V'].astype(np.float64); F = d['F'].astype(np.int64)
n = len(V)
E = np.vstack([F[:, [0, 1]], F[:, [1, 2]], F[:, [2, 0]]]); E = np.vstack([E, E[:, ::-1]])
A = sp.csr_matrix((np.ones(len(E)), (E[:, 0], E[:, 1])), shape=(n, n)); A.data[:] = 1
deg = np.asarray(A.sum(1)).ravel()
T = V[F]; fn = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0])
print('signed volume', np.einsum('ij,ij->i', T[:, 0], np.cross(T[:, 1], T[:, 2])).sum() / 6)
N = np.zeros_like(V)
for k in range(3): np.add.at(N, F[:, k], fn)
N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-12
# multi-ring Laplacian: average position over k rings captures broad creases, not triangle noise
P = sp.diags(1 / deg) @ A
def conc(rings):
    M = V.copy()
    for _ in range(rings): M = P @ M
    return ((M - V) * N).sum(1)
c = conc(2)
bg = c.copy()
for _ in range(10): bg = P @ bg
c = c - bg                                      # band-pass: crease relative to its neighbourhood
c = np.clip(c, 0, None)
c /= np.percentile(c, 96) + 1e-12
g = np.clip(c, 0, 1)
g = (P @ g + g) / 2
np.save(sys.argv[2], g.astype(np.float32))
print('pct', [round(float(np.percentile(g, q)), 3) for q in (50, 75, 85, 90, 95, 98)])
