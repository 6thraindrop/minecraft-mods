"""떼로 다니는 것과 그것을 잡는 도구의 그림. 한 마리가 아주 작은 멸치와 까나리, 젓새우는 여러 마리를 한 칸에 그린다."""
import math
import random

from PIL import Image

from fish_art import rgb, shade

SIZE = 16
# 등, 옆, 배
SILVER = {"anchovy": ("3c6488", "b8ccdc", "f4f8fc"), "sand_lance": ("4c7060", "b8ccb4", "f4f4e4")}
DRIED = {"anchovy": ("786440", "d0bc88", "f0e4bc"), "sand_lance": ("70583c", "c0a070", "e8d0a0")}


def little_fish(places, colors):
    """작은 물고기 여럿. 자리는 머리의 (x, y), 몸길이, 꼬리로 갈 때 위로 가는 정도(1이면 대각선)다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    back, side, belly = (rgb(c) for c in colors)
    for x, y, long, slope in places:
        body = {}
        for i in range(long):
            cx, cy = x + i, round(y - i * slope)
            body[cx, cy] = side
            if 0 < i < long - 2:
                body[cx, cy - 1] = back
                body.setdefault((cx, cy + 1), belly)
        # 갈라진 꼬리
        tx, ty = x + long, round(y - long * slope)
        body[tx, ty - 1] = body[tx, ty + 1] = back
        body[x + 1, round(y - slope)] = (16, 16, 20)
        edge = {}
        for a, b in body:
            for n in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if n not in body:
                    edge[n] = shade(back, -.5)
        for part in (edge, body):
            for (a, b), color in part.items():
                if 0 <= a < SIZE and 0 <= b < SIZE:
                    out.putpixel((a, b), (*color, 255))
    return out


def shrimps(places, colors):
    """등이 굽은 작은 새우 여럿. 자리는 왼쪽 위, 뒤집을지다."""
    shape = """
..lll...
.lmmml..
kmmsmml.
.w.w.mm.
w.w..sm.
....tt..""".split()
    out = Image.new("RGBA", (SIZE, SIZE))
    for x, y, flip in places:
        cells = {(x + (7 - i if flip else i), y + j): letter for j, row in enumerate(shape) for i, letter in enumerate(row) if letter != "."}
        for (a, b), letter in list(cells.items()):
            if letter == "w":
                continue
            for n in ((a + 1, b), (a - 1, b), (a, b - 1)):
                if n not in cells and 0 <= n[0] < SIZE and 0 <= n[1] < SIZE:
                    out.putpixel(n, (*shade(rgb(colors["s"]), -.55), 255))
        for (a, b), letter in cells.items():
            if 0 <= a < SIZE and 0 <= b < SIZE:
                out.putpixel((a, b), (*rgb(colors[letter]), 255))
    return out


KRILL = {"l": "fcc4b0", "m": "f08c78", "s": "c84c44", "k": "101014", "w": "d87868", "t": "e06050"}
PASTE_SHRIMP = {"l": "fcf0ec", "m": "f0ccc4", "s": "d89c98", "k": "20181c", "w": "d8b0a8", "t": "e88c84"}
DRY_KRILL = {"l": "f8a868", "m": "e07038", "s": "a84020", "k": "181010", "w": "b86838", "t": "c04c24"}
DRY_SHRIMP = {"l": "fcdcb0", "m": "f0b478", "s": "c88048", "k": "20140c", "w": "c89060", "t": "d87848"}


def roe():
    """잘디잔 주황색 알을 소복하게 쌓은 것. 알 하나가 한 픽셀이고, 몇 알은 옆에 흩어져 있다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    put = lambda x, y, c: out.putpixel((x, y), (*rgb(c), 255))
    # 줄마다의 왼쪽 끝과 오른쪽 끝
    heap = {4: (7, 8), 5: (5, 10), 6: (4, 11), 7: (3, 12), 8: (3, 13), 9: (2, 13), 10: (2, 13), 11: (3, 12)}
    for y, (left, right) in heap.items():
        for x in range(left, right + 1):
            lit = x + y * 1.4 < 17
            if x in (left, right) or y == 11:
                put(x, y, "c8641c")
            elif (x + y) % 2:
                put(x, y, "ffc468" if lit else "ffa63c")
            else:
                put(x, y, "f89434" if lit else "e47c20")
    for x, y in ((1, 12), (4, 13), (14, 11), (11, 13), (7, 12)):
        put(x, y, "f08c2c")
    return out


