"""그림, 모델, 언어, 조합법 파일을 만든다. 블록 모양은 designs.py에 있다. 실행: python tools/resources.py"""
import json
from itertools import permutations
from pathlib import Path

from PIL import Image, ImageDraw

from designs import DESIGNS

ID = "grindset_villager"
# 있으면 제작에 동전을 쓰는 모드
COIN_MOD = "currency_reform"
RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets" / ID
DATA = RES / "data" / ID


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8", newline="\n")


def save(name, image):
    path = ASSETS / "textures/item" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    write(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:item/{name}"}})
    write(ASSETS / "models/item" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{name}"}})


def card():
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.rectangle((2, 3, 13, 12), fill="#efe6cc", outline="#8a7a55")
    draw.rectangle((4, 5, 6, 8), fill="#b98a6a", outline="#6b4a33")
    for y in (5, 7, 9):
        draw.line((8, y, 11, y), fill="#8a7a55")
    draw.ellipse((4, 9, 6, 11), fill="#b4bec8", outline="#5d6670")
    save("registration_card", image)


# 직업마다 이름(한국어, 영어)과 작업 블록. 다른 모드의 작업 블록은 이름공간까지 적는다
JOBS = {
    "armorer": ("갑옷 제조인", "Armorer", "blast_furnace"),
    "butcher": ("도살업자", "Butcher", "smoker"),
    "cartographer": ("지도 제작자", "Cartographer", "cartography_table"),
    "cleric": ("성직자", "Cleric", "brewing_stand"),
    "farmer": ("농부", "Farmer", "composter"),
    "fisherman": ("어부", "Fisherman", "barrel"),
    "fletcher": ("화살 제조인", "Fletcher", "fletching_table"),
    "leatherworker": ("가죽 세공인", "Leatherworker", "cauldron"),
    "librarian": ("사서", "Librarian", "lectern"),
    "mason": ("석공", "Mason", "stonecutter"),
    "shepherd": ("양치기", "Shepherd", "loom"),
    "toolsmith": ("도구 대장장이", "Toolsmith", "smithing_table"),
    "weaponsmith": ("무기 대장장이", "Weaponsmith", "grindstone"),
    "cook": ("요리사", "Cook", "thousand_dishes:oven"),
}


# 주민을 등록해 일을 맡기는 블록: 이름(한국어, 영어), 조합법을 알려 줄 재료, 조합법
STATIONS = {
    "guard_post": ("경계소", "Guard Post", "#minecraft:beds", {
        "B": "#minecraft:beds", "J": f"#{ID}:villager_job_sites", "O": "#minecraft:boats", "X": "minecraft:chest", "C": "GOLD"}, ["OXC", "JJJ", "BBB"]),
    "granary": ("식량창고", "Granary", "minecraft:composter", {
        "O": "minecraft:composter", "D": "minecraft:dirt", "W": "minecraft:water_bucket", "X": "minecraft:chest", "C": "GOLD"}, [" C ", "XOW", "DDD"]),
    "family_home": ("보금자리", "Family Home", "#minecraft:beds", {
        "R": "minecraft:bread", "B": "#minecraft:beds", "C": "GOLD"}, ["RRR", "RCR", "BBB"]),
    "shelter": ("쉼터", "Shelter", "#minecraft:beds", {
        "B": "#minecraft:beds", "S": "SILVER"}, ["BBB", "BSB", "BBB"]),
}

# 태그가 없는 요리 모드의 빵. 요리 모드가 없으면 건너뛴다
COOKING_BREADS = (
    "red_bean_bun rye_bread flaxseed_bread corn_bread garlic_bread focaccia croissant cinnamon_roll banana_bread naan cheese_bread bagel brioche pretzel "
    "walnut_bread melon_bread red_bean_bread cream_bread soboro_bread seaweed_soda_bread salt_bread sausage_bread").split()


def tags():
    def optional(name):
        return {"id": name, "required": False}
    for name, values in {
        "villager_job_sites": ["#c:villager_job_sites"] + [optional(work) for _, _, work in JOBS.values() if ":" in work],
        "family_home_bread": ["#c:foods/bread"] + [optional(f"thousand_dishes:{bread}") for bread in COOKING_BREADS],
        "family_home_vegetables": ["#c:foods/vegetable"],
    }.items():
        write(DATA / "tags/item" / f"{name}.json", {"values": values})


FACINGS = (("east", 90), ("north", 0), ("south", 180), ("west", 270))


def design(name):
    """designs.py의 모양을 모델과 그림으로 적는다."""
    model, image = DESIGNS[name]().build(ID)
    write(ASSETS / "models/block" / f"{name}.json", model)
    path = ASSETS / "textures/block" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def facing_block(name):
    design(name)
    write(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:block/{name}"}})
    write(ASSETS / "blockstates" / f"{name}.json", {"variants": {
        f"facing={facing}": {"model": f"{ID}:block/{name}", **({"y": turn} if turn else {})} for facing, turn in FACINGS}})
    drops_itself(name)


def drops_itself(name):
    write(DATA / "loot_table/blocks" / f"{name}.json", {
        "type": "minecraft:block",
        "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"{ID}:{name}"}], "rolls": 1}],
        "random_sequence": f"{ID}:blocks/{name}",
    })


def registry_blocks():
    for job, (_, _, work_block) in JOBS.items():
        name = f"{job}_registry"
        facing_block(name)
        mod, _, _ = work_block.rpartition(":")
        work_block = work_block if mod else f"minecraft:{work_block}"
        recipe(name, work_block, {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "group": "villager_registry",
            "key": {"W": work_block, "C": "GOLD", "P": "#minecraft:planks", "B": "minecraft:book"},
            "pattern": [" C ", "WBW", "PPP"],
            "result": {"id": f"{ID}:{name}"},
        }, mod)
    write(RES / "data/minecraft/tags/block/mineable/axe.json", {"values": [f"{ID}:{job}_registry" for job in JOBS] + [f"{ID}:auto_trader"] + [f"{ID}:{name}" for name in STATIONS]})


def auto_trader():
    for state in ("off", "on"):
        design(f"auto_trader_{state}")
    write(ASSETS / "items/auto_trader.json", {"model": {"type": "minecraft:model", "model": f"{ID}:block/auto_trader_off"}})
    write(ASSETS / "blockstates/auto_trader.json", {"variants": {
        f"facing={facing},trading={str(on).lower()}": {"model": f"{ID}:block/auto_trader_{'on' if on else 'off'}", **({"y": turn} if turn else {})}
        for facing, turn in FACINGS for on in (False, True)}})
    drops_itself("auto_trader")
    recipe("auto_trader", "minecraft:hopper", {
        "type": "minecraft:crafting_shaped",
        "category": "redstone",
        "key": {"C": "GOLD", "E": "minecraft:emerald", "H": "minecraft:hopper", "X": "minecraft:chest"},
        "pattern": ["C C", "HEH", "CXC"],
        "result": {"id": f"{ID}:auto_trader"},
    })


# 놓는 순서가 상관없는 줄. 나머지 줄은 자리가 정해져 있다
ANY_ORDER = {"guard_post": 0, "granary": 1}


def stations():
    for name, (_, _, unlock, key, pattern) in STATIONS.items():
        facing_block(name)
        recipe(name, unlock, {
            "type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": pattern, "result": {"id": f"{ID}:{name}"}},
            any_order=ANY_ORDER.get(name))


# 비싼 재료와 싼 재료. 동전 모드가 없으면 값이 비슷한 에메랄드를 쓴다
PRICES = {"GOLD": ("minecraft:emerald_block", f"{COIN_MOD}:gold_coin"), "SILVER": ("minecraft:emerald", f"{COIN_MOD}:silver_coin")}


def priced(data, coins):
    if isinstance(data, dict):
        return {key: priced(value, coins) for key, value in data.items()}
    if isinstance(data, list):
        return [priced(value, coins) for value in data]
    return PRICES[data][coins] if data in PRICES else data


def orders(data, row):
    """row번째 줄의 순서만 바꾼 조합법들. 좌우를 뒤집은 것은 게임이 알아서 맞춰 보므로 뺀다."""
    found = []
    for order in map("".join, permutations(data["pattern"][row])):
        if order not in found and order[::-1] not in found:
            found.append(order)
    return [data | {"pattern": [*data["pattern"][:row], order, *data["pattern"][row + 1:]]} for order in found]


def recipe(name, unlock, data, mod=None, any_order=None):
    """에메랄드 조합법과 동전 조합법을 만들고, 동전 모드가 있는지에 따라 하나만 읽게 한다.
    mod를 적으면 그 모드도 있어야 읽는다. 없는 아이템이 든 조합법은 오류가 된다.
    any_order에 줄 번호를 적으면 그 줄은 어떤 순서로 놓아도 된다. 조합법 책에는 한 칸으로 묶여 나온다."""
    variants = [data] if any_order is None else [variant | {"group": name} for variant in orders(data, any_order)]
    loaded = {"condition": "fabric:all_mods_loaded", "values": [COIN_MOD]}
    for coins, file in enumerate((name, f"{name}_with_coins")):
        conditions = [loaded if coins else {"condition": "fabric:not", "value": loaded}]
        if mod:
            conditions.append({"condition": "fabric:all_mods_loaded", "values": [mod]})
        condition = {"fabric:load_conditions": conditions}
        files = [file if i == 0 else f"{file}_{i + 1}" for i in range(len(variants))]
        for i, variant in enumerate(variants):
            quiet = {"show_notification": False} if i else {}
            write(DATA / "recipe" / f"{files[i]}.json", condition | priced(variant, coins) | quiet)
        write(DATA / "advancement/recipes/misc" / f"{file}.json", condition | {
            "parent": "minecraft:recipes/root",
            "criteria": {
                "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlock}]}},
                "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": f"{ID}:{file}"}},
            },
            "requirements": [["has_the_recipe", "has_ingredient"]],
            "rewards": {"recipes": [f"{ID}:{each}" for each in files]},
        })


card()
registry_blocks()
auto_trader()
stations()
tags()
recipe("registration_card", "minecraft:paper", {
    "type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:paper", "SILVER"], "result": {"id": f"{ID}:registration_card"}})

