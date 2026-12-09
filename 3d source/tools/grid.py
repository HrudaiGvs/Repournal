import sys, numpy as np, matplotlib; matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.collections import PolyCollection
d = np.load(sys.argv[1]); V = d['V'] - d['V'].mean(0); F = d['F']; L = np.load(sys.argv[2])['L']
names = ['Chest','Front delts','Side delts','Rear delts','Traps','Upper back','Lats','Lower back','Biceps','Triceps','Forearms','Abs','Obliques','Glutes','Quads','Hamstrings','Adductors','Calves']
views = []
for yaw in (0, np.pi):
    c, s = np.cos(yaw), np.sin(yaw); R = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    Tt = (V @ R.T)[F]; nn = np.cross(Tt[:, 1] - Tt[:, 0], Tt[:, 2] - Tt[:, 0]); nn /= np.linalg.norm(nn, axis=1, keepdims=True) + 1e-12
    o = np.argsort(Tt[:, :, 2].mean(1)); o = o[nn[o, 2] > 0]
    dif = np.clip(nn @ np.array([.45, .65, .75]) / np.linalg.norm([.45, .65, .75]), 0, 1)
    views.append((Tt, o, dif))
fig, axs = plt.subplots(3, 12, figsize=(30, 17), facecolor='#111')
for m in range(18):
    sel = (L[F] == m + 1).mean(1) > 0.5
    for k, (Tt, o, dif) in enumerate(views):
        ax = axs.flat[m * 2 + k]
        base = np.where(sel[:, None], np.array([1, .22, .37]), np.array([.42, .42, .47]))
        col = np.clip(base * (0.3 + 0.8 * dif[:, None]), 0, 1)
        ax.add_collection(PolyCollection(Tt[o][:, :, :2], facecolors=col[o], edgecolors='none'))
        ax.set_xlim(-2.4, 2.4); ax.set_ylim(-5.3, 5.4); ax.set_aspect('equal'); ax.axis('off')
        ax.set_title(names[m] + (' F' if k == 0 else ' B'), color='w', fontsize=11)
plt.tight_layout(); plt.savefig(sys.argv[3], dpi=50, facecolor='#111')
