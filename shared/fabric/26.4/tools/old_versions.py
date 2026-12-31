"""26.4용으로 만든 데이터 파일을 옛 마인크래프트의 형식으로 바꾼다.

사용법: python tools/old_versions.py <모드 폴더> <버전> [쓸 폴더]
예: python tools/old_versions.py irrigation 1.20.1
<모드 폴더>/src/main/generated(없으면 resources)를 읽어 <모드 폴더>/<버전>/src/main/generated에 새로 쓴다. 쓸 폴더를 적으면 그곳에 쓴다. 결과는 직접 고치지 않는다.

버전은 폴더 이름이다. 그 폴더로 만든 파일은 이웃 버전에서도 쓴다(1.21.11은 1.21.5부터, 1.21.4는 1.21.2부터, 1.21.1은 1.20.5~1.21.1, 1.20.1은 1.20~1.20.4, 26.2는 26.1~26.2).

급수, 작물, 계절, 낚시, 요리 모드가 쓰는 형식만 안다. 모르는 것이 나오면 멈춘다.
"""
import gzip
import json
import shutil
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSIONS = ("1.21.11", "1.21.4", "1.21.1", "1.20.1")
# 26.3은 26.4와 형식이 같고 없는 바이옴만 다르다. 26.2는 전리품과 지형의 형식이 1.21.11에 가깝고, 거래는 26.4처럼 데이터 파일이다
MODERN = ("26.3", "26.2")
# 1.21에서 폴더 이름이 바뀌었다
OLD_FOLDERS = {"recipe": "recipes", "advancement": "advancements", "loot_table": "loot_tables", "tags/block": "tags/blocks", "tags/item": "tags/items", "structure": "structures"}
# 그 버전에 없는 바이옴. 태그에 이름이 있으면 태그 전체를 못 읽는다
NEW_BIOMES = {"minecraft:dappled_forest": ("26.2", *VERSIONS), "minecraft:ice_caves": (*MODERN, *VERSIONS), "minecraft:sulfur_caves": VERSIONS, "minecraft:pale_garden": ("1.21.1", "1.20.1")}
# 그 폴더의 파일을 쓰는 버전 가운데 몇에만 있는 바이옴
SOME_BIOMES = {"minecraft:pale_garden": ("1.21.4",), "minecraft:sulfur_caves": ("26.2",)}
# 26.2까지 없는 아이템. 태그에서 뺀다
NEW_ITEMS = ("minecraft:shelf_mushroom",)
# 1.21.4까지 없는 태그. 조리법이 쓰면 만들어 넣는다. 1.21.5의 색이 다른 달걀은 게임의 태그에 있다
MISSING_TAGS = {"minecraft:eggs": ["minecraft:egg"]}
# 1.20.6까지의 Fabric API에는 없거나 이름이 다른 태그. 태그 파일이 부르면 바닐라의 것을 적는다. 있는 버전에서는 합쳐진다
COMMON_TAGS = {
    "c:foods/bread": ["minecraft:bread"],
    "c:foods/vegetable": [f"minecraft:{one}" for one in ("carrot", "golden_carrot", "potato", "baked_potato", "beetroot")],
    "c:villager_job_sites": [f"minecraft:{one}" for one in (
        "barrel", "blast_furnace", "brewing_stand", "cartography_table", "cauldron", "composter", "fletching_table",
        "grindstone", "lectern", "loom", "smithing_table", "smoker", "stonecutter"
    )],
}
# 폴더의 파일을 쓰는 가장 낮은 버전의 데이터 번호. 건물 파일에 적으면 더 높은 버전은 게임이 스스로 고쳐 읽는다
DATA_VERSIONS = {"26.2": 4786, "1.21.11": 4435, "1.21.4": 4080, "1.21.1": 3837, "1.20.1": 3463}
# 26.x의 이름 → 옛 버전에 있는 것
OLD_TAGS = {"#minecraft:substrate_overworld": ["#minecraft:dirt"]}
# 옛 버전에는 거래가 데이터 파일이 아니라서, 모드마다 파일 하나로 모으고 코드가 읽는다
OLD_MODELS = "resourcepacks/old_models"
TRADES = ("villager_trade", "trade_set", "tags/villager_trade")


