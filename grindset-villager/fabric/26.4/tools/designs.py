"""블록의 모양. 등록소는 직업마다 다른 물건을 올린 가판대이고, 일터 블록은 하는 일을 보여 주는 작은 건물이다."""
from blockmodel import Model, art, bricks, flat, shade, speckle, stripes, wood

V = "minecraft:block/"
TOP = 9

DARK = flat("#2b2d33")
IRON = flat("#c9ced3")
STEEL = flat("#8b939c")
GOLD = flat("#f0c030")
BRASS = flat("#c08a2c")
STICK = flat("#7a5630")
PAPER = flat("#eadfbd", edge=0.05)
WHITE = flat("#eeeeea", edge=0.05)
BREAD = flat("#c98a3c")
LEATHER = flat("#a05c30")
GLOW = flat("#ffd76a", edge=0)

# 앞에 늘어뜨린 천의 문양(10×8). 점은 천, 나머지 글자는 직업마다 정한 색이다
EMBLEMS = {
    "armorer": ("""
..........
..aa..aa..
..aaaaaa..
..abaaba..
...aaaa...
...aaaa...
..........
c.c.cc.c.c""", {"a": "#dfe4e8", "b": "#8a929a"}),
    "butcher": ("""
..........
...aaa....
..aabaa...
..abaaa...
..aaaab...
...aa.bb..
.......b..
c.c.cc.c.c""", {"a": "#e88a80", "b": "#f7ece0"}),
    "cartographer": ("""
..........
.aaaaaaaa.
.abbaaaca.
.aabbaaaa.
.aaaabbaa.
.acaaabba.
.aaaaaaaa.
c.c.cc.c.c""", {"a": "#efe3bb", "b": "#4f8fc0", "c": "#c03a30"}),
    "cleric": ("""
....aa....
....aa....
..aaaaaa..
..aaaaaa..
....aa....
....aa....
....aa....
c.c.cc.c.c""", {"a": "#f4cf4a"}),
    "farmer": ("""
....a.....
..a.a.a...
..aaaaa...
...aba....
....b..a..
..a.b.a...
...bbb....
c.c.cc.c.c""", {"a": "#f7dc5e", "b": "#c99a26"}),
    "fisherman": ("""
..........
...aaa..a.
..aaaaaaa.
.abaaaaa..
..aaaaaaa.
...aaa..a.
..........
c.c.cc.c.c""", {"a": "#f1f6f8", "b": "#1c2a38"}),
    "fletcher": ("""
...rrrr...
..rwwwwr..
.rwrrrrwr.
.rwryyrwr.
.rwrrrrwr.
..rwwwwr..
...rrrr...
c.c.cc.c.c""", {"r": "#c83a30", "w": "#f4f2ea", "y": "#f4cf4a"}),
    "leatherworker": ("""
..........
...aaa....
...aaa....
...aaa....
...aaaaa..
...aaaaa..
...bbbbb..
c.c.cc.c.c""", {"a": "#e2ab70", "b": "#4a2a16"}),
    "librarian": ("""
..........
.aaa..aaa.
.abbaabba.
.aaaaaaaa.
.abbaabba.
.aaaaaaaa.
..aaaaaa..
c.c.cc.c.c""", {"a": "#f6eed4", "b": "#a89a78"}),
    "mason": ("""
..........
.bbbmbbbm.
.mmmmmmmm.
.bmbbbmbb.
.mmmmmmmm.
.bbbmbbbm.
..........
c.c.cc.c.c""", {"b": "#b05a40", "m": "#e4ddd0"}),
    "shepherd": ("""
..........
..aaaaaa..
.aaaaaaaa.
.abbbbaaa.
.akbbkaaa.
.abbbbaa..
..b..b....
c.c.cc.c.c""", {"a": "#f7f7f3", "b": "#e2bd9c", "k": "#2a2422"}),
    "toolsmith": ("""
..aaaaa...
.aa...aa..
.a...b.a..
....b.....
...b......
..b.......
.b........
c.c.cc.c.c""", {"a": "#66e0d8", "b": "#b98048"}),
    "weaponsmith": ("""
.......aa.
......aaa.
.....aaa..
.b..aaa...
..baaa....
..cb......
.c..b.....
c.c.cc.c.c""", {"a": "#e6ecf2", "b": "#f0c030", "c": "#8a5a30"}),
    "cook": ("""
...s..s...
..s..s....
...s..s...
.aaaaaaaa.
abbbbbbbba
.bbbbbbbb.
..bbbbbb..
c.c.cc.c.c""", {"s": "#fbfaf5", "a": "#d9dee2", "b": "#3a3e45"}),
}


