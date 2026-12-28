"""우리가 직접 그린 작물 그림. 좌표는 16x16이고, 빛은 왼쪽 위에서 온다."""
import math

import numpy as np

from pixel import Canvas, Style, ramp

STYLE = Style(16, 5, "soft", 0.92)

LEAF, DARK, LIGHT, STEM, WOOD, GOLD = "#4f9a35", "#2f7034", "#86c04a", "#6f9a3c", "#8a5f38", "#f2c53d"


def shifted(color, light):
    """같은 색을 조금 밝거나 어둡게."""
    return "#%02x%02x%02x" % ramp(color, 9)[max(0, min(8, 5 + light))]


def polar(x, y, angle, length):
    a = math.radians(angle)
    return x + length * math.cos(a), y - length * math.sin(a)


# ---- 아이템 ----

def leaves(c, color, angles, length=11, width=5.5, base=(4, 14), stem=None):
    for a in angles:
        c.leaf(base, polar(*base, a, length), width, color)
    if stem:
        c.line([(base[0] - 1.6, base[1] + 1.4), polar(*base, sum(angles) / len(angles), length * 0.45)], 1.2, stem)


def sprig(c, color, stem, width=2.6, length=4.2, pairs=4, tip=None):
    """비스듬한 줄기에 잎이 마주난 허브."""
    c.line([(3, 14.6), (7.4, 9), (11.6, 3.4)], 1.1, stem)
    for i in range(pairs):
        t = 0.24 + i * 0.72 / pairs
        x, y = 3 + 8.6 * t, 14.6 - 11.2 * t
        reach = length * (1 - 0.35 * t)
        c.leaf((x, y), polar(x, y, 100, reach), width, color)
        c.leaf((x, y), polar(x, y, 2, reach), width, color)
    c.leaf((11, 4.2), (13.6, 0.6), width, color)
    if tip:
        for x, y in ((12.6, 2), (10.6, 1.6), (13.6, 4.2)):
            c.dot(x, y, tip, 0.75, 1.6)


def bundle(c, color, stem, band="#c9a25c", spread=(-5, -2.5, 0, 2.5, 5), width=4.2, top=1.4):
    """줄기를 묶은 잎채소."""
    for dx in spread:
        c.line([(8 + dx * 0.25, 15.4), (8 + dx * 0.55, 8.5)], 1.3, stem)
    for dx in sorted(spread, key=abs, reverse=True):
        c.leaf((8 + dx * 0.45, 10.4), (8 + dx * 1.15, top + abs(dx) * 0.45), width, color)
    if band:
        c.line([(6, 11.8), (10, 11.8)], 1.3, band)


def taproot(c, color, tip, leaf, width=5, stripes=None, top=(10, 6)):
    """오른쪽 위에 잎이 달린 곧은 뿌리."""
    x, y = top
    for a in (15, 45, 75):
        c.leaf((x + 0.4, y - 0.4), polar(x, y, a, 6.6), 2.6, leaf)
    w = width / 2 * 0.72
    c.poly([(x - w, y - w), (x + w, y + w), (x - 2.4 + w * 0.7, y + 3 + w * 0.7), tip, (x - 3 - w * 0.7, y + 2.4 - w * 0.7)], color, base=0.6)
    for i in range(stripes or 0):
        px, py = x - 0.6 - i * 2, y + 1 + i * 2
        c.line([(px - 0.8, py - 0.2), (px + 0.5, py + 0.9)], 0.8, shifted(color, -3))


def nuts(c, color, spots, rx=2, ry=2.6, rot=20, mark=None):
    for i, (x, y) in enumerate(spots):
        c.ball(x, y, rx, ry, color, rot=rot if i % 2 else -rot)
        if mark:
            c.dot(x, y, mark, 0.6)


def stem_leaf(c, x=8, y=3.8, leaf=LEAF):
    c.line([(x, y + 1), (x + 0.6, y - 2.4)], 1.2, WOOD)
    if leaf:
        c.leaf((x + 0.6, y - 0.6), (x + 6, y - 2.2), 3, leaf)


def star(c, x, y, r, color, points=5, center=GOLD, width=None, turn=90):
    for i in range(points):
        c.leaf((x, y), polar(x, y, turn + i * 360 / points, r), width or r * 0.72, color, vein=False, edge=r > 4)
    c.dot(x, y, center, 0.7, 2 if r > 3 else 1)


def muskmelon(c):
    c.ball(8, 9, 6.6, 6, "#d8cf8a")
    for x in (4.4, 8, 11.6):
        c.line([(8 + (x - 8) * 0.3, 3.4), (x, 9), (8 + (x - 8) * 0.3, 14.6)], 0.7, "#a8b25c")
    for y in (6.6, 11):
        c.line([(2.6, y), (13.4, y)], 0.6, "#efe9bd", base=0.8)
    c.line([(8, 3.4), (8.4, 1), (10.4, 1)], 1.2, STEM)


def passion_fruit(c):
    c.ball(6.6, 7, 5.2, 5.2, "#6d3566")
    c.ball(10.6, 11, 4.6, 4.4, "#e9d9c8")
    c.ball(10.6, 11, 3.2, 3, "#f0a92e", edge=False)
    for x, y in ((9.5, 10.5), (11.5, 10.5), (10.5, 12.5)):
        c.dot(x, y, "#3a2a22", 0.4)


def jujube(c):
    nuts(c, "#9c3b26", [(5.4, 6.2), (10.8, 5.6), (8, 11.4)], 2.7, 3.5, 18)
    for x, y in ((4.5, 4.5), (10.5, 3.5), (7.5, 9.5)):
        c.dot(x, y, "#e58a63", 0.9)


def tangerine(c):
    c.ball(8, 9.6, 6.4, 5, "#f58a1f")
    for x, y in ((5.5, 8.5), (8.5, 11.5), (11.5, 9.5)):
        c.dot(x, y, "#d96a12", 0.4)
    c.leaf((8, 4.6), (3.4, 2.4), 3, LEAF)
    c.leaf((8, 4.6), (13, 2.6), 3, LEAF)
    c.dot(8, 4.6, STEM, 0.5, 1.4)


def ginkgo_nut(c):
    nuts(c, "#efe0b4", [(5, 10.4), (10.6, 11.4)], 2.7, 3.2, 14)
    c.line([(8.4, 9), (9, 5.6)], 1, "#b59a35")
    c.poly([(9, 7), (4.6, 2.6), (7, 1), (9, 2.2), (11.4, 1), (13.8, 3)], "#eac640")


def quince(c):
    c.poly([(6.4, 3.8), (9.6, 3.8), (12, 6.8), (13.4, 10.4), (11.6, 14), (8, 15), (4.4, 14), (2.6, 10.4), (4, 6.8)], "#e6c436")
    c.line([(5, 8), (4.8, 11.4)], 1.1, "#f7e58a", base=0.9)
    stem_leaf(c, 8, 3.4)


def guava(c):
    c.ball(6.4, 6.8, 5.2, 5.4, "#9cc25a", rot=20)
    c.ball(10.4, 10.8, 4.8, 4.6, "#c3d98a")
    c.ball(10.4, 10.8, 3.6, 3.4, "#ee7f86", edge=False)
    for x, y in ((9.5, 9.5), (11.5, 10.5), (9.5, 11.5), (11.5, 12.5)):
        c.dot(x, y, "#fbe3c0", 0.8)


def mangosteen(c):
    c.ball(8, 9.6, 6, 5.4, "#6a2b4a")
    for a in (20, 70, 110, 160):
        c.leaf((8, 5.2), polar(8, 5.4, a, 4.4), 3, "#8fae4a", False)
    c.line([(8, 5), (8, 2)], 1.4, WOOD)
    c.dot(5.5, 8.5, "#b4688e", 0.9, 1.4)


def rambutan(c):
    for i in range(14):
        a = i * 360 / 14
        c.line([polar(8, 8.8, a, 4.4), polar(8, 8.8, a + 10, 7.2)], 0.9, "#c7a63c" if i % 3 == 0 else "#b9262f")
    c.ball(8, 8.8, 5, 5, "#cf2f38")
    for x, y in ((6.5, 7.5), (9.5, 7.5), (8.5, 10.5), (5.5, 10.5), (11.5, 9.5)):
        c.dot(x, y, "#f07a5c", 0.8)