def ingredient(value):
    """1.21.1까지는 재료를 이름만으로 적지 못한다."""
    if isinstance(value, list):
        return [ingredient(one) for one in value]
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def load_condition(data):
    """함께 깔린 모드를 보는 조건을 1.20.4까지의 형식으로 적는다."""
    data = dict(data)
    kind = data.pop("condition")
    if kind in ("fabric:any_mods_loaded", "fabric:all_mods_loaded") and set(data) == {"values"}:
        return {"condition": kind.replace("any_mods", "any_mod"), **data}
    if kind == "fabric:not" and set(data) == {"value"}:
        return {"condition": kind, "value": load_condition(data["value"])}
    if kind in ("fabric:and", "fabric:or") and set(data) == {"values"}:
        return {"condition": kind, "values": [load_condition(one) for one in data["values"]]}
    raise ValueError(f"모르는 조건: {kind} {data}")


COOKING = ("minecraft:smelting", "minecraft:smoking", "minecraft:blasting", "minecraft:campfire_cooking")


def cooked(result):
    if set(result) != {"id"}:
        raise ValueError(f"1.20.4까지는 구워서 하나만 나온다: {result}")
    return result["id"]


def recipe(data, before_components):
    """재료와 결과를 1.21.1까지의 형식으로 적는다."""
    kind = data["type"]
    if kind in ("thousand_dishes:cooking", "thousand_dishes:removed"):
        # 우리 코드가 어느 버전에서든 26.x의 형식으로 읽는다
        return
    if kind == "minecraft:crafting_shaped":
        data["key"] = {key: ingredient(value) for key, value in data["key"].items()}
    elif kind == "minecraft:crafting_shapeless":
        data["ingredients"] = [ingredient(value) for value in data["ingredients"]]
    elif kind in COOKING:
        data["ingredient"] = ingredient(data["ingredient"])
        if before_components:
            # 이 버전의 구이는 결과를 이름으로만 적는다
            data["result"] = cooked(data["result"])
            return
    else:
        raise ValueError(f"모르는 조합법: {kind}")
    if before_components:
        result = data["result"]
        if set(result) - {"id", "count"}:
            raise ValueError(f"1.20.4까지는 조합 결과에 정보를 붙이지 못한다: {result}")
        data["result"] = {"item": result["id"], "count": result.get("count", 1)}


def advancement(data, before_components):
    for criterion in data["criteria"].values():
        # 26.3부터 쓰는 이름. 옛 이름도 함께 적혀 있는 모드가 있다
        recipes = criterion["conditions"].pop("recipes", None)
        if recipes and "recipe" not in criterion["conditions"]:
            criterion["conditions"]["recipe"], = as_list(recipes)
        if before_components:
            conditions = criterion["conditions"]
            for item in conditions.get("items", [conditions["item"]] if "item" in conditions else ()):
                if item["items"].startswith("#"):
                    item["tag"] = item.pop("items")[1:]
                else:
                    item["items"] = [item["items"]]
    if before_components and "id" in data.get("display", {}).get("icon", {}):
        data["display"]["icon"]["item"] = data["display"]["icon"].pop("id")


SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
SILK_TOUCH = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
# 1.20.5와 1.20.6. 모르는 이름은 읽지 않고 넘어가서, 틀리게 적으면 마법이 붙은 도구가 모두 맞는다
SILK_TOUCH_1_20_5 = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
OLD_SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}
OLD_SILK_TOUCH = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}


def as_list(value):
    return value if isinstance(value, list) else [value]


def condition(data, before_components, before_enchantments=False):
    """전리품의 조건 하나. before_enchantments는 마법 부여가 데이터 파일이 아닌 1.20.6까지다."""
    if data == "minecraft:tool/can_shear":
        return OLD_SHEARS if before_components else SHEARS
    if data == "minecraft:tool/can_silk_touch":
        return OLD_SILK_TOUCH if before_components else SILK_TOUCH_1_20_5 if before_enchantments else SILK_TOUCH
    data = dict(data)
    kind = data.pop("type")
    if kind == "minecraft:match_block":
        out = {"condition": "minecraft:block_state_property", "block": data.pop("blocks")}
        if "state" in data:
            out["properties"] = data.pop("state")
    elif kind in ("minecraft:any_of", "minecraft:all_of"):
        out = {"condition": kind, "terms": [condition(one, before_components, before_enchantments) for one in data.pop("terms")]}
    elif kind == "minecraft:inverted":
        out = {"condition": kind, "term": condition(data.pop("term"), before_components, before_enchantments)}
    elif kind == "minecraft:location_check":
        predicate = data.pop("predicate")
        block = predicate.get("block", {})
        if set(predicate) != {"block"} or set(block) - {"blocks", "state"} or str(block["blocks"]).startswith("#"):
            raise ValueError(f"모르는 자리 조건: {predicate}")
        if before_components:
            block = {**block, "blocks": as_list(block["blocks"])}
        out = {"condition": kind, "predicate": {"block": block}, "offsetY": data.pop("offsetY")}
    elif kind == "minecraft:random_chance_with_enchanted_bonus":
        out = {"condition": kind, **data}
        if before_enchantments:
            # 옛 형식은 레벨마다 같은 만큼만 늘릴 수 있다
            bonus = data["enchanted_chance"]
            if data["enchantment"] != "minecraft:looting" or bonus["type"] != "minecraft:linear" or abs(data["unenchanted_chance"] + bonus["per_level_above_first"] - bonus["base"]) > 1e-9:
                raise ValueError(f"모르는 조건: {data}")
            out = {"condition": "minecraft:random_chance_with_looting", "chance": data["unenchanted_chance"], "looting_multiplier": bonus["per_level_above_first"]}
        data = {}
    elif kind in ("minecraft:random_chance", "minecraft:table_bonus", "minecraft:survives_explosion"):
        out = {"condition": kind, **data}
        data = {}
    else:
        raise ValueError(f"모르는 조건: {kind}")
    if data:
        raise ValueError(f"모르는 조건: {kind} {data}")
    return out