def stall(job, body, top, cloth, trim):
    """앞에 직업 문양을 늘어뜨린 가판대. 물건은 TOP 위에 올린다."""
    model = Model(f"{job}_registry", V + top if isinstance(top, str) else V + "spruce_planks")
    counter = V + top if isinstance(top, str) else top
    base = V + body if isinstance(body, str) else body
    model.box(1, 0, 2, 15, TOP - 1, 15, base, skip=("up",))
    model.box(0, TOP - 1, 1, 16, TOP, 16, counter)
    rows, colors = EMBLEMS[job]
    colors = {".": cloth, "c": trim} | colors
    # 문양의 'c'가 직업 색으로 쓰이면 술 장식은 그 색을 따른다
    model.box(3, 1, 0.5, 13, TOP, 1, flat(cloth), front=art(rows, colors))
    model.box(3, TOP, 0.5, 13, TOP + 0.25, 16, flat(cloth, edge=0), up=stripes([trim] + [cloth] * 8 + [trim], 1))
    return model


def armorer():
    m = stall("armorer", "blast_furnace_side", "smooth_stone", "#4d6076", "#c9ced3")
    # 갑옷 걸이
    m.box(4, 9, 9, 5, 10, 10, STICK)
    m.box(2, 10, 7, 7, 15, 11, IRON, front=art("abbba aaaaa abaca aaaaa dadad", {"a": "#cfd5da", "b": "#5a4632", "c": "#a9b1b9", "d": "#98a1aa"}))
    m.box(0.5, 11.5, 7.5, 2, 15.5, 10.5, STEEL)
    m.box(7, 11.5, 7.5, 8.5, 15.5, 10.5, STEEL)
    # 투구
    m.box(10, 9.25, 6, 15, 14, 11, IRON, front=art("aaaaa aaaaa kkakk aakaa aakaa", {"a": "#d5dadf", "k": "#25282d"}))
    m.box(12, 14, 6, 13, 15.5, 12, flat("#b03028"))
    return m


def butcher():
    m = stall("butcher", "smoker_side", "quartz_block_side", "#a32f2c", "#f2ece2")
    # 도마와 칼
    m.box(1, 9, 3, 8, 10, 9, wood("#b98a52", 2))
    m.box(2, 10, 4, 6, 11.5, 8, flat("#d4574c"), up=art("abba bccb bccb abba", {"a": "#f3d5c4", "b": "#dc6a5c", "c": "#b83a34"}))
    m.box(6.5, 10, 4, 7, 12.5, 7, IRON)
    m.box(6.5, 11.5, 7, 7, 12.5, 9, STICK)
    # 뼈 붙은 넓적다리
    m.box(9.5, 9.25, 4, 14.5, 13, 9, flat("#c9705a"), front=art("abbba bbbbb bbcbb abbba", {"a": "#a8503e", "b": "#d07a62", "c": "#ecb7a0"}))
    m.box(11.5, 10.5, 2, 12.5, 11.5, 4, WHITE)
    m.box(11, 10, 1.5, 13, 12, 2.5, WHITE)
    # 걸어 둔 소시지
    m.box(1, 9, 13, 2, 16, 14, STICK)
    m.box(14, 9, 13, 15, 16, 14, STICK)
    m.box(2, 15, 13, 14, 16, 14, STICK)
    for x, low in ((3, 11), (5, 12), (7, 11), (9, 12), (11, 11)):
        m.box(x, low, 13, x + 1.5, 15, 14, flat("#b5452f"))
    return m


def cartographer():
    m = stall("cartographer", "cartography_table_side3", "dark_oak_planks", "#2f6b78", "#efe3bb")
    # 펼친 지도
    m.box(1.5, 9.25, 3, 10.5, 9.75, 10, PAPER, up=art("""
aaaaaaaaa
abbbaagga
abbbbagga
aabbbbaaa
agabbbbra
aggaabbba
aaaaaaaaa""", {"a": "#efe3bb", "b": "#5a9cc8", "g": "#7fae58", "r": "#c8382e"}))
    m.box(1, 9.25, 2.5, 2, 10.5, 10.5, flat("#d8c690"))
    m.box(10, 9.25, 2.5, 11, 10.5, 10.5, flat("#d8c690"))
    # 지구본
    m.box(12, 9, 5, 15, 9.75, 8, STICK)
    m.box(13, 9.75, 6, 14, 10.5, 7, BRASS)
    m.box(11.5, 10.5, 4.5, 15.5, 14.5, 8.5, speckle(["#4f8fc0", "#4f8fc0", "#5a9cc8", "#7fae58", "#7fae58"]))
    # 말아 둔 지도 통
    m.box(2, 9, 11.5, 14, 13, 15, wood("#5a3a1e", 4, True))
    for x, high, color in ((3, 16, "#efe3bb"), (5, 15, "#e2d2a0"), (7, 16, "#f4ead0"), (9.5, 15, "#efe3bb"), (11.5, 16, "#e2d2a0")):
        m.box(x, 13, 12.5, x + 1.5, high, 14, flat(color), up=flat("#a8915c"))
    return m


