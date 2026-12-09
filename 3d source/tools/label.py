import sys, numpy as np
d = np.load(sys.argv[1]); V = (d['V'] - d['V'].mean(0)).astype(np.float64); F = d['F']
x, y, z = V.T; ax = np.abs(x)
# Muscle ordinal + 1 (0 = unlabelled skin)
CHEST, FD, SD, RD, TRAPS, UB, LATS, LB, BI, TRI, FORE, ABS, OBL, GLU, QUAD, HAM, ADD, CALF = range(1, 19)
L = np.zeros(len(V), np.int8)

def interp(yy, pts):
    p = np.array(pts); o = np.argsort(p[:, 0]); return np.interp(yy, p[o, 0], p[o, 1])

def slice_center(mask, bins=np.arange(-5.5, 5.6, 0.1)):
    """Per-height centroid (ax, z) of a region, smoothed, evaluated at every vertex."""
    cy, cx, cz = [], [], []
    for b0 in bins:
        m = mask & (np.abs(y - b0) < 0.1)
        if m.sum() > 5: cy.append(b0); cx.append(ax[m].mean()); cz.append(z[m].mean())
    return np.interp(y, cy, cx), np.interp(y, cy, cz)

def phi(cx, cz):
    """Angle around a vertical local axis: 0 front, +90 lateral, -90 medial, ±180 back."""
    return np.degrees(np.arctan2(ax - cx, z - cz))

# ---- partition into arm / torso / leg ----
arm_edge = interp(y, [(2.45, 1.08), (2.0, 1.0), (1.4, 1.05), (1.1, 1.12), (0.8, 1.2), (0.5, 1.22), (0.2, 1.32), (-0.4, 1.4), (-1.0, 1.4)])
arm = (ax > arm_edge) & (y < 2.45) & (y > -1.2)
leg = (~arm) & (y < -0.3)
torso = (~arm) & (~leg)

# ---- torso ----
tcx, tcz = slice_center(torso & (ax < 0.35)); tcx[:] = 0
tp = phi(tcx, tcz); front = np.abs(tp) < 90
head = torso & (y > 4.25)
neck = torso & (y > 3.55) & (ax < 0.38) & (np.abs(tp) < 100)
# Deltoid cap: outside the pec/trap, upper arm top
dlt = (~head) & (y > 2.3) & (y < 3.85) & (ax > interp(y, [(2.3, 1.12), (2.9, 1.2), (3.3, 1.1), (3.6, 1.05), (3.85, 1.25)]))
scx, scz = ax[dlt].mean(), z[dlt].mean()
sp = np.degrees(np.arctan2(ax - scx, z - scz))
L[dlt & (sp > -100) & (sp < 35)] = FD; L[dlt & (sp >= 35) & (sp < 125)] = SD; L[dlt & ((sp >= 125) | (sp <= -100))] = RD
t = torso & ~dlt & ~head & ~neck
# traps: top slope + back diamond
trap_top = t & (y > 3.45) & (np.abs(tp) > 40)
trap_back = t & (~front) & (y > 1.6) & (ax < np.where(y < 3.2, 0.1 + (y - 1.6) * 0.3, 0.58 + (y - 3.2) * 1.6)) & (np.abs(tp) > 115)
L[trap_top | trap_back] = TRAPS
r = t & (L == 0)
pec_lo = interp(ax, [(0, 2.25), (0.5, 2.2), (0.9, 2.35), (1.2, 2.6)])
L[r & front & (y > pec_lo) & (y < 3.75) & (np.abs(tp) < 80)] = CHEST
r = t & (L == 0)
L[r & (np.abs(tp) < 45) & (ax < 0.42) & (y > -0.25) & (y <= 2.35)] = ABS
r = t & (L == 0)
L[r & (np.abs(tp) < interp(y, [(0.5, 105), (1.2, 100), (1.8, 88), (2.4, 78)])) & (y > interp(ax, [(0.4, 0.05), (0.8, 0.3), (1.1, 0.3)])) & (y <= 2.6)] = OBL
r = t & (L == 0) & ~front
L[r & (y > 2.45)] = UB
# Lower back: the two erector columns beside the spine, widest at the lumbar curve.
r = t & (L == 0) & (np.abs(tp) >= 95)
L[r & (np.abs(tp) > 140) & (y > 0.4) & (y < 1.7) & (ax < interp(y, [(0.4, 0.5), (1.0, 0.45), (1.7, 0.28)]))] = LB
# Lats: a V-shaped wing from under the armpit sweeping down and in toward the lower spine.
r = t & (L == 0) & (np.abs(tp) >= 75)
lat_bot = interp(ax, [(0.3, 1.45), (0.5, 1.0), (0.7, 0.75), (1.0, 0.85), (1.3, 1.1)])
lat_med = interp(y, [(0.75, 0.52), (1.2, 0.45), (1.7, 0.28), (2.3, 0.45), (2.65, 0.95)])
L[r & (y < 2.65) & (y > lat_bot) & (ax > lat_med)] = LATS
r = t & (L == 0)
L[r & (np.abs(tp) > 95) & (y <= 0.45)] = GLU
# front of the hip below the obliques: upper quads (rectus femoris / TFL origin)

