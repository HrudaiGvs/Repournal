import sys, numpy as np, matplotlib; matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.collections import PolyCollection
d = np.load(sys.argv[1]); V = d['V']; F = d['F']
lab = np.load(sys.argv[3])['L'] if len(sys.argv) > 3 else None
PAL = ['#777777','#1f77ff','#ff7f0e','#ffd700','#ff1493','#2ca02c','#d62728','#00ffff','#8b4513','#9467bd','#00ff7f','#ff69b4','#e6194b','#000080','#bcf60c','#f58231','#911eb4','#008080','#fabebe']
from matplotlib.colors import to_rgb
def view(ax, yaw, title):
    c, s = np.cos(yaw), np.sin(yaw)
    R = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    W = (V - V.mean(0)) @ R.T
    T = W[F]; n = np.cross(T[:, 1] - T[:, 0], T[:, 2] - T[:, 0]); n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-12
    vis = n[:, 2] > 0
    order = np.argsort(T[:, :, 2].mean(1))
    order = order[vis[order]]
    shade = np.clip(0.25 + 0.75 * (n @ np.array([0.3, 0.4, 0.86])), 0, 1)
    if lab is not None:
        fl = lab[F[:, 0]]
        base = np.array([to_rgb(PAL[l]) for l in fl])
    else: base = np.ones((len(F), 3)) * 0.8
    col = base * shade[:, None]
    ax.add_collection(PolyCollection(T[order][:, :, :2], facecolors=col[order], edgecolors='none'))
    ax.set_xlim(W[:, 0].min(), W[:, 0].max()); ax.set_ylim(W[:, 1].min(), W[:, 1].max()); ax.set_aspect('equal'); ax.set_title(title); ax.grid(alpha=.3)
fig, axs = plt.subplots(1, 4, figsize=(26, 15))
for ax, (yaw, t) in zip(axs, [(0, 'view +z (yaw 0)'), (np.pi / 2, 'yaw 90'), (np.pi, 'yaw 180'), (-np.pi / 2, 'yaw -90')]): view(ax, yaw, t)
plt.tight_layout(); plt.savefig(sys.argv[2], dpi=55)