def cleric():
    m = stall("cleric", "red_nether_bricks", "purpur_block", "#6d3390", "#f4cf4a")
    # 물약 세 병
    for x, z, color in ((1.5, 4, "#d8364a"), (5, 3, "#4a7be0"), (3, 8.5, "#52c05a")):
        m.box(x, 9.25, z, x + 3, 12, z + 3, flat(color, edge=0.25))
        m.box(x + 1, 12, z + 1, x + 2, 13.5, z + 2, flat("#d6e2ea"))
        m.box(x + 0.75, 13.5, z + 0.75, x + 2.25, 14.25, z + 2.25, flat("#8a5c34"))
    # 황금 제단과 촛불
    m.box(9, 9.25, 9, 15, 10.5, 14, GOLD)
    m.box(11.5, 10.5, 11, 12.5, 16, 12, GOLD)
    m.box(10, 13, 11, 14, 14, 12, GOLD)
    for x in (9, 14):
        m.box(x, 10.5, 9, x + 1, 12.5, 10, WHITE)
        m.box(x + 0.25, 12.5, 9.25, x + 0.75, 13.5, 9.75, GLOW)
    # 마법 부여된 책
    m.box(9.5, 9.25, 3, 14.5, 10.5, 7, WHITE, up=flat("#8e4fb0"), down=flat("#8e4fb0"))
    m.box(11.25, 10.5, 4.25, 12.75, 10.75, 5.75, GOLD)
    return m


def farmer():
    m = stall("farmer", "hay_block_side", "oak_planks", "#4f7f2c", "#f7dc5e")
    # 당근 상자
    m.box(1, 9, 3, 7, 11, 8, wood("#9c7444", 2))
    for x, z in ((1.5, 3.5), (3.25, 5.5), (5, 3.5), (1.75, 6), (4.75, 6.25)):
        m.box(x, 11, z, x + 1.5, 12.5, z + 1.5, flat("#ef8522"))
        m.box(x + 0.5, 12.5, z + 0.5, x + 1, 14, z + 1, flat("#4ea52e"))
    # 호박
    m.box(9, 9.25, 3, 14, 13.5, 8, stripes(["#e08a1e", "#e08a1e", "#c46f12"], 1))
    m.box(11, 13.5, 5, 12, 14.5, 6, flat("#5b7a2a"))
    # 밀단
    for x, high in ((1, 15), (3.5, 16), (6, 15.5)):
        m.box(x, 9, 11, x + 2.25, high - 2.5, 13.5, stripes(["#d8b13a", "#c09626"], 1))
        m.box(x - 0.25, high - 2.5, 10.75, x + 2.5, high, 13.75, speckle(["#f0cf58", "#d8b13a", "#b98a22"]))
    m.box(0.75, 10.5, 10.75, 8.5, 11.25, 13.75, flat("#a34a2a"))
    # 수박 조각
    m.box(10, 9.25, 10.5, 15, 13, 13.5, flat("#4c8a2e"), front=art("rrrrr rkrkr wwwww ggggg", {"r": "#e2483c", "k": "#2c1a16", "w": "#dfe8b8", "g": "#4c8a2e"}))
    return m


def fisherman():
    m = stall("fisherman", "barrel_side", "spruce_planks", "#2d6fa6", "#f1f6f8")
    # 얼음 위의 생선
    m.box(1, 9, 3, 11, 10.5, 10, wood("#8a6a42", 2), up=speckle(["#d8ecf6", "#c2e0f0", "#eef8fc"]))
    for z, body, belly in ((3.5, "#5f8fae", "#dfe8ec"), (6.75, "#d0553e", "#eaa08a")):
        m.box(3, 10.5, z, 8, 12.5, z + 2.5, flat(body), front=art("aaaaa kbbbb", {"a": body, "b": belly, "k": "#16181c"}))
        m.box(2, 10.75, z + 0.5, 3, 12.25, z + 2, flat(body), left=flat("#16181c"))
        m.box(8, 11, z + 0.75, 9, 12, z + 1.75, flat(body))
        m.box(9, 10.5, z + 0.75, 10, 13, z + 1.75, flat(belly))
    # 물통과 그 안의 열대어
    m.box(12, 9, 4, 15.5, 12.5, 7.5, IRON, up=art("iiii iwoi iwwi iiii", {"i": "#c9ced3", "w": "#3f76e4", "o": "#f08a2a"}))
    # 낚싯대와 그물
    m.box(14, 9, 13, 15, 16, 14, STICK)
    m.box(3, 15, 13, 14, 16, 14, STICK)
    m.box(3, 10.5, 13.25, 13, 15, 13.75, art("""
nmnmnmnmnm
mnmnmnmnmn
nmnmnmnmnm
mnmnmnmnmn
omnmomnmom""", {"n": "#d8cfae", "m": "#7f9aa0", "o": "#d0553e"}), left=STICK, right=STICK, up=STICK, down=STICK)
    return m


def fletcher():
    m = stall("fletcher", "birch_planks", "stripped_birch_log", "#3f7a4a", "#f4f2ea")
    # 과녁
    m.box(1, 9, 9, 2, 10, 13, STICK)
    m.box(7, 9, 9, 8, 10, 13, STICK)
    m.box(1, 9.5, 9.5, 8, 16, 11.5, flat("#d8b86a"), front=art("""
.rrrrr.
rrwwwrr
rwwrwwr
rwryrwr
rwwrwwr
rrwwwrr
.rrrrr.""", {".": "#d8b86a", "r": "#c83a30", "w": "#f4f2ea", "y": "#f4cf4a"}))
    # 과녁에 꽂힌 화살
    m.box(4.25, 12.25, 4, 4.75, 12.75, 9.5, STICK)
    m.box(3.75, 12.25, 3, 5.25, 12.75, 5, WHITE)
    # 화살통
    m.box(10, 9, 9, 14.5, 13, 13.5, LEATHER)
    m.box(9.75, 11.5, 8.75, 14.75, 12.25, 13.75, flat("#5e331a"))
    for x, z, color in ((10.5, 9.5, "#f4f2ea"), (12.75, 9.75, "#c83a30"), (11.5, 11.5, "#f4f2ea"), (13.25, 12, "#4a8fd0")):
        m.box(x + 0.25, 13, z + 0.25, x + 0.75, 14, z + 0.75, STICK)
        m.box(x, 14, z, x + 1, 16, z + 1, flat(color))
    # 부싯돌과 깃털
    m.box(1.5, 9.25, 3.5, 3, 10.25, 5, flat("#3a3c42"))
    m.box(9, 9.25, 3.5, 10.5, 10.25, 5.5, flat("#3a3c42"))
    m.box(11.5, 9.25, 3, 14.5, 9.75, 4, WHITE)
    m.box(11, 9.25, 5, 14, 9.75, 6, WHITE)
    return m


def leatherworker():
    m = stall("leatherworker", "brown_terracotta", "stripped_spruce_log", "#2f6b5a", "#e2ab70")
    # 말아 둔 가죽
    for x, y, color in ((1, 9.25, "#a05c30"), (4, 9.25, "#c27a44"), (2.5, 12, "#efe9e0")):
        m.box(x, y, 7, x + 2.75, y + 2.75, 15, flat(color), front=art("aaa aba aaa", {"a": color, "b": "#3a1e10"}))
    # 장화
    for x in (1.5, 4.5):
        m.box(x, 9.25, 2.5, x + 2, 10.5, 6, flat("#6e3c1e"))
        m.box(x, 10.5, 4, x + 2, 13, 6, flat("#8a4e28"), up=DARK)
    # 안장
    m.box(9, 9, 5, 15, 11, 12, wood("#8a6a42", 2))
    m.box(8.75, 11, 4.5, 15.25, 13, 12.5, flat("#b0602c"))
    m.box(9.5, 13, 4.5, 14.5, 15, 6, flat("#7c3c1a"))
    m.box(9.5, 13, 10.5, 14.5, 16, 12.5, flat("#7c3c1a"))
    m.box(8.25, 9.25, 7.5, 8.75, 13, 9.5, flat("#5e331a"))
    m.box(15.25, 9.25, 7.5, 15.75, 13, 9.5, flat("#5e331a"))
    return m


def librarian():
    m = stall("librarian", "bookshelf", "oak_planks", "#8c2f4e", "#f4cf4a")
    def book(x1, y, z1, x2, z2, color, high=1.5):
        m.box(x1, y, z1, x2, y + high, z2, flat("#efe6cc", edge=0), up=flat(color), down=flat(color), front=flat("#efe6cc", edge=0), left=flat(color))
    # 쌓아 둔 책
    book(1, 9.25, 8, 7, 13, "#a8322c")
    book(1.5, 10.75, 8.5, 7, 13.5, "#2f5fa8")
    book(1, 12.25, 8, 6.5, 13, "#3c8a48")
    book(2, 13.75, 9, 7, 13, "#c89a2c", 1.25)
    # 펼친 책
    m.box(2, 9.25, 2.5, 12, 9.75, 7, flat("#6e3c1e"))
    m.box(2.5, 9.75, 2.75, 6.75, 10.5, 6.75, PAPER, up=art("aaaaa abbba aaaaa abbba", {"a": "#f7f0da", "b": "#8d8064"}))
    m.box(7.25, 9.75, 2.75, 11.5, 10.5, 6.75, PAPER, up=art("aaaaa abbba aaaaa abbaa", {"a": "#f7f0da", "b": "#8d8064"}))
    # 세워 둔 책과 촛대
    for x, high, color in ((8, 15, "#6d3390"), (9.5, 14, "#a8322c"), (11, 15.5, "#2f5fa8")):
        m.box(x, 9.25, 9, x + 1.5, high, 13.5, flat(color), up=PAPER)
    m.box(13, 9, 9, 15, 9.75, 11, BRASS)
    m.box(13.5, 9.75, 9.5, 14.5, 13, 10.5, WHITE)
    m.box(13.75, 13, 9.75, 14.25, 14.25, 10.25, GLOW)
    # 잉크병과 깃펜
    m.box(13, 9, 4, 15, 10.75, 6, flat("#23263a"))
    m.box(13.75, 10.75, 4.75, 14.25, 14.5, 5.25, WHITE, turn=("z", 22.5, (14, 10.75, 5)))
    return m


