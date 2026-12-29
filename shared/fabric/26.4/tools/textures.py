"""작물 그림 자리마다 쓸 그림을 고른다.

다른 모드의 MIT 그림이 있으면 그것을 쓰고, 색만 바꾸면 되는 것은 바꿔 쓰고, 나머지는 drawings.py에서 그린다.
원본은 third_party에 고치지 않은 채로 둔다.
"""
from pathlib import Path

import numpy as np
from PIL import Image

import drawings
from pixel import ramp

ART = Path(__file__).resolve().parent / "third_party"

SOURCES = {
    "croptopia-refabricated": ("Croptopia (Croptopia Refabricated)", "https://github.com/pcal43/croptopia-refabricated", "e2882cab2b66"),
    "farmersdelight": ("Farmer's Delight", "https://github.com/vectorwing/FarmersDelight", "dd8b9b0bfec9"),
    "simplefarming": ("Simple Farming", "https://github.com/cweckerl/simplefarming", "afd9564c1c0b"),
    "expandeddelight": ("Expanded Delight", "https://github.com/ianm1647/expandeddelight", "ea8264006547"),
    "ramadandelight": ("Ramadan Delight", "https://github.com/MehdiNoui/RamadanDelight", "58130726483f"),
    "seed-to-cellar": ("Seed to Cellar", "https://github.com/spencerharris192/seed-to-cellar", "dec5b7944819"),
    "ahandfulofacorns": ("A handful of acorns", "https://github.com/Lepidocrocite/ahandfulofacorns", "33eccd527a54"),
    "xue-s-fruit": ("xue-s-Fruit", "https://github.com/Oringes9235/xue-s-Fruit", "502fbfa94034"),
    "ubes-delight": ("Ube's Delight", "https://github.com/ChefMooon/ubes-delight", "f0966f5c3a67"),
    "loquatmadness": ("Loquat Madness", "https://github.com/thecrazyquevi/LoquatMadness-26.1.X", "3cef7271c194"),
    "ornamentalplants": ("Ornamental Plants", "https://github.com/XiaoXiangJinLan/OrnamentalPlants", "ae81013605fd"),
    "muffins-thaidelight": ("Muffin's Thai Delight", "https://github.com/FireMuffin303/Muffins-ThaiDelight", "7db8c51eb3ca"),
    "collectorsreap": ("Collector's Reap", "https://github.com/brnbrd/CollectorsReap", "8efcd0354309"),
    "sushigocrafting": ("Sushi Go Crafting", "https://github.com/Buuz135/SushiGoCrafting", "a18d53cab55f"),
    "customized": ("Customized", "https://github.com/Mangopill/Customized", "55c50a30a772"),
    "simplytea": ("Simply Tea!", "https://github.com/KnightMiner/SimplyTea", "f9a37fecfa4b"),
    "fungidelight": ("Fungi Delight", "https://github.com/MehdiNoui/FungiDelight", "d52ac5d63c04"),
    "minecraft-create-new-foods": ("Create New Foods", "https://github.com/tivie/minecraft-create-new-foods", "4553a1215a45"),
    "chimneysmushrooms": ("Chimney's Mushrooms", "https://github.com/ThomasBestvina/ChimneysMushrooms", "7c88215dcb4e"),
    "hibernal-herbs": ("Hibernal Herbs", "https://github.com/DakotaPride/Hibernal-Herbs", "a04c10764cfd"),
    "firmalife": ("Firmalife", "https://github.com/eerussianguy/firmalife", "7268a8f17cff"),
    "create-garnished": ("Create: Garnished", "https://github.com/DakotaPride/create-garnished", "42e8c06f4e7c"),
}

# Croptopia에서 이름이 다른 작물
CROPTOPIA_NAMES = {"bell_pepper": "bellpepper", "green_onion": "greenonion", "sweet_potato": "sweetpotato", "dragon_fruit": "dragonfruit", "hop": "hops"}

# 파일 이름 규칙이 Croptopia와 다른 작물: 우리 그림 자리 -> 원본
EXACT = {
    # Croptopia의 coffee는 커피잔이라서 원두를 쓴다
    "item/coffee": "croptopia-refabricated/item/coffee_seed",
    "item/rice": "farmersdelight/item/rice_panicle",
    "block/rice_stage0": "farmersdelight/block/rice_stage0",
    "block/rice_stage1": "farmersdelight/block/rice_stage1",
    "block/rice_stage2": "farmersdelight/block/rice_stage2",
    "block/rice_stage3": "farmersdelight/block/rice_panicles_stage3",
    "item/cabbage": "farmersdelight/item/cabbage",
    "item/cabbage_seeds": "farmersdelight/item/cabbage_seeds",
    "item/onion": "farmersdelight/item/onion",
    "item/tomato": "farmersdelight/item/tomato",
    "item/tomato_seeds": "farmersdelight/item/tomato_seeds",
    "block/wild_cabbage": "farmersdelight/block/wild_cabbages",
    "block/wild_onion": "farmersdelight/block/wild_onions",
    "block/wild_tomato": "farmersdelight/block/wild_tomatoes",
    "item/chili_pepper": "expandeddelight/item/chili_pepper",
    "item/chili_pepper_seeds": "expandeddelight/item/chili_pepper_seeds",
    "item/parsley": "ramadandelight/item/parsley",
    "item/parsley_seeds": "ramadandelight/item/parsley_seeds",
    "item/cassava": "simplefarming/item/cassava",
    "item/cotton": "simplefarming/item/cotton",
    "item/cotton_seeds": "simplefarming/item/cotton_seeds",
    "item/rye": "simplefarming/item/rye",
    "item/green_grape": "seed-to-cellar/item/white_grapes",
    "block/wild_green_grape": "seed-to-cellar/block/wild_white_grape",
    "item/cilantro": "seed-to-cellar/item/coriander",
    "item/cilantro_seeds": "seed-to-cellar/item/coriander_seeds",
    "block/wild_cilantro": "seed-to-cellar/block/wild_coriander",
    "item/mint": "seed-to-cellar/item/mint",
    "item/lavender": "seed-to-cellar/item/lavender",
    "item/sugar_beet": "seed-to-cellar/item/sugar_beet",
    "item/sugar_beet_seeds": "seed-to-cellar/item/sugar_beet_seeds",
    "block/wild_sugar_beet": "seed-to-cellar/block/wild_sugar_beet",
    "item/chestnut": "ahandfulofacorns/item/chestnut",
    "item/pine_nut": "ahandfulofacorns/item/pine_nut",
    "item/durian": "xue-s-fruit/item/durian",
    "block/durian_sapling": "xue-s-fruit/block/durian_sapling",
    "item/lychee": "xue-s-fruit/item/lychee",
    "block/lychee_sapling": "xue-s-fruit/block/lychee_sapling",
    "item/lemongrass": "ubes-delight/item/lemongrass",
    "item/lemongrass_seeds": "ubes-delight/item/lemongrass_seeds",
    "block/wild_lemongrass": "ubes-delight/block/wild_lemongrass",
    "item/loquat": "loquatmadness/item/loquat",
    "item/lotus_root": "ornamentalplants/item/lotus_root",
    "item/papaya": "muffins-thaidelight/item/papaya",
    "block/papaya_sapling": "muffins-thaidelight/block/papaya_sapling",
    "item/pomegranate": "collectorsreap/item/pomegranate",
    "item/sesame": "sushigocrafting/item/ingredient/sesame_seed",
    "item/sansho": "customized/item/sichuan_pepper",
    "item/tea_leaf": "simplytea/item/tea_leaf",
    "item/truffle": "fungidelight/item/truffle",
    "item/vanilla_bean": "minecraft-create-new-foods/item/vanilla_bean",
    "item/king_oyster_mushroom": "chimneysmushrooms/item/king_trumpet",
    "item/lions_mane": "chimneysmushrooms/item/lions_mane",
    "item/oregano": "firmalife/item/spice/oregano",
    "item/bok_choy": "create-garnished/item/bok_choy",
    "item/hazelnut": "create-garnished/item/ungarnished/hazelnut",
    "item/pistachio": "create-garnished/item/ungarnished/pistachio",
    "item/macadamia": "create-garnished/item/ungarnished/macadamia",
    # 말린 허브 아이템은 너무 작아서 블록 그림을 쓴다
    "item/rosemary": "hibernal-herbs/block/herb/rosemary",
    "item/thyme": "hibernal-herbs/block/herb/thyme",
    "item/chamomile": "hibernal-herbs/block/herb/chamomile",
}
for i, stage in enumerate((0, 3, 5, 7)):
    EXACT[f"block/cabbage_stage{i}"] = f"farmersdelight/block/cabbages_stage{stage}"
    EXACT[f"block/chili_pepper_stage{i}"] = f"expandeddelight/block/chili_pepper_crop_stage{stage}"
    EXACT[f"block/rye_stage{i}"] = f"simplefarming/block/rye_crop{stage}"
    EXACT[f"block/onion_stage{i}"] = f"farmersdelight/block/onions_stage{i}"
    EXACT[f"block/tomato_stage{i}"] = f"farmersdelight/block/tomatoes_stage{i}"
    EXACT[f"block/parsley_stage{i}"] = f"ramadandelight/block/parsley_stage{i}"
    EXACT[f"block/cassava_stage{i}"] = f"simplefarming/block/cassava_crop{i}"
    EXACT[f"block/cotton_stage{i}"] = f"simplefarming/block/cotton_crop{i}"
    EXACT[f"block/cilantro_stage{i}"] = f"seed-to-cellar/block/coriander_stage{i}"
    EXACT[f"block/mint_stage{i}"] = f"seed-to-cellar/block/mint_stage{i}"
    EXACT[f"block/lavender_stage{i}"] = f"seed-to-cellar/block/lavender_stage{i}"
    EXACT[f"block/sugar_beet_stage{i}"] = f"seed-to-cellar/block/sugar_beet_stage{i}"
    EXACT[f"block/lemongrass_stage{i}"] = f"ubes-delight/block/lemongrass_crop_stage{i}"
    EXACT[f"block/sesame_stage{i}"] = f"sushigocrafting/block/sesame_stage_{i}"