TEXTS = {
    "key.%s.trade_all": ("등록소에서 고른 거래 끝까지 하기", "Trade Until Done at a Registry"),
    "gui.%s.shortcuts": ("Shift+클릭: 끝까지 거래, Ctrl+클릭: 한 번 거래", "Shift-click: trade until done, Ctrl-click: trade once"),
    "item.%s.registration_card": ("등록증", "Registration Card"),
    "tooltip.%s.card.empty": ("등록소나 경계소, 식량창고, 보금자리, 쉼터를 우클릭하면 연결됩니다", "Use on a registry or a villager station to link"),
    "tooltip.%s.card.linked": ("연결된 곳: %s, %s, %s", "Linked to: %s, %s, %s"),
    "tooltip.%s.card.use": ("주민을 우클릭하면 등록하거나 풉니다", "Use on a villager to register or remove"),
    "message.%s.card.linked": ("등록증을 %s에 연결했습니다", "Card linked to %s"),
    "message.%s.card.not_linked": ("먼저 등록증으로 등록할 블록을 우클릭하세요", "Use the card on a registry or station first"),
    "message.%s.card.registry_missing": ("연결한 블록이 없습니다", "The linked block is gone"),
    "message.%s.card.too_far": ("주민이 연결한 블록에서 16칸 안에 있어야 합니다", "The villager must be within 16 blocks of the linked block"),
    "message.%s.card.wrong_job": ("직업이나 나이가 맞지 않아 등록할 수 없습니다", "This villager has the wrong job or age"),
    "message.%s.card.full": ("더 등록할 수 없습니다", "No more villagers can be registered here"),
    "message.%s.card.added": ("%s 등록 (%s/%s)", "Registered %s (%s/%s)"),
    "message.%s.card.removed": ("%s 등록 해제 (%s/%s)", "Removed %s (%s/%s)"),
    "gui.%s.registry.view_merged": ("합쳐 보기", "Merged"),
    "gui.%s.registry.view_villagers": ("주민별 보기", "By villager"),
    "gui.%s.registry.filter.all": ("전체", "All"),
    "gui.%s.registry.filter.buy": ("사기", "Buy"),
    "gui.%s.registry.filter.sell": ("팔기", "Sell"),
    "gui.%s.registry.once": ("한 번", "Once"),
    "gui.%s.registry.many": ("끝까지", "All"),
    "gui.%s.registry.search": ("검색", "Search"),
    "gui.%s.registry.stock": ("재고 %s", "Stock %s"),
    "gui.%s.registry.sold_out": ("품절", "Sold out"),
    "gui.%s.registry.sellers": ("주민 %s명의 재고를 합쳤습니다. 싼 주민부터 거래합니다.", "Stock of %s villagers. The cheapest trades first."),
    "gui.%s.registry.seller": ("%s. %s", "%s. %s"),
    "gui.%s.registry.remove": ("클릭하면 등록을 풉니다", "Click to remove from the registry"),
    "gui.%s.registry.empty": ("등록증으로 주민을 우클릭해 등록하세요", "Use a registration card on villagers"),
    "gui.%s.registry.members": ("%s/%s명", "%s/%s"),
    "gui.%s.registry.state.far": ("범위 밖", "Too far"),
    "gui.%s.registry.state.busy": ("거래 중", "Trading"),
    "gui.%s.registry.state.absent": ("멀리 있음", "Not loaded"),
    "gui.%s.station.title": ("%s %s/%s · %s", "%s %s/%s · %s"),
    "gui.%s.station.members": ("%s: 쉬는 주민 %s/%s명", "%s: %s/%s resting villagers"),
    "gui.%s.station.working": ("일하는 중", "Working"),
    "gui.%s.station.needs_villagers": ("주민이 모자람", "Needs villagers"),
    "gui.%s.station.waiting": ("주민을 기다리는 중", "Waiting for villagers"),
    "gui.%s.station.full": ("가득 참", "Full"),
    "gui.%s.station.needs_composter": ("퇴비통이 없음", "No composter"),
    "gui.%s.station.needs_food": ("음식이 모자람", "Needs food"),
    "gui.%s.station.needs_bed": ("빈 침대가 없음", "No free bed"),
    "gui.%s.station.summoning": ("골렘을 부르는 중", "Summoning a golem"),
    "gui.%s.station.guarded": ("골렘이 지키는 중", "Guarded by a golem"),
    "gui.%s.station.no_room": ("위에 자리가 없음", "No room above"),
    "gui.%s.station.not_ready": ("부모가 쉬는 중", "Parents resting"),
    "block.%s.auto_trader": ("자동 거래기", "Auto Trader"),
    "gui.%s.auto.status.trading": ("거래하는 중", "Trading"),
    "gui.%s.auto.status.powered": ("레드스톤 신호로 멈춤", "Stopped by redstone"),
    "gui.%s.auto.status.no_material": ("재료가 모자람", "Not enough materials"),
    "gui.%s.auto.status.no_money": ("돈이 모자람", "Not enough money"),
    "gui.%s.auto.status.sold_out": ("품절, 재입고를 기다리는 중", "Sold out, waiting for restock"),
    "gui.%s.auto.status.no_room": ("결과를 넣을 자리가 없음", "No room for the result"),
    "gui.%s.auto.status.not_ready": ("거래할 주민이 없음", "No villager to trade with"),
    "gui.%s.auto.choose": ("위에서 되풀이할 거래를 고르세요", "Choose a trade above to repeat"),
    "gui.%s.auto.select_hint": ("클릭하면 이 거래를 되풀이합니다", "Click to repeat this trade"),
    "gui.%s.auto.no_registry": ("주민 등록소 옆에 붙여 놓으세요", "Place this next to a villager registry"),
    "gui.%s.auto.no_villagers": ("등록소에 주민이 없습니다", "The registry has no villagers"),
    "gui.%s.auto.xp": ("XP %s", "XP %s"),
    "gui.%s.auto.withdraw.tooltip": ("%s 1개를 꺼냅니다. Shift+클릭하면 64개까지 꺼냅니다.", "Take 1 %s. Shift-click to take up to 64."),
    "gui.%s.auto.withdraw_all": ("모두 꺼내기", "Take all"),
    "gui.%s.auto.withdraw_all.tooltip": ("돈을 모두 꺼냅니다. 모인 경험치도 함께 받습니다.", "Take all money, along with the stored experience."),
    "gui.%s.auto.clear": ("선택 취소", "Clear"),
    "gui.%s.auto.clear.tooltip": ("고른 거래를 취소하고 멈춥니다", "Clear the chosen trade and stop"),
    "gui.%s.auto.next_registry": ("다음", "Next"),
    "gui.%s.auto.next_registry.tooltip": ("닿아 있는 다른 등록소로 바꿉니다", "Switch to another touching registry"),
}
TEXTS.update({f"block.%s.{job}_registry": (f"{ko} 등록소", f"{en} Registry") for job, (ko, en, _) in JOBS.items()})
TEXTS.update({f"block.%s.{name}": (ko, en) for name, (ko, en, *_) in STATIONS.items()})
for index, language in enumerate(("ko_kr", "en_us")):
    write(ASSETS / "lang" / f"{language}.json", {key.replace("%s", ID, 1): text[index] for key, text in TEXTS.items()})
print("ok")
