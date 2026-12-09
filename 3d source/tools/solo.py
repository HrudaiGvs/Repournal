"""Close-up renders of a body region from 4 sides; optional muscle ids highlighted coral."""
import sys, numpy as np, matplotlib; matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.collections import PolyCollection
d = np.load(sys.argv[1]); V = d['V'] - d['V'].mean(0); F = d['F']
L = np.load(sys.argv[2])['L'] if sys.argv[2] != '-' else np.zeros(len(V), int)
ids = [int(s) for s in sys.argv[4].split(',')] if sys.argv[4] != '-' else []
y0, y1, side = float(sys.argv[5]), float(sys.argv[6]), sys.argv[7]   # side: R (x<0) / L (x>0)
keep = (V[:, 0] < 0.0) if side == 'R' else (V[:, 0] > 0.0)
part = sys.argv[8] if len(sys.argv) > 8 else 'all'
ax_ = np.abs(V[:, 0])
if part == 'arm': keep &= ax_ > np.interp(V[:, 1], [-1, 0.5, 1.1, 1.4, 2.0, 2.45, 3.0], [1.4, 1.25, 1.12, 1.05, 1.0, 1.08, 1.1])
if part == 'leg': keep &= (ax_ < 1.38) & (V[:, 1] < 0.6) & ~((ax_ > 1.0) & (V[:, 1] > -1.2) & (ax_ > np.interp(V[:, 1], [-1.2, 0.6], [1.3, 1.1])))
fig, axs = plt.subplots(1, 4, figsize=(20, 16), facecolor='#111')
for ax, (yaw, t) in zip(axs, [(0, 'front'), (np.pi / 2 if side == 'R' else -np.pi / 2, 'outer'), (np.pi, 'back'), (-np.pi / 2 if side == 'R' else np.pi / 2, 'inner')]):
    c, s = np.cos(yaw), np.sin(yaw); R = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    W = V @ R.T; Tt = W[F]
    nn = np.cross(Tt[:, 1] - Tt[:, 0], Tt[:, 2] - Tt[:, 0]); nn /= np.linalg.norm(nn, axis=1, keepdims=True) + 1e-12
    fk = keep[F].all(1) & (V[F][:, :, 1].mean(1) > y0 - 0.3) & (V[F][:, :, 1].mean(1) < y1 + 0.3)
    o = np.argsort(Tt[:, :, 2].mean(1)); o = o[(nn[o, 2] > 0) & fk[o]]
    dif = np.clip(nn @ np.array([.45, .65, .75]) / np.linalg.norm([.45, .65, .75]), 0, 1)
    sel = np.isin(L[F], ids).mean(1) > 0.5
    base = np.where(sel[:, None], np.array([1, .22, .37]), np.array([.42, .42, .47]))
    col = np.clip(base * (0.3 + 0.8 * dif[:, None]), 0, 1)
    ax.add_collection(PolyCollection(Tt[o][:, :, :2], facecolors=col[o], edgecolors='none'))
    P = Tt[o][:, :, :2].reshape(-1, 2)
    ax.set_xlim(P[:, 0].min() - .05, P[:, 0].max() + .05); ax.set_ylim(y0, y1); ax.set_aspect('equal')
    ax.set_yticks(np.arange(np.ceil(y0 * 10) / 10, y1, 0.1)); ax.grid(alpha=.35, color='w'); ax.set_facecolor('#111')
    ax.tick_params(colors='w', labelsize=8); ax.set_title(t, color='w')
plt.tight_layout(); plt.savefig(sys.argv[3], dpi=60, facecolor='#111')