def jackfruit(c):
    c.ball(8, 8.8, 5.4, 6.4, "#a9a83c", rot=24)
    for y in range(4, 15, 2):
        for x in range(4 + y // 2 % 2, 13, 2):
            if ((x - 8) / 5) ** 2 + ((y - 8.8) / 6) ** 2 < 0.85:
                c.dot(x + 0.5, y + 0.5, "#6f7a24" if (x + y) % 3 else "#d4d06a", 0.55)
    c.line([(10.4, 3.6), (11.6, 1)], 1.5, WOOD)


def green_plum(c):
    c.ball(5.4, 10.2, 4, 4, "#93bf45")
    c.ball(11.4, 10.8, 3.6, 3.6, "#a9cc55")
    c.line([(5.6, 6.6), (8.6, 2.4), (11.2, 7.4)], 1, WOOD)
    c.leaf((8.6, 2.8), (14, 2), 3, LEAF)


def tamarind(c):
    """온전한 갈색 꼬투리와, 벌어져 검붉은 속이 보이는 꼬투리."""
    shell = "#a87442"
    c.line([(10.6, 1.8), (8.4, 5), (5, 7.2), (1.8, 8)], 4.2, shell, end=3.4, edge=True)
    for x, y in ((8.5, 3.5), (6.5, 5.5), (3.5, 6.5)):
        c.dot(x, y, shifted(shell, 2), 0.8)
    for x, y in ((9.5, 5.5), (6.5, 7.5), (3.5, 8.5)):
        c.dot(x, y, shifted(shell, -3), 0.3)
    c.line([(14.6, 6.4), (12.6, 10.4), (9, 13), (4.6, 14)], 4.6, shifted(shell, 1), end=4, edge=True)
    c.line([(13.6, 7.6), (12, 10.4), (8.8, 12.6), (5.6, 13.4)], 2.2, "#6a2a1c", end=2)
    for x, y in ((12.5, 9.5), (10.5, 11.5), (7.5, 12.5)):
        c.dot(x, y, "#b8553c", 0.7)


def napa_cabbage(c):
    for tip in ((3, 4.6), (13, 4.6), (5, 2), (11, 2)):
        c.leaf((8, 15.6), tip, 6, "#79b444", False)
    for tip in ((5.2, 4.6), (10.8, 4.6), (8, 1.8)):
        c.leaf((8, 15.8), tip, 5.4, "#c2dc72", False)
    c.leaf((8, 16.4), (8, 5.6), 5, "#f4f1d8", False)
    for x in (6.6, 9.4):
        c.line([(8, 15), (x, 8.6)], 0.7, "#cbd59c")


def perilla(c):
    c.line([(8, 15.6), (8, 11)], 1.2, "#7a5a6a")
    c.poly([(8, 1), (10, 3), (12, 3.6), (12.4, 5.6), (14, 7.4), (13, 9.4), (13.2, 11), (10.6, 12), (8, 13), (5.4, 12), (2.8, 11), (3, 9.4), (2, 7.4), (3.6, 5.6), (4, 3.6), (6, 3)], "#4a8a3c")
    c.line([(8, 12), (8, 2.6)], 0.8, "#8fbf62")
    for y, w in ((10, 3.6), (7.4, 3.6), (5, 2.2)):
        c.line([(8 - w, y - 1.8), (8, y), (8 + w, y - 1.8)], 0.6, "#7db052")


def water_dropwort(c):
    bundle(c, "#5fa63c", "#a8cf74", spread=(-5, -3, -1, 1, 3, 5), width=2.8)


def garlic_chives(c):
    for i, dx in enumerate((-4, 4, -2.4, 2.4, -0.8, 0.8)):
        c.line([(8 + dx * 0.4, 15.6), (8 + dx * 0.5, 10), (8 + dx * 1.3, 1.6 + abs(dx) * 0.5)], 1.5, "#3f8f3c" if i % 2 else "#5fae48")
    c.line([(6.6, 15), (9.4, 15)], 1.6, "#dfe9c4")
    c.line([(5.6, 11), (10.4, 11)], 1.4, "#c9a25c")


def mustard_greens(c):
    for tip, w in (((3.4, 3.4), 6), ((12.6, 3.4), 6), ((8, 1), 7.6)):
        c.leaf((8, 13), tip, w, "#6f8f35")
    for x, y in ((3.5, 5.5), (5.5, 2.5), (10.5, 2.5), (12.5, 5.5), (8.5, 1.5), (6.5, 6.5), (9.5, 7.5)):
        c.dot(x, y, "#7d3f55", 0.5)
    c.line([(8, 15.6), (8, 5)], 1.7, "#cfdc9a")


def arugula(c):
    for a in (62, 118):
        x, y = polar(8, 15, a, 13)
        c.line([(8, 15), (x, y)], 1, "#a7cf78")
        for t, w in ((0.4, 3.4), (0.64, 4.2)):
            px, py = 8 + (x - 8) * t, 15 + (y - 15) * t
            c.leaf((px, py), polar(px, py, a - 62, w), 2.4, "#4f9a35", False)
            c.leaf((px, py), polar(px, py, a + 62, w), 2.4, "#4f9a35", False)
        c.leaf((8 + (x - 8) * 0.66, 15 + (y - 15) * 0.66), polar(x, y, a, 0.8), 4.4, "#4f9a35")


def daikon(c):
    c.poly([(8.6, 4), (12, 7.4), (10, 11), (6.4, 13.8), (1.2, 15), (2.4, 9.8), (5.2, 6)], "#f2f2e6", tilt=(-0.03, -0.035), base=0.66)
    c.poly([(8.6, 4), (12, 7.4), (10.6, 9.4), (6.6, 5.4)], "#b7d378")
    for x, y in ((5.4, 9), (7, 11.2)):
        c.line([(x, y), (x + 1.4, y + 0.8)], 0.7, "#c6c6b0")
    for tip in ((15, 6.6), (15.4, 2.6), (12, 0.6), (8.6, 0.8)):
        c.leaf((10.4, 5.6), tip, 2.7, LEAF)


def burdock(c):
    for y, k in ((0, 0), (3.4, 1)):
        c.line([(14 - k * 0.6, 1.6 + y), (8, 6.6 + y), (1.6 + k, 12 + y * 0.9)], 2.6, "#8b6540", 1, edge=True)
    for x, y in ((11, 4.4), (7, 7.8), (9, 9.6), (5, 13)):
        c.line([(x - 0.5, y - 0.6), (x + 0.7, y + 0.8)], 0.7, "#5f4128")


def balloon_flower(c):
    c.line([(5.4, 15), (5.6, 11), (4, 8)], 2.6, "#efe6cc", 1.2, edge=True)
    c.line([(5.4, 12.6), (8.6, 15.2)], 1.6, "#e2d6b4", 0.8)
    c.line([(6, 9.6), (9.6, 6)], 1, STEM)
    star(c, 10.4, 5.4, 5, "#7a68cf", 5, "#f4f0ff", 3.8)


def ginseng(c):
    c.poly([(6, 5), (9.6, 5), (10.4, 9), (9, 11), (6.6, 11), (5.4, 9)], "#e3c589", base=0.62)
    for path in ([(6.6, 10), (5, 13), (3, 15.4)], [(8.8, 10), (9.4, 13), (12, 15.4)], [(5.8, 7.6), (3.4, 9), (2, 11.4)], [(9.8, 7.6), (12.4, 8.6), (13.8, 11)]):
        c.line(path, 1.8, "#d9b878", 0.7)
    for y in (6.6, 8.6):
        c.line([(6.4, y), (9.4, y)], 0.6, "#b08d50")
    c.line([(7.8, 5), (7.8, 2.6)], 1, STEM)
    for a in (10, 90, 170):
        c.leaf((7.8, 3.4), polar(7.8, 3.4, a, 4.4 if a != 90 else 3), 2.4, LEAF)
    c.dot(7.8, 3, "#d8322c", 0.7, 1.7)


def jerusalem_artichoke(c):
    c.ball(7.6, 9.4, 5.2, 4.2, "#c69a72", rot=-25)
    for x, y, r in ((11.6, 6, 2.5), (4, 7.4, 2.2), (11, 11.8, 2.4), (5, 12.8, 2)):
        c.ball(x, y, r, r, "#c69a72")
    for x, y in ((6.5, 8.5), (9.5, 9.5), (7.5, 11.5)):
        c.dot(x, y, "#8f6247", 0.4)


def kabocha(c):
    c.ball(8, 9.6, 7, 5.2, "#2f6a3a")
    for x in (3.8, 6.6, 9.4, 12.2):
        c.line([(8 + (x - 8) * 0.4, 5), (x, 9.6), (8 + (x - 8) * 0.4, 14.2)], 0.8, "#7fae62")
    c.line([(8, 5.4), (8.4, 2.6)], 2, "#c2a36a", 1.4, edge=True)


def kohlrabi(c):
    for path, tip in (([(6, 8), (3.4, 5)], (1.6, 1.4)), ([(10, 8), (12.6, 5)], (14.4, 1.4)), ([(8, 7), (8, 4)], (8, 0.2))):
        c.line(path, 1, "#a8cf74")
        c.leaf(path[1], tip, 3.4, LEAF)
    c.ball(8, 10.6, 5, 4.4, "#a9cf7a")
    for x in (5.4, 10.6):
        c.line([(x, 8.4), (x + (0.6 if x < 8 else -0.6), 10)], 0.8, "#e2f0bd", base=0.8)


def brussels_sprout(c):
    for x, y in ((5, 6), (11.2, 5.4), (8.2, 11.2)):
        c.ball(x, y, 3.6, 3.6, "#7fb045")
        c.leaf((x, y + 3), (x - 2, y - 2.4), 2.4, "#a9cf68", False, edge=False)
        c.line([(x + 0.6, y + 2.8), (x + 1, y - 1)], 0.7, "#d8ecA0".lower())
        c.dot(x + 0.4, y + 3, "#e6eec4", 0.8, 1.4)


def curl(c, x, y, color, high=16):
    """돌돌 말린 어린 고사리 순."""
    c.line([(x, high), (x + 0.4, y + 3), (x + 1, y + 1)], 1.6, color)
    points = [polar(x + 2.6, y + 1.6, 200 - i * 38, 2.5 - i * 0.24) for i in range(8)]
    c.line(points, 1.4, color, 1)


def bracken(c):
    curl(c, 2.6, 4.6, "#6f8a3a")
    curl(c, 9.6, 6.4, "#7d8f42")
    curl(c, 6, 1.6, "#5f8a38")
    c.line([(2, 12.4), (12, 12.4)], 1.3, "#c9a25c")


def mugwort(c):
    c.line([(8, 15.8), (8, 3)], 1.1, "#a9ba94")
    for y, r in ((11.6, 5.4), (8, 5.8), (4.6, 4.4)):
        for a in (28, 152):
            c.leaf((8, y), polar(8, y, a, r), 2.7, "#7ba274")
            c.leaf(polar(8, y, a, r * 0.45), polar(8, y, a + (34 if a < 90 else -34), r * 0.95), 1.8, "#93b58a", False)
    c.leaf((8, 4), (8, 0.4), 2.6, "#93b58a", False)


def chicory(c):
    for tip, w in (((3, 5), 5), ((13, 5), 5), ((5.4, 2.4), 5), ((10.6, 2.4), 5), ((8, 1), 5)):
        c.leaf((8, 15.4), tip, w, "#8c2f48", False)
    for x in (4.2, 6.6, 9.4, 11.8):
        c.line([(8, 15.2), (x, 5.6 if 5 < x < 11 else 7.6)], 1, "#f3e9e4")
    c.ball(8, 14.6, 1.8, 1.4, "#f3e9e4")


def parsnip(c):
    taproot(c, "#eedfb6", (1, 15.4), LEAF, 6, 3)


def jicama(c):
    c.ball(8, 10, 6.4, 5, "#c9a06a")
    c.poly([(8.4, 6), (13.6, 7.6), (14, 11), (10, 14), (8.6, 10.6)], "#f6f3e6", base=0.7)
    c.line([(8, 5.6), (7.4, 2.8)], 1.5, "#9a7647")
    c.line([(7, 14.8), (6, 16)], 1, "#9a7647")


def konjac(c):
    c.ball(8, 10.4, 6.6, 4.6, "#7d6152")
    c.ball(8, 7.6, 3, 1.3, "#a58674", edge=False)
    c.poly([(7, 7.6), (9, 7.6), (8.4, 2.4)], "#e58fa8")
    for x, y in ((3.5, 10.5), (6.5, 12.5), (10.5, 11.5), (12.5, 9.5)):
        c.dot(x, y, "#4e3a32", 0.4)


def water_chestnut(c):
    c.poly([(1, 5.4), (4.4, 6.6), (8, 4.4), (11.6, 6.6), (15, 5.4), (12.6, 10.4), (8, 13.4), (3.4, 10.4)], "#5b3a3f", base=0.52)
    c.line([(4.4, 8), (8, 9.8), (11.6, 8)], 0.8, "#8a5f62")
    c.line([(8, 5), (8, 8)], 0.8, "#8a5f62")


def red_radish(c):
    for tip in ((3.4, 2.4), (8, 0.4), (12.6, 2.4)):
        c.line([(8, 7), ((8 + tip[0]) / 2, 5)], 1, "#c9d98a")
        c.leaf((8, 7), tip, 3.6, LEAF)
    c.ball(8, 10.4, 4.6, 4.2, "#d62a50")
    c.line([(8, 13.6), (8.4, 16)], 1.3, "#f3dfe2", 0.8)
    c.dot(6, 8.6, "#ff9db3", 0.9, 1.4)


def cherry_tomato(c):
    c.line([(3.4, 4.6), (8, 2), (12.4, 5.4)], 1, STEM)
    c.line([(8, 2), (8, 7.6)], 1, STEM)
    for x, y in ((3.8, 7.6), (12.2, 8.2), (8, 11.2)):
        c.ball(x, y, 3, 3, "#e23a2c")
        c.line([(x - 1.4, y - 2.4), (x + 1.4, y - 2.4)], 0.9, LEAF)
        c.dot(x - 1, y - 1, "#ffb09a", 0.95)


def buckwheat(c):
    for x, y in ((4.4, 5.4), (11.4, 6.4), (7.4, 12)):
        c.poly([(x, y - 4), (x + 1.6, y - 1), (x + 3.4, y + 2.6), (x - 3.4, y + 2.6), (x - 1.6, y - 1)], "#7a5a4c")
        c.line([(x, y - 2.4), (x + 0.2, y + 2)], 0.9, "#b8968a", base=0.7)


def red_bean(c):
    for i, (x, y) in enumerate(((4.6, 5), (11, 4.4), (8, 9.4), (3.8, 13), (12.6, 11.8))):
        c.ball(x, y, 2.7, 2.1, "#a5323c", rot=(i % 3 - 1) * 30)
        c.line([(x - 0.5, y + 0.5), (x + 0.5, y + 0.5)], 0.9, "#f7e9e0", base=0.8)


def mung_bean(c):
    """벌어진 꼬투리와 작고 둥근 녹두."""
    c.leaf((1.2, 13), (14.6, 1.6), 5.6, "#8a7a3a", vein=False, bend=0.8)
    for i in range(4):
        c.ball(4.4 + i * 2.5, 10.4 - i * 2.2, 1.7, 1.7, "#7fae35")
        c.dot(3.9 + i * 2.5, 9.8 - i * 2.2, "#d8ee8a", 0.8)
    for x, y in ((9.4, 13), (13, 11.6), (13.2, 14.4)):
        c.ball(x, y, 1.8, 1.8, "#6f9e2e")
        c.dot(x, y + 0.2, "#f4f7dc", 0.85)


def dill(c):
    c.line([(3, 15.4), (7, 9.6), (9.4, 3.6)], 1, "#9cc25a")
    for t in (0.25, 0.5, 0.75, 1):
        x, y = 3 + 6 * t, 15.4 - 11.4 * t
        for a in (128, 8):
            end = polar(x, y, a, 5.8 - 2.4 * t)
            c.line([(x, y), end], 0.8, "#5f9a45")
            c.line([((x + end[0]) / 2, (y + end[1]) / 2), polar(*end, 70, 1.6)], 0.7, "#79b356")
    for x, y in ((7.5, 1.5), (9.5, 0.5), (11.5, 1.5), (9.5, 2.5), (13.5, 3.5)):
        c.dot(x, y, "#e3dc4a", 0.8)


def sage(c):
    sprig(c, "#93a98a", "#8f9a72", 3.4, 5.4, 3)


def black_pepper(c):
    for i, (x, y) in enumerate(((4, 4.6), (8.4, 3.4), (12.4, 5.4), (3.4, 9.4), (7.6, 8), (11.4, 10), (5.8, 12.6), (10, 13.6))):
        c.ball(x, y, 1.7, 1.7, "#4a4038" if i % 3 else "#6b5746")


def wasabi(c):
    c.leaf((9.6, 7), (14.6, 1), 5, LEAF)
    c.leaf((9, 6.6), (7.4, 0.6), 4.4, LEAF)
    c.line([(10.6, 5.4), (3.6, 13.4)], 4.6, "#93b765", 3, edge=True)
    for i in range(4):
        x, y = 9.4 - i * 1.7, 6.8 + i * 1.95
        c.line([(x - 1.3, y - 1), (x + 1.2, y + 1.2)], 0.7, "#5d8440")


def saffron(c):
    for a in (60, 90, 120):
        c.leaf((8, 13.4), polar(8, 13.4, a, 9.4), 5, "#9a6fd0")
    for path in ([(8, 9), (4, 4), (2.4, 1.6)], [(8, 9), (8.4, 3), (8, 0.6)], [(8, 9), (12.4, 4), (14, 1.6)]):
        c.line(path, 1.2, "#e2491f")
    c.line([(8, 13), (8, 16)], 1.2, "#d8d4e8")


def cumin(c):
    for x, y, a in ((4.4, 4.4, 60), (10.8, 3.8, 25), (7.6, 9, 130), (13, 9.4, 80), (4, 13, 20), (10.6, 13.4, 150)):
        c.line([polar(x, y, a, 2.4), polar(x, y, a + 180, 2.4)], 2.2, "#a8803f", 1.4, edge=True)
        c.line([polar(x, y, a, 1.2), polar(x, y, a + 180, 1.2)], 0.7, "#e0c486", base=0.75)


def aloe(c):
    for a, r in ((20, 7), (160, 7), (45, 10), (135, 10), (68, 12), (112, 12), (90, 13)):
        c.leaf((8, 15.4), polar(8, 15.4, a, r), 3.4, "#5fa36a", False)
    for x, y in ((3.5, 9.5), (6.5, 6.5), (9.5, 7.5), (12.5, 9.5)):
        c.dot(x, y, "#d9efc8", 0.85)


def hibiscus(c):
    star(c, 8, 8, 7, "#e2405f", 5, "#8c1a3c", 6)
    c.line([(8, 8), (11.6, 4.4)], 1.1, "#ffd45a")


def lemon_balm(c):
    sprig(c, "#8cc83e", "#8aae46", 3.8, 5, 3)


def cardamom(c):
    for x, y, r in ((5, 6, 30), (11, 5.4, -25), (6, 12, -20), (12, 11.6, 25)):
        c.ball(x, y, 1.9, 3.3, "#93b56a", rot=r)
        c.line([polar(x, y, 90 - r, 2.4), polar(x, y, 270 - r, 2.4)], 0.6, "#5f8048")


def bay_leaf(c):
    c.leaf((3, 15), (6, 2), 5, "#5f8a4a")
    c.leaf((5, 15), (14, 5), 5.4, "#6f9a52")


def star_anise(c):
    for i in range(8):
        a = 22 + i * 45
        c.leaf((8, 8), polar(8, 8, a, 7), 3.2, "#8a4f2b", False)
        c.dot(*polar(8, 8, a, 4.2), "#e0a35c", 0.7, 1.2)
    c.dot(8, 8, "#5a2f1a", 0.5, 2)


def clove(c):
    for x, y, a in ((5.4, 5.4, 118), (11, 9, 118)):
        c.line([polar(x, y, a, 1), polar(x, y, a + 180, 6)], 2.3, "#8a4f30", 1.3, edge=True)
        for turn in (-62, 62):
            c.leaf(polar(x, y, a, 0.4), polar(*polar(x, y, a, 0.4), a + turn, 3.4), 1.8, "#5f3220", False)
        c.ball(*polar(x, y, a, 2.4), 2, 1.9, "#c08050")


def rapeseed(c):
    sprig(c, "#6a9a4a", "#7fa844", 2.4, 3.6, 3)
    for x, y in ((10, 1.6), (13, 1.6), (11.6, 4), (14.4, 4.4), (8.6, 4.2)):
        c.dot(x, y, "#ffd92e", 0.85, 2)
        c.dot(x, y, "#c99a12", 0.5)


def flax(c):
    for dx in (-3.4, -1.6, 0, 1.6, 3.4):
        c.line([(8 + dx * 0.5, 15.4), (8 + dx * 0.35, 10), (8 + dx * 1.3, 2.6 + abs(dx) * 0.5)], 1, "#c9b26a")
    for x, y in ((3.6, 4.4), (6, 2.4), (8.4, 1.6), (10.6, 2.6), (12.6, 4.6)):
        c.dot(x, y, "#5f8fe0", 0.7, 2)
    c.line([(5.6, 11), (10.4, 11)], 1.4, "#8f6a35")


def ramie(c):
    c.line([(8, 15.6), (8, 9)], 1.4, STEM)
    c.poly([(8, 1), (11.4, 3.4), (13.4, 7), (11.6, 10.6), (8, 12), (4.4, 10.6), (2.6, 7), (4.6, 3.4)], "#6fa858")
    c.line([(8, 11.4), (8, 2.6)], 0.8, "#c9e0b4")
    for y in (9.4, 6.6):
        c.line([(4.6, y - 2), (8, y), (11.4, y - 2)], 0.6, "#a6cc90")


def indigo(c):
    sprig(c, "#3f7a62", "#a35a5f", 3.2, 4.8, 3)
    for x, y in ((12, 1.4), (13.4, 3), (11.4, 3.4), (14, 5)):
        c.dot(x, y, "#e88aa8", 0.75, 1.4)


def jute(c):
    for dx in (-3, -1, 1, 3):
        c.line([(8 + dx * 0.8, 15.6), (8 + dx, 1)], 1.7, "#a3b765", edge=True)
    for y in (5, 11):
        c.line([(4, y), (12, y)], 1.3, "#c9a25c")
    c.leaf((11, 3.4), (15.4, 1), 2.4, LEAF)
    c.leaf((5, 3.4), (0.6, 1), 2.4, LEAF)


def stevia(c):
    sprig(c, "#5fae4f", "#8aae5a", 2.8, 4.4, 4, "#f7f7f2")


def capped(c, x, y, w, h, color, stem="#eadfc6", stem_width=0.36, length=1.1, spots=None, gill=None):
    """갓과 자루가 있는 버섯. (x, y)는 갓 아랫변의 가운데."""
    s = w * stem_width / 2
    c.poly([(x - s, y - 0.4), (x + s, y - 0.4), (x + s * 1.15, y + h * length), (x - s * 1.15, y + h * length)], stem, base=0.62)
    dome = [(x + w / 2 * math.cos(math.radians(a)), y + 0.4 - h * max(math.sin(math.radians(a)), 0) ** 0.8) for a in range(0, 181, 15)]
    c.poly(dome + [(x - w * 0.4, y + h * 0.24), (x + w * 0.4, y + h * 0.24)], color, tilt=(-0.4 / w, -0.5 / h), base=0.55)
    if gill:
        c.line([(x - w * 0.34, y + 0.4), (x + w * 0.34, y + 0.4)], 0.8, gill)
    for dx, dy in ((-0.24, -0.4), (0.08, -0.62), (0.26, -0.28)) if spots else ():
        c.dot(x + dx * w, y + dy * h, spots, 0.75)


def shiitake(c):
    capped(c, 8, 8.6, 13.4, 6.6, "#7d4d2c", spots="#dcb98a", length=0.95)


def matsutake(c):
    c.poly([(5.6, 6), (10.4, 6), (11, 13), (8, 15.4), (5, 13)], "#f0e3c8", base=0.62)
    c.poly([(3, 6.6), (4.4, 2.8), (8, 1), (11.6, 2.8), (13, 6.6), (10.4, 7.6), (5.6, 7.6)], "#b98a55")
    for x, y in ((6.5, 9.5), (9.5, 11.5), (7.5, 12.5), (6.5, 3.5), (9.5, 4.5)):
        c.dot(x, y, "#94683c", 0.5)


def fan(c, x, y, w, h, color, rim=None):
    """한쪽으로 펼쳐진 부채 모양 갓."""
    arc = [(x + w / 2 * math.cos(math.radians(a)), y - h * math.sin(math.radians(a))) for a in range(0, 181, 20)]
    c.poly(arc + [(x - w * 0.12, y + h * 0.7), (x + w * 0.12, y + h * 0.7)], color, tilt=(-0.3 / w, -0.5 / h))
    if rim:
        c.line(arc[1:-1], 0.9, rim)


def oyster_mushroom(c):
    for x, y, w, h in ((5, 6, 8, 3.6), (11, 7.6, 8, 3.6), (6.6, 11.2, 9.4, 4)):
        fan(c, x, y, w, h, "#b3a698", "#d8cfc4")
    c.poly([(6, 12.4), (9.6, 12.4), (8.6, 15.6), (6.8, 15.6)], "#efe8da")


def enoki(c):
    tips = ((2.6, 4.4), (13.4, 4.6), (5.4, 2.2), (10.8, 2.4), (8, 1.6), (6.6, 6), (10, 6.4))
    for i, (x, y) in enumerate(tips):
        c.line([(8 + (x - 8) * 0.5, 15), (x, y + 1)], 1.3, "#efe3c2" if i % 2 else "#d8c598")
        c.ball(x, y, 1.6, 1.3, "#fdf7e4")
        c.dot(x, y + 1.4, "#c4ae7c", 0.5)
    c.poly([(5, 12.4), (11, 12.4), (10.4, 15.8), (5.6, 15.8)], "#c9ae7a")


def wood_ear(c):
    c.poly([(2, 7), (4, 3), (8, 2), (12, 2.8), (14.4, 6.6), (13.4, 11), (10, 14), (7.6, 11.4), (4, 11.6)], "#5b3d35")
    c.poly([(5, 7), (7.6, 4.6), (11, 5), (11.6, 8.4), (9, 10)], "#7f594c", edge=False)
    c.line([(4, 8.6), (8, 7.4), (11.6, 9.4)], 0.8, "#3b2723")


def reishi(c):
    c.line([(6, 15.4), (5.4, 11), (7, 8.4)], 2.4, "#7a2f1f", edge=True)
    fan(c, 8.6, 8.6, 13, 6.4, "#b5432a")
    for r, col in ((6, "#f0dba4"), (4, "#d98a3f")):
        c.line([(8.6 + r * math.cos(math.radians(a)), 8.6 - r * 0.98 * math.sin(math.radians(a))) for a in range(10, 171, 20)], 0.9, col)


def button_mushroom(c):
    capped(c, 5.6, 7, 8.6, 5.4, "#f3efe4", "#e6dcc8", 0.42, 0.8)
    capped(c, 11, 11.4, 7.4, 4.6, "#f8f5ec", "#e6dcc8", 0.42, 0.8)


def neungi(c):
    c.poly([(6, 8), (10, 8), (9.4, 15.4), (6.8, 15.4)], "#a98d74")
    c.poly([(1.4, 4), (5, 2.4), (8, 4), (11.4, 2.2), (14.8, 4.4), (12.4, 8), (8, 10), (3.8, 8)], "#7a5a45")
    for x, y in ((3.5, 4.5), (6.5, 4.5), (9.5, 4.5), (12.5, 4.5), (5.5, 6.5), (8.5, 6.5), (11.5, 6.5)):
        c.dot(x, y, "#4a342a", 0.45)
    c.line([(4, 8.6), (8, 10.2), (12, 8.6)], 0.8, "#cdb9a4")


ITEMS = {f.__name__: f for f in (
    muskmelon, passion_fruit, jujube, tangerine, ginkgo_nut, quince, guava, mangosteen, rambutan, jackfruit, green_plum, tamarind,
    napa_cabbage, perilla, water_dropwort, garlic_chives, mustard_greens, arugula, daikon, burdock, balloon_flower, ginseng, jerusalem_artichoke,
    kabocha, kohlrabi, brussels_sprout, bracken, mugwort, chicory, parsnip, jicama, konjac, water_chestnut, red_radish, cherry_tomato,
    buckwheat, red_bean, mung_bean, dill, sage, black_pepper, wasabi, saffron, cumin, aloe, hibiscus, lemon_balm, cardamom, bay_leaf, star_anise, clove,
    shiitake, matsutake, oyster_mushroom, enoki, wood_ear, reishi, button_mushroom, neungi, rapeseed, flax, ramie, indigo, jute, stevia)}


def item(crop):
    c = Canvas(STYLE)
    ITEMS[crop](c)
    return c.image()


# ---- 밭과 물의 작물 ----

class Plant:
    """다 자란 크기(16x16)로 그리면 단계에 맞게 줄여 주는 붓. 바닥은 y=16이다."""

    def __init__(self, canvas, stage):
        self.c, self.stage, self.ripe = canvas, stage, stage == 3
        self.s = (0.34, 0.6, 0.84, 1)[stage]

    def at(self, p):
        return 8 + (p[0] - 8) * (0.5 + 0.5 * self.s), 16 - (16 - p[1]) * self.s

    def leaf(self, base, tip, width, color, vein=False, **more):
        self.c.leaf(self.at(base), self.at(tip), max(width * (0.35 + 0.65 * self.s), 1.5), color, vein, **more)

    def line(self, points, width, color, **more):
        self.c.line([self.at(p) for p in points], max(width * self.s, 0.8), color, **more)

    def ball(self, x, y, rx, ry, color, **more):
        self.c.ball(*self.at((x, y)), rx * self.s, ry * self.s, color, **more)

    def dot(self, x, y, color, light=0.6, size=1):
        self.c.dot(*self.at((x, y)), color, light, size)


SHOOTS = ((3, 3.4, 8.6), (13, 12.6, 8.2), (5.4, 5.6, 5), (10.6, 10.6, 4.6), (8, 8, 2.8))


def head_of_leaves(p, outer, inner, rib=None, width=5.4):
    for tip in ((0.6, 9.6), (15.4, 9.6), (2.6, 5.8), (13.4, 5.8)):
        p.leaf((8, 16.4), tip, width, outer)
    for tip in ((5, 4), (11, 4), (8, 2.8)):
        p.leaf((8, 16.4), tip, width, inner)
    if rib:
        for x, y in ((8, 7), (5.4, 8.4), (10.6, 8.4)):
            p.line([(8 + (x - 8) * 0.5, 16), (x, y)], 1.3, rib)


def bush(p, color, stem=STEM, width=3.2, dots=None, size=2, blossom=None):
    """잎 사이가 비치는 포기. dots는 익은 열매나 꽃의 색이고, blossom은 익기 전 꽃의 색."""
    joints = ((2.6, 10.8), (13.4, 10.4), (5.2, 6.2), (11, 5.6), (8, 2.8), (8, 10.4))
    for x, y in joints:
        p.line([(8 + (x - 8) * 0.25, 16), (8 + (x - 8) * 0.8, y + 2.6), (x, y)], 0.9, stem)
    for i, (x, y) in enumerate(joints):
        for a in ((172, 100, 20) if i % 2 else (160, 80, 8)):
            p.leaf((x, y + 1), polar(x, y + 1, a, 3.4), width * 0.78, color if a > 90 else shifted(color, 1))
    for x, y in ((3, 13.2), (12.8, 13), (7, 8.4), (10, 8.2), (5, 9), (9, 5)):
        if p.ripe and dots:
            p.dot(x, y, dots, 0.7, size)
        elif p.stage == 2 and blossom:
            p.dot(x, y, blossom, 0.8)


def upright(p, color, stem=STEM, width=2.4, top=None, center=None, spike=False, leafy=3):
    """곧게 선 줄기에 잎이 어긋나고 끝에 꽃이 피는 작물."""
    for i, (base, tx, ty) in enumerate(((2.6, 2, 4.6), (13, 13.6, 4), (7.8, 7.8, 1.6), (5.2, 5, 8), (10.6, 10.8, 7.4))):
        p.line([(base, 16.4), (tx, ty)], 0.9, stem)
        for k in range(leafy if i < 3 else 1):
            t = 0.22 + k * 0.62 / leafy + i * 0.03
            bx, by = base + (tx - base) * t, 16 + (ty - 16) * t
            side = 1 if (k + i) % 2 else -1
            p.leaf((bx, by + 0.4), (bx + side * 3, by - 1.8), width * 0.85, color if (i + k) % 3 else shifted(color, 1))
        if p.ripe and top:
            if spike:
                for k in range(4):
                    p.dot(tx + (k % 2 - 0.5), ty + k - 0.6, top, 0.8 - k * 0.1, 1.3)
            else:
                p.dot(tx, ty, top, 0.75, 2.4)
                if center:
                    p.dot(tx, ty, center, 0.7)


def umbels(p, color, flower, stem=STEM):
    """실처럼 가는 잎과 우산 모양 꽃."""
    for x, tx, ty in SHOOTS:
        base = 8 + (x - 8) * 0.5
        p.line([(base, 16), (tx, ty)], 0.9, stem)
        for t in (0.25, 0.45, 0.65):
            bx, by = base + (tx - base) * t, 16 + (ty - 16) * t
            for dx in (-2.4, 2.4):
                p.line([(bx, by), (bx + dx, by - 1.8)], 0.7, color)
        if p.ripe:
            for dx, dy in ((-1.6, 0), (0, -0.8), (1.6, 0)):
                p.line([(tx, ty + 1.4), (tx + dx, ty + dy)], 0.7, stem)
                p.dot(tx + dx, ty + dy, flower, 0.8)


def blades(p, color, count=9, width=1.7, flower=None):
    """풀처럼 가늘고 긴 잎."""
    for i in range(count):
        x = 2 + i * 12 / (count - 1)
        lean = (x - 8) * 0.35 + (i % 3 - 1) * 0.8
        p.leaf((8 + (x - 8) * 0.8, 16.6), (x + lean, 3.4 + (i * 5 % 4) * 1.2 + abs(x - 8) * 0.35), width, color if i % 2 else shifted(color, -1))
    if p.ripe and flower:
        for x, y in ((4, 4), (8, 2), (12, 4.4)):
            p.line([(8 + (x - 8) * 0.6, 16), (x, y)], 0.8, STEM)
            p.ball(x, y, 1.7, 1.5, flower)


def root_row(p, root, color, width=2.2, shoulder=1.9, reach=9):
    """땅 위로 어깨가 드러나는 뿌리채소 세 포기."""
    for x, k in ((3, 0), (13, 0), (8, 1.6)):
        for dx, dy in ((-2.4, 0.5), (2.4, 0.5), (-1, 0.95), (1.2, 0.85)):
            p.leaf((x, 14), (x + dx, 14 - reach * dy - k), width, color if dx < 0 else shifted(color, 1))
        if p.stage > 1:
            r = shoulder if p.ripe else shoulder * 0.7
            p.c.ball(x, 15.4 if p.ripe else 16, r, 2.4 if p.ripe else 1.8, root, edge=False)


def creeper(p, color, fruit, stripe, flower="#f7c93a"):
    """바닥을 기는 덩굴에 큰 열매가 하나 열린다."""
    for x, y, r in ((2.4, 11.6, 3), (13.6, 11.4, 3), (5, 8.6, 3), (10.8, 8.2, 3), (8, 11, 3)):
        p.line([(8, 16), (x, y + 1)], 0.9, STEM)
        for a in (170, 120, 60, 10):
            p.leaf((x, y + 1.4), polar(x, y + 1.4, a, r + 0.6), 3, color if a > 90 else shifted(color, 1))
    if p.stage == 2:
        for x, y in ((4, 10), (11, 9), (8, 12)):
            p.dot(x, y, flower, 0.8, 1.8)
    if p.ripe:
        p.ball(8, 12.4, 4.4, 3.6, fruit)
        for x in (6, 8, 10):
            p.line([(8 + (x - 8) * 0.5, 9.4), (x, 12.4), (8 + (x - 8) * 0.5, 15.6)], 0.7, stripe)


def climber(p, color, width=3.6, fruit=None, size=(1.8, 1.8), flower=None, stem="#5f7f38", chains=False):
    """지지대를 타고 오르는 덩굴. 뒤의 지지대는 따로 깐다."""
    top = (11, 6.6, 1.4, -1)[p.stage]
    points = [(8 + 3.4 * math.sin(y * 0.55), y) for y in np.arange(16.5, top, -1.2)]
    p.c.line(points, 1.1, stem)
    for i, (x, y) in enumerate(points[1:]):
        side = 1 if i % 2 else -1
        p.c.leaf((x, y), (x + side * 4.4, y - 1.6), width, color if i % 3 else shifted(color, 1))
    if p.stage == 2 and flower:
        for x, y in ((5.4, 5.6), (11.4, 9)):
            p.c.dot(x, y, flower, 0.85, 2)
    if p.ripe and fruit:
        for x, y in ((3.8, 4.4), (12.2, 7.2), (5.2, 12)):
            if chains:
                for k in range(4):
                    p.c.dot(x + k % 2, y - 1 + k, fruit, 0.75 - k * 0.08, 1.2)
            else:
                p.c.ball(x, y, *size, fruit)


def umbrella(p):
    p.line([(8, 16), (8, 6.4)], 1.8, "#9c7f8f")
    for y in (13.5, 11.5, 9.5):
        p.dot(8, y, "#5f4a58", 0.4)
    for a in (8, 40, 90, 140, 172):
        p.leaf((8, 7.4), polar(8, 7, a, 7 if a != 90 else 5.4), 3.4, LEAF if a % 80 else LIGHT, True)


def sprout_tower(p):
    p.line([(8, 16), (8, 4)], 2, "#8fae5a")
    for y in (13.8, 11.2, 8.6):
        for x in (5.6, 10.4):
            if p.stage > 1:
                p.ball(x, y, 1.7 if p.ripe else 1, 1.6 if p.ripe else 1, "#93c04f")
    for a in (10, 45, 90, 135, 170):
        p.leaf((8, 5.6), polar(8, 5.6, a, 6), 4, "#4f8f45", True)


def ferns(p):
    for x, y in ((1.2, 7), (14.8, 7.4), (4.4, 2.4), (12, 2)):
        p.line([(8, 16.4), (8 + (x - 8) * 0.62, 8 + (y - 8) * 0.3), (x, y)], 0.9, "#7d9440")
        for t in (0.42, 0.68, 0.94):
            bx, by = 8 + (x - 8) * t, 16 + (y - 16) * t
            for a in (165, 15):
                p.leaf((bx, by), polar(bx, by, a, 2.9 * (1.3 - 0.6 * t)), 1.5, "#6aa845", edge=False)
    if p.ripe:
        curl(p.c, 6.6, 5, "#a3ad55")


def ginseng_plant(p):
    for x, y in ((3.6, 8.4), (12.4, 8.4), (8, 5.6)):
        p.line([(8, 16), (x, y)], 0.9, "#8a6f45")
        for a in (175, 130, 90, 50, 5):
            p.leaf((x, y), polar(x, y, a, 3.8), 2.2, LEAF if a > 90 else LIGHT)
    if p.ripe:
        p.line([(8, 6), (8, 2)], 0.9, STEM)
        for x, y in ((7, 1.6), (9, 1.6), (8, 0.8), (8, 2.6)):
            p.dot(x, y, "#d8322c", 0.65, 1.3)


def bulb_leaves(p):
    if p.stage > 0:
        p.ball(8, 13, 3.6, 3, "#a9cf7a")
    for tip in ((1.4, 6.4), (14.6, 6.4), (4.8, 2.6), (11.2, 2.6)):
        p.line([(8, 12), ((8 + tip[0]) / 2, (12 + tip[1]) / 2)], 0.9, "#b9d98a")
        p.leaf(((8 + tip[0]) / 2, (12 + tip[1]) / 2 + 1), tip, 3.4, LEAF, True)


def aloe_plant(p):
    for a, r in ((14, 8), (166, 8), (38, 11), (142, 11), (62, 13), (118, 13), (90, 14)):
        p.leaf((8, 16.6), polar(8, 16.6, a, r), 3.6, "#5fa36a" if a > 90 else "#74b57c")
    for x, y in ((3, 10), (6.4, 6), (9.8, 7.4), (13, 10)):
        p.dot(x, y, "#d9efc8", 0.85)


def cactus(p):
    for path in ([(8, 16), (8, 8)], [(8, 10), (4, 7), (2, 9.6)], [(8, 9), (5.6, 4), (3, 3.4)], [(8, 9), (10.6, 4), (13.4, 4)], [(8, 10), (12, 7.6), (14.4, 10.4)]):
        p.line(path, 2, "#4f9a52", edge=True)
    if p.stage == 2:
        for x, y in ((3, 3.4), (13.4, 4)):
            p.dot(x, y, "#fff4d6", 0.9, 2)
    if p.ripe:
        for x, y in ((2.4, 10.4), (3, 3.8), (13.2, 4.4), (14, 11.2)):
            p.ball(x, y, 1.7, 2, "#e0407c")
            p.dot(x, y - 1.6, "#a9d05a", 0.7)


def crocus(p):
    blades(p, "#5f9a45", 9, 1.2)
    if p.ripe:
        for x, y in ((3.6, 9.4), (12.4, 9.8), (8, 6.6)):
            p.line([(x, 16), (x, y)], 0.8, "#d8d4e8")
            for a in (55, 90, 125):
                p.leaf((x, y + 2.4), polar(x, y + 2.4, a, 5), 2.6, "#9a6fd0")
            p.dot(x, y - 1.4, "#e2491f", 0.7)


def cardamom_plant(p):
    for x, y in ((1.6, 5.4), (14.4, 5), (4.8, 1.8), (11.2, 1.4), (8, 0.6)):
        p.leaf((8 + (x - 8) * 0.4, 16), (x, y), 3.2, LEAF if x < 9 else LIGHT, True)
    if p.ripe:
        for x, y in ((4, 14.6), (6.6, 13.4), (9.4, 14.4), (12, 13.6)):
            p.ball(x, y, 1.2, 1.5, "#c3d98a")


def lotus(p):
    for x, y, r in ((3.6, 9, 3.4), (12.6, 7.6, 3.4), (7.6, 12, 3)):
        p.line([(8 + (x - 8) * 0.6, 16), (x, y)], 0.9, STEM)
        p.ball(x, y, r, r * 0.5, "#5aa05a")
        p.dot(x, y - 0.2, "#a9d59a", 0.8)
    if p.ripe:
        p.line([(8, 16), (7.6, 5)], 0.9, STEM)
        for a in (20, 55, 90, 125, 160):
            p.leaf((7.6, 5.6), polar(7.6, 5.6, a, 4.8), 2.4, "#f08fb4")
        p.dot(7.6, 4.8, GOLD, 0.7)


def floating(p):
    for x, y in ((2, 13), (14, 13), (4.6, 10.6), (11.4, 10.6), (8, 9.4), (8, 13.4)):
        p.leaf((8, 15.4), (x, y), 4.2, "#5f9a45" if x < 9 else "#79b04f", True)
    if p.ripe:
        for x in (4.6, 11.4):
            p.leaf((x, 13.6), (x - 3, 12.4), 2, "#5b3a3f")
            p.leaf((x, 13.6), (x + 3, 12.4), 2, "#5b3a3f")
        p.dot(8, 9, "#ffffff", 0.9, 1.8)


def round_leaves(p):
    for x, y, r in ((3, 9, 3.2), (13, 8.6, 3.2), (5.8, 5, 3), (10.8, 4.4, 3), (8, 9.6, 3.2)):
        p.line([(8, 16), (x, y)], 0.9, "#a9cf7a")
        p.ball(x, y, r, r * 0.86, "#5fa845")
        p.line([(x, y + r * 0.6), (x, y - r * 0.5)], 0.7, "#a9d57f")
    if p.ripe:
        p.ball(8, 15, 2.2, 1.8, "#93b765")


def hollow_stems(p):
    bush(p, "#5fa63c", "#a8cf74", 2.6)
    if p.ripe:
        for x, y in ((4, 4.4), (8, 1.8), (12, 4)):
            p.dot(x - 1, y, "#ffffff", 0.9)
            p.dot(x + 1, y, "#ffffff", 0.9)
            p.dot(x, y - 0.8, "#ffffff", 0.9)


def thyme_plant(p):
    """낮고 둥글게 퍼지는 포기에 잔잎이 촘촘하고 분홍 꽃이 핀다."""
    for i, (x, y) in enumerate(((1.4, 10.6), (14.6, 10.8), (3.6, 7.4), (12.6, 7.2), (6.4, 5.4), (9.8, 5.2))):
        p.line([(8 + (x - 8) * 0.2, 16.2), (8 + (x - 8) * 0.7, y + 3), (x, y)], 0.8, "#8a7a55")
        for k in range(5):
            t = 0.3 + k * 0.16
            bx, by = 8 + (x - 8) * t, 16 + (y - 16) * t
            for side in (-1, 1):
                p.dot(bx + side * 1.2, by - 0.3 * side, "#6fae5c" if (k + i) % 2 else "#9ccf82", 0.6, 1.3)
        if p.ripe:
            for dx, dy in ((0, -0.6), (-1.1, 0.6), (1.1, 0.5)):
                p.dot(x + dx, y + dy, "#d79ae0", 0.75, 1.2)


def chamomile_plant(p):
    """실처럼 가는 잎과 가운데가 노란 하얀 꽃."""
    for i, (x, tx, ty) in enumerate(((3.4, 2.8, 7.6), (12.8, 13.2, 7.2), (6, 5.6, 3.4), (10, 10.6, 3), (8, 8, 9.4))):
        base = 8 + (x - 8) * 0.6
        p.line([(base, 16.2), (tx, ty)], 0.9, "#6f9a48")
        for t in (0.2, 0.42, 0.64):
            bx, by = base + (tx - base) * t, 16 + (ty - 16) * t
            for dx in (-2.2, 2.2):
                p.line([(bx, by), (bx + dx, by - 1.6)], 0.8, "#7fb552" if i % 2 else "#68a045")
        if p.ripe:
            for dx, dy in ((-1.5, 0), (1.5, 0), (0, -1.4), (0, 1.2)):
                p.dot(tx + dx, ty + dy, "#ffffff", 0.85, 1.6)
            p.dot(tx, ty, "#ffc928", 0.7, 1.4)
        elif p.stage == 2:
            p.dot(tx, ty, "#f3efc0", 0.8, 1.4)


def broad_leaves(p, color, spots, width=5):
    for x, y in spots:
        p.line([(8, 16.2), (8 + (x - 8) * 0.6, y + 2), (x, y)], 1, STEM)
    for i, (x, y) in enumerate(spots):
        side = -1 if x < 8 else 1
        p.leaf((x - side * 2.4, y + 1.4), (x + side * 2.4, y - 1.2), width, color if i % 2 else shifted(color, 1), True)


def cucumber_plant(p):
    broad_leaves(p, "#7cbf45", ((3, 8.6), (13, 8.2), (5, 4.6), (11, 4.2), (8, 2.6)), 4.6)
    if p.stage == 2:
        for x, y in ((4.6, 11.4), (11.4, 11), (8, 7.6)):
            p.dot(x, y, "#ffdf3a", 0.85, 1.9)
    if p.ripe:
        for x, y, n in ((3.6, 9, 5.6), (8.2, 7, 6.4), (12.6, 8.8, 5.6)):
            p.line([(x, y), (x + 0.2, y + n)], 2.8, "#2c7a3c")
            p.line([(x - 0.5, y + 0.8), (x - 0.4, y + n - 1)], 0.8, "#8fce6a")
            p.dot(x + 0.2, y + n + 0.4, "#ffdf3a", 0.85, 1.1)


def zucchini_plant(p):
    broad_leaves(p, "#5fa644", ((2.6, 7.4), (13.4, 7), (5.4, 3.6), (10.8, 3.2)), 5.6)
    if p.stage == 2:
        for x, y in ((4.4, 12.6), (11.8, 12.4)):
            p.dot(x, y, "#ffb92e", 0.8, 1.9)
    if p.ripe:
        for x, y, tx, ty in ((7, 11, 2.4, 14.6), (9, 10.6, 13.6, 14.4)):
            p.line([(x, y), (tx, ty)], 3.4, "#2f6b34")
            p.line([(x - 0.4, y - 0.4), (tx + (0.6 if tx < 8 else -0.8), ty - 0.8)], 0.8, "#a5cf7a")
            p.dot(tx, ty + 0.2, "#ffb92e", 0.85, 1.8)


def eggplant_plant(p):
    broad_leaves(p, "#6fa550", ((2.8, 7), (13.2, 6.6), (5.2, 3.4), (11, 3), (8, 6)), 4.6)
    if p.stage == 2:
        for x, y in ((4.6, 10.4), (11.4, 10), (8, 8.6)):
            p.dot(x, y, "#b48ae6", 0.75, 2)
            p.dot(x, y, "#ffe14a", 0.7)
    if p.ripe:
        for x, y in ((3.8, 11.6), (12.4, 11.4), (8, 12.2)):
            p.ball(x, y, 1.9, 3.2, "#6a2f9a")
            p.line([(x - 0.8, y - 1), (x - 0.8, y + 0.6)], 0.8, "#c79af0")
            p.line([(x - 1.2, y - 3), (x + 1.2, y - 3)], 1.1, "#8fc45a")


PLANTS = {
    "thyme": thyme_plant,
    "chamomile": chamomile_plant,
    "cucumber": cucumber_plant,
    "zucchini": zucchini_plant,
    "eggplant": eggplant_plant,
    "muskmelon": lambda p: creeper(p, LEAF, "#d8cf8a", "#a8b25c"),
    "kabocha": lambda p: creeper(p, "#3f8a3c", "#2f6a3a", "#7fae62"),
    "dragon_fruit": cactus,
    "napa_cabbage": lambda p: head_of_leaves(p, "#5fa03c", "#b4d468", "#f1efd0"),
    "bok_choy": lambda p: head_of_leaves(p, "#3f8f3a", "#5fae45", "#eef3dc", 4.8),
    "mustard_greens": lambda p: head_of_leaves(p, "#7a4a52", "#6f8f35", "#cfdc9a"),
    "chicory": lambda p: head_of_leaves(p, "#5f8a3c", "#8c2f48", "#f3e9e4"),
    "arugula": lambda p: blades(p, "#4f9a35", 8, 3),
    "perilla": lambda p: bush(p, "#4a8a3c", "#7a5a6a", 4.4),
    "garlic_chives": lambda p: blades(p, "#4a9440", 11, 1.5, "#f4f4ee"),
    "daikon": lambda p: root_row(p, "#eef0d8", LEAF),
    "red_radish": lambda p: root_row(p, "#d62a50", LEAF, 2.6, 1.9, 8),
    "parsnip": lambda p: root_row(p, "#eedfb6", "#5fa03c"),
    "burdock": lambda p: root_row(p, "#8b6540", "#5f8f45", 3.6, 1.4, 11),
    "balloon_flower": lambda p: upright(p, "#5f9a4f", STEM, 2.4, "#7a68cf", "#efeaff"),
    "ginseng": ginseng_plant,
    "jerusalem_artichoke": lambda p: upright(p, LEAF, STEM, 3, "#ffd23a", "#a8701f"),
    "kohlrabi": bulb_leaves,
    "brussels_sprout": sprout_tower,
    "bracken": ferns,
    "mugwort": lambda p: upright(p, "#7ba274", "#a9ba94", 2.6, "#d3cfa0", spike=True),
    "jicama": lambda p: (bush(p, "#5fa040", blossom="#a58ae0", width=4), p.ripe and [p.c.ball(x, 15.6, 2.4, 2, "#c9a06a") for x in (4.4, 11.4)]),
    "konjac": umbrella,
    "cherry_tomato": lambda p: bush(p, "#3f8a35", dots="#e8382a", size=2.1, blossom="#ffe14a"),
    "buckwheat": lambda p: upright(p, "#6fa84a", "#b0545a", 2.8, "#ffffff", "#f0b8c4"),
    "red_bean": lambda p: bush(p, "#5a9a3a", dots="#8a4a3a", size=2, blossom="#ffe26a"),
    "mung_bean": lambda p: bush(p, "#7fb04a", dots="#3d3426", size=2, blossom="#f2e24a", width=3.8),
    "dill": lambda p: umbels(p, "#6fae4f", "#e3dc4a"),
    "cumin": lambda p: umbels(p, "#79a865", "#f6dfe6"),
    "sage": lambda p: upright(p, "#93a98a", "#8f9a72", 2.8, "#8f6fd0", spike=True),
    "saffron": crocus,
    "aloe": aloe_plant,
    "hibiscus": lambda p: (bush(p, "#3f8a3c", blossom="#e2405f"), p.ripe and [star(p.c, x, y, 2.9, "#e2405f") for x, y in ((4, 9.4), (11.8, 10), (7.8, 4.4))]),
    "lemon_balm": lambda p: bush(p, "#86c23f", "#8aae46", 3.8),
    "oregano": lambda p: bush(p, "#7fa845", "#8f8a5a", 2.8, "#d79ac0", 1.5),
    "cardamom": cardamom_plant,
    "rapeseed": lambda p: upright(p, "#5f9a4f", "#7fa844", 2.6, "#ffdc2e", spike=True, leafy=3),
    "flax": lambda p: upright(p, "#7fae5a", "#8fae5a", 1.7, "#5f8fe0", "#f3f3ff"),
    "ramie": lambda p: upright(p, "#6fa858", STEM, 4.2),
    "indigo": lambda p: upright(p, "#3f7a62", "#a35a5f", 2.8, "#e88aa8", spike=True),
    "jute": lambda p: upright(p, "#79b04a", "#a3b765", 2.2, "#ffe14a"),
    "stevia": lambda p: bush(p, "#5fae4f", "#8aae5a", 2.8, "#f7f7f2", 1.4),
    "water_dropwort": hollow_stems,
    "lotus_root": lotus,
    "water_chestnut": floating,
    "wasabi": round_leaves,
    "passion_fruit": lambda p: climber(p, "#4f9a3f", 4.2, "#6d3566", (2, 2), "#e6d9ff"),
    "black_pepper": lambda p: climber(p, "#3f8a45", 3.8, "#b8322c", flower="#dfe8b0", chains=True),
    "vanilla_bean": lambda p: climber(p, "#4a9a4a", 3, "#5f3a22", flower="#fff6cf", chains=True),
}


def plant(crop, stage):
    c = Canvas(STYLE)
    PLANTS[crop](Plant(c, stage))
    return c.image()


def spawn(color):
    """버섯 종균: 하얀 균사가 퍼진 톱밥 덩어리."""
    c = Canvas(STYLE)
    c.poly([(3, 5.6), (7, 3.4), (13, 4.6), (14, 9), (12.4, 13.4), (6.4, 14.2), (2.4, 11)], "#b08a5a")
    for x, y in ((4.5, 7.5), (6.5, 5.5), (8.5, 8.5), (11.5, 6.5), (6.5, 11.5), (10.5, 11.5), (12.5, 9.5), (5.5, 9.5), (9.5, 5.5)):
        c.dot(x, y, "#fbf7ea", 0.85)
    # 어떤 버섯인지 알 수 있게 갓 색의 어린 버섯을 하나 올린다
    capped(c, 8, 6.4, 7.6, 4.6, color, length=0.8)
    return c.image()


# ---- 그 밖의 블록 ----

def trellis():
    c = Canvas(STYLE)
    for y in (4.5, 11.5):
        c.line([(-1, y), (17, y)], 1.2, "#8f6538")
    for x in (2.5, 13.5):
        c.line([(x, -1), (x, 17)], 1.8, "#a87a48")
    for x in (2.5, 13.5):
        for y in (4.5, 11.5):
            c.dot(x, y, "#d9c08a", 0.7)
    return c.image()


def greenhouse():
    """나무 틀에 초록빛 유리를 끼우고 가운데에 새싹을 그린 온실 블록."""
    c = Canvas(STYLE)
    c.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], "#a87a48", edge=False, tilt=(0, 0), base=0.55)
    c.poly([(1, 1), (15, 1), (15, 15), (1, 15)], "#7d5630", edge=False, tilt=(0, 0), base=0.45)
    c.poly([(2, 2), (14, 2), (14, 14), (2, 14)], "#a9dcc0", edge=False, tilt=(-0.02, -0.03), base=0.6)
    for x, y in ((3, 6), (4, 5), (5, 4), (6, 3), (10, 13), (11, 12), (12, 11)):
        c.dot(x + 0.5, y + 0.5, "#eefaf2", 0.85)
    for x, y in ((0.5, 0.5), (15.5, 0.5), (0.5, 15.5), (15.5, 15.5)):
        c.dot(x, y, "#d9c08a", 0.7)
    c.line([(8, 14), (8, 7.6)], 1.3, "#4f8f3a")
    c.leaf((8, 9.4), (3.8, 5.8), 3.6, "#4f9a35")
    c.leaf((8, 8.8), (12.4, 4.8), 3.8, "#6fbf45")
    return c.image()


