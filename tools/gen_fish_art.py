"""Build a 3D orca danmaku (bullet) from the three-view artwork  P图需求 (5).png.

The widest view is taken as the side profile; every column of that profile becomes a
closed box whose depth follows the local body height, so the result reads as a solid
fish instead of stacked flat planes. Front/back faces carry the artwork itself.
"""
import json, os
import numpy as np
from PIL import Image

SRC = r"C:\Users\只二\Downloads\P图需求 (5).png"
MODELS = r"D:\Apps\mcport\orcasword\src\main\resources\assets\orcasword\models\item"
OUT_TEX = r"D:\Apps\mcport\orcasword\src\main\resources\assets\orcasword\textures\item\fat_fish.png"
TEX = "orcasword:item/fat_fish"

BANDS = 24
DEPTH_RATIO = 0.66
ROWS = 8


def load_mask(path):
    im = Image.open(path).convert("RGB")
    a = np.asarray(im).astype(np.int16)
    border = np.concatenate([a[0], a[-1], a[:, 0], a[:, -1]])
    bg = np.median(border, axis=0)
    dist = np.abs(a - bg).max(axis=2)
    return im, dist > 24


def views(mask):
    cols = mask.sum(axis=0)
    out, start = [], None
    for x, c in enumerate(cols):
        if c > 0 and start is None:
            start = x
        elif c == 0 and start is not None:
            if x - start > 20:
                out.append((start, x))
            start = None
    if start is not None:
        out.append((start, len(cols)))
    boxes = []
    for x0, x1 in out:
        sub = mask[:, x0:x1]
        rows = np.where(sub.any(axis=1))[0]
        boxes.append((x0, rows.min(), x1, rows.max() + 1))
    return boxes


def main():
    im, mask = load_mask(SRC)
    boxes = views(mask)
    print("views:", boxes)
    profile = max(boxes, key=lambda b: b[2] - b[0])
    x0, y0, x1, y1 = profile
    pw, ph = x1 - x0, y1 - y0
    print("profile:", profile, "size", pw, ph)

    crop = im.crop((x0, y0, x1, y1)).resize((64, 64), Image.LANCZOS)
    crop.save(OUT_TEX)
    print("texture ->", OUT_TEX)

    sub = mask[y0:y1, x0:x1]
    sx = 16.0 / pw
    sy = 16.0 / ph
    # model space: y up, artwork y down
    def my(py):
        return 16.0 - (py + (y1 - y0) * 0) * 0  # placeholder, replaced below

    elements = []
    step = pw / float(BANDS)
    for i in range(BANDS):
        cxa = int(round(i * step))
        cxb = int(round((i + 1) * step))
        if cxb <= cxa:
            continue
        strip = sub[:, cxa:cxb]
        rows = np.where(strip.any(axis=1))[0]
        if len(rows) == 0:
            continue
        ra, rb = int(rows.min()), int(rows.max()) + 1
        xa, xb = cxa * sx, cxb * sx
        ya, yb = (ph - rb) * sy, (ph - ra) * sy
        height = yb - ya
        depth = max(0.55, height * DEPTH_RATIO)
        u0, u1 = cxa * 16.0 / pw, cxb * 16.0 / pw
        v0, v1 = ra * 16.0 / ph, rb * 16.0 / ph
        def face(u_a, v_a, u_b, v_b):
            return {"uv": [round(u_a, 3), round(v_a, 3), round(u_b, 3), round(v_b, 3)], "texture": "#0"}
        # elliptical cross-section: every row of the slice shrinks in depth toward top/bottom,
        # so the body is round instead of a stack of slabs
        rows_n = ROWS
        cy = (ya + yb) / 2.0
        half = max(height / 2.0, 0.2)
        dmax = max(0.55, height * DEPTH_RATIO)
        dy = height / rows_n
        for j in range(rows_n):
            ry0 = ya + j * dy
            ry1 = ry0 + dy
            t = ((ry0 + ry1) / 2.0 - cy) / half
            t = max(-0.97, min(0.97, t))
            d = max(0.10, dmax * (1.0 - t * t) ** 0.5)
            vj0 = v0 + (v1 - v0) * (j / float(rows_n))
            vj1 = v0 + (v1 - v0) * ((j + 1) / float(rows_n))
            elements.append({
                "name": "b%02d_%d" % (i, j),
                "from": [round(xa, 3), round(ry0, 3), round(8 - d / 2, 3)],
                "to": [round(xb, 3), round(ry1, 3), round(8 + d / 2, 3)],
                "faces": {
                    "north": face(u0, vj0, u1, vj1),
                    "south": face(u1, vj0, u0, vj1),
                    "east":  face(u1 - 0.03, vj0, u1, vj1),
                    "west":  face(u0, vj0, u0 + 0.03, vj1),
                    "up":    face(u0, vj0, u1, vj0 + 0.03),
                    "down":  face(u0, vj1 - 0.03, u1, vj1),
                },
            })

    base_display = {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
        "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
        "ground": {"rotation": [0, 90, 0], "translation": [0, 4, 0], "scale": [0.5, 0.5, 0.5]},
        "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 4, 0], "scale": [1, 1, 1]},
    }

    model = {
        "credit": "orcasword",
        "textures": {"0": TEX, "particle": TEX},
        "gui_light": "front",
        "display": base_display,
        "elements": elements,
    }
    with open(os.path.join(MODELS, "fat_fish_3d.json"), "w", encoding="utf-8") as f:
        json.dump(model, f, indent=2)

    for i in range(11):
        s = 3.20 + 0.20 * i
        d = json.loads(json.dumps(base_display))
        for k in d:
            d[k]["scale"] = [round(d[k]["scale"][0] * s, 4)] * 3
        name = "fat_fish.json" if i == 0 else "fat_fish_%d.json" % i
        with open(os.path.join(MODELS, name), "w", encoding="utf-8") as f:
            json.dump({"parent": "orcasword:item/fat_fish_3d", "display": d}, f, indent=2)

    print("elements:", len(elements))
    print("scale range: %.2f .. %.2f" % (3.20, 3.20 + 0.20 * 10))


if __name__ == "__main__":
    main()