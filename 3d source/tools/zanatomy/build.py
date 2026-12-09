"""Blender (headless): Z-Anatomy muscles + skeleton -> visible, decimated, labelled pieces (npz).
usage: blender -b --factory-startup -P build.py -- muscles.fbx skeleton.fbx out.npz target_tris
"""
import bpy, bmesh, sys, re, math, json
import numpy as np
from mathutils import Vector
from mathutils.bvhtree import BVHTree

argv = sys.argv[sys.argv.index("--") + 1:]
musc_fbx, skel_fbx, out_path, target = argv[0], argv[1], argv[2], int(argv[3])

# App Muscle enum order (ordinal + 1 is the label; 0 = unlabelled)
MUSCLES = ["CHEST", "FRONT_DELTS", "SIDE_DELTS", "REAR_DELTS", "TRAPS", "UPPER_BACK", "LATS", "LOWER_BACK",
           "BICEPS", "TRICEPS", "FOREARMS", "ABS", "OBLIQUES", "GLUTES", "QUADS", "HAMSTRINGS", "ADDUCTORS", "CALVES"]
RULES = [
    ("CHEST", r"pectoralis major"),
    ("FRONT_DELTS", r"^clavicular part of deltoid"),
    ("SIDE_DELTS", r"^acromial part of deltoid"),
    ("REAR_DELTS", r"^spinal part of deltoid"),
    ("TRAPS", r"part of trapezius muscle$"),
    ("UPPER_BACK", r"^rhomboid (major|minor) muscle$|^infraspinatus muscle$|^teres (major|minor) muscle$"),
    ("LATS", r"^latissimus dorsi muscle$"),
    ("LOWER_BACK", r"^iliocostalis (lumborum|thoracis) muscle$|^longissimus thoracis muscle$|^spinalis thoracis muscle$"),
    ("BICEPS", r"head of biceps brachii$"),
    ("TRICEPS", r"head of triceps brachii$"),
    ("FOREARMS", r"^brachioradialis muscle$|flexor carpi|extensor carpi|^palmaris longus|flexor digitorum superficialis|^extensor digitorum$|^extensor digiti minimi$|pronator teres|^anconeus muscle$"),
    ("ABS", r"^rectus abdominis muscle$"),
    ("OBLIQUES", r"^(external|internal) abdominal oblique muscle$"),
    ("GLUTES", r"^gluteus (maximus|medius) muscle$"),
    ("QUADS", r"^rectus femoris muscle$|^vastus (lateralis|medialis|intermedius) muscle$"),
    ("HAMSTRINGS", r"head of biceps femoris$|^semitendinosus muscle$|^semimembranosus muscle$"),
    ("ADDUCTORS", r"^adductor (longus|brevis|magnus)$|^gracilis muscle$|^pectineus muscle$"),
    ("CALVES", r"head of gastrocnemius$|^soleus muscle$"),
]
DROP = re.compile(r"bursa|sheath|fascia|retinacul|synovial|aponeurosis|septum|ligament|membrane|cartilage|disc|meniscus|capsule", re.I)

def base(name):
    n = re.sub(r"\.\d+$", "", name)
    n = re.sub(r"\.(l|r)$", "", n)
    return n.strip("() ").lower()

def label_of(name):
    b = base(name)
    for m, pat in RULES:
        if re.search(pat, b):
            return MUSCLES.index(m) + 1
    return 0

bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.fbx(filepath=musc_fbx)
musc = set(o.name for o in bpy.data.objects if o.type == 'MESH')
bpy.ops.import_scene.fbx(filepath=skel_fbx)

dg = bpy.context.evaluated_depsgraph_get()
objs = []
for o in bpy.data.objects:
    if o.type != 'MESH' or DROP.search(o.name):
        continue
    ev = o.evaluated_get(dg)
    me = ev.to_mesh()
    if len(me.polygons) == 0:
        ev.to_mesh_clear(); continue
    mw = o.matrix_world
    V = np.array([tuple(mw @ v.co) for v in me.vertices], np.float64)
    bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.triangulate(bm, faces=bm.faces[:])
    F = np.array([[v.index for v in f.verts] for f in bm.faces], np.int64); bm.free()
    ev.to_mesh_clear()
    objs.append(dict(name=o.name, obj=o, V=V, F=F, kind='muscle' if o.name in musc else 'bone', label=label_of(o.name) if o.name in musc else 0))
