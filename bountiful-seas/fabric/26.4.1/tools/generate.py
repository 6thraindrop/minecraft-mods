"""물고기.csv와 해초.csv에서 목록, 전리품, 태그, 모델, 번역, 그림을 만든다.

사용법: python tools/generate.py
결과는 src/main/generated에 쓰이며, 직접 고치지 않는다.
"""
import csv
import json
import shutil
from pathlib import Path

import art
import cooked_art
import seaweed_art
import shoal_art

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/generated"
ID = "bountiful_seas"

TERRAINS = {
    "따뜻한 바다": "warm_ocean", "보통 바다": "ocean", "차가운 바다": "cold_ocean",
    "언 바다": "frozen_ocean", "깊은 바다": "deep_ocean", "강": "river", "호수": "lake",
    "늪": "swamp", "정글": "jungle", "산": "mountain", "동굴": "cave",
}
# '#'으로 시작하는 것은 다른 모드의 바이옴을 위한 공용 태그다. 깊은 바다와 산은 깊이와 높이로 정하고, 호수는 나머지 전부다.
BIOMES = {
    "warm_ocean": "warm_ocean lukewarm_ocean deep_lukewarm_ocean",
    "ocean": "ocean deep_ocean beach mushroom_fields #c:is_ocean",
    "cold_ocean": "cold_ocean deep_cold_ocean stony_shore",
    "frozen_ocean": "frozen_ocean deep_frozen_ocean snowy_beach",
    "river": "river frozen_river #c:is_river",
    "swamp": "swamp mangrove_swamp #c:is_swamp",
    "jungle": "jungle sparse_jungle bamboo_jungle #c:is_jungle",
    "cave": "lush_caves dripstone_caves deep_dark ice_caves sulfur_caves #c:is_cave",
}
CAUGHT = {"낚시": "rod", "바닐라": "rod", "통발": "trap", "캐기": "dig", "그물": "net"}
RARITIES = {"흔함": "common", "보통": "usual", "희귀": "rare"}
# id, 영어 이름. 자바의 Bait 이름은 뒤의 '_bait'를 뺀 것이다.
BAITS = {"지렁이": ("earthworm", "Earthworm"), "떡밥": ("dough_bait", "Dough Bait"), "생미끼": ("cut_bait", "Cut Bait"), "빛나는 미끼": ("glow_bait", "Glow Bait")}
RODS = {"iron": ("Iron Fishing Rod", "철 낚싯대", "minecraft:iron_ingot"), "diamond": ("Diamond Fishing Rod", "다이아몬드 낚싯대", "minecraft:diamond")}
SIZES = {"작은": "small_fish", "중간": "medium_fish", "큰": "large_fish"}
# 익힌 것이 채우는 배고픔. 크기가 없는 것은 해산물이다
COOKED = {"작은": 4, "중간": 6, "큰": 8, "-": 5}
DRIED = 3
# 익힌 것의 id와 영어 이름 앞에 붙는 말
DONE = {"익힌": ("cooked", "Cooked"), "말린": ("dried", "Dried")}
# 바닐라 대구구이와 같은 시간
COOKING = {"smelting": ("", 200), "smoking": ("_from_smoking", 200), "campfire_cooking": ("_from_campfire_cooking", 600)}
SEASONS = {"봄": "spring", "여름": "summer", "가을": "autumn", "겨울": "winter"}
# 해초를 기르는 시설: 영어 이름, 한국어 이름, 해초가 붙은 것의 이름, 다 자란 것을 거두면 나오는 수
FARMS = {"밧줄": ("rope", "Seaweed Rope", "양식 밧줄", ("Rope", "밧줄"), (4, 6)), "발": ("net", "Seaweed Net", "양식 발", ("Net", "발"), (2, 3))}
# 해초가 무리 지어 자라는 곳. 청크마다 1/PATCH_CHANCE의 확률로 한 무리가 PATCH_TRIES번 심어 본다
PATCH_CHANCE, PATCH_TRIES = 8, 28
# 물이 이보다 깊으면 자라지 않는다. 물이 20칸 이상인 깊은 바다(Terrain.DEEP_WATER)를 뺀다
SEAWEED_DEPTH = 19
# 한국어 이름을 바꾸는 바닐라 아이템
RENAMED = {
    "block.minecraft.kelp": "다시마", "block.minecraft.kelp_plant": "다시마 식물",
    "item.minecraft.dried_kelp": "말린 다시마", "block.minecraft.dried_kelp_block": "말린 다시마 블록",
}
# 귀함: 에메랄드 1개에 사는 개수, 거래가 나오는 어부의 레벨, 거래 횟수
SELLING = {"흔함": (15, (1, 2), 16), "보통": (8, (3, 4), 12), "희귀": (2, (5,), 12)}
# 레벨마다 어부가 얻는 경험치. 바닐라 어부와 같다.
TRADE_XP = {1: 2, 2: 10, 3: 20, 4: 30, 5: 30}
FISHERMAN_TRADES = 2
VANILLA_WEIGHTS = {"cod": 60, "salmon": 25, "tropical_fish": 2, "pufferfish": 13}
# id를 그대로 풀어 쓰면 어색한 영어 이름
ENGLISH = {"mahi_mahi": "Mahi-Mahi", "toothfish": "Patagonian Toothfish", "eel": "Freshwater Eel", "blind_cavefish": "Blind Cavefish"}