for i, stage in enumerate((0, 2, 3, 5)):
    EXACT[f"block/green_grape_stage{i}"] = f"seed-to-cellar/block/white_grape_stage{stage}"

# 야생 덩굴에는 지지대가 없어야 하므로 지지대를 깔지 않은 그림을 따로 둔다
for crop, theirs in (("grape", "grape"), ("kiwi", "kiwi"), ("hop", "hops")):
    EXACT[f"block/wild_{crop}"] = f"croptopia-refabricated/block/{theirs}_crop_stage3"

# 다 자란 그림 하나를 땅속으로 내려서 어린 단계를 만드는 작물
SUNK = {
    "rosemary": "hibernal-herbs/block/herb/rosemary",
    "tea_leaf": "simplytea/block/tea_sapling",
}

# 나무 열매: 모양을 빌릴 Croptopia 열매, 익은 색, 덜 익은 색
TREE_FRUIT = {
    "apple": ("peach", "#d8262c", "#8fc04a"),
    "jujube": ("date", "#8c3524", "#a9bf55"),
    "chestnut": ("coconut", "#a88a3c", "#8fb04a"),
    "tangerine": ("orange", "#f58a1f", "#8fb43c"),
    "pomegranate": ("peach", "#cf2f42", "#a9b04a"),
    "olive": ("almond", "#5d5a35", "#93ad45"),
    "papaya": ("mango", "#f0a030", "#7fae3f"),
    "lychee": ("cherry", "#d8344a", "#a9c25a"),
    "durian": ("avocado", "#a9982f", "#7f9a35"),
    "loquat": ("apricot", "#f3a52c", "#93b545"),
    "pine_nut": ("avocado", "#8a5a34", "#6f9145"),
    "ginkgo_nut": ("cherry", "#e6b63a", "#a9c25a"),
    "quince": ("pear", "#e9c832", "#9cbc48"),
    "guava": ("pear", "#b9d468", "#7fae45"),
    "mangosteen": ("plum", "#6a2b4a", "#9cb85a"),
    "rambutan": ("coconut", "#cf2f38", "#b0b84a"),
    "jackfruit": ("avocado", "#c0b544", "#86a63f"),
    "hazelnut": ("walnut", "#b07a42", "#93b04f"),
    "pistachio": ("almond", "#d99a8a", "#93b86a"),
    "macadamia": ("walnut", "#8f6a45", "#6f9f42"),
    "green_plum": ("lime", "#b5cf55", "#7fae45"),
    "tamarind": ("banana", "#8f5d36", "#8f9f4c"),
    "cinnamon": ("almond", "#4a3040", "#8fae5a"),
    "bay_leaf": ("cherry", "#3a3048", "#6f9a4a"),
    "sansho": ("cherry", "#b8322c", "#7fae45"),
    "star_anise": ("starfruit", "#8a4f2b", "#93ad4f"),
    "clove": ("cashew", "#b8463a", "#c9d47a"),
}
BLOSSOMS = {
    "peach": "#f7a8c4", "apricot": "#fbd3df", "cherry": "#fbc4d8", "plum": "#ffffff", "green_plum": "#fde9f0", "apple": "#fde1ea", "quince": "#f9c3cf",
    "pomegranate": "#f0522e", "avocado": "#dfe89a", "mango": "#f6d9a0", "banana": "#a8506a", "chestnut": "#f3ecc0", "walnut": "#c9d47a", "pecan": "#c9d47a",
    "hazelnut": "#e6cf7a", "pistachio": "#c98a6a", "olive": "#f7f4d8", "almond": "#fbdce6", "jujube": "#e6ea8a", "persimmon": "#f6efc0", "starfruit": "#d98ac0", "tamarind": "#f4dc92",
    "clove": "#f4a0a0", "star_anise": "#f3b0b4", "sansho": "#e6e07a", "ginkgo_nut": "#d3dc8a", "pine_nut": "#e0a65a", "date": "#f3e6b0", "coconut": "#f3e6b0",
}


