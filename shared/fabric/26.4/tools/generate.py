"""crops.csv에서 각 모드의 데이터, 모델, 번역, 임시 그림을 만든다.

사용법: python tools/generate.py
결과는 <모드>/src/main/generated에 쓰이며, 직접 고치지 않는다.
"""
import csv
import json
import shutil
from collections import Counter
from pathlib import Path

from PIL import Image

import drawings
import mushroom_models
import textures

ROOT = Path(__file__).resolve().parent.parent
CORE = "shared_soil"
# 폴더마다 공개한 곳
PUBLIC = {'core': 'shared/fabric/26.4/core', 'climate': 'picky-climate/fabric/26.3-26.4', 'fruits': 'orchardist/fabric/26.3-26.4', 'vegetables': 'garden-patch/fabric/26.3-26.4', 'grains': 'gain-grains/fabric/26.3-26.4', 'herbs': 'spice-route/fabric/26.3-26.4', 'mushrooms': 'fungi-folk/fabric/26.3-26.4', 'others': 'cash-crops/fabric/26.3-26.4', 'seasons': 'farming-season/fabric/26.3-26.4', 'irrigation': 'aquaworks/fabric/26.1-26.4', 'cooking': 'thousand-dishes/fabric/26.4', 'farmland': 'tread-lightly/fabric/26.1-26.4'}
# 온실은 기후나 계절이 작물을 막을 때만 쓸모가 있다
GREENHOUSE_MODS = ["picky_climate", "farming_season"]

MODULES = {
    "과일": ("fruits", "orchardist", "Orchardist", "Orchardist"),
    "채소": ("vegetables", "garden_patch", "Garden Patch", "Garden Patch"),
    "곡물": ("grains", "gain_grains", "Gain Grains", "Gain Grains"),
    "허브·향신료": ("herbs", "spice_route", "Spice Route", "Spice Route"),
    "버섯": ("mushrooms", "fungi_folk", "Fungi Folk", "Fungi Folk"),
    "기타 작물": ("others", "cash_crops", "Cash Crops", "Cash Crops"),
}
# 다른 모드의 조합법이 알아보도록 붙이는 공용 태그
PRODUCE_TAGS = {"과일": "c:item/foods/fruit", "채소": "c:item/foods/vegetable", "버섯": "c:item/mushrooms"}

