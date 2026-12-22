"""Flat sprite sword: the cut-out artwork (P图需求 (1).png) used directly as an item texture.

No elements, no extrusion - the model is exactly the picture, with the usual 30 growth
steps expressed as display scale.
"""
import json, os

MODELS = r"D:\Apps\mcport\orcasword\src\main\resources\assets\orcasword\models\item"
TEX = "orcasword:item/orca_blade"

BASE = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 5.0, -6], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand":  {"rotation": [0, 90, -55], "translation": [0, 5.0, -6], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 6.0, -6], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand":  {"rotation": [0, 90, -25], "translation": [1.13, 6.0, -6], "scale": [0.68, 0.68, 0.68]},
    "ground": {"translation": [0, 4, 0.25], "scale": [0.5, 0.5, 0.5]},
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 4, 0], "scale": [1, 1, 1]},
}


def scaled(n):
    sx = 1.0 + 0.040 * n
    sy = 1.0 + 0.025 * n
    out = {}
    for k, v in BASE.items():
        d = json.loads(json.dumps(v))
        if "scale" in d:
            d["scale"] = [round(d["scale"][0] * sx, 4), round(d["scale"][1] * sy, 4), round(d["scale"][2], 4)]
        out[k] = d
    return out


def main():
    overrides = [{"predicate": {"custom_model_data": i}, "model": "orcasword:item/orca_blade_%d" % i}
                 for i in range(1, 31)]
    base = {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": TEX},
        "gui_light": "front",
        "display": scaled(0),
        "overrides": overrides,
    }
    with open(os.path.join(MODELS, "orca_blade.json"), "w", encoding="utf-8") as f:
        json.dump(base, f, indent=2)
    for i in range(1, 31):
        m = {
            "parent": "minecraft:item/handheld",
            "textures": {"layer0": TEX},
            "gui_light": "front",
            "display": scaled(i),
        }
        with open(os.path.join(MODELS, "orca_blade_%d.json" % i), "w", encoding="utf-8") as f:
            json.dump(m, f, indent=2)
    # drop the obsolete 3d body so nothing keeps pointing at it
    p3d = os.path.join(MODELS, "orca_blade_3d.json")
    if os.path.exists(p3d):
        os.remove(p3d)
    print("flat models written: 31, removed:", os.path.basename(p3d) if not os.path.exists(p3d) else "nothing")


if __name__ == "__main__":
    main()