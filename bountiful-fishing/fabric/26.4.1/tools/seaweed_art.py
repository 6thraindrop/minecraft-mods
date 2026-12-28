"""해초의 그림. plant는 바다에서 자라는 모습(자란 정도마다 하나), hanging과 cover는 양식하는 모습, item은 손에 드는 날것과 말린 것이다."""
import math
import random

from PIL import Image

from fish_art import rgb, shade
from seafood_art import Canvas

SIZE = 16
# 자란 정도마다의 키
HEIGHTS = (5, 10, 16)
# 어두운 색에서 밝은 색까지
COLORS = {
    "wakame": ("2c3c14", "48601c", "688428", "94a844"),
    "agar_weed": ("50142c", "842440", "b43c54", "dc7478"),
    "laver": ("241428", "402444", "643c64", "94648c"),
    "hijiki": ("34280c", "5c4814", "88701c", "b89c38"),
    "sea_lettuce": ("1c6420", "309030", "58bc3c", "a0e464"),
    "maesaengi": ("082c1c", "0c4828", "186c38", "38944c"),
    # 바닐라 켈프의 색
    "kelp": ("475719", "50712d", "5c8332", "59ab30"),
}
# 양식하는 해초가 아래로 늘어지는 길이. 밧줄에서는 아래 칸까지, 발에서는 한 칸 안에서 늘어진다
ROPE_LENGTHS = (8, 17, 28)
NET_LENGTHS = (4, 8, 13)


class Grid(dict):
    """바닥에서 위로 자라는 그림. (0, 0)은 왼쪽 아래다."""
    tall = SIZE

    def put(self, x, y, color):
        x, y = round(x), round(y)
        if 0 <= x < SIZE and 0 <= y < self.tall:
            self[x, y] = color

    def image(self):
        out = Image.new("RGBA", (SIZE, self.tall))
        for (x, y), color in self.items():
            out.putpixel((x, self.tall - 1 - y), (*rgb(color), 255))
        return out


def wakame(grid, height, colors):
    """가운데 줄기 양쪽으로 깃처럼 갈라진 넓은 잎."""
    dark, middle, light, bright = colors
    for x, share, phase in ((3.5, .8, 0), (11.5, 1, 2)):
        top = height * share
        for y in range(round(top)):
            sway = 1.1 * math.sin(y * .45 + phase)
            wide = (3 if (y + phase) % 4 in (1, 2) else 1) if 1 < y < top - 2 else 0
            for d in range(-wide, wide + 1):
                grid.put(x + sway + d, y - (abs(d) == 3), dark if abs(d) == wide and wide else middle if d > 0 else light)
            grid.put(x + sway, y, bright)


def branches(grid, x, y, angle, length, depth, colors):
    for i in range(round(length)):
        grid.put(x, y, colors[min(3, 3 - depth + (i > length / 2))] if depth < 3 else colors[1])
        x, y = x + math.sin(angle), y + math.cos(angle)
    if depth:
        for turn in (-.62, .5):
            branches(grid, x, y, angle + turn, length * .72, depth - 1, colors)


def agar_weed(grid, height, colors):
    """가늘게 여러 번 갈라지는 붉은 덤불."""
    for x, angle, share in ((2.5, -.1, .7), (5, -.3, .95), (8, .05, 1), (11, .3, .95), (13.5, .1, .65)):
        branches(grid, x, 0, angle, height * share * .36, 3 if height > 6 else 2, colors)


def blades(grid, height, colors, places, frill):
    """가장자리가 주름진 넓은 잎."""
    dark, middle, light, bright = colors
    for x, share, half, lean in places:
        top = round(height * share)
        for y in range(top):
            t = y / max(top - 1, 1)
            wide = half * math.sin(math.pi * min(1, .16 + t * .8)) ** .7 + frill * math.sin(y * 2.1 + x)
            middle_x = x + lean * t * t * 3
            for i in range(math.floor(middle_x - wide), math.ceil(middle_x + wide) + 1):
                d = (i - middle_x) / max(wide, .6)
                if abs(d) <= 1.15:
                    grid.put(i, y, dark if d > .75 else bright if d < -.7 and y % 3 else light if (i + y // 2) % 4 == 0 else middle)


def laver(grid, height, colors):
    blades(grid, height, colors, ((4, .75, 2.3, -.5), (12, .85, 2.3, .5), (8, 1, 2.6, .1)), .5)


def sea_lettuce(grid, height, colors):
    blades(grid, height * .9, colors, ((3, .7, 2.4, -.4), (13, .75, 2.3, .4), (8, 1, 3.2, .2)), .9)


def hijiki(grid, height, colors):
    """통통한 알갱이 같은 잎이 줄기에 번갈아 달린다."""
    dark, middle, light, bright = colors
    for x, share, lean in ((3, .75, -1), (8, 1, .4), (13, .85, 1)):
        top = round(height * share)
        for y in range(top):
            middle_x = x + lean * y / 9
            grid.put(middle_x, y, dark)
            if y % 3 == 1:
                side = 1 if y // 3 % 2 else -1
                for i, color in ((1, middle), (2, light)):
                    grid.put(middle_x + side * i, y + 1, color)
                    grid.put(middle_x - side * i, y, color)
                grid.put(middle_x + side * 2, y + 2, bright)
        grid.put(x + lean * top / 9, top - 1, bright)


def maesaengi(grid, height, colors):
    """머리카락처럼 가는 실이 빽빽하다."""
    draw = random.Random(7)
    for x in range(1, 15):
        phase, top = draw.random() * 6, height * (.6 + .4 * draw.random())
        color = colors[(x * 5 + 1) % 4]
        for y in range(round(top)):
            grid.put(x + .9 * math.sin(y * .5 + phase) * y / 8, y, color)


def kelp(grid, height, colors):
    """가운데가 도톰하고 가장자리가 물결치는 긴 띠."""
    dark, middle, light, bright = colors
    for x, share, phase in ((2.5, .78, 0), (13, .86, 3), (7.6, 1, 1.5)):
        top = round(height * share)
        for y in range(top):
            middle_x = x + .9 * math.sin(y * .28 + phase)
            wide = (1 if y < 2 or y > top - 3 else 2) + (1 if y % 5 in (1, 2) and 3 < y < top - 4 else 0)
            for d in range(-wide, wide + 1):
                grid.put(middle_x + d, y, bright if d == 0 else dark if d == wide else light if d < 0 else middle)


PLANTS = {"kelp": kelp, "wakame": wakame, "agar_weed": agar_weed, "laver": laver, "sea_lettuce": sea_lettuce, "hijiki": hijiki, "maesaengi": maesaengi}


def plant(name, age):
    grid = Grid()
    PLANTS[name](grid, HEIGHTS[age], COLORS[name])
    return grid.image()


# --- 양식 ---


def hanging(name, age, on_rope):
    """밧줄이나 발에 매달려 아래로 자라는 모습. 밧줄의 그림은 두 칸 길이다."""
    grid = Grid()
    grid.tall = SIZE * 2 if on_rope else SIZE
    PLANTS[name](grid, (ROPE_LENGTHS if on_rope else NET_LENGTHS)[age], COLORS[name])
    return grid.image().transpose(Image.Transpose.FLIP_TOP_BOTTOM)


def cover(name, age):
    """발 위를 덮은 해초를 위에서 본 모습. 자랄수록 그물눈이 메워진다."""
    out, draw = Image.new("RGBA", (SIZE, SIZE)), random.Random(name)
    for _ in range((14, 34, 80)[age]):
        # 그물의 줄에서부터 번진다
        along, line = draw.randrange(SIZE), draw.randrange(4) * 4 + 1
        x, y = (along, line) if draw.random() < .5 else (line, along)
        color = draw.choice(COLORS[name][1:])
        for a, b in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0))[:2 + age + draw.randrange(2)]:
            out.putpixel(((x + a) % SIZE, (y + b) % SIZE), (*rgb(color), 255))
    return out


def rope():
    """0~1줄은 꼰 밧줄, 4줄부터는 부표의 옆면(5x4)과 윗면(5x5)이다."""
    out = Image.new("RGBA", (SIZE, SIZE))
    for x in range(SIZE):
        for y in range(2):
            out.putpixel((x, y), (*rgb(("d8c090", "b89864", "8c6c40")[(x + y) % 3]), 255))
    for x in range(5):
        for y in range(4):
            out.putpixel((x, 4 + y), (*rgb(("f08038", "f0ece0", "e06c28", "b04c18")[y] if x < 4 else ("c86020", "c8c4b8", "b85018", "8c3810")[y]), 255))
        for y in range(5):
            edge = x in (0, 4) or y in (0, 4)
            out.putpixel((6 + x, 4 + y), (*rgb("e06c28" if edge else "ffa860" if (x, y) == (1, 1) else "f08038"), 255))
    return out


def net():
    """네 칸마다 줄이 지나는 그물."""
    out = Image.new("RGBA", (SIZE, SIZE))
    for i in range(SIZE):
        for line in range(1, SIZE, 4):
            out.putpixel((i, line), (*rgb("c8b484" if i % 4 != 1 else "8c7448"), 255))
            out.putpixel((line, i), (*rgb("b09c6c" if i % 4 != 1 else "8c7448"), 255))
    return out


def pole():
    """발의 양쪽을 받치는 대나무."""
    out = Image.new("RGBA", (SIZE, SIZE))
    for x in range(SIZE):
        for y in range(SIZE):
            joint = x in (4, 12)
            out.putpixel((x, y), (*rgb(("688c30", "84a83c", "587424")[y % 3] if not joint else "4c6420" if y % 3 else "a8c468"), 255))
    return out


def farm_item(name):
    canvas = Canvas()
    if name == "seaweed_rope":
        # 둥글게 감은 밧줄과 부표 두 개
        for r, color in ((5.2, "a88454"), (3.0, "c8a870")):
            canvas.limb([(7 + r * math.cos(a), 8.4 + r * .86 * math.sin(a)) for a in (i * math.tau / 16 for i in range(17))], 1.1, 1.1, color)
        canvas.dot("e8d4a4", (3, 5), (6, 3), (10, 4), (12, 8), (4, 11), (8, 13), (7, 5), (5, 8), (9, 9))
        canvas.dot("80603c", (2, 8), (4, 4), (11, 5), (11, 11), (6, 12), (9, 6), (6, 10))
        canvas.oval(12, 12, 2.6, 2.6, "e86c28")
        canvas.oval(12.4, 3.6, 2.3, 2.3, "e86c28")
        canvas.dot("ffc090", (11, 11), (12, 3))
    else:
        for i in range(4):
            canvas.thin("c8b484", (2 + i * 4, 3), (2 + i * 4, 13))
            canvas.thin("b09c6c", (1, 4 + i * 2.8), (15, 4 + i * 2.8))
        canvas.limb([(.8, 2.6), (15.2, 2.6)], 1.1, 1.1, "84a83c")
        canvas.limb([(.8, 13.6), (15.2, 13.6)], 1.1, 1.1, "84a83c")
        canvas.dot("4c6420", (5, 2), (11, 2), (5, 13), (11, 13))
    return canvas.finish()


# --- 손에 드는 것 ---


def outlined(grid):
    """바깥 가장자리에 어두운 테두리를 두른다."""
    out = Grid()
    for (x, y), color in grid.items():
        for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if (a, b) not in grid:
                out.put(a, b, "%02x%02x%02x" % shade(rgb(color), -.5))
    out.update(grid)
    return out.image()


def raw_wakame():
    """깃처럼 갈라진 잎 한 장을 비스듬히 놓는다."""
    dark, middle, light, bright = COLORS["wakame"]
    grid = Grid()
    for i in range(1, 15):
        grid.put(i, i, bright)
        grid.put(i + 1, i, light)
    # 줄기에서 양쪽으로 뻗는 갈래와 길이
    for i, long in ((3, 3), (6, 5), (9, 5), (12, 3)):
        for k in range(1, long + 1):
            for a, b, color in ((i - k, i + 1, middle), (i - k, i, dark if k == long else light), (i + 1, i - k, middle), (i, i - k, dark)):
                if (a, b) not in grid:
                    grid.put(a, b, color)
    return outlined(grid)