def dip_net():
    """나무 자루 끝의 둥근 테에 그물이 달렸다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    put = lambda x, y, c: 0 <= x < SIZE and 0 <= y < SIZE and out.putpixel((x, y), (*rgb(c), 255))
    for i in range(8):
        put(1 + i, 14 - i, "a87c44" if i % 2 else "8c6434")
        put(2 + i, 14 - i, "4c3418")
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - 10, y - 5.5)
            if r < 4.6 and (x + y) % 3 == 0 or r < 4.6 and (x - y) % 3 == 0:
                put(x, y, "e8e4d4" if x + y < 15 else "b8b4a4")
            elif 4.6 <= r < 5.5:
                put(x, y, "b08c58" if x + y < 15 else "6c4c28")
    return out


def casting_net():
    """추를 단 그물을 한 손에 모아 쥔 모습."""
    out = Image.new("RGBA", (SIZE, SIZE))
    put = lambda x, y, c: 0 <= x < SIZE and 0 <= y < SIZE and out.putpixel((x, y), (*rgb(c), 255))
    for y in range(3, 13):
        half = 1 + (y - 3) * .62
        for x in range(SIZE):
            d = x - 7.5
            if abs(d) <= half:
                edge = abs(d) > half - 1
                fold = round(d / half * 3)
                put(x, y, "7c7050" if edge else ("f0ead0" if fold % 2 else "c4b88c") if (x + y) % 3 else "9c8c60")
    for x in range(1, 15, 2):
        put(x, 13, "9c9ca4")
        put(x, 14, "54545c")
        put(x + 1, 13, "6c6c74")
    for x, y in ((7, 2), (8, 1), (9, 1), (10, 2), (8, 2)):
        put(x, y, "a88454")
    put(7, 3, "80603c")
    put(8, 3, "80603c")
    return out


def casting_net_open():
    """날아가며 둥글게 펼쳐진 그물. 거미줄처럼 줄 여덟 가닥에 둥근 줄이 걸리고 가장자리에 추가 달렸다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            light = dx + dy < 0
            if 7.2 <= r < 8.1:
                out.putpixel((x, y), (*rgb("5c5c64" if (x + y) % 3 == 0 else "b8a878"), 255))
            elif r < 7.2 and (dx == -.5 or dy == -.5 or dx == dy or dx == -dy or 3.9 <= r < 4.8):
                out.putpixel((x, y), (*rgb("f0e8cc" if light else "ccc098"), 255))
    return out


def mesh(x, y):
    """비스듬한 그물눈."""
    return "d0c49c" if (x + y) % 4 == 0 else "a89c74" if (x - y) % 4 == 0 else None


def fishing_net():
    out = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            if color := mesh(x, y):
                out.putpixel((x, y), (*rgb(color), 255))
    return out


def fishing_net_item():
    out = Image.new("RGBA", (SIZE, SIZE))
    put = lambda x, y, c: out.putpixel((x, y), (*rgb(c), 255))
    for y in range(4, 14):
        for x in range(1, 15):
            edge = x in (1, 14) or y == 13
            if edge or mesh(x, y):
                put(x, y, "80704c" if edge else mesh(x, y))
    for x in range(1, 15):
        put(x, 3, "b89864")
    for x in (1, 6, 11):
        for a in range(3):
            put(x + a, 2, "f49050")
            put(x + a, 3, "e06c28")
            put(x + a, 4, "9c4010")
    for x in (2, 5, 8, 11, 13):
        put(x, 14, "54545c")
    return out


# 그물에 걸리는 자리: 머리의 (x, y), 오른쪽을 보는지
CAUGHT = ((2, 4, 0), (9, 11, 1), (8, 2, 1), (1, 12, 0), (9, 7, 0), (3, 8, 1))