def mason():
    m = stall("mason", "stone_bricks", "polished_andesite", "#56707a", "#e4ddd0")
    brick = flat("#a4543c", 0.09, 0.2)
    # 벽돌 더미
    for y, xs in ((9.25, (1, 4.5)), (10.75, (2.5,)), (10.75, (6,)), (12.25, (3.5,))):
        for x in xs:
            for z in (8.5, 11):
                m.box(x, y, z, x + 3.25, y + 1.5, z + 2.25, brick)
    # 돌계단과 조각한 돌
    stone = flat("#a3a39d", edge=0.2)
    m.box(9.5, 9.25, 8.5, 15, 12, 14, stone)
    m.box(9.5, 12, 11, 15, 15, 14, stone)
    # 흙손과 망치
    m.box(2, 9.25, 3.5, 5, 10, 4.25, STICK)
    m.box(5, 9.25, 2.5, 8, 9.75, 5.25, IRON)
    m.box(9.5, 9.25, 3.25, 13, 10, 4, STICK)
    m.box(13, 9.25, 2.5, 15, 11, 4.75, STEEL)
    # 점토
    m.box(1, 9.25, 5.5, 3, 11, 7.5, flat("#9fa6b6"))
    return m


def shepherd():
    m = stall("shepherd", "loom_side", "oak_planks", "#6aa84f", "#f7f7f3")
    # 양 인형
    m.box(2, 10.5, 6, 8, 15, 13, speckle(["#f7f7f3", "#e6e6e0", "#ffffff"]))
    m.box(3, 11.5, 3.5, 7, 15.5, 6.5, speckle(["#f7f7f3", "#e6e6e0"]), front=art("wwww kbbk bbbb bppb", {"w": "#f2f2ec", "k": "#2a2422", "b": "#e2bd9c", "p": "#e59a94"}))
    for x in (2.5, 6):
        for z in (6.5, 11):
            m.box(x, 9.25, z, x + 1.5, 10.5, z + 1.5, flat("#d8b090"))
    # 물들인 양털
    for x, y, z, color in ((9.5, 9.25, 9.5, "#c8382e"), (12.5, 9.25, 9.5, "#3f76c8"), (11, 12.25, 9.75, "#f2c230"), (10, 9.25, 5.5, "#7a3fae")):
        m.box(x, y, z, x + 3, y + 3, z + 3, stripes([color, color, "#%02x%02x%02x" % tuple(int(int(color[i:i + 2], 16) * 0.8) for i in (1, 3, 5))], 1, False))
    # 가위
    m.box(13.5, 9.25, 2.5, 14.25, 9.75, 6, IRON)
    m.box(14.5, 9.25, 2.5, 15.25, 9.75, 6, IRON)
    m.box(13.25, 9.25, 6, 15.5, 9.75, 8, flat("#4a4f57"))
    return m


def toolsmith():
    m = stall("toolsmith", "smithing_table_side", "polished_deepslate", "#34404e", "#66e0d8")
    # 모루
    m.box(1.5, 9.25, 5, 7.5, 10.25, 10, flat("#3f434a"))
    m.box(3, 10.25, 6, 6, 12, 9, flat("#4a4f57"))
    m.box(0.5, 12, 5.25, 8.5, 14.5, 9.75, flat("#565c65"))
    # 모루 위의 망치
    m.box(3.5, 14.5, 7, 7.5, 15, 7.75, STICK)
    m.box(2, 14.5, 6.25, 3.75, 16, 8.5, STEEL)
    # 걸이에 건 곡괭이와 삽
    m.box(9, 9, 13, 16, 16, 14, wood("#6b4a2a", 3))
    m.box(10.5, 9.5, 12, 11.5, 15, 13, STICK)
    m.box(9, 14, 11.75, 13, 15, 13, flat("#66e0d8"))
    m.box(9, 13, 11.75, 9.75, 14, 13, flat("#3fb8b2"))
    m.box(12.25, 13, 11.75, 13, 14, 13, flat("#3fb8b2"))
    m.box(14.25, 11.5, 12, 15, 15.5, 13, STICK)
    m.box(13.75, 9.5, 11.75, 15.5, 12, 13, flat("#f0c030"))
    # 주괴
    for x, y, z, color in ((9.5, 9.25, 4, "#d8dce0"), (12.5, 9.25, 4, "#d8dce0"), (11, 10.5, 4.25, "#c76b4a")):
        m.box(x, y, z, x + 2.5, y + 1.25, z + 5, flat(color, edge=0.2))
    return m


def weaponsmith():
    m = stall("weaponsmith", "deepslate_tiles", "polished_blackstone", "#5a1f24", "#e6ecf2")
    # 방패
    m.box(1, 9.25, 9.5, 7, 16, 10.5, STICK, front=art("""
iiiiii
iwwrri
iwwrri
irrwwi
irrwwi
iiwwii
iiiiii""", {"i": "#aab2ba", "w": "#e8e2d0", "r": "#a8322c"}))
    m.box(3, 9.25, 10.5, 5, 13, 12, STICK)
    # 거꾸로 세운 검
    m.box(9.5, 9, 9, 14.5, 9.75, 13, flat("#3a3c42"))
    m.box(11.5, 9.75, 10.5, 12.5, 11, 11.5, flat("#6e3c1e"))
    m.box(10, 11, 10.25, 14, 11.75, 11.75, GOLD)
    m.box(11.25, 11.75, 10.5, 12.75, 15.25, 11.5, flat("#dfe6ec", edge=0))
    m.box(11.6, 15.25, 10.6, 12.4, 16, 11.4, flat("#dfe6ec", edge=0))
    # 눕힌 도끼
    m.box(2, 9.25, 4.5, 13, 10, 5.25, STICK)
    m.box(10, 9.25, 2, 13, 10.25, 4.5, IRON)
    m.box(10.5, 9.25, 5.25, 12.5, 10.25, 7.5, IRON)
    return m


def cook():
    m = stall("cook", "bricks", "polished_granite", "#d86a24", "#fbfaf5")
    # 스튜 냄비
    m.box(1, 9, 5, 9, 9.75, 13, flat("#ff8a2a", 0.15))
    m.box(1.5, 9.75, 5.5, 8.5, 14, 12.5, flat("#3f434a"), up=art("""
ddddddd
dssrssd
dsgsssd
dsssrsd
drssgsd
dsssssd
ddddddd""", {"d": "#565c65", "s": "#d98a34", "r": "#e0502c", "g": "#5fa83a"}))
    m.box(0.5, 12, 8, 1.5, 13, 10, BRASS)
    m.box(8.5, 12, 8, 9.5, 13, 10, BRASS)
    m.box(6, 13, 10, 7, 16, 11, STICK)
    # 구운 빵과 접시
    m.box(10, 9.25, 3, 15.5, 9.75, 8, WHITE)
    m.box(10.75, 9.75, 4, 14.75, 12, 7, BREAD, up=art("abab abab abab", {"a": "#d2954a", "b": "#a86a28"}))
    # 달걀과 토마토 바구니
    m.box(10.5, 9, 9.5, 15.5, 11, 14, wood("#9c7444", 2))
    for x, z, color in ((11, 10, "#d8382a"), (13, 10.25, "#f4ead8"), (11.25, 12, "#f4ead8"), (13.25, 12, "#d8382a")):
        m.box(x, 11, z, x + 1.75, 12.75, z + 1.75, flat(color))
    # 국자 걸이
    m.box(2, 9.25, 2.5, 6, 9.75, 3.25, STICK)
    m.box(6, 9.25, 2, 8, 10.25, 4, STEEL)
    return m