def withered():
    c = Canvas(STYLE)
    for path in ([(6, 16), (5, 10), (2, 8), (1.4, 11)], [(8, 16), (8.4, 8), (11, 5.6), (13, 8.6)], [(10, 16), (11.6, 12), (14.4, 12)]):
        c.line(path, 1.1, "#9a7b48")
    for base, tip in (((5, 11), (1.8, 14)), ((8.2, 11), (5.4, 13.6)), ((8.6, 8), (5.4, 6.6)), ((11.6, 12), (13.6, 15)), ((12, 6.6), (14.6, 11))):
        c.leaf(base, tip, 2.4, "#b0904f", False)
    return c.image()


def substrate():
    c = Canvas(STYLE)
    c.poly([(-1, -1), (17, -1), (17, 17), (-1, 17)], "#7d5a3a", edge=False, tilt=(0, 0), base=0.5)
    for i in range(46):
        x, y = (i * 7 + i // 5 * 3) % 16, (i * 11 + i // 4) % 16
        c.dot(x + 0.5, y + 0.5, ("#5b3f28", "#a07a4e", "#efe8d4")[i % 3], 0.55)
    return c.image()


def blossoms(color, center=GOLD):
    """잎 위에 겹치는 꽃."""
    c = Canvas(STYLE)
    for x, y in ((3.5, 3.5), (11.5, 5.5), (5.5, 11.5), (13.5, 13.5)):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            c.dot(x + dx, y + dy, color, 0.8 if dx + dy < 0 else 0.6)
        c.dot(x, y, center, 0.65)
    return c.image()