# 낚시 모드의 LocalCatch가 네더와 엔드에서 내는 것
VANILLA_FISH = {"minecraft:cod": 60, "minecraft:salmon": 25, "minecraft:tropical_fish": 2, "minecraft:pufferfish": 13}


def loot_part(data, before_components, before_enchantments=False, modern=False):
    """전리품 표의 묶음이나 항목 하나. 조건과 바꾸는 규칙은 목록으로 적는다."""
    if data.get("type") == "bountiful_seas:local_fish":
        if modern:
            # 26.1과 26.2에는 전리품 항목을 새로 만들 수 있어서 그대로 쓴다
            return data
        if {one["name"]: one["weight"] for one in data["elsewhere"]} != VANILLA_FISH:
            raise ValueError(f"LocalCatch.ELSEWHERE와 다르다: {data['elsewhere']}")
        return {"type": "minecraft:dynamic", "name": data["type"]}
    out = {}
    if data.get("type") == "minecraft:tag":
        data = dict(data)
        out["name"], out["expand"] = data.pop("items").removeprefix("#"), data.pop("expand")
    for key, value in data.items():
        if key == "condition":
            out["conditions"] = [condition(one, before_components, before_enchantments) for one in as_list(value)]
        elif key == "modifier":
            out["functions"] = []
            for one in as_list(value):
                one = dict(one)
                kind = one.pop("type")
                if kind == "minecraft:copy_components" and one == {"include": ["minecraft:custom_name"], "source": "block_entity"}:
                    if before_components:
                        kind, one = "minecraft:copy_name", {"source": "block_entity"}
                elif (kind, set(one)) not in (("minecraft:set_count", {"count"}), ("minecraft:explosion_decay", set())) and (kind, one.get("formula")) != ("minecraft:apply_bonus", "minecraft:ore_drops"):
                    raise ValueError(f"모르는 전리품 규칙: {kind} {one}")
                out["functions"].append({"function": kind, **one})
        elif key in ("entries", "children"):
            out[key] = [loot_part(one, before_components, before_enchantments, modern) for one in value]
        elif key in ("type", "name", "rolls"):
            out[key] = value
        else:
            raise ValueError(f"모르는 전리품: {key}")
    return out


def loot_table(data, before_components, before_enchantments, modern=False):
    if data["type"] not in ("minecraft:entity", "minecraft:block", "minecraft:block_interact", "minecraft:fishing") or set(data) - {"random_sequence"} != {"type", "pools"}:
        raise ValueError(f"모르는 전리품 표: {data['type']} {set(data)}")
    # block_interact는 1.21.9부터 있다. 우리 코드가 block의 조건으로 뽑는다
    kind = data["type"].replace("block_interact", "block") if not modern else data["type"]
    return {**data, "type": kind, "pools": [loot_part(pool, before_components, before_enchantments, modern) for pool in data["pools"]]}


def block_state(data):
    if isinstance(data, str):
        return {"Name": data}
    out = {"Name": data["id"]}
    if "properties" in data:
        out["Properties"] = data["properties"]
    return out


def state_provider(data):
    if isinstance(data, str) or "id" in data:
        return {"type": "minecraft:simple_state_provider", "state": block_state(data)}
    if data["type"] == "minecraft:weighted":
        return {"type": "minecraft:weighted_state_provider", "entries": [{"data": block_state(one["data"]), "weight": one["weight"]} for one in data["entries"]]}
    raise ValueError(f"모르는 블록 고르기: {data}")


