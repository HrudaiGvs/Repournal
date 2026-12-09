# Body model pipeline

Turns `human_body.zip` ("Human Body" by dungdao, CC BY 4.0) into `app/src/main/assets/models/body.bin`.

```
pip install numpy scipy fast_simplification matplotlib
unzip ../human_body.zip -d hb
python decimate.py hb body_dec.npz 90000      # merge chunks, weld, decimate to 90k tris
python label.py body_dec.npz labels.npz       # tag vertices with Muscle (rule-based, by region)
python refine.py body_dec.npz labels.npz labels_ws.npz 1 40   # tidy ragged edges (never grows into gaps), mirror L/R
python grooves.py body_dec.npz groove.npy               # crease strength for the white line-art
python export.py body_dec.npz labels_ws.npz body.bin groove.npy
python preview.py body_dec.npz check.png labels_ws.npz   # colour-coded sanity render
```
Muscle ids are `Muscle.ordinal + 1` (0 = unlabelled skin), so keep `label.py` in sync with the `Muscle` enum order.
python grid.py body_dec.npz labels_ws.npz grid.png    # every muscle highlighted alone, front + back

## Hand-painted markings (Muscle Painter)
`../Muscle Painter.html` opens in a browser: the anatomy reference (Z-Anatomy, left) highlights the chosen muscle,
and you outline / fill / brush it on the app model (right). "Save file" downloads `repournal-muscles.json`.
```
python make_painter.py ../../app/src/main/assets/models/body.bin painter_inputs/anatomy_reference.bin painter_inputs/auto_labels.json "../Muscle Painter.html"
python apply_labels.py ../../app/src/main/assets/models/body.bin ~/Downloads/repournal-muscles.json ../../app/src/main/assets/models/body.bin
```