# ---- arms ----  (angles around the limb axis: 0 front, +90 outer, -90 inner, +-180 back)
a = arm & (L == 0)
acx, acz = slice_center(arm)
ap = phi(acx, acz)
def band(yy, rows):  # rows: (y, lo, hi) -> per-vertex lo/hi
    r = np.array(rows); o = np.argsort(r[:, 0])
    return np.interp(yy, r[o, 0], r[o, 1]), np.interp(yy, r[o, 0], r[o, 2])
# Lateral deltoid tapers in a V down to its insertion (~1/3 down the arm).
dv = a & (y > 1.95) & (y < 2.45) & (ap > 35) & (ap < 125) & (np.abs(ap - 80) < (y - 1.95) * 110)
sp_ = np.where(ap < 60, FD, np.where(ap < 105, SD, RD)); L[dv] = sp_[dv]
a = arm & (L == 0)
# Biceps: spindle on the front of the arm, narrowing into its tendon at the elbow crease.
lo, hi = band(y, [(1.15, -12, 10), (1.25, -35, 25), (1.4, -60, 40), (1.7, -70, 45), (2.0, -65, 35), (2.3, -55, 20)])
L[a & (y > 1.15) & (y < 2.15) & (ap > lo) & (ap < hi) & (ax > interp(y, [(1.8, 1.3), (2.15, 1.5)]))] = BI
# Triceps: horseshoe on the back, from under the rear delt down to the tendon above the elbow point.
lat, med = band(y, [(1.28, 155, -155), (1.4, 120, -128), (1.7, 98, -118), (2.0, 100, -118), (2.3, 115, -125), (2.45, 130, -135)])
L[a & (L == 0) & (y > 1.28) & (y < 2.45) & ((ap > lat) | (ap < med))] = TRI
# Forearm: flexor/extensor mass from just below the elbow to above the wrist.
fore = a & (L == 0) & (y < 1.05) & (y > interp(ax, [(1.3, 0.55), (2.3, 0.45)]))
L[fore] = FORE

# ---- legs ----  (lp: 0 front, +90 outer, -90 inner, +-180 back)
g = leg & (L == 0)
lcx, lcz = slice_center(leg & (x > 0))
lp = phi(lcx, lcz)
# Glutes end at the gluteal fold (measured: back bulge ends ~ y -0.3, curving up laterally).
glute_lo = interp(ax, [(0, -0.15), (0.3, -0.3), (0.6, -0.36), (0.9, -0.22), (1.3, 0.0)])
L[g & (np.abs(lp) > 105) & (y > glute_lo)] = GLU
g = leg & (L == 0)
# Quads: front/outer thigh; inner edge follows the sartorius diagonal, ends above the kneecap.
qlo, qhi = band(y, [(-0.3, 5, 95), (-0.6, -30, 112), (-1.0, -55, 115), (-1.3, -70, 112), (-1.6, -88, 105)])
qbot = interp(lp, [(-100, -1.76), (-50, -1.68), (0, -1.6), (60, -1.6), (115, -1.55)])
L[g & (lp > qlo) & (lp < qhi) & (y > qbot)] = QUAD
# upper quads taper into the hip (rectus femoris / vastus lateralis origin), lateral of the groin
hipq = torso & (L == 0) & (y < 0.0) & (y > -0.3) & (np.abs(tp) < 95) & (ax > interp(y, [(-0.3, 0.62), (0.0, 0.82)])) & (ax < interp(y, [(-0.3, 1.3), (0.0, 1.05)]))
L[hipq] = QUAD
# Adductors: inner upper thigh, separated from the quads by a sartorius strip.
abot = interp(lp, [(-150, -1.05), (-115, -1.4), (-80, -1.15)])
L[g & (L == 0) & (lp > -148) & (lp < qlo - 12) & (y > abot)] = ADD
# Hamstrings: back of thigh from the gluteal fold to the knee; tendons reach lower at the sides.
hbot = interp(np.abs(lp), [(130, -2.0), (160, -1.9), (180, -1.8)])
L[g & (L == 0) & ((lp > 128) | (lp < -150)) & (y > hbot)] = HAM
# Calves: gastrocnemius heads from the back of the knee, soleus visible at the sides lower down.
cb = interp(y, [(-1.95, 150), (-2.1, 115), (-2.4, 85), (-2.9, 70), (-3.3, 80), (-3.6, 100), (-3.95, 125)])
calf = g & (L == 0) & (y < -1.9) & (y > -3.95) & (np.abs(lp) > cb)
calf &= ~((y < -3.5) & (np.abs(lp) > 160))   # Achilles tendon
L[calf] = CALF
np.savez(sys.argv[2], L=L)
print('counts', np.bincount(L, minlength=19))
