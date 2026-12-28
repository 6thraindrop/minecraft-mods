"""낚시 모드의 그림. 물고기는 fish_art.py, 해산물은 seafood_art.py, 떼로 다니는 작은 것과 그물은 shoal_art.py에서 그리고, 나머지는 여기서 글자로 찍는다.

다른 모드의 MIT 그림(third_party)이 있으면 그것을 먼저 쓴다. 라이선스는 generate.py가 모드 파일에 함께 넣는다.
"""
from pathlib import Path

from PIL import Image

import fish_art
import seafood_art
import shoal_art

SIZE = 16
THIRD_PARTY = Path(__file__).resolve().parent / "third_party"
# 아이템: 가져온 그림
BORROWED = {
    "clam": "croptopia-refabricated/clam", "crab": "croptopia-refabricated/crab", "cooked_shrimp": "croptopia-refabricated/shrimp",
    "monkfish": "fishing101/anglerfish", "eel": "fishing101/eel", "carp": "fishing101/ordinary_carp",
    "catfish": "fishing101/ordinary_catfish", "mackerel": "fishing101/ordinary_mackerel",
    "crayfish": "fishery/crayfish", "largemouth_bass": "fishery/largemouth_bass", "red_seabream": "fishery/red_snapper", "tuna": "fishery/tuna",
    "earthworm": "fishcraft/worm",
}

# 폴더: 이름, 주소, 가져온 때의 커밋
SOURCES = {
    "croptopia-refabricated": ("Croptopia (Croptopia Refabricated)", "https://github.com/pcal43/croptopia-refabricated", "e2882cab2b66"),
    "fishing101": ("Fishing 101", "https://github.com/Macck209/Fishing101", "f657fc2614c3"),
    "fishery": ("Fishery", "https://github.com/SoYeahImAGamer/fishery", "52c3fb5a0507"),
    "fishcraft": ("FishCraft", "https://github.com/joaovguimaraes/FishCraft", "5d3babaea6c2"),
}


def credits():
    """가져온 그림의 출처와 라이선스 원문. 모드 파일에 함께 넣는다."""
    parts = ["Some textures in this mod come from other Minecraft mods under the MIT License. Some were brightened, and the cooked version of each is recolored from it.\n"]
    for folder, (title, url, commit) in SOURCES.items():
        files = [f"item/{name}" for name, source in BORROWED.items() if source.startswith(folder + "/")]
        text = (THIRD_PARTY / folder / "LICENSE").read_text(encoding="utf-8").strip()
        parts.append(f"{'=' * 72}\n{title}\n{url} (commit {commit})\n\nTextures: {', '.join(files)}\n\n{text}\n")
    return "\n".join(parts)


def rgb(code):
    return (*fish_art.rgb(code), 255)


# 어둡게 뭉쳐 보이는 그림: 밝은 쪽을 얼마나 키우는지
BRIGHTER = {"monkfish": .38, "catfish": .42, "crayfish": .22, "clam": .3, "largemouth_bass": .1, "mackerel": .18, "eel": .22, "tuna": .15}


def borrowed(name):
    """가져온 그림. 어두운 테두리는 그대로 두고 밝은 색만 더 밝게 해서 안쪽이 또렷해진다."""
    out = Image.open(THIRD_PARTY / f"{BORROWED[name]}.png").convert("RGBA")
    amount = BRIGHTER.get(name)
    if amount:
        lights = [sum(p[:3]) for p in out.get_flattened_data() if p[3]]
        low, high = min(lights), max(sorted(lights)[int(len(lights) * .95)], 1)
        for y in range(SIZE):
            for x in range(SIZE):
                *color, alpha = out.getpixel((x, y))
                if alpha:
                    t = min(1, max(0, (sum(color) - low) / (high - low)))
                    out.putpixel((x, y), (*(min(255, round(c * (1 + 1.6 * amount * t * t) + 30 * amount * t * t)) for c in color), alpha))
    return out


def fish(name, size):
    if name in shoal_art.DRAWN:
        return shoal_art.draw(name)
    return borrowed(name) if name in BORROWED else fish_art.draw(name, size)


