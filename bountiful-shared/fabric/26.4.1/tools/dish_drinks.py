"""음료와 술의 그림. 잔이나 병의 모양으로 종류를, 앞에 크게 놓은 재료로 맛을 구별한다.

"모양 색,색 +재료@x:y"로 적는다. 첫 색은 음료, 둘째 색은 거품·상표·그릇이다. 음료 색을 "가/나"로 적으면 아래쪽이 나 색이다.
"""
import dish_bowls
import textures
from dish_bowls import rgb, tone

# L은 음료, F와 f는 둘째 색, e·g·h는 유리, W와 w는 흰 것, K는 마개
GLASS = {"e": "b4cce6", "g": "e6f2ff", "h": "7c9cc4", "W": "fffdf6", "w": "d4dcea", "K": "a8683a", "T": "f8ecd0", "k": "2a1810"}
SHAPES = {
    "wine": "geeeeeg gLLLLLg gLWLLLg gLWLLLg gLLLLLg .gLLLg. ..ghg.. ...h... ...h... ...h... .ggggg. .......",
    "flute": "geeeg gLWLg gLLLg gWLLg gLLLg gLLWg gLWLg gLLLg .gLg. ..h.. ..h.. ..h.. .ggg.",
    "coupe": "gLLLLLLLLLg gLWLLLLLLLg .gLLLLLLLg. ..gghhhgg.. .....h..... .....h..... .....h..... .....h..... ...ggggg...",
    "martini": "gLLLLLLLLLg .gLWLLLLLg. ..gLWLLLg.. ...gLLLg... ....gLg.... .....h..... .....h..... .....h..... .....h..... ...ggggg...",
    "highball": "geeeeeeg gLLLLLLg gLWWLLLg gLWwLWLg gLLLLLLg gLLLWWLg gLLLWwLg gLWLLLLg gLLLLLLg gLLLLLLg gLLLLLLg gLLLLLLg hhhhhhhh",
    "rocks": "geeeeeeeeeg gLWWLLLLLLg gLWwLLWWLLg gLLLLLWwLLg gLLLLLLLLLg gLLLLLLLLLg gLLLLLLLLLg hhhhhhhhhhh",
    "julep": "ggwWwWwgg gWwWwWwWg wwwwwwwww .gwwwwwh. .gwwwwwh. .gwwwwwh. .gwwwwwh. ..gwwwh.. ..hhhhh..",
    "hurricane": ".geeeeeg. .gLLLLLg. .gLWLLLg. ..gLLLg.. ..gLLLg.. .gLWLLLg. .gLLLLLg. .gLLLLLg. ..gLLLg.. ...ghg... ....h.... ..ggggg..",
    "snifter": "..geeeg.. .geeeeeg. gLLLLLLLg gLWLLLLLg gLLLLLLLg .gLLLLLg. ..ghhhg.. ....h.... ....h.... ..ggggg..",
    "beer": "...FFFFFF. ..FFFFFFFF hhgFFLFFLFg h.gLFLLFLLg h.gLWLLLLLg h.gLWLLLLLg h.gLLLLLLLg h.gLWLLLLLg hhgLLLLLLLg ..gLLLLLLLg ..hhhhhhhhh",
    "bottle": "..KK.. ..LL.. ..LL.. ..LL.. .LLLL. LLLLLL LWLLLL LWLLLL FFFFFF FFFFFF FFFFFF LWLLLL LLLLLL llllll",
    "slim": ".KK. .ee. .ee. .LL. .LL. LLLL LWLL LWLL LWLL LLLL LLLL LLLL llll",
    "liquor": "...KKK... ...KKK... ...eee... .LLLLLLL. LLLLLLLLL LWLLLLLLL FFFFFFFFF FFFFFFFFF FFFFFFFFF LWLLLLLLL LLLLLLLLL lllllllll",
    "jar": ".KKKKKKKK. .KKKKKKKK. ..geeeeg.. .gLLLLLLg. gLWLLLLLLg gLWLLLLLLg gLWLLLLLLg gLLLLLLLLg gLLLLLLLLg gLLLLLLLLg gLLLLLLLLg .hhhhhhhh.",
    "tokkuri": ".FFF..... ..F...... ..F...... .FFF..... FWFFF.... FWFFFF... FWFFFF... ffffff... FFFFFFWWW FFFFFFWLW .FFFF.WWW",
    "shot": "geeeeeeg gLLLLLLg gLWLLLLg gLWLLLLg gLLLLLLg .gLLLLg. .hhhhhh. .hhhhhh.",
    "tumbler": "geeeeeeeg gLLLLLLLg gLWLLLLLg gLWLLLLLg gLLLLLLLg gLLLLLLLg .gLLLLLg. .gLLLLLg. .gLLLLLg. .gLLLLLg. .hhhhhhh.",
    "shake": "....WWW.... ...WWWWWw.. .gWWWWWWwg. .gLLLLLLLg. .gLWLLLLLg. .gLWLLLLLg. ..gLLLLLg.. ..gLLLLLg.. ..gLLLLLg.. ...gLLLg... ...hhhhh...",
    "bubble": ".....KK... .....KK... .FFFFKKFF. FFFFFFFFFF .gLLLLLLg. .gLWLLLLg. .gLWLLLLg. .gLLLLLLg. ..gkLkLg.. ..gLkLkg.. ..gkLkkg.. ..hhhhhh..",
    "whitebubble": "......KK... ......KK... geeeeeKKeeg gLLLLLLLLLg gLWLLLLLLLg gLWLLLLLLLg gLLLLLLLLLg .gLLLLLLLg. .gWgWLWgWg. .ggWgWgWgg. .gWgWgWgWg. .hhhhhhhhh.",
    "cup": ".FFFFFFFF... FLLLLLLLLFFF FFLLLLLLFF.F FFFFFFFFFF.F FWFFFFFFFFF. .FFFFFFFF... ..ffffff.... WWWWWWWWWWWW .wwwwwwwwww.",
    "mug": ".FFFFFFFF.. FLLLLLLLLF. FFLLLLLLFFF FFFFFFFFFFF FWFFFFFFF.F FWFFFFFFF.F FFFFFFFFFFF FFFFFFFFFF. .ffffffff..",
    "bowl": "...FFFFFFF... .FFLLLLLLLFF. FLLLLLLLLLLLF FLLLLLLLLLLLF FFLLLLLLLLLFF FFFFFFFFFFFFF .FFFFFFFFFFF. .fFFFFFFFFFf. ...fffffff...",
    "pitcher": "geeeeeeg... gLLLLLLggg. gLWLLLLg..g gLWLLLLg..g gLLWWLLg..g gLLWwLLg..g gLLLLLLggg. gLLLLLLg... gLLLLLLg... gLLLLLLg... hhhhhhhh...",
    "cezve": "..........KK .FFFFFFFFKK. FLLLLLLLFF.. FLLLLLLLFF.. .FFFFFFFF... .FWFFFFFF... FFWFFFFFFF.. FFFFFFFFFF.. .ffffffff...",
    "crock": "...RRRRR... ..RRRRRRR.. ...FFFFF... .FFFFFFFFF. FFWFRRRFFFF FFWRRRRRFFF FFFRRRRRFFF FFFFRRRFFFF FFFFFFFFFFF .fffffffff.",
}
# 재료 하나, 둘일 때의 가운데 자리
SPOTS = {
    "cup": ((8, 3.5), (12, 4)), "mug": ((8, 3.5), (12, 11.5)), "bowl": ((8, 5), (12, 6)), "jar": ((6, 10), (12, 11.5)), "cezve": ((11.5, 12), (4, 4)), "pitcher": ((11.5, 11.5), (4, 10)),
    "tokkuri": ((11, 4.5), (4, 9)), "coupe": ((12, 5), (4, 4)), "martini": ((12, 6), (4, 4)), "rocks": ((11.5, 6), (4.5, 5)), "julep": ((8, 4), (12, 6)), "shot": ((11.5, 8), (4, 4)), "crock": ((12, 11), (4, 4)),
}
STAMPS = {
    "persimmon": ".gGg. OOOOO OWOOo OOOOo .ooo.", "grapes": "..g.. VVVV. VcVVx .VVVx ..Vx.", "greengrapes": "..g.. LLLL. LWLLl .LLLl ..Ll.", "tangerine": "..gG. .OOO. OWOOo OOOOo .ooo.", "pomegranate": ".r.r. .RRR. RPrPR RrPrr .rrr.", "aloe": "G..G.G GG.GGL .GGGG. ..GgG.",
    "passionfruit": ".VVV. VyYyV VYkYV VyYyV .VVV.", "starfruit": "..Y.. .YWY. YYyYY .YYYy .Y.y.", "mango": "..gO. .OOOO OYOOo OOOoR .ooR.", "cardamom": ".GG.. GLGg. GLGgG .ggLG ...Gg", "ginger": "..TT. T.Tt. TTTTt .tTTT ..t..", "turmeric": "..OO. O.Oo. OOOOo .oOOO ..o..", "soybean": ".TT.. TTTt. .tTTT ..TTt",
    "wheat": "..Y.y .YyY. YyYy. yYy.. n....", "rice": "..T.T .TtT. TtT.. gT... g....", "hops": ".GL. GLGL LGLG GLGg .Gg.", "lavender": ".V... VxV.. .Vx.V .g.VV .g.g.", "grapefruit": ".OOO. ORPRO OPWPO ORPRO .OOO.", "lychee": ".RRR. RWWWr RWnWr rWWWr .rrr.", "dragonfruit": ".GpG. pWkWp pkWkp pWkWp .ppp.",
    "wholebanana": "....n ...YY ..YYy YYYYy .yyy.", "chocobar": "HJHJ JKJK HJHJ JKJK", "bigginseng": ".gGg.. ..TT.. .TTTT. .TWTTt .TTTt. TT.TTt T...Tt",
    "melonball": "..nn. .MLM. MLMLm LMLMm MLMLm .mmm.",
    "canolaflower": ".Y.Y. YyYyY .YgY. ..g.. .gg..", "oliveb": ".gg.. gLGGg gGGGg gGGgg .ggg.",
    "beet": ".gGg. ..g.. .rrr. rRrrr .rrr. ..r..", "honey": ".nnn. YYYYY yYWYy yYYYy .yyy.", "quince": "..n.. .YYY. YWYYy YYYYy .yyy.", "cornear": "..Y.. .YyY. gYYYg gyYyg .gGg.", "date": ".jj.. jHjj. jjjDj .jDHj ...jD", "pumpkin": "..g.. OoOoO OYOoO OoOoO .ooo.", "buckwheat": ".W.W. WPWPW .WgW. ..g.. .gg..", "celery": "G.G.G .GLG. ..L.. ..L.. ..L..",
    "hibiscus": ".P.P. PRRRP .RyR. PRRRP .P.P.", "chamomile": ".W.W. WWYWW .YyY. WWYWW .W.W.", "vanilla": ".W.WK WyW.K .W..K ...K. ..K..", "reishi": ".QQQQ. QqQqQq .WWWW. ..qq.. ..qq..", "wholeegg": "..T.. .TTT. TWTTt TTTTt .ttt.", "umbrella": "..p.. .pWp. pWpWp ..n.. ..n..", "cranberry": ".RR. RPRR RRrR .rr.", "pinefruit": "g.G.g .gGg. .YyY. YyYyY yYyYy .yYy.", "watermelon": "RRRRR RkRkR gRRRg .ggg.", "rawpotato": ".NNN. NTNNn NNNNn .nnn.", "breadslice": ".NNN. NTTTn NTTTn NTTTn nnnnn",
}


def pour(spec, toppings, palette, stamps):
    """그림의 칸과 색. "mit 경로"면 다른 모드의 그림에 재료만 놓는다."""
    name, _, colors = spec.partition(" ")
    cells = {}
    if name == "mit":
        source = textures.load(colors)
        left = source.getbbox()[0]
        shift = left - 1 if toppings else 0
        for x in range(16):
            for y in range(16):
                if source.getpixel((x, y))[3] and x - shift >= 0:
                    cells[x - shift, y] = source.getpixel((x, y))[:3]
    else:
        liquid, second = (colors.split(",") + ["fffdf6"])[:2]
        upper, _, lower = liquid.partition("/")
        rows = SHAPES[name].split()
        width, top = len(rows[0]), 15 - len(rows)
        shift = 1 if toppings and width < 13 else (16 - width) // 2
        filled = [y for y, row in enumerate(rows) if "L" in row] or [0]
        middle = filled[0] + (filled[-1] - filled[0]) * 0.5
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char == ".":
                    continue
                color = rgb(lower if lower and y > middle else upper) if char in "Ll" else rgb(second) if char in "Ff" else rgb(GLASS.get(char, "c8281e"))
                if char == "L" and x + 1 < len(row) and row[x + 1] in "ghe" or char in "lf":
                    color = tone(color, 0.76)
                cells[x + shift, y + top] = color
    table = {**palette, **dish_bowls.MORE}
    every = {**stamps, **dish_bowls.STAMPS, **STAMPS}
    spots = iter(SPOTS.get(name, ((11.5, 11), (11.5, 4))))
    for topping in toppings:
        topping, _, spot = topping.partition("@")
        cx, cy = map(float, spot.split(":")) if spot else next(spots)
        shape = every[topping].split()
        left, up = round(cx + 0.01 - len(shape[0]) / 2), round(cy + 0.01 - len(shape) / 2)
        stamp = {(left + x, up + y): rgb(table[char]) for y, row in enumerate(shape) for x, char in enumerate(row) if char != "." and 1 <= left + x <= 14 and 1 <= up + y <= 14}
        for x, y in stamp:
            # 재료 둘레를 테두리처럼 어둡게 해서 잔과 떼어 놓는다
            for near in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if near in cells and near not in stamp:
                    cells[near] = tone(cells[near], 0.45)
        cells.update(stamp)
    return cells