def write_json(path, data):
    path = OUT / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8", newline="\n")


def tag(path, values):
    write_json(f"data/{path}.json", {"values": values})


def recipe(name, unlocked_by, data):
    """조합법과, 재료를 얻으면 조합법 책에 나타나게 하는 발전 과제."""
    recipe_id = f"{ID}:{name}"
    write_json(f"data/{ID}/recipe/{name}.json", data)
    write_json(f"data/{ID}/advancement/recipes/misc/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlocked_by}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": recipe_id}},
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [recipe_id]},
    })


def cook(ingredient, result, experience):
    for kind, (suffix, time) in COOKING.items():
        recipe(result + suffix, ingredient, {
            "type": f"minecraft:{kind}", "category": "food", "ingredient": ingredient, "result": {"id": f"{ID}:{result}"}, "experience": experience, "cookingtime": time,
        })


def done(row):
    return f"{DONE[row['익히면']][0]}_{row['id']}"


def recipes(catches):
    def mix(name, unlocked_by, *ingredients):
        recipe(name, unlocked_by, {"type": "minecraft:crafting_shapeless", "ingredients": list(ingredients), "result": {"count": 4, "id": f"{ID}:{name}"}})

    small_fish = f"#{ID}:small_fish"
    mix("dough_bait", "minecraft:wheat", "minecraft:wheat")
    mix("cut_bait", small_fish, small_fish)
    mix("glow_bait", "minecraft:glow_ink_sac", *[f"{ID}:cut_bait"] * 4, "minecraft:glow_ink_sac")
    for row in catches:
        cook(f"{ID}:{row['id']}", done(row), 0.35)
    recipe("fish_trap", "minecraft:string", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["###", "S S", "###"], "key": {"#": "minecraft:stick", "S": "minecraft:string"}, "result": {"id": f"{ID}:fish_trap"},
    })
    for name, count, pattern, key in (
        ("dip_net", 1, [" SS", " #S", "#  "], {}), ("casting_net", 1, ["NSN", "SSS", "NSN"], {"N": "minecraft:iron_nugget"}),
        ("fishing_net", 3, ["SSS", "SSS", "# #"], {}),
    ):
        keys = {"S": "minecraft:string", "#": "minecraft:stick", **key}
        recipe(name, "minecraft:string", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {k: v for k, v in keys.items() if k in "".join(pattern)},
            "result": {"count": count, "id": f"{ID}:{name}"},
        })
    recipe("spawning_straw", "minecraft:hay_block", {
        "type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:hay_block"] * 2, "result": {"count": 8, "id": f"{ID}:spawning_straw"},
    })
    for material, (_, _, ingot) in RODS.items():
        recipe(f"{material}_fishing_rod", ingot, {
            "type": "minecraft:crafting_shaped", "category": "equipment",
            "pattern": ["  I", " IS", "# S"], "key": {"#": "minecraft:stick", "I": ingot, "S": "minecraft:string"},
            "result": {"id": f"{ID}:{material}_fishing_rod"},
        })