def caught(fill):
    """그물에 걸린 작은 물고기들. 한 단계마다 두 마리씩 는다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    for x, y, right in CAUGHT[:fill * 2]:
        for i in range(6):
            a = x + (5 - i if right else i)
            for b, color in ((y, "486c90" if i else "7c94a8"), (y + 1, "e4ecf4")) if i < 5 else ((y - 1, "486c90"), (y + 2, "486c90")):
                if 0 <= a < SIZE and 0 <= b < SIZE:
                    out.putpixel((a, b), (*rgb("101418" if i == 1 and b == y else color), 255))
    return out


STRAWS = ("e8c860", "d0a83c", "b48828", "f4e08c", "946c1c")


def straw(part):
    """짚단의 윗면과 옆면, 아래로 늘어진 짚."""
    out, draw = Image.new("RGBA", (SIZE, SIZE)), random.Random(part)
    for x in range(SIZE):
        long = SIZE if part != "strands" else draw.randint(3, 9) if x % 3 != 1 else 0
        line = [draw.choice(STRAWS) for _ in range(6)]
        for y in range(long):
            color = line[(y + x) // 3 % 6]
            if part != "strands" and y in (4, 5, 11, 12):
                color = "8c5c30" if y in (5, 12) else "b07c48"
            out.putpixel((x, y), (*rgb(color), 255))
    return out


def eggs(fill):
    """짚 가닥을 따라 한 줄로 붙은 잔 알. 고르게 흩어져 있고 단계마다 줄이 는다."""
    out, draw = Image.new("RGBA", (SIZE, SIZE)), random.Random(3)
    rows = [[(1 + i * 2 + draw.randrange(2), 1 + j * 5 + draw.randrange(2)) for i in range(7)] for j in range(3)]
    for row in rows:
        draw.shuffle(row)
    # 줄마다 똑같이 는다. 옆면에는 윗줄만 보인다
    for x, y in (place for row in rows for place in row[:(2, 4, 7)[fill - 1]]):
        for i in range(3):
            if y + i < SIZE:
                out.putpixel((x, y + i), (*rgb("ff9c30" if i % 2 else "f07818"), 255))
    return out


def straw_item():
    """가운데를 묶은 짚 한 단."""
    out, draw = Image.new("RGBA", (SIZE, SIZE)), random.Random(2)
    body = {}
    for i in range(-7, 8):
        half = 2.2 + abs(i) * .38
        for k in range(-5, 6):
            if abs(k) <= half + draw.random() * .6 - .3:
                x, y = round(7.5 + (i + k) * .7071), round(7.5 - (i - k) * .7071)
                color = "8c5c30" if i in (0, 1) else STRAWS[(k * 2 + i // 3) % 5]
                for a in (0, 1):
                    if 0 <= x + a < SIZE and 0 <= y < SIZE:
                        body[x + a, y] = color
    for (x, y), color in body.items():
        rim = any((x + a, y + b) not in body for a, b in ((1, 0), (0, 1)))
        out.putpixel((x, y), (*(shade(rgb(color), -.4) if rim else rgb(color)), 255))
    return out


# 말린 것은 날것과 같은 수로 그린다
DRAWN = {
    "anchovy": lambda: little_fish(((1, 6, 7, .5), (6, 9, 7, .5), (2, 13, 7, .5)), SILVER["anchovy"]),
    "sand_lance": lambda: little_fish(((1, 9, 12, .6), (2, 14, 12, .6)), SILVER["sand_lance"]),
    "krill": lambda: shrimps(((0, 1, False), (7, 8, True)), KRILL),
    "paste_shrimp": lambda: shrimps(((0, 0, False), (8, 4, True), (1, 9, False)), PASTE_SHRIMP),
    "dried_anchovy": lambda: little_fish(((2, 4, 7, .3), (7, 8, 7, 0), (1, 13, 7, .15)), DRIED["anchovy"]),
    "dried_sand_lance": lambda: little_fish(((1, 7, 12, .3), (2, 12, 12, .1)), DRIED["sand_lance"]),
    "dried_krill": lambda: shrimps(((1, 1, True), (7, 8, False)), DRY_KRILL),
    "dried_paste_shrimp": lambda: shrimps(((1, 0, True), (8, 5, False), (0, 9, True)), DRY_SHRIMP),
    "flying_fish_roe": roe, "dip_net": dip_net, "casting_net": casting_net, "casting_net_open": casting_net_open,
    "fishing_net": fishing_net_item, "spawning_straw": straw_item,
}


def draw(name):
    return DRAWN[name]()
