"""요리 도구 10가지와 염전, 암염의 블록 그림과 모델. 그림은 옆에서 본 모습 그대로 적어, 상자를 놓은 자리에 맞춰 입힌다."""
import random
from types import SimpleNamespace

from PIL import Image, ImageDraw

from dish_forms import shades

SIDES = ("north", "east", "south", "west", "up", "down")


def box(low, high, texture="#side", rotation=None, **faces):
    """그림을 놓인 자리 그대로 입힌 상자. faces로 면마다 다른 그림을 쓴다."""
    (x0, y0, z0), (x1, y1, z1) = low, high
    uv = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
          "west": [z0, 16 - y1, z1, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    return {"from": list(low), "to": list(high), **({"rotation": rotation} if rotation else {}), "faces": {side: {"uv": uv[side], "texture": faces.get(side, texture)} for side in SIDES}}


class Face:
    """16x16 면 하나. 색은 어두운 0부터 밝은 5까지의 단계로 칠한다."""

    def __init__(self, color, seed, rough=0.4, contrast=0.7):
        self.random, self.contrast = random.Random(seed), contrast
        self.image = Image.new("RGBA", (16, 16))
        self.area(0, 0, 15, 15, color, rough)

    def tones(self, color):
        return shades(color, 6, self.contrast)

    def area(self, x0, y0, x1, y1, color, rough=0.4, level=3):
        tones = self.tones(color)
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                change = self.random.choice((-1, 1)) if self.random.random() < rough else 0
                self.image.putpixel((x, y), tones[max(0, min(5, level + change))])
        return self

    def line(self, x0, y0, x1, y1, color, level):
        ImageDraw.Draw(self.image).line([(x0, y0), (x1, y1)], fill=self.tones(color)[level])
        return self

    def frame(self, x0, y0, x1, y1, color, light=4, dark=1):
        """위와 왼쪽은 밝고 아래와 오른쪽은 어두운 테두리."""
        self.line(x0, y0, x1, y0, color, light).line(x0, y0, x0, y1, color, light)
        return self.line(x0, y1, x1, y1, color, dark).line(x1, y0, x1, y1, color, dark)

    def dots(self, spots, color, level):
        for x, y in spots:
            self.image.putpixel((x, y), self.tones(color)[level])
        return self


def grain(color, seed, planks=None):
    """나뭇결이 가로로 흐르는 면. planks는 널의 높이."""
    face = Face(color, seed, 0.15)
    for y in range(16):
        x = 0
        while x < 16:
            length = face.random.randint(3, 8)
            face.line(x, y, min(15, x + length - 1), y, color, face.random.choice((2, 3, 3, 4)))
            x += length
        if planks and y % planks == planks - 1:
            face.line(0, y, 15, y, color, 1)
    return face


def bricks(seed):
    face = Face("9c8a7c", seed, 0.3)
    for row in range(4):
        shift = 0 if row % 2 else -4
        for x in range(shift, 16, 8):
            for y in range(3):
                for i in range(7):
                    if 0 <= x + i < 16:
                        level = 4 if y == 0 else 2 if y == 2 or i == 6 else 3
                        face.dots([(x + i, row * 4 + y)], face.random.choice(("a8543a", "a8543a", "984830", "b46044")), level)
    return face


def oven_front(burning):
    face = bricks(9)
    # 아치 모양의 입구
    dark = "241a18"
    for y, (x0, x1) in enumerate([(5, 10), (4, 11), (3, 12), (3, 12), (3, 12), (3, 12), (3, 12)], 5):
        face.line(x0, y, x1, y, dark, 1 if y < 7 else 2)
    face.line(4, 4, 11, 4, "8c8480", 4).dots([(3, 5), (12, 5), (2, 6), (13, 6)], "8c8480", 3)
    for y in range(7, 12):
        face.dots([(2, y), (13, y)], "8c8480", 2)
    face.line(2, 12, 13, 12, "8c8480", 4).line(2, 13, 13, 13, "8c8480", 1)
    if burning:
        flames = {7: (6, 10), 8: (5, 6, 9, 10), 9: (4, 5, 6, 8, 9, 10, 11), 10: range(4, 12), 11: range(3, 13)}
        for y, xs in flames.items():
            for x in xs:
                hot = 5 <= x <= 10 and y >= 10
                face.dots([(x, y)], "f8d048" if hot else "f08020", 4 if hot else 3)
    else:
        for x in range(4, 12, 2):
            face.line(x, 9, x, 11, "50484a", 3)
        face.line(3, 9, 12, 9, "50484a", 4)
    return face


def cabinet_front():
    """병이 놓인 선반."""
    face = grain("a4763e", 11, 5)
    face.area(2, 6, 13, 14, "4a3018", 0.2, 2)
    face.frame(1, 5, 14, 15, "7c5428", 3, 1)
    for x, color in ((3, "6aa04c"), (6, "c8402c"), (9, "e8b040"), (12, "7c4c9c")):
        face.line(x, 8, x, 9, "d8c8a8", 3).area(x - (x == 12), 10, x + (x < 12), 13, color, 0.2, 3)
        face.dots([(x - (x == 12), 10)], color, 5)
    return face.line(2, 14, 13, 14, "7c5428", 4)


def pattern(face, color, rows, level):
    """글자로 적은 무늬."""
    for y, row in rows.items():
        face.dots([(x, y) for x, char in enumerate(row) if char == "#"], color, level)
    return face


def images():
    wood, dark_wood, iron, stone, copper, bamboo, clay = "c4925a", "8a5f34", "46464e", "9a9a96", "cc7440", "dcbc70", "7a4a2c"
    board = grain(wood, 1).frame(1, 3, 14, 12, wood, 5, 1).frame(2, 4, 13, 11, wood, 2, 4)
    board.area(6, 1, 9, 2, wood, 0.2).dots([(7, 1), (8, 1)], "3c2814", 1)
    pan_inside = Face(iron, 2, 0.25).frame(4, 4, 11, 11, iron, 2, 4).dots([(5, 6), (6, 5), (6, 6), (5, 7)], iron, 5)
    pan_side = Face(iron, 3, 0.2).line(0, 13, 15, 13, iron, 5).line(0, 15, 15, 15, iron, 1)
    pot = Face(copper, 5, 0.25).line(0, 7, 15, 7, copper, 5).line(0, 8, 15, 8, copper, 2).line(0, 15, 15, 15, copper, 1).line(0, 14, 15, 14, copper, 2)
    pot.line(4, 9, 4, 13, copper, 5).line(5, 9, 5, 12, copper, 4).line(12, 9, 12, 14, copper, 2).line(13, 8, 13, 15, copper, 1).line(2, 9, 2, 14, copper, 2)
    lid = Face(copper, 6, 0.2).frame(3, 3, 12, 12, copper, 5, 1).frame(5, 5, 10, 10, copper, 2, 4)
    slats = Face(bamboo, 7, 0.15)
    for x in range(1, 16, 2):
        slats.line(x, 0, x, 15, bamboo, 2)
    for top in (6, 11):
        slats.line(0, top, 15, top, "b88c44", 4).line(0, top + 4, 15, top + 4, "b88c44", 1)
    weave = Face(bamboo, 8, 0.1)
    for y in range(16):
        for x in range(16):
            across = (x // 2 + y // 2) % 2
            weave.dots([(x, y)], bamboo, (4 if y % 2 == 0 else 2) if across else (3 if x % 2 == 0 else 2))
    weave.frame(2, 2, 13, 13, "b88c44", 4, 1)
    mortar = Face(stone, 3, 0.55).line(0, 8, 15, 8, stone, 5).line(0, 9, 15, 9, stone, 2)
    mortar = pattern(mortar, stone, {11: ".#.##.#.##.#.##.", 12: "..#..#..#..#..#."}, 1)
    slab = Face("5e5854", 10, 0.5).frame(0, 0, 15, 15, "5e5854", 4, 1).frame(4, 4, 11, 11, "5e5854", 1, 4).area(5, 5, 10, 10, "2a2422", 0.3, 2)
    counter = Face("dcd4c4", 12, 0.35).frame(0, 0, 15, 15, "dcd4c4", 5, 2)
    ceramic = Face("e8ecf0", 13, 0.1).line(0, 3, 15, 3, "4a78b8", 3).line(0, 6, 15, 6, "4a78b8", 3)
    pottery = Face(clay, 14, 0.25).line(0, 5, 15, 5, clay, 5).line(0, 6, 15, 6, clay, 2)
    pottery.line(4, 3, 4, 13, clay, 5).line(5, 4, 5, 12, clay, 4).line(12, 3, 12, 14, clay, 2).line(13, 3, 13, 15, clay, 1)
    # 옹기에 손가락으로 그린 물결무늬
    pottery = pattern(pottery, clay, {8: "..##....##....##", 9: ".#..#..#..#..#..", 10: "#....##....##..."}, 5)
    crock_lid = Face(clay, 15, 0.25).frame(3, 3, 12, 12, clay, 5, 1).frame(5, 5, 10, 10, clay, 2, 4)
    beam = grain("7c5230", 22).frame(0, 0, 15, 15, "7c5230", 4, 1)
    press_barrel = grain("a4703c", 23)
    for x in range(1, 16, 3):
        press_barrel.line(x, 0, x, 15, "a4703c", 1)
    for y in (4, 12):
        press_barrel.line(0, y, 15, y, iron, 4).line(0, y + 1, 15, y + 1, iron, 2)
    fryer = Face("8c9298", 26, 0.15).line(0, 6, 15, 6, "8c9298", 5).line(0, 7, 15, 7, "8c9298", 2).line(0, 15, 15, 15, "8c9298", 1)
    fryer.area(4, 9, 11, 13, "8c9298", 0.1, 2).frame(4, 9, 11, 13, "8c9298", 1, 4).line(5, 11, 7, 11, "e08c28", 4)
    frying = Face("e0a428", 27, 0.3).dots([(4, 5), (9, 4), (11, 9), (6, 10), (8, 7)], "f8dc80", 5)
    # 튀김 바구니의 철망
    basket = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x % 2 == 0 or y % 2 == 0:
                basket.putpixel((x, y), (0xc8, 0xcc, 0xd4, 255) if y % 2 == 0 else (0x90, 0x96, 0xa0, 255))
    screw = Face(iron, 24, 0.1)
    for y in range(0, 16, 2):
        screw.line(0, y, 15, y, iron, 5)
    return {
        "oil_press": {"side": beam, "barrel": press_barrel, "screw": screw, "oil": Face("e8b828", 25, 0.2).frame(5, 5, 10, 10, "e8b828", 5, 4)},
        "fryer": {"side": fryer, "oil": frying, "basket": SimpleNamespace(image=basket), "handle": Face("2c2c30", 28, 0.2)},
        "cutting_board": {"side": grain("b07e48", 16), "top": board},
        "frying_pan": {"side": pan_side, "inside": pan_inside, "handle": grain(dark_wood, 17)},
        "mortar": {"side": mortar, "inside": Face("7c7c7a", 18, 0.4), "wood": grain(dark_wood, 4)},
        "cooking_pot": {"side": pot, "lid": lid, "handle": Face(iron, 19, 0.2)},
        "steamer": {"side": slats, "lid": weave},
        "oven": {"side": bricks(9), "front": oven_front(False), "front_on": oven_front(True), "top": slab},
        "drink_station": {"side": grain("a4763e", 20, 5), "front": cabinet_front(), "top": counter, "jug": ceramic, "tea": Face("c8702c", 21, 0.2)},
        "fermenter": {"side": pottery, "lid": crock_lid},
    }


TILT = {"origin": [8, 3, 8], "axis": "z", "angle": -22.5}
BOXES = {
    "oil_press": [box((1, 0, 1), (15, 2, 15)), box((4, 2, 4), (12, 8, 12), "#barrel", up="#oil"), box((1, 2, 6), (3, 14, 10)), box((13, 2, 6), (15, 14, 10)), box((1, 14, 6), (15, 16, 10)),
                  box((7, 9, 7), (9, 14, 9), "#screw"), box((5, 8, 5), (11, 9, 11))],
    "fryer": [box((1, 0, 1), (15, 1, 15)), box((1, 1, 1), (15, 10, 2)), box((1, 1, 14), (15, 10, 15)), box((1, 1, 2), (2, 10, 14)), box((14, 1, 2), (15, 10, 14)),
              box((2, 1, 2), (14, 8, 14), "#oil"), box((4, 7, 4), (12, 11, 5), "#basket"), box((4, 7, 11), (12, 11, 12), "#basket"), box((4, 7, 5), (5, 11, 11), "#basket"), box((11, 7, 5), (12, 11, 11), "#basket"),
              box((7, 11, 0), (9, 12, 5), "#handle")],
    "cutting_board": [box((1, 0, 3), (15, 1, 13), up="#top"), box((6, 0, 1), (10, 1, 3), up="#top")],
    "frying_pan": [box((3, 0, 3), (13, 1, 13), up="#inside"), box((3, 1, 3), (13, 3, 4)), box((3, 1, 12), (13, 3, 13)), box((3, 1, 4), (4, 3, 12)), box((12, 1, 4), (13, 3, 12)), box((7, 1, 13), (9, 2, 16), "#handle")],
    "mortar": [box((4, 0, 4), (12, 1, 12)), box((5, 1, 5), (11, 3, 11), up="#inside"), box((3, 3, 3), (13, 8, 5), south="#inside"), box((3, 3, 11), (13, 8, 13), north="#inside"),
               box((3, 3, 5), (5, 8, 11), east="#inside"), box((11, 3, 5), (13, 8, 11), west="#inside"), box((7, 3, 7), (9, 13, 9), "#wood", TILT)],
    "cooking_pot": [box((2, 0, 2), (14, 9, 14), up="#lid"), box((3, 9, 3), (13, 10, 13), up="#lid"), box((7, 10, 7), (9, 12, 9), "#handle"), box((0, 6, 6), (2, 7, 10), "#handle"), box((14, 6, 6), (16, 7, 10), "#handle")],
    "steamer": [box((1, 0, 1), (15, 5, 15)), box((1, 5, 1), (15, 10, 15), up="#lid"), box((2, 10, 2), (14, 11, 14), "#lid"), box((6, 11, 6), (10, 12, 10), "#lid")],
    "oven": None,
    "drink_station": [box((0, 0, 0), (16, 10, 16), north="#front"), box((0, 10, 0), (16, 11, 16), "#top"),
                      box((9, 11, 8), (14, 16, 13), "#jug"), box((14, 12, 10), (15, 15, 11), "#jug"), box((3, 11, 4), (6, 14, 7), "#jug", up="#tea"), box((3, 11, 10), (6, 14, 13), "#jug", up="#tea")],
    "fermenter": [box((4, 0, 4), (12, 1, 12)), box((2, 1, 2), (14, 11, 14)), box((3, 11, 3), (13, 13, 13)), box((2, 13, 2), (14, 14, 14), "#lid"), box((5, 14, 5), (11, 15, 11), "#lid"), box((7, 15, 7), (9, 16, 9), "#lid")],
}


# 돌에 박힌 소금 결정. 소금은 네모난 결정이라 다른 광물의 울퉁불퉁한 덩어리와 구별된다
ROCK_SALT = """
................
...ddd.....ddd..
..dWWld...dWlsd.
..dWlsddd.dllsd.
..dlssWlsd.ddd..
...dddlssd......
......ddd...dd..
.ddd.......dWld.
dWWld.ddd..dlsd.
dWlsddWWld..dd..
dlssddWlsd......
.ddd.dlssddd....
......dddWWld...
..dd....dWlsd...
.dWld...dlssd...
.dlsd....ddd....
"""


def rock_salt():
    """바닐라 돌 위에 덧씌우는 그림. 결정만 있고 나머지는 비어 있다."""
    colors = {"W": "f2eae6", "l": "dccec8", "s": "bca8a0", "d": "605856"}
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ROCK_SALT.split()):
        for x, char in enumerate(row):
            if char != ".":
                image.putpixel((x, y), (*bytes.fromhex(colors[char]), 255))
    return image


def salt_block():
    """소금을 뭉친 블록. 눈에 튀지 않게 옅은 분홍빛 회색 바탕에 큰 결정이 박혀 있다."""
    face = Face("d8c8c2", 31, 0.35, 0.35)
    for x, y, size in ((1, 1, 4), (8, 2, 5), (3, 8, 5), (10, 9, 4)):
        face.frame(x, y, x + size, y + size, "d8c8c2", 4, 1).area(x + 1, y + 1, x + size - 1, y + size - 1, "e4dad5", 0.4)
    return face.image


def bamboo_shoot():
    """땅에서 솟은 죽순의 한 면. 끝이 뾰족한 갈색 껍질이 겹치고, 맨 위만 푸르다."""
    colors = {"T": "dcc48c", "t": "bc9c60", "a": "b48850", "b": "946838", "c": "6c4824", "d": "4c3018", "G": "94c454", "g": "5c8c34", "h": "3c6424"}
    rows = """
        ................
        ................
        .......GG.......
        .......Gg.......
        .......Gh.......
        ......GGgh......
        ......agcc......
        ......aabc......
        ......abbcc.....
        .....caabbd.....
        .....aaabbc.....
        .....abaabbc....
        ....caabaabd....
        ....aaabbabc....
        ....baaaabbc....
        ....TTTtTttt....""".split()
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char != ".":
                image.putpixel((x, y), (*(int(colors[char][k:k + 2], 16) for k in (0, 2, 4)), 255))
    return image


# 껍질 네 장이 바닥에서 안쪽으로 기울어 꼭대기에서 만난다
SHOOT_LEAN = 15
SHOOT_BOXES = [
    {
        "from": low, "to": high, "rotation": {"origin": [8 if axis == "x" else at, 0, at if axis == "x" else 8], "axis": axis, "angle": angle},
        "faces": {side: {"uv": [0, 2, 16, 16], "texture": "#side"} for side in sides},
    }
    for low, high, axis, at, angle, sides in (
        ([0, 0, 4.2], [16, 14, 4.2], "x", 4.2, SHOOT_LEAN, ("north", "south")), ([0, 0, 11.8], [16, 14, 11.8], "x", 11.8, -SHOOT_LEAN, ("north", "south")),
        ([4.2, 0, 0], [4.2, 14, 16], "z", 4.2, -SHOOT_LEAN, ("west", "east")), ([11.8, 0, 0], [11.8, 14, 16], "z", 11.8, SHOOT_LEAN, ("west", "east")),
    )
]


def salt_pan():
    """염전의 나무 틀, 바닥, 그리고 마르는 단계 1~4의 윗면."""
    water = Face("4c90d0", 32, 0.2).dots([(4, 5), (5, 5), (10, 9), (11, 9)], "a8d4f8", 4)
    brine = Face("88c0dc", 33, 0.3).dots([(3, 4), (12, 5), (6, 11), (10, 12)], "ffffff", 5)
    crust = Face("b8dce8", 34, 0.4)
    crust.dots([(x, y) for x in range(2, 14) for y in range(2, 14) if (x * 7 + y * 5) % 4 == 0], "ffffff", 5)
    salt = Face("e8eef4", 35, 0.5, 0.35)
    for x, y in ((4, 5), (10, 4), (7, 10), (12, 11)):
        salt.area(x - 1, y - 1, x + 1, y, "ffffff", 0, 5).line(x - 1, y + 1, x + 1, y + 1, "b8c4d4", 3)
    return {"side": grain("9c6c3c", 36, 4).image, "floor": Face("8c7c6c", 37, 0.4).image, **{f"stage{i}": face.image for i, face in enumerate((water, brine, crust, salt), 1)}}


SALT_PAN = salt_pan()
PAN_BOXES = [box((0, 0, 0), (16, 2, 16), up="#floor"), box((0, 2, 0), (16, 4, 1)), box((0, 2, 15), (16, 4, 16)), box((0, 2, 1), (1, 4, 15)), box((15, 2, 1), (16, 4, 15))]
TEXTURES = {name: {part: face.image for part, face in faces.items()} for name, faces in images().items()}