def trades(catches):
    """어부가 물고기를 사는 거래. 그물로만 잡는 것은 한꺼번에 많이 잡히므로 두 배를 줘야 한다. 레벨마다 겹치지 않게 나누고, 바닐라 거래와 섞지 않게 거래 묶음을 따로 만든다."""
    by_level = {level: [] for level in TRADE_XP}
    for rarity, (count, levels, uses) in SELLING.items():
        for index, row in enumerate(row for row in catches if row["귀함"] == rarity):
            level = levels[index % len(levels)]
            by_level[level].append(f"{ID}:fisherman/{row['id']}_emerald")
            write_json(f"data/{ID}/villager_trade/fisherman/{row['id']}_emerald.json", {
                "wants": {"id": f"{ID}:{row['id']}", "count": count * (2 if row["분류"] == "그물" else 1)}, "gives": {"id": "minecraft:emerald"},
                "max_uses": uses, "reputation_discount": 0.05, "xp": TRADE_XP[level],
            })
    for level, values in by_level.items():
        tag(f"{ID}/tags/villager_trade/fisherman/{level}", values)
        write_json(f"data/{ID}/trade_set/fisherman/{level}.json", {
            "trades": f"#{ID}:fisherman/{level}", "amount": FISHERMAN_TRADES, "random_sequence": f"{ID}:trade_set/fisherman/{level}",
        })


def fish_trap(assets):
    """막대기로 짠 상자. 구멍 사이로 안쪽 면도 보이도록 면마다 얇은 판으로 만든다."""
    def plate(low, high, texture):
        return {"from": low, "to": high, "faces": {side: {"texture": texture} for side in ("north", "south", "east", "west", "up", "down")}}

    (OUT / assets / "textures/block").mkdir(parents=True)
    for part in ("side", "top"):
        art.trap(part).save(OUT / assets / f"textures/block/fish_trap_{part}.png")
    write_json(f"{assets}/models/block/fish_trap.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{ID}:block/fish_trap_side", "side": f"{ID}:block/fish_trap_side", "top": f"{ID}:block/fish_trap_top"},
        "elements": [
            plate([1, 0, 1], [15, 1, 15], "#side"), plate([1, 11, 1], [15, 12, 15], "#top"),
            plate([1, 1, 1], [15, 11, 2], "#side"), plate([1, 1, 14], [15, 11, 15], "#side"),
            plate([1, 1, 2], [2, 11, 14], "#side"), plate([14, 1, 2], [15, 11, 14], "#side"),
        ],
    })
    write_json(f"{assets}/blockstates/fish_trap.json", {"variants": {"": {"model": f"{ID}:block/fish_trap"}}})
    write_json(f"{assets}/items/fish_trap.json", {"model": {"type": "minecraft:model", "model": f"{ID}:block/fish_trap"}})
    write_json(f"data/{ID}/loot_table/blocks/fish_trap.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{
            "type": "minecraft:item", "name": f"{ID}:fish_trap",
            "modifier": {"type": "minecraft:copy_components", "include": ["minecraft:custom_name"], "source": "block_entity"},
        }]}],
    })
    tag("minecraft/tags/block/mineable/axe", [f"{ID}:fish_trap"])


def item(assets, name, picture):
    write_json(f"{assets}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:item/{name}"}})
    write_json(f"{assets}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{name}"}})
    picture.save(OUT / assets / f"textures/item/{name}.png")