def int_provider(value, version):
    """1.20.4까지는 범위를 한 겹 더 싸서 적는다."""
    if isinstance(value, int):
        return value
    kind = value["type"]
    if kind != "minecraft:uniform":
        raise ValueError(f"모르는 수: {value}")
    limits = {"min_inclusive": value.get("min_inclusive", value.get("min")), "max_inclusive": value.get("max_inclusive", value.get("max"))}
    return {"type": kind, "value": limits} if version == "1.20.1" else {"type": kind, **limits}


def feature(data, version):
    """지형에 놓는 것 하나. 26.x의 worldgen/feature를 worldgen/configured_feature로 바꾼다."""
    data = dict(data)
    kind = data.pop("type")
    if kind == "minecraft:simple_block":
        return {"type": kind, "config": {"to_place": state_provider(data.pop("to_place"))}}
    if kind == "minecraft:ore":
        return {"type": kind, "config": {**data, "targets": [{**one, "state": block_state(one["state"])} for one in data["targets"]]}}
    if kind == "minecraft:sequence":
        # 게임에는 없어서 요리 모드가 만든다
        return {"type": "thousand_dishes:sequence", "config": {"features": [{"feature": feature(one["feature"], version), "placement": [scatter(rule, version) for rule in one["placement"]]} for one in data["features"]]}}
    if kind != "minecraft:tree":
        raise ValueError(f"모르는 지형: {kind}")
    if data.pop("below_trunk_provider") != "minecraft:soil_beneath_tree" or data["decorators"]:
        raise ValueError(f"모르는 나무: {data}")
    if data["minimum_size"] != {"type": "minecraft:two_layers_feature_size"}:
        raise ValueError(f"모르는 나무 크기: {data['minimum_size']}")
    ground = {"dirt_provider": state_provider("minecraft:dirt"), "force_dirt": False}
    if version == "26.2":
        # 바닐라의 참나무와 같다
        kept = {"type": "minecraft:not", "predicate": {"type": "minecraft:matching_block_tag", "tag": "minecraft:cannot_replace_below_tree_trunk"}}
        ground = {"below_trunk_provider": {"type": "minecraft:rule_based_state_provider", "rules": [{"if_true": kept, "then": state_provider("minecraft:dirt")}]}}
    return {"type": kind, "config": {
        **data,
        **ground,
        "minimum_size": {**data["minimum_size"], "limit": 1, "lower_size": 0, "upper_size": 1},
        "foliage_placer": {key: value if key == "type" else int_provider(value, version) for key, value in data["foliage_placer"].items()},
        "foliage_provider": state_provider(data["foliage_provider"]),
        "trunk_provider": state_provider(data["trunk_provider"]),
    }}


def scatter(rule, version):
    """한 자리에서 여러 번, 고르게 흩어서 놓는 규칙."""
    if rule["type"] == "minecraft:count":
        return rule
    if rule["type"] == "minecraft:offset" and rule["x"] == rule["z"]:
        return {"type": "minecraft:random_offset", "xz_spread": int_provider(rule["x"], version), "y_spread": int_provider(rule["y"], version)}
    raise ValueError(f"모르는 자리 규칙: {rule}")


def block_predicate(data):
    kind = data["type"]
    if kind == "minecraft:all_of":
        return {"type": kind, "predicates": [block_predicate(one) for one in data["predicates"]]}
    if kind == "minecraft:would_survive":
        return {"type": kind, "state": block_state(data["state"])}
    if kind == "minecraft:matching_block_tag" and data["tag"] == "minecraft:air":
        return {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}
    if kind == "minecraft:matching_blocks" and set(data) == {"type", "blocks"}:
        return data
    raise ValueError(f"모르는 블록 조건: {data}")


def spread(value):
    """가운데에 많이 모이는 흩뿌림. 옛 random_patch가 흩뿌리는 방법과 같다."""
    if value == 0:
        return 0
    if value["type"] != "minecraft:trapezoid" or value["plateau"] != 0 or value["min"] != -value["max"]:
        raise ValueError(f"모르는 흩뿌림: {value}")
    return value["max"]


