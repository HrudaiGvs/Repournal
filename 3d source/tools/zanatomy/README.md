# Current body model (Z-Anatomy)

`app/src/main/assets/models/body.bin` is built from Z-Anatomy's muscular + skeletal systems
(CC BY-SA 4.0, based on BodyParts3D). Every muscle is a separate mesh, so highlights are exact.

```
# sources (FBX): https://github.com/LluisV/Z-Anatomy/tree/PC-Version/Resources/Models/FBX
#   MuscularSystem100.fbx, SkeletalSystem100.fbx
blender -b --factory-startup -P build.py -- MuscularSystem100.fbx SkeletalSystem100.fbx pieces.npz 200000
BULK=1.6 MUSCLES_JSON=muscles.json python export_v3.py pieces.npz body.bin   # numpy + scipy; BULK scales the bodybuilder inflation
python ../appview.py body.bin check.png 1@0 7@180 z9   # app-view replica: id@yaw, or zN = framed like a tap on muscle N
```

- `build.py`: imports both FBX files, drops fascia/bursae/etc., keeps only pieces visible from outside
  (ray casting), decimates to the triangle budget, labels muscles by name (`RULES`, ids = `Muscle.ordinal + 1`).
- `export_v3.py`: converts axes, drops origin/insertion and landmark markers, flips inside-out mirrored
  pieces, trims the oblique/latissimus aponeuroses that cover the abs and erectors, centres on the midline,
  and writes the chunked format read by `Body3D.kt`.
The older files in `../` were for the previous single-mesh sculpt and are no longer used.
- `muscles.json` = list of mesh names in MuscularSystem100.fbx (used to tell muscles from bones); a copy is kept next to these scripts.
