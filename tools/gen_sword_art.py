"""Build the 3D orca sword straight from the artwork sprite (P图需求 (1).png -> orca_blade.png).

Silhouette per row comes from the sprite alpha, front/back faces map the sprite 1:1,
side faces sample the sprite edge so the bevel keeps the painted colours.
Writes assets/orcasword/models/item/orca_blade_3d.json + the 31 CMD wrapper models.
"""
import json, os
from PIL import Image

MODELS = r"D:\Apps\mcport\orcasword\src\main\resources\assets\orcasword\models\item"
SPRITE = r"D:\Apps\mcport\orcasword\src\main\resources\assets\orcasword\textures\item\orca_blade.png"
TEX = "orcasword:item/orca_blade"

TILT = 45.0  # baked so the painting sits diagonal inside the quad, exactly like vanilla sword art

HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 45 - TILT], "translation": [-3.48, 5.17, 1.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand":  {"rotation": [0, 90, -45 + TILT], "translation": [-3.48, 5.17, 1.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 17 - TILT], "translation": [-2.35, 4.37, 2.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand":  {"rotation": [0, 90, -17 + TILT], "translation": [-2.35, 4.37, 2.13], "scale": [0.68, 0.68, 0.68]},
    "ground": {"translation": [0, 4, 0.25], "scale": [0.5, 0.5, 0.5]},
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 4, 0], "scale": [1, 1, 1]},
}

IM = Image.open(SPRITE).convert("RGBA")


def span(y0, y1):
    px = IM.load()
    xs = [x for y in range(y0, y1) for x in range(64) if px[x, y][3] > 40]
    if not xs:
        return None
    return min(xs), max(xs) + 1


def box(name, x0, x1, py0, py1, thick):
    ylo = 16.0 - py1 / 4.0
    yhi = 16.0 - py0 / 4.0
    u0, u1 = x0 / 4.0, x1 / 4.0
    v0, v1 = py0 / 4.0, py1 / 4.0
    def face(u_a, v_a, u_b, v_b):
        return {"uv": [round(u_a, 3), round(v_a, 3), round(u_b, 3), round(v_b, 3)], "texture": "#0"}
    return {
        "name": name,
        "from": [round(x0 / 4.0, 3), round(ylo, 3), round(8 - thick / 2, 3)],
        "to": [round(x1 / 4.0, 3), round(yhi, 3), round(8 + thick / 2, 3)],
        "rotation": {"angle": 45, "axis": "z", "origin": [8, 8, 8]},
        "faces": {
            "north": face(u0, v0, u1, v1),
            "south": face(u1, v0, u0, v1),
            "east":  face(u1 - 0.25, v0, u1, v1),
            "west":  face(u0, v0, u0 + 0.25, v1),
            "up":    face(u0, v0, u1, v0 + 0.25),
            "down":  face(u0, v1 - 0.25, u1, v1),
        },
    }


def band(name, py0, py1, thick, bevel=True):
    sp = span(py0, py1)
    if not sp:
        return []
    x0, x1 = sp
    if not bevel or (x1 - x0) < 5:
        return [box(name, x0, x1, py0, py1, thick)]
    w = x1 - x0
    a, b = x0 + w * 0.30, x1 - w * 0.30
    return [
        box(name + "_l", x0, a, py0, py1, thick * 0.55),
        box(name + "_c", a, b, py0, py1, thick),
        box(name + "_r", b, x1, py0, py1, thick * 0.55),
    ]


def scaled_display(n):
    sx = 1.0 + 0.040 * n
    sy = 1.0 + 0.025 * n
    out = {}
    for k, v in HANDHELD.items():
        d = json.loads(json.dumps(v))
        if "scale" in d:
            d["scale"] = [round(d["scale"][0] * sx, 4), round(d["scale"][1] * sy, 4), round(d["scale"][2], 4)]
        out[k] = d
    return out


def main():
    elements = []
    elements += band("tip_a", 0, 3, 0.22, bevel=False)
    elements += band("tip_b", 3, 7, 0.28, bevel=False)
    elements += band("blade_a", 7, 20, 0.34, bevel=False)
    elements += band("blade_b", 20, 37, 0.38, bevel=False)
    elements += band("guard", 37, 46, 0.62, bevel=False)
    elements += band("grip", 46, 57, 0.42, bevel=False)
    elements += band("pommel", 57, 64, 0.52, bevel=False)

    model = {
        "credit": "orcasword",
        "textures": {"0": TEX, "particle": TEX},
        "gui_light": "front",
        "elements": elements,
        "display": scaled_display(0),
    }
    with open(os.path.join(MODELS, "orca_blade_3d.json"), "w", encoding="utf-8") as f:
        json.dump(model, f, indent=2)

    overrides = [{"predicate": {"custom_model_data": i}, "model": "orcasword:item/orca_blade_%d" % i}
                 for i in range(1, 31)]
    base = {"parent": "orcasword:item/orca_blade_3d", "display": scaled_display(0), "overrides": overrides}
    with open(os.path.join(MODELS, "orca_blade.json"), "w", encoding="utf-8") as f:
        json.dump(base, f, indent=2)
    for i in range(1, 31):
        w = {"parent": "orcasword:item/orca_blade_3d", "display": scaled_display(i)}
        with open(os.path.join(MODELS, "orca_blade_%d.json" % i), "w", encoding="utf-8") as f:
            json.dump(w, f, indent=2)

    print("elements:", len(elements))
    for e in elements[:3]:
        print(e["name"], e["from"], "->", e["to"])


if __name__ == "__main__":
    main()