CLIMATES = {"온대": "temperate", "추움": "cold", "더움": "hot", "건조": "dry", "습지": "wet"}
BIOMES = {
    "temperate": "plains sunflower_plains forest flower_forest birch_forest old_growth_birch_forest dappled_forest dark_forest pale_garden meadow cherry_grove river beach mushroom_fields",
    "cold": "taiga old_growth_pine_taiga old_growth_spruce_taiga snowy_taiga snowy_plains snowy_beach snowy_slopes grove windswept_hills windswept_forest windswept_gravelly_hills stony_shore meadow frozen_river",
    "hot": "jungle sparse_jungle bamboo_jungle savanna savanna_plateau windswept_savanna mangrove_swamp",
    "dry": "desert badlands eroded_badlands wooded_badlands savanna savanna_plateau windswept_savanna stony_peaks",
    "wet": "swamp mangrove_swamp river jungle bamboo_jungle lush_caves",
}
SEASONS = {"봄": "spring", "여름": "summer", "가을": "autumn", "겨울": "winter"}
# 더움 기후의 바이옴에는 사계절 대신 우기와 건기가 온다. 더움 작물의 제철은 이 둘로만 적는다.
TROPICAL_SEASONS = {"우기": "rainy", "건기": "dry"}
# 다른 기후의 작물이 열대 바이옴에서도 자랄 때 쓰는 제철. 자바의 Season.inTropics와 같다.
IN_TROPICS = {"봄": "건기", "여름": "우기", "가을": "우기", "겨울": "건기"}
SLOWNESS = {"빠름": 0.7, "보통": 1.0, "느림": 1.6}
# 느린 작물은 더 많이 나온다
HARVEST = {"빠름": (1, 3), "보통": (2, 4), "느림": (3, 6)}
KINDS = {"밭": "field", "지지대": "trellis", "얕은 물": "water", "통나무·배지": "mushroom", "나무": "tree"}
# 바닐라에 이미 있는 열매는 새로 만들지 않는다.
VANILLA_FRUIT = {"apple": "minecraft:apple"}
NUTRITION = 2
# 수확물 1개로 만드는 바닐라 재료
CONVERSIONS = {
    "cotton": "string", "flax": "string", "ramie": "string", "jute": "string",
    "indigo": "blue_dye", "sugar_beet": "sugar", "stevia": "sugar",
}
# id를 그대로 풀어 쓰면 어색한 영어 이름과 나무 이름
ENGLISH = {"lions_mane": "Lion's Mane", "brussels_sprout": "Brussels Sprout", "date": "Date", "neungi": "Neungi Mushroom", "bracken": "Bracken Fiddlehead"}
TREE_ENGLISH = {"pine_nut": "Korean Pine", "ginkgo_nut": "Ginkgo", "bay_leaf": "Bay Laurel"}
# 비슷한 바닐라 나무의 통나무와 잎, 나무 모양. 적지 않은 나무는 참나무를 쓴다.
WOODS = {
    "cherry": "peach plum cherry apricot almond green_plum",
    "birch": "ginkgo_nut loquat hazelnut",
    "dark_oak": "chestnut walnut pecan",
    "spruce": "pine_nut",
    "acacia": "olive pomegranate pistachio fig",
    "jungle": "avocado mango lychee durian guava mangosteen rambutan jackfruit starfruit cashew macadamia tamarind cinnamon star_anise clove",
    "palm": "banana coconut papaya date",
}
WOOD_OF = {crop: wood for wood, crops in WOODS.items() for crop in crops.split()}
# 야생은 같은 기후의 작물이 많을수록 하나하나가 드물어져, 전체로는 청크 몇 개에 한 무리꼴이 된다
WILD_SPACING = {"field": 20, "trellis": 20, "water": 20, "mushroom": 40, "tree": 20}
RAREST_AT_LEAST = 80
TRADE_LEVELS = 5
FARMER_TRADES = 4
# 농부의 옷차림(태어난 바이옴)마다 거래하는 작물의 기후
FARMER_CLIMATES = {
    "plains": ["temperate"], "taiga": ["cold"], "snow": ["cold"], "jungle": ["hot"],
    "desert": ["dry"], "savanna": ["hot", "dry"], "swamp": ["wet"],
}
# 달콤한 열매 덤불이 나던 자리에 대신 나는 과일. 숫자는 바닐라의 빈도다.
BERRY_BUSHES = ("blueberry", "raspberry")
SWEET_BERRY_PATCHES = {"patch_common": 32, "patch_rare": 384}
# 임시 그림에 쓰는 색
COLORS = dict(pair.split(":") for pair in """
strawberry:d8283c blueberry:4a5fb0 raspberry:d63a6a cranberry:b01e34 grape:6a3fa0 muskmelon:a8c66c kiwi:8a7a3a pineapple:e6b530
passion_fruit:6a2a5a dragon_fruit:e0408a apple:d02c2c pear:c9d25a peach:f5a487 plum:7a2f5c cherry:b8142c apricot:f0a040 persimmon:ee7a22
jujube:9a3a22 chestnut:6e3b1f walnut:a07848 almond:c99a66 tangerine:f59322 orange:f07c14 lemon:f4dc3c fig:6b3f63 pomegranate:c4313c
olive:7b8a3a avocado:4a6a2c banana:f2d43c mango:f4a62a coconut:7a5234 papaya:f28a3c lychee:d8465a durian:a4a03c loquat:f0b448
pine_nut:ecd9a8 ginkgo_nut:e4d48c quince:e0c83c guava:a8cc68 mangosteen:5c2444 rambutan:d43a34 jackfruit:b8b03c starfruit:e8d844
date:8a4a24 pecan:94582c hazelnut:b0743c pistachio:a8bc6c cashew:e4cc9c macadamia:c8a878 blackberry:38204c green_grape:b4d468
green_plum:98c04c lime:7cc43c grapefruit:f47c5c tamarind:8c5c38
napa_cabbage:dce8a0 cabbage:9ccc6c lettuce:84c440 spinach:3c7c34 perilla:4c8c44 kale:3c6c44 bok_choy:78b448 water_dropwort:5ca444
garlic_chives:4c9434 mustard_greens:6c7c3c arugula:54943c celery:a4d078 daikon:f0f4e4 turnip:d8a8cc sweet_potato:b04a5c onion:d89848
garlic:f0e8d8 green_onion:74b45c ginger:d4b070 burdock:8c6c48 lotus_root:e4ccb0 balloon_flower:e8dcc0 ginseng:e0c08c
jerusalem_artichoke:c89c70 cassava:9c6c48 tomato:e03828 cucumber:4c9c3c eggplant:5c3070 chili_pepper:d42818 bell_pepper:f0b820
zucchini:80b848 kabocha:3c6438 broccoli:3c8840 cauliflower:f0ecd8 asparagus:68a048 artichoke:7c9c68 kohlrabi:a8d08c brussels_sprout:7cac48
bracken:8c6c50 mugwort:7c9870 chicory:b8d078 parsnip:ecdcac jicama:d8bc8c konjac:7c6454 water_chestnut:5c3428 red_radish:e02c54
cherry_tomato:f0442c jalapeno:3c8c38 leek:8cbc70
rice:e2c75a barley:d8b858 oat:dcc890 corn:f4cc38 buckwheat:6c4c3c soybean:dccc84 red_bean:8c2830 peanut:d0a464 sesame:ece0bc mung_bean:7c9a3c rye:b89c5c
basil:4ca03c mint:5cc48c rosemary:5c8068 thyme:7c9068 cilantro:64ac3c parsley:4c9438 dill:88b04c sage:94a888 lavender:9c78d0
lemongrass:b0c868 black_pepper:3c342c turmeric:e49820 wasabi:98c868 vanilla_bean:4c3020 saffron:d44c20 cumin:b08c50 tea_leaf:5c9444
coffee:8c2c24 hop:9ccc64 chamomile:f8ec90 aloe:78b47c cinnamon:a8602c hibiscus:e03858 lemon_balm:88c858 cardamom:9cb878 bay_leaf:5c8450
sansho:a0482c star_anise:7c4424 clove:6c3820 oregano:6c9c54
shiitake:8a5a34 matsutake:c09464 oyster_mushroom:b4a898 enoki:f4e8c8 king_oyster_mushroom:d8b890 wood_ear:4c3430 reishi:a83420
lions_mane:f4f0e4 button_mushroom:f0e8dc truffle:3c3028 neungi:6c4c34
rapeseed:f0d42c cotton:f8f8f4 flax:6c98dc ramie:8cb468 indigo:34509c sugar_beet:d8c8b0 jute:a8944c stevia:74b850
""".split())
COLORS = {crop: "#" + color for crop, color in COLORS.items()}