def underwater(data, version):
    """물속의 무더기. 물가에서는 가운데와 바이옴이 다를 때가 많아서, 26.x처럼 포기마다 바이옴을 본다."""
    out = []
    for rule in data["placement"]:
        if rule["type"] == "minecraft:offset":
            if rule["x"] != rule["z"] or rule["y"] != 0:
                raise ValueError(f"모르는 흩뿌림: {rule}")
            # 고른 수 둘을 더하면 가운데에 많이 모인다
            most = spread(rule["x"])
            for low, high in ((0, most), (-most, 0)):
                out.append({"type": "minecraft:random_offset", "xz_spread": int_provider({"type": "minecraft:uniform", "min": low, "max": high}, version), "y_spread": 0})
        elif rule["type"] == "minecraft:block_predicate_filter":
            out.append({"type": rule["type"], "predicate": block_predicate(rule["predicate"])})
        elif rule["type"] in ("minecraft:rarity_filter", "minecraft:in_square", "minecraft:count", "minecraft:heightmap", "minecraft:surface_water_depth_filter", "minecraft:biome"):
            out.append(rule)
        else:
            raise ValueError(f"모르는 자리 규칙: {rule}")
    return {"feature": data["feature"], "placement": out}


def modern_placed_feature(data):
    """26.1과 26.2. 규칙의 차례는 26.4와 같고, 흩뿌리는 규칙의 이름과 블록을 적는 방법만 다르다."""
    out = []
    for rule in data["placement"]:
        if rule["type"] == "minecraft:offset":
            if rule["x"] != rule["z"]:
                raise ValueError(f"모르는 흩뿌림: {rule}")
            rule = {"type": "minecraft:random_offset", "xz_spread": rule["x"], "y_spread": rule["y"]}
        elif rule["type"] == "minecraft:block_predicate_filter":
            rule = {"type": rule["type"], "predicate": block_predicate(rule["predicate"])}
        out.append(rule)
    return {"feature": data["feature"], "placement": out}


def placed_feature(data, version):
    """자리를 정한 지형. 한 무더기를 흩뿌리는 규칙은 옛 버전의 random_patch로 바꾼다."""
    if data["placement"][-1]["type"] == "minecraft:biome" and any(one["type"] == "minecraft:surface_water_depth_filter" and one["max_water_depth"] > 1 for one in data["placement"]):
        return underwater(data, version)
    name, before, patch = data["feature"], [], None
    after = before
    for rule in data["placement"]:
        kind = rule["type"]
        if kind == "minecraft:count" and patch is None:
            patch = {"tries": rule["count"]}
            after = []
        elif kind == "minecraft:offset" and patch is not None and "xz_spread" not in patch:
            if rule["x"] != rule["z"]:
                raise ValueError(f"모르는 흩뿌림: {rule}")
            patch["xz_spread"], patch["y_spread"] = spread(rule["x"]), spread(rule["y"])
        elif kind == "minecraft:block_predicate_filter":
            after.append({"type": kind, "predicate": block_predicate(rule["predicate"])})
        elif kind == "minecraft:biome":
            # 옛 버전은 흩뿌린 뒤에 바이옴을 보면 월드를 만들다 멈춘다. 바닐라처럼 무더기의 가운데에서, 땅 높이에서 본다
            heights = [one for one in data["placement"] if one["type"] == "minecraft:heightmap"]
            if not any(one in before for one in heights):
                before += heights
            before.append(rule)
        elif kind in ("minecraft:rarity_filter", "minecraft:in_square", "minecraft:heightmap", "minecraft:surface_water_depth_filter"):
            after.append(rule)
        else:
            raise ValueError(f"모르는 자리 규칙: {rule}")
    if patch is None:
        return {"feature": name, "placement": before}
    return {"feature": {"type": "minecraft:random_patch", "config": {**patch, "feature": {"feature": name, "placement": after}}}, "placement": before}


def tag(data, version):
    values = []
    for value in data["values"]:
        if value in NEW_ITEMS and version != "26.3":
            continue
        if version in NEW_BIOMES.get(value if isinstance(value, str) else value["id"], ()):
            continue
        if version in SOME_BIOMES.get(value if isinstance(value, str) else value["id"], ()):
            value = {"id": value, "required": False}
        values += OLD_TAGS.get(value, [value]) if isinstance(value, str) and version not in MODERN else [value]
    data["values"] = values


def trade(data):
    """거래 하나를 [받는 것, 개수, 주는 것, 개수, 횟수, 경험치]로 줄인다."""
    data = dict(data)
    wants, gives = data.pop("wants"), data.pop("gives")
    needs = data.pop("fabric:load_conditions", [])
    out = {"wants": wants["id"], "wants_count": wants.get("count", 1), "gives": gives["id"], "gives_count": gives.get("count", 1), "max_uses": data.pop("max_uses", 4), "xp": data.pop("xp", 1)}
    if data.pop("reputation_discount") != 0.05 or data or set(wants) - {"id", "count"} or set(gives) - {"id", "count"}:
        raise ValueError(f"모르는 거래: {data} {wants} {gives}")
    for need in needs:
        if need["condition"] != "fabric:any_mods_loaded":
            raise ValueError(f"모르는 거래 조건: {need}")
        out["any_mods"] = need["values"]
    return out