def seaweeds(rows, assets, en, ko):
    """바다에서 자라는 해초: 블록, 말린 것, 우무, 새로 만드는 바다에 심는 배치."""
    for row in rows:
        name = row["id"]
        block, grown = f"{ID}:{name}", {"age": "2"}
        en[f"block.{ID}.{name}"], ko[f"block.{ID}.{name}"] = row["영어"], row["이름"]
        en[f"item.{ID}.dried_{name}"], ko[f"item.{ID}.dried_{name}"] = f"Dried {row['영어']}", f"말린 {row['이름']}"
        item(assets, name, seaweed_art.item(name))
        item(assets, f"dried_{name}", seaweed_art.item(f"dried_{name}"))
        for age in range(3):
            seaweed_art.plant(name, age).save(OUT / assets / f"textures/block/{name}_{age}.png")
            write_json(f"{assets}/models/block/{name}_{age}.json", {"parent": "minecraft:block/template_seagrass", "textures": {"texture": f"{ID}:block/{name}_{age}"}})
        write_json(f"{assets}/blockstates/{name}.json", {"variants": {f"age={age}": {"model": f"{ID}:block/{name}_{age}"} for age in range(3)}})
        cook(block, f"dried_{name}", 0.1)
        write_json(f"data/{ID}/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:alternatives", "children": [
                {"type": "minecraft:item", "name": block, "condition": {"type": "minecraft:match_block", "blocks": block, "state": grown},
                 "modifier": {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 3}}},
                {"type": "minecraft:item", "name": block},
            ]}]}],
            "random_sequence": f"{ID}:blocks/{name}",
        })
        write_json(f"data/{ID}/worldgen/feature/{name}.json", {"type": "minecraft:simple_block", "to_place": {"id": block, "properties": grown}})
        spread = {"type": "minecraft:trapezoid", "min": -5, "max": 5, "plateau": 0}
        write_json(f"data/{ID}/worldgen/placed_feature/{name}.json", {"feature": block, "placement": [
            {"type": "minecraft:rarity_filter", "chance": PATCH_CHANCE},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:count", "count": PATCH_TRIES},
            {"type": "minecraft:offset", "x": spread, "y": 0, "z": spread},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": SEAWEED_DEPTH},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}},
            {"type": "minecraft:biome"},
        ]})
    en[f"item.{ID}.agar_jelly"], ko[f"item.{ID}.agar_jelly"] = "Agar Jelly", "우무"
    item(assets, "agar_jelly", seaweed_art.item("agar_jelly"))
    cook(f"{ID}:dried_agar_weed", "agar_jelly", 0.1)
    write_json("assets/minecraft/lang/ko_kr.json", RENAMED)
    names = [f"{ID}:{row['id']}" for row in rows]
    tag(f"{ID}/tags/item/seaweed", names + ["minecraft:kelp"])
    tag(f"{ID}/tags/item/dried_seaweed", [f"{ID}:dried_{row['id']}" for row in rows] + ["minecraft:dried_kelp"])
    tag("minecraft/tags/block/washed_away_by_fluids", names)


def plane(low, high, uv, *sides):
    """해초를 그리는 얇은 판. 앞뒤에서 모두 보인다."""
    return {"from": low, "to": high, "shade_direction_override": "up", "faces": {side: {"uv": uv, "texture": "#plant"} for side in sides}}