def pixels(colors, rows):
    """글자마다 색 하나. 물고기처럼 바깥 가장자리를 어둡게 한다. 대문자는 어둡게 하지 않는다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    grid = rows.split()
    inside = lambda x, y: 0 <= x < SIZE and 0 <= y < SIZE and grid[y][x] != "."
    for y, row in enumerate(grid):
        for x, letter in enumerate(row):
            if letter == ".":
                continue
            color = fish_art.rgb(colors[letter])
            if letter.islower():
                if not inside(x + 1, y) or not inside(x, y + 1):
                    color = fish_art.shade(color, -.42)
                elif not inside(x - 1, y) or not inside(x, y - 1):
                    color = fish_art.shade(color, -.26)
            out.putpixel((x, y), (*color, 255))
    return out


CHUNKS = """
................
................
...sssss........
..swwwwws.......
..mllmlmms......
..mlmllmmws.....
..mmlmmlmws.....
...mmmmmmssss...
....mmmmswwwws..
.......mllmlmms.
.......mlmllmws.
.......mmlmmlws.
........mmmmmms.
.........mmmmm..
................
................"""
BAITS = {
    "dough_bait": ({"m": "d8ac68", "l": "f0d498", "h": "fcecc4"}, """
................
................
.....mmmm.......
....mhhlmm......
....mhlllm......
....mllllm......
....mmllmmmmm...
..mmmmmmmhhlmm..
.mhhlmm.mhlllm..
.mhlllm.mllllm..
.mllllm.mmllmm..
.mmllmm..mmmm...
..mmmm..........
................
................
................"""),
    "cut_bait": ({"s": "6888a0", "w": "e4ecf0", "m": "e06c64", "l": "f8b0a4"}, CHUNKS),
    "glow_bait": ({"s": "2c8c98", "w": "a8fcec", "m": "2cc0b0", "l": "c4fff0"}, CHUNKS),
}


def bait(name):
    return borrowed(name) if name in BORROWED else pixels(*BAITS[name])


RODS = {"iron": ("7c7c80", "c8c8cc", "f0f0f4"), "diamond": ("187c80", "3cd0c4", "b4fcf0")}


def rod(material, cast):
    dark, middle, light = RODS[material]
    out = Image.new("RGBA", (SIZE, SIZE))
    for i in range(14):
        wood = i < 5
        x, y = 1 + i, 14 - i
        out.putpixel((x, y), rgb(("a87c44" if i % 2 else "8c6434") if wood else light if i % 3 == 0 else middle))
        if x + 1 < SIZE:
            out.putpixel((x + 1, y), rgb("4c3418" if wood else dark))
    # 얼레
    for x, y, color in ((5, 11, middle), (6, 12, middle), (7, 12, dark), (5, 12, light), (6, 13, dark), (5, 13, dark)):
        out.putpixel((x, y), rgb(color))
    if not cast:
        for y in range(2, 11):
            out.putpixel((14, y), rgb("e4e4e4" if y % 2 else "c0c0c0"))
        for x, y, color in ((14, 11, "d83c30"), (14, 12, "f4f4f4"), (14, 13, "707074"), (13, 14, "707074"), (12, 13, "9c9ca0")):
            out.putpixel((x, y), rgb(color))
    return out


def seafood(name):
    if name in shoal_art.DRAWN:
        return shoal_art.draw(name)
    return borrowed(name) if name in BORROWED else seafood_art.draw(name)


def trap(part):
    """막대기를 엮은 살. 옆면은 세로살에 가로살을 끈으로 묶었고, 윗면은 가운데에 들어가는 구멍이 있다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    light, middle, dark, rope, knot = (rgb(c) for c in ("b08c58", "8c6c3c", "5c4424", "e0d4b0", "a89870"))
    for y in range(SIZE):
        for x in range(SIZE):
            color = None
            if part == "side":
                if x % 4 in (1, 2):
                    color = light if x % 4 == 1 else dark
                if y in (4, 5, 10, 11, 14, 15):
                    color = middle if y % 2 == 0 else dark
                    if x % 4 in (1, 2) and y < 14:
                        color = rope if x % 4 == 1 and y % 2 == 0 else knot
            else:
                ring = max(abs(x - 7.5), abs(y - 7.5))
                spoke = x in (3, 4, 11, 12) or y in (3, 4, 11, 12)
                if ring > 5.6:
                    color = light if x < 2 or y < 2 else dark if x == 15 or y == 15 else middle
                elif 2.6 < ring < 4.4:
                    color = rope if (x + y) % 3 == 0 else middle if x + y < 15 else dark
                elif spoke and ring > 4:
                    color = middle
            if color:
                out.putpixel((x, y), color)
    return out
