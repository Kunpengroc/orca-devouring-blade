"""生成二级/三级喂食盆的全部资源：贴图、blockstate、模型、掉落、配方、语言。"""
import json, os, colorsys
from PIL import Image

ROOT = r"D:\Apps\mcport\orcasword\src\main\resources"
RES = os.path.join(ROOT, "assets", "orcasword")
DATA = os.path.join(ROOT, "data", "orcasword")


def tint(src_name, dst_name, hue_shift, sat_mul=1.0, val_mul=1.0):
    src = os.path.join(RES, "textures", "block", src_name)
    dst = os.path.join(RES, "textures", "block", dst_name)
    im = Image.open(src).convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            h = (h + hue_shift) % 1.0
            s = min(1.0, s * sat_mul)
            v = min(1.0, v * val_mul)
            rr, gg, bb = colorsys.hsv_to_rgb(h, s, v)
            px[x, y] = (int(rr * 255), int(gg * 255), int(bb * 255), a)
    im.save(dst)
    return dst


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


variants = [
    # (suffix, hue_shift, sat_mul, val_mul)
    ("_2", 0.42, 1.15, 1.05),
    ("_3", 0.62, 1.05, 0.55),
    ("_4", 0.80, 1.20, 0.90),
]

for suffix, hue, sat, val in variants:
    tint("basin_side.png", "basin_side%s.png" % suffix, hue, sat, val)
    tint("basin_top.png", "basin_top%s.png" % suffix, hue, sat, val)
    tint("basin_water.png", "basin_water%s.png" % suffix, hue, sat, val)

    block_name = "feeding_basin" + suffix
    write(os.path.join(RES, "blockstates", block_name + ".json"),
          {"variants": {"": {"model": "orcasword:block/" + block_name}}})

    model = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "orcasword:block/basin_side" + suffix,
            "side": "orcasword:block/basin_side" + suffix,
            "top": "orcasword:block/basin_top" + suffix,
            "water": "orcasword:block/basin_water" + suffix,
        },
        "elements": [
            {"from": [0, 0, 0], "to": [16, 3, 16],
             "faces": {
                 "down": {"texture": "#side", "cullface": "down"},
                 "up": {"texture": "#top"},
                 "north": {"texture": "#side", "cullface": "north"},
                 "south": {"texture": "#side", "cullface": "south"},
                 "west": {"texture": "#side", "cullface": "west"},
                 "east": {"texture": "#side", "cullface": "east"},
             }},
            {"from": [0, 3, 0], "to": [16, 10, 2],
             "faces": {"up": {"texture": "#water"}, "north": {"texture": "#side"},
                       "south": {"texture": "#side"}, "west": {"texture": "#side"}, "east": {"texture": "#side"}}},
            {"from": [0, 3, 14], "to": [16, 10, 16],
             "faces": {"up": {"texture": "#water"}, "north": {"texture": "#side"},
                       "south": {"texture": "#side"}, "west": {"texture": "#side"}, "east": {"texture": "#side"}}},
            {"from": [0, 3, 2], "to": [2, 10, 14],
             "faces": {"up": {"texture": "#water"}, "north": {"texture": "#side"},
                       "south": {"texture": "#side"}, "west": {"texture": "#side"}, "east": {"texture": "#side"}}},
            {"from": [14, 3, 2], "to": [16, 10, 14],
             "faces": {"up": {"texture": "#water"}, "north": {"texture": "#side"},
                       "south": {"texture": "#side"}, "west": {"texture": "#side"}, "east": {"texture": "#side"}}},
            {"from": [2, 3, 2], "to": [14, 4, 14], "faces": {"up": {"texture": "#water"}}},
        ],
    }
    write(os.path.join(RES, "models", "block", block_name + ".json"), model)
    write(os.path.join(RES, "models", "item", block_name + ".json"),
          {"parent": "orcasword:block/" + block_name})

    write(os.path.join(DATA, "loot_table", "blocks", block_name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1, "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": "orcasword:" + block_name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

# 配方：二级 = 基础盆 + 海晶碎片/晶体；三级 = 二级盆 + 黑曜石/下界合金
write(os.path.join(DATA, "recipe", "feeding_basin_2.json"), {
    "type": "minecraft:crafting_shaped",
    "category": "misc",
    "pattern": ["PSP", "SBS", "PSP"],
    "key": {
        "P": {"item": "minecraft:prismarine_shard"},
        "S": {"item": "minecraft:prismarine_crystals"},
        "B": {"item": "orcasword:feeding_basin"},
    },
    "result": {"id": "orcasword:feeding_basin_2", "count": 1},
})

write(os.path.join(DATA, "recipe", "feeding_basin_3.json"), {
    "type": "minecraft:crafting_shaped",
    "category": "misc",
    "pattern": ["DND", "NBN", "DND"],
    "key": {
        "D": {"item": "minecraft:dark_prismarine"},
        "N": {"item": "minecraft:netherite_ingot"},
        "B": {"item": "orcasword:feeding_basin_2"},
    },
    "result": {"id": "orcasword:feeding_basin_3", "count": 1},
})

write(os.path.join(DATA, "recipe", "feeding_basin_4.json"), {
    "type": "minecraft:crafting_shaped",
    "category": "misc",
    "pattern": ["HNH", "NBN", "HNH"],
    "key": {
        "H": {"item": "minecraft:heart_of_the_sea"},
        "N": {"item": "minecraft:nether_star"},
        "B": {"item": "orcasword:feeding_basin_3"},
    },
    "result": {"id": "orcasword:feeding_basin_4", "count": 1},
})

# 语言
for lang, names in (("zh_cn", ("海晶喂食盆", "深渊喂食盆", "鲸落喂食盆")),
                    ("en_us", ("Prismarine Feeding Basin", "Abyss Feeding Basin", "Whale Fall Feeding Basin"))):
    path = os.path.join(RES, "lang", lang + ".json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    data["block.orcasword.feeding_basin_2"] = names[0]
    data["block.orcasword.feeding_basin_3"] = names[1]
    data["block.orcasword.feeding_basin_4"] = names[2]
    write(path, data)

print("basins done:", sorted(os.listdir(os.path.join(RES, "textures", "block"))))