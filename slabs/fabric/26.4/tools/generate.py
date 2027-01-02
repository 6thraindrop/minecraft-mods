"""Slabs! 모드의 모델, 전리품, 태그, 조합법, 이름을 바닐라 반블록에서 만든다. slabs 폴더에서 `python tools/generate.py`로 돌린다."""
import json
import re
import shutil
import zipfile
from pathlib import Path

MOD = "slabs"
ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/generated"
ASSETS = OUT / "assets" / MOD
DATA = OUT / "data" / MOD
VERSION = re.search(r"^minecraft_version=(.+)$", (ROOT / "gradle.properties").read_text(encoding="utf-8"), re.M)[1].strip()
LOOM = Path.home() / ".gradle/caches/fabric-loom"
JAR = zipfile.ZipFile(LOOM / VERSION / "minecraft-client.jar")
FILES = [name for name in JAR.namelist() if name.endswith(".json")]
# 반블록끼리만 묶은 태그. 세로 반블록과 미니는 반블록 재료로 쓰이지 않게 여기에는 넣지 않는다
SLAB_TAGS = {"slabs", "wooden_slabs", "wool_slabs", "concrete_slabs"}
# 옆면에 반블록 전용 줄무늬가 있어, 세우거나 잘게 나누면 어색하다. 온전한 블록의 그림을 쓴다
PLAIN_SIDES = {"smooth_stone_slab", "polished_calcite_slab"}


def read(name):
    return json.loads(JAR.read(name))


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def korean():
    index = max((LOOM / "assets/indexes").glob(f"{VERSION}-*.json"), key=lambda path: path.stat().st_mtime)
    value = json.loads(index.read_text(encoding="utf-8"))["objects"]["minecraft/lang/ko_kr.json"]["hash"]
    return json.loads((LOOM / "assets/objects" / value[:2] / value).read_text(encoding="utf-8"))


def own(name):
    return f"{MOD}:{name}"


def slabs():
    """블록 등록 순서 대신 이름순. 순서가 필요한 창작 탭은 게임 안에서 정한다."""
    found = (name.split("/")[-1][:-5] for name in FILES if re.fullmatch(r"data/minecraft/loot_table/blocks/\w+_slab\.json", name))
    return sorted(set(found) - {"petrified_oak_slab"})


# ---- 모델 ----

def box(start, end, cull):
    """온전한 블록에서 그 부분만 잘라 낸 모양. 그림 위치는 게임이 자리에서 정한다."""
    faces = {}
    for side, axis, edge in (("down", 1, 0), ("up", 1, 16), ("north", 2, 0), ("south", 2, 16), ("west", 0, 0), ("east", 0, 16)):
        texture = {"down": "#bottom", "up": "#top"}.get(side, "#side")
        faces[side] = {"texture": texture}
        if cull and (start if edge == 0 else end)[axis] == edge:
            faces[side]["cullface"] = side
    return {"from": start, "to": end, "faces": faces}


def templates():
    def template(name, start, end, **extra):
        write(ASSETS / f"models/block/template_{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": "#side"}, **extra, "elements": [box(start, end, True)]})

    template("middle_slab", [0, 4, 0], [16, 12, 16])
    template("vertical_slab", [0, 0, 0], [16, 16, 8])
    template("vertical_slab_middle", [0, 0, 4], [16, 16, 12])
    # 아이템으로만 보인다
    template("mini", [4, 4, 4], [12, 12, 12], display={
        "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
    })


def banded(textures):
    """줄무늬가 있는 옆면은 중앙 반블록에서도 아래 반블록의 그림을 그대로 쓴다."""
    element = box([0, 4, 0], [16, 12, 16], True)
    for side in ("north", "south", "west", "east"):
        element["faces"][side]["uv"] = [0, 8, 16, 16]
    return {"parent": own("block/template_middle_slab"), "textures": textures, "elements": [element]}


def looks(slab, material):
    variants = read(f"assets/minecraft/blockstates/{slab}.json")["variants"]
    half = read("assets/minecraft/models/" + variants["type=bottom"]["model"].split(":")[1] + ".json")
    textures = half["textures"]
    plain = {**textures, "side": textures["top"]} if slab in PLAIN_SIDES else textures
    middle, vertical, mini = f"{material}_middle_slab", f"{material}_vertical_slab", f"{material}_mini"

    def model(name, template, skin):
        write(ASSETS / f"models/block/{name}.json", {"parent": own(f"block/template_{template}"), "textures": skin})

    if slab in PLAIN_SIDES:
        write(ASSETS / f"models/block/{middle}.json", banded(textures))
        write(ASSETS / f"models/block/{vertical}_double.json", {"parent": "minecraft:block/cube_all", "textures": {"all": textures["top"]}})
        double = {"model": own(f"block/{vertical}_double")}
    else:
        model(middle, "middle_slab", textures)
        double = variants["type=double"]
    model(vertical, "vertical_slab", plain)
    model(f"{vertical}_middle", "vertical_slab_middle", plain)
    model(mini, "mini", plain)
    write(ASSETS / f"blockstates/{middle}.json", {"variants": {"": {"model": own(f"block/{middle}")}}})

    def turned(name, y):
        return {"model": own(f"block/{name}"), **({"y": y, "uvlock": True} if y else {})}

    states = {}
    for axis, low, high, across in (("x", 270, 90, 90), ("z", 0, 180, 0)):
        states[f"axis={axis},place=low"] = turned(vertical, low)
        states[f"axis={axis},place=middle"] = turned(f"{vertical}_middle", across)
        states[f"axis={axis},place=high"] = turned(vertical, high)
        states[f"axis={axis},place=double"] = double
    write(ASSETS / f"blockstates/{vertical}.json", {"variants": states})
    for name in (vertical, mini):
        write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": own(f"block/{name}")}})


# ---- 전리품, 태그 ----

def loot(name, counts):
    write(DATA / f"loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": own(name), "modifier": [
            *({
                "type": "minecraft:set_count", "count": count,
                "condition": {"type": "minecraft:match_block", "blocks": own(name), "state": state},
            } for state, count in counts),
            {"type": "minecraft:explosion_decay"},
        ]}]}],
        "random_sequence": own(f"blocks/{name}"),
    })


def tags(materials, kind, parts):
    prefix = f"data/minecraft/tags/{kind}/"
    values = {name[len(prefix):-5]: [v if isinstance(v, str) else v["id"] for v in read(name)["values"]] for name in FILES if name.startswith(prefix)}

    def members(tag):
        """이 태그에 바로 들었거나 반블록 태그를 거쳐 든 것만. 나머지는 위쪽 태그가 알아서 잇는다."""
        found = set()
        for value in values.get(tag, []):
            if not value.startswith("#"):
                found.add(value.split(":")[1])
            elif value.split(":")[1] in SLAB_TAGS:
                found |= members(value.split(":")[1])
        return found

    for tag in sorted(set(values) - SLAB_TAGS - {"ancient_city_replaceable"}):
        inside = members(tag)
        added = [own(f"{material}_{part}") for part in parts for slab, material in materials if slab in inside]
        if added:
            write(OUT / f"data/minecraft/tags/{kind}/{tag}.json", {"values": added})


# ---- 조합법 ----

def recipe(name, data, unlocked_by):
    write(DATA / f"recipe/{name}.json", data)
    write(DATA / f"advancement/recipes/building_blocks/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_material": {"conditions": {"items": [{"items": unlocked_by}]}, "trigger": "minecraft:inventory_changed"},
            "has_the_recipe": {"conditions": {"recipes": own(name)}, "trigger": "minecraft:recipe_unlocked"},
        },
        "requirements": [["has_the_recipe", "has_material"]],
        "rewards": {"recipes": [own(name)]},
    })