STEM = (92, 74, 40, 255)


def source_of(path):
    """우리 그림 자리(item/pear, block/pear_ripe 등)에 쓸 원본 경로. 없으면 None."""
    if path in EXACT:
        return EXACT[path]
    kind, name = path.split("/")
    for crop, theirs in CROPTOPIA_NAMES.items():
        if name == crop or name.startswith(crop + "_"):
            name = theirs + name[len(crop):]
            break
    if kind == "item":
        # 묘목 아이템은 바닐라처럼 블록 그림을 그대로 쓴다
        found = [f"item/{name[:-1]}" if name.endswith("_seeds") else f"item/{name}", f"block/{name}"]
    else:
        found = [f"block/{name.replace('_stage', '_crop_stage')}"]
    for candidate in found:
        if (ART / "croptopia-refabricated" / f"{candidate}.png").exists():
            return f"croptopia-refabricated/{candidate}"
    return None


def load(source):
    return Image.open(ART / f"{source}.png").convert("RGBA")


def recolor(image, color, mask=None):
    """밝고 어두운 모양은 그대로 두고 색만 바꾼다. mask가 있으면 그 자리만 바꾼다."""
    pixels = np.array(image)
    chosen = pixels[..., 3] > 0 if mask is None else mask
    light = pixels[..., :3] @ np.array([0.3, 0.59, 0.11])
    low, high = light[chosen].min(), light[chosen].max()
    steps = np.array(ramp(color, 6, 0.9))
    index = ((light - low) / max(high - low, 1) * 5).round().clip(0, 5).astype(int)
    pixels[chosen, :3] = steps[index[chosen]]
    return Image.fromarray(pixels)


