"""구리 회로 모드의 그림, 모델, 조합법, 이름을 만든다. copper-circuits 폴더에서 `python tools/generate.py`로 돌린다."""
import json
import math
import shutil
from pathlib import Path

import numpy as np
from PIL import Image

MOD = "useful_copper_easy_redstone"
OUT = Path(__file__).resolve().parent.parent / "src/main/generated"
ASSETS = OUT / "assets" / MOD
DATA = OUT / "data" / MOD

# 색마다 양탄자와 비슷한 피복 색. DyeTint.java와 같은 값이다.
COATS = {
    "white": ("하얀색", "White", 0xF5F7F7), "orange": ("주황색", "Orange", 0xF87D1B),
    "magenta": ("자홍색", "Magenta", 0xC54CBB), "light_blue": ("하늘색", "Light Blue", 0x44BEE1),
    "yellow": ("노란색", "Yellow", 0xFCD030), "lime": ("연두색", "Lime", 0x78C019),
    "pink": ("분홍색", "Pink", 0xF49EB9), "gray": ("회색", "Gray", 0x43494C),
    "light_gray": ("회백색", "Light Gray", 0x969690), "cyan": ("청록색", "Cyan", 0x159295),
    "purple": ("보라색", "Purple", 0x822DB2), "blue": ("파란색", "Blue", 0x393DA3),
    "brown": ("갈색", "Brown", 0x7B4D2D), "green": ("초록색", "Green", 0x59751F),
    "red": ("빨간색", "Red", 0xA92A23), "black": ("검은색", "Black", 0x1A1A1E),
}
# 밝은 쪽부터 다섯 단계
METALS = {
    "unaffected": ["f29a78", "e07f5e", "c96b4c", "ab573c", "7c3d29"],
    "exposed": ["d39a86", "bb8268", "a0775c", "85735a", "5f5544"],
    "weathered": ["8cc39a", "72b07f", "669c6c", "6d8660", "4a6248"],
    "oxidized": ["7fd6b0", "62bf9b", "50a98a", "479173", "2f6652"],
}
STAGES = list(METALS)
BRIGHT = ["ffd2a8", "f8ac7c", "e58a5e", "c26b45", "8b452b"]
SILVER = ["d5d8d5", "c0c2c0", "a9aba9", "8b8d8b", "6d6f6d"]
OFF = ["7a2a22", "5a1c17", "3a1512"]
ON = ["ffb07a", "ff5a32", "e0281a"]


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Canvas:
    def __init__(self, fill=None):
        self.a = np.zeros((16, 16, 4), np.uint8)
        if fill:
            self.a[:] = rgb(fill)

    def rect(self, x0, y0, x1, y1, color):
        """두 끝을 모두 칠한다."""
        self.a[y0:y1 + 1, x0:x1 + 1] = rgb(color)

    def dots(self, points, color):
        for x, y in points:
            self.a[y, x] = rgb(color)

    def rows(self, x, y, lines, colors):
        for dy, line in enumerate(lines):
            for dx, key in enumerate(line):
                if key in colors:
                    self.a[y + dy, x + dx] = rgb(colors[key])

    def save(self, name):
        path = ASSETS / "textures" / (name + ".png")
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(self.a).save(path)


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


# ---- 그림 ----

def speckled(colors, weights, seed):
    """같은 색이 두세 칸씩 이어지는 얼룩."""
    rng = np.random.default_rng(seed)
    canvas = Canvas()
    for y in range(16):
        x = 0
        while x < 16:
            run = int(rng.integers(1, 4))
            canvas.rect(x, y, min(15, x + run - 1), y, colors[rng.choice(len(colors), p=weights)])
            x += run
    return canvas


def wire_textures():
    for i, (stage, metal) in enumerate(METALS.items()):
        speckled(metal[:4], [0.16, 0.36, 0.34, 0.14], 20 + i).save(f"block/wire_metal_{stage}")
    speckled(["ffffff", "ececec", "dadada"], [0.35, 0.45, 0.2], 5).save("block/wire_coat")
    speckled(["ffffff", "e6e6e6"], [0.7, 0.3], 9).save("block/wire_line")
    speckled(BRIGHT[:3], [0.45, 0.4, 0.15], 11).save("block/wire_contact")


def coil(colors, tail=None, hide=None):
    """감아 둔 전선 뭉치. tail은 양 끝에 드러난 구리의 색이다."""
    canvas = Canvas()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, (y - 6.5) * 1.12
            r = math.hypot(dx, dy)
            if 2.6 <= r < 6.9 and y < 14:
                turn = (r - 2.6) / 4.3 * 3
                shade = 1 if turn % 1 < 0.5 else 2
                if dx + dy < -4:
                    shade -= 1
                elif dx + dy > 4.5:
                    shade += 1
                if r > 6.2 or r < 3.1:
                    shade = 4 if dx + dy > -2 else 3
                canvas.a[y, x] = rgb(colors[shade])
    loose = [(9, 12), (10, 13), (11, 13), (12, 13)]
    canvas.dots(loose, colors[1])
    canvas.dots([(9, 13), (10, 14), (11, 14), (12, 14)], colors[3])
    if hide:
        canvas.a[:] = 0
    ends = tail or colors
    canvas.dots([(13, 13), (14, 12)], ends[0])
    canvas.dots([(13, 14), (14, 13)], ends[3])
    return canvas


def item_textures():
    gray = ["ffffff", "e4e4e4", "c4c4c4", "a0a0a0", "787878"]
    for stage, metal in METALS.items():
        coil(metal).save("item/copper_wire" if stage == "unaffected" else f"item/{stage}_copper_wire")
        coil(metal, hide=True).save(f"item/wire_ends_{stage}")
    coat = coil(gray)
    coat.a[12:15, 13:15] = 0
    coat.save("item/wire_coat")


def meter_texture():
    """구리 몸통에 작은 화면과 탐침이 달린 측정기."""
    copper = METALS["unaffected"]
    canvas = Canvas()
    canvas.rect(3, 4, 12, 15, copper[4])
    canvas.rect(4, 5, 11, 14, copper[2])
    canvas.rect(4, 5, 11, 5, copper[0])
    canvas.rect(4, 5, 4, 14, copper[1])
    canvas.rect(11, 6, 11, 14, copper[3])
    canvas.rect(5, 6, 10, 10, "2a2f33")
    canvas.rect(6, 7, 9, 9, "3b1512")
    canvas.dots([(6, 9), (7, 8), (8, 8), (9, 7)], ON[1])
    canvas.dots([(9, 7)], ON[0])
    canvas.dots([(5, 12), (7, 12)], ON[2])
    canvas.dots([(9, 12), (10, 12)], SILVER[0])
    canvas.dots([(9, 13), (10, 13)], SILVER[3])
    # 두 갈래 탐침
    for x in (5, 10):
        canvas.rect(x, 1, x, 3, SILVER[1])
        canvas.dots([(x, 0)], BRIGHT[0])
        canvas.dots([(x, 3)], SILVER[4])
    canvas.save("item/circuit_meter")


