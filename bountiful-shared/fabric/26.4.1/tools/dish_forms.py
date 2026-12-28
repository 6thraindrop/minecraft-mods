"""요리 그림의 틀. 그릇과 음식의 모양을 16x16 글자로 적고, 색을 넣어 그린다.

그림체는 함께 쓰는 MIT 그림(tools/third_party)에 맞춘다: 나무 그릇, 두 칸쯤 되는 알록달록한 건더기, 왼쪽 위에서 오는 빛.
"""
import random
import zlib

from PIL import Image

import dish_pixels
import textures
from pixel import ramp

GLASS = {"g": "5d8fc2", "h": "b3cfec", "i": "d4e5f7"}
# 그릇의 색. 숫자가 클수록 밝고, 0과 3은 테두리다
VESSELS = {
    "wood": ("1f1502", "302109", "3a2706", "3f2b0b", "533909", "714f0f"),
    "china": ("5b6272", "8f97a8", "aab1c0", "79818f", "ccd2dc", "eef1f6"),
    "black": ("0d0d11", "1a1a20", "22222a", "2b2b34", "393944", "52525f"),
    "blue": ("16283f", "24446c", "2c5482", "1f3a5c", "3a6a9e", "5a8fc4"),
    "clay": ("3f1c10", "6a3018", "7c3a1e", "552512", "984a28", "bc6638"),
    "brass": ("5c3d08", "8a6210", "a07418", "6e4a0a", "c29a30", "e8c85c"),
}
COLORS = {
    "rice": "f8f3e6", "yolk": "f7bf2c", "egg": "f8d85a", "white": "fdf8ee", "cream": "f4e8cc", "milk": "fbf7f0", "beef": "7c4632", "dark": "4e2a1c", "pork": "cc8c6a", "ham": "e88a84", "bacon": "b8483a",
    "chicken": "dca864", "fried": "c98a34", "crust": "b06c2a", "bread": "d9a45a", "toast": "c98c44", "dough": "f0dcae", "scallion": "68ac3c", "green": "4d8c3b", "deep": "2f6a2c", "lettuce": "8cc44c", "avocado": "a4c25a",
    "kimchi": "d6462c", "chili": "d42a1c", "gochu": "b8281a", "tofu": "fbf3df", "nori": "26351f", "carrot": "f08424", "onion": "f2e8dc", "redonion": "a84a7c", "tomato": "da3a20", "cheese": "f7c948", "mozz": "fdf2d0", "mush": "a67e54", "wood_ear": "3c2c28",
    "shrimp": "f68c68", "clam": "d8c09a", "crab": "e2522c", "whitefish": "f2e4cf", "salmon": "f58a58", "tuna": "c93c48", "roe": "f4682c", "caviar": "2a2a34", "octopus": "b65468", "squid": "efe0dc", "corn": "f5cd3e", "bean": "7a2c30", "blackbean": "34242a", "chickpea": "dcb66c", "lentil": "a8743c",
    "potato": "e8c86c", "sweetpotato": "e2923c", "taro": "c8b4c8", "sesame": "f0e2ba", "lemon": "f8e04c", "lime": "9ccc3c", "nut": "a9713a", "garlic": "f5edd6", "basil": "3f8a34", "purple": "7c3c8c", "eggplant": "57305c", "beet": "a02048", "radish": "f6f2ee", "pepper": "3c342e", "red": "c8281e", "orange": "f58c1e", "yellow": "f8d23c",
    "choco": "5a3018", "caramel": "c8782c", "honey": "eda32c", "berry": "8c1e50", "strawberry": "e23c48", "blueberry": "4a4a9c", "mango": "fcb42c", "peach": "f8a86c", "pink": "f4a0b0", "matcha": "8cb04c", "tea": "c8702c", "curry": "d8982c", "brown": "8a5430", "soy": "5a2c14", "glass": "e6eef4",
}


def hexed(name):
    return COLORS.get(name, name)


def shades(color, steps=6, contrast=0.85):
    """어두운 색부터 밝은 색까지."""
    return [(*rgb, 255) for rgb in ramp("#" + hexed(color), steps, contrast)]


