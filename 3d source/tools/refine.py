"""Snap rule-based muscle labels to the sculpt's grooves (seeded watershed on concavity)."""
import sys, heapq, numpy as np, scipy.sparse as sp
d = np.load(sys.argv[1]); V = d['V'].astype(np.float64); F = d['F'].astype(np.int64)
L0 = np.load(sys.argv[2])['L'].astype(np.int16)
erode = int(sys.argv[4]) if len(sys.argv) > 4 else 4
alpha = float(sys.argv[5]) if len(sys.argv) > 5 else 40.0
n = len(V)
E = np.vstack([F[:, [0, 1]], F[:, [1, 2]], F[:, [2, 0]]]); E = np.vstack([E, E[:, ::-1]])
A = sp.csr_matrix((np.ones(len(E)), (E[:, 0], E[:, 1])), shape=(n, n)); A.data[:] = 1
deg = np.asarray(A.sum(1)).ravel()
T = V[F]; fn = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0])
N = np.zeros_like(V)
for k in range(3): np.add.at(N, F[:, k], fn)
N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-12
# concavity: umbrella Laplacian along the normal, scale-free
lap = (A @ V) / deg[:, None] - V
elen = np.linalg.norm(V[E[:, 0]] - V[E[:, 1]], axis=1); ml = np.bincount(E[:, 0], elen, n) / deg
conc = (lap * N).sum(1) / (ml + 1e-9)
for _ in range(2): conc = (A @ conc + conc) / (deg + 1)   # mild smoothing
valley = np.clip(conc, 0, None); valley /= np.percentile(valley, 95) + 1e-9
# seeds: rule regions eroded so only confident cores remain
seed = L0.copy()
bnd = np.zeros(n, bool)
for _ in range(erode):
    # vertex is on a boundary if any neighbour has a different label
    nb_min = np.full(n, 99, np.int16); nb_max = np.full(n, -1, np.int16)
    np.minimum.at(nb_min, E[:, 0], seed[E[:, 1]]); np.maximum.at(nb_max, E[:, 0], seed[E[:, 1]])
    edge = (nb_min != seed) | (nb_max != seed)
    nxt = np.where(edge, -1, seed)
    for l in np.unique(seed[seed >= 0]):          # never erase a muscle entirely
        if (nxt == l).sum() < 30: nxt[seed == l] = l
    seed = nxt
    nb_min = np.where(nb_min == -1, 99, nb_min)
# flood: cost of stepping onto vertex grows sharply in grooves
cost = 1.0 + alpha * valley ** 2
indptr, ind = A.indptr, A.indices
dist = np.full(n, np.inf); lab = seed.copy()
pq = []
for v in np.nonzero(seed >= 0)[0]: dist[v] = 0; pq.append((0.0, v))
heapq.heapify(pq)
while pq:
    dv, v = heapq.heappop(pq)
    if dv > dist[v]: continue
    for u in ind[indptr[v]:indptr[v + 1]]:
        nd = dv + np.linalg.norm(V[u] - V[v]) * cost[u]
        if nd < dist[u]: dist[u] = nd; lab[u] = lab[v]; heapq.heappush(pq, (nd, u))
lab[lab < 0] = 0
# remove tiny islands: majority vote twice
for _ in range(3):
    M = sp.csr_matrix((np.ones(len(E)), (E[:, 0], lab[E[:, 1]])), shape=(n, 19)).toarray()
    M[np.arange(n), lab] += 1.5
    lab = M.argmax(1).astype(np.int16)
# never grow a muscle into skin the rules left unlabelled (tendons, kneecap, gaps between muscles)
lab[L0 == 0] = 0
# enforce symmetry: copy the cleaner (x < centre) side onto the other through a mirror lookup
from scipy.spatial import cKDTree
cx = (V[:, 0].min() + V[:, 0].max()) / 2
src = np.nonzero(V[:, 0] <= cx)[0]; dst = np.nonzero(V[:, 0] > cx)[0]
q = V[dst].copy(); q[:, 0] = 2 * cx - q[:, 0]
_, nn = cKDTree(V[src]).query(q)
lab[dst] = lab[src[nn]]
np.savez(sys.argv[3], L=lab.astype(np.int8))
print('changed', (lab != L0).mean(), 'counts', np.bincount(lab, minlength=19))