def plate():
    """돌판 위에 구리 테두리를 두른 기기의 바탕."""
    canvas = speckled(["b6b8b6", "aeb0ae", "a4a6a4"], [0.3, 0.45, 0.25], 31)
    canvas.rect(0, 0, 15, 0, SILVER[0])
    canvas.rect(0, 0, 0, 15, SILVER[0])
    canvas.rect(0, 15, 15, 15, SILVER[4])
    canvas.rect(15, 0, 15, 15, SILVER[4])
    return canvas


def corners(canvas):
    """네 귀퉁이의 구리 나사."""
    for x in (1, 13):
        for y in (1, 13):
            canvas.rect(x, y, x + 1, y + 1, METALS["unaffected"][2])
            canvas.dots([(x, y)], METALS["unaffected"][0])
            canvas.dots([(x + 1, y + 1)], METALS["unaffected"][4])


def copper_pad(canvas, y0, y1):
    """전선이 닿는 쪽의 구리 접점."""
    canvas.rect(4, y0, 11, y1, BRIGHT[2])
    canvas.rect(5, y0, 10, y0, BRIGHT[1])
    canvas.rect(4, y1, 11, y1, BRIGHT[4])


ARROW = ["...ll...", "..lmml..", ".lmmmml.", "ddmmmmdd", "..lmmd..", "..lmmd..", "..lmmd.."]


def arrow(canvas, y, up, lit):
    light, middle, dark = ON if lit else OFF
    canvas.rows(4, y, ARROW if up else ARROW[::-1], {"l": light, "m": middle, "d": dark})


def terminal_textures():
    """위쪽이 전선, 아래쪽이 레드스톤 가루. 화살표는 신호가 가는 쪽을 가리킨다."""
    for lit in (False, True):
        for name, up in (("input", True), ("output", False)):
            canvas = plate()
            corners(canvas)
            copper_pad(canvas, 0, 2)
            dust = ON if lit else OFF
            canvas.rows(4, 13, ["mdmmdmdm", "dmlmmlmd", "mdmmdmmd"], {"l": dust[0], "m": dust[1], "d": dust[2]})
            arrow(canvas, 4, up, lit)
            canvas.save(f"block/terminal_{name}" + ("_on" if lit else ""))


def repeater_textures():
    for lit in (False, True):
        canvas = speckled(METALS["unaffected"][1:4], [0.3, 0.45, 0.25], 41)
        edge = METALS["unaffected"]
        canvas.rect(0, 0, 15, 0, edge[0])
        canvas.rect(0, 0, 0, 15, edge[0])
        canvas.rect(0, 15, 15, 15, edge[4])
        canvas.rect(15, 0, 15, 15, edge[4])
        canvas.rect(3, 3, 12, 12, SILVER[2])
        canvas.rect(3, 3, 12, 3, SILVER[4])
        canvas.rect(3, 3, 3, 12, SILVER[4])
        canvas.rect(4, 12, 12, 12, SILVER[0])
        canvas.rect(12, 4, 12, 12, SILVER[0])
        copper_pad(canvas, 0, 2)
        copper_pad(canvas, 13, 15)
        arrow(canvas, 5, True, lit)
        canvas.save("block/copper_repeater" + ("_on" if lit else ""))
        torch = Canvas("6b4a2b")
        light, middle, dark = ON if lit else OFF
        torch.rect(0, 0, 15, 7, middle)
        torch.rect(0, 0, 0, 7, light)
        torch.rect(0, 0, 15, 0, light)
        torch.save("block/repeater_torch" + ("_on" if lit else ""))


# 소자: 한국어 이름, 영어 이름, 추가 재료, 설명
GATES = {
    "and": ("AND 소자", "AND Gate", ["minecraft:redstone_torch"] * 3, "입력이 모두 켜지면 켜집니다.", "On when every input is on."),
    "or": ("OR 소자", "OR Gate", ["minecraft:repeater"] * 2, "입력이 하나라도 켜지면 켜집니다.", "On when any input is on."),
    "not": ("NOT 소자", "NOT Gate", ["minecraft:redstone_torch"], "입력을 뒤집습니다.", "Inverts its input."),
    "xor": ("XOR 소자", "XOR Gate", ["minecraft:comparator"] * 2, "두 입력이 다르면 켜집니다.", "On when its two inputs differ."),
    "latch": ("래치 소자", "Latch", ["minecraft:redstone_torch"] * 2, "켜기와 끄기 신호를 기억합니다.", "Remembers set and reset signals."),
    "timer": ("타이머 소자", "Timer", ["minecraft:clock"], "정한 간격마다 신호를 냅니다.", "Pulses at a set interval."),
    "counter": ("카운터 소자", "Counter", ["minecraft:copper_bulb"] * 2, "신호를 정한 횟수만큼 세면 신호를 냅니다.", "Pulses after a set number of signals."),
}
# 판 위에 솟은 부품: x, z, 폭, 깊이, 높이, 그림
TORCH = (2, 2, 3, "repeater_torch")
PARTS = {
    "and": [(4, 11, *TORCH), (10, 11, *TORCH), (7, 6, *TORCH)],
    "or": [(4, 11, *TORCH), (10, 11, *TORCH)],
    "not": [(7, 6, *TORCH), (6, 9, 4, 4, 3, "gate_stone")],
    "xor": [(3, 12, 1, 1, 2, "repeater_torch"), (5, 12, 1, 1, 2, "repeater_torch"), (10, 12, 1, 1, 2, "repeater_torch"), (12, 12, 1, 1, 2, "repeater_torch"),
            (4, 8, 1, 1, 2, "repeater_torch"), (11, 8, 1, 1, 2, "repeater_torch")],
    "latch": [(4, 7, *TORCH), (10, 11, *TORCH)],
    "timer": [],
    "counter": [(3, 8, 4, 4, 2, "gate_bulb"), (9, 8, 4, 4, 2, "gate_bulb")],
}


def gate_base(lit):
    """위쪽이 앞이다. 앞에는 출력 접점과 화살표, 나머지 세 쪽에는 입력 접점이 있다."""
    canvas = plate()
    corners(canvas)
    canvas.rect(5, 0, 10, 1, BRIGHT[1])
    canvas.rect(5, 1, 10, 1, BRIGHT[3])
    for x0, y0, x1, y1 in ((0, 7, 0, 10), (15, 7, 15, 10), (6, 15, 9, 15)):
        canvas.rect(x0, y0, x1, y1, BRIGHT[2])
    light, middle, dark = ON if lit else OFF
    canvas.rows(5, 2, ["..ll..", ".lmmd.", "lmmmmd"], {"l": light, "m": middle, "d": dark})
    return canvas


def lines(canvas, lit, *rects):
    """부품을 잇는 가는 회로선."""
    for rect in rects:
        canvas.rect(*rect, (ON if lit else OFF)[1])


def torch_top(canvas, lit, *spots):
    light, middle, dark = ON if lit else OFF
    for x, y in spots:
        canvas.rect(x, y, x + 1, y + 1, middle)
        canvas.dots([(x, y)], light)
        canvas.dots([(x + 1, y + 1)], dark)


def small_plate(canvas, x, lit):
    """작은 중계기나 비교기의 바탕."""
    canvas.rect(x, 7, x + 3, 13, SILVER[0])
    canvas.rect(x, 13, x + 3, 13, SILVER[4])
    canvas.rect(x + 3, 7, x + 3, 13, SILVER[3])


def gate_textures():
    for lit in (False, True):
        end = "_on" if lit else ""
        shine = ON if lit else OFF
        art = {name: gate_base(lit) for name in GATES}

        lines(art["and"], lit, (4, 9, 4, 10), (11, 9, 11, 10), (4, 9, 11, 9), (7, 8, 8, 8))
        torch_top(art["and"], lit, (4, 11), (10, 11), (7, 6))

        for x in (3, 9):
            small_plate(art["or"], x, lit)
            lines(art["or"], lit, (x + 1, 8, x + 2, 10))
        lines(art["or"], lit, (4, 6, 11, 6), (7, 5, 8, 5))
        torch_top(art["or"], lit, (4, 11), (10, 11))

        lines(art["not"], lit, (7, 13, 8, 14), (7, 8, 8, 8))
        art["not"].rect(6, 9, 9, 12, SILVER[4])
        art["not"].rect(6, 9, 8, 11, SILVER[3])
        torch_top(art["not"], lit, (7, 6))

        for x in (3, 9):
            small_plate(art["xor"], x, lit)
            canvas = art["xor"]
            canvas.dots([(x + 1, 10), (x + 2, 10), (x + 1, 11), (x + 2, 11)], "f4ede4")
            canvas.dots([(x, 12), (x + 3, 12) if x == 9 else (x + 2, 12), (x + 1 if x == 3 else x + 2, 8)], shine[1])
        lines(art["xor"], lit, (4, 6, 11, 6), (7, 5, 8, 5))

        lines(art["latch"], lit, (5, 9, 5, 12), (5, 12, 9, 12), (10, 7, 10, 10), (6, 7, 10, 7))
        torch_top(art["latch"], lit, (4, 7), (10, 11))

        canvas = art["timer"]
        for y in range(5, 15):
            for x in range(3, 13):
                r = math.hypot(x - 7.5, y - 9.5)
                if r < 4.9:
                    gold = "fdd85a" if x - y < -3 else "e0a62f" if x - y < 1 else "b9791f"
                    canvas.a[y, x] = rgb(gold if r > 3.7 else "27344f")
        canvas.dots([(7, 6), (8, 12), (4, 9), (11, 10)], "fdf3b0")
        canvas.rect(7, 7, 7, 9, ON[1] if lit else "f4ede4")
        canvas.rect(8, 9, 10, 9, ON[1] if lit else "c9d2e6")

        canvas = art["counter"]
        for x in (3, 9):
            canvas.rect(x, 8, x + 3, 11, METALS["unaffected"][1])
            canvas.rect(x, 11, x + 3, 11, METALS["unaffected"][3])
            canvas.rect(x + 3, 8, x + 3, 11, METALS["unaffected"][3])
            canvas.rect(x + 1, 9, x + 2, 10, "ffe9a8" if lit else "6b3b22")
        lines(canvas, lit, (7, 9, 8, 9), (7, 5, 8, 6))
        for x in range(3, 13, 2):
            canvas.dots([(x, 13)], shine[1])

        for name, canvas in art.items():
            canvas.save(f"block/{name}_gate{end}")

        bulb = Canvas()
        bulb.rect(0, 0, 15, 15, METALS["unaffected"][3])
        bulb.rect(0, 0, 14, 14, METALS["unaffected"][1])
        bulb.rect(4, 4, 11, 11, "ffe9a8" if lit else "6b3b22")
        bulb.save("block/gate_bulb" + end)

        # 블록의 앞면. 가운데 접점에서 신호가 나간다.
        canvas = speckled(METALS["unaffected"][1:4], [0.3, 0.45, 0.25], 41)
        canvas.rect(0, 0, 15, 0, METALS["unaffected"][0])
        canvas.rect(0, 0, 0, 15, METALS["unaffected"][0])
        canvas.rect(0, 15, 15, 15, METALS["unaffected"][4])
        canvas.rect(15, 0, 15, 15, METALS["unaffected"][4])
        canvas.rect(4, 4, 11, 11, METALS["unaffected"][4])
        canvas.rect(5, 5, 10, 10, BRIGHT[2])
        canvas.rect(5, 5, 9, 9, BRIGHT[1])
        canvas.rect(6, 6, 9, 9, shine[2])
        canvas.rect(6, 6, 8, 8, shine[1])
        canvas.dots([(6, 6)], shine[0])
        canvas.save("block/gate_front" + end)

    canvas = plate()
    corners(canvas)
    canvas.rect(5, 5, 10, 10, SILVER[4])
    canvas.rect(6, 6, 9, 9, BRIGHT[2])
    canvas.rect(6, 6, 9, 6, BRIGHT[1])
    canvas.save("block/gate_back")
    stone = speckled(SILVER[2:], [0.3, 0.5, 0.2], 61)
    stone.save("block/gate_stone")


# ---- 무선 ----

AMETHYST = ["f4d6ff", "cfa0f3", "9a5cc6", "6f3d99", "4a2a6b"]
AMETHYST_OFF = ["b99ac6", "9474a8", "735488", "533a66", "38264a"]
SCULK = ["9ff7ef", "2fd4d0", "0f8f96", "0b4f5c", "06232f"]
SCULK_OFF = ["4aa0a3", "1f6f78", "10505c", "0b3541", "06202b"]
SCREEN = "1d1413"
DIGITS = [
    "### #.# #.# #.# ###", ".#. ##. .#. .#. ###", "### ..# ### #.. ###", "### ..# ### ..# ###", "#.# #.# ### ..# ..#",
    "### #.. ### ..# ###", "### #.. ### #.# ###", "### ..# ..# ..# ..#", "### #.# ### #.# ###", "### #.# ### ..# ###",
]
# 채널 번호 세 자리의 왼쪽 끝과 위쪽 끝(모델 좌표)
DIGIT_LEFTS = (2.5, 6.5, 10.5)
DIGIT_TOP = 13.0


def digit_spot(digit):
    """숫자 그림에서 그 숫자의 왼쪽 위 칸."""
    return digit % 5 * 3, digit // 5 * 6


def radio_textures():
    for lit in (False, True):
        end = "_on" if lit else ""
        canvas = Canvas(SCREEN)
        for digit, rows in enumerate(DIGITS):
            x, y = digit_spot(digit)
            canvas.rows(x, y, rows.split(), {"#": ON[1] if lit else "b4573f"})
        canvas.save("block/radio_digits" + end)

        for name, colors in (("transmitter", AMETHYST if lit else AMETHYST_OFF), ("receiver", SCULK if lit else SCULK_OFF)):
            side = speckled(METALS["unaffected"][1:4], [0.3, 0.45, 0.25], 41)
            side.rect(0, 0, 15, 0, METALS["unaffected"][0])
            side.rect(0, 0, 0, 15, METALS["unaffected"][0])
            side.rect(0, 15, 15, 15, METALS["unaffected"][4])
            side.rect(15, 0, 15, 15, METALS["unaffected"][4])
            # 채널 번호가 나오는 화면
            side.rect(1, 1, 14, 9, METALS["unaffected"][4])
            side.rect(2, 2, 13, 8, SCREEN)
            # 송신기는 바깥으로 퍼지는 물결, 수신기는 안으로 모이는 물결
            wave = {"a": colors[1], "b": colors[2], "c": colors[0], "d": colors[3]}
            side.rect(1, 10, 14, 14, METALS["unaffected"][4])
            side.rows(2, 11, {
                "transmitter": [".b.a.cc.a.b.", "b.a.cbbd.a.b", ".b.a.dd.a.b."], "receiver": ["b.a..cc..a.b", ".b.a.bb.a.b.", "b.a..dd..a.b"],
            }[name], wave)
            side.save(f"block/{name}_side{end}")

            top = plate()
            corners(top)
            top.rect(4, 4, 11, 11, METALS["unaffected"][3])
            top.rect(4, 4, 11, 4, METALS["unaffected"][0])
            top.rect(4, 4, 4, 11, METALS["unaffected"][1])
            top.rect(5, 5, 10, 10, colors[3])
            if name == "transmitter":
                # 안테나를 꽂는 자리
                top.rect(5, 5, 9, 9, colors[2])
                top.rect(6, 6, 9, 9, colors[1])
                top.rect(7, 7, 8, 8, METALS["unaffected"][4])
            else:
                top.rows(5, 5, ["dbddbd", "bcbbcb", "dbaabd", "dbaabd", "bcbbcb", "dbddbd"], {"a": AMETHYST[1] if lit else AMETHYST_OFF[1], "b": colors[2], "c": colors[1], "d": colors[4]})
            top.save(f"block/{name}_top{end}")

    bottom = plate()
    corners(bottom)
    bottom.save("block/radio_bottom")


def digit_model(place, digit, lit):
    """네 옆면의 같은 자리에 숫자 하나를 얹는다."""
    x, y = digit_spot(digit)
    # 옆 숫자가 번져 보이지 않게 가장자리를 조금 들인다
    inset = 0.05
    face = {"uv": [x + inset, y + inset, x + 3 - inset, y + 5 - inset], "texture": "#digits"}
    left, right, top, bottom = DIGIT_LEFTS[place], DIGIT_LEFTS[place] + 3, DIGIT_TOP, DIGIT_TOP - 5
    gap = 0.02
    boxes = {
        "north": ([16 - right, bottom, -gap], [16 - left, top, -gap]), "south": ([left, bottom, 16 + gap], [right, top, 16 + gap]),
        "west": ([-gap, bottom, left], [-gap, top, right]), "east": ([16 + gap, bottom, 16 - right], [16 + gap, top, 16 - left]),
    }
    elements = [{"from": start, "to": end, "shade": False, "faces": {side: face}} for side, (start, end) in boxes.items()]
    if lit:
        for element in elements:
            element["light_emission"] = 15
    return {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"digits": tex("block/radio_digits" + ("_on" if lit else "")), "particle": tex("block/radio_bottom")}, "elements": elements}


def antenna_name(stage):
    return "antenna" if stage == "unaffected" else f"{stage}_antenna"


def antenna_model(stage):
    """세로 막대에 엇갈린 가로 막대 두 개. 쌓으면 막대가 이어진다."""
    def bar(start, end):
        faces = {}
        for side, (a, b) in {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}.items():
            width, height = end[a] - start[a], end[b] - start[b]
            faces[side] = {"uv": [0, 0, width, height], "texture": "#metal"}
        return {"from": start, "to": end, "faces": faces}

    return {
        "parent": "minecraft:block/block", "textures": {"metal": tex(f"block/wire_metal_{stage}"), "particle": tex(f"block/wire_metal_{stage}")},
        "elements": [bar([7, 0, 7], [9, 16, 9]), bar([2, 11, 7.25], [14, 12.5, 8.75]), bar([7.25, 5.5, 3], [8.75, 7, 13])],
        "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.95, 0.95, 0.95]}},
    }


