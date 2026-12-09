"""pieces.npz (Blender output, Z-up metres, -Y front) -> body.bin v3 (Y-up, +Z front, height -1..1, chunked u16)."""
import sys, struct, re, numpy as np
d = np.load(sys.argv[1]); out = sys.argv[2]
V, F, vlen, flen, L = d['V'].astype(np.float64), d['F'].astype(np.int64), d['vlen'], d['flen'], d['L']
# axes: x' = x, y' = z, z' = -y  (rotation, keeps handedness)
V = np.c_[V[:, 0], V[:, 2], -V[:, 1]]
CEN = (V.min(0) + V.max(0)) / 2; SCALE = 2 / (V[:, 1].max() - V[:, 1].min())
_names = [str(n) for n in d['names']]; _vo = np.r_[0, np.cumsum(vlen)]
_trunk = np.vstack([V[_vo[i]:_vo[i + 1]] for i, n in enumerate(_names) if re.match(r"(Rectus abdominis|Iliocostalis lumborum) muscle\.(l|r)$", n)])
CEN[0] = _trunk[:, 0].mean(); CEN[2] = (_trunk[:, 2].min() + _trunk[:, 2].max()) / 2
V -= CEN
V *= SCALE
def to_app(x_m, height_m):  # Blender metres -> app units (x offset from midline, absolute height)
    return x_m * SCALE, (height_m - CEN[1]) * SCALE
half = float(np.abs(V).max())
import re
names = [str(n) for n in d['names']]
L = L.copy()
for i, n in enumerate(names):
    if re.search(r"spinal part of deltoid muscle\.(l|r)$", n): L[i] = 4      # REAR_DELTS
drop = [bool(re.search(r"\.(o|e)\d*(l|r)$", n) or re.search(r"^serratus posterior", n, re.I) or re.search(r"\.(i|j)$", n)) for n in names]   # .i/.j = skeleton landmark markers   # origin/insertion markers, not muscles
vo = np.r_[0, np.cumsum(vlen)]; fo = np.r_[0, np.cumsum(flen)]
import json, os
MUSCLE_NAMES = set(x['name'] for x in json.load(open(os.environ.get('MUSCLES_JSON', 'muscles.json'))))
is_muscle = []
pieces = []
for i in range(len(vlen)):
    if drop[i]: continue
    pv = V[vo[i]:vo[i + 1]]; pf = F[fo[i]:fo[i + 1]]
    used = np.unique(pf); remap = -np.ones(len(pv), np.int64); remap[used] = np.arange(len(used))
    pv = pv[used]; pf = remap[pf]
    ext = np.sort(np.ptp(pv, 0))
    T0 = pv[pf]; area = 0.5 * np.linalg.norm(np.cross(T0[:, 1] - T0[:, 0], T0[:, 2] - T0[:, 0]), axis=1).sum()
    if ext[1] < 0.004 or area < 0.02 * ext[2] ** 2: continue   # landmark lines / label leaders, not surfaces
    c = pv.mean(0); T = pv[pf]
    if np.einsum('ij,ij->i', T[:, 0] - c, np.cross(T[:, 1] - c, T[:, 2] - c)).sum() < 0:
        pf = pf[:, ::-1]                             # mirrored pieces come in inside-out: make normals face out
    T = pv[pf]; fn = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0])
    N = np.zeros_like(pv)
    for k in range(3): np.add.at(N, pf[:, k], fn)
    N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-12
    pieces.append((pv, N, pf, int(L[i])))
    is_muscle.append(names[i] in MUSCLE_NAMES)
