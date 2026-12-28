"""그림, 모델, 언어, 조합법 파일을 만든다. 실행: python tools/resources.py"""
import json
from pathlib import Path

from PIL import Image, ImageDraw

ID = "coin_village_trade"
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


def coin(name, dark, base, light):
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.ellipse((2, 2, 13, 13), fill=base, outline=dark)
    draw.arc((3, 3, 12, 12), 150, 300, fill=light)
    draw.rectangle((6, 5, 9, 10), fill=dark)
    draw.rectangle((7, 6, 8, 9), fill=light)
    save(name, image)


def wallet():
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.rectangle((1, 4, 14, 13), fill="#8a4f2a", outline="#4a2612")
    draw.rectangle((2, 5, 13, 7), fill="#a8683c")
    draw.line((2, 8, 13, 8), fill="#4a2612")
    draw.rectangle((10, 7, 13, 10), fill="#c68a57", outline="#4a2612")
    draw.rectangle((11, 8, 12, 9), fill="#f2c94c")
    save("wallet", image)


def recipe(name, unlock, data):
    write(DATA / "recipe" / f"{name}.json", data)
    write(DATA / "advancement/recipes/misc" / f"{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlock}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": f"{ID}:{name}"}},
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [f"{ID}:{name}"]},
    })


def shapeless(name, ingredients):
    recipe(name, ingredients[0], {"type": "minecraft:crafting_shapeless", "ingredients": ingredients, "result": {"id": f"{ID}:{name}"}})


coin("copper_coin", "#7a3a22", "#c76b4a", "#f0a583")
coin("silver_coin", "#5d6670", "#b4bec8", "#f2f6fa")
coin("gold_coin", "#9a6a10", "#f0c030", "#fff2a0")
wallet()

shapeless("copper_coin", ["minecraft:copper_ingot"] * 2)
shapeless("gold_coin", ["minecraft:gold_block"] * 3)
shapeless("wallet", ["minecraft:leather"] * 4 + ["minecraft:string"])

TEXTS = {
    "item.%s.copper_coin": ("동화", "Copper Coin"),
    "item.%s.silver_coin": ("은화", "Silver Coin"),
    "item.%s.gold_coin": ("금화", "Gold Coin"),
    "item.%s.wallet": ("지갑", "Wallet"),
    "tooltip.%s.balance": ("금화 %s, 은화 %s, 동화 %s", "Gold %s, Silver %s, Copper %s"),
    "gui.%s.count": ("%s개", "x%s"),
    "gui.%s.withdraw": ("%s개", "%s"),
    "gui.%s.deposit_all": ("모두 넣기", "Deposit all"),
    "key.%s.bulk_trade": ("고른 거래 끝까지 하기", "Trade Until Done"),
    "gui.%s.shortcuts": ("Shift+클릭: 끝까지 거래, Ctrl+클릭: 한 번 거래", "Shift-click: trade until done, Ctrl-click: trade once"),
    "gui.%s.money": ("가진 돈", "Money"),
    "gui.%s.sell_emeralds": ("에메랄드 팔기", "Sell emerald"),
    "gui.%s.sell_emeralds.tooltip": (
        "에메랄드 1개를 동화 %s개 값에 팝니다. Shift+클릭하면 모두 팝니다.", "Sell 1 emerald for %s copper. Shift-click to sell all."),
    "gui.%s.buy_emeralds": ("에메랄드 사기", "Buy emerald"),
    "gui.%s.buy_emeralds.tooltip": (
        "에메랄드 1개를 동화 %s개 값에 삽니다. Shift+클릭하면 64개까지 삽니다.", "Buy 1 emerald for %s copper. Shift-click to buy up to 64."),
    "gui.%s.tidy_coins": ("동전 정리", "Tidy coins"),
    "gui.%s.tidy_coins.tooltip": (
        "동전을 지갑에 모두 넣습니다. 지갑이 없으면 큰 동전으로 바꿉니다.", "Put loose coins in the wallet, or change them into bigger coins without one."),
    "gamerule.%s.balanced_trades": ("고친 거래 값 쓰기", "Use rebalanced trades"),
    "gamerule.%s.balanced_trades.description": ("끄면 모든 주민의 거래가 바닐라 값으로 돌아갑니다", "When off, all villagers go back to vanilla prices"),
    "gamerule.%s.demand_pricing": ("많이 거래하면 값 올리기", "Raise prices with demand"),
    "gamerule.%s.demand_pricing.description": ("끄면 많이 사고팔아도 값이 오르지 않습니다", "When off, heavy trading does not raise prices"),
    "gamerule.%s.restocks_per_day": ("주민의 하루 재입고 횟수", "Villager restocks per day"),
    "gamerule.%s.restocks_per_day.description": ("2가 바닐라 값입니다", "2 is the vanilla value"),
}
for index, language in enumerate(("ko_kr", "en_us")):
    write(ASSETS / "lang" / f"{language}.json", {key.replace("%s", ID, 1): text[index] for key, text in TEXTS.items()})
print("ok")