def trades(source):
    """모드 하나의 거래 묶음과, 그 가운데 몇 개를 고를지를 모은다."""
    all_trades, tags, sets = {}, {}, {}
    for path in sorted((source / "data").glob("*/villager_trade/**/*.json")):
        namespace, _, rest = path.relative_to(source / "data").as_posix().split("/", 2)
        all_trades[f"{namespace}:{rest.removesuffix('.json')}"] = trade(json.loads(path.read_text(encoding="utf-8")))
    for path in sorted((source / "data").glob("*/tags/villager_trade/**/*.json")):
        namespace, _, _, rest = path.relative_to(source / "data").as_posix().split("/", 3)
        tags[f"{namespace}:{rest.removesuffix('.json')}"] = [one if one.startswith("#") else all_trades[one] for one in (one if isinstance(one, str) else one["id"] for one in json.loads(path.read_text(encoding="utf-8"))["values"])]
    for path in sorted((source / "data").glob("*/trade_set/**/*.json")):
        namespace, _, rest = path.relative_to(source / "data").as_posix().split("/", 2)
        data = json.loads(path.read_text(encoding="utf-8"))
        if data["trades"]:
            sets[f"{namespace}:{rest.removesuffix('.json')}"] = {"trades": data["trades"].removeprefix("#"), "amount": data["amount"]}
    return {key: value for key, value in (("sets", sets), ("trades", {name: found for name, found in tags.items() if found})) if value}


def model(data):
    """1.21.5까지는 22.5도의 배수로만 기울일 수 있다."""
    for element in data.get("elements", ()):
        rotation = element.get("rotation")
        if rotation:
            rotation["angle"] = round(rotation["angle"] / 22.5) * 22.5


def item_model(data):
    """1.21.3까지는 아이템마다 모델 파일이 바로 있다."""
    model = data["model"]
    if model["type"] == "minecraft:condition" and model["property"] == "minecraft:fishing_rod/cast":
        # 찌를 던졌을 때의 모양은 원래 모양의 모델에 적는다. cast()가 한다
        model = model["on_false"]
    # 색은 1.21.3까지 코드로 넣는다
    if model["type"] != "minecraft:model" or set(model) - {"type", "model", "tints"}:
        raise ValueError(f"모르는 아이템 모양: {model}")
    return {"parent": model["model"]}


def cast(path, data):
    """1.21.3까지는 찌를 던졌을 때의 모양을 낚싯대의 모델 안에 적는다."""
    item = path.parents[2] / "items" / path.name
    found = json.loads(item.read_text(encoding="utf-8"))["model"] if item.exists() else {}
    if found.get("property") == "minecraft:fishing_rod/cast":
        data["overrides"] = [{"predicate": {"minecraft:cast": 1}, "model": found["on_true"]["model"]}]
    opened = path.with_name(f"{path.stem}_open.json")
    if opened.exists():
        # 1.21.1까지는 아이템에 붙인 번호로 펼친 모양을 고른다
        data["overrides"] = [{"predicate": {"minecraft:custom_model_data": 1}, "model": f"{path.parents[2].name}:item/{opened.stem}"}]


def tags_in(recipe):
    """조리법의 재료 가운데 태그의 이름."""
    return {name[1:] for one in recipe["ingredients"] for name in as_list(one) if name.startswith("#")}


def structure(source, target, version):
    """건물 파일. 26.x에서 블록의 이름을 적는 칸의 이름이 바뀌었다."""
    data = Nbt(gzip.decompress(source.read_bytes())).read()
    data["DataVersion"] = ("i", DATA_VERSIONS[version])
    kind, (inner, blocks) = data["palette"]
    names = {"id": "Name", "properties": "Properties"}
    data["palette"] = kind, (inner, [{names[key]: value for key, value in block.items()} for block in blocks])
    target.parent.mkdir(parents=True, exist_ok=True)
    # 시간을 적지 않아야 언제 만들어도 같은 파일이 된다
    target.write_bytes(gzip.compress(b"\x0a\x00\x00" + nbt_bytes("compound", data), mtime=0))