def seaweed_farms(rows, assets, en, ko):
    """물 위에 띄우는 밧줄과 발, 거기에 해초가 붙어 자라는 블록."""
    textures = OUT / assets / "textures/block"
    models = f"{assets}/models/block"
    seaweed_art.rope().save(textures / "seaweed_rope.png")
    seaweed_art.net().save(textures / "seaweed_net.png")
    seaweed_art.pole().save(textures / "seaweed_net_pole.png")
    side, top = {"uv": [0, 4, 5, 8], "texture": "#rope"}, {"uv": [6, 4, 11, 9], "texture": "#rope"}
    long, end = {"uv": [0, 0, 16, 2], "texture": "#rope"}, {"uv": [0, 0, 2, 2], "texture": "#rope"}
    write_json(f"{models}/seaweed_rope.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#rope", "rope": f"{ID}:block/seaweed_rope"},
        "elements": [
            {"from": [0, 12.5, 7], "to": [16, 14.5, 9], "faces": {"north": long, "south": long, "up": long, "down": long, "east": end, "west": end}},
            {"from": [5.5, 12, 5.5], "to": [10.5, 16, 10.5], "faces": {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top}},
        ],
    })
    pole = {face: {"uv": [0, 0, 16, 1.5] if face in ("north", "south", "up", "down") else [0, 0, 1.5, 1.5], "texture": "#pole"} for face in ("north", "south", "east", "west", "up", "down")}
    write_json(f"{models}/seaweed_net.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#pole", "net": f"{ID}:block/seaweed_net", "pole": f"{ID}:block/seaweed_net_pole"},
        "elements": [
            {"from": [0, 14.6, 0], "to": [16, 14.6, 16], "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#net"} for face in ("up", "down")}},
            {"from": [0, 13.4, 0.5], "to": [16, 14.9, 2], "faces": pole}, {"from": [0, 13.4, 14], "to": [16, 14.9, 15.5], "faces": pole},
        ],
    })
    # 밧줄에서는 바로 아래 칸까지 늘어진다. 모델은 아래로 한 칸까지만 나갈 수 있다
    down = [0, 0, 16, 14.5]
    write_json(f"{models}/hanging_from_rope.json", {"textures": {"particle": "#plant"}, "elements": [
        plane([0, -16, 8], [16, 13, 8], down, "north", "south"),
        plane([4, -16, 0], [4, 13, 16], down, "east", "west"), plane([12, -16, 0], [12, 13, 16], down, "east", "west"),
    ]})
    write_json(f"{models}/growing_on_net.json", {"textures": {"particle": "#plant"}, "elements": [
        *[plane([x, -1.4, 0], [x, 14.6, 16], [0, 0, 16, 16], "east", "west") for x in (3, 8, 13)],
        {"from": [0, 14.95, 0], "to": [16, 14.95, 16], "shade_direction_override": "up", "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#cover"} for face in ("up", "down")}},
    ]})

    def turned(model, **when):
        """축이 z이면 돌려 놓는다."""
        return [
            {"when": {"axis": axis, **when}, "apply": {"model": f"{ID}:block/{model}", **({"y": 90} if axis == "z" else {})}} for axis in ("x", "z")
        ]

    for farm, (kind, english, korean, (suffix_en, suffix_ko), (least, most)) in FARMS.items():
        empty = f"seaweed_{kind}"
        en[f"block.{ID}.{empty}"], ko[f"block.{ID}.{empty}"] = english, korean
        item(assets, empty, seaweed_art.farm_item(empty))
        write_json(f"{assets}/blockstates/{empty}.json", {"multipart": turned(empty)})
        itself = {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"{ID}:{empty}"}]}
        write_json(f"data/{ID}/loot_table/blocks/{empty}.json", {"type": "minecraft:block", "pools": [itself], "random_sequence": f"{ID}:blocks/{empty}"})
        for row in (row for row in rows if row["시설"] == farm):
            name, seaweed = f"{row['id']}_{kind}", seaweed_id(row)
            en[f"block.{ID}.{name}"], ko[f"block.{ID}.{name}"] = f"{row['영어']} {suffix_en}", f"{row['이름']} {suffix_ko}"
            parts = turned(empty)
            for age in range(3):
                seaweed_art.hanging(row["id"], age, kind == "rope").save(textures / f"{name}_{age}.png")
                plant = {"plant": f"{ID}:block/{name}_{age}"}
                if kind == "net":
                    seaweed_art.cover(row["id"], age).save(textures / f"{name}_cover_{age}.png")
                    plant["cover"] = f"{ID}:block/{name}_cover_{age}"
                write_json(f"{models}/{name}_{age}.json", {"parent": f"{ID}:block/{'hanging_from_rope' if kind == 'rope' else 'growing_on_net'}", "textures": plant})
                parts += turned(f"{name}_{age}", age=str(age))
            write_json(f"{assets}/blockstates/{name}.json", {"multipart": parts})
            many = {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": least, "max": most}}
            write_json(f"data/{ID}/loot_table/harvest/{name}.json", {
                "type": "minecraft:block_interact", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": seaweed, "modifier": many}]}],
                "random_sequence": f"{ID}:harvest/{name}",
            })
            grown = {"type": "minecraft:match_block", "blocks": f"{ID}:{name}", "state": {"age": "2"}}
            write_json(f"data/{ID}/loot_table/blocks/{name}.json", {
                "type": "minecraft:block",
                "pools": [itself, {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": seaweed, "condition": grown, "modifier": many}, {"type": "minecraft:item", "name": seaweed},
                ]}]}],
                "random_sequence": f"{ID}:blocks/{name}",
            })
    for kind, pattern, key in (("rope", ["SSS", " P "], {"S": "minecraft:string", "P": "#minecraft:planks"}), ("net", ["#S#", "S S", "#S#"], {"S": "minecraft:string", "#": "minecraft:stick"})):
        recipe(f"seaweed_{kind}", "minecraft:string", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"count": 3, "id": f"{ID}:seaweed_{kind}"},
        })