NO_SHEARS = {"type": "minecraft:inverted", "term": {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8")


def item(name, low=1, high=1, condition=None):
    entry = {"type": "minecraft:item", "name": name}
    if (low, high) != (1, 1):
        entry["modifier"] = {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}
    if condition:
        entry["condition"] = condition
    return {"rolls": 1, "entries": [entry]}


def state(block, **properties):
    return {"type": "minecraft:match_block", "blocks": block, "state": properties}


def chance(value):
    return {"type": "minecraft:random_chance", "chance": value}


def table(kind, *pools):
    return {"type": f"minecraft:{kind}", "pools": list(pools)}


def tree_shape(crop_id):
    """나무의 통나무, 잎, 줄기와 잎 배치."""
    style = WOOD_OF.get(crop_id, "oak")
    # 벚나무 잎은 늘 분홍색이라 잎은 참나무 것을 쓴다
    wood = "jungle" if style == "palm" else style
    leaf = ("oak" if wood == "cherry" else wood) + "_leaves"
    height = {"jungle": (5, 3), "palm": (6, 2), "spruce": (5, 2), "dark_oak": (5, 2)}.get(style, (4, 2))
    trunk = {"type": "minecraft:straight_trunk_placer", "base_height": height[0], "height_rand_a": height[1], "height_rand_b": 0}
    foliage = {"type": "minecraft:blob_foliage_placer", "height": 2 if style == "palm" else 3, "offset": 0, "radius": 2}
    if style == "acacia":
        # 이보다 낮으면 줄기가 땅에서부터 휘어 밑동이 빈다
        trunk = {"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 2}
        foliage = {"type": "minecraft:acacia_foliage_placer", "offset": 0, "radius": 2}
    if style == "spruce":
        foliage = {"type": "minecraft:spruce_foliage_placer", "offset": 1, "radius": 2, "trunk_height": 2}
    return wood, leaf, trunk, foliage


def seasons_of(row):
    """작물이 자라는 철. 사바나처럼 열대와 겹치는 기후의 작물에는 우기나 건기를 더한다."""
    names = row["제철"].split("·")
    climate = CLIMATES[row["기후"]]
    known = TROPICAL_SEASONS if climate == "hot" else SEASONS
    assert all(name in known for name in names), f"{row['이름']}의 제철이 기후와 맞지 않는다: {row['제철']}"
    seasons = [known[name] for name in names]
    if climate != "hot" and set(BIOMES[climate].split()) & set(BIOMES["hot"].split()):
        tropical = {IN_TROPICS[name] for name in names}
        seasons += [season for name, season in TROPICAL_SEASONS.items() if name in tropical]
    return seasons


def wild_rarity(rows):
    """작물마다 야생 무리 하나가 나오기까지의 평균 청크 수."""
    counts = Counter((row["기후"], WILD_SPACING[KINDS[row["키우는 곳"]]], row["키우는 곳"] == "나무") for row in rows)
    return {
        row["id"]: max(RAREST_AT_LEAST, counts[row["기후"], WILD_SPACING[KINDS[row["키우는 곳"]]], row["키우는 곳"] == "나무"] * WILD_SPACING[KINDS[row["키우는 곳"]]])
        for row in rows
    }


# 농부가 에메랄드 1개에 사 가는 수확물 수. 비슷한 바닐라 작물의 거래(밀 20, 당근 22, 감자 26, 비트 15)를 따른다.
SOLD_COUNT = {SLOWNESS["빠름"]: 20, SLOWNESS["보통"]: 22, SLOWNESS["느림"]: 26}
# 물, 지지대, 어두운 곳이 필요해 키우기 까다로운 작물
SOLD_COUNT_HARD = 15
# 떠돌이 상인의 바닐라 묘목 값
SAPLING_PRICE = 5

# 기후마다 지금까지 거래를 만든 작물 수
crops_traded = Counter()


class Module:
    def __init__(self, folder, mod_id, title_en, title_ko):
        self.out = ROOT.parents[2] / PUBLIC[folder] / "src/main/generated"
        shutil.rmtree(self.out, ignore_errors=True)
        self.id = mod_id
        self.en = {f"itemGroup.{mod_id}": title_en}
        self.ko = {f"itemGroup.{mod_id}": title_ko}
        self.crops = []
        self.tags = {}
        self.borrowed = {}

    def data(self, path, value, namespace=None):
        write_json(self.out / "data" / (namespace or self.id) / f"{path}.json", value)

    def asset(self, path, value):
        write_json(self.out / "assets" / self.id / f"{path}.json", value)

    def texture(self, path, image):
        target = self.out / "assets" / self.id / "textures" / f"{path}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        image.save(target)

    def art(self, path, crop_id, behind=None):
        """작물 그림. behind가 있으면 그 뒤에 깐다."""
        image, source = textures.find(path, crop_id, COLORS[crop_id])
        if source:
            self.borrowed[path] = source
        return Image.alpha_composite(behind, image) if behind else image

    def recipe(self, name, ingredient, data, before_26_3=False, mods=()):
        """조합법과, 재료를 얻으면 조합법 책에 나타나게 하는 발전 과제. before_26_3이면 26.2까지의 형식도 함께 적는다. mods가 있으면 그 가운데 하나라도 있을 때만 쓴다."""
        recipe_id = f"{self.id}:{name}"
        unlocked = {"recipes": recipe_id, "recipe": recipe_id} if before_26_3 else {"recipes": recipe_id}
        only = with_mods(*mods) if mods else {}
        self.data(f"recipe/{name}", {**only, **data})
        self.data(f"advancement/recipes/misc/{name}", {
            **only,
            "parent": "minecraft:recipes/root",
            "criteria": {
                "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": ingredient}]}},
                "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": unlocked},
            },
            "requirements": [["has_the_recipe", "has_ingredient"]],
            "rewards": {"recipes": [recipe_id]},
        })

    def tag(self, path, value):
        self.tags.setdefault(path, []).append(value)

    def name(self, kind, crop_id, en, ko):
        self.en[f"{kind}.{self.id}.{crop_id}"] = en
        self.ko[f"{kind}.{self.id}.{crop_id}"] = ko

    def item_model(self, name, texture_image):
        self.asset(f"items/{name}", {"model": {"type": "minecraft:model", "model": f"{self.id}:item/{name}"}})
        self.asset(f"models/item/{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{self.id}:item/{name}"}})
        self.texture(f"item/{name}", texture_image)

    def shaped(self, name, texture, elements):
        """생김새를 직접 정한 모델. texture는 이미 저장한 블록 그림의 이름."""
        self.asset(f"models/block/{name}", {"textures": {"plant": f"{self.id}:block/{texture}", "particle": f"{self.id}:block/{texture}"}, "ambientocclusion": False, "elements": elements})
        return {"model": f"{self.id}:block/{name}"}

    def cross(self, name, image):
        self.asset(f"models/block/{name}", {"parent": "minecraft:block/cross", "textures": {"cross": f"{self.id}:block/{name}"}})
        self.texture(f"block/{name}", image)
        return {"model": f"{self.id}:block/{name}"}

    def trade(self, crop, planted, produce):
        """농부는 수확물을 사고 씨앗을 팔며, 떠돌이 상인도 씨앗을 판다."""
        crop_id, climate = crop["id"], crop["climate"]
        emerald = {"id": "minecraft:emerald"}
        sold = SOLD_COUNT[crop["slowness"]] if crop["kind"] in ("field", "tree") else SOLD_COUNT_HARD
        price = {**emerald, "count": SAPLING_PRICE} if crop["kind"] == "tree" else emerald
        self.data(f"villager_trade/farmer/{crop_id}_emerald", farmer_buys(produce, sold))
        self.data(f"villager_trade/farmer/emerald_{crop_id}", {"wants": price, "gives": {"id": planted}, "max_uses": 12, "reputation_discount": 0.05, "xp": 1})
        self.data(f"villager_trade/wandering_trader/emerald_{crop_id}", {"wants": price, "gives": {"id": planted, "count": 2}, "max_uses": 8, "reputation_discount": 0.05})
        # 같은 기후의 작물을 다섯 레벨에 고르게 나눈다. 바닐라 거래 목록에는 넣지 않는다.
        level = crops_traded[climate] % TRADE_LEVELS + 1
        crops_traded[climate] += 1
        self.tag(f"{CORE}:villager_trade/farmer/{climate}/{level}", f"{self.id}:farmer/{crop_id}_emerald")
        self.tag(f"{CORE}:villager_trade/farmer/{climate}/{level}", f"{self.id}:farmer/emerald_{crop_id}")
        self.tag(f"{CORE}:villager_trade/wandering_trader", f"{self.id}:wandering_trader/emerald_{crop_id}")

    def add(self, row, rarity):
        crop_id, ko = row["id"], row["이름"]
        kind = KINDS[row["키우는 곳"]]
        en = ENGLISH.get(crop_id, crop_id.replace("_", " ").title())
        produce = VANILLA_FRUIT.get(crop_id, f"{self.id}:{crop_id}")
        crop = {
            "id": crop_id,
            "kind": kind,
            "climate": CLIMATES[row["기후"]],
            "seasons": seasons_of(row),
            "regrows": row["수확"] == "반복",
            "separate_seed": row["심는 것"] != "수확물",
            "slowness": SLOWNESS[row["속도"]],
            "nutrition": NUTRITION if row["날로 먹기"] == "예" else 0,
            "fruit": produce,
        }
        if kind == "tree":
            crop["logs"] = f"minecraft:{tree_shape(crop_id)[0]}_logs"
        self.crops.append(crop)
        if produce.startswith(self.id):
            self.name("item", crop_id, en, ko)
            self.item_model(crop_id, self.art(f"item/{crop_id}", crop_id))
            self.tag(PRODUCE_TAGS.get(row["모드"], "c:item/crops"), produce)
        if kind == "tree":
            self.add_tree(crop, TREE_ENGLISH.get(crop_id, en), ko, produce, rarity)
        else:
            seeds = [int(n) for n in row["씨앗 수"].split("~")] if row["씨앗 수"] else None
            self.add_field_crop(crop, en, ko, produce, HARVEST[row["속도"]], seeds, rarity)
        if crop_id in CONVERSIONS:
            result = CONVERSIONS[crop_id]
            self.recipe(f"{result}_from_{crop_id}", produce, {
                "type": "minecraft:crafting_shapeless", "group": result, "ingredients": [produce], "result": {"id": f"minecraft:{result}"},
            })

    def add_field_crop(self, crop, en, ko, produce, amount, seeds, rarity):
        crop_id = crop["id"]
        trellis, water, mushroom = (crop["kind"] == kind for kind in ("trellis", "water", "mushroom"))
        block, wild = f"{self.id}:{crop_id}_crop", f"{self.id}:wild_{crop_id}"
        planted = produce
        if crop["separate_seed"]:
            suffix, seed_en, seed_ko = ("spawn", "Spawn", "종균") if mushroom else ("seeds", "Seeds", "씨앗")
            planted = f"{self.id}:{crop_id}_{suffix}"
            self.name("item", f"{crop_id}_{suffix}", f"{en} {seed_en}", f"{ko} {seed_ko}")
            self.item_model(f"{crop_id}_{suffix}", self.art(f"item/{crop_id}_{suffix}", crop_id))
            if not mushroom:
                self.tag("c:item/seeds", planted)
        self.name("block", f"{crop_id}_crop", f"{en} Crop", f"{ko} 작물")
        self.name("block", f"wild_{crop_id}", f"Wild {en}", f"야생 {ko}")

        # 0-1, 2-3, 4-6, 7살을 네 그림으로 나눈다
        stage_of = [0, 0, 1, 1, 2, 2, 2, 3]
        behind = drawings.trellis() if trellis else None
        if mushroom:
            self.texture(f"block/{crop_id}_crop", mushroom_models.image(crop_id))
            stages = [self.shaped(f"{crop_id}_stage{i}", f"{crop_id}_crop", mushroom_models.on_ground(crop_id, i)) for i in range(4)]
        else:
            stages = [self.cross(f"{crop_id}_stage{i}", self.art(f"block/{crop_id}_stage{i}", crop_id, behind)) for i in range(4)]
        if water:
            stages = [self.shaped(f"{crop_id}_stage{i}", f"{crop_id}_stage{i}", water_crop_shape()) for i in range(4)]
        if mushroom:
            variants = {f"age={age},support=down": stages[age] for age in range(4)}
            for age in range(4):
                on_wall = self.shaped(f"{crop_id}_wall_stage{age}", f"{crop_id}_crop", mushroom_models.on_wall(crop_id, age))
                for side, turn in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
                    variants[f"age={age},support={side}"] = on_wall | ({"y": turn} if turn else {})
        elif trellis:
            variants = {f"age={age},half={half}": stages[stage] for age, stage in enumerate(stage_of) for half in ("lower", "upper")}
        else:
            variants = {f"age={age}": stages[stage] for age, stage in enumerate(stage_of)}
        self.asset(f"blockstates/{crop_id}_crop", {"variants": variants})
        if textures.source_of(f"block/wild_{crop_id}"):
            wild_model = self.cross(f"wild_{crop_id}", self.art(f"block/wild_{crop_id}", crop_id))
        elif trellis:
            # 야생 덩굴에는 지지대가 없다
            wild_model = self.cross(f"wild_{crop_id}", self.art(f"block/{crop_id}_stage3", crop_id))
        else:
            wild_model = stages[3]
        self.asset(f"blockstates/wild_{crop_id}", {"variants": {"": wild_model}})

        ripe = state(block, age="3" if mushroom else "7")
        if trellis:
            lower_ripe = state(block, age="7", half="lower")
            pools = [item(f"{CORE}:trellis"), item(planted, condition=state(block, half="lower")), item(produce, *amount, lower_ripe)]
            # 익은 덩굴의 위 칸만 부수면 아래 칸은 남고 열매가 나온다. 아래 칸을 부술 때는 위 칸이 뒤따라 부서지므로 두 번 나오지 않는다.
            only_upper = {"type": "minecraft:location_check", "offsetY": -1, "predicate": {"block": {"blocks": block, "state": {"half": "lower"}}}}
            pools.append(item(produce, *amount, {"type": "minecraft:all_of", "terms": [state(block, age="7", half="upper"), only_upper]}))
        else:
            pools = [item(planted), item(produce, *amount, ripe)]
        self.data(f"loot_table/blocks/{crop_id}_crop", table("block", *pools))
        # 씨앗은 작물마다 정한 개수만큼 나온다. 수확물을 심는 작물은 다시 심을 몫을 하나 더 주고, 버섯 종균과 커피콩은 가끔만 나온다.
        if seeds:
            seed_back = item(planted, seeds[0], seeds[-1])
        else:
            seed_back = item(planted, condition=chance(0.1) if crop["regrows"] else None)
        self.data(f"loot_table/harvest/{crop_id}_crop", table("block_interact", item(produce, *amount), seed_back))
        self.data(f"loot_table/blocks/wild_{crop_id}", table("block", item(planted, 1, 2), item(produce, condition=chance(0.5))))

        if not mushroom:
            self.tag("minecraft:block/crops", block)
            self.tag("minecraft:block/bee_growables", block)
        if not water:
            for plant in (block, wild):
                self.tag("minecraft:block/washed_away_by_fluids", plant)
        if not mushroom and not water:
            self.tag("minecraft:block/maintains_farmland", block)
        if crop["kind"] == "field":
            # 바닐라 농부가 씨앗을 줍고 빈 밭에 심는다. 지지대와 물이 필요한 것은 맡기지 않는다
            self.tag("minecraft:item/villager_plantable_seeds", planted)
        self.trade(crop, planted, produce)
        self.data(f"worldgen/feature/wild_{crop_id}", {"type": "minecraft:simple_block", "to_place": {"id": wild}})
        spread = lambda n: {"type": "minecraft:trapezoid", "min": -n, "max": n, "plateau": 0}
        if water:
            self.data(f"worldgen/placed_feature/wild_{crop_id}", {
                "feature": wild,
                "placement": [
                    {"type": "minecraft:rarity_filter", "chance": rarity},
                    {"type": "minecraft:in_square"},
                    {"type": "minecraft:count", "count": 24},
                    {"type": "minecraft:offset", "x": spread(5), "y": spread(0), "z": spread(5)},
                    {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
                    {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                        {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"},
                        {"type": "minecraft:would_survive", "state": wild},
                    ]}},
                    {"type": "minecraft:biome"},
                ],
            })
            return
        self.wild_patch(f"wild_{crop_id}", wild, rarity)
        for name, vanilla_rarity in SWEET_BERRY_PATCHES.items():
            if crop_id in BERRY_BUSHES:
                self.wild_patch(f"{crop_id}_{name}", wild, vanilla_rarity * len(BERRY_BUSHES))

    def wild_patch(self, name, wild, rarity):
        spread = lambda n: {"type": "minecraft:trapezoid", "min": -n, "max": n, "plateau": 0}
        self.data(f"worldgen/placed_feature/{name}", {
            "feature": wild,
            "placement": [
                {"type": "minecraft:rarity_filter", "chance": rarity},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
                {"type": "minecraft:biome"},
                {"type": "minecraft:count", "count": 24},
                {"type": "minecraft:offset", "x": spread(5), "y": spread(2), "z": spread(5)},
                {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                    {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"},
                    {"type": "minecraft:would_survive", "state": wild},
                ]}},
            ],
        })

    def add_tree(self, crop, en, ko, produce, rarity):
        wood, leaf, trunk, foliage = tree_shape(crop["id"])
        crop_id = crop["id"]
        sapling, leaves, fruit_leaves, fruit, tree = (f"{self.id}:{crop_id}_{part}" for part in ("sapling", "leaves", "fruit_leaves", "fruit", "tree"))
        self.name("block", f"{crop_id}_sapling", f"{en} Sapling", f"{ko}나무 묘목")
        self.name("block", f"{crop_id}_leaves", f"{en} Leaves", f"{ko}나무 잎")
        self.name("block", f"{crop_id}_fruit_leaves", f"Fruiting {en} Leaves", f"열매 맺는 {ko}나무 잎")
        self.name("block", f"{crop_id}_fruit", f"Hanging {en}", f"매달린 {ko}")

        sapling_art = self.art(f"block/{crop_id}_sapling", crop_id)
        self.asset(f"blockstates/{crop_id}_sapling", {"variants": {"": self.cross(f"{crop_id}_sapling", sapling_art)}})
        self.item_model(f"{crop_id}_sapling", sapling_art)
        # 잎은 바닐라 잎과 같고, 열매를 맺는 잎에만 꽃을 겹친다
        flower = self.art(f"block/{crop_id}_flower", crop_id)
        self.texture(f"block/{crop_id}_flower", flower)
        self.asset(f"models/block/{crop_id}_fruit_leaves", flowering_leaves_model(f"{self.id}:block/{crop_id}_flower", f"minecraft:block/{leaf}"))
        for block, model in ((f"{crop_id}_leaves", f"minecraft:block/{leaf}"), (f"{crop_id}_fruit_leaves", f"{self.id}:block/{crop_id}_fruit_leaves")):
            self.asset(f"blockstates/{block}", {"variants": {"": {"model": model}}})
            self.asset(f"items/{block}", {"model": {"type": "minecraft:model", "model": model, "tints": [{"type": "minecraft:constant", "value": -12012264}]}})
        stages = {
            f"{crop_id}_blossom": textures.hang(flower, 0.25),
            f"{crop_id}_unripe": textures.hang(self.art(f"block/{crop_id}_unripe", crop_id), 0.6),
            f"{crop_id}_ripe": textures.hang(self.art(f"block/{crop_id}_ripe", crop_id), 1),
        }
        self.asset(f"blockstates/{crop_id}_fruit", {"variants": {f"age={age}": self.cross(name, image) for age, (name, image) in enumerate(stages.items())}})

        bonus = lambda *chances: {"type": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": list(chances)}
        self.data(f"loot_table/blocks/{crop_id}_sapling", table("block", item(sapling)))
        for block in (leaves, fruit_leaves):
            self.data(f"loot_table/blocks/{block.split(':')[1]}", table(
                "block",
                {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": block, "condition": NO_SHEARS["term"]},
                    {"type": "minecraft:item", "name": sapling, "condition": bonus(0.05, 0.0625, 0.083333336, 0.1)},
                ]}]},
                {"rolls": 1, "condition": NO_SHEARS, "entries": item("minecraft:stick", 1, 2, bonus(0.02, 0.022222223, 0.025, 0.033333335, 0.1))["entries"]},
            ))
        self.tag("minecraft:block/washed_away_by_fluids", fruit)
        # 손으로 따도 물이나 피스톤에 떨어져도 나오는 양은 같다
        self.data(f"loot_table/blocks/{crop_id}_fruit", table("block", item(produce, 1, 2, state(fruit, age="2"))))
        self.data(f"loot_table/harvest/{crop_id}_fruit", table("block_interact", item(produce, 1, 2)))

        for registry in ("block", "item"):
            self.tag(f"minecraft:{registry}/saplings", sapling)
            for block in (leaves, fruit_leaves):
                self.tag(f"minecraft:{registry}/leaves", block)
        self.trade(crop, sapling, produce)
        self.data(f"worldgen/feature/{crop_id}_tree", {
            "type": "minecraft:tree",
            "below_trunk_provider": "minecraft:soil_beneath_tree",
            "decorators": [],
            "foliage_placer": foliage,
            "foliage_provider": {"type": "minecraft:weighted", "entries": [{"data": leaves, "weight": 2}, {"data": fruit_leaves, "weight": 1}]},
            "ignore_vines": True,
            "minimum_size": {"type": "minecraft:two_layers_feature_size"},
            "trunk_placer": trunk,
            "trunk_provider": {"id": f"minecraft:{wood}_log", "properties": {"axis": "y"}},
        })
        self.data(f"worldgen/placed_feature/wild_{crop_id}", {
            "feature": tree,
            "placement": [
                {"type": "minecraft:rarity_filter", "chance": rarity},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
                {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
                {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": sapling}},
                {"type": "minecraft:biome"},
            ],
        })

    def finish(self):
        write_json(self.out / f"{self.id}.crops.json", self.crops)
        self.asset("lang/en_us", self.en)
        self.asset("lang/ko_kr", self.ko)
        for path, values in self.tags.items():
            namespace, name = path.split(":")
            self.data(f"tags/{name}", {"values": values}, namespace)
        if self.borrowed:
            (self.out / f"{self.id}-third-party-art.txt").write_text(textures.credits(self.borrowed), encoding="utf-8", newline="\n")


def with_mods(*mods):
    """이 모드 가운데 하나라도 있을 때만 읽는 데이터."""
    return {"fabric:load_conditions": [{"condition": "fabric:any_mods_loaded", "values": list(mods)}]}


def farmer_buys(produce, count):
    return {"wants": {"id": produce, "count": count}, "gives": {"id": "minecraft:emerald"}, "max_uses": 16, "reputation_discount": 0.05, "xp": 2}


def plane(low, high, uv, rotation, faces):
    """양쪽에서 보이는 얇은 판."""
    return {"from": low, "to": high, "rotation": rotation, "shade": False, "faces": {face: {"uv": uv, "texture": "#plant"} for face in faces}}


def water_crop_shape():
    """물 위로 올라온 작물. 물속에는 그림의 맨 아랫줄을 길게 늘여 줄기로 쓴다."""
    surface = 12
    turn = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
    return [plane(low, high, uv, turn, faces)
            for bottom, top, uv in ((surface, surface + 16, [0, 0, 16, 16]), (0, surface, [0, 15, 16, 16]))
            for low, high, faces in (([0.8, bottom, 8], [15.2, top, 8], ("north", "south")), ([8, bottom, 0.8], [8, top, 15.2], ("west", "east")))]


def flowering_leaves_model(texture, leaves):
    faces = ("down", "up", "north", "south", "west", "east")
    cube = lambda ref, **extra: {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"uv": [0, 0, 16, 16], "texture": ref, "cullface": f, **extra} for f in faces}}
    return {
        "parent": "minecraft:block/block",
        "textures": {"particle": leaves, "leaves": leaves, "flower": texture},
        "elements": [cube("#leaves", tintindex=0), cube("#flower")],
    }


def generate_core(rows):
    core = Module("core", CORE, "Shared Soil", "Shared Soil")
    core.en, core.ko = {}, {}
    trellis_mods = [mod_id for name, (_, mod_id, *_) in MODULES.items() if any(row["모드"] == name and row["키우는 곳"] == "지지대" for row in rows)]
    core.name("block", "trellis", "Trellis", "지지대")
    core.asset("blockstates/trellis", {"variants": {"": core.cross("trellis", drawings.trellis())}})
    core.item_model("trellis", drawings.trellis())
    core.data("loot_table/blocks/trellis", table("block", item(f"{CORE}:trellis")))
    core.recipe("trellis", "minecraft:stick", {"type": "minecraft:crafting_shaped", "pattern": ["# #", "   ", "# #"], "key": {"#": "minecraft:stick"}, "result": {"id": f"{CORE}:trellis", "count": 2}}, mods=trellis_mods)
    core.name("block", "withered_crop", "Withered Crop", "시든 작물")
    core.asset("blockstates/withered_crop", {"variants": {"": core.cross("withered_crop", drawings.withered())}})
    # 바닐라 작물처럼, 심은 것이 있으면 밭이 말라도 흙으로 돌아가지 않는다
    core.name("block", "greenhouse", "Greenhouse Block", "온실 블록")
    core.en[f"tooltip.{CORE}.greenhouse"] = "Turns glass blocks within %s×%s, up to %s blocks higher or lower, into a greenhouse roof"
    core.ko[f"tooltip.{CORE}.greenhouse"] = "%s×%s 안에서 위아래 %s칸까지의 유리 블록을 온실 지붕으로 만든다"
    core.texture("block/greenhouse", drawings.greenhouse())
    core.asset("models/block/greenhouse", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{CORE}:block/greenhouse"}})
    core.asset("blockstates/greenhouse", {"variants": {"": {"model": f"{CORE}:block/greenhouse"}}})
    core.asset("items/greenhouse", {"model": {"type": "minecraft:model", "model": f"{CORE}:block/greenhouse"}})
    core.data("loot_table/blocks/greenhouse", table("block", item(f"{CORE}:greenhouse")))
    # 뜨겁고 투명한 것과 차갑고 투명한 것을 유리에 넣는다
    core.recipe("greenhouse", "minecraft:magma_cream", {
        "type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:magma_cream", "minecraft:packed_ice", "minecraft:glass"],
        "result": {"id": f"{CORE}:greenhouse", "count": 2},
    }, mods=GREENHOUSE_MODS)
    core.data("tags/block/mineable/axe", {"values": [f"{CORE}:greenhouse"]}, "minecraft")
    for tag in ("maintains_farmland", "washed_away_by_fluids"):
        core.data(f"tags/block/{tag}", {"values": [f"{CORE}:withered_crop", f"{CORE}:trellis"]}, "minecraft")
    for ko, climate in CLIMATES.items():
        core.en[f"climate.{CORE}.{climate}"] = climate.title()
        core.ko[f"climate.{CORE}.{climate}"] = ko
    for label, en, ko in (("climate", "Climate: %s", "기후: %s"), ("season", "Season: %s", "제철: %s"), ("fruit_season", "Bears fruit in: %s", "열매 철: %s"), ("tropics", "In the tropics: %s", "열대에서는: %s")):
        core.en[f"tooltip.{CORE}.{label}"] = en
        core.ko[f"tooltip.{CORE}.{label}"] = ko
    for ko, season in (SEASONS | TROPICAL_SEASONS).items():
        core.en[f"season.{CORE}.{season}"] = season.title() + (" Season" if ko in TROPICAL_SEASONS else "")
        core.ko[f"season.{CORE}.{season}"] = ko
    core.en[f"gamerule.{CORE}.vanilla_crop_rules"] = "Climate, season and harvest rules for vanilla crops"
    core.ko[f"gamerule.{CORE}.vanilla_crop_rules"] = "바닐라 작물에도 기후, 제철, 우클릭 수확 적용"
    trade_set = lambda name, trades, amount: core.data(f"trade_set/{name}", {"trades": f"#{CORE}:{trades}", "amount": amount, "random_sequence": f"{CORE}:trade_set/{name}"})
    core.data("tags/villager_trade/wandering_trader", {"values": []})
    trade_set("wandering_trader", "wandering_trader", 3)
    for level in range(1, TRADE_LEVELS + 1):
        for climate in BIOMES:
            core.data(f"tags/villager_trade/farmer/{climate}/{level}", {"values": []})
        for clothes, climates in FARMER_CLIMATES.items():
            trades = f"farmer/{climates[0]}/{level}"
            if len(climates) > 1:
                trades = f"farmer/{clothes}/{level}"
                core.data(f"tags/villager_trade/{trades}", {"values": [f"#{CORE}:farmer/{climate}/{level}" for climate in climates]})
            trade_set(f"farmer/{clothes}/{level}", trades, FARMER_TRADES)
    core.data("tags/block/supports_water_crops", {"values": ["#minecraft:substrate_overworld", "minecraft:farmland", "minecraft:clay"]})
    core.data("tags/block/supports_mushrooms", {"values": ["#minecraft:logs"]})
    core.data("tags/block/greenhouse_roof", {"values": ["#c:glass_blocks"]})
    for climate, biomes in BIOMES.items():
        core.data(f"tags/worldgen/biome/climate/{climate}", {"values": [f"minecraft:{b}" for b in biomes.split()]})
    core.asset("lang/en_us", core.en)
    core.asset("lang/ko_kr", core.ko)


