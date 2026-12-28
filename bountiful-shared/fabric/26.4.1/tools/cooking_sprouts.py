"""시루에서 기르는 콩나물, 숙주, 엿기름, 무순, 메밀싹의 그림, 모델, 데이터. cooking.py가 부른다."""
from PIL import Image, ImageColor

from drawings import STYLE, shifted
from generate import CORE, farmer_buys, item, state, table
from pixel import Canvas

GRAINS, VEGETABLES = "bountiful_grains", "bountiful_vegetables"
# 이름: (아이템 이름, 영어 이름, 시루에 든 씨앗의 이름, 넣는 아이템, 하나에서 나오는 수, 그 작물을 거래하는 농부의 기후와 레벨)
SPROUTS = {
    "콩나물": ("soybean_sprouts", "Soybean Sprouts", "soybean", f"{GRAINS}:soybean", (4, 6), "temperate/2"),
    "숙주": ("mung_bean_sprouts", "Mung Bean Sprouts", "mung_bean", f"{GRAINS}:mung_bean", (4, 6), "hot/3"),
    "엿기름": ("barley_malt", "Barley Malt", "barley", f"{GRAINS}:barley", (2, 3), "cold/1"),
    "무순": ("daikon_sprouts", "Radish Sprouts", "daikon", f"{VEGETABLES}:daikon_seeds", (4, 6), "cold/2"),
    "메밀싹": ("buckwheat_sprouts", "Buckwheat Sprouts", "buckwheat", f"{GRAINS}:buckwheat", (4, 6), "cold/3"),
}
# 농부가 에메랄드 1개에 사 가는 수. 씨앗 하나에서 여러 개가 나오므로 씨앗보다 많이 받는다
SOLD_COUNT = 40


def with_mods(*mods):
    """이 모드 가운데 하나라도 있을 때만 읽는다. 씨앗이 다른 모드의 작물이라, 그 모드가 없으면 쓸 데가 없다."""
    return {"fabric:load_conditions": [{"condition": "fabric:any_mods_loaded", "values": list(mods)}]}


def source(name):
    """그 씨앗을 주는 모드."""
    return SPROUTS[name][3].split(":")[0]


def add(module):
    pot = f"{module.id}:sprout_pot"
    module.name("block", "sprout_pot", "Sprout Pot", "시루")
    module.en[f"tooltip.{module.id}.sprout_pot"] = "Put in soybeans, mung beans, barley, daikon seeds, or buckwheat, then add water. Sprouts grow in the dark"
    module.ko[f"tooltip.{module.id}.sprout_pot"] = "콩, 녹두, 보리, 무 씨앗, 메밀을 넣고 물을 주면 어두운 곳에서 싹이 자란다"
    for part, image in pot_images().items():
        module.texture(f"block/sprout_pot_{part}", image)
    module.asset("models/block/sprout_pot", {
        "parent": "minecraft:block/block",
        "textures": {part: f"{module.id}:block/sprout_pot_{part}" for part in ("side", "rim", "inside")} | {"particle": f"{module.id}:block/sprout_pot_side"},
        "elements": pot_shape(),
    })
    module.asset("items/sprout_pot", {"model": {"type": "minecraft:model", "model": f"{module.id}:block/sprout_pot"}})
    module.data("recipe/sprout_pot", {
        **with_mods(GRAINS, VEGETABLES), "type": "minecraft:crafting_shaped", "pattern": ["B B", "BBB"], "key": {"B": "minecraft:brick"}, "result": {"id": pot},
    })
    module.data("advancement/recipes/misc/sprout_pot", {
        **with_mods(GRAINS, VEGETABLES),
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "minecraft:brick"}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": pot}},
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [pot]},
    })
    module.tag("minecraft:block/mineable/pickaxe", pot)

    variants = {f"seed=none,growth={growth}": {"model": f"{module.id}:block/sprout_pot"} for growth in range(4)}
    drops, harvest = [item(pot)], []
    for name, (sprouts, english, seed, planted, count, farmer) in SPROUTS.items():
        sprouts_id, seed_tag = f"{module.id}:{sprouts}", f"sprout_pot/{seed}"
        module.name("item", sprouts, english, name)
        module.item_model(sprouts, sprouts_image(seed))
        if seed != "barley":
            module.tag("c:item/foods/vegetable", sprouts_id)
        module.texture(f"block/sprout_pot_{seed}", seeds_in_pot(seed))
        module.texture(f"block/{sprouts}", sprouts_in_pot(seed))
        for growth in range(4):
            model = f"sprout_pot_{seed}_{growth}"
            module.asset(f"models/block/{model}", {
                "parent": f"{module.id}:block/sprout_pot",
                "textures": {"seeds": f"{module.id}:block/sprout_pot_{seed}", "sprouts": f"{module.id}:block/{sprouts}"},
                "elements": pot_shape(growth, TALL.get(seed, TALL[None])),
            })
            variants[f"seed={seed},growth={growth}"] = {"model": f"{module.id}:block/{model}"}
        module.data(f"tags/item/{seed_tag}", {"values": [{"id": planted, "required": False}]})
        # 다 자라기 전에 부수면 넣은 씨앗이 그대로 나온다. 작물 모드가 없어도 읽을 수 있게 태그로 적는다
        drops.append({"rolls": 1, "entries": [{
            "type": "minecraft:tag", "items": f"#{module.id}:{seed_tag}", "expand": True, "condition": state(pot, seed=seed, growth={"max": "2"}),
        }]})
        drops.append(item(sprouts_id, *count, state(pot, seed=seed, growth="3")))
        harvest.append(item(sprouts_id, *count, state(pot, seed=seed)))
        # 공통 모드의 농부 거래에 더한다. 공통 모드가 없으면 쓰이지 않는다
        module.data(f"villager_trade/farmer/{sprouts}_emerald", {**with_mods(source(name)), **farmer_buys(sprouts_id, SOLD_COUNT)})
        module.data(f"tags/villager_trade/farmer/{farmer}", {"values": [{"id": f"{module.id}:farmer/{sprouts}_emerald", "required": False}]}, CORE)
    module.asset("blockstates/sprout_pot", {"variants": variants})
    module.data("loot_table/blocks/sprout_pot", table("block", *drops))
    module.data("loot_table/harvest/sprout_pot", table("block_interact", *harvest))


# 자랄수록 싹이 시루 위로 올라오는 높이. 엿기름은 싹이 짧다
TALL = {None: (2, 5, 8.5), "barley": (1.5, 3, 5)}


def pot_shape(growth=None, heights=TALL[None]):
    """시루의 상자들. growth가 있으면 씨앗을 깔고, 자란 만큼 싹을 올린다."""
    box = lambda low, high, side="#side", up="#rim": {"from": low, "to": high, "faces": {face: {"texture": up if face == "up" else side} for face in ("down", "up", "north", "south", "west", "east")}}
    boxes = [box([3, 0, 3], [13, 1, 13], up="#inside")]
    for low, high, inner in (([2, 1, 2], [14, 10, 3], "south"), ([2, 1, 13], [14, 10, 14], "north"), ([2, 1, 3], [3, 10, 13], "east"), ([13, 1, 3], [14, 10, 13], "west")):
        wall = box(low, high)
        wall["faces"][inner] = {"texture": "#inside"}
        boxes.append(wall)
    if growth is not None:
        boxes.append({"from": [3, 1, 3], "to": [13, 7, 13], "faces": {"up": {"texture": "#seeds"}}})
    if growth:
        tall = heights[growth - 1]
        for at in (4.5, 6.8, 9.2, 11.5):
            for low, high, faces in (([3, 7, at], [13, 7 + tall, at], ("north", "south")), ([at, 7, 3], [at, 7 + tall, 13], ("west", "east"))):
                boxes.append({"from": low, "to": high, "shade": False, "faces": {face: {"uv": [3, 0, 13, tall], "texture": "#sprouts"} for face in faces}})
    return boxes