def nets(assets, en, ko):
    """뜰채와 그물, 날치알을 받는 짚단."""
    textures, models = OUT / assets / "textures/block", f"{assets}/models/block"
    for name, english, korean in (
        ("dip_net", "Dip Net", "뜰채"), ("casting_net", "Casting Net", "투망"), ("flying_fish_roe", "Flying Fish Roe", "날치알"),
        ("fishing_net", "Fishing Net", "그물"), ("spawning_straw", "Straw Bundle", "짚단"),
    ):
        block = name in ("fishing_net", "spawning_straw")
        kind = "block" if block else "item"
        en[f"{kind}.{ID}.{name}"], ko[f"{kind}.{ID}.{name}"] = english, korean
        item(assets, name, shoal_art.draw(name))
        if block:
            write_json(f"data/{ID}/loot_table/blocks/{name}.json", {
                "type": "minecraft:block",
                "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"{ID}:{name}"}]}],
                "random_sequence": f"{ID}:blocks/{name}",
            })
    # 뜰채는 낚싯대처럼 자루를 쥔다
    write_json(f"{assets}/models/item/dip_net.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{ID}:item/dip_net"}})
    # 던졌을 때만 쓰는 펼친 모습
    item(assets, "casting_net_open", shoal_art.draw("casting_net_open"))

    shoal_art.fishing_net().save(textures / "fishing_net.png")
    whole = {"uv": [0, 0, 16, 16], "texture": "#net"}
    write_json(f"{models}/fishing_net.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#net", "net": f"{ID}:block/fishing_net"},
        "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade_direction_override": "up", "faces": {"north": whole, "south": whole}}],
    })
    side, top = {"uv": [0, 4, 5, 8], "texture": "#rope"}, {"uv": [6, 4, 11, 9], "texture": "#rope"}
    long, end = {"uv": [0, 0, 16, 2], "texture": "#rope"}, {"uv": [0, 0, 2, 2], "texture": "#rope"}
    floats = [{"from": [x, 12, 6], "to": [x + 4, 16, 10], "faces": {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top}} for x in (2, 10)]
    write_json(f"{models}/fishing_net_floats.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#rope", "rope": f"{ID}:block/seaweed_rope"},
        "elements": [{"from": [0, 13, 7], "to": [16, 15, 9], "faces": {"north": long, "south": long, "up": long, "down": long, "east": end, "west": end}}, *floats],
    })
    for fill in range(1, 4):
        shoal_art.caught(fill).save(textures / f"fishing_net_{fill}.png")
        # 그물 앞뒤로 조금 띄워 양쪽에서 보인다
        faces = {"north": {"uv": [0, 0, 16, 16], "texture": "#fish"}, "south": {"uv": [16, 0, 0, 16], "texture": "#fish"}}
        write_json(f"{models}/fishing_net_{fill}.json", {"textures": {"particle": "#fish", "fish": f"{ID}:block/fishing_net_{fill}"}, "elements": [
            {"from": [0, 0, 7.6], "to": [16, 16, 8.4], "shade_direction_override": "up", "faces": faces},
        ]})
        shoal_art.eggs(fill).save(textures / f"spawning_straw_{fill}.png")
        egg = {"uv": [0, 0, 16, 16], "texture": "#eggs"}
        write_json(f"{models}/spawning_straw_{fill}.json", {"textures": {"particle": "#eggs", "eggs": f"{ID}:block/spawning_straw_{fill}"}, "elements": [
            {"from": [0.9, 9, 0.9], "to": [15.1, 15.1, 15.1], "faces": {
                "up": egg, "down": egg, **{face: {"uv": [0, 0, 16, 7], "texture": "#eggs"} for face in ("north", "south", "east", "west")},
            }},
        ]})
    for part in ("top", "strands"):
        shoal_art.straw(part).save(textures / f"spawning_straw_{part}.png")
    flat, rim = {"uv": [0, 0, 16, 16], "texture": "#top"}, {"uv": [0, 0, 16, 5], "texture": "#top"}
    hang = {"uv": [0, 0, 16, 10], "texture": "#strands"}
    write_json(f"{models}/spawning_straw.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "#top", "top": f"{ID}:block/spawning_straw_top", "strands": f"{ID}:block/spawning_straw_strands"},
        "elements": [
            {"from": [1, 10, 1], "to": [15, 15, 15], "faces": {"up": flat, "down": flat, "north": rim, "south": rim, "east": rim, "west": rim}},
            *[{"from": [1, 0, z], "to": [15, 10, z], "shade_direction_override": "up", "faces": {"north": hang, "south": hang}} for z in (3, 8, 13)],
        ],
    })

    def turned(model, **when):
        return [{"when": {"axis": axis, **when}, "apply": {"model": f"{ID}:block/{model}", **({"y": 90} if axis == "z" else {})}} for axis in ("x", "z")]

    for name, parts in (("fishing_net", turned("fishing_net_floats", top="true")), ("spawning_straw", [])):
        for fill in range(1, 4):
            parts = parts + turned(f"{name}_{fill}", fill=str(fill))
        write_json(f"{assets}/blockstates/{name}.json", {"multipart": turned(name) + parts})