def hang(image, drop):
    """흩어져 있는 열매나 꽃을 맨 위에서 꼭지로 매단다. drop은 원래 높이에서 얼마나 내려올지의 비율."""
    pixels, hung = np.array(image), np.zeros_like(np.array(image))
    left = pixels[..., 3] > 0
    while left.any():
        # 대각선까지 맞닿은 점을 한 송이로 본다
        bunch = np.zeros_like(left)
        bunch[tuple(np.argwhere(left)[0])] = True
        while True:
            grown = np.pad(bunch, 1)
            grown = sum(np.roll(grown, (dy, dx), (0, 1)) for dy in (-1, 0, 1) for dx in (-1, 0, 1))[1:-1, 1:-1].astype(bool) & left
            if (grown == bunch).all():
                break
            bunch = grown
        left &= ~bunch
        rows, columns = np.nonzero(bunch)
        top = max(1, round(rows.min() * drop))
        stem = round(columns[rows == rows.min()].mean())
        hung[:top, stem] = STEM
        hung[rows - rows.min() + top, columns] = pixels[rows, columns]
    return Image.fromarray(hung)


def sapling(color):
    """Croptopia 묘목들은 열매 색만 다르다. 두 묘목에서 서로 다른 점이 열매다."""
    base, other = (load(f"croptopia-refabricated/block/{name}_sapling") for name in ("peach", "pear"))
    return recolor(base, color, (np.array(base) != np.array(other)).any(axis=2))


def sink(image, rows):
    out = Image.new("RGBA", image.size)
    out.paste(image, (0, rows))
    return out


def find(path, crop, color):
    """그림과, 빌려 왔다면 그 원본을 돌려준다. crop은 작물 id, color는 작물의 대표색."""
    source = source_of(path)
    if source:
        return load(source), source
    part = path.split("/")[1][len(crop) + 1:]
    if crop == "jalapeno" and part != "seeds":
        # 할라피뇨는 고추의 붉은 열매만 풀빛으로 바꾼다
        source = EXACT[path.replace("jalapeno", "chili_pepper")]
        image = load(source)
        pixels = np.array(image).astype(int)
        red = (pixels[..., 3] > 0) & (pixels[..., 0] > pixels[..., 1] * 1.4)
        return (recolor(image, "#4f9a2f" if part == "" else "#a5d03a", red) if red.any() else image), source
    if part.startswith("stage"):
        stage = int(part[-1])
        if crop in SUNK:
            return sink(load(SUNK[crop]), (11, 7, 3, 0)[stage]), SUNK[crop]
        return drawings.plant(crop, stage), None
    if part == "seeds":
        source = "croptopia-refabricated/item/strawberry_seed"
        return recolor(load(source), color), source
    if part == "sapling":
        return sapling(TREE_FRUIT[crop][1]), "croptopia-refabricated/block/peach_sapling"
    if part in ("ripe", "unripe"):
        theirs, ripe, unripe = TREE_FRUIT[crop]
        source = f"croptopia-refabricated/block/{theirs}_ripe"
        return recolor(load(source), ripe if part == "ripe" else unripe), source
    if part == "flower":
        return drawings.blossoms(BLOSSOMS.get(crop, "#ffffff")), None
    if part == "spawn":
        return drawings.spawn(color), None
    return drawings.item(crop), None


def credits(used):
    """모드 파일에 함께 넣을 출처와 라이선스 글. used는 {우리 그림 자리: 원본}."""
    parts = ["Some textures in this mod come from other Minecraft mods under the MIT License. Some were recolored or shifted.\n"]
    for folder, (title, url, commit) in SOURCES.items():
        files = sorted(path for path, source in used.items() if source.startswith(folder + "/"))
        if files:
            parts.append(f"{'=' * 72}\n{title}\n{url} (commit {commit})\n\nTextures: {', '.join(files)}\n\n{(ART / folder / 'LICENSE').read_text(encoding='utf-8').strip()}\n")
    return "\n".join(parts)