def recipes(slab, material, cuts):
    half, vertical, mini = f"minecraft:{slab}", own(f"{material}_vertical_slab"), own(f"{material}_mini")

    def result(item, count):
        return {"id": item, **({"count": count} if count > 1 else {})}

    def shaped(name, group, pattern, key, item, count):
        recipe(name, {"type": "minecraft:crafting_shaped", "category": "building", "group": own(group), "key": {"#": key}, "pattern": pattern, "result": result(item, count)}, key)

    def shapeless(name, group, key, item, count):
        recipe(name, {"type": "minecraft:crafting_shapeless", "category": "building", "group": own(group), "ingredients": [key], "result": result(item, count)}, key)

    shaped(f"{material}_vertical_slab", "vertical_slab", ["#", "#", "#"], half, vertical, 3)
    shapeless(f"{slab}_from_vertical_slab", "slab_from_vertical_slab", vertical, half, 1)
    shapeless(f"{material}_mini", "mini", half, mini, 4)
    shaped(f"{slab}_from_minis", "slab_from_minis", ["##", "##"], mini, half, 1)
    for source, count in cuts.get(half, []):
        short = source.split(":")[1]
        recipe(f"{material}_vertical_slab_from_{short}_stonecutting", {"type": "minecraft:stonecutting", "ingredient": source, "result": result(vertical, count)}, source)


def waxing(materials):
    for slab, material in materials:
        if not slab.startswith("waxed_"):
            continue
        for part in ("vertical_slab", "mini"):
            raw, waxed = own(f"{material[6:]}_{part}"), own(f"{material}_{part}")
            recipe(f"{material}_{part}_from_honeycomb", {
                "type": "minecraft:crafting_shapeless", "category": "building", "group": waxed, "ingredients": [raw, "minecraft:honeycomb"], "result": {"id": waxed},
            }, raw)


def stonecutting():
    cuts = {}
    for name in FILES:
        if name.startswith("data/minecraft/recipe/") and name.endswith("_stonecutting.json"):
            data = read(name)
            assert isinstance(data["ingredient"], str) and not data["ingredient"].startswith("#"), name
            cuts.setdefault(data["result"]["id"], []).append((data["ingredient"], data["result"].get("count", 1)))
    return cuts


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    materials = [(slab, slab.removesuffix("_slab")) for slab in slabs()]
    cuts = stonecutting()
    english, hangul = read("assets/minecraft/lang/en_us.json"), korean()
    names = {"en_us": {"itemGroup.slabs": "Slabs!"}, "ko_kr": {"itemGroup.slabs": "Slabs!"}}
    templates()
    for slab, material in materials:
        looks(slab, material)
        loot(f"{material}_vertical_slab", [({"place": "double"}, 2)])
        loot(f"{material}_mini", [({"count": str(count)}, count) for count in range(2, 9)])
        recipes(slab, material, cuts)
        key = f"block.minecraft.{slab}"
        assert english[key].endswith(" Slab") and hangul[key].endswith(" 반 블록"), key
        for part, en, ko in (("vertical_slab", "Vertical Slab", "세로 반 블록"), ("mini", "Mini", "미니")):
            names["en_us"][f"block.{MOD}.{material}_{part}"] = english[key].removesuffix("Slab") + en
            names["ko_kr"][f"block.{MOD}.{material}_{part}"] = hangul[key].removesuffix("반 블록") + ko
    waxing(materials)
    tags(materials, "block", ("middle_slab", "vertical_slab", "mini"))
    tags(materials, "item", ("vertical_slab", "mini"))
    for language, entries in names.items():
        write(ASSETS / f"lang/{language}.json", entries)
    for kind, ticks in (("wood", 150), ("wool", 50)):
        fuel = read(f"data/minecraft/context_int_provider/cooking/time_{kind}_slabs.json")
        assert fuel["left"] == ticks, fuel
        write(DATA / f"context_int_provider/cooking/time_{kind}_minis.json", {**fuel, "left": ticks // 4})
    print(f"반블록 {len(materials)}종, 파일 {sum(path.is_file() for path in OUT.rglob('*'))}개")


main()
