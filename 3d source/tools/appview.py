"""Software replica of the app's GL renderer (Body3D.kt): same camera, shading, selection feathering."""
import sys, struct, numpy as np
from PIL import Image
def load(path):
    b = open(path, 'rb').read(); _, ver, vc, ic, half = struct.unpack('<4sIIIf', b[:20])
    off = 20; chunks = [(0, vc, 0, ic)]
    if ver >= 3:
        n = struct.unpack('<I', b[20:24])[0]; off = 24
        chunks = [struct.unpack('<IIII', b[off + 16 * k: off + 16 * k + 16]) for k in range(n)]; off += 16 * n
    rec = np.frombuffer(b, dtype=[('p', '<i2', 3), ('l', 'u1'), ('g', 'u1'), ('n', 'i1', 3), ('_b', 'u1')], count=vc, offset=off)
    raw = np.frombuffer(b, '<u2', ic, off + vc * 12).astype(np.int64)
    for v0, _, i0, n in chunks: raw[i0:i0 + n] += v0
    idx = raw.reshape(-1, 3)
    return rec['p'] / 32767.0, rec['n'] / 127.0, rec['l'].astype(int), idx
def weights(L, F, muscle):
    n = len(L); w = ((L == muscle) & (muscle > 0)).astype(np.float64)
    E = np.vstack([F[:, [0, 1]], F[:, [0, 2]], F[:, [1, 0]], F[:, [1, 2]], F[:, [2, 0]], F[:, [2, 1]]])
    deg = np.bincount(E[:, 0], minlength=n)
    for _ in range(2): w = (2 * w + np.bincount(E[:, 0], w[E[:, 1]], n)) / (2 + deg)
    return np.round(w * 255) / 255
VIEW = {1: 0, 2: 0, 3: -90, 4: 180, 5: 180, 6: 180, 7: 180, 8: 180, 9: 0, 10: 180, 11: 0, 12: 0, 13: -35, 14: 180, 15: 0, 16: 180, 17: 0, 18: 180}
def focus(P, N, L, m):
    yaw = VIEW[m]; r = np.radians(yaw)
    s = L == m
    if abs(np.sin(r)) > 0.5: s &= ~(P[:, 0] * np.sin(r) > 0)
    c = P[s].mean(0)
    xr = P[s, 0] * np.cos(r) + P[s, 2] * np.sin(r)
    return c, yaw, np.ptp(xr), np.ptp(P[s, 1])
def render(P, N, F, wv, yaw, W=420, H=640, zoom=1.0, foc=(0, 0, 0)):
    a = np.radians(yaw); R = np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]])
    Pw = P @ R.T; Nw = N @ R.T
    fp = R @ np.array(foc, float)
    f = 1 / np.tan(np.radians(15)); asp = W / H; D = 4.15 / zoom
    zc = (fp[2] + D) - Pw[:, 2]
    sx = ((Pw[:, 0] - fp[0]) * f / asp / zc * 0.5 + 0.5) * W; sy = (0.5 - (Pw[:, 1] - fp[1]) * f / zc * 0.5) * H
    zb = np.full((H, W), np.inf); img = np.zeros((H, W, 3)); mask = np.zeros((H, W), bool)
    base = np.array([0x45, 0x45, 0x4F]) / 255; coral = np.array([0xFF, 0x37, 0x5F]) / 255; rimc = np.array([0x5E, 0x5C, 0xE6]) / 255
    key = np.array([.45, .65, .75]); key /= np.linalg.norm(key); fil = np.array([-.7, .1, .4]); fil /= np.linalg.norm(fil)
    for t in F:
        xs, ys = sx[t], sy[t]
        x0, x1 = int(max(0, np.floor(xs.min()))), int(min(W - 1, np.ceil(xs.max())))
        y0, y1 = int(max(0, np.floor(ys.min()))), int(min(H - 1, np.ceil(ys.max())))
        if x1 < x0 or y1 < y0: continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
        d = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
        if abs(d) < 1e-12: continue
        l0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / d
        l1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / d
        l2 = 1 - l0 - l1
        ins = (l0 >= 0) & (l1 >= 0) & (l2 >= 0)
        if not ins.any(): continue
        z = l0 * zc[t[0]] + l1 * zc[t[1]] + l2 * zc[t[2]]
        sub = zb[y0:y1 + 1, x0:x1 + 1]; upd = ins & (z < sub)
        if not upd.any(): continue
        sub[upd] = z[upd]
        n = (l0[..., None] * Nw[t[0]] + l1[..., None] * Nw[t[1]] + l2[..., None] * Nw[t[2]])[upd]
        n /= np.linalg.norm(n, axis=1, keepdims=True)
        p = (l0[..., None] * Pw[t[0]] + l1[..., None] * Pw[t[1]] + l2[..., None] * Pw[t[2]])[upd]
        v = np.array([fp[0], fp[1], fp[2] + D]) - p; v /= np.linalg.norm(v, axis=1, keepdims=True)
        sel = (l0 * wv[t[0]] + l1 * wv[t[1]] + l2 * wv[t[2]])[upd]
        dif = np.clip(n @ key, 0, None) * .8 + np.clip(n @ fil, 0, None) * .3
        hemi = .5 + .5 * n[:, 1]; facing = np.clip((n * v).sum(1), 0, None); rim = (1 - facing) ** 4
        hv = key + v; hv /= np.linalg.norm(hv, axis=1, keepdims=True)
        col = base * (.18 + dif + .2 * hemi)[:, None] + (np.clip((n * hv).sum(1), 0, None) ** 28 * .12)[:, None] + rimc * (rim * .45)[:, None]
        tt = np.clip((sel - .42) / .16, 0, 1); inside = tt * tt * (3 - 2 * tt)
        col = col * (1 - inside[:, None]) + (coral * (.8 + .28 * dif)[:, None]) * inside[:, None]
        blk = img[y0:y1 + 1, x0:x1 + 1]; blk[upd] = col; mask[y0:y1 + 1, x0:x1 + 1][upd] = True
    bg = np.array([0.07, 0.07, 0.08]); img[~mask] = bg
    return (np.clip(img, 0, 1) * 255).astype(np.uint8)
if __name__ == '__main__':
    P, N, L, F = load(sys.argv[1]); out = sys.argv[2]
    tiles = []
    for j in sys.argv[3:]:
        if j.startswith('z'):                      # zN: tapped muscle N, camera framed like the app does
            m = int(j[1:]); c, yw, ex, ey = focus(P, N, L, m)
            vh = 2 * 4.15 * np.tan(np.radians(15)); z = np.clip(min(0.6 * vh / max(ey, .05), 0.6 * vh * (420 / 640) / max(ex, .05)), 1, 3.2)
            tiles.append(render(P, N, F, weights(L, F, m), yw, zoom=z, foc=c))
        else:
            m, yw = j.split('@'); tiles.append(render(P, N, F, weights(L, F, int(m)), float(yw)))
    Image.fromarray(np.hstack(tiles)).save(out)