class Nbt:
    """건물 파일을 읽는다. 값마다 (종류, 값)으로 담아서 그대로 다시 쓸 수 있게 한다."""

    NUMBERS = {1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}

    def __init__(self, data):
        self.data = data
        self.at = 3

    def number(self, kind):
        value, = struct.unpack_from(f">{kind}", self.data, self.at)
        self.at += struct.calcsize(kind)
        return value

    def text(self):
        length = self.number("H")
        self.at += length
        return self.data[self.at - length:self.at]

    def read(self):
        out = {}
        while kind := self.number("b"):
            name = self.text().decode()
            out[name] = self.value(kind)
        return out

    def value(self, kind):
        if kind in self.NUMBERS:
            return self.NUMBERS[kind], self.number(self.NUMBERS[kind])
        if kind == 8:
            return "text", self.text()
        if kind == 9:
            inner = self.number("b")
            return "list", (inner, [self.read() if inner == 10 else self.value(inner)[1] for _ in range(self.number("i"))])
        if kind == 10:
            return "compound", self.read()
        raise ValueError(f"모르는 NBT: {kind}")


NBT_KINDS = {**{name: number for number, name in Nbt.NUMBERS.items()}, "text": 8, "list": 9, "compound": 10}


def nbt_bytes(kind, value):
    if kind == "text":
        return struct.pack(">H", len(value)) + value
    if kind == "list":
        inner, values = value
        name = next((name for name, number in NBT_KINDS.items() if number == inner), None)
        return struct.pack(">bi", inner, len(values)) + b"".join(nbt_bytes(name, one) for one in values)
    if kind == "compound":
        return b"".join(struct.pack(">b", NBT_KINDS[one]) + nbt_bytes("text", name.encode()) + nbt_bytes(one, inside) for name, (one, inside) in value.items()) + b"\x00"
    return struct.pack(f">{kind}", value)


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8", newline="\n")


