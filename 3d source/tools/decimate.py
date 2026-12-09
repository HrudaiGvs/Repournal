import json, sys, numpy as np, fast_simplification
src = sys.argv[1]; out = sys.argv[2]
g = json.load(open(src + '/scene.gltf')); buf = open(src + '/scene.bin', 'rb').read()
CT = {5126: np.float32, 5125: np.uint32, 5123: np.uint16}
NC = {'VEC3': 3, 'SCALAR': 1, 'VEC2': 2}
def acc(i):
    a = g['accessors'][i]; bv = g['bufferViews'][a['bufferView']]
    dt = CT[a['componentType']]; n = NC[a['type']]
    off = bv.get('byteOffset', 0) + a.get('byteOffset', 0)
    stride = bv.get('byteStride', 0); item = np.dtype(dt).itemsize * n
    if stride and stride != item:
        raw = np.frombuffer(buf, np.uint8, a['count'] * stride, off).reshape(-1, stride)[:, :item]
        return np.ascontiguousarray(raw).view(dt).reshape(a['count'], n)
    return np.frombuffer(buf, dt, a['count'] * n, off).reshape(a['count'], n)
# world transforms
def mat(n):
    if 'matrix' in n: return np.array(n['matrix']).reshape(4, 4).T
    M = np.eye(4)
    if 'scale' in n: M = np.diag(list(n['scale']) + [1]) @ M
    if 'rotation' in n:
        x, y, z, w = n['rotation']
        R = np.array([[1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w)], [2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w)], [2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y)]])
        R4 = np.eye(4); R4[:3, :3] = R; M = R4 @ M
    if 'translation' in n: T = np.eye(4); T[:3, 3] = n['translation']; M = T @ M
    return M
P, F = [], []; base = 0
def walk(i, M):
    global base
    n = g['nodes'][i]; W = M @ mat(n)
    if 'mesh' in n:
        for p in g['meshes'][n['mesh']]['primitives']:
            v = acc(p['attributes']['POSITION']).astype(np.float64)
            v = (np.c_[v, np.ones(len(v))] @ W.T)[:, :3]
            idx = acc(p['indices']).reshape(-1, 3).astype(np.int64)
            P.append(v); F.append(idx + base); base += len(v)
    for c in n.get('children', []): walk(c, W)
for r in g['scenes'][0]['nodes']: walk(r, np.eye(4))
V = np.vstack(P); Fc = np.vstack(F)
print('raw', V.shape, Fc.shape, V.min(0), V.max(0))
# weld duplicate verts (chunk seams)
q = np.round(V / (np.ptp(V, 0).max() * 1e-6)).astype(np.int64)
_, uniq, inv = np.unique(q, axis=0, return_index=True, return_inverse=True)
V = V[uniq]; Fc = inv.reshape(-1)[Fc]
Fc = Fc[(Fc[:, 0] != Fc[:, 1]) & (Fc[:, 1] != Fc[:, 2]) & (Fc[:, 0] != Fc[:, 2])]
print('welded', V.shape, Fc.shape)
target = int(sys.argv[3]) if len(sys.argv) > 3 else 90000
V2, F2 = fast_simplification.simplify(V.astype(np.float32), Fc.astype(np.int32), target_reduction=1 - target / len(Fc))
print('decimated', V2.shape, F2.shape)
np.savez(out, V=V2, F=F2)