print("candidates", len(objs), "tris", sum(len(o['F']) for o in objs))

# ---- visibility: which pieces can be seen from outside ----
allV, allF, owner = [], [], []
off = 0
for i, o in enumerate(objs):
    allV.append(o['V']); allF.append(o['F'] + off); owner.append(np.full(len(o['F']), i)); off += len(o['V'])
allV = np.vstack(allV); allF = np.vstack(allF); owner = np.concatenate(owner)
bvh = BVHTree.FromPolygons([tuple(v) for v in allV], [tuple(f) for f in allF], all_triangles=True)
mn, mx = allV.min(0), allV.max(0); ctr = (mn + mx) / 2; rad = np.linalg.norm(mx - mn) / 2 + 0.05
hits = np.zeros(len(objs), np.int64)
step = 0.006
dirs = []
for el in (-50, -20, 0, 20, 50):
    for az in range(0, 360, 30 if el == 0 else 45):
        e, a = math.radians(el), math.radians(az)
        dirs.append(Vector((math.cos(e) * math.sin(a), -math.cos(e) * math.cos(a), math.sin(e))))
dirs += [Vector((0, 0, 1)), Vector((0, 0, -1))]
for d in dirs:
    d = d.normalized()
    up = Vector((0, 0, 1)) if abs(d.z) < 0.9 else Vector((0, 1, 0))
    u = d.cross(up).normalized(); w = u.cross(d).normalized()
    n = int(2 * rad / step)
    origin0 = Vector(ctr) - d * (rad + 0.1)
    for i in range(n):
        for j in range(n):
            o = origin0 + u * (-rad + i * step) + w * (-rad + j * step)
            loc, nor, idx, dist = bvh.ray_cast(o, d, 2 * rad + 0.3)
            if idx is not None:
                hits[owner[idx]] += 1
keep = [o for o, h in zip(objs, hits) if h >= 3]
print("visible pieces", len(keep), "of", len(objs))

# ---- decimate visible pieces to the triangle budget ----
total = sum(len(o['F']) for o in keep)
ratio = min(1.0, target / total)
out_V, out_F, out_L, out_N = [], [], [], []
names = []
for o in keep:
    me = bpy.data.meshes.new("tmp"); me.from_pydata(o['V'].tolist(), [], o['F'].tolist()); me.update()
    tmp = bpy.data.objects.new("tmp", me); bpy.context.scene.collection.objects.link(tmp)
    r = ratio * (1.6 if o['label'] else 0.8)            # spend triangles on labelled muscles
    r = max(r, min(1.0, 80 / max(1, len(o['F']))))       # never collapse small pieces to nothing
    if r < 1.0:
        mod = tmp.modifiers.new("d", 'DECIMATE'); mod.ratio = r
    ev = tmp.evaluated_get(bpy.context.evaluated_depsgraph_get()); m2 = ev.to_mesh()
    bm = bmesh.new(); bm.from_mesh(m2); bmesh.ops.triangulate(bm, faces=bm.faces[:])
    V = np.array([tuple(v.co) for v in bm.verts]); F = np.array([[v.index for v in f.verts] for f in bm.faces], np.int64)
    bm.free(); ev.to_mesh_clear(); bpy.data.objects.remove(tmp); bpy.data.meshes.remove(me)
    if len(F) == 0: continue
    out_V.append(V); out_F.append(F); out_L.append(o['label']); names.append(o['name'])
print("output tris", sum(len(f) for f in out_F))
lens = np.array([len(v) for v in out_V]); flens = np.array([len(f) for f in out_F])
np.savez(out_path, V=np.vstack(out_V), F=np.vstack(out_F), vlen=lens, flen=flens, L=np.array(out_L), names=np.array(names))
json.dump({"pieces": names, "labels": out_L}, open(out_path + ".json", "w"))