def convert(source, target, version, only_changed=False):
    """only_changed면 26.x와 똑같은 그림과 모델은 옮기지 않는다."""
    before_components = version == "1.20.1"
    modern = version in MODERN
    tags = set()
    found = None if modern else trades(source)
    if found:
        write(target / f"{mod_id(source)}.trades.json", found)
    for path in sorted(source.rglob("*")):
        if path.is_dir():
            continue
        parts = path.relative_to(source).as_posix().split("/", 3)
        if len(parts) < 3:
            # crops.json과 그림의 출처. 그대로 쓴다
            if not only_changed:
                shutil.copyfile(path, target / path.name)
            continue
        side, namespace, kind, rest = parts if len(parts) == 4 else (*parts, "")
        if version == "26.3" and side == "data" and not rest.startswith("worldgen/biome/"):
            # 형식은 26.4와 같다
            out = target / path.relative_to(source)
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, out)
            continue
        if kind == "structure":
            structure(path, target / side / namespace / (OLD_FOLDERS[kind] if before_components else kind) / rest, version)
            continue
        data = json.loads(path.read_text(encoding="utf-8")) if path.suffix == ".json" else None
        changed = side == "data"
        if side == "data":
            if kind in ("tags", "worldgen"):
                group, rest = rest.split("/", 1)
                kind = f"{kind}/{group}"
            if kind in TRADES:
                if modern:
                    write(target / side / namespace / kind / rest, data)
                continue
            if kind.startswith("tags/"):
                tag(data, version)
                if kind == "tags/item" and version in ("1.21.1", "1.20.1"):
                    called = {one[1:] for one in data["values"] if isinstance(one, str)} & set(COMMON_TAGS)
                    tags |= {name for name in called if not (source / "data" / "/tags/item/".join(name.split(":"))).with_suffix(".json").exists()}
                if before_components and (namespace, kind, rest) == ("minecraft", "tags/item", "cat_food.json"):
                    # 이 버전에는 없는 태그라서 바닐라의 것도 적는다. 코드가 읽는다
                    data["values"] = ["minecraft:cod", "minecraft:salmon"] + data["values"]
            elif kind == "recipe":
                if data["type"] == "thousand_dishes:cooking":
                    tags |= tags_in(data)
                if data["type"] in ("minecraft:smoking", "minecraft:blasting"):
                    # 26.x는 화로의 시간을 적고 두 배 빨리 익힌다. 옛 버전은 걸리는 시간을 그대로 적는다
                    data["cookingtime"] //= 2
                if version in ("1.21.1", "1.20.1"):
                    recipe(data, before_components)
            elif kind == "advancement":
                advancement(data, before_components)
            elif kind == "loot_table":
                if version == "1.21.1":
                    # 이 폴더의 파일을 쓰는 1.20.5와 1.20.6은 마법 부여를 다르게 적고, 폴더 이름도 달라서 따로 적는다
                    write(target / side / namespace / OLD_FOLDERS[kind] / rest, loot_table(data, before_components, True))
                data = loot_table(data, before_components, before_components, modern)
            elif kind == "worldgen/feature":
                kind, data = "worldgen/configured_feature", feature(data, version)
            elif kind == "worldgen/placed_feature":
                data = modern_placed_feature(data) if modern else placed_feature(data, version)
            elif kind == namespace:
                # 이름공간과 같은 이름의 폴더는 모드가 스스로 읽는 것이다. 형식은 버전과 상관없고 물건의 이름만 다르다
                if before_components and "values" in data:
                    data["values"] = {{"minecraft:turtle_scute": "minecraft:scute"}.get(name, name): value for name, value in data["values"].items()}
            elif kind != "worldgen/template_pool":
                raise ValueError(f"모르는 데이터: {path}")
            if before_components:
                kind = OLD_FOLDERS.get(kind, kind)
                if "fabric:load_conditions" in data:
                    data["fabric:load_conditions"] = [load_condition(one) for one in data["fabric:load_conditions"]]
        elif modern:
            # 그림과 모델과 이름은 26.x가 모두 같다
            pass
        elif kind == "lang":
            for name, value in list(data.items()):
                if name.startswith(f"gamerule.{namespace}."):
                    # 1.21.10까지는 게임 규칙의 이름을 이름공간 뒤에 :을 넣어 찾는다
                    data[name.replace(f"{namespace}.", f"{namespace}:", 1)] = value
                    changed = True
                elif version != "1.21.11" and name.startswith(f"entity.{namespace}.villager."):
                    # 1.21.4까지는 모드의 직업 이름도 게임의 번역에서 찾는다
                    data[f"entity.minecraft.villager.{name.rsplit('.', 1)[1]}"] = value
                    changed = True
        elif kind == "items" and version != "1.21.11":
            changed = True
            if version == "1.21.4":
                # 1.21.2와 1.21.3은 옛 모델 파일을, 1.21.4와 1.21.5는 새 파일을 읽는다
                write(target / side / namespace / kind / rest, data)
            kind, data = "models/item", item_model(data)
            if (path.parents[1] / kind / rest).exists():
                # 이름이 같은 모델이 이미 있으면 그것을 바로 읽는다
                if data["parent"] != f"{namespace}:item/{rest.removesuffix('.json')}":
                    raise ValueError(f"이름이 겹치는 아이템 모델: {path}")
                continue
        elif kind == "models":
            before = json.dumps(data)
            model(data)
            if version != "1.21.11" and rest.startswith("item/"):
                cast(path, data)
            changed = json.dumps(data) != before
            if version == "1.21.11" and changed:
                # 이 폴더의 파일은 1.21.5에서도 쓴다. 그 버전만 코드가 이 리소스팩을 켠다
                write(target / OLD_MODELS / side / namespace / kind / rest, data)
                write(target / OLD_MODELS / "pack.mcmeta", {"pack": {"description": "Models for Minecraft 1.21.5", "pack_format": 55}})
                changed, data = False, json.loads(before)
        if only_changed and not changed:
            continue
        out = target / side / namespace / kind / rest
        if data is None:
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, out)
        else:
            write(out, data)
    if version != "1.21.11" and not modern:
        missing = {**MISSING_TAGS, **COMMON_TAGS}
        for name in sorted(tags & set(missing)):
            namespace, rest = name.split(":")
            # 모드에 이미 있는 태그는 위에서 옮겼다. 덮어쓰면 그 모드의 것이 사라진다
            if (source / "data" / namespace / "tags/item" / f"{rest}.json").exists():
                continue
            write(target / "data" / namespace / ("tags/items" if before_components else "tags/item") / f"{rest}.json", {"values": missing[name]})


def mod_id(source):
    """모드의 ID. 옆에 있는 fabric.mod.json에서 읽는다."""
    return json.loads((source.parent / "resources/fabric.mod.json").read_text(encoding="utf-8"))["id"]


def main():
    folder, version, *where = sys.argv[1:]
    if version not in (*MODERN, *VERSIONS):
        raise SystemExit(f"아는 버전: {', '.join((*MODERN, *VERSIONS))}")
    target = Path(where[0]).resolve() if where else ROOT / folder / version / "src/main/generated"
    if target.exists():
        shutil.rmtree(target)
    target.mkdir(parents=True)
    # 데이터를 코드로 만들지 않는 모드는 resources에 바로 들어 있다
    source = next(path for name in ("generated", "resources") if (path := ROOT / folder / "src/main" / name).exists())
    convert(source, target, version, only_changed=bool(where))


if __name__ == "__main__":
    main()