# Flat tendon sheets (aponeuroses) of the obliques and lats are modelled as part of those muscles and
# lie over the abs and the erector columns. Remove the covering triangles so the muscles beneath can be
# seen and tapped, and so an Obliques/Lats highlight stays on the muscle belly.
from scipy.spatial import cKDTree
def strip(cover_label, under_label, gap):
    under = np.vstack([pc[0] for pc in pieces if pc[3] == under_label])
    tree = cKDTree(under)
    for k, (pv, N, pf, lab) in enumerate(pieces):
        if lab != cover_label: continue
        dist, _ = tree.query(pv[pf].mean(1))
        keep = dist > gap
        pieces[k] = (pv, N, pf[keep], lab)
OBL, ABS_, LATS_, LB_ = 13, 12, 7, 8
strip(OBL, ABS_, 0.035)
# lats: only the lumbar aponeurosis beside the spine covers the erectors (symmetric band, below the ribs)
# the muscle fibres' medial edge runs diagonally: near the spine at mid-back, out to the hip bone below
edge = [to_app(x, h) for x, h in [(0.12, 0.85), (0.11, 0.98), (0.085, 1.12), (0.05, 1.24), (0.0, 1.34)]]
ey = np.array([e[1] for e in edge]); ex = np.array([e[0] for e in edge])
MID = np.vstack([pc[0] for pc in pieces if pc[3] == ABS_])[:, 0].mean()   # body midline (x) in app units
for k, (pv, N, pf, lab) in enumerate(pieces):
    if lab != LATS_: continue
    c = pv[pf].mean(1)
    lim = np.interp(c[:, 1], ey, ex, left=ex[0], right=0.0)  # ey ascending
    pieces[k] = (pv, N, pf[~(np.abs(c[:, 0] - MID) < lim)], lab)
# Bodybuilder bulk: push each muscle outward along its surface normal (metres, by training group).
# Big "show" muscles grow most; bones are left as they are so hands, feet and face keep their shape.
BULK = float(os.environ.get('BULK', '1.0'))
GROW = {1: .014, 2: .014, 3: .016, 4: .013, 5: .013, 6: .009, 7: .012, 8: .008, 9: .013, 10: .013,
        11: .008, 12: .005, 13: .007, 14: .006, 15: .015, 16: .011, 17: .009, 18: .011}
for k, (pv, N, pf, lab) in enumerate(pieces):
    if not is_muscle[k]: continue
    g = GROW.get(lab, 0.005) * BULK * SCALE
    pieces[k] = (pv + N * g, N, pf, lab)
half = float(max(np.abs(pc[0]).max() for pc in pieces))
# pack pieces into chunks of < 65535 vertices
chunks, cur = [], []
cnt = 0
for pc in pieces:
    if cnt + len(pc[0]) > 65000 and cur: chunks.append(cur); cur, cnt = [], 0
    cur.append(pc); cnt += len(pc[0])
if cur: chunks.append(cur)
recs, idxs, table = [], [], []
v0 = i0 = 0
for ch in chunks:
    base = 0; cv = []; ci = []
    for pv, N, pf, lab in ch:
        r = np.zeros(len(pv), dtype=[('p', '<i2', 3), ('l', 'u1'), ('g', 'u1'), ('n', 'i1', 3), ('_b', 'u1')])
        r['p'] = np.round(pv / half * 32767); r['n'] = np.round(N * 127); r['l'] = lab
        cv.append(r); ci.append(pf + base); base += len(pv)
    cv = np.concatenate(cv); ci = np.vstack(ci).reshape(-1)
    table.append((v0, len(cv), i0, len(ci)))
    recs.append(cv); idxs.append(ci.astype('<u2')); v0 += len(cv); i0 += len(ci)
with open(out, 'wb') as f:
    f.write(b'BODY'); f.write(struct.pack('<IIIfI', 3, v0, i0, half, len(table)))
    for t in table: f.write(struct.pack('<IIII', *t))
    for r in recs: f.write(r.tobytes())
    for ix in idxs: f.write(ix.tobytes())
print('verts', v0, 'tris', i0 // 3, 'chunks', len(table), 'labelled pieces', sum(1 for pc in pieces if pc[3]), 'of', len(pieces))