def pot_images():
    """질그릇 시루의 옆면, 테두리, 안쪽."""
    side = Canvas(STYLE)
    side.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], "#96603e", edge=False, tilt=(-0.035, -0.01), base=0.5)
    # 상자는 높이 1~10이라 그림의 6~15줄이 보인다
    side.line([(-1, 6.5), (17, 6.5)], 1, "#b98055", base=0.7)
    side.line([(-1, 7.5), (17, 7.5)], 1, "#6d4129", base=0.4)
    side.line([(-1, 11.5), (17, 11.5)], 1, "#7a4a30", base=0.45)
    for x in (3.5, 6.5, 9.5, 12.5):
        side.dot(x, 13.5, "#4a2a1a", 0.35)
    rim = Canvas(STYLE)
    rim.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], "#b98055", edge=False, tilt=(0, 0), base=0.6)
    inside = Canvas(STYLE)
    inside.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], "#5a3826", edge=False, tilt=(0, 0.02), base=0.45)
    return {"side": side.image(), "rim": rim.image(), "inside": inside.image()}


# 씨앗마다 색과 크기
SEEDS = {"soybean": ("#e2c35c", 1.5), "mung_bean": ("#7fae35", 1.1), "barley": ("#cfa24a", 1.4), "daikon": ("#a9573a", 1.2), "buckwheat": ("#5c4438", 1.3)}
# 시루에서 올라온 싹의 줄기 색, 머리나 잎의 색, 줄기 사이
IN_POT = {
    "soybean": ("#f4f0dc", "#f2cf3a", 3),
    "mung_bean": ("#f4f0dc", "#b9cf6a", 2),
    "barley": ("#dfe8a8", "#8fbe46", 2),
    "daikon": ("#eef3d8", "#3f9438", 3),
    "buckwheat": ("#d9667c", "#a9d24e", 3),
}


def seeds_in_pot(seed):
    """시루에 깔린 젖은 씨앗의 윗면."""
    c = Canvas(STYLE)
    color, size = SEEDS[seed]
    c.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], shifted(color, -2), edge=False, tilt=(0, 0), base=0.35)
    step = size * 2
    for row in range(int(17 / step) + 1):
        for column in range(int(17 / step) + 1):
            c.ball(column * step + (row % 2) * size, row * step + 0.6, size, size * (0.7 if seed == "barley" else 1), color)
    return c.image()


def sprouts_in_pot(seed):
    """시루에서 빽빽하게 올라온 싹의 옆모습. 맨 위가 머리나 잎이다."""
    stem, color, apart = IN_POT[seed]
    # 어린 싹은 그림의 맨 윗부분만 보이므로 머리나 잎이 첫 줄에 닿게 한다
    highest = {"mung_bean": 0, "soybean": 1, "barley": 1}.get(seed, 2)
    cells = {}
    for i, x in enumerate(range(1, 16, apart)):
        top = highest + (0, 2, 0, 3, 1)[i % 5]
        for y in range(top, 16):
            cells[x, y] = shifted(stem, -2 if i % 2 else 0)
        side = -1 if i % 2 else 1
        # 콩은 머리가 옆으로 고개를 숙이고, 떡잎은 두 장이 위로 벌어진다
        head = {
            "soybean": [(side, 0, 0), (side, 1, -3), (0, -1, 1)], "mung_bean": [(side, 0, 0)], "barley": [(0, -1, 0)],
        }.get(seed, [(-1, -2, 1), (-1, -1, 0), (0, -1, -2), (1, -2, 1), (1, -1, 0)])
        for dx, dy, light in head:
            cells[x + dx, top + dy] = shifted(color, light)
    return image(cells)


def image(cells):
    picture = Image.new("RGBA", (16, 16))
    for (x, y), color in cells.items():
        if 0 <= x < 16 and 0 <= y < 16:
            picture.putpixel((x, y), ImageColor.getrgb(color) + (255,))
    return picture