def solid(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Art:
    def __init__(self, dish_id):
        self.image = Image.new("RGBA", (16, 16))
        self.random = random.Random(zlib.crc32(dish_id.encode()))

    def fill(self, cells, color, rough=0.45, outline=True, soft=False):
        """한 덩어리. 위와 왼쪽 가장자리는 밝고 아래와 오른쪽은 어둡다. rough는 얼룩진 정도."""
        tones = shades(color)
        cells = set(cells)
        for x, y in cells:
            level = 3
            if self.random.random() < rough:
                level += self.random.choice((-1, 1))
            if (x, y + 1) not in cells or (x + 1, y) not in cells:
                level = (1 if outline else 2) + (1 if soft else 0)
            elif (x, y - 1) not in cells or (x - 1, y) not in cells:
                level = 4 if not outline else max(level, 3)
            self.image.putpixel((x, y), tones[max(0, min(5, level))])

    def chunks(self, cells, colors, size=2.0):
        """건더기 무더기. 가까운 칸끼리 두세 칸씩 묶어 색을 정한다. 앞에 적은 색이 많이 나온다."""
        cells = sorted(set(cells))
        if len(colors) == 1:
            self.fill(cells, colors[0], 0.6, outline=False)
            return
        weights = [2.2] + [1.3] * (len(colors) - 1)
        seeds = []
        for x, y in cells:
            if all(abs(x - a) + abs(y - b) >= size for a, b, _ in seeds):
                seeds.append((x, y, None))
        self.random.shuffle(seeds)
        # 모든 색이 한 번씩은 나오게 한다
        picks = list(range(len(colors))) + self.random.choices(range(len(colors)), weights, k=max(0, len(seeds) - len(colors)))
        seeds = [(x + self.random.uniform(-0.4, 0.4), y + self.random.uniform(-0.4, 0.4), i, pick) for i, ((x, y, _), pick) in enumerate(zip(seeds, picks))]
        owner = {(x, y): min(seeds, key=lambda s: (s[0] - x) ** 2 + (s[1] - y) ** 2) for x, y in cells}
        for (x, y), seed in owner.items():
            tones = shades(colors[seed[3]])
            same = lambda dx, dy: owner.get((x + dx, y + dy), (None,) * 4)[2] == seed[2]
            level = 4 if not same(0, -1) else 3
            if not same(0, 1) or not same(1, 0):
                level = 2 if same(0, -1) or same(-1, 0) else 3
            if (x, y + 1) not in owner:
                level = min(level, 2)
            self.image.putpixel((x, y), tones[level])

    def liquid(self, cells, color):
        """국물. 가장자리는 어둡고 위쪽에 빛이 비친다."""
        tones = shades(color)
        cells = set(cells)
        top = min(y for _, y in cells)
        for x, y in cells:
            edge = sum((x + dx, y + dy) not in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            level = 2 if edge and y > top else 3 + (self.random.random() < 0.3)
            self.image.putpixel((x, y), tones[level])

    def strands(self, cells, color, sauce=None):
        """국수 가닥."""
        tones, other = shades(color), shades(sauce or color)
        cells = set(cells)
        for x, y in cells:
            # 가닥은 세 칸마다 한 칸씩 오르내린다
            level = (4, 1, 3)[(y + x // 3 % 2 + (x // 6)) % 3]
            if (x, y - 1) not in cells:
                level = 4
            self.image.putpixel((x, y), (other if sauce and (x * 7 + y * 5) % 11 < 4 else tones)[level])

    def draw(self, rows, top=0, vessel=None, **colors):
        """글자로 적은 모양. 색 이름을 준 글자는 덩어리로 칠하고, 그 글자가 있는 칸을 돌려준다."""
        found = {}
        for y, row in enumerate(rows.split()):
            for x, char in enumerate(row):
                if char != ".":
                    found.setdefault(char, []).append((x, y + top))
        for char, cells in found.items():
            if char.isdigit():
                for cell in cells:
                    self.image.putpixel(cell, solid(VESSELS[vessel][int(char)]))
            elif char in GLASS:
                for cell in cells:
                    self.image.putpixel(cell, solid(GLASS[char]))
            elif char in colors:
                # 그릇과 병, 상표는 매끈하다
                self.fill(cells, colors[char], 0.1 if char in "PQKWGR" else 0.45)
        return found

    def stamp(self, name, cx, cy):
        rows, colors = STAMPS[name]
        rows = rows.split()
        left, top = round(cx - len(rows[0]) / 2), round(cy - len(rows) / 2)
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char != "." and 0 <= left + x < 16 and 0 <= top + y < 16:
                    level = 4 if y == 0 or char.islower() else 2 if y == len(rows) - 1 else 3
                    self.image.putpixel((left + x, top + y), shades(colors[char.upper()])[level])


# 요리 위에 얹는 것
STAMPS = {
    "egg": (".WWW. WWYYW WYYYW .WWW.", {"W": "white", "Y": "yolk"}),
    "halfegg": (".WW. WYYW WYYW .WW.", {"W": "white", "Y": "yolk"}),
    "shrimp": (".AAA. AA.AA A...T .A.T.", {"A": "shrimp", "T": "crab"}),
    "bigshrimp": ("..AAAA. .AA..AA AA...AA AA...TT .AAA...", {"A": "shrimp", "T": "crab"}),
    "clam": (".AAA. ABABA AABAA .AAA.", {"A": "clam", "B": "nut"}),
    "mussel": (".KKK. KOOOK .KKK.", {"K": "32303e", "O": "orange"}),
    "lemon": (".YYY. YWYWY .YYY.", {"Y": "lemon", "W": "white"}),
    "lime": (".YYY. YWYWY .YYY.", {"Y": "6aa82c", "W": "d8ec9c"}),
    "leaf": ("..GG .GgG GgG. GG..", {"G": "green"}),
    "herb": ("G.G GGG .G.", {"G": "green"}),
    "basil": (".GG. GGGG GG..", {"G": "basil"}),
    "nori": ("NNN NNN NNN NNN", {"N": "nori"}),
    "chili": ("..R .RR RR. R..", {"R": "chili"}),
    "chiliring": (".R. R.R .R.", {"R": "chili"}),
    "tofu": ("WWW WWW WWW", {"W": "tofu"}),
    "mush": (".MMM. MMMMM ..S.. ..S..", {"M": "mush", "S": "cream"}),
    "naruto": (".WWW. WPPPW WPWPW .WWW.", {"W": "white", "P": "e8688c"}),
    "ball": (".BB. BBBB BBBB .BB.", {"B": "beef"}),
    "fishball": (".BB. BBBB BBBB .BB.", {"B": "whitefish"}),
    "crab": ("A...A AA.AA .AAA. AAAAA A.A.A", {"A": "crab"}),
    "fish": ("T..FFF. TTFFFFE TTFFFFF T..FFF.", {"F": "9ab0bc", "T": "6c8492", "E": "pepper"}),
    "cherry": ("..S .S. RR. RR.", {"R": "c81e30", "S": "deep"}),
    "olive": ("OO OR", {"O": "6e8c2c", "R": "chili"}),
    "mint": ("G.G. GGGG .GG.", {"G": "3c9a48"}),
    "umbrella": ("..P.. .PYP. PYPYP ..S..", {"P": "e84868", "Y": "yellow", "S": "nut"}),
    "orange": (".OOO. OWOWO .OOO.", {"O": "orange", "W": "fbd89c"}),
    "sour": (".WW. WWWW .WW.", {"W": "milk"}),
    "drum": ("BBB.. BBBB. BBBBB .BB.W ...WW", {"B": "b8742c", "W": "white"}),
    "sausage": (".SSSSS SSSSSS SSSSS.", {"S": "a8442c"}),
    "broccoli": (".GGG. GGGGG .GSG. ..S..", {"G": "green", "S": "lettuce"}),
    "pickle": (".YYY. YYYYY .YYY.", {"Y": "f4d43c"}),
    "squid": (".SS. S..S .SS.", {"S": "squid"}),
    "tentacle": (".TTT. T...T T.TT. .T...", {"T": "octopus"}),
    "corn": ("CCC CCC CCC", {"C": "corn"}),
    "strawberry": (".GG. RRRR RRRR .RR.", {"R": "strawberry", "G": "green"}),
    "scoop": (".WWW. WWWWW WWWWW", {"W": "cream"}),
    "stick": ("...S ..S. .S.. S...", {"S": "nut"}),
    "butter": ("BBB BBB", {"B": "f8e070"}),
    "tomato": (".RR. RRRR .RR.", {"R": "tomato"}),
    "cream": ("..W.. .WWW. WWWWW", {"W": "milk"}),
    "kernel": ("NN NN", {"N": "nut"}),
    "carrotdisc": (".CC. CCCC .CC.", {"C": "carrot"}),
    "carrotbit": ("CC. CCC .C.", {"C": "carrot"}),
    "mangocube": ("MM. MMM MMM", {"M": "mango"}),
    "redbean": (".BBB. BBBBB BBBBB", {"B": "bean"}),
    "honeydrop": ("H.. HH. .HH", {"H": "honey"}),
    "breadcube": ("BBB BBB BBB", {"B": "toast"}),
    "sesamebits": ("S..S .... .S.. ...S", {"S": "white"}),
    "ricecake": ("..WW .WWW WWW. WW..", {"W": "white"}),
    "blue": ("BB BB", {"B": "blueberry"}),
    "pistachio": ("P.P .P. P..", {"P": "8cb43c"}),
    "syrupball": (".BB. BBBB BBBB .BB.", {"B": "a8501c"}),
    "flower": ("W.W .Y. W.W", {"W": "white", "Y": "yolk"}),
    "ginseng": ("..G.. .WWW. ..W.. .WWW. W...W", {"G": "green", "W": "d8b878"}),
    "bean": ("BB. .BB", {"B": "a86c40"}),
    "scallion": ("SS.. ..SS .S.. ...S", {"S": "scallion"}),
    "wasabi": (".G. GGG", {"G": "98c040"}),
    "ring": (".SSS. SS.SS S...S SS.SS .SSS.", {"S": "f8e8e0"}),
    "redring": (".SSS. SS.SS S...S SS.SS .SSS.", {"S": "f0a07c"}),
    "scallop": (".WW. WWWW WWWW .WW.", {"W": "f8e0b8"}),
    "oyster": (".SSS. SOOOS SOOOS .SSS.", {"S": "746c68", "O": "e0dccc"}),
    "urchin": ("UUU. UUUU .UUU", {"U": "f0981c"}),
    "snail": (".SS.. SKSS. SSSSS .SSS.", {"S": "5c4a30", "K": "a88c5c"}),
    "conch": ("...CC .CCWC CCWWC CCCC.", {"C": "c08858", "W": "f8dcc8"}),
    "abalone": (".AAA. ABBBA ABBBA .AAA.", {"A": "5c706c", "B": "e8cc90"}),
    "squirt": (".RR. RORR RRRO .RR.", {"R": "e85830", "O": "f8a850"}),
    "cuke": ("KKKK. KDKDK .KKKK", {"K": "4c4030", "D": "86704c"}),
    "cockle": (".BBB. BWBWB .BBB.", {"B": "a06444", "W": "ecd4b4"}),
    "smallclam": (".BB. BYBB .BB.", {"B": "4c4a3c", "Y": "d0bc60"}),
    "crableg": ("RR... .RRR. ...RR ....R", {"R": "crab"}),
    "fishhead": ("..FFF .FFEF FFFFF .FFF.", {"F": "8c9ca4", "E": "pepper"}),
}

# ---- 그릇에 담은 것. X는 음식이 들어가는 자리다 ----

SMALL = """
................ ................ ................ ................ .....XXXXX...... ....XXXXXXXX.... ...3XXXXXXXX3... ..35XXXXXXXX50..
..322XXXXXX220.. ..354222222440.. ...1555555540... ....00455400.... ......0000...... """
# 국물은 볼록하지 않고 평평하게 담긴다
FLAT = """
................ ................ ................ ................ ................ ....33333333.... ..33XXXXXXXX33.. .35XXXXXXXXXX50. .354XXXXXXXX440.
.35544444444440. ..355544444430.. ...3555444430... ....00444400.... ......0000...... """
DEEP = """
................ ................ ................ ....33333333.... ..33XXXXXXXX33.. .3XXXXXXXXXXXX3. 35XXXXXXXXXXXX53 354XXXXXXXXXX443 3544XXXXXXXX4443
.35544444444430. .35555444444430. ..355544444430.. ...3554444430... ....00000000.... """
PLATE = """
................ ................ ................ ................ .....XXXXX...... ...XXXXXXXXX.... ..XXXXXXXXXXXX.. ..XXXXXXXXXXXX.. .XXXXXXXXXXXXXX.
34XXXXXXXXXXXX43 354XXXXXXXXXX450 .355XXXXXXXX530. ..33455555400... ....33000000.... """
DISH = """
................ ................ ................ ................ ................ ................ ................ ....33333333....
..334444444433.. .34555555555443. 3455555555555543 3445555555555440 .34444444444430. ...0000000000... """
SPOTS = {"flat": ((5.5, 6.5), (10, 7), (7.5, 7)), "small": ((5.5, 5), (9.5, 5.5), (7.5, 6.5)), "deep": ((4.5, 5.5), (10.5, 5.5), (7.5, 7), (7.5, 4.5)), "plate": ((5, 6.5), (10.5, 7), (7.5, 9), (7.5, 5)), "dish": ((12, 8.5), (4, 9.5), (9, 10))}


def stamps(art, names, spots):
    for name, (x, y) in zip(names, spots):
        art.stamp(name, x, y)


def bowl(rows, vessel, spots, how):
    def form(art, colors, toppings):
        cells = art.draw(rows, vessel=vessel)["X"]
        how(art, cells, colors)
        stamps(art, toppings, SPOTS[spots])
    return form


def heap(art, cells, colors):
    art.chunks(cells, colors)


def soup(art, cells, colors):
    """국물 위로 건더기가 군데군데 나온다."""
    art.liquid(cells, colors[0])
    if len(colors) > 1:
        inner = [(x, y) for x, y in cells if all((x + dx, y + dy) in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        island = [cell for cell in inner if (cell[0] // 2 + cell[1] // 2) % 2 == 0 or art.random.random() < 0.2]
        art.chunks(island, colors[1:], 2)


def over(art, cells, colors):
    """밥 위에 얹은 것. 첫 색이 밥이고 왼쪽 아래로 보인다."""
    art.fill(cells, colors[0], 0.6, outline=False)
    if len(colors) > 1:
        art.chunks([(x, y) for x, y in cells if x + (y - 6) * -1 >= 5 or y <= 4], colors[1:])


def noodles(art, cells, colors):
    """첫 색은 국수, 둘째 색은 국물이나 소스, 나머지는 고명."""
    top = min(y for _, y in cells)
    art.liquid(cells, colors[1])
    art.strands([(x, y) for x, y in cells if (x - 7.5) ** 2 / 26 + (y - top - 2) ** 2 / 5 < 1.05], colors[0])
    if len(colors) > 2:
        art.chunks([(x, y) for x, y in cells if x >= 8 and y <= top + 2], colors[2:])


def pasta(art, cells, colors):
    art.strands(cells, colors[0], colors[1])
    if len(colors) > 2:
        art.chunks([(x, y) for x, y in cells if (x - 7.5) ** 2 / 14 + (y - 6.5) ** 2 / 5 < 1], colors[2:])


def snow(art, cells, colors):
    """빙수처럼 하얗게 쌓고 위에 끼얹는다."""
    art.fill(cells, colors[0], 0.3, outline=False)


# ---- 접시에 놓은 것 ----

def plated(rows, top=0, vessel="china", spots=SPOTS["dish"], **letters):
    """letters는 글자마다 몇 번째 색인지."""
    def form(art, colors, toppings):
        if vessel:
            art.draw(DISH, vessel=vessel)
        art.draw(rows, top, **{char: colors[min(index, len(colors) - 1)] if isinstance(index, int) else index for char, index in letters.items()})
        stamps(art, toppings, spots)
    return form


STEAK = "......AAAAA..... ....AAAAAAABA... ...AABAAAABAAA.. ..AAAABAABAAAA.. ..AAAAABAAAAA... ...AABAABAAA.... ....AAAAAA......"
FILLET = ".......AAAAA.... .....AAAAAAAAA.. ...AAAAAAAAAAA.. ..AAAAAAAAAAA... ..BAAAAAAAAB.... ...BBBBBBBB....."
FISH = ".T....AAAAA..... .TT.AAAAAAAAA... ..TTAAAAAAAAEA.. ..TTAAAAAAAAAAA. .TT.BBBBBBBBBB.. .T....BBBBBB....."
SAUCED_FISH = ".T....AACAA..... .TT.AACAACAAA... ..TTACAACAACEA.. ..TTAACAACAAAAA. .TT.CCACCACCAC.. .T...CCCCCCCC..."
CUTLET = "...AA.AA.AA.AA.. ..ABAABAABAABA.. ..ABAABAABAABA.. ..ABAABAABAABA.. ..ABAABAABAABA.. ..AAAAAAAAAAAA.. ...CCCCCCCCCC..."
SASHIMI = "....AA.AA.AA.... ...ABAABAABAA... ..ABAABAABAAA... ..BAABAABAABAA.. .AABAABAABAAB... ..AA.AA.AA.AA..."
OMELET = "......AAAAA..... ....AAAAAAAAA... ...AAAAAAAAAAA.. ..AAABAAABAAAAA. ..AAAABAAABAAA.. ..AAAAAAAAAAAA.. ...AAAAAAAAA...."
CRAB = ".AA..........AA. A..A........A..A AA.A.AAAAAA.A.AA .AAA.EAAAAE.AAA. ..AAAAAAAAAAAA.. ...AAAAAAAAAA... .AA.AAAAAAAA.AA. A..A.AAAAAA.A..A ...A..A..A..A..."
LOBSTER = "..AAA......AAA.. .AAA.A....A.AAA. .AAAAA....AAAAA. .AAAA..AA..AAAA. ..AAA.EAAE.AAA.. ....AAAAAAAA.... ...A.AAAAAA.A... ..A.ABBBBBBA.A.. ....AAAAAAAA.... ..A..BBBBBB..A.. .....AAAAAA..... ......BBBB...... ....AAAAAAAA.... ....AA.AA.AA...."
OCTOPUS = "......AAAA...... .....AAAAAA..... .....AEAAEA..... .....AAAAAA..... ...AAAAAAAAAA... ..AA.AAAAAA.AA.. .AA.AA.AA.AA.AA. .A..AA....AA..A. .AA..AA..AA..AA."
# 껍데기에 담긴 것 세 개. 조개, 굴, 전복, 성게에 쓴다
SHELLS = "......AAAAA..... .....AABBBA..... .....ABBBBA..... .....AABBAA..... ..AAAAA.AAAAA... .AABBBA.ABBBAA.. .ABBBBA.ABBBBA.. .AABBAA.AABBAA.. ..AAAA...AAAA..."
SCALLOP = "....ABABABA..... ..ABABABABABA... .AABCCCCCCCBAA.. .ABCCCCCCCCCBA.. .AACCCCCCCCCAA.. ..AACCCCCCCAA... ...AABCCCBAA.... .....ABBBA...... ....AAAAAAA....."
SQUID = "..AA............ .AAAAABAABA..T.. AAAAABAABAAATT.. AAAAABAABAAAATTT AAAAABAABAAATT.. .AAAAABAABA..TT. ..AA............"
CONCH = "...........AA... .........AABA... .......AABAAB... .....AABAABAA... ...AAABAABAAA... ..AACCCABAAA.... ..ACCCCCAAA..... ..ACCCCCAA...... ...AACCAA......."
MANTIS = "..........AAA... .....ABABAAEA... ..ABABABABAAA... .TABABABABA..... TT..........AAA. .....ABABABAAEA. ..ABABABABABAAA. .TABABABABAB.... TT.............."
GUNKAN = "......BBBB...... .....BBBBBB..... .....NNNNNN..... .....NNNNNN..... ..BBBB.NN.BBBB.. .BBBBBB..BBBBBB. .NNNNNN..NNNNNN. .NNNNNN..NNNNNN. ..NNNN....NNNN.."
NIGIRI = ".....AAAAA...... ...AAAABAAAAA... ..AABAAAAABAAAA. ..AAAABAAAAABAA. ..RAAAAAAAAAARR. ..RRRRRRRRRRRR.. ...RRRRRRRRRR..."
THREE = "......AAAA...... .....AAAAAA..... .....AAAAAA..... .....AAAAAA..... ...BBBAAAACCC... ..BBBBBBCCCCCC.. ..BBBBBBCCCCCC.. ..BBBBBBCCCCCC.. ...BBBB..CCCC..."
CRESCENTS = ".....AAAAA...... ...AADADADAA.... ..AAAAAAAAAAA... ..AAAAAAAAAAA... ...AAAAAAAAA.... .......BBBBB.... .....BBEBEBEBB.. ....BBBBBBBBBBB. ....BBBBBBBBBBB. .....BBBBBBBBB.."
ONE_CRESCENT = "......AAAAA..... ....AAAAAAAAA... ...AAAAAAAAAAA.. ..AAAAAAAAAAAAA. ..AAAAAAAAAAAAA. ..BABABABABABAB. ...BBBBBBBBBBB.."
BAO = "......AAAA...... .....ABAABA..... ....AABAABAAA... ...AABAAAABAAA.. ..AABAAAAAABAAA. ..AAAAAAAAAAAAA. ..AAAAAAAAAAAAA. ...AAAAAAAAAAA.. ....AAAAAAAAA..."
ROUND = ".....AAAAAA..... ...AAAAAAAAAA... ..AAAAAAAAAAAA.. ..AAAAAAAAAAAA.. .AAAAAAAAAAAAAA. .AAAAAAAAAAAAAA. .BAAAAAAAAAAAAB. ..BBBBBBBBBBBB.. ...BBBBBBBBBB..."
CROISSANT = "......AAAA...... ....AABAABAA.... ...ABAAAAAABA... ..AABAAAAAABAA.. .AABAAA..AAABAA. .ABAAA....AAABA. AABAA......AABAA AAAA........AAAA .AA..........AA."
MUFFIN = ".....AAAAAA..... ...AAAAAAAAAA... ..AAAAAAAAAAAA.. ..AAAAAAAAAAAA.. ..AAAAAAAAAAAA.. ...BCBCBCBCBC... ...BCBCBCBCBC... ....CBCBCBCB.... ....CBCBCBCB.... .....BBBBBB....."
TART = "....AAAAAAAA.... ..AABBBBBBBBAA.. .ABBBBBBBBBBBBA. .ABBBBBBBBBBBBA. .AABBBBBBBBBBAA. .AAAABBBBBBAAAA. ..AACAACAACAAA.. ...ACAACAACAA... ....AAAAAAAA...."
LATTICE = "....AAAAAAAA.... ..AABABBABBAAA.. .ABAABAABAABBAA. .AABBABBABBABBA. .ABAABAABAABAAA. .AAAABBABBAAAAA. ..AACAACAACAAA.. ...ACAACAACAA... ....AAAAAAAA...."
FLATBREAD = "......AAAAA..... ....AAAAAAAAA... ...AAABAAAAABA.. ..AAAAAAABAAAAA. .AABAAAAAAAABAA. .AAAAABAAAAAAA.. .AAAAAAAAABAA... ..AABAAAAAAA.... ...AAAAAAA......"
DISC = "................ .....AAAAAA..... ...AAXXXXXXAA... ..AXXXXXXXXXXA.. .AXXXXXXXXXXXXA. .AXXXXXXXXXXXXA. .AAXXXXXXXXXXAA. ..AAXXXXXXXXAA.. ...AAAAAAAAAA... .....AAAAAA....."
CAKE = "....AAAAAAAA.... ..AAAAAAAAAAAA.. .AAAAAAAAAAAAAA. .AAAAAAAAAAAAAA. .BAAAAAAAAAAAAB. .BBBAAAAAAAABBB. .CCCBBBBBBBBCCC. .BBCCCCCCCCCCBB. .BBBBBBBBBBBBBB. ..BBBBBBBBBBBB.. ....BBBBBBBB...."
CAKE_SLICE = "..........AAA... .......AAAAAAA.. ....AAAAAAAAAAA. ..AAAAAAAAAAAAB. .AAAAAAAAABBBBB. .BBBBBBBBBBBBBB. .CCCCCCCCCCCCCC. .BBBBBBBBBBBBBB. .BBBBBBBBBBBB... .BBBBBB........."
LOGS = "................ ..........AAAA.. .......AAAAAAAB. ....AAAAAAAAABB. ..AAAAAAAAABBB.. .AAAAAAAABAAAA.. .AAAAABAAAAAAAB. ..ABAAAAAAAAABB. ..AAAAAAAAABBB.. ..AAAAAABBB..... ...BBBBB........"
SLICES = "................ ....AAAA........ ...ABBBBA..AAAA. ..ABBCCBBAABBBBA ..ABCCCCBABBCCBB ..ABBCCBBABCCCCB ...ABBBBA.BBCCBB ....AAAAAABBBBA. ...ABBBBAAAAAA.. ..ABBCCBBA...... ..ABCCCCBA...... ..ABBCCBBA...... ...ABBBBA....... ....AAAA........"
STICKY_CUBES = "................ ......AAAA...... ....AAAAAAAA.... ....BBAAAACC.... ....BBBBCCCC.... ..AABBBBCCCCAA.. AAAAABBBCCAAAAAA BBAAAACBBBAAAACC BBBBCCCCBBBBCCCC BBBBCCCCBBBBCCCC .BBBCCC..BBBCCC. ...BC......BC..."
JELLY = ".....AAAAAA..... ...AAAAAAAAAA... ...BAAAAAAAAB... ...BBBBBBBBBB... ..BBBBBBBBBBBB.. ..BBBBBBBBBBBB.. ..BBBBBBBBBBBB.. .BBBBBBBBBBBBBB. .CCCCCCCCCCCCCC."

ONTOP = ((7.5, 5), (5, 6.5), (10.5, 6.5), (7.5, 8))


def disc(art, colors, toppings):
    """부침개와 피자. 첫 색은 가장자리다."""
    cells = art.draw(DISC, 3, A=colors[0])["X"]
    art.chunks(cells, colors[1:] or colors)
    stamps(art, toppings, ONTOP)


# ---- 잔과 병. L은 마실 것이다 ----

MARTINI = "................ ................ .ihhhhhhhhhhhg.. ..iLLLLLLLLLg... ...iLLLLLLLg.... ....iLLLLLg..... .....iLLLg...... ......iLg....... .......h........ .......h........ .......h........ .......h........ .......h........ .....hhhhh......"
HIGHBALL = "................ ................ ................ ....ihhhhhhg.... ....iLLLLLLg.... ....iLIILLLg.... ....iLIILLLg.... ....iLLLIILg.... ....iLLLIILg.... ....iLLLLLLg.... ....iMMMMMMg.... ....iMMMMMMg.... ....iMMMMMMg.... ....iggggggg...."
ROCKS = "................ ................ ................ ................ ................ ...ihhhhhhhhg... ...iLLLIIILLg... ...iLIIIIILLg... ...iLIIILLLLg... ...iLLLLLLLLg... ...iLLLLLLLLg... ...iggggggggg... ....gggggggg...."
FLUTE = "................ .....ihhhg...... .....iLLLg...... .....iLLLg...... .....iLLLg...... .....iLLLg...... .....iLLLg...... .....iLLLg...... ......iLg....... .......h........ .......h........ .......h........ .......h........ .....hhhhh......"
COUPE = "................ ................ ................ ..WWWWWWWWWWW... ..iLLLLLLLLLg... ..iLLLLLLLLLg... ...iLLLLLLLg.... .....iLLLg...... .......h........ .......h........ .......h........ .......h........ .....hhhhh......"
HURRICANE = "................ ................ ...ihhhhhhhg.... ...iLLLLLLLg.... ....iLLLLLg..... ....iLLLLLg..... ...iMMMMMMMg.... ...iMMMMMMMg.... ...iMMMMMMMg.... ....iMMMMMg..... .....iMMMg...... .......h........ .......h........ .....hhhhh......"
SNIFTER = "................ ................ ................ ....ihhhhhg..... ...ih.....hg.... ...iLLLLLLLg.... ...iLLLLLLLg.... ...iLLLLLLLg.... ....iLLLLLg..... .....ggggg...... .......h........ .......h........ .....hhhhh......"
SHOT = "................ ................ ................ ................ ................ ....ihhhhhhg.... ....iLLLLLLg.... ....iLLLLLLg.... .....iLLLLg..... .....iLLLLg..... .....iLLLLg..... .....gggggg....."
TOKKURI = "................ ....PPPP........ .....PP......... .....PP......... ....PPPP........ ...PPPPPP....... ..PPPPPPPP...... ..BBBBBBBB...... ..PPPPPPPP...... ..PPPPPPPP...... ..PPPPPPPPQQQQQ. ..PPPPPPPPQLLLQ. ...PPPPPP.QQQQQ. ....PPPP...QQQ.."
TALL_BOTTLE = "......KKKK...... ......KKKK...... .......GG....... .......GG....... ......GGGG...... .....GGGGGG..... ....GGGGGGGG.... ....GGGGGGGG.... ....WWWWWWWW.... ....WWMMMMWW.... ....WWMMMMWW.... ....WWWWWWWW.... ....GGGGGGGG.... ....GGGGGGGG.... .....GGGGGG....."
SQUARE_BOTTLE = "................ ......KKKK...... ......KKKK...... .......LL....... .....ihhhhg..... ...ihLLLLLLhg... ...iLLLLLLLLg... ...iWWWWWWWWg... ...iWWMMMMWWg... ...iWWMMMMWWg... ...iWWWWWWWWg... ...iLLLLLLLLg... ...iLLLLLLLLg... ....gggggggg...."
TEACUP = "................ ................ ................ ................ ...PPPPPPPPPP... ..PLLLLLLLLLLP.. ..PPLLLLLLLLPP.. ..PPPPPPPPPPPP.. ..PPPPPPPPPPPP.. ..PPPPPPPPPPPP.. ...PPPPPPPPPP... ...PPPPPPPPPP... ....PPPPPPPP.... .....PPPPPP....."
GLASS_TEA = "................ ................ ....ihhhhhhg.... ....iLLLLLLg.... ....iLLLLLLg.... .....iLLLLg..... .....iLLLLg..... ....iLLLLLLg.... ....iLLLLLLg.... ....iLLLLLLg.... .....gggggg..... ...hhhhhhhhhh... ....gggggggg...."

COPPER_MUG = "................ ................ ................ ................ ..PPPPPPPPP..... ..PLLLLLLLPPPP.. ..PPLLLLLPP..PP. ..PPPPPPPPP...P. ..PPPPPPPPP...P. ..PPPPPPPPP..PP. ..PPPPPPPPPPPP.. ..PPPPPPPPP..... ..PPPPPPPPP..... ...PPPPPPP......"
BUBBLE = "................ ................ ................ ...ihhhhhhhhg... ...iLLLLLLLLg... ...iLLLLLLLLg... ....iLLLLLLg.... ....iLLLLLLg.... ....iLLLLLLg.... ....iLBLLBLg.... ....iBLBLLBg.... .....BLBBLB..... .....iBLBBg..... .....gggggg....."
CROCK_JAR = "................ .....RRRRRR..... ....RRRRRRRR.... .....RRRRRR..... .....PPPPPP..... ...PPPPPPPPPP... ..PPPPPPPPPPPP.. ..PPPPRRRRPPPP.. ..PPPPRRRRPPPP.. ..PPPPRRRRPPPP.. ..PPPPPPPPPPPP.. ..PPPPPPPPPPPP.. ...PPPPPPPPPP... ....PPPPPPPP...."

RIM = ((11.5, 3.5), (4.5, 3), (8, 5))


def drink(rows, spots=RIM, straw=None, **letters):
    """letters는 글자마다 색 이름이나 몇 번째 색인지."""
    def form(art, colors, toppings):
        pick = {char: colors[min(index, len(colors) - 1)] if isinstance(index, int) else index for char, index in letters.items()}
        found = art.draw(rows, **{char: color for char, color in pick.items() if char not in "LMI"})
        for char in "LM":
            if char in found:
                art.liquid(found[char], pick[char])
        if "I" in found:
            art.fill(found["I"], pick.get("I", "glass"), 0.2, outline=False)
        if straw:
            for x, y in straw:
                art.image.putpixel((x, y), shades(colors[-1] if len(colors) > 2 else "strawberry")[3 if y % 2 else 4])
        stamps(art, toppings, spots)
    return form


# ---- 다른 모드 그림의 색만 바꾼 것 ----

def tinted(source, *groups):
    """groups는 원본에서 바꿀 색들이다. 요리에 적은 색을 차례로 넣는다. 색이 모자라면 원래 색을 둔다."""
    def form(art, colors, toppings):
        image = textures.load(source)
        pixels = image.load()
        for group, color in zip(groups, colors):
            wanted = {code for code in group.split()}
            spots = [(x, y) for x in range(16) for y in range(16) if pixels[x, y][3] and "%02x%02x%02x" % pixels[x, y][:3] in wanted]
            light = {spot: sum(a * b for a, b in zip(pixels[spot][:3], (0.3, 0.59, 0.11))) for spot in spots}
            low, high = min(light.values()), max(light.values())
            tones = shades(color)
            for spot in spots:
                pixels[spot] = tones[round((light[spot] - low) / max(high - low, 1) * 3.6 + 0.8)]
        art.image = image
        stamps(art, toppings, ONTOP)
    form.source = source
    return form


CR, FD, SF, SC, SU, CU = "croptopia-refabricated/item/", "farmersdelight/item/", "simplefarming/item/", "seed-to-cellar/item/", "sushigocrafting/item/", "customized/item/"

STRAW = [(9, y) for y in range(1, 6)] + [(10, 0)]
FORMS = {
    # 그릇
    "soup": bowl(FLAT, "wood", "flat", soup), "soupw": bowl(FLAT, "china", "flat", soup), "pot": bowl(DEEP, "black", "deep", soup), "stew": bowl(DEEP, "wood", "deep", soup), "clay": bowl(DEEP, "clay", "deep", soup), "broth": bowl(DEEP, "china", "deep", soup), "bluebowl": bowl(DEEP, "blue", "deep", soup),
    "mix": bowl(SMALL, "wood", "small", heap), "mixw": bowl(SMALL, "china", "small", heap), "bigmix": bowl(DEEP, "china", "deep", heap), "hotmix": bowl(DEEP, "black", "deep", heap), "claymix": bowl(DEEP, "clay", "deep", heap), "brassmix": bowl(DEEP, "brass", "deep", heap),
    "over": bowl(DEEP, "blue", "deep", over), "overw": bowl(DEEP, "china", "deep", over), "overwood": bowl(DEEP, "wood", "deep", over),
    "ramen": bowl(DEEP, "china", "deep", noodles), "ramenb": bowl(DEEP, "blue", "deep", noodles), "ramenk": bowl(DEEP, "black", "deep", noodles), "coldnoodle": bowl(DEEP, "brass", "deep", noodles),
    "pasta": bowl(PLATE, "china", "plate", pasta), "pastaw": bowl(PLATE, "wood", "plate", pasta),
    "heap": bowl(PLATE, "wood", "plate", heap), "heapw": bowl(PLATE, "china", "plate", heap), "heapb": bowl(PLATE, "blue", "plate", heap), "heapc": bowl(PLATE, "clay", "plate", heap), "heapk": bowl(PLATE, "black", "plate", heap),
    "makgeolli": bowl(FLAT, "brass", "flat", soup),
    # 접시
    "steak": plated(STEAK, 4, A=0, B=1), "steakk": plated(STEAK, 4, "black", A=0, B=1), "fillet": plated(FILLET, 5, A=0, B=1), "filletk": plated(FILLET, 5, "black", A=0, B=1), "fish": plated(FISH, 5, A=0, B=1, T=0, E="pepper"), "fishk": plated(FISH, 5, "black", A=0, B=1, T=0, E="pepper"), "saucefish": plated(SAUCED_FISH, 5, A=0, C=1, T=0, E="pepper"), "saucefishb": plated(SAUCED_FISH, 5, "blue", A=0, C=1, T=0, E="pepper"),
    "cutlet": plated(CUTLET, 4, A=0, B=1, C=2), "sashimi": plated(SASHIMI, 5, "blue", A=0, B=1), "sashimiw": plated(SASHIMI, 5, "wood", A=0, B=1), "omelet": plated(OMELET, 4, A=0, B=1), "crab": plated(CRAB, 3, None, A=0, E="pepper"), "saucecrab": plated(CRAB, 3, "china", A=0, E="pepper"), "lobster": plated(LOBSTER, 1, None, A=0, B=1, E="pepper"), "octopus": plated(OCTOPUS, 3, "wood", A=0, E="pepper"),
    "shells": plated(SHELLS, 2, "china", A=0, B=1), "scallop": plated(SCALLOP, 3, None, ((7, 7), (4.5, 6), (10, 6)), A=0, B="crust", C=1), "squid": plated(SQUID, 4, "wood", A=0, B=1, T=0), "conch": plated(CONCH, 2, "clay", A=0, B="4c4434", C=1),
    "mantis": plated(MANTIS, 2, "blue", A=0, B=1, T=1, E="pepper"), "gunkan": plated(GUNKAN, 2, "wood", B=0, N=1),
    "nigiri": plated(NIGIRI, 5, "wood", A=0, B=1, R="rice"), "balls": plated(THREE, 2, "china", A=0, B=1, C=2), "ballsw": plated(THREE, 2, "wood", A=0, B=1, C=2), "mochi": plated(THREE, 3, None, ((7.5, 4.5), (5, 9), (11, 9)), A=0, B=1, C=2),
    "mandu": plated(CRESCENTS, 3, None, A=0, B=0, D=1, E=1), "crescent": plated(ONE_CRESCENT, 4, None, ONTOP, A=0, B=1), "crescentw": plated(ONE_CRESCENT, 3, "china", A=0, B=1), "bao": plated(BAO, 3, "wood", ONTOP, A=0, B=1), "bun": plated(ROUND, 4, None, ONTOP, A=0, B=1), "croissant": plated(CROISSANT, 3, None, A=0, B=1), "muffin": plated(MUFFIN, 3, None, ONTOP, A=0, B=1, C=2),
    "tart": plated(TART, 4, None, ONTOP, A="bread", B=0, C="crust"), "lattice": plated(LATTICE, 4, None, ONTOP, A="bread", B=0, C="crust"), "flat": plated(FLATBREAD, 3, None, ONTOP, A=0, B=1), "cake": plated(CAKE, 3, None, ONTOP, A=0, B=1, C=2), "cakeslice": plated(CAKE_SLICE, 4, None, ((9, 4.5), (5, 6)), A=0, B=1, C=2), "logs": plated(LOGS, 2, None, A=0, B=1), "slices": plated(SLICES, 1, None, A=0, B=1, C=2), "cubes": plated(STICKY_CUBES, 2, None, ONTOP, A=0, B=1, C=2), "jelly": plated(JELLY, 4, None, ((7.5, 4), (6, 9)), A=0, B=1, C=2), "jellyplate": plated(JELLY, 3, "china", ((7.5, 3), (6, 8)), A=0, B=1, C=2),
    "disc": disc,
    # 잔과 병
    "martini": drink(MARTINI, ((11.5, 2.5), (5, 4)), L=0), "highball": drink(HIGHBALL, ((12, 3.5), (4.5, 2.5), (8, 4)), STRAW, L=0, M=1), "rocks": drink(ROCKS, ((11.5, 5), (4.5, 4.5)), L=0), "flute": drink(FLUTE, ((10.5, 2), (5, 1.5)), L=0), "coupe": drink(COUPE, ((12, 3), (4, 3)), L=0, W=1), "hurricane": drink(HURRICANE, ((11.5, 2.5), (4, 2)), [(6, 0), (6, 1), (7, 2), (7, 3)], L=0, M=1), "snifter": drink(SNIFTER, L=0), "shot": drink(SHOT, ((11.5, 5), (4.5, 4.5)), L=0),
    "tokkuri": drink(TOKKURI, L=0, P=1, Q=1, B=2), "wine": drink(TALL_BOTTLE, ((8, 9.5),), G=0, W="cream", M=1, K=2), "liquor": drink(SQUARE_BOTTLE, ((8, 8.5),), L=0, W="cream", M=1, K="crust"), "cup": drink(TEACUP, ((7.5, 5.5), (5, 5.5)), L=0, P=1), "bluetea": drink(TEACUP, ((7.5, 5.5), (5, 5.5)), L=0, P="5a8fc4"), "teacup2": drink(TEACUP, ((7.5, 5),), L=0, P="c8ccd8"), "coppermug": drink(COPPER_MUG, ((6, 3.5),), L=0, P="c8683c"), "bubble": drink(BUBBLE, RIM, [(9, 0), (9, 1), (8, 2), (8, 3)], L=0, B="choco"), "crockjar": drink(CROCK_JAR, L=0, P="8c4c28", R="c8281e"), "teaglass": drink(GLASS_TEA, ((8, 3), (6, 4)), L=0),
    # 색을 바꿔 쓰는 그림
    "bottle": tinted(CR + "apple_juice", "c1813a e3ad1f f5d97d", "9c1017 dd1725 ff5e69"), "smoothie": tinted(CR + "fruit_smoothie", "914189 b45f9a da81ae"), "wineglass": tinted(CR + "wine", "581c31 832e3a c44541"), "beer": tinted(CR + "beer", "c68c03 d2b216 dac93c", "efdf80 fef5ce"), "tea": tinted(CR + "tea", "d9572a e57f48 ffb06e"), "coffee": tinted(CR + "coffee", "382114 543524 73503f", "b08b73 d6bba6 fae7e5"),
    "jug": tinted(FD + "melon_juice", "7a180e ac180d e24334 fa5e39", "43651f 5c872d 6aa02f"), "mug": tinted(FD + "hot_cocoa", "45283c 663931 8f563b af6c4c"), "flask": tinted(SF + "whiskey", "784b05 b27007 bc7608 c97e08 cf8208 ef960a f7b54e"), "milkglass": tinted(CR + "horchata", "dab0ab f1d7cf ffffff"), "slim": tinted(CR + "mead", "ba7d14 c8a11e d8b73b"),
    "jar": tinted(SC + "marmalade", "9a4410 d46a16 f08e24 fab04c"), "crock": tinted(SC + "kimchi", "6b1a1a 9c2a22 c7432c e06a45 f29a73", "6db457 b6d982"), "squeeze": tinted(CU + "ketchup", "700707 920d0d aa0606 a12323 bc1e1e bc2222 b32828 d51b1b f32828 d53b3b f32e2e ff4141 ff8888"), "paste": tinted(CU + "douban", "6a0c0c 760707 9e0000 890b0b 951a1a 9f121e 9b1622 c51616 f00419 c82626 e42727 d13241 f03838 ed505e 701b1b 7c1616 801919 891a24"),
    "powder": tinted(SF + "curry_powder", "3d240e 895020 9c5c25 aa6429 bb6e2c"), "pie": tinted(CR + "cherry_pie", "7c0629 9e1212 c0503a"), "cookie": tinted(CR + "nutty_cookie", "b06b35 d2794a e29c5f e7b16d", "572f1b 613e24", "994420 ad5a36"), "cheesecake": tinted(CR + "cheese_cake", "7c060c 9e1212 b92f2f f08686", "c2ad8a e7cc9f e9d3ab f3dbaf fbe6ba fff1de"), "creamcake": tinted(CR + "tres_leche_cake", "a80a3d da283f f97449", "fbe6ba fff1de ffffff"),
    "onigiri": tinted(SU + "onigiri", "697478 809ba2 abbdbf c9d4d0 d7e5e6 e7f7f7 f5ffff", "343f16 6f801a 92990f"), "rolls": tinted(CR + "sushi", "615f4b b18953 c6a271"), "maki": tinted(SU + "crab_california", "d6222b ff692a ffa770 ffd2a8", "5c7d0f a0b34f c0bf39 e0d95a ede894", "abbdbf c9d4d0 d7e5e6 e7f7f7 809ba2"),
    "skewer": tinted(FD + "barbecue_stick", "8b4420 ac5d31 de9d7b e9c396 e6bea4 796854 645a4e 968674 b7ab9b", "63203a 941e33 c0341f cf4d3b ff8073 8b4420"), "kebab": tinted("ramadandelight/item/kebab", "4e2719 522f1f 673728 713f2d 82483a a45349"), "wings": tinted(CR + "fried_chicken", "7b3520 985925 b27434 c89850 d8c66f"), "tempura": tinted(CR + "deep_fried_shrimp", "7b3520 985925 b27434 c89850 d8c66f"), "fries": tinted(CR + "french_fries", "b46b23 bf8537 e7a245 f2be5e ffdb73"),
    "sandwich": tinted(CR + "blt", "6d1e0a 962d0c a94725 c83a14 bb561f ed613b", "46841b 6db336"), "taco": tinted(CR + "taco", "c62116 c17423", "43a42d 81c247", "f4bd3a dc9630"), "wrap": tinted(CR + "burrito", "c62116 dc9630 f4bd3a", "43a42d 81c247"), "toast": tinted(CR + "avocado_toast", "729d37 8eaa4a aabd6b"), "sub": tinted("collectorsreap/item/prawn_po_boy", "631739 941533 af3712 c03416 d74828 fa7b59 fb9669 fcb88d", "3b713d 3c713e 4d8c3a 4d8c3b 7ab244"),
    "loaf": tinted(SC + "rye_bread", "3a211a 553124 734635 94604a"), "baguette": tinted(SC + "garlic_bread", "e0a124 f4c842 fbe487", "2b6f40 6db457"), "brick": tinted(CR + "corn_bread", "985820 b16f27 be7f30 c98c36 d7ac49 e8cc73"), "swirl": tinted(CR + "cinnamon_roll", "7c4e2d 925b39 9e7342 bf864b dca76a"), "drizzlecake": tinted("muffins-thaidelight/item/durian_cake", "bc771c c97e29 d08d30 aa5815 e0ad24 c5cb29 e6dd3d f8d342 fcea67 f7e981 85a51e"), "stack": tinted(SF + "pancakes", "c69e52 d2a756 d8b34a e3b55d edc65d e3bd74"), "casserole": tinted(CR + "eggplant_parmesan", "9c3110 dd4117 ed613b efb873 f1ec95 fef9e4", "2f1f36 452e4b 614961 6c6177 000000"), "gratin": tinted(FD + "shepherds_pie", "d36a0d b97335 dc9613 c59333 e9b115 fbdc8a f8f1e9", "4d8c3b 7ab244 aadb74"),
    "pudding": tinted("muffins-thaidelight/item/coconut_jelly", "104211 1a5c1b 156517 1b721d 257b27 708d36 aec15a", "c5cf9a ecedb7 f3fbd4 fdfff9"), "samosa": tinted("ramadandelight/item/samosa", "8c6624 a67b2d b58b3d e6b060 ebbf6c fbd285"),
    "bingsu": bowl("................ ......XXXX...... .....XXXXXX..... ....XXXXXXXX.... ...XXXXXXXXXX... ..XXXXXXXXXXXX.. .3XXXXXXXXXXXX3. .35XXXXXXXXXX43. .35544444444430. ..355444444430.. ...3544444430... ....00444400.... .....333333..... ....00000000....", "blue", "deep", snow),
}


def image(dish_id, spec):
    """spec은 "틀 색,색,색 +얹는 것,얹는 것" 꼴이다."""
    main, _, toppings = spec.partition("+")
    name, _, colors = main.strip().partition(" ")
    if name == "pixel":
        # 제과는 틀을 쓰지 않고 하나씩 찍은 그림이다
        return dish_pixels.draw(dish_id), None
    if name == "dish":
        return dish_pixels.bowl(colors, [topping.strip() for topping in toppings.split(",") if topping.strip()]), None
    if name == "drink":
        source = colors.split()[1] if colors.startswith("mit ") else None
        return dish_pixels.drink(colors, [topping.strip() for topping in toppings.split(",") if topping.strip()]), source
    art = Art(dish_id)
    FORMS[name](art, [color.strip() for color in colors.split(",") if color.strip()], [topping.strip() for topping in toppings.split(",") if topping.strip()])
    return art.image, getattr(FORMS[name], "source", None)