def seaweed_id(row):
    return f"{'minecraft' if row['상태'] == '바닐라' else ID}:{row['id']}"


def main():
    if OUT.exists():
        shutil.rmtree(OUT)
    with open(ROOT / "물고기.csv", encoding="utf-8-sig", newline="") as file:
        rows = [row for row in csv.DictReader(file) if row["상태"] == "확정"]
    with open(ROOT / "해초.csv", encoding="utf-8-sig", newline="") as file:
        weeds = [row for row in csv.DictReader(file) if row["상태"] in ("확정", "바닐라")]
    new = [row for row in rows if row["분류"] != "바닐라"]
    # 크기가 없는 것은 물고기가 아니라 해산물이다
    seafood = [row for row in new if row["크기"] == "-"]
    fish = [row for row in new if row["크기"] != "-"]

    write_json(f"{ID}.fish.json", [{
        "id": f"{ID if row in new else 'minecraft'}:{row['id']}",
        "terrains": [TERRAINS[place] for place in row["사는 곳"].split("+")],
        "rarity": RARITIES[row["귀함"]],
        "caught": CAUGHT[row["분류"]],
        **({"cooked": COOKED[row["크기"]] if row["익히면"] == "익힌" else DRIED} if row in new else {}),
        **({"dried": True} if row["익히면"] == "말린" else {}),
        **({"shoals": True} if row["떼"] == "O" else {}),
        **({"bait": BAITS[row["좋아하는 미끼"]][0].removesuffix("_bait")} if CAUGHT[row["분류"]] == "rod" else {}),
    } for row in rows])

    en = {
        f"itemGroup.{ID}": "Bountiful Seas",
        f"block.{ID}.fish_trap": "Fish Trap",
    }
    ko = {
        f"itemGroup.{ID}": "Bountiful Seas",
        f"block.{ID}.fish_trap": "통발",
    }

    assets = f"assets/{ID}"
    (OUT / assets / "textures/item").mkdir(parents=True)
    for row in new:
        raw = row["id"]
        english = ENGLISH.get(raw, raw.replace("_", " ").title())
        picture = art.seafood(raw) if row in seafood else art.fish(raw, row["크기"])
        # 이름은 바닐라의 '익힌 대구'(Cooked Cod)를 따른다
        finished = (cooked_art.dried if row["익히면"] == "말린" else cooked_art.draw)(raw, picture)
        for name, english, korean, picture in ((raw, english, row["이름"], picture), (done(row), f"{DONE[row['익히면']][1]} {english}", f"{row['익히면']} {row['이름']}", finished)):
            en[f"item.{ID}.{name}"], ko[f"item.{ID}.{name}"] = english, korean
            item(assets, name, picture)
    for korean, (name, english) in BAITS.items():
        en[f"item.{ID}.{name}"], ko[f"item.{ID}.{name}"] = english, korean
        item(assets, name, art.bait(name))
    for material, (english, korean, _) in RODS.items():
        name = f"{material}_fishing_rod"
        en[f"item.{ID}.{name}"], ko[f"item.{ID}.{name}"] = english, korean
        for suffix in ("", "_cast"):
            write_json(f"{assets}/models/item/{name}{suffix}.json", {"parent": "minecraft:item/handheld_rod", "textures": {"layer0": f"{ID}:item/{name}{suffix}"}})
            art.rod(material, cast=bool(suffix)).save(OUT / assets / f"textures/item/{name}{suffix}.png")
        write_json(f"{assets}/items/{name}.json", {"model": {
            "type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
            "on_true": {"type": "minecraft:model", "model": f"{ID}:item/{name}_cast"},
            "on_false": {"type": "minecraft:model", "model": f"{ID}:item/{name}"},
        }})
    fish_trap(assets)
    nets(assets, en, ko)
    write_json(f"{ID}.seaweed.json", [{
        "id": seaweed_id(row),
        "terrains": [TERRAINS[place] for place in row["사는 곳"].split("+")],
        "seasons": [SEASONS[season] for season in row["제철"].split("+")],
        **({"farm": FARMS[row["시설"]][0]} if row["시설"] != "-" else {}),
    } for row in weeds])
    seaweeds([row for row in weeds if row["상태"] == "확정"], assets, en, ko)
    seaweed_farms(weeds, assets, en, ko)
    (OUT / f"{ID}-third-party-art.txt").write_text(art.credits(), encoding="utf-8", newline="\n")
    write_json(f"{assets}/lang/en_us.json", en)
    write_json(f"{assets}/lang/ko_kr.json", ko)

    # 바닐라는 이 태그로 낚시 발전 과제와 통계를 세므로, 낚싯대로 잡는 해산물도 넣는다
    tag("minecraft/tags/item/fishes", [f"{ID}:{row['id']}" for row in new if row["분류"] == "낚시"])
    tag("c/tags/item/foods/raw_fish", [f"{ID}:{row['id']}" for row in fish])
    # 바닐라의 대구와 연어처럼 고양이와 오실롯은 날생선을, 늑대는 익힌 것과 말린 것까지 먹는다
    raw_fish = [f"{ID}:{row['id']}" for row in fish]
    tag("minecraft/tags/item/cat_food", raw_fish)
    tag("minecraft/tags/item/ocelot_food", raw_fish)
    tag("minecraft/tags/item/wolf_food", raw_fish + [f"{ID}:{done(row)}" for row in fish])
    for size, name in SIZES.items():
        tag(f"{ID}/tags/item/{name}", [f"{ID}:{row['id']}" for row in fish if row["크기"] == size])
    tag(f"{ID}/tags/item/seafood", [f"{ID}:{row['id']}" for row in seafood])
    tag(f"{ID}/tags/item/trapped", [f"{ID}:{row['id']}" for row in new if row["분류"] == "통발"])
    tag("c/tags/item/foods/cooked_fish", [f"{ID}:{done(row)}" for row in fish if row["익히면"] == "익힌"])
    tag(f"{ID}/tags/item/cooked_seafood", [f"{ID}:{done(row)}" for row in seafood if row["익히면"] == "익힌"])
    tag(f"{ID}/tags/item/dried_fish", [f"{ID}:{done(row)}" for row in fish if row["익히면"] == "말린"])
    tag(f"{ID}/tags/item/dried_shrimp", [f"{ID}:{done(row)}" for row in seafood if row["익히면"] == "말린"])
    trades(new)
    rods = [f"{ID}:{material}_fishing_rod" for material in RODS]
    for path in ("minecraft/tags/item/enchantable/fishing", "c/tags/item/tools/fishing_rod"):
        tag(path, rods)
    tag("minecraft/tags/item/enchantable/durability", rods + [f"{ID}:dip_net", f"{ID}:casting_net"])
    recipes(new)
    for terrain, biomes in BIOMES.items():
        tag(f"{ID}/tags/worldgen/biome/water/{terrain}", [
            {"id": biome, "required": False} if biome.startswith("#") else f"minecraft:{biome}" for biome in biomes.split()
        ])

    write_json("data/minecraft/loot_table/gameplay/fishing/fish.json", {
        "type": "minecraft:fishing",
        "pools": [{"rolls": 1, "entries": [{
            "type": f"{ID}:local_fish",
            "elsewhere": [{"type": "minecraft:item", "name": f"minecraft:{name}", "weight": weight} for name, weight in VANILLA_WEIGHTS.items()],
        }]}],
        "random_sequence": "minecraft:gameplay/fishing/fish",
    })
    # 새 물고기를 낚아도 바닐라의 낚시 발전 과제를 달성한다
    criteria = {name: f"minecraft:{name}" for name in VANILLA_WEIGHTS} | {ID: "#minecraft:fishes"}
    write_json("data/minecraft/advancement/husbandry/fishy_business.json", {
        "parent": "minecraft:husbandry/root",
        "criteria": {name: {"conditions": {"item": {"items": items}}, "trigger": "minecraft:fishing_rod_hooked"} for name, items in criteria.items()},
        "display": {
            "description": {"translate": "advancements.husbandry.fishy_business.description"},
            "icon": {"id": "minecraft:fishing_rod"},
            "title": {"translate": "advancements.husbandry.fishy_business.title"},
        },
        "requirements": [list(criteria)],
        "sends_telemetry_event": True,
    })


if __name__ == "__main__":
    main()