# 글자 하나가 한 칸이다. 줄기 위에 동그란 머리를 얹으면 버섯처럼 보이므로, 콩은 머리를 고리처럼 숙이고 떡잎은 두 갈래로 벌린다
PALETTE = {
    "W": "#fffdf0", "w": "#e6dfc2", "v": "#b3a77e",
    "Y": "#ffe05a", "y": "#eab32c", "o": "#9a6a14",
    "L": "#d6e884", "l": "#a3bd4a", "k": "#66792a",
    "G": "#62bb46", "g": "#378a35", "d": "#1c5426",
    "P": "#f7a3b0", "p": "#d9667c", "q": "#8e3850",
    "A": "#f0c468", "B": "#cf9436", "C": "#8a5a1c",
}
ICONS = {
    # 굵은 줄기 두 가닥이 나란히 누웠다. 끝에는 두 쪽으로 벌어진 커다란 노란 콩
    "soybean": """
......oo........
.....oYYo.......
...oooYYyo......
..oYYYoYyo......
..oYYYYoyvv.....
...oyyyoWWWv....
.oo.ooovwWWWv...
oYYo....vwWWWv..
oYYyoo...vwWWWv.
.ooYYYo...vwWWv.
.oYoYYYo...vwWWv
.oYYoyyvvv..vwWv
..oyyoWWWWvv.vWv
...oo.vwWWWWvvwv
.......vvwwWWWvv
.........vvvvwwv
""",
    # 가늘고 하얀 줄기 세 가닥이 서로 떨어져 나란히 누웠다. 끝을 모으면 손가락처럼 보인다
    "mung_bean": """
........kk......
.......kLLk.....
.......kLlWv....
..kk....kvWWv...
.kLLk.....vWWv..
.kLlWv.....vWWv.
..kvWWv.....vWwv
....vWWv.....vwv
kk...vWWv....vwv
LLk...vWWv..vwv.
LlWv...vWwv..v..
kvWWv...vwwv....
..vWWv...vwwv...
...vWWwv..vwv...
....vvwwv..v....
......vvwv......
""",
    # 껍질째 말린 보리알 더미에 짧은 싹
    "barley": """
................
......ll........
.......lCC......
......CABBC.....
.....CAABBC.....
...llCABBC......
....lCCBCCll....
...CABCCABBC....
..CAABBCAABBC...
..CABBCCABBCll..
.llCCCllCCCCl...
..lCABClCABCCAC.
..CAABBCAABBCABC
..CABBCCABBCABBC
...CCC..CCC.CCC.
................
""",
    # 하얀 줄기 묶음 위로 진한 초록 떡잎이 두 갈래씩
    "daikon": """
................
.ddd.ddd.ddd.dd.
dGGgdGGgdGGgdGGd
dGgggGggdGggdggd
.dggGgddGggGggd.
..dgd.dggdgggd..
...vWv.dgd.dv...
...vWwvvWvvWv...
....vWwvWwWwv...
....vWwvWwWwv...
....pppppppppq..
.....vWwWwWwq...
.....vWwWwWwv...
....vWwvWwvWwv..
....vWv.vWv.vWv.
.....v...v...v..
""",
    # 가느다란 붉은 줄기마다 나비 날개 같은 연두 떡잎 두 장
    "buckwheat": """
.....kk...kk....
....kLLk.kLLk...
....kLllklLLk...
.....kklplkk....
.kk.kk.kpk.kk.kk
kLLkLLk.p.kLLkLL
kLllllk.p.kLllll
.kkpkk..p..kkpkk
...p....p....p..
...pq...pq...p..
....p...pq..pq..
....pq..pq..p...
.....p..pq.pq...
.....pq.p..p....
......q.p.q.....
........q.......
""",
}


def sprouts_image(seed):
    rows = ICONS[seed].split()
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), (seed, [len(row) for row in rows])
    return image({(x, y): PALETTE[code] for y, row in enumerate(rows) for x, code in enumerate(row) if code != "."})