def leaves(name, places):
    """밑동에서 부채처럼 펼친 주름진 잎. 앞의 잎은 테두리를 둘러 뒤의 잎과 나눈다."""
    dark, middle, light, bright = COLORS[name]
    out = Image.new("RGBA", (SIZE, SIZE))
    for angle, long, half, frill in places:
        grid = Grid()
        for y in range(SIZE):
            for x in range(SIZE):
                dx, dy = x - 7.5, y - 1
                u, v = dx * math.sin(angle) + dy * math.cos(angle), dx * math.cos(angle) - dy * math.sin(angle)
                if 0 <= u <= long:
                    wide = half * math.sin(math.pi * (.12 + .74 * u / long)) + frill * math.sin(u * 2.4)
                    if abs(v) <= wide:
                        grid.put(x, y, dark if abs(v) < .5 and u < long * .7 else bright if v < -wide + 1 and round(u) % 3 else light if v < 0 else middle)
        out.alpha_composite(outlined(grid))
    return out


def raw_laver():
    return leaves("laver", ((-.75, 10.5, 2.5, .5), (.75, 10.5, 2.5, .5), (0, 13, 2.6, .6)))


def raw_sea_lettuce():
    return leaves("sea_lettuce", ((-.95, 9.5, 3.2, .9), (.95, 9.5, 3.2, .9), (-.3, 12.5, 3.2, .9), (.42, 11, 3.0, .9)))


def dried_wakame(c):
    dark = "20280f 303c18 48581f".split()
    c.limb([(2, 5), (5, 3.4), (8, 5.4), (12, 3)], 2.2, 1.5, dark[1])
    c.limb([(3, 13), (4.6, 10), (8.6, 10.6), (13, 7.6)], 2.6, 1.7, dark[2])
    c.limb([(7.4, 13.6), (10, 12.4), (13.4, 12.6)], 2, 1.3, dark[1])
    c.dot("708038", (4, 3), (9, 4), (5, 10), (9, 9), (12, 7), (10, 12))
    c.dot(dark[0], (6, 4), (7, 11), (11, 9))


def dried_agar_weed(c):
    """희게 바랜 실이 성기게 엉킨 뭉치."""
    for points, color in (([(1.6, 9), (4, 4.4), (9, 3.6), (12.6, 6)], "b08850"), ([(3, 12.6), (8, 13.4), (13.4, 10.4)], "b08850"), ([(2.6, 6), (7, 9.4), (13.6, 8)], "d8b87c"),
                          ([(4, 13.4), (6, 8), (11.4, 3)], "ecd8a0"), ([(2, 10.6), (8, 10.6), (12, 13.4)], "f4e4b4"), ([(6, 3), (9.6, 7), (11, 12)], "d8b87c"), ([(3.4, 4), (4.4, 8), (8, 12)], "ecd8a0")):
        c.limb(points, 1.15, 1.0, color)
    for a, b in (((12, 6), (14, 4)), ((13, 10), (15, 12)), ((2, 13), (0, 14)), ((3, 4), (1, 2))):
        c.thin("b08850", a, b)
    c.dot("a85868", (6, 9), (10, 7), (8, 13), (4, 6))


def dried_laver(c):
    c.poly([(1.6, 4.6), (12.2, 2.0), (14.6, 11.6), (4, 14.2)], "182c20")
    c.poly([(1.6, 4.6), (12.2, 2.0), (12.6, 3.6), (2, 6.2)], "2c4834")
    c.dot("3c6044", (5, 6), (8, 7), (11, 5), (6, 9), (10, 10), (7, 12), (12, 8))
    c.dot("0c1810", (4, 8), (7, 5), (9, 8), (11, 11), (5, 11), (9, 12), (12, 5))
    c.dot("587c58", (3, 5), (6, 4), (10, 3))


def dried_hijiki():
    """검고 가는 조각을 한 줌 쌓은 것."""
    grid = Grid()
    colors = ("241c14", "4c3c24", "382c1c", "7c6840")
    for i, (x, y, dx) in enumerate(((2, 3, 1), (5, 3, 0), (7, 2, 1), (10, 3, -1), (12, 3, 0), (4, 5, -1), (6, 6, 1), (9, 5, 0), (11, 6, 1), (6, 8, 0), (8, 9, -1), (10, 8, 1), (7, 11, 1), (1, 1, 0), (13, 1, 1), (4, 1, 1), (10, 1, 0))):
        for k in range(4):
            grid.put(x + (k if dx else k * .8), y + dx * (k // 2) + (0 if dx else k // 3), colors[i % 4])
    return outlined(grid)


def dried_sea_lettuce(c):
    for i, (x, y) in enumerate(((4, 11.6), (8, 12.2), (12, 11.6), (5.6, 9), (10.2, 9), (8, 6.4), (7.6, 10))):
        c.poly([(x - 2.6, y + .6), (x - .8, y - 2.2), (x + 2.4, y - 1), (x + 1.4, y + 1.8)], ("2c5c24", "487c30", "3c6c28", "5c9038")[i % 4])
    c.dot("8cb858", (5, 8), (8, 5), (10, 8), (4, 11), (12, 11), (7, 10))
    c.dot("1c4018", (6, 10), (9, 11), (9, 7))


def dried_maesaengi(c):
    c.oval(8, 8.6, 6.4, 5, "10381f")
    c.oval(8, 7.8, 6.2, 4.4, "1c5430")
    for r, color in ((5, "2c6c3c"), (3.2, "10381f"), (1.6, "2c6c3c")):
        c.limb([(8 + r * math.cos(a), 7.8 + r * .68 * math.sin(a)) for a in (.6 + i * .5 for i in range(9))], .8, .8, color)
    c.dot("4c9458", (4, 6), (6, 5), (9, 4), (11, 7), (7, 8))


def agar_jelly():
    """네모나게 굳힌 묵. 속이 비쳐 보이게 가장자리를 밝게 한다."""
    grid = Grid()
    for y in range(3, 9):
        for x in range(1, 11):
            grid.put(x, y, "ecf8f8" if y == 8 or x == 1 else "a8ccd4" if y == 3 or x == 10 else "c4e0e4")
        for k in range(1, 5):
            grid.put(10 + k, y + k - 1, "8cb4c0" if k > 3 or y == 3 else "98c0cc")
    for k in range(1, 4):
        for x in range(1, 11):
            grid.put(x + k, 8 + k, "ffffff" if x + k in (3, 4, 5) else "e0f0f0")
    for x, y in ((3, 6), (4, 7), (7, 4), (8, 5)):
        grid.put(x, y, "e0f4f4")
    return outlined(grid)


def raw_agar_weed():
    grid = Grid()
    for x, angle in ((6, -.75), (7, -.25), (8, .25), (9, .75)):
        branches(grid, x, 1, angle, 5.6, 2, COLORS["agar_weed"])
    return outlined(grid)


def raw_hijiki():
    """통통한 알갱이가 달린 줄기 하나를 비스듬히 놓는다."""
    dark, middle, light, bright = COLORS["hijiki"]
    grid = Grid()
    for i in range(1, 15):
        grid.put(i, i, middle)
    for i in (3, 6, 9, 12):
        for x, y in ((i - 3, i + 1), (i + 1, i - 3)):
            for a, b, color in ((0, 0, light), (1, 0, middle), (0, 1, bright), (1, 1, light)):
                grid.put(x + a, y + b, color)
    return outlined(grid)


def raw_maesaengi():
    """한 줌 쥔 실뭉치."""
    grid, draw = Grid(), random.Random(3)
    for i in range(260):
        a, r = draw.random() * math.tau, math.sqrt(draw.random())
        x, y = 7.5 + 5.6 * r * math.cos(a), 8 + 4.8 * r * math.sin(a)
        grid.put(x, y, COLORS["maesaengi"][int((x * .8 + 2.2 * math.sin(y * .8)) % 4)])
    for x, y in ((3, 3), (4, 2), (7, 2), (7, 1), (11, 3), (12, 2), (13, 4), (2, 5)):
        grid.put(x, y, COLORS["maesaengi"][2])
    return outlined(grid)


DRAWN = {
    "wakame": raw_wakame, "agar_weed": raw_agar_weed, "laver": raw_laver, "hijiki": raw_hijiki, "sea_lettuce": raw_sea_lettuce, "maesaengi": raw_maesaengi,
    "dried_hijiki": dried_hijiki, "agar_jelly": agar_jelly,
}
SHAPES = {
    "dried_wakame": dried_wakame, "dried_agar_weed": dried_agar_weed, "dried_laver": dried_laver,
    "dried_sea_lettuce": dried_sea_lettuce, "dried_maesaengi": dried_maesaengi,
}


def item(name):
    if name in DRAWN:
        return DRAWN[name]()
    canvas = Canvas()
    SHAPES[name](canvas)
    return canvas.finish()