def radio_models():
    for lit in ("", "_on"):
        for name in ("transmitter", "receiver"):
            write(ASSETS / f"models/block/{name}{lit}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
                "side": tex(f"block/{name}_side{lit}"), "top": tex(f"block/{name}_top{lit}"), "bottom": tex("block/radio_bottom")
            }})
        for place in range(3):
            for digit in range(10):
                write(ASSETS / f"models/block/radio_digit_{place}_{digit}{lit}.json", digit_model(place, digit, bool(lit)))

    # 채널 번호를 오른쪽 자리부터 채운다. 앞자리의 0은 그리지 않는다.
    shown = {}
    for channel in range(256):
        for i, digit in enumerate(reversed(str(channel))):
            shown.setdefault((2 - i, int(digit)), []).append(str(channel))
    for name in ("transmitter", "receiver"):
        parts = []
        for powered, lit in (("false", ""), ("true", "_on")):
            parts.append({"when": {"powered": powered}, "apply": {"model": tex(f"block/{name}{lit}")}})
            parts += [
                {"when": {"powered": powered, "channel": "|".join(channels)}, "apply": {"model": tex(f"block/radio_digit_{place}_{digit}{lit}")}}
                for (place, digit), channels in sorted(shown.items())
            ]
        write(ASSETS / f"blockstates/{name}.json", {"multipart": parts})
        write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:composite", "models": [
            {"type": "minecraft:model", "model": tex("block/" + name)}, {"type": "minecraft:model", "model": tex("block/radio_digit_2_0")}
        ]}})

    for stage in STAGES:
        name = antenna_name(stage)
        write(ASSETS / f"models/block/{name}.json", antenna_model(stage))
        for block in (name, "waxed_" + name):
            write(ASSETS / f"blockstates/{block}.json", {"variants": {"": {"model": tex("block/" + name)}}})
            write(ASSETS / f"items/{block}.json", {"model": {"type": "minecraft:model", "model": tex("block/" + name)}})


def side_textures():
    for name, colors in (("terminal_side", SILVER), ("copper_repeater_side", METALS["unaffected"])):
        canvas = speckled(colors[1:4], [0.3, 0.45, 0.25], 51)
        canvas.rect(0, 14, 15, 14, colors[1])
        canvas.rect(0, 15, 15, 15, colors[4])
        canvas.save("block/" + name)


# ---- 모델 ----

def tex(name):
    return f"{MOD}:{name}"


def plate_model(top, side, lit, parts=()):
    """parts는 판 위에 솟은 부품(x, z, 폭, 깊이, 높이, 그림)이다. 돌은 켜져도 그대로다."""
    faces = {"up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "down": {"uv": [0, 0, 16, 16], "texture": "#side", "cullface": "down"}}
    for face in ("north", "south", "west", "east"):
        faces[face] = {"uv": [0, 14, 16, 16], "texture": "#side", "cullface": face}
    elements = [{"from": [0, 0, 0], "to": [16, 2, 16], "faces": faces}]
    textures = {"top": tex("block/" + top), "side": tex("block/" + side), "particle": tex("block/" + side)}
    for x, z, width, depth, height, picture in parts:
        glows = picture != "gate_stone"
        textures[picture] = tex("block/" + picture + (lit if glows else ""))
        square = [0, 0, 16, 16] if picture == "gate_bulb" else [0, 0, width, depth]
        wall = [0, 0, 16, 4] if picture == "gate_bulb" else [0, 0, width, height]
        sides = {face: {"uv": wall, "texture": "#" + picture} for face in ("north", "south", "west", "east")}
        sides["up"] = {"uv": square, "texture": "#" + picture}
        part = {"from": [x, 2, z], "to": [x + width, 2 + height, z + depth], "faces": sides}
        if lit and glows:
            part["light_emission"] = 15
        elements.append(part)
    return {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": textures, "elements": elements}


def cube_model(name, lit):
    """옆면 네 개는 판의 그림을, 화살표가 앞쪽(북쪽)을 보게 돌려서 쓴다."""
    whole = [0, 0, 16, 16]
    faces = {
        "north": {"uv": whole, "texture": "#front", "cullface": "north"},
        "south": {"uv": whole, "texture": "#back", "cullface": "south"},
        "up": {"uv": whole, "texture": "#side", "cullface": "up"},
        "down": {"uv": whole, "texture": "#side", "cullface": "down", "rotation": 180},
        "east": {"uv": whole, "texture": "#side", "cullface": "east", "rotation": 90},
        "west": {"uv": whole, "texture": "#side", "cullface": "west", "rotation": 270},
    }
    textures = {"front": tex("block/gate_front" + lit), "back": tex("block/gate_back"), "side": tex(f"block/{name}_gate{lit}"), "particle": tex("block/gate_back")}
    return {"parent": "minecraft:block/block", "textures": textures, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]}


DIRECTIONS = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}


