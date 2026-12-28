"""새로 그리는 해산물. 도형을 크게 그린 다음 16픽셀로 줄이고, 바닐라처럼 제 색을 어둡게 한 테두리를 두른다.

바닐라 물고기와 같이 머리는 왼쪽 아래, 꼬리는 오른쪽 위를 보고 빛은 왼쪽 위에서 온다. 게, 성게, 해삼, 멍게는 글자로 찍는다.
좌표의 단위는 픽셀이고 왼쪽 위가 (0, 0)이다.
"""
import math
from collections import Counter

from PIL import Image, ImageDraw

from fish_art import rgb, shade

SIZE, SUB = 16, 10


def diagonal(u, v):
    """비스듬한 자세의 자리. u는 머리(-)에서 꼬리(+), v는 가운데에서 왼쪽 위(+)로 잰 거리다."""
    return 8 + (u - v) * .7071, 8 - (u + v) * .7071


class Canvas:
    def __init__(self):
        self.big = Image.new("RGBA", (SIZE * SUB, SIZE * SUB))
        self.pen = ImageDraw.Draw(self.big)
        self.behind, self.dots, self.joints = {}, {}, []
        # 도형의 배율과 옮기는 거리. 한 픽셀로 찍는 것에는 쓰지 않는다
        self.zoom = (1, 0, 0)

    def poly(self, points, color):
        k, dx, dy = self.zoom
        self.pen.polygon([((x * k + dx) * SUB, (y * k + dy) * SUB) for x, y in points], fill=(*rgb(color), 255))

    def oval(self, x, y, rx, ry, color, turn=0):
        c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        steps = [math.tau * i / 40 for i in range(40)]
        self.poly([(x + rx * math.cos(a) * c - ry * math.sin(a) * s, y + rx * math.cos(a) * s + ry * math.sin(a) * c) for a in steps], color)

    def limb(self, points, start, end, color):
        """굵기가 start에서 end로 줄어드는 굽은 다리."""
        k, dx, dy = self.zoom
        path = smooth(points)
        for i, (x, y) in enumerate(path):
            x, y, r = x * k + dx, y * k + dy, k * (start + (end - start) * i / (len(path) - 1)) / 2
            self.pen.ellipse([(x - r) * SUB, (y - r) * SUB, (x + r) * SUB, (y + r) * SUB], fill=(*rgb(color), 255))

    def field(self, color_at):
        """자리마다 색을 돌려주는 함수로 칠한다. None이면 칠하지 않는다."""
        for y in range(SIZE * SUB):
            for x in range(SIZE * SUB):
                color = color_at((x + .5) / SUB, (y + .5) / SUB)
                if color:
                    self.big.putpixel((x, y), (*rgb(color), 255))

    def thin(self, color, *points):
        """몸 뒤로 지나가는 한 픽셀 굵기의 선. 테두리가 없다."""
        for a, b in zip(points, points[1:]):
            steps = max(abs(b[0] - a[0]), abs(b[1] - a[1]), 1)
            for i in range(steps + 1):
                self.behind[round(a[0] + (b[0] - a[0]) * i / steps), round(a[1] + (b[1] - a[1]) * i / steps)] = color

    def dot(self, color, *places):
        for place in places:
            self.dots[place] = color

    def joint(self, *steps, half=9, amount=.36):
        """등뼈를 가로지르는 마디 금. step은 오른쪽 위로 센 대각선 줄의 번호(x - y)다."""
        self.joints.append((steps, half, amount))

    def finish(self):
        body = {}
        for y in range(SIZE):
            for x in range(SIZE):
                cell = [p[:3] for p in self.big.crop((x * SUB, y * SUB, (x + 1) * SUB, (y + 1) * SUB)).get_flattened_data() if p[3]]
                if len(cell) >= SUB * SUB * .45:
                    body[x, y] = Counter(cell).most_common(1)[0][0]
        for steps, half, amount in self.joints:
            for x, y in body:
                if x - y in steps and abs(15 - x - y) * .7071 <= half:
                    body[x, y] = shade(body[x, y], -amount)
        out = Image.new("RGBA", (SIZE, SIZE))
        put = lambda place, color: 0 <= place[0] < SIZE and 0 <= place[1] < SIZE and out.putpixel(place, (*color, 255))
        for place, color in self.behind.items():
            put(place, rgb(color))
        for y in range(SIZE):
            for x in range(SIZE):
                if (x, y) in body:
                    put((x, y), body[x, y])
                    continue
                low = [body[p] for p in ((x - 1, y), (x, y - 1)) if p in body]
                high = [body[p] for p in ((x + 1, y), (x, y + 1)) if p in body]
                if low or high:
                    # 가장 어두운 이웃의 색을 따라간다. 빛을 받는 쪽은 덜 어둡다
                    color = min(low + high, key=sum)
                    light = sum(color) / 3
                    goal = 74 if low else 100
                    put((x, y), shade(color, -max(.42 if low else .3, 1 - goal / max(light, 1))))
        for place, color in self.dots.items():
            put(place, rgb(color))
        return out


def smooth(points):
    path = []
    padded = [points[0], *points, points[-1]]
    for a, b, c, d in zip(padded, padded[1:], padded[2:], padded[3:]):
        for i in range(24):
            t = i / 24
            path.append(tuple(.5 * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - w) * t * t + (3 * q - p - 3 * r + w) * t ** 3) for p, q, r, w in zip(a, b, c, d)))
    return path + [points[-1]]


def along(points):
    return [diagonal(u, v) for u, v in points]


# --- 두족류 ---


def squid(c):
    for v, end in ((1.5, (-7.8, 3.6)), (0, (-9.2, 0)), (-1.5, (-7.8, -3.6))):
        c.limb(along([(-2.4, v * .6), (-4.8, v * 1.3), end]), 1.5, 1.1, "dc9c94")
    c.poly(along([(2.2, 0), (4.4, 5.0), (9.4, 0), (4.4, -5.0)]), "b86c74")
    c.poly(along([(-1.4, 2.1), (3.4, 2.2), (9.2, 0), (3.4, -2.2), (-1.4, -2.1)]), "ecc0b4")
    c.poly(along([(-1.4, -.7), (4, -.7), (8.2, -.3), (3.4, -2.2), (-1.4, -2.1)]), "d0948c")
    c.poly(along([(-.6, 1.5), (3.4, 1.5), (6.0, .7), (4, .3), (-.6, .3)]), "fcf0e8")
    c.oval(*diagonal(-2.2, 0), 1.4, 1.9, "e0a89c", -45)
    c.dot("20141c", (5, 8), (7, 10))


def cuttlefish(c):
    for v, end in ((1.9, (-7.8, 2.9)), (0, (-8.8, 0)), (-1.9, (-7.8, -2.9))):
        c.limb(along([(-4.2, v * .7), (-6, v), end]), 1.4, .9, "b08c68")
    c.oval(*diagonal(2.9, 0), 6.2, 4.5, "dcd0c4", -45)
    c.oval(*diagonal(2.9, 0), 5.7, 3.4, "a87c54", -45)
    for u in (-.6, 2.0, 4.6, 7.0):
        c.limb(along([(u, 2.7), (u + .7, 0), (u, -2.7)]), .95, .95, "643c2c")
    c.oval(*diagonal(-3.7, 0), 2.0, 2.2, "b48c64", -45)
    c.dot("181410", (4, 10))
    c.dot("f0e4d0", (5, 10))


def octopus(c):
    c.limb([(7, 8), (3.6, 8.4), (1.6, 6.8), (2.6, 5.2)], 2.2, 1.1, "c4503c")
    c.limb([(7, 9), (3.8, 11), (1.6, 12.6), (2.6, 14.2)], 2.1, 1.0, "b84434")
    c.limb([(8, 9), (6.6, 12), (5.8, 14.6)], 2.1, 1.0, "c4503c")
    c.limb([(9.4, 9), (9.8, 12.2), (8.8, 14.6)], 2.0, 1.0, "b84434")
    c.limb([(10, 9), (12.6, 11.4), (12.4, 14.4)], 2.0, 1.0, "c4503c")
    c.limb([(10.4, 8.4), (13.8, 9.2), (14.6, 11.6)], 2.3, 1.1, "b84434")
    c.oval(9.8, 4.9, 4.4, 3.9, "d4604a", -30)
    c.oval(11, 6, 3.2, 2.6, "b84434", -30)
    c.oval(9.2, 5.0, 3.7, 3.2, "d4604a", -30)
    c.oval(8.4, 3.8, 1.8, 1.2, "f09c80", -30)
    c.oval(8, 8.0, 2.9, 1.8, "d4604a")
    c.dot("f4d070", (6, 7), (9, 7))
    c.dot("201014", (6, 8), (9, 8))
    c.dot("f8c8b0", (4, 9), (6, 11), (9, 11), (12, 11))


def long_arm_octopus(c):
    c.limb([(9.4, 6), (6, 5.4), (4, 3.6), (1.6, 4.2)], 1.6, .9, "b8968c")
    c.limb([(9.4, 6.4), (5.6, 7.8), (3.6, 7.4), (1.4, 9.2)], 1.7, .9, "c8a89c")
    c.limb([(9.6, 7), (6.6, 10.2), (4.2, 10.8), (2.2, 13.6)], 1.7, .9, "b8968c")
    c.limb([(10.2, 7), (9.2, 10.6), (6.8, 12.6), (6.4, 14.6)], 1.7, .9, "c8a89c")
    c.limb([(10.8, 7), (12, 10.4), (10.2, 12.4), (10.8, 14.6)], 1.7, .9, "b8968c")
    c.limb([(11, 6.4), (14, 8.6), (13.6, 11), (14.4, 13.4)], 1.6, .9, "c8a89c")
    c.oval(11.8, 3.6, 2.9, 2.2, "d4b8ac", -40)
    c.oval(12.5, 4.2, 2, 1.4, "b08c84", -40)
    c.oval(11.5, 3.4, 2.4, 1.8, "d4b8ac", -40)
    c.oval(10.1, 6, 1.8, 1.7, "d4b8ac")
    c.dot("f4e8e0", (11, 2), (12, 2))
    c.dot("1c1414", (9, 6), (11, 6))


def webfoot_octopus(c):
    for points in ([(6, 9), (3.4, 9.4), (1.8, 11.6)], [(7, 10), (4.8, 12), (4.4, 13.8)], [(8.4, 10), (8, 12.6), (7.6, 14.2)], [(10, 10), (11, 12.4), (10.8, 14)], [(10.6, 9), (13.2, 10.6), (13.8, 12.8)]):
        c.limb(points, 2.4, 1.3, "9c7450")
    c.poly([(5, 8), (11.4, 8), (12.6, 11.4), (9.6, 12.2), (6.4, 12.2), (3.6, 11)], "8c6444")
    c.oval(9.6, 5.2, 4.2, 3.7, "8c6444", -30)
    c.oval(9.1, 4.8, 3.7, 3.2, "b48c60", -30)
    c.oval(8.2, 3.7, 1.7, 1.1, "dcbc8c", -30)
    c.oval(8.2, 8.4, 2.8, 1.8, "a87e56")
    c.dot("14100c", (6, 8), (9, 8))
    c.dot("f0c038", (5, 10), (6, 9), (7, 10), (6, 11), (10, 9), (9, 10), (11, 10), (10, 11))
    c.dot("3c5c74", (6, 10), (10, 10))


# --- 조개와 고둥 ---


def oyster(c):
    c.poly([(3, 14), (1.6, 11), (2.6, 7.4), (5.4, 3.6), (9, 1.8), (12.6, 1.8), (14.4, 4.4), (13.6, 8), (10.6, 11.2), (7.4, 13.8)], "6c6860")
    c.poly([(3, 13), (2.4, 10.6), (3.4, 7.4), (6, 4.2), (9.2, 2.4), (12, 2.4), (13, 4.4), (12, 7.6), (9.6, 10.4), (6.6, 12.8)], "a49c8c")
    c.oval(7.8, 7.3, 5.4, 3.7, "f0ece0", -45)
    c.oval(7.2, 8.0, 4.0, 2.5, "ccbca4", -45)
    c.oval(6.7, 8.3, 2.5, 1.4, "e8dcc8", -45)
    c.dot("6c5c64", (9, 5), (10, 5), (10, 6))
    c.dot("8c7c70", (5, 11), (7, 10), (9, 8))
    c.dot("ffffff", (6, 6), (7, 5))


def mussel(c):
    c.poly(along([(-7.4, -2.2), (-3, -5.6), (2.6, -6.2), (6, -3.6), (4, 0), (-4, 0)]), "8c98a8")
    c.poly(along([(-6.2, -2.4), (-2.6, -4.8), (2.2, -5.2), (4.8, -3.4), (3, -1), (-4, -1)]), "ec9448")
    c.poly(along([(-4, -2.6), (-1.6, -3.9), (1.6, -4.2), (3.2, -3.2), (1, -2.4)]), "fcc078")
    c.poly(along([(-8.6, -1), (-5.6, 1.7), (-.6, 3.9), (5, 4.2), (8.4, 1.6), (7.6, -1.2), (3, -2.4), (-4, -2.2)]), "1c2438")
    c.poly(along([(-7.6, -.2), (-5, 1.7), (-.6, 3.6), (4.8, 3.8), (7.4, 1.6), (3, .2), (-3, -.6)]), "34487c")
    c.poly(along([(-4, 1.2), (0, 2.8), (4.4, 3.0), (5.2, 2.0), (0, 1.4)]), "6c8cc8")
    c.dot("c4d8f4", (8, 6), (9, 5))


def fan(c, x, y, reach, turn, spread, ribs, colors, sag=.24):
    """부채꼴 껍데기. (x, y)가 꼭지이고 turn 쪽으로 펼쳐진다. colors는 골, 살, 밝은 살이다."""
    valley, rib, bright = colors

    def color_at(px, py):
        angle = (math.degrees(math.atan2(y - py, px - x)) - turn + 180) % 360 - 180
        if abs(angle) > spread:
            return None
        far = math.dist((x, y), (px, py)) / (reach * (1 - sag * (abs(angle) / spread) ** 2.4))
        if far > 1:
            return None
        place = (angle / spread + 1) / 2 * ribs % 1
        return valley if place < .34 and far > .42 else bright if angle > -spread * .1 and far > .5 else rib

    c.field(color_at)


def scallop(c):
    c.poly([(4.4, 11), (11.6, 11), (12.4, 14.4), (3.6, 14.4)], "c87454")
    fan(c, 8, 14.2, 12.0, 90, 62, 6, ("b4583c", "e48c68", "f8c8a8"), .3)
    c.dot("fcf0e4", (6, 3), (4, 5))


def cockle(c):
    fan(c, 8, 14.6, 12.2, 90, 78, 7, ("6c4434", "c49c7c", "ecd8bc"), .42)
    c.oval(8, 13.0, 3.0, 1.7, "a87c60")
    c.oval(7.4, 12.6, 1.5, .8, "dcbc9c")


def freshwater_clam(c):
    c.poly(smooth([(8.4, 5.6), (9.4, 2.6), (11.4, 1.4), (13.6, 2.8), (14.8, 5.8), (12.4, 7.6), (8.4, 5.6)]), "746428")
    c.oval(11.3, 3.8, 1.6, 1.3, "b8a04c", -10)
    front = [(1.2, 10.8), (2.6, 7.4), (5.8, 5.0), (8.6, 6.6), (11.4, 10.4), (10.4, 13), (6.0, 14.2), (2.2, 13), (1.2, 10.8)]
    c.poly(smooth([(6.6 + (x - 6.2) * 1.12, 9.3 + (y - 9.8) * 1.12) for x, y in front]), "4c3c18")
    c.poly(smooth(front), "a48c40")
    c.poly(smooth([(6.0 + (x - 6.0) * .74, 8.6 + (y - 9.6) * .72) for x, y in front]), "6c5c24")
    c.poly(smooth([(5.9 + (x - 6.0) * .6, 8.2 + (y - 9.6) * .58) for x, y in front]), "bca450")
    c.oval(5.4, 7.6, 1.5, .9, "ecdc94", -20)


def abalone(c):
    c.oval(8, 8, 7.0, 5.2, "6c4838", -40)
    c.oval(8.3, 7.8, 6.0, 4.3, "8c6450", -40)
    c.oval(8.5, 7.9, 5.5, 3.8, "88c4bc", -40)
    c.oval(8.0, 7.7, 4.5, 2.8, "c4ece0", -40)
    c.oval(8.9, 8.2, 3.6, 2.1, "b4b0e4", -40)
    c.oval(8.2, 7.9, 2.5, 1.3, "f0c4dc", -40)
    c.oval(7.4, 7.5, 1.1, .7, "ffffff", -40)
    c.dot("2c201c", (3, 8), (4, 6), (6, 4), (8, 3))


def spiral(c, colors, whorls):
    """오른쪽 위로 뾰족한 고둥. 층과 층 사이에 어두운 금이 있고, 왼쪽 아래에 입이 있다."""
    dark, middle, light = colors
    for u, half, long in whorls:
        c.oval(*diagonal(u + .75, 0), long, half * .98, dark, -45)
        c.oval(*diagonal(u - .2, 0), long, half, middle, -45)
        c.oval(*diagonal(u + .1, half * .5), long * .62, half * .32, light, -45)
        c.oval(*diagonal(u - .1, -half * .72), long * .6, half * .24, dark, -45)


def turban_shell(c):
    """뿔이 크게 솟은 밝은 색 소라."""
    for u, half, reach in ((-3.4, 4.6, 7.0), (.4, 3.8, 6.4), (3.6, 2.4, 4.6)):
        c.poly(along([(u - 1.3, half - 1), (u + .9, reach), (u + 1.5, half - 1)]), "f0dcb0")
        c.poly(along([(u - 1.3, 1 - half), (u + .9, -reach), (u + 1.5, 1 - half)]), "a4845c")
    spiral(c, ("7c6040", "c4a878", "ecd8ac"), ((7.2, 1.2, 1.5), (4.6, 2.3, 1.8), (1.4, 3.6, 2.4), (-2.8, 4.7, 3.4)))
    c.oval(*diagonal(-4.0, -1.0), 2.6, 3.0, "fce4cc", -45)
    c.oval(*diagonal(-4.2, -1.0), 1.8, 2.2, "e08c64", -45)
    c.dot("a8543c", (5, 11), (6, 11), (5, 12))


def pond_snail(c):
    """둥글고 매끈한 어두운 색 우렁이. 입은 갈색 뚜껑으로 닫혀 있다."""
    c.oval(12.4, 3.6, 1.9, 1.7, "48503c")
    c.oval(11.2, 5.0, 3.3, 2.9, "20241c")
    c.oval(10.9, 4.9, 2.9, 2.5, "48503c")
    c.oval(7.9, 8.6, 6.3, 5.7, "20241c", -20)
    c.oval(7.4, 8.3, 5.7, 5.0, "48503c", -20)
    c.oval(6.0, 6.2, 2.9, 1.7, "8c9470", -30)
    c.limb([(3.0, 7.4), (6.4, 6.6), (10, 7.4), (12.6, 9.8)], .8, .8, "2c3424")
    c.oval(5.6, 10.8, 3.4, 2.8, "c4b48c", -30)
    c.oval(5.6, 10.9, 2.7, 2.1, "6c4424", -30)
    c.oval(5.5, 10.8, 1.5, 1.1, "a06c3c", -30)


# --- 갑각류 ---


def tail(c, colors, fan_color, half=2.3):
    """마디진 꼬리와 부채 모양의 꼬리지느러미."""
    dark, middle, light = colors
    for v in (2.0, -2.0, 0):
        c.oval(*diagonal(7.2 if v else 7.7, v), 1.6, 1.1, fan_color, -45 - v * 16)
    c.poly(along([(0, half), (6.4, half * .66), (6.4, -half * .66), (0, -half)]), middle)
    c.poly(along([(0, -half * .3), (6.4, -half * .2), (6.4, -half * .66), (0, -half)]), dark)
    c.poly(along([(0, half * .7), (6, half * .5), (6, half * .15), (0, half * .2)]), light)
    c.joint(2, 5, 8, half=half, amount=.42)


def legs(c, color, places, reach):
    for u in places:
        for side in (1, -1):
            a, b = diagonal(u, side * 1.8), diagonal(u - .8, side * reach)
            c.thin(color, (int(a[0]), int(a[1])), (int(b[0]), int(b[1])))


def shell(c, u, long, half, colors):
    dark, middle, light = colors
    c.oval(*diagonal(u, -.3), long, half, dark, -45)
    c.oval(*diagonal(u, .35), long * .94, half * .84, middle, -45)
    c.oval(*diagonal(u + .2, half * .45), long * .6, half * .26, light, -45)


def lobster(c):
    """다른 새우류와 헷갈리지 않게, 큰 집게가 잘 보이도록 위에서 내려다본 모습이다."""
    for x in (0, 1):
        at = lambda *points: [(15 - a, b) for a, b in points] if x else points
        c.thin("2c4c7c", *at((5, 8), (2, 7)))
        c.thin("2c4c7c", *at((5, 9), (2, 10)))
        c.thin("2c4c7c", *at((5, 10), (3, 12)))
        c.thin("d07848", *at((6, 4), (6, 2), (5, 0)))
    for side in both([(5.6, 7), (3.4, 6.4), (2.6, 4.6)]):
        c.limb(side, 1.2, 1.3, "2c5088")
    for side in both([(1.0, 3.8), (1.0, 1.6), (2.2, .6), (2.4, 2.2), (3.4, 1.2), (4.2, 2.6), (3.8, 4.8), (2.4, 5.4)]):
        c.poly(side, "4870b0")
    c.poly([(5.2, 14.8), (4.2, 13.4), (6, 12.2), (10, 12.2), (11.8, 13.4), (10.8, 14.8)], "4870b0")
    c.poly([(5.9, 8), (10.1, 8), (9.6, 13), (6.4, 13)], "3c64a0")
    c.oval(8, 7.2, 2.6, 3.2, "2c4c80")
    c.oval(7.8, 6.8, 2.2, 2.8, "4870b0")
    c.oval(7.4, 6.2, 1.1, 1.6, "90b8e4")
    c.dot("1c3054", *[(x, y) for y in (10, 12) for x in (6, 7, 8, 9)])
    c.dot("90b8e4", (7, 11), (7, 13), (1, 2), (13, 2))
    c.dot("101418", (6, 4), (9, 4))


def spiny_lobster(c):
    colors = ("4c2c2c", "845044", "bc8864")
    legs(c, "744c40", (-1.4, .2, 1.8), 4.0)
    c.thin("a87858", (3, 10), (1, 8), (0, 5), (1, 1), (2, 0))
    c.thin("a87858", (5, 12), (7, 14), (10, 15), (14, 14), (15, 13))
    c.thin("4c2c2c", (2, 8), (1, 5), (2, 1))
    c.thin("4c2c2c", (7, 13), (10, 14), (14, 13))
    tail(c, colors, "946050", 2.6)
    shell(c, -1.8, 3.3, 2.7, colors)
    c.dot("ecd8b4", (6, 8), (8, 7), (10, 5), (12, 4))
    c.dot("140c10", (3, 10), (5, 12))


def mantis_shrimp(c):
    colors = ("948860", "ccc498", "f0ecc8")
    c.thin("a89c6c", (2, 11), (0, 9))
    c.thin("a89c6c", (4, 13), (6, 15))
    legs(c, "a09468", (-2.4, -1.0), 3.8)
    for side in (1, -1):
        c.limb(along([(-3.4, side * 1.4), (-4.4, side * 3.8), (-7.6, side * 2.7)]), 1.5, 1.2, "dcd4a4")
    for v in (2.4, -2.4):
        c.oval(*diagonal(8.0, v * .8), 1.7, 1.2, "9c5488", -45 - v * 14)
    c.poly(along([(-3, 2.0), (7.6, 2.2), (7.6, -2.2), (-3, -2.0)]), colors[1])
    c.poly(along([(-3, -.8), (7.6, -.8), (7.6, -2.2), (-3, -2.0)]), "b0a878")
    c.poly(along([(-3, 1.4), (7.4, 1.5), (7.4, .5), (-3, .5)]), colors[2])
    c.joint(-3, -2, 1, 2, 5, 6, 9, 10, half=2.4, amount=.3)
    shell(c, -4.4, 1.8, 1.9, colors)
    c.dot("141410", (3, 11), (4, 12))


def freshwater_prawn(c):
    colors = ("5c7c80", "94b4b0", "d4e8e0")
    c.thin("3c6494", (6, 8), (4, 6), (2, 7), (0, 9))
    c.thin("3c6494", (8, 10), (9, 12), (7, 14), (5, 15))
    c.thin("c88850", (4, 11), (0, 13))
    legs(c, "6c9094", (-1.0, .8, 2.4), 3.6)
    tail(c, colors, "4c84a4", 2.0)
    shell(c, -1.2, 3.4, 1.8, colors)
    c.poly(along([(-3.6, .9), (-7.4, .5), (-3.6, -.4)]), "94b4b0")
    c.dot("101418", (5, 10))
    c.dot("3c6494", (1, 8), (1, 7), (6, 14), (7, 15))


def mirror(points):
    return [(16 - x, y) for x, y in points]


def both(points):
    return points, mirror(points)


# --- 새우, 익힌 조개류 ---


def bivalve(c, shell, inner, meat, ribs=0):
    """입이 벌어진 조개. 뒤쪽 껍데기는 안쪽이 보이게 서 있고, 앞쪽 껍데기에 살이 담겨 있다."""
    dark, middle, light = shell
    shadow, pearl = inner
    low, flesh, high = meat
    # 뒤쪽 껍데기: 위로 갈수록 좁아지는 부채꼴
    c.poly(smooth([(8, 9), (3.2, 8.2), (1.6, 5.4), (3.6, 2.4), (8, 1.1), (12.4, 2.4), (14.4, 5.4), (12.8, 8.2), (8, 9)]), middle)
    c.poly(smooth([(8, 9), (4.0, 8), (2.8, 5.6), (4.4, 3.4), (8, 2.2), (11.6, 3.4), (13.2, 5.6), (12, 8), (8, 9)]), pearl)
    c.oval(8, 7.6, 4.4, 2.0, shadow)
    # 앞쪽 껍데기: 겉면과 안쪽 면
    c.poly(smooth([(1.2, 9.6), (4.4, 8.4), (11.6, 8.4), (14.8, 9.6), (13, 13), (8, 14.8), (3, 13), (1.2, 9.6)]), dark)
    c.poly(smooth([(1.2, 9.6), (4.4, 8.4), (11.6, 8.4), (14.4, 9.6), (12.2, 12.4), (7.6, 13.8), (3, 12.4), (1.2, 9.6)]), middle)
    c.oval(8, 9.6, 5.7, 1.9, pearl)
    # 살: 도톰한 두 덩이
    c.oval(8, 9.4, 4.7, 2.2, low)
    c.oval(6.0, 8.2, 2.7, 2.0, flesh)
    c.oval(10.2, 8.5, 2.3, 1.7, flesh)
    c.oval(5.4, 7.5, 1.4, .8, high)
    c.oval(9.8, 7.8, 1.0, .6, high)
    if ribs:
        c.dot(dark, *[(x, y) for x in range(4, 13, ribs) for y in (11, 12, 13)], *[(x, 1 if 5 < x < 10 else 2) for x in range(4, 13, ribs)])
    else:
        c.dot(dark, (6, 12), (7, 12), (8, 12), (9, 12))
        c.dot(light, (3, 11), (4, 12))


def cooked_clam(c):
    bivalve(c, ("4c4a64", "7c7c98", "b4b4cc"), ("c8bcac", "f0e8dc"), ("b87838", "f0bc70", "fce4b0"))


def cooked_cockle(c):
    bivalve(c, ("7c543c", "c49c7c", "ecd8bc"), ("d0bca8", "f8f0e4"), ("8c3018", "cc6034", "f09c68"), 2)


def cooked_freshwater_clam(c):
    bivalve(c, ("4c4020", "948038", "ccb868"), ("c0b4cc", "ece4f0"), ("b8904c", "f0d898", "fcf4d4"))


def cooked_mussel(c):
    """왼쪽 이음매에서 위아래로 벌어지고, 아래쪽 껍데기에 주황색 살이 담겨 있다."""
    # 위쪽 껍데기: 겉면은 끝만 보이고 안쪽이 드러난다
    c.poly(smooth([(1.0, 9.6), (3.2, 5.0), (7.6, 1.6), (12.2, 1.0), (14.6, 3.0), (13.6, 6.0), (8.4, 8.4), (1.0, 9.6)]), "34487c")
    c.poly(smooth([(2.0, 9.2), (4.4, 5.8), (8.2, 3.2), (12.0, 2.5), (13.3, 3.8), (12.4, 5.6), (8.0, 7.8), (2.0, 9.2)]), "d4dcec")
    c.poly(smooth([(2.4, 9.2), (6.4, 7.0), (12.0, 4.7), (12.4, 5.6), (8.0, 7.9), (2.4, 9.2)]), "94a4c4")
    # 아래쪽 껍데기
    c.poly(smooth([(1.0, 9.6), (6, 8.8), (12.4, 8.4), (15.0, 9.8), (13.8, 12.6), (8.6, 14.6), (3.6, 13.2), (1.0, 9.6)]), "1c2438")
    c.poly(smooth([(1.0, 9.6), (6, 8.8), (12.4, 8.4), (14.6, 9.8), (13.0, 11.8), (8.2, 13.4), (3.8, 12.2), (1.0, 9.6)]), "3c5490")
    c.poly(smooth([(2.6, 9.9), (6, 9.2), (12.2, 8.8), (13.8, 9.7), (11.8, 11), (7.6, 11.6), (2.6, 9.9)]), "d4dcec")
    # 살
    c.oval(8.6, 9.3, 4.5, 1.9, "b04c14", -4)
    c.oval(8.3, 8.8, 4.0, 1.6, "f0943c", -4)
    c.oval(7.4, 8.2, 2.2, .7, "fccc84", -4)
    c.dot("7484ac", (5, 12), (6, 12))


def cooked_scallop(c):
    """납작한 껍데기 안쪽에 둥근 관자와 주황색 알이 놓여 있다."""
    c.poly([(4.4, 11), (11.6, 11), (12.4, 14.4), (3.6, 14.4)], "b8684c")
    fan(c, 8, 14.2, 12.0, 90, 62, 6, ("b4583c", "e08c6c", "f0a888"), .3)
    fan(c, 8, 13.4, 10.0, 90, 60, 6, ("e4c8b4", "f8ece0", "fcf8f0"), .3)
    c.limb([(4.4, 7.8), (4.8, 10.6), (8, 12.0), (11.2, 10.8)], 2.0, 1.2, "e86828")
    c.oval(8.3, 7.8, 3.3, 2.9, "b88444")
    c.oval(8.0, 7.4, 3.0, 2.6, "f4d49c")
    c.dot("c08c50", (6, 8), (7, 7), (8, 6), (8, 9), (9, 8), (10, 7))
    c.dot("fcf0d4", (6, 6), (7, 5))


def cooked_oyster(c):
    c.poly([(3, 14), (1.6, 11), (2.6, 7.4), (5.4, 3.6), (9, 1.8), (12.6, 1.8), (14.4, 4.4), (13.6, 8), (10.6, 11.2), (7.4, 13.8)], "6c6860")
    c.poly([(3, 13), (2.4, 10.6), (3.4, 7.4), (6, 4.2), (9.2, 2.4), (12, 2.4), (13, 4.4), (12, 7.6), (9.6, 10.4), (6.6, 12.8)], "a49c8c")
    c.oval(7.8, 7.3, 5.4, 3.7, "f4f0e8", -45)
    # 가장자리가 쪼글쪼글하게 오그라든 살
    for x, y, r in ((5.2, 10.6, 1.6), (7.0, 10.0, 1.5), (8.9, 8.4, 1.5), (10.2, 6.4, 1.4)):
        c.oval(x, y, r, r, "744c2c")
    c.oval(7.3, 7.9, 3.9, 2.3, "d49c54", -45)
    c.oval(6.8, 7.7, 2.9, 1.5, "f0c884", -45)
    c.dot("fcf0cc", (6, 7), (7, 6))
    c.dot("88b058", (8, 8), (6, 9), (9, 6))


def cooked_abalone(c):
    c.oval(8, 8, 7.0, 5.4, "6c4838", -40)
    c.oval(8.3, 7.8, 6.2, 4.6, "88c4bc", -40)
    c.oval(8.0, 7.6, 5.7, 4.1, "c4ece0", -40)
    # 둘레의 검은 주름과 칼집을 낸 살
    c.oval(8.3, 8.2, 4.8, 3.3, "4c3828", -40)
    c.oval(8.2, 7.9, 4.0, 2.6, "dca860", -40)
    c.oval(7.7, 7.3, 2.8, 1.5, "f4d090", -40)
    c.dot("a86c34", (6, 7), (7, 8), (8, 9), (8, 6), (9, 7), (10, 8), (10, 5), (7, 10), (5, 9))


def snail_meat(c, low, flesh, high, tip):
    """껍데기에서 빠져나와 앞에 놓인 살. 통통한 살 끝에 돌돌 말린 꼬리가 있다."""
    c.limb([(7, 12.8), (10.4, 14.2), (13.6, 13.4), (13.8, 11), (11.8, 10.4), (11, 11.8)], 2.4, 1.1, tip)
    c.limb([(6, 12.2), (8.4, 13.2), (10.4, 13.6)], 3.2, 1.8, low)
    c.oval(4.9, 11.2, 3.9, 3.3, low, 20)
    c.oval(4.6, 10.8, 3.4, 2.7, flesh, 20)
    c.limb([(6, 11.8), (8.4, 12.8), (9.8, 13.2)], 2.0, 1.0, flesh)
    c.oval(3.8, 9.8, 1.7, 1.0, high, 20)
    c.limb([(2.0, 11.8), (4.4, 11.6), (6.4, 10.0)], .8, .8, low)


def cooked_turban_shell(c):
    c.zoom = (.72, 4.4, 0)
    turban_shell(c)
    c.zoom, c.dots = (1, 0, 0), {}
    snail_meat(c, "a86c30", "ecb868", "fce8b4", "5c7438")


def cooked_pond_snail(c):
    c.zoom = (.74, 4.0, 0)
    pond_snail(c)
    c.oval(5.6, 10.8, 2.8, 2.2, "181810", -30)
    c.zoom = (1, 0, 0)
    snail_meat(c, "5c4438", "a88470", "dcc0a8", "3c302c")


def cooked_sea_urchin(c):
    """반으로 가른 성게. 안에 주황색 알이 별 모양으로 붙어 있다."""
    for i in range(16):
        a = math.tau * i / 16
        c.thin("3c2454", (round(7.5 + 4 * math.cos(a)), round(7.5 + 4 * math.sin(a))), (round(7.5 + 7.3 * math.cos(a)), round(7.5 + 7.3 * math.sin(a))))
    c.oval(8, 8, 5.4, 5.4, "4c3064")
    c.oval(8, 8, 4.4, 4.4, "281838")
    for i in range(5):
        a = math.tau * (i / 5 - .25)
        x, y = 8 + 2.5 * math.cos(a), 8 + 2.5 * math.sin(a)
        c.oval(x, y, 1.9, 1.15, "f0a030", math.degrees(a))
        c.dot("fcd878", (int(x - .3), int(y - .4)))


def cooked_sea_squirt(c):
    """길게 가른 멍게. 붉은 껍질 안에 노란 살이 주름져 있다."""
    c.oval(4.6, 3.6, 1.5, 2.2, "b83c18", -25)
    c.oval(10.8, 3.8, 1.5, 2.0, "b83c18", 20)
    c.oval(8, 9, 6.0, 5.4, "b83c18")
    c.oval(7.6, 8.6, 5.4, 4.8, "dc5828")
    c.oval(8, 9.2, 4.4, 3.8, "f8dcac")
    c.oval(8, 9.5, 3.8, 3.2, "f0a440")
    c.limb([(5.6, 9), (7, 8), (8, 9.4), (9.4, 8.4), (10.6, 9.6)], .9, .9, "b06420")
    c.limb([(6, 11.4), (7.6, 10.8), (9, 11.6), (10, 11)], .8, .8, "b06420")
    c.dot("fce8a8", (6, 7), (7, 7), (9, 7))
    c.dot("f08050", (3, 7), (3, 8))


def shrimp(c):
    """살아 있는 새우. 속이 비치는 회색 몸에 어두운 띠가 있다."""
    c.thin("a85c40", (3, 7), (1, 9), (1, 12), (3, 15))
    c.thin("a85c40", (3, 8), (4, 11), (7, 14), (8, 15))
    for x, y in ((5, 9), (6, 8), (8, 8), (9, 8), (10, 9)):
        c.thin("c8a078", (x, y), (x - 1, y + 3))
    path = [(3.6, 7.2), (6.0, 5.2), (9.0, 4.6), (11.6, 5.8), (12.8, 8.4), (12.4, 11.2)]
    for turn, x, y in ((60, 11.4, 13.4), (100, 13.2, 13.4)):
        c.oval(x, y, 2.0, 1.2, "4c7890", turn)
    c.limb(path, 5.0, 2.6, "7c8c88")
    c.limb([(x - .3, y - .4) for x, y in path], 3.9, 1.8, "a8b4ac")
    c.limb([(x - .6, y - .9) for x, y in path[:5]], 1.6, .9, "dce4d8")
    for a, b in (((7.4, 2.4), (7.9, 7.2)), ((9.9, 2.4), (9.2, 7.0)), ((12.6, 3.8), (10.2, 7.0)), ((14.4, 7.2), (10.8, 8.4)), ((14.4, 10.4), (11, 10))):
        c.limb([a, b], .75, .75, "586864")
    c.poly([(4.6, 5.0), (1.0, 4.4), (3.6, 7.0)], "a8b4ac")
    c.dot("14181c", (3, 6))


# --- 게, 성게, 해삼, 멍게 ---
# 안쪽만 글자로 찍고 테두리(o)는 바깥에 저절로 두른다. 한 줄이 8글자면 왼쪽 절반이고, 오른쪽은 거울처럼 뒤집는다.
# 대문자는 테두리를 두르지 않는 가는 부분이다.
GRIDS = {
    "swimming_crab": ("o:1c3440 d:3c6874 m:5c949c l:a0ccc4 w:e8f0dc c:4c80c0 e:f08858 K:101418 L:3c6c88", """
........
..ee....
.ecc....
.cc.....
.cc..K..
..cc.mmm
...cmmll
.mmmmlwl
..dmmmll
...dmmmm
.L..dmmm
L.LL.ddd
L.L.....
..L.L...
.L..L...
........"""),
    "snow_crab": ("o:3c2414 d:7c5030 m:a87448 l:cca070 w:ecd4a8 K:181010 M:9c6c44 D:644028 c:b88860", """
........
....cc..
...cc...
MMM.c...
D..MM.cK
.MM..mmm
M..MMmml
D....mlw
.MMMMmlw
M....mml
D.MMMdmm
.M...ddd
.D..M...
...M....
...D....
........"""),
    "mitten_crab": ("o:2c2414 d:5c5028 m:84783c l:b0a45c w:d8d08c f:6c4424 g:9c6c3c K:101008 L:6c5c30", """
........
.ll.....
.lml....
.gfg.K..
.fgfmmmm
..f.mmll
...mmllw
.L.mmlll
L.Lmmmml
.L.dmdmd
L.Ldmmmm
.L..dddd
L.L.....
..L.....
.L......
........"""),
    "sea_urchin": ("o:180c20 d:301c40 m:4c3064 l:7c549c w:b48cd0 S:3c2454", """
.......S
..S....S
...S.S.S
....SS..
.S..mmmm
..Smmlml
...mmmlw
SS.mlmml
..Smmmlm
.S.mmmml
S..dmmmm
..S.dmdm
.S..Sddd
...S.S.S
..S..S.S
.......S"""),
    "sea_cucumber": ("o:301418 d:6c3430 m:9c5444 l:cc8464 w:f0c094 k:4c2420 t:e8c8a0", """
................
...........mm...
.........mmlmm..
........mlwmlm..
.......mlmmmwm..
......mlwmmmmd..
.....mlmmlmdd...
....mlmmwmmd....
...mlwmmmmdd....
..mlmmmlmdd.....
..mmmmwmmd......
.tmwmmmmd.......
.ttkmmdd........
.t.tddd.........
................
................"""),
    "sea_squirt": ("o:64140c d:b03418 m:e85c28 l:fc9048 w:fcc888 k:7c1c10", """
................
....mmm.........
...mkkkm..mm....
...mmkmm.mkkm...
....mllm.mmmm...
....mmwlmmllm...
...mlmmmmmmmm...
..mmmmmllmmlmm..
..mllmmwlmmmmd..
.mmlwmmmmmllmd..
.mmmmmllmmlwmdd.
.mlmmmwlmmmmmdd.
.mmmllmmmllmmd..
..mmmmmmmmmdd...
...dddddddd.....
................"""),
}


def draw_grid(name):
    codes, text = GRIDS[name]
    colors = {pair[0]: rgb(pair[2:]) for pair in codes.split()}
    grid = [row if len(row) == SIZE else row + row[::-1] for row in text.split()]
    if len(grid) != SIZE or any(len(row) != SIZE for row in grid):
        raise ValueError(f"{name}: {len(grid)}줄, {[len(row) for row in text.split()]}")
    at = lambda x, y: grid[y][x] if 0 <= x < SIZE and 0 <= y < SIZE else "."
    out = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            letter = at(x, y)
            if letter == "." and any(at(x + i, y + j).islower() for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                letter = "o"
            if letter != ".":
                out.putpixel((x, y), (*colors[letter], 255))
    return out


SHAPES = {f.__name__: f for f in (
    squid, cuttlefish, octopus, long_arm_octopus, webfoot_octopus,
    oyster, mussel, scallop, abalone, turban_shell, cockle, freshwater_clam, pond_snail,
    lobster, spiny_lobster, mantis_shrimp, freshwater_prawn, shrimp,
    cooked_clam, cooked_cockle, cooked_freshwater_clam, cooked_mussel, cooked_scallop, cooked_oyster, cooked_abalone,
    cooked_turban_shell, cooked_pond_snail, cooked_sea_urchin, cooked_sea_squirt,
)}


def draw(name):
    if name in GRIDS:
        return draw_grid(name)
    canvas = Canvas()
    SHAPES[name](canvas)
    return canvas.finish()