def add_substrate(module):
    """버섯 배지: 통나무 대신 넓게 깔아 버섯을 키우는 블록."""
    name = f"{module.id}:mushroom_substrate"
    module.name("block", "mushroom_substrate", "Mushroom Substrate", "버섯 배지")
    module.texture("block/mushroom_substrate", drawings.substrate())
    module.asset("models/block/mushroom_substrate", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{module.id}:block/mushroom_substrate"}})
    module.asset("blockstates/mushroom_substrate", {"variants": {"": {"model": f"{module.id}:block/mushroom_substrate"}}})
    module.asset("items/mushroom_substrate", {"model": {"type": "minecraft:model", "model": f"{module.id}:block/mushroom_substrate"}})
    module.data("loot_table/blocks/mushroom_substrate", table("block", item(name)))
    module.recipe("mushroom_substrate", "minecraft:bone_meal", {"type": "minecraft:crafting_shapeless", "ingredients": ["#minecraft:logs"] * 4 + ["minecraft:bone_meal"], "result": {"id": name, "count": 4}})
    module.tag(f"{CORE}:block/supports_mushrooms", name)
    module.tag(f"{CORE}:block/speeds_up_mushrooms", name)
    module.tag("minecraft:block/mineable/shovel", name)


def generate_seasons():
    seasons = Module("seasons", "farming_season", "Farming Season", "Farming Season")
    seasons.en = {
        "gamerule.farming_season.days_per_season": "Days in each season",
        "commands.farming_season.season": "%s, day %s of %s",
        "commands.farming_season.season.none": "There are no seasons here",
    }
    seasons.ko = {
        "gamerule.farming_season.days_per_season": "한 계절의 날짜 수",
        "commands.farming_season.season": "%s %s일째 (한 계절은 %s일)",
        "commands.farming_season.season.none": "이곳에는 계절이 없습니다",
    }
    seasons.data("tags/worldgen/biome/snows_in_winter", {"values": [f"#{CORE}:climate/temperate", f"#{CORE}:climate/cold", "minecraft:swamp"]})
    seasons.data("tags/worldgen/biome/tropics", {"values": [f"#{CORE}:climate/hot"]})
    seasons.data("tags/worldgen/biome/seasonless", {"values": ["minecraft:lush_caves", "#minecraft:is_nether", "#minecraft:is_end"]})
    seasons.asset("lang/en_us", seasons.en)
    seasons.asset("lang/ko_kr", seasons.ko)


def main():
    with open(ROOT / "crops.csv", encoding="utf-8-sig", newline="") as file:
        rows = [row for row in csv.DictReader(file) if row["상태"] == "확정"]
    generate_core(rows)
    generate_seasons()
    rarity = wild_rarity(rows)
    for name, module_args in MODULES.items():
        module = Module(*module_args)
        for row in rows:
            if row["모드"] == name:
                module.add(row, rarity[row["id"]])
        if name == "버섯":
            add_substrate(module)
        module.finish()
        print(module.id, len(module.crops))


if __name__ == "__main__":
    main()