def turned(vector, x, y, z):
    """블록 상태 파일의 회전. x, y, z 순서로 돌린다."""
    a, b, c = vector
    for _ in range(x // 90):
        b, c = c, -b
    for _ in range(y // 90):
        a, c = -c, a
    for _ in range(z // 90):
        a, b = b, -a
    return a, b, c


def rotation(support, front):
    for z in (0, 90, 180, 270):
        for y in (0, 90, 180, 270):
            for x in (0, 90, 180, 270):
                if turned(DIRECTIONS["down"], x, y, z) == DIRECTIONS[support] and turned(DIRECTIONS["north"], x, y, z) == DIRECTIONS[front]:
                    return {name: angle for name, angle in (("x", x), ("y", y), ("z", z)) if angle}
    return None


def plate_states(models):
    """models: (다른 상태의 조건, 모델 이름) 목록. 붙은 면과 앞이 나란한 상태는 쓰이지 않지만 모델은 있어야 한다."""
    variants = {}
    for support in DIRECTIONS:
        for front in DIRECTIONS:
            for condition, model in models:
                key = f"front={front},{condition},support={support}"
                variants[key] = {"model": tex("block/" + model)} | (rotation(support, front) or {})
    return {"variants": variants}


def models():
    for lit in ("", "_on"):
        for name in ("input", "output"):
            write(ASSETS / f"models/block/terminal_{name}{lit}.json", plate_model(f"terminal_{name}{lit}", "terminal_side", lit))
        write(ASSETS / f"models/block/copper_repeater{lit}.json", plate_model(
            f"copper_repeater{lit}", "copper_repeater_side", lit, [(1, 7, *TORCH), (13, 7, *TORCH)]
        ))
    write(ASSETS / "blockstates/terminal.json", plate_states([
        (f"input={value},powered={powered}", f"terminal_{name}{lit}")
        for value, name in (("true", "input"), ("false", "output")) for powered, lit in (("false", ""), ("true", "_on"))
    ]))
    write(ASSETS / "blockstates/copper_repeater.json", plate_states([("powered=false", "copper_repeater"), ("powered=true", "copper_repeater_on")]))
    write(ASSETS / "models/item/circuit_meter.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": tex("item/circuit_meter")}})
    write(ASSETS / "items/circuit_meter.json", {"model": {"type": "minecraft:model", "model": tex("item/circuit_meter")}})
    write(ASSETS / "items/terminal.json", {"model": {"type": "minecraft:model", "model": tex("block/terminal_input")}})
    write(ASSETS / "items/copper_repeater.json", {"model": {"type": "minecraft:model", "model": tex("block/copper_repeater")}})

    facings = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    for name in GATES:
        for lit in ("", "_on"):
            write(ASSETS / f"models/block/{name}_gate{lit}.json", plate_model(f"{name}_gate{lit}", "terminal_side", lit, PARTS[name]))
            write(ASSETS / f"models/block/{name}_gate_block{lit}.json", cube_model(name, lit))
        write(ASSETS / f"blockstates/{name}_gate.json", plate_states([("powered=false", f"{name}_gate"), ("powered=true", f"{name}_gate_on")]))
        write(ASSETS / f"blockstates/{name}_gate_block.json", {"variants": {
            f"facing={facing},powered={powered}": {"model": tex(f"block/{name}_gate_block{lit}")} | turn
            for facing, turn in facings.items() for powered, lit in (("false", ""), ("true", "_on"))
        }})
        for item in (f"{name}_gate", f"{name}_gate_block"):
            write(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": tex("block/" + item)}})

    for stage in STAGES:
        bare = "copper_wire" if stage == "unaffected" else f"{stage}_copper_wire"
        write(ASSETS / f"models/item/{bare}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex("item/" + bare)}})
        write(ASSETS / f"models/item/coated_wire_{stage}.json", {
            "parent": "minecraft:item/generated", "textures": {"layer0": tex(f"item/wire_ends_{stage}"), "layer1": tex("item/wire_coat")}
        })

    def by_stage(model):
        return {"model": {
            "type": "minecraft:select", "property": "minecraft:component", "component": tex("oxidation"),
            "cases": [{"when": stage, "model": model(stage)} for stage in STAGES[1:]], "fallback": model("unaffected"),
        }}

    write(ASSETS / "items/copper_wire.json", by_stage(lambda stage: {
        "type": "minecraft:model", "model": tex("item/copper_wire" if stage == "unaffected" else f"item/{stage}_copper_wire")
    }))
    for color, (_, _, tint) in COATS.items():
        write(ASSETS / f"items/{color}_copper_wire.json", by_stage(lambda stage: {
            "type": "minecraft:model", "model": tex(f"item/coated_wire_{stage}"),
            "tints": [{"type": "minecraft:constant", "value": -1}, {"type": "minecraft:constant", "value": tint - (1 << 24)}],
        }))


# ---- 조합법 ----

def recipe(name, data, *materials):
    """materials를 모두 얻으면 조합법 책에 나온다. 없으면 책에는 나오지 않고 조합만 된다."""
    write(DATA / f"recipe/{name}.json", data)
    if not materials:
        return

    criteria = {f"has_{item.split(':')[1]}": {"conditions": {"items": [{"items": item}]}, "trigger": "minecraft:inventory_changed"} for item in materials}
    write(DATA / f"advancement/recipes/redstone/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": criteria | {"has_the_recipe": {"conditions": {"recipes": tex(name)}, "trigger": "minecraft:recipe_unlocked"}},
        "requirements": [["has_the_recipe", criterion] for criterion in criteria],
        "rewards": {"recipes": [tex(name)]},
    })


def recipes():
    ingot, wire = "minecraft:copper_ingot", tex("copper_wire")
    recipe("copper_wire", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": ingot}, "pattern": ["###"], "result": {"count": 12, "id": wire}
    }, ingot)
    recipe("terminal", {
        "type": "minecraft:crafting_shapeless", "category": "redstone", "ingredients": [wire, ingot, "minecraft:redstone"], "result": {"id": tex("terminal")}
    }, wire)
    recipe("copper_repeater", {
        "type": "minecraft:crafting_shapeless", "category": "redstone", "ingredients": ["minecraft:repeater", ingot, ingot], "result": {"id": tex("copper_repeater")}
    }, "minecraft:repeater")
    recipe("circuit_meter", {
        "type": "minecraft:crafting_shapeless", "category": "redstone",
        "ingredients": ["minecraft:comparator", ingot, ingot, "minecraft:glass_pane"], "result": {"id": tex("circuit_meter")},
    }, "minecraft:comparator", ingot)
    # 자수정의 울림으로 보내고, 스컬크 감지체로 받는다
    recipe("transmitter", {
        "type": "minecraft:crafting_shapeless", "category": "redstone",
        "ingredients": ["minecraft:amethyst_shard", ingot, "minecraft:redstone", "minecraft:redstone"], "result": {"id": tex("transmitter")},
    }, "minecraft:amethyst_shard", ingot)
    recipe("receiver", {
        "type": "minecraft:crafting_shapeless", "category": "redstone",
        "ingredients": ["minecraft:sculk_sensor", "minecraft:amethyst_shard", ingot, "minecraft:redstone", "minecraft:redstone"], "result": {"id": tex("receiver")},
    }, "minecraft:sculk_sensor", "minecraft:amethyst_shard")
    recipe("antenna", {
        "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"C": ingot}, "pattern": ["C", "C"], "result": {"id": tex("antenna")}
    }, tex("transmitter"))
    for color in COATS:
        for stage in STAGES:
            fresh = stage == "unaffected"
            # 녹슨 전선은 녹슨 채로 피복을 입는다. 새 전선은 녹 정보가 없는 것만 받는다.
            component = {"!" + tex("oxidation"): {}} if fresh else {tex("oxidation"): stage}
            result = {"count": 8, "id": tex(f"{color}_copper_wire")} | ({} if fresh else {"components": {tex("oxidation"): stage}})
            recipe(f"{color}_copper_wire" if fresh else f"{color}_copper_wire_{stage}", {
                "type": "minecraft:crafting_shaped", "category": "redstone", "group": f"{color}_copper_wire",
                "key": {"#": {"fabric:type": "fabric:components", "base": wire, "components": component}, "C": f"minecraft:{color}_carpet"},
                "pattern": ["###", "#C#", "###"], "result": result,
            }, *((wire, f"minecraft:{color}_carpet") if fresh else ()))
    for name, (_, _, extra, _, _) in GATES.items():
        # 윗줄에 추가 재료, 아랫줄에 레드스톤 가루, 구리 주괴, 레드스톤 가루
        recipe(f"{name}_gate", {
            "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"R": "minecraft:redstone", "C": ingot, "X": extra[0]},
            "pattern": [{1: " X ", 2: "X X", 3: "XXX"}[len(extra)], "RCR"], "result": {"id": tex(f"{name}_gate")},
        }, extra[0], ingot)
        recipe(f"{name}_gate_block", {
            "type": "minecraft:crafting_shapeless", "category": "redstone", "ingredients": [tex(f"{name}_gate")] * 8, "result": {"id": tex(f"{name}_gate_block")}
        }, tex(f"{name}_gate"))
        recipe(f"{name}_gate_from_block", {
            "type": "minecraft:crafting_shapeless", "category": "redstone", "ingredients": [tex(f"{name}_gate_block")], "result": {"count": 8, "id": tex(f"{name}_gate")}
        }, tex(f"{name}_gate_block"))
    plates = ["terminal", "copper_repeater"] + [f"{name}_gate" for name in GATES]
    cubes = [f"{name}_gate_block" for name in GATES] + ["transmitter", "receiver"]
    cubes += [wax + antenna_name(stage) for wax in ("", "waxed_") for stage in STAGES]
    # 레드스톤 가루와 중계기처럼 물에 씻겨 떨어진다
    write(OUT / "data/minecraft/tags/block/washed_away_by_fluids.json", {"values": [wire] + [tex(block) for block in plates]})
    write(OUT / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [tex(block) for block in cubes]})
    for block in plates + cubes:
        write(DATA / f"loot_table/blocks/{block}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": tex(block)}], "rolls": 1}],
            "random_sequence": tex("blocks/" + block),
        })