def awning(one, two, width=3):
    """앞에서 뒤로 줄이 이어지는 천. 옆면과 윗면의 줄이 맞는다."""
    def paint(rng, side, w, h):
        image = flat(one)(rng, side, w, h)
        for x in range(w):
            for y in range(h):
                depth = {"east": w - 1 - x, "west": x, "up": y, "down": h - 1 - y}.get(side, 0)
                image.putpixel((x, y), shade(two if depth // width % 2 else one, rng.uniform(-0.04, 0.04)))
        return image
    return paint


def guard_post():
    """돌 망루. 앞에는 철 골렘의 얼굴이 있고, 위에는 골렘이 설 철판이 있다."""
    m = Model("guard_post", V + "stone_bricks")
    stone = V + "stone_bricks"
    m.box(0, 0, 0, 16, 2, 16, V + "polished_andesite")
    m.box(1.5, 2, 1.5, 14.5, 13, 14.5, stone, skip=("up", "down"))
    for x in (0, 13):
        for z in (0, 13):
            m.box(x, 2, z, x + 3, 13, z + 3, V + ("mossy_stone_bricks" if (x, z) in ((0, 0), (13, 13)) else "stone_bricks"), skip=("up", "down"))
    plate = art("""
ssssssssssssssss
siiiiiiiiiiiiiis
sirriiiiiiiirris
sirriiiiiiiirris
siiiiipppppiiiis
siiiiipppppiiiis
siiiiikpppkiiiis
siiiiipppppiiiis
siiiiipkpkpiiiis
siiiiippkppiiiis
siiiiiiiiiiiiiis
siiiiiiiiiiiiiis
sirriiiiiiiirris
sirriiiiiiiirris
siiiiiiiiiiiiiis
ssssssssssssssss""", {"s": "#7d7d7d", "i": "#d4d6d6", "r": "#9a9e9e", "p": "#e08a1e", "k": "#6e3a08"})
    m.box(0, 13, 0, 16, 16, 16, art("ssssssssssssssss siirriiiiiirriis ssssssssssssssss", {"s": "#7d7d7d", "i": "#c8cccc", "r": "#8a8e8e"}), up=plate, down=flat("#7d7d7d"))
    # 골렘 얼굴
    face = art("""
iiiiiiii
iiiiiiii
ibbbbbbi
irriirri
iiiiiiii
iiiiiiii
iiiiiiii
gijjjjii
giijjiii""", {"i": "#dcdad2", "b": "#8f8c84", "r": "#b8251c", "j": "#b4b0a6", "g": "#5f8f3a"})
    m.box(4, 3, 0.5, 12, 12, 2, flat("#d2d0c8"), front=face)
    m.box(7, 5, 0, 9, 9, 0.5, flat("#c4bfb2"))
    # 옆의 횃불
    for x, side in ((0.5, "left"), (14.5, "right")):
        m.box(x, 5, 7.5, x + 1, 9, 8.5, STICK)
        m.box(x, 9, 7.5, x + 1, 10.5, 8.5, GLOW)
    return m


def granary():
    """다리 위에 올린 곳간. 짚 지붕 아래로 쌓아 둔 곡식이 보인다."""
    m = Model("granary", V + "hay_block_side")
    for x in (1, 12):
        for z in (1, 12):
            m.box(x, 0, z, x + 3, 2, z + 3, V + "cobblestone", skip=("up",))
    m.box(0, 2, 0, 16, 3, 16, wood("#8a6238", 4))
    plank = wood("#a87c48", 3)
    m.box(1, 3, 14, 15, 10, 15, plank)
    m.box(1, 3, 1, 2, 10, 14, plank)
    m.box(14, 3, 1, 15, 10, 14, plank)
    m.box(2, 3, 1, 14, 5, 2, plank)
    for x in (1, 14):
        m.box(x - 0.5, 3, 0.5, x + 1.5, 10, 2.5, wood("#6b4a2a", 2, True))
    m.box(7.25, 3, 0.5, 8.75, 10, 2, wood("#6b4a2a", 2, True))
    # 곡식 더미: 왼쪽은 밀, 오른쪽은 당근과 감자
    m.box(2, 3, 2, 8, 7, 14, speckle(["#f0cf58", "#d8b13a", "#c09626"]))
    m.box(3, 7, 4, 7.5, 8.5, 14, speckle(["#f0cf58", "#d8b13a", "#c09626"]))
    m.box(8, 3, 2, 14, 6.5, 14, speckle(["#ef8522", "#d96f14", "#c9a25a"]))
    for x, z, color in ((9, 2.5, "#ef8522"), (11.5, 3, "#c9a25a"), (10, 5, "#c9a25a"), (12, 5.5, "#ef8522")):
        m.box(x, 6.5, z, x + 1.75, 8, z + 1.75, flat(color))
    # 짚 지붕
    straw = stripes(["#d9b740", "#c39c2a", "#e6c856"], 1)
    for step, (y1, y2, inset) in enumerate(((10, 12, 0), (12, 14, 2.5), (14, 15.25, 5))):
        m.box(inset, y1, 0.25, 16 - inset, y2, 16, straw, down=wood("#8a6238", 4))
    m.box(6.5, 15.25, 0.25, 9.5, 16, 16, flat("#a34a2a"))
    m.box(5.5, 10.5, 0, 10.5, 14.5, 0.25, STICK, front=art("dwdwd wwwww dwwwd ddwdd", {"d": "#6b4a2a", "w": "#f7dc5e"}))
    return m


def family_home():
    """빨간 지붕의 작은 집. 문에 하트가 있고 창에 불이 켜져 있다."""
    m = Model("family_home", V + "oak_planks")
    m.box(0.5, 0, 0.5, 15.5, 1, 15.5, V + "cobblestone")
    wall = flat("#f2e6cc", 0.03, 0.05)
    front = art("""
oowwwwwwwwwwoo
owwwwwwwwwwwwo
owwwwwwwwwwwwo
owggwwwwwwggwo
owggwwwwwwggwo
owggwwwwwwggwo
owwwwwwwwwwwwo
ofrfpwwwwprfpo
oooooooooooooo""", {"o": "#7a5230", "w": "#f2e6cc", "g": "#ffd76a", "f": "#5a9a3c", "r": "#d8463c", "p": "#f0a0b4"})
    side = art("""
oowwwwwwwwwwoo
owwwwwwwwwwwwo
owwwwwwwwwwwwo
owwwwggggwwwwo
owwwwggggwwwwo
owwwwggggwwwwo
owwwwwwwwwwwwo
owwwwwwwwwwwwo
oooooooooooooo""", {"o": "#7a5230", "w": "#f2e6cc", "g": "#ffd76a"})
    m.box(1, 1, 1, 15, 10, 15, wall, front=front, left=side, right=side, back=side)
    # 문과 하트
    m.box(6, 1, 0.5, 10, 8, 1, STICK, front=art("dddd dddd rddr rrrr drrd dddk dddd", {"d": "#8a5a30", "r": "#f0607a", "k": "#f0c030"}))
    # 창턱의 꽃
    m.box(2, 3, 0.25, 5, 4, 1, flat("#6b4a2a"), up=speckle(["#5a9a3c", "#d8463c", "#f0a0b4"]))
    m.box(11, 3, 0.25, 14, 4, 1, flat("#6b4a2a"), up=speckle(["#5a9a3c", "#d8463c", "#f0a0b4"]))
    # 지붕: 앞뒤로 박공이 보인다
    tile = bricks("#c4473a", "#8f2f26", 4, 2)
    for y1, y2, inset in ((9.5, 11, 0), (11, 12.5, 2), (12.5, 14, 4), (14, 15.25, 6)):
        m.box(inset, y1, 0.25, 16 - inset, y2, 16, tile)
    m.box(6, 10.5, 0, 10, 13.5, 0.25, wall, front=art("oooo oggo oooo", {"o": "#7a5230", "g": "#ffd76a"}))
    # 굴뚝
    m.box(11.5, 11, 10, 14, 16, 12.5, V + "bricks", up=DARK)
    return m


def shelter():
    """앞이 트인 천막. 안에 침대와 등불이 있다."""
    m = Model("shelter", V + "blue_wool")
    m.box(0, 0, 0, 16, 1, 16, wood("#a87c48", 4))
    # 계단처럼 쌓은 양쪽 천
    canvas = awning("#4f8fd0", "#f2f4f6")
    layers = 7
    for i in range(layers):
        y, x = 1 + i * 2, i * 1.0
        m.box(x, y, 0.5, x + 1.5, y + 2, 15.5, canvas)
        m.box(16 - x - 1.5, y, 0.5, 16 - x, y + 2, 15.5, canvas)
    m.box(6.5, 14.5, 0, 9.5, 16, 16, flat("#2f5f98"))
    # 뒤쪽 천
    for i in range(layers):
        m.box(i + 1.5, 1 + i * 2, 14, 14.5 - i, 3 + i * 2, 15, flat("#3f78b8", edge=0))
    # 침대
    m.box(3.5, 1, 3, 12.5, 3, 14, wood("#8a6238", 2))
    m.box(3.5, 3, 3, 12.5, 4.5, 10, flat("#c8382e"), up=stripes(["#c8382e"] * 3 + ["#a82a22"], 2, False))
    m.box(3.5, 3, 10, 12.5, 4, 14, WHITE)
    m.box(4.5, 4, 10.5, 11.5, 5.5, 13.5, WHITE)
    # 매달린 등불
    m.box(7.75, 12, 4.75, 8.25, 14.5, 5.25, DARK)
    m.box(7, 9.5, 4, 9, 12, 6, GLOW, up=DARK, down=DARK)
    return m


def auto_trader(on):
    """동전을 받아 물건을 내주는 기계. 위의 등은 거래 중이면 초록, 멈추면 빨강이다."""
    m = Model(f"auto_trader_{'on' if on else 'off'}", V + "copper_block")
    lamp, shine = ("#38c04a", "#b0ffa8") if on else ("#c8302a", "#ff9a8c")
    frame = flat("#4a4f57")
    m.box(0, 0, 0, 16, 2, 16, frame)
    m.box(1, 2, 2, 15, 12, 15, flat("#b8693e", 0.05, 0.1), left=stripes(["#b8693e"] * 6 + ["#8a4a2a"], 1), right=stripes(["#b8693e"] * 6 + ["#8a4a2a"], 1))
    for x in (0, 14):
        for z in (1, 14):
            m.box(x, 2, z, x + 2, 12, z + 2, frame)
    m.box(0, 12, 1, 16, 13, 16, frame)
    # 앞판: 물건이 보이는 창, 동전 구멍, 나오는 곳
    m.box(2, 2, 1, 14, 12, 2, frame, front=art("""
ffffffffffff
faaaaaaaffff
farraggafyyf
farraggafyyf
faaaaaaaffff
fabbawwafkkf
fabbawwafkkf
faaaaaaaffff
ffffffffffff
ffffffffffff""", {"f": "#565c65", "a": "#1d2733", "r": "#d8463c", "g": "#5fc05a", "b": "#4f8fd0", "w": "#e8dcb0", "y": "#f0c030", "k": "#15171b"}))
    m.box(3, 2, 0, 13, 3, 1, STEEL)
    m.box(3, 3, 0, 4, 4, 1, STEEL)
    m.box(12, 3, 0, 13, 4, 1, STEEL)
    m.box(6, 3, 0.25, 8, 3.5, 1, GOLD)
    # 위의 깔때기에 쌓인 동전
    m.box(4, 13, 5, 12, 15, 13, flat("#3a3e45"), up=art("""
ffffffff
fccccccf
fcgccgcf
fccccccf
fcccgccf
fcgccccf
fccccccf
ffffffff""", {"f": "#565c65", "c": "#e8b428", "g": "#fff0a0"}))
    m.box(6, 15, 7, 9, 15.75, 10, GOLD)
    # 상태 등
    m.box(1.5, 13, 2, 3.5, 15.5, 4, flat(lamp, edge=0.1), front=art("ss sl ll", {"s": shine, "l": lamp}), up=flat(shine, edge=0))
    m.box(12.5, 13, 2, 14.5, 15.5, 4, flat(lamp, edge=0.1), front=art("ss sl ll", {"s": shine, "l": lamp}), up=flat(shine, edge=0))
    return m


REGISTRIES = {f"{make.__name__}_registry": make for make in (
    armorer, butcher, cartographer, cleric, farmer, fisherman, fletcher, leatherworker, librarian, mason, shepherd, toolsmith, weaponsmith, cook)}
STATIONS = {make.__name__: make for make in (guard_post, granary, family_home, shelter)}
AUTO_TRADERS = {"auto_trader_off": lambda: auto_trader(False), "auto_trader_on": lambda: auto_trader(True)}
DESIGNS = REGISTRIES | STATIONS | AUTO_TRADERS