# ---- 이름 ----

def names():
    korean = {
        f"block.{MOD}.copper_wire": "구리 전선", f"block.{MOD}.terminal": "단자", f"block.{MOD}.copper_repeater": "구리 중계기",
        f"item.{MOD}.oxidation.exposed": "약간 녹슨 %s", f"item.{MOD}.oxidation.weathered": "녹슨 %s", f"item.{MOD}.oxidation.oxidized": "산화된 %s",
        f"item.{MOD}.waxed": "밀랍칠한 %s",
        f"message.{MOD}.picked": "전선을 골랐습니다. 이을 기기를 우클릭하세요.",
        f"message.{MOD}.pick_first": "먼저 맨손으로 전선을 우클릭해 고르세요.",
        f"message.{MOD}.not_touching": "고른 전선이 이 기기 바로 옆에 있어야 합니다.",
        f"message.{MOD}.wrong_side": "이쪽에는 전선을 이을 수 없습니다.",
        f"message.{MOD}.linked": "전선을 이었습니다.", f"message.{MOD}.unlinked": "전선을 끊었습니다.",
        f"message.{MOD}.input": "입력: 레드스톤 가루 → 전선", f"message.{MOD}.output": "출력: 전선 → 레드스톤 가루",
    }
    english = {
        f"block.{MOD}.copper_wire": "Copper Wire", f"block.{MOD}.terminal": "Terminal", f"block.{MOD}.copper_repeater": "Copper Repeater",
        f"item.{MOD}.oxidation.exposed": "Exposed %s", f"item.{MOD}.oxidation.weathered": "Weathered %s", f"item.{MOD}.oxidation.oxidized": "Oxidized %s",
        f"item.{MOD}.waxed": "Waxed %s",
        f"message.{MOD}.picked": "Wire selected. Right-click the device to link.",
        f"message.{MOD}.pick_first": "Right-click a wire with an empty hand first.",
        f"message.{MOD}.not_touching": "The selected wire must be right next to this device.",
        f"message.{MOD}.wrong_side": "A wire cannot be linked to this side.",
        f"message.{MOD}.linked": "Wire linked.", f"message.{MOD}.unlinked": "Wire unlinked.",
        f"message.{MOD}.input": "Input: redstone dust → wire", f"message.{MOD}.output": "Output: wire → redstone dust",
    }
    korean |= {
        f"message.{MOD}.linked_output": "출력 전선을 이었습니다.", f"message.{MOD}.linked_as": "전선을 이었습니다: %s",
        f"message.{MOD}.full_not": "NOT 소자에는 입력 전선을 하나만 이을 수 있습니다.", f"message.{MOD}.full_xor": "XOR 소자에는 입력 전선을 두 개까지만 이을 수 있습니다.",
        f"message.{MOD}.no_settings": "이 소자는 설정할 것이 없습니다.",
        f"gui.{MOD}.role.latch.first": "켜기", f"gui.{MOD}.role.latch.second": "끄기",
        f"gui.{MOD}.role.counter.first": "횟수 세기", f"gui.{MOD}.role.counter.second": "0으로 되돌리기",
        f"gui.{MOD}.seconds": "%s초", f"gui.{MOD}.times": "%s번", f"gui.{MOD}.counted": "지금 %s / %s",
        f"gui.{MOD}.timer_hint": "이 간격마다 0.1초 동안 켜집니다", f"gui.{MOD}.no_wires": "이어진 입력 전선이 없습니다",
        f"gui.{MOD}.side_and_face": "%s (%s)", f"gui.{MOD}.face.floor": "바닥", f"gui.{MOD}.face.ceiling": "천장",
    }
    english |= {
        f"message.{MOD}.linked_output": "Output wire linked.", f"message.{MOD}.linked_as": "Wire linked: %s",
        f"message.{MOD}.full_not": "A NOT gate takes only one input wire.", f"message.{MOD}.full_xor": "An XOR gate takes up to two input wires.",
        f"message.{MOD}.no_settings": "This gate has nothing to set.",
        f"gui.{MOD}.role.latch.first": "Set", f"gui.{MOD}.role.latch.second": "Reset",
        f"gui.{MOD}.role.counter.first": "Count", f"gui.{MOD}.role.counter.second": "Reset to 0",
        f"gui.{MOD}.seconds": "%s s", f"gui.{MOD}.times": "%s times", f"gui.{MOD}.counted": "Now %s / %s",
        f"gui.{MOD}.timer_hint": "Turns on for 0.1 s at this interval", f"gui.{MOD}.no_wires": "No input wires linked",
        f"gui.{MOD}.side_and_face": "%s (%s)", f"gui.{MOD}.face.floor": "floor", f"gui.{MOD}.face.ceiling": "ceiling",
    }
    for key, ko, en in (
        ("place", "%s (%s, %s, %s)", "%s (%s, %s, %s)"), ("wire_title", "%s %s칸", "%s, %s blocks"), ("wire_title_more", "%s %s칸, 더 이어짐", "%s, %s blocks, continues"), ("here", "우클릭한 곳", "Clicked here"), ("distance", "%s칸 거리", "%s blocks away"), ("input_and_output", "%s · %s", "%s · %s"), ("mixed_wire", "여러 가지 전선", "Mixed wires"),
        ("strength", "세기 %s", "Strength %s"), ("off", "꺼짐", "Off"),
        ("strength_range", "세기: 가장 센 곳 %s, 가장 약한 곳 %s", "Strength: strongest %s, weakest %s"),
        ("cut_off", "신호가 약해져 끊김: %s칸 중 %s칸에 닿지 않음", "Signal faded out: of %s blocks, %s get none"),
        ("rust", "산화: %s", "Rust: %s"), ("rust_safe", "산화: %s (녹 방지 %s칸)", "Rust: %s (%s protected)"),
        ("rust.unaffected", "없음 %s칸", "none %s"), ("rust.exposed", "약간 녹슴 %s칸", "exposed %s"),
        ("rust.weathered", "녹슴 %s칸", "weathered %s"), ("rust.oxidized", "완전히 산화 %s칸", "oxidized %s"),
        ("linked_devices", "직접 이은 기기 %s개", "Linked devices: %s"),
        ("linked_devices_unloaded", "직접 이은 기기 %s개, 불러오지 않은 곳까지 이어짐", "Linked devices: %s, continues into unloaded chunks"),
        ("inputs", "입력: %s", "Input: %s"), ("input_side", "%s %s", "%s %s"), ("input_role", "%s %s (%s)", "%s %s (%s)"),
        ("input_wire", "입력: 전선 %s", "Input: wire %s"), ("input_dust", "입력: 레드스톤 가루 %s", "Input: redstone dust %s"),
        ("no_input", "입력: 이은 전선 없음", "Input: no wire linked"),
        ("output", "출력: %s", "Output: %s"), ("output_unlinked", "출력: %s (이은 전선 없음)", "Output: %s (no wire linked)"),
        ("output_channel", "출력: 채널 %s에 %s", "Output: channel %s at %s"), ("input_channel", "입력: 채널 %s에서 %s", "Input: channel %s at %s"),
        ("radio_range", "무선 거리: %s칸 (안테나 %s개)", "Range: %s blocks (%s antennas)"),
        ("received_from", "거리: 송신기까지 %s칸 (%s, %s, %s), 최대 %s칸", "Distance: %s blocks to the transmitter (%s, %s, %s), up to %s"),
        ("no_station", "거리: 닿는 곳에 켜진 송신기 없음", "Distance: no active transmitter in range"),
        ("output_dust", "출력: 레드스톤 가루로 %s", "Output: %s to redstone dust"), ("interval", "간격: %s초", "Interval: %s s"),
        ("list_hint", "누르면 10초 동안 벽 너머로도 빛납니다", "Click one to see it glow through walls for 10 s"),
        ("list_hint_partial", "8칸 이내만 보이며, 더 이어짐. 누르면 10초 동안 빛납니다", "Showing 8 blocks along the wires; it continues. Click one to see it glow for 10 s"),
        ("nothing_linked", "이어진 전선이 없습니다", "No wires are linked"),
    ):
        korean[f"meter.{MOD}.{key}"] = ko
        english[f"meter.{MOD}.{key}"] = en
    korean |= {f"item.{MOD}.circuit_meter": "회로 측정기", f"message.{MOD}.nothing_to_measure": "전선이나 기기를 우클릭하세요."}
    english |= {f"item.{MOD}.circuit_meter": "Circuit Meter", f"message.{MOD}.nothing_to_measure": "Right-click a wire or a device."}
    for name, ko, en in (("transmitter", "송신기", "Transmitter"), ("receiver", "수신기", "Receiver")):
        korean[f"block.{MOD}.{name}"] = ko
        english[f"block.{MOD}.{name}"] = en
    for stage, ko, en in (("unaffected", "", ""), ("exposed", "약간 녹슨 ", "Exposed "), ("weathered", "녹슨 ", "Weathered "), ("oxidized", "산화된 ", "Oxidized ")):
        for wax, ko_wax, en_wax in (("", "", ""), ("waxed_", "밀랍칠한 ", "Waxed ")):
            korean[f"block.{MOD}.{wax}{antenna_name(stage)}"] = f"{ko_wax}{ko}안테나"
            english[f"block.{MOD}.{wax}{antenna_name(stage)}"] = f"{en_wax}{en}Antenna"
    korean |= {f"gui.{MOD}.channel": "채널 (0~255)", f"message.{MOD}.antenna_place": "안테나는 송신기 위에 4개까지 쌓을 수 있습니다."}
    english |= {f"gui.{MOD}.channel": "Channel (0-255)", f"message.{MOD}.antenna_place": "Antennas stack on top of a transmitter, up to 4."}
    for side, ko, en in (
        ("back", "뒤쪽", "Back"), ("left", "왼쪽", "Left"), ("right", "오른쪽", "Right"), ("top", "위쪽", "Top"), ("bottom", "아래쪽", "Bottom"),
        ("up", "위쪽", "Up"), ("down", "아래쪽", "Down"), ("north", "북쪽", "North"), ("south", "남쪽", "South"), ("west", "서쪽", "West"), ("east", "동쪽", "East"),
    ):
        korean[f"gui.{MOD}.side.{side}"] = ko
        english[f"gui.{MOD}.side.{side}"] = en
    for name, (ko, en, _, ko_text, en_text) in GATES.items():
        korean |= {f"block.{MOD}.{name}_gate": ko, f"block.{MOD}.{name}_gate_block": ko + " 블록", f"item.{MOD}.description.{name}": ko_text}
        english |= {f"block.{MOD}.{name}_gate": en, f"block.{MOD}.{name}_gate_block": en + " Block", f"item.{MOD}.description.{name}": en_text}
    for color, (ko, en, _) in COATS.items():
        korean[f"item.{MOD}.{color}_copper_wire"] = f"{ko} 피복 전선"
        english[f"item.{MOD}.{color}_copper_wire"] = f"{en} Coated Wire"
    write(ASSETS / "lang/ko_kr.json", korean)
    write(ASSETS / "lang/en_us.json", english)


if __name__ == "__main__":
    shutil.rmtree(OUT, ignore_errors=True)
    for step in (wire_textures, item_textures, meter_texture, terminal_textures, repeater_textures, gate_textures, radio_textures, side_textures, models, radio_models, recipes, names):
        step()
    print("만든 파일", sum(path.is_file() for path in OUT.rglob("*")), "개")
