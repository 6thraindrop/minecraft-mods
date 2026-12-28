"""제과 그림. 요리마다 따로 찍은 16x16 그림이다.

작은 칸에서도 알아보도록 세 가지를 지킨다: 요리마다 윤곽이 다르다, 둘레에 어두운 테두리를 두른다, 재료는 네댓 칸으로 크게 얹는다.
글자 하나가 한 칸이고 색은 PALETTE에 있다. 숫자는 그림마다 정하는 색이다.
"""
from PIL import Image

import dish_bowls
import dish_drinks

PALETTE = {
    # 구운 색: 밝은 것부터
    "A": "f7cf82", "B": "e0a04a", "C": "b36c2a", "D": "7c451c",
    # 크림, 접시
    "W": "fffdf6", "w": "e9dcc8", "v": "c8b59c", "S": "dfe5ee", "s": "9aa5b8",
    # 초콜릿
    "H": "94603c", "J": "64381f", "K": "3e2012", "k": "1e1210",
    # 노랑, 주황, 빨강, 분홍
    "Y": "ffe45c", "y": "f2b82c", "O": "ff9c30", "o": "d8661a", "R": "f03c3c", "r": "a8142c", "P": "ffa4c0", "p": "e4608c",
    # 풀빛, 파랑, 보라
    "G": "80cc3e", "g": "3c8a2a", "L": "cdea7c", "l": "8fbe46", "M": "a8c858", "m": "6c8e30", "U": "6c80ea", "u": "363c98", "c": "b8c6ff", "V": "8e4a9c", "x": "4c2460",
    # 계피, 버섯 갓
    "Q": "c8683a", "q": "8a3a18",
    # 견과, 옅은 반죽
    "N": "e0a860", "n": "854a1e", "T": "f4e0b4", "t": "d2b07a",
}

# ---- 크게 얹는 재료 ----
STAMPS = {
    "strawberry": "gGgG. RRRRR RYRRr .RRYr ..Rr.",
    "blueberry": ".UU. UcUu UUUu .uu.",
    "raspberry": ".Pp. pRPr RpRr .rr.",
    "blackberry": ".Vx. VcVx xVxx .xx.",
    "fig": "..g.. .xVx. xPPPx VPYPV xPPPx .xxx.",
    "pear": "..n... ..LL.. .LLLl. LLWLLl LWLLLl .Llll.",
    "grape": ".LL. LWLl LLLl .ll.",
    "kiwi": ".ggGGg. gGGkGGg GGkWkGG GkWWWkG GGkWkGG .gGkGg.",
    "cherry": "...g. ..g.. .RRr. RWRRr RRRRr .rrr.",
    "apple": "..n.. RRgRR RWRRr RRRRr .RRr.",
    "peach": "..gG. .OOO. OPOoP OOOoP .Poo.",
    "walnut": ".NNnNN. NnNnNnN NNnnnNN NnNnNnN .NNnNN.",
    "mushroom": "..QQQQ.. .QQWQQQ. QQQQQWQQ QqTTTTqQ ...TT... ...TTt..",
    "cream": "..W.. .WWw. .wWW. WWWWw wWWww",
    "lemon": ".YYY. YyWyY YWWWY YyWyY .YYY.",
    "orange": ".OOO. OoWoO OWWWO OoWoO .OOO.",
    "banana": ".yYy. yTTTy YTnTY yTTTy .yyy.",
    "coconut": ".nnnn. nWWWWn nWwwWn nnWWnn .nnnn.",
    "peanut": ".TT... TNTT.. TTNT.. .TTTT. ..TNTT ..TTNT ...TT.",
    "mint": ".G..G GGgGG .GgG. ..g..",
    "tealeaf": "...G GGGG GGgG gGG. g...",
    "pistachio": ".TT. TGGt TGgt .tt.",
    "almond": ".T. TNT TNT .t.",
    "cinnamon": "....QQ ...QQq ..QQq. .QQq.. QQq... Qq....",
    "coffee": ".Dn. DnKD DKnD .DD.",
    "chestnut": "..N.. .NNn. NTNnn TTTTn .ttt.",
    "crown": "Y.Y.Y YRYUY YYYYY yyyyy",
    "sweetpotato": ".....pp ..ppppP .pPpppr pYYprr. YYYyr.. yYyr...",
    "butter": "WYYY YYYy yyyy",
    "berrybead": "RR Rr",
    "pinering": ".YYYY. YYyyYY YyRryY YyrryY YYyyYY .YYYY.",
    "chive": "Gg gG",
    "pistachios": ".G..G. GgGGgG .GgGG.",
    "prawn": ".oOo. OTOTO o..Oo ..TOO .RR..",
    "mussel": ".kkkk. kOOOOk kOOOkk .kkkk.",
    "apricot": ".OOO. OOYOO OYnYO OOYOo .Ooo.",
    "plum": ".VVV. VPPPV VPnPx VPPPx .xxx.",
    "carrot": "gGgG. .OOO. OYOoo .OOo. ..o..",
    "chip": "KJ KK",
}

TART = "...BAAAAAAB... .BA11111111AB. BA1111111111AB BA1111111112AB BBA11111122ABB CBBAAAAAAAABBC .BCBBCBBCBBCB. ..CCBCCBCCBC.."
SLICE = ".........1AB.. .......111AAB. .....111111AAB ...11111111AAB .1111111111ABB 33333333333ABB 34344343443BBC 33433434334BBC BBBBBBBBBBBBCC .CCCCCCCCCCCC."
PIE = "...BAABAABA... .BA11A11A11AB. BA11A11A11A1AB BAAAAAAAAAAAAB BA11A11A11A1AB BBA1A11A11AABB CBAAAAAAAAAABC .CBBCBBCBBCBC. ..CCCCCCCCCC.."
MACARON = "...11111111... .111W1111112.. 11WW1111111222 11111111111222 .2322322322322 .444444444444. 5444444444445. .2322322322322 11111111111222 .222222222222. ...22222222..."
MACARON = MACARON.replace("322322322322", "323232323232")
COOKIE = "....1111111... ..11111111111. .1111111111112 11111111111112 11111111111112 11111111111112 11111111111112 11111111111122 .1111111111122 .1111111111222 ..11111111222. ....2222222..."
RING = "....1111111... ..11111111111. .1111122211112 1111......1112 1112......1112 11111....11112 .1111111111122 .3111111111133 ..33311111333. ....3333333..."
MUFFIN = "....111111.... ..1111111111.. .111111111112. .111111111122. 11111111111122 .222222222222. ..34434434433.. ..3443443443.. ...44344344... ...44344344..."
MUFFIN = MUFFIN.replace("..34434434433..", "..3443443443..")
CAKESLICE = "...........11. .........11112 .......1111112 .....111111112 ...11111111112 .1111111111112 33333333333332 34444444444442 34444444444442 55555555555552 34444444444442 34444444444442 33333333333332"


def picture(rows, *stamps, at=None, **colors):
    """rows는 모양, stamps는 (재료, 왼쪽, 위), 숫자 색은 c1="색" 꼴로 준다."""
    return rows, stamps, at, {key[1:]: value for key, value in colors.items()}

# ---- 젤리 틀 ----
JELLY_FLUTED = "....313131.... ...31112112... ..3111211212.. ..3112112112.. .311121121122. .311211211212. 31112112112122 31121121121122 21212121212122 SSSSSSSSSSSSSS .ssssssssssss."
JELLY_CUBES = "....333333.... ....311112.... ....311112.... ....311112.... 33333332333333 31111123111112 31111123111112 31111123111112 22222222222222 SSSSSSSSSSSSSS .ssssssssssss."
JELLY_GOBLET = "S311111111112S S113111111112S S111311111112S .S1111111122S. .S1111111122S. ..S11111122S.. ...S222222S... .....SSSS..... ......ss...... ....SSSSSS.... ...ssssssss..."
JELLY_PEEL = "44444444444444 43111111111124 43113111111124 .431111111124. .441111112144. ..4411112244.. ....444444.... 444........444 43144444444124 .441111111244. ...44444444..."
JELLY_RING = "...33333333... .333111111332. 33111111111122 311112222111122 31112....21112 31112....21112 33111333311122 .311111111122. ..2222222222.. SSSSSSSSSSSSSS .ssssssssssss."
JELLY_DOME = ".....3333..... ...33111111... ..3311111112.. ..3111111112.. .311111111112. .311111111122. .311111111122. .311111111222. .222222222222. SSSSSSSSSSSSSS .ssssssssssss."
JELLY_SHEET = "....3333333333 ...31111111112 ..311111111122 .3111111111222 3111111111222. 222222222222.. 222222222222.. SSSSSSSSSSSSS. .sssssssssss.."
JELLY_RING = JELLY_RING.replace("311112222111122", "31111222211122")

    # ---- /끝

PICTURES = {
    # ---- 중간 재료 ----
    "meringue": picture("...........RR. ..........Rr.. ....W....sS... ...WWW..sSs... ..WWWWWsSsS... .WWwWWWsSsSWw. WWWWWwWsSsWWWw ssssssssssssss sSWWSSSSSSSSss .sSSSSSSSSSss. ..ssSSSSSsss.. ....ssssss....", cS="b4c0d0", cs="74829a"),
    "whipped_cream": picture("......WW...... .....WWWw..... .....wWWW..... ....WWWwww.... ...WWWWWWWw... ...wwWWWWWWW.. ..WWWWwwwwww.. .WWWWWWWWWWWw. UUUUUUUUUUUUUU uUcUUUUUUUUUUu .uUUUUUUUUUUu. ..uuUUUUUUuu.. ....uuuuuu...."),
    # ---- 타르트 ----
    "strawberry_tart": picture(TART, ("strawberry", 5, 3), ("strawberry", 2, 6), ("strawberry", 9, 6), c1="fff0b0", c2="f0d078"),
    "blueberry_tart": picture(TART, ("blueberry", 4, 4), ("blueberry", 8, 4), ("blueberry", 2, 7), ("blueberry", 6, 7), ("blueberry", 10, 7), ("blueberry", 6, 2), c1="fff0b0", c2="f0d078"),
    "raspberry_chocolate_tart": picture(SLICE, ("raspberry", 3, 5), ("raspberry", 7, 3), c1="5a301c", c3="3e2012", c4="64381f"),
    "fig_tart": picture(TART, ("fig", 1, 4), ("fig", 10, 4), ("fig", 5, 5), c1="fff6dc", c2="ead8ac"),
    "pear_almond_tart": picture(TART, ("pear", 1, 4), ("pear", 9, 4), ("almond", 7, 8), ("almond", 7, 3), c1="e8b45c", c2="cc8c3c"),
    "engadine_tart": picture(SLICE, ("walnut", 5, 3), c1="f2c070", c3="a85c1c", c4="f4dcae"),
    "chocolate_tart": picture(TART, ("cream", 5, 4), c1="64381f", c2="3e2012"),
    "green_grape_tart": picture(TART, ("grape", 3, 4), ("grape", 9, 4), ("grape", 6, 3), ("grape", 1, 7), ("grape", 5, 7), ("grape", 9, 7), c1="fffaea", c2="e8dcc0"),
    "mango_tart": picture("......GG...... ...OYYGGYYO... ..OYYYOOYYYOo. .OYYYOoOYYYOoO BOOOOoYYOOOoOB BYYYoOYYYoYYYB AYYYOOYYYOYYYA BAOOoOOOoOOOAB CBBAAAAAAAABBC .BCBBCBBCBBCB. ..CCBCCBCCBC..", cY="ffd23c", cO="ff9c20", co="c86410"),
    "kiwi_tart": picture(TART, ("kiwi", 1, 6), ("kiwi", 8, 6), ("kiwi", 5, 3), c1="fff0b0", c2="f0d078"),
    "grapefruit_tart": picture("....OOOOOO.... ..OOTTTTTTOO.. .OTRRTRRTRRTO. OTRRRTRRTRRRTO OTTRRRTTRRRTTO OTRTTTTTTTTRTO OTRRRTRRTRRRTO .OTRRTRRTRRTO. AOOTTTTTTTTOOB CBBOOOOOOOOBBC .BCBBCBBCBBCB. ..CCBCCBCCBC..", cR="ff6858", cO="ffa84c"),
    "tarte_tatin": picture("....CBBBBC.... ..CByyCByyBC.. .CByYYCByYYBC. .ByYYBDCByYYB. CByBDDyyDDByBC DCCDByYYBDCCCD DByCyYYYYCByBD CyYYDByyBDyYYC CByYBCDDCByYBC DCByCByYBCByCD .DCCByYYYBCCD. SSDDCBBBBCDDSS sSSSDDDDDDSSSs ..ssssssssss.."),
    "crostata": picture("....ABAABA.... ..ABRABRABRA.. .ARRABRABRRRA. .AAAAAAAAAAAB. ABRRABRABRRRAB ABRRABRABRRRAB AAAAAAAAAAAAAB ABrRABRABRRrAB .ArRABRABRrrB. .BAAAAAAAAABB. ..BArABrABBB.. ....CBCCBC...."),
    "linzer_torte": picture(".........CNC.. .......NRNNNC. .....NRRNRRNNC ...NRRNRRNRNNC .NRRNRRNRRNNCC NNNNNNNNNNNNCC rRrRRrRRrRrCCD RRrRRrRrRRrCCD nnnnnnnnnnnnDD .DDDDDDDDDDDD."),
    "pineapple_tart": picture(".....AyA...... ...AyYyYA..... ..AyYyYyYA.... ..BYyYyYyB.... ..CByYyYBC.... ....CBBC.A.... .AyA...AyYyA.. AyYyA.AyYyYyA. yYyYyABYyYyYB. YyYyYBCByYyBC. ByYyBC.CBBBC.. CBBBC......... .CCC.........."),
    # ---- 파이 ----
    "blueberry_pie": picture(PIE, ("blueberry", 1, 11), ("blueberry", 11, 11), ("blueberry", 6, 3), c1="4048b0"),
    "blackberry_pie": picture(SLICE, ("blackberry", 4, 5), ("blackberry", 8, 3), c1="fffaf0", c3="4c2460", c4="8e4a9c"),
    "peach_pie": picture(PIE, ("peach", 10, 10), c1="ff8c3c"),
    "walnut_pie": picture(TART, ("walnut", 1, 6), ("walnut", 8, 6), ("walnut", 5, 2), c1="6c3010", c2="54240a"),
    "cranberry_walnut_pie": picture(SLICE, ("walnut", 7, 2), ("berrybead", 4, 7), ("berrybead", 5, 5), c1="d02838", c3="a8142c", c4="f03c3c"),
    "lemon_meringue_pie": picture("......t...t... .....tWt.tWt.. ..t..WWWtWWWt. .tWt.WWWWWWWw. .WWWtWWWWWWWw. tWWWWWwWWWwWwB WWwWWwWWwWWwAB wwwwwwwwwwwAAB YYYYYYYYYYYABB YYYYYYYYYYYABC yyyyyyyyyyyBBC BBBBBBBBBBBBCC .CCCCCCCCCCCC."),
    "banana_cream_pie": picture(SLICE, ("banana", 7, 2), ("banana", 3, 5), c1="fffdf6", c3="fff0a8", c4="fff0a8"),
    "coconut_cream_pie": picture(SLICE, ("coconut", 6, 1), c1="fffdf6", c3="f4ead8", c4="fffdf6"),
    "mud_pie": picture(SLICE, ("cream", 6, 1), ("chip", 4, 7), c1="64381f", c3="3e2012", c4="7c4a2c", cA="4c2a18", cB="341a0e", cC="1e1210"),
    "chicken_pot_pie": picture("....BAAAAB.... ..BAAADAAAAB.. .BAAAADAAAAAB. BAADDAAADDAAAB BAAAAADAAAAABC .CBAAADAAABBC. SSSSSSSSSSSSSS sSUUSUUSUUSUUs .SSSSSSSSSSSs. .sSSSSSSSSSss. ..ssssssssss..", ("berrybead", 12, 6)),
    "spanakopita": picture("......A....... .....AAB...... ....AAAAB..... ....ABAAAB.... ...AAAABAAB... ..AABAAAAABB.. ..AAAAABAAAAB. .AABAAAAAABAAB AAAAAABAAAAAAB CBCBCBCBCBCBCC gGgWgGgGWgGgGg GgGgGgWgGgGgWg BABABABABABABC CCCCCCCCCCCCCC"),
    "mushroom_quiche": picture(TART, ("mushroom", 4, 4), ("chive", 3, 8), ("chive", 11, 6), c1="ffe070", c2="f0bc40"),
    "galette_des_rois": picture("....BBBBBB.... ..BBAABBAABB.. .BABBAABBAABB. BBAABBAABBAABB BABBAABBAABBAB BBAABBAABBAABC CBBBAABBAABBBC .CCBBBBBBBBCC. ..CCCCCCCCCC..", ("crown", 5, 2)),
    "apple_strudel": picture(".........BBB.. .......BWAABB. .....BWAAWAABB ...BWAAWAABAAB ..WAAWAABAABBC .BBBWAABAABBC. BAYYBBAAABBC.. BYnYYBAABBC... BYYRYBABBC.... BRYYYBBBC..... .BYnYBCC...... ..BBBBC.......", ("apple", 10, 9)),
    "mille_feuille": picture(".WWWWWWWWWWWWw .WKWWKWWKWWKWw .WWKWWKWWKWWKw CBCBCBCBCBCBCB BABABABABABABC yYYYYYYYYYYYYy yYYYYYYYYYYYYy CBCBCBCBCBCBCB BABABABABABABC yYYYYYYYYYYYYy yYYYYYYYYYYYYy CBCBCBCBCBCBCB DCDCDCDCDCDCDC"),
    "apple_crumble": picture("....BABBAB.... ..BABCBABBCB.. .BCBAByBABCAB. BABBCBABAByBAB BCByBABCBABBCB UUUUUUUUUUUUUU uUcUUUUUUUUUUu .uUUUUUUUUUUu. ..uuuuuuuuuu..", ("apple", 9, 3)),
    "cherry_clafoutis": picture("...BYYYYYYB... .BYYYYYYYYYYB. BYYYYYYYYYYYYB BYYYYYYYYYYYYB CBYYYYYYYYYYBC kkBBYYYYYYBBkk .kkkkkkkkkkkk. ..kkkkkkkkkk..", ("cherry", 1, 4), ("cherry", 10, 4), ("cherry", 5, 5)),
    # ---- 쿠키 ----
    "shortbread": picture("..AATTTA...... ..ATCTTA...... ..ATTTCB.AATTA ..ATCTTB.ATCTB ..ATTTCB.ATTCB AAATCTTB.ATCTB ATBTTTCB.ATTCB ACBTCTTB.ATCTB ATBTTTCB.ATTCB ACBTCTTB.ATCTB ATBBBBBB.ATTCB ACTB.....BBBBB BBBB.........."),
    "chocolate_chip_cookie": picture("....BBBBB..... ..BBAAAABKK... .BAAKKAAAKK... .BAAKKAAAAA... BAAAAAAAAABBB. BAKAAAKKAAAAAC BKKKAAKKAAKKAC BAKAAAAAAAKKAC BAAAAKKAAAAABC .BAAAKKAAKKBC. .CBAAAAAAKKBC. ..CCBBAABBCC.. ....CCCCCC...."),
    "oatmeal_cookie": picture("....CNCNN..... ..CNTTNCNNTN.. .NNNTNNxxNTTC. .CTNNCNxxNNNNC NTTNNNNNNCNNNC NNNxxNTTNNxxNC CNNxxNNTTNxxNC NNTNNCNNNNNTTC .NTTNNNxxNNTNC .CNNNTTxxNCNC. ..CCNNTNNNCC.. ....CCCCC....."),
    "gingerbread_man": picture(".....NNN...... ....NNNNN..... ....NkNkN..... ....NNNNN..... .N..NRRRN..N.. NNWNNNNNNNWNN. .NWNNNWNNNWN.. ....NNNNN..... ....NNGNN..... ....NNNNN..... ....NNNNNN.... ...WWN.NWW.... ...NNN..NNN... ...NN....NN...", cN="c07838"),
    "peanut_butter_cookie": picture("....BBBBBB.... ..BBAAAAAABB.. .BAACAACAACAB. BAACAACAACAAAC BCCCCCCCCCCCCC BAACAACAACAAAC BAACAACAACAAAC BCCCCCCCCCCCCC BAACAACAACAAAC .BACAACAACABC. ..CBAAAAAABC.. ....CCCCCC....", ("peanut", 10, 9)),
    "green_tea_cookie": picture("....MMMMMM.... ..MMMWWMMMMM.. .MMMMWWMMMMMm. MMWMMMMMMWWMMm MWWMMmMMMWWMMm MMMMMMMMMMMMMm MMMMWWMMmMMMMm MMMMWWMMMMWWMm MmMMMMMMMMWWmm .MMWWMMMMMMmm. ..mWWMMMmmmm.. ....mmmmmm....", ("tealeaf", 11, 1)),
    "lemon_cookie": picture("....YYYYYY.... ..YYWWYYWWYY.. .YYWWYYWWYYYB. YYWWYYWWYYWWYB YWWYYWWYYWWYYB WWYYWWYYWWYYWB WYYWWYYWWYYWWB YYWWYYWWYYWWYB YWWYYWWYYWWYBC .WYYWWYYWWYBC. ..BYWYYWWYBC.. ....CCCCCC....", ("lemon", 10, 9), cY="ffe070", cB="d8a030", cC="a8701c"),
    "snickerdoodle": picture("....AAAAAA.... ..AACAAAAAAA.. .AAACCAAACAAB. AACAAACACCAAAB AACCAAAAAACAAB AAACAACAAACCAB AAAAACCAAAAAAB ACAAAACCAACAAB ACCAAAAAAACCBC .AACAACAAAABC. ..BAACCAAABC.. ....CCCCCC....", ("cinnamon", 9, 9), cA="ffe0a0"),
    "cranberry_cookie": picture("....TTTTT..... ..TTTRRTTTTT.. .TTTTRrTTTTTt. TTRRTTTTTRRTTt TTRrTTTTTRrTTt TTTTTTRRTTTTTt TTTTTTRrTTTTTt TTRRTTTTTTRRTt TTRrTTTRRTRrtt .TTTTTTRrTTtt. ..tTTTTTTTtt.. ....tttttt...."),
    "mint_chocolate_cookie": picture("...JJJJJJJJ... .JJKJJKJJKJJJ. JJJJJJJJJJJJJK KKKKKKKKKKKKKK .1111111111111 11111111111112 .KKKKKKKKKKKK. JJJJJJJJJJJJJK JJKJJKJJKJJKJK KKKKKKKKKKKKKK ..KKKKKKKKKK..", ("mint", 5, 2), c1="8cf0cc", c2="50c49c"),
    "mocha_cookie": picture(".....HHHHH.... ...HHHHHHkHH.. ..HHTHHHkkHHJ. .HHTHHHkkHHHHJ .HHHHHkkHHHHHJ HHHHHHkHHHHHJJ HHHHHkkHHHHHJ. HHHHHkHHHHHJJ. HHHHkkHHHHJJ.. .HHkkHHHHJJ... ..HkHHJJJJ.... ....JJJJ......"),
    "jam_cookie": picture("...TTT..TTT... ..TTTTTTTTTT.. .TTTWTTTTWTTt. .TTRRRTTRRRTt. TTRPRRRRRRRRTt TTRRRRRRRRRRTt .TTRRRRRRRRTt. TTTTRRRRRRTTTt TTWTTRRRRTTWTt TTTTTTRRTTTTtt .TTTTTTTTTTtt. ..tTTTttTTtt.. ...ttt..ttt..."),
    "barazek": picture("....WAWAAW.... ..AWAAWAWAWA.. .WAWAWAAWAAWB. AAWAAGGgAWAWAB WAWAGGGGgAAWAB AWAAGGGGgWAAWB WAAWAGGgAAWAAB AWAAWAAWAWAWAC AAWAAWAAWAAWBC .WAAWAWAAWABC. ..BWBABWBBCC.. ....CCCCCC....", cW="fff4c8", cA="e0962c", cB="b86a1c"),
    "maamoul": picture("......TT...... ....TTttTT.... ...TtTTTTtT... ..TtTTttTTtT.. .TtTTtTTtTTtT. .TtTtTTTTtTtT. TtTTtTTTTtTTtt TtTTTTTTTTTTtt tTTnnnnnnnnTTt tTnDDDDDDDDnTt ttTTnnnnnnTTtt .tttttttttttt."),
    "walnut_cookie": picture("....BBBBBB.... ..BAADAAAABB.. .BAAADAAADAAB. BAAAAAAAADDAAC BADDAAAAAAAAAC BAAAAAAAAAADAC BAAAAAAAAAADAC BAADAAAAAADAAC BADDAAAAAAAABC .BAAAADDAAABC. ..CBAAAAABCC.. ....CCCCCC....", ("walnut", 4, 6), cA="ffe0a0"),
    "nankhatai": picture(".....AAAA..... ....ATTTAB.... ...ATGgTTAB... ...ATTgGTAB... ...BATTTABC... ..AABBBBBAAA.. .ATTAC.AATTAB. ATGgTAATGgTTAB ATTgGAATTgGTAB BATTTABATTTABC .CBBBC.CBBBBC. ..CCC...CCCC.."),
    "biscotti": picture("......AABB.... ....AATTTAB... ..AATTNTTAB... .ATTTTTTAB.AAB ATTNTTTAB.ATTB ATTTTNAB.ATNTB BAATTAB.ATTTTB .CBBBB.ATNTTAC ......ATTTTAB. ....AATTNTAC.. ...ATNTTTAB... ...ATTTTAB.... ...BAAABC..... ....CCCC......", cN="8a4c20"),
    "florentine": picture("..yBBTTBByBBB. .ByTTTBBTTTBB. .BBTTBBTTBByB. ByBBBTTBBBTTBB BBTTBTTTByTTTB BTTTByTTBBBTBB BBTBByBBTTByBC CCCCCCCCCCCCCC TTTTTTTTTTTTTt TTTTTTTTTTTTTt KKKKKKKKKKKKKK", cB="d07818", cT="fff0c4", ct="d2b07a"),
    "alfajores": picture("...TTTTTTTT... .TTTTTTTTTTTt. TTTTTTTTTTTTTt tttttttttttttt W1W111W111W11W 11111W111W1111 W11W1111W111W1 TTTTTTTTTTTTTt TTTTTTTTTTTTTt .tttttttttttt. ...tttttttt...", c1="b05c1c"),
    "langue_de_chat": picture("....CC........ ...CTTC..CC... ..CTTTC.CTTC.. ..CTTTC.CTTTC. ..CTTTC.CTTTC. ..CTWTC.CTWTC. ..CTWTC.CTWTC. ..CTWTC.CTWTC. ..CTTTC.CTTTC. ..CTTTC.CTTTC. ..CTTTC.CTTTC. ..CTTTC.CTTTC. ...CTC..CTTC.. ....C....CC...", cC="b86c24", cT="ffe29c"),
    # ---- 머랭 과자 ----
    "meringue_cookie": picture("......W....... .....WW....... .....WWw...... ....WWWWw..... ....wwwww..... ...WWWWWWw.... ...wWWWWWw..W. .W..wwwww..WW. .WW.......WWww WWWw.....WWWWw wwww.....wwwww WWWWw...WWWWWW wwwww...wwwwww"),
    "coconut_macaroon": picture("......TW...... ....WTWTWT.... ...TWTBWTWT... ..WTBWTWTBWT.. .TWTWTWBTWTWT. .WTWBTWTWTWTB. TWBTWTWTBWTWTW WTWTWBTWTWTBWT TBWTWTWTWBTWTB KKTWBKKTWTKKKK KKKKKKKKKKKKKJ .KKKKKKKKKKKJ."),
    "macaron": picture(MACARON, c1="fff0cc", c2="e8cc94", c3="fff8e4", c4="fffdf6", c5="fffdf6"),
    "raspberry_macaron": picture(MACARON, ("raspberry", 6, 2), c1="ff84ac", c2="d84878", c3="ffb4cc", c4="a8142c", c5="a8142c"),
    "chocolate_macaron": picture(MACARON, ("chip", 5, 5), ("chip", 9, 5), ("chip", 7, 4), c1="8c5636", c2="5e3420", c3="a8704c", c4="2c1610", c5="2c1610"),
    "pistachio_macaron": picture(MACARON, ("pistachio", 6, 2), c1="bce070", c2="86b03c", c3="d8f0a0", c4="fff4d0", c5="fff4d0"),
    "green_tea_macaron": picture(MACARON, ("tealeaf", 7, 1), c1="7c9c40", c2="4c6c24", c3="a0bc60", c4="e8eec0", c5="e8eec0"),
    "dacquoise": picture("....WAWWAW.... ..WWAWWBWWAWW. .AWWWAWWWAWWWB BBAWWBWAWWBWBB .CBBBBBBBBBBC. WWWWWWWWWWWWWW NwNNwNNwNNwNNw WWWWWWWWWWWWWw .BBBBBBBBBBBB. BBABBABBABBABC .CCBCCBCCBCCC. ...CCCCCCCC..."),
    "souffle": picture("...BBAAABB.... ..BAAYYAAAB... .BAWYYWYAAAB.. .BAYYYYYYAABC. .CAYWYYYWAABC. ..BAYYYYAABC.. ..BYYYYYYABC.. .SSSSSSSSSSSS. .SsSsSsSsSsSs. .SsSsSsSsSsSs. .SsSsSsSsSsSs. .SsSsSsSsSsSs. ..ssssssssss.."),
    "pavlova": picture("...WWWWWWWW... .WWwWWWwWWWWw. WWWWWWWWWWWWWw TWTWWTWWTWWTWt TWTWTTWTWWTWTt .TWTWTWTTWTWt. ..tttttttttt..", ("strawberry", 1, 5), ("kiwi", 9, 5), ("strawberry", 5, 3), ("blueberry", 6, 7)),
    "baked_alaska": picture("......T....... ...T.TWT.T.... ..TWTWWWTWT... .TWWWWWWWWWT.. .WWTWWTWWPPWW. TWWWWWWPPPPPWT WWWTWWPPPPPPWW WTWWWWPPPPPPPW WWWWTWYYYYYYYW WTWWWWYYYYYYYW WWWTWWJJJJJJJW BBBBBBBBBBBBBB .CCCCCCCCCCCC.", cT="c8803c"),
    "mont_blanc": picture("....nNNNNn.... ...NnnnnnnN... ..nNNNNNNNNn.. ..NnnnnnnnnN.. .nNNNNNNNNNNn. .NnnnnnnnnnnN. .WWWWWWWWWWWw. AAAAAAAAAAAAAB BCBBCBBCBBCBBC .CCCCCCCCCCCC.", ("chestnut", 5, 1), cN="d8a470", cn="9c6434"),
    # ---- 케이크 ----
    "angel_cake": picture("....WWWWWW.... ..WWWWWWWWWW.. .WWWnnnnnnWWW. WWWnkkkkkknWWw WWWWnnnnnnWWWw WWWWWWWWWWWWWw NWWNWWNWWNWWNw NWWNWWNWWNWWNw NWWNWWNWWNWWNv NwwNwwNwwNwwNv .NwwNwwNwwNwv. ...vvvvvvvv...", ("strawberry", 1, 0), ("strawberry", 10, 1), cN="f0c88c"),
    "chiffon_cake": picture("....BBBBBB.... ..BBBBBBBBBB.. .BBBBCCCCBBBB. BBBBCkkkkCBBBC BBBBBCCCCBBBBC BBBBBBTTBBBBBC AABAATTTTAABAC AABATTYTTTABAC AABATYTTTYABAC AABATTTYTTABAC .ABATTYTTTABC. ..CCTTTTTTCC.."),
    "castella": picture("...DDDDDDDDDDD ..DCCCCCCCCCDD .DCCCCCCCCCDYD DDDDDDDDDDDYYY YYYYYYYYYYYYYy YYYYYYYYYYYYYy YYYYYYYYYYYYYy YYYYYYYYYYYYYy YYYYYYYYYYYYy. YYYYYYYYYYYy.. DDDDDDDDDDD... WWWWWWWWWWWWW.", cY="ffd850", cy="e8a830"),
    "roll_cake": picture("....BBBBBB.... ..BBYYYYYYBB.. .BYYWWWWWWYYB. .BYWWYYYYWWYB. BYYWYYYYYYWYYB BYWWYYWWYYWWYB BYWWYWWYYYWWYB BYWWYYWWWWWYYB BYYWWYYYYYYYYB .BYYWWWYYYYYB. .CBYYYWWWWWBC. ..CCBBYYYBCC.. ....CCCCCC....", cY="ffdc7c"),
    "chocolate_cake": picture(CAKESLICE, ("cherry", 8, 0), c1="7c4a2c", c2="4c2816", c3="3e2012", c4="64381f", c5="b07c54"),
    "black_forest_cake": picture(CAKESLICE, ("cherry", 9, 0), ("chip", 4, 5), ("chip", 7, 6), c1="fffdf6", c2="e0d4c4", c3="fffdf6", c4="4c2816", c5="d02838"),
    "sachertorte": picture("...JJJJJJJJ... .JJHHJJJJJJJJ. JJHJJJyYyJJJJK JJJJJyYYYyJJJK JJJJJJyYyJJJJK KJJJJJJJJJJJKK KKKJJJJJJJKKKK KKKKKKKKKKKKKK OOOOOOOOOOOOOO KJJKJJKJJKJJKK KJJKJJKJJKJJKK .KKKKKKKKKKKK."),
    "opera_cake": picture("KKKKKKKKKKKKKK KKYKKKKKKKKKKK KYYYKKKHHHKKKK KKKKKKKKKKKKKK TTTTTTTTTTTTTt HHHHHHHHHHHHHJ TTTTTTTTTTTTTt KKKKKKKKKKKKKK TTTTTTTTTTTTTt HHHHHHHHHHHHHJ TTTTTTTTTTTTTt KKKKKKKKKKKKKK"),
    "tiramisu": picture(".JHJJHJHJJHJJ. JHJJKJJHJJKJHJ JJKJHJJJHJJJJK WWWWWWWWWWWWWw WWWWWWWWWWWWWw NTNNTNNTNNTNNn nNNNnNNNnNNNnn WWWWWWWWWWWWWw WWWWWWWWWWWWWw NTNNTNNTNNTNNn nNNNnNNNnNNNnn WWWWWWWWWWWWWw"),
    "fondant_au_chocolat": picture("....HHHHHH.... ...HHWWWHHHJ.. ...HHHHHHHJJ.. ..HHHJkkkkJJJ. ..HHkkooookJJ. ..HHkoOOOokJ.. ..JJkoOYOokJJ. SSJJkoOYOokJJS SSSkooOYOookSS sSSkoOOYOOokSs .ssSooOOOooSs. ...ssssssss...", co="8c3c10", cO="d06820", cY="ffb050"),
    "lemon_pound_cake": picture("....WWWWWWWWW. ..WWWWWWWWWWWw .WWWWWWWWWWWww WWWWWWWWWWWwwB WwWWWwWWwWWBBB YYwWWYWWYwYBBC YYYwYYwYYYYBC. YYYYYYYYYYYC.. YYyYYYYyYYYC.. BBBBBBBBBBBC..", ("lemon", 2, 3), ("lemon", 8, 3)),
    "pineapple_upside_down_cake": picture("....OOOOOO.... ..OOOOOOOOOO.. .OOOOOOOOOOOO. OOOOOOOOOOOOOo OOOOOOOOOOOOOo OOOOOOOOOOOOoo .oOOOOOOOOOoo. AoooOOOOOoooAB AAAoooooooAAAB BAAAAAAAAAAABB .CBBBBBBBBBBC.", ("pinering", 5, 3), ("berrybead", 2, 6), ("berrybead", 12, 6), cO="d07820", co="a85410"),
    "basque_cheesecake": picture("T..DKKKKKKD..T TTDKKDKKKKKDTT tTKKDDDDKKKKTt TtDKKKKKKKKDtT TTTDDKKKKDDTTT tTTYDDDDDDYTTt TtTYYYYYYYYTtT TTtYYYYYYYYtTT tTtYYYYYYYYtTt TtTYYYYYYYYTtT .TtYYYYYYYYtT. ..tttttttttt..", cY="ffeaa0"),
    "sweet_potato_cake": picture(CAKESLICE, ("sweetpotato", 5, 1), c1="ffd860", c2="d89c2c", c3="ffc840", c4="ffeeb0", c5="ffa830"),
    "financier": picture("...AAAAAAAA... ..AYYYYYYYAB.. .AYYYYYYYABBB. .BBBBBBBBBBBC. .BBBBBBBBBBCC. AAAAAA.AAAAAA. YYYYYABYYYYYAB YYYYABBYYYYABB BBBBBBBBBBBBBB BBBBBCBBBBBBCC CCCCCCCCCCCCC.", cA="ffe8a4", cY="f8c860", cB="d48c30", cC="9c5c1c"),
    "madeleine": picture("....CBBBBC.... ..CBAABAABBC.. .CAABAABAABAC. CABAABAABAABAC CABAABAABAABAC CABAABAABAABAC .CABABAABABAC. .CABABAABABAC. ..CABABBABAC.. ...CABBBBAC... ....CABBAC.... ...CBBBBBBC... ....CCCCCC....", cA="ffdc8c", cB="cc8430", cC="9c5c20"),
    "cupcake": picture(".....PPWP..... ....PPPPPp.... ....pppppp.... ...PWPPPPPp... ...PPPPPPPp... ..pppppppppp.. .PPWPPPPPPPPp. .PPPPPPPPPPpp. ..pppppppppp.. ..UcUUcUUcUu.. ..UcUUcUUcUu.. ...UcUcUcUu... ...uuuuuuuu...", ("berrybead", 7, 0), ("berrybead", 8, 0)),
    "chocolate_muffin": picture(MUFFIN, ("chip", 4, 6), ("chip", 8, 5), ("chip", 11, 7), ("chip", 6, 8), c1="8c5636", c2="64381f", c3="e4d0a8", c4="b89868", cK="1e1210", cJ="3e2012"),
    "cranberry_orange_muffin": picture(MUFFIN, ("orange", 7, 3), ("berrybead", 3, 7), ("berrybead", 5, 5), ("berrybead", 12, 8), c1="ffc868", c2="d8903c", c3="fffdf6", c4="d8c8b0"),
    # ---- 슈, 빵, 도넛 ----
    "cream_puff": picture("....WWBWWB.... ..WWAAWAAWBB.. .WAAWAAAWAABB. .AAAAAAAAAABC. BAACAAAACAABBC .CBBBCBBBBBCC. WWWWwWWWWwWWWw WYYWWYYWWYYWWw .wWWWwWWWWwww. BAAAAAAAAAABBC .CBBBBBBBBBCC. ...CCCCCCCC..."),
    "eclair": picture("..........JJJ. ........JJHJJJ ......JJHHJJJK ....JJHHJJJJKW ..JJHHJJJJKWWB .JHHJJJJKKWWBB JJHJJJKKWWBBC. JJJJKKWWBBBC.. KJKKWWBBBC.... BWWWBBBC...... .BBBBC........ ..CC.........."),
    "paris_brest": picture("....BTBBTB.... ..BAAWTAAWBB.. .BTAAABBAATAB. BAAABB..BBAAAC BAWAB....BAWAC WBTAABBBBAATBW WWBAATAAWAABWW .WWWBBBBBBWWW. CBWWwWWwWWwWBC CBBBWWWWWWBBBC .CCBBBBBBBBCC. ...CCCCCCCC..."),
    "scone": picture("......WW...... .....WWWWw.... ....WWWWWWw... ...RRRWWWRRr.. ..RRPRRRRRRRr. .BAARRAAARRAB. BAAAAAAAAAAABC BAAAAAAAAAAABC CDDADDDADDADDC BAAAAAAAAAAABC BAAABAAABAAABC .CBBBBBBBBBBC. ..CCCCCCCCCC..", cA="ffe0a0"),
    "bread_pudding": picture("...AA..BAA.... ..AAAABAAAB... .BAABDCAABCAA. BBACAAABxCAAAB ABCBAxACBBABBC YAYYCBBAYYCCYY SSSSSSSSSSSSSS sSSSSSSSSSSSSs sSSsSSsSSsSSss .sSSsSSsSSsss. ..ssssssssss.."),
    "waffle": picture(".BBBBBBBBBBBB. BAAAAAAAAAAAAB BACCACCACCACAB BADCADCADCADAB BAAAAAAAAAAAAB BACCACCACCACAB BADCADCADCADAB BAAAAAAAAAAAAB BACCACCACCACAB BADCADCADCADAB BAAAAAAAAAAAAC .CCCCCCCCCCCC.", ("butter", 6, 4), cC="d08830"),
    "crepe": picture(".....WWWWWW... ..WWWWWWWWWWWw .WWWWWWWWWWWww TTTTTTTTTTTTTt TBTTJTTTTBTJTt .TTTJTTBTTJTt. .TTTTJTTTJTTt. ..TBTJTTTJTt.. ..TTTTJTJTTt.. ...TTTJTJTt... ....TTBTTt.... .....TTTt..... ......Tt......", ("strawberry", 3, 0), ("blueberry", 10, 1), cT="fbdc94", ct="cc9848"),
    "doughnut": picture("....WAWWAW.... ..WAWWAWWAWW.. .WWAWWBBWAWWA. AWWAWB..BWWAWB WAWWB....BWWAB WWAWWB..BAWWWB AWWWAWWWWWAWAB BWAWWWAWWAWWBC BBWWAWWWAWWBBC .CBBBBBBBBBBC. ...CCCCCCCC..."),
    "chocolate_doughnut": picture("....JJJPJJ.... ..JJYJJJJJGJ.. .JJJJJKKJPJJJ. JPJJJK..KJJJYJ JJJGK....KJJJJ JJJJJK..KJUJJK JYJJPJJJJJJPJK KJJJJJYJJGJJKK BKKJJKJJJKJKKB CBBKKBBKKBBBBC ..CCBBBBBBCC.."),
    "berliner": picture("....WWWWWW.... ..WWWAWWWWWB.. .WAWWWWAWWWAB. .WWWAWWWWAWBB. WAWWWWAWWWWABC BBAWAWWWAWBBBC TTTTTTRRTTTTTT BBBBBRPRRBBBBC .CBBBRRRRBBCC. ..CCBBRRBCCC.. ...CCCRrCC....", cW="fffdf6"),
    "yakgwa": picture("....BB..BB.... ..BBAAB.AABB.. ..BAAACCAAAB.. .BAAACBBCAAAC. BAAACBAABCAAAC BAACBATTABCAAC .CCBATNNTABCC. .CCBATNNTABCC. BAACBATTABCAAC BAAACBAABCAAAC .CAAACBBCAAAC. ..CAAACCAAAC.. ..CCAAC.AACC.. ....CC..CC....", cA="d0782c", cB="a85418", cC="6c2c0c"),
    "pretzel": picture("..CCCC..CCCC.. .CBWBBCCBBWBC. CBBCCBBBBCCBBC CWC..CBWC..CBC CBC..CBBC..CWC CBBC.CBBC.CBBC .CBWCBCCBCBBC. ..CBBBCCBBWC.. ...CWBBBBBC... ..CBBCWBCBBC.. .CBBCCCCCCBWC. .CWBBBBWBBBBC. ..CCCCCCCCCC..", cB="c87830", cC="8a4a1a"),
    "bagel": picture("....BBWBBB.... ..BWBBBBBWBB.. .BBBBWCCBBBBB. BWBBBC..CBBWBC BBBWB....BBBBC BBBBBC..CBWBBC CBWBBBWBBBBBCC WWWWWWWWWWWWWw .WWWWWWWWWWww. CBBBBBBBBBBBCC .CCBBBBBBBCCC. ...CCCCCCCC...", cW="fff6dc", cB="d08c3c", cC="945420"),
    "brioche": picture(".....BAAB..... ....BAWAAB.... ....BAAAAC.... ..BBCBBBBCBB.. .BAAACCCCAAAB. BAWAAAAAAAAABC BAAAAAAAAAAABC CBAAAAAAAAABBC .CBCBCBCBCBCC. .CABCABCABCAC. ..CBACBACBAC.. ...CBCBCBCC...", cA="e8a444", cB="c4742a", cC="7c3c14"),
    "pain_au_chocolat": picture("...ABBBAABBBA. ..AABBBAABBBAA .AAABBBAABBBAA AAABBBAABBBAAB AABBBAABBBAABC ABBBAABBBAABBC BBBAABBBAABBBC BBAABBBAABBBCC KKKBBBBBBBBKKK KHKKBBBBBBKKHK KKKKCCCCCCKKKK", cA="ffd488", cB="d08430", cC="8a4a18"),
    "panettone": picture("....CCCCCC.... ..CCBBBBBBCC.. .CBBOBBBxBBBC. .BBBBBxBBBOBC. CBxBBOBBBBBBBC CBBBBBBBOBBxBC .CBBOBBBBBBCC. .RYRRYRRYRRYr. .RYRRYRRYRRYr. .RYRRYRRYRRYr. .RYRRYRRYRRYr. .RYRRYRRYRRYr. ..rrrrrrrrrr.."),
    "stollen": picture(".......WWWWW.. ....WWWWWWWWW. ..WWWWwWWWWWWw .WWWwWWWWwWWww .WwWWWWwWWwwBC WWWWWwWWwwBBC. BAABBwwwBBBC.. ARATAABBBBC... TAAGARABBC.... AGATTATBC..... ARATGAABC..... .BAAAABC...... ..CCCCC......."),
    "walnut_bread": picture("..CCCC..CCCC.. .CTTTTCCTTTTC. CTTTTTTTTTTTTC CTTTTTTTTTTTTC CTTTTTTTTTTTTC CTTTTTTTTTTTTC .CTTTTTTTTTTC. .CTTTTTTTTTTC. .CTTTTTTTTTTC. .CTTTTTTTTTTC. .CTTTTTTTTTTC. .CTTTTTTTTTTC. .CCCCCCCCCCCC.", ("walnut", 3, 4), ("walnut", 6, 9), cT="ffe8bc"),
    "melon_bread": picture("....LLlLLL.... ..LlLLlLLlLL.. .LLlLLLlLLlLl. LlLLlLlLLlLLLl LLllLLLllLLlLl lLLLllLLLllLLl LlLLlLLlLLLlLl LLllLLLLllLLll lLLLlLLlLLlLll .BBllBBllBBBC. ..CBBBBBBBCC..", cL="f0ee9c", cl="b4b84c"),
    "red_bean_bread": picture("....CCCCCC.... ..CCBBkBBBCC.. .CBBkBBkBBBBC. CBBBBBBBkBBBBC CBBBBBBBBBBBBC TTTTTTTTTTTTTt TTxxxxxxxxxxTt TxrxxrxxxrxxxT TxxxrxxrxxxrxT TTxxxxxxxxxxTt .TTTTTTTTTTTt. ..CCCCCCCCCC..", cx="5c1420", cr="902c3c"),
    "cream_bread": picture("..BB.BB.BB.... .BAABAABAAB... .BAABAABAABBB. BAAABAABAABAAB BAAAAAAAAAAAAB BAWAAAAAAAAABC BAAAAAAAAAAABC CBAAAAAAAAABBC .CBBBBBBBBBBC. YYYYYYYYYYYYYy .YYWYYYYWYYyy. .CBBBBBBBBBC.. ..CCCCCCCCC...", cA="e8a848", cB="c07430", cC="844618"),
    "soboro_bread": picture("....TA.TAT.... ..TAATTAATAT.. .TTABATTABATA. TAATTATABTTAAB ATBATTAATATBAT TATTABTTAATTAB ATAATTATBATATB BTABATTAATAABC .CBBCBBBCBBBC. ..CCCCCCCCCC..", cT="ffe49c", cA="e8ac50", cB="b06c28"),
    "walnut_cakes": picture(".....BBBB..... ...BBAABABB... ...BABACABAC.. ...BAABCBABC.. ...CBABCABAC.. ....CBBCBCC... ..BBBBC.BBBB.. .BAABABBAABAB. BABACABBABACAB BAABCBABAABCBC BABACABBABACAC .CBABCCCBABCC. ..CCCC...CCC..", cA="ffcc78", cB="c47c30", cC="743c10"),
    "pineapple_cake": picture("...AAAAAAAAAA. ..ATTTTTTTTAB. .ATTTTTTTTABB. AAAAAAAAAAABB. AAAyYyYyYAABB. AAyYYyYYyYABB. AAYyYYyYYyABC. AAyYyYYyYyABC. AAAYyYyYyAAC.. BBBBBBBBBBBC.. .CCCCCCCCCC...", cA="f0c470", cB="c89040"),
    "bibingka": picture("....CBBBBC.... ..CBYYDYYYBC.. .BYYWWYYDYYYB. BYDYWWWYYWWYYB BYYYYYYYDWWWYB CBYDYYWWYYYYBC gCBYYYWWYYYBCg GgCCBBBBBBCCgG gGGgGGgGGgGGGg .ggGGgGGgGGgg. ...gggggggg..."),
    "basbousa": picture(".......BB..... .....BBAABB... ...BBAATTAABB. .BBAAATNNTAABB BAAAAATNNTAAAB CCBAAAATTAABBC CCCBBAAAABBCCC ByyCCBBBBCCyyC ByyyyCCCCyyyyC .CByyyyyyyyBC. ...CByyyyBC... .....CBBC.....", cA="f4b440", cB="d08824", cC="9c5c18"),
    "kunafa": picture("...OoOOoOOo... ..OOoOoOOoOOo. .OoOOoOOoOoOoO OOoOoOOoOOoOoo OoOOoOoOOoOoOo oOoOOoOOoOoOoo WWWWWWWWWWWWWW WWWwWWWWwWWWWw OoOWOoOoWWoOoo oOoWoOoOoWoOoo .oooWooooWooo. ....w....w....", ("pistachios", 4, 4)),
    "malva_pudding": picture("..CBBBBBBBBC.. .CBBYYYYYBBBC. CBBYYYYYYYBBBD CBYYYYYYYYYBBD CYYCYYYCYYCYCD CYCCCYCCYYCCCD CYCCCYCCCYCCCD CCCCCYCCCCCCCD SSDDDYDDDDDDSS SSSYYYYYDDSSSS sSYYYYYYYYYSSs .ssssssssssss.", cB="d07c30", cC="a04c18", cD="6c2c0c", cY="ffe890"),
    "eton_mess": picture("......WW...... ...RRWWWWT.... ..RRRrWWTTWR.. .SRRrWWWWWRRS. .SWWWTTWRRWWS. .SWRRWTWRRrWS. .SWRRrWWWrWWS. ..SWWWWTTWWS.. ...SRRWWWRS... ....SRRRRS.... ......SS...... ......SS...... ....SSSSSS....", ("strawberry", 3, 0)),
    # ---- 먼저 있던 제과 ----
    "seafood_pizza": picture("....BBBBBB.... ..BBYYYYYYBB.. .BYYYYYYYYYYB. .BYYYYYYYYYYB. BYYYYYYYYYYYYB BYYYYYYYYYYYYB BYYYYYYYYYYYYB BYYYYYYYYYYYYB .BYYYYYYYYYYC. .CBYYYYYYYYBC. ..CCBBBBBBCC.. ....CCCCCC....", ("prawn", 2, 5), ("mussel", 8, 8), ("chive", 10, 5), ("chive", 5, 12), cY="ffdc58"),
    "flaxseed_bread": picture("..........BBB. ........BBAAAB .......BAAWABB .....BBAWBAABC ....BAAABAAWBC ...BAWABAAABC. ..BAABAAWABBC. .BAAWBAAABBC.. BAAABAWABBC... BAWBAAABBC.... BAAAWABBC..... CBAAABCC...... .CBBCC........ ..CC..........", cA="a8683c", cB="80461f", cC="54280e", cW="fff0cc"),
    "croissant": picture("....BBAABB.... ..BBAACAAABB.. .BAACBAACAAAB. .BACBAAACBAAB. BBCAAAAACBACBB BCAAABBACAABCB CBAABCCBAAABCC BAACC..CCAABAB BABC....CCAAAB BABC.....CBAAC CBC.......BAAC .C........CBC. ...........C..", cA="ffcc74", cB="dc8c34", cC="904c14"),
    "focaccia": picture("...AAAAAAAAAA. ..ACAAACAAACAB .AAAgAAAAgAABB .ACAGACAAGACBB AAAAAAARRAAABB ACARRAARRACBBC AAARRgAAAAABBC BBBBBBBBBBBBC. BBBBBBBBBBBC.. CCCCCCCCCCC..."),
    "stone_fruit_tart": picture(TART, ("apricot", 2, 6), ("plum", 9, 6), ("plum", 4, 4), ("apricot", 7, 3), c1="fff0b0", c2="f0d078"),
    "lemon_tart": picture(TART, ("lemon", 1, 6), ("lemon", 10, 6), ("lemon", 5, 4), c1="ffee70", c2="f4d040"),
    "egg_tart": picture("...CBAAAABC... ..BAYYYYYYAB.. .BAYYYYYYYYAB. BAYYWYYYYYYYAB BAYYYYYDDYYYAB BAYYYYDDDYYYAB CBAYYYYYYYYABC BCBAAAAAAAABCB CBCBCBCBCBCBCB .CBCBCBCBCBCB. ..CCCCCCCCCC..", cY="ffd23c", cD="a85c1c"),
    "creme_brulee": picture("....SSSSSS.... ..SSCCCCCCSS.. .SCOOCCDDCCCS. SCOOCDDCCCOCCS SCCCDDCOOCDDCS sSCDCCOOCDDCSs SsSSCCCCCCSSsS SsSsSSSSSSsSsS .sSsSsSsSsSss. ..sSsSsSsSss.. ....ssssss....", cC="d8801c", cD="7c3808", cO="ffbc48"),
    "peach_cobbler": picture("....BAABAA.... ..BAABOOBAAB.. .OBAAOPOOBAAO. OOOBBOOOOOBBOO OPOOOBAABOOPOO oOOOBAAAABOOOo SSSSSSSSSSSSSS sRSSRSSRSSRSSs .SSSSSSSSSSSs. ..ssssssssss..", ("peach", 10, 2)),
    "blueberry_muffin": picture(MUFFIN, ("blueberry", 3, 5), ("blueberry", 8, 3), ("blueberry", 11, 6), c1="ffd890", c2="d89c48", c3="fffdf6", c4="b8c6ff"),
    "date_cake": picture("....WW........ ...CCWWCCCC... .CCCOWWOCCCCC. CCOOOOOOOOCCCB COOOoOOOOOOCCB CCOOCCCOOCOCBB BCOCCCCCOCOBBB BBOBBBBBOBBBBD BBBBBBBBOBBBBD DBBBBBBBBBBBDD SSDDDDDDDDDDSS .ssssssssssss.", cC="8c4c24", cB="6c3414", cD="441c08", cO="f0982c", co="c86c14"),
    "carrot_cake": picture(CAKESLICE, ("carrot", 7, 0), c1="fffdf6", c2="e0d0bc", c3="fffdf6", c4="d8843c", c5="fffdf6"),
    "strawberry_cake": picture(CAKESLICE, ("strawberry", 8, 0), ("berrybead", 3, 10), ("berrybead", 7, 10), ("berrybead", 11, 10), c1="fffdf6", c2="ecd8d0", c3="fffdf6", c4="ffd880", c5="fffdf6"),
    "lavender_cookie": picture("....TTTTTT.... ..TTTTTTTTTT.. .TTTTTTVTTTTt. TTVTTTVVVTTTTt TTTTTTVVVTTTTt TTTTTVVVVVTVTt TTTTTTVVVTTTTt TVTTTVVVVVTTTt TTTTTTTgTTTTtt .TTTTTggTTVtt. ..tTTTTgTTtt.. ....tttttt....", cV="9468d8"),
    "baklava": picture("......GG...... ....AAGGAA.... ..AAAGGGGAAA.. .AAAAAGGAAAAA. AAAAAAAAAAAAAA CAAAAAAAAAAAAC NCCAAAAAAAACCN gNCCCAAAACCCNg CgNNCCCCCCNNgC .CCggNCCNggCC. ...CCNggNCC... .....CCCC.....", cA="ffc858", cC="a85c18", cN="f0d090"),
    "naan": picture(".......AAAAA.. .....AATTTTTA. ...AATTTCTTTTA ..ATTCTTTTgTTA .ATTCCTTTTTCTA .ATTTTTgTTCCTA ATTgTTTTTTTTTB ATTTTCCTTTTTB. ATTTTCCTTgTTB. ATCTTTTTTTTB.. ATTTTgTTCTB... .BTTTTTTBB.... ..BBBBBB......", cC="a86430"),
    "mooncake": picture("...BABBABBAB.. .BAAAAAAAAAAB. BAACCCCCCCCAAB AACAAACCAAACAA BACACAAAACACAB BACAACACCAACAB AACACAAAACACAA BACAAACCAAACAB BAACCCCCCCCAAC CBAAAAAAAAAABC BCBCBCBCBCBCBC .CBCBCBCBCBCB. ..CCCCCCCCCC..", cA="e89c44", cB="b8681f", cC="7c3c0c"),
    "hotteok": picture("....BBAABB.... ..BAACCAAABB.. .BACCCAAACCAB. BAACCAAAACCAAB BAAAAAACCAAAAC BACCAAACCAACAC BAAAAAAAAAAAAC .BBAAAAAABBBC. .CJJJBBBJJJJC. ..JNJJJJJNJJ.. ...JJOJJJJ.... .....O........", cJ="5c2408", cO="b05414", cA="ffd084"),
    "dorayaki": picture("....BBBBBB.... ..BBNNNNNNBB.. .BNNWNNNNNNNB. BNNNNNNNNNNNNC BNNNNNNNNNNNNC TBBBBBBBBBBBBT xTxxxxxxxxxxTx xrxxrxxxrxxrxx TxxxxxxxxxxxxT BTTTTTTTTTTTTC BNNNNNNNNNNNNC .BBNNNNNNNNBC. ..CCCCCCCCCC..", cN="b8642c", cB="8c4418", cC="5c2808", cT="ffdc98", cx="4c1018", cr="8c2838"),
    "scallion_flatbread": picture("....BBBBBB.... ..BBAAAGAABB.. .BAGABBBBAAGB. BAAABGAAABAAAB BAGBAABBBABGAC BAABGBAAABAAAC BGABABGBABAGAC BAABAABBBGAAAC BAGABAAAABAAGC .BAAABBGBAAAC. ..BBGAAAAABC.. ....CCCCCC....", cG="4c9c2c", cA="ffe4a0"),
    "coconut_pancake": picture("...TTTTTTTT... .TTWWWWWWWWTT. TWWWWWWWWWWWWT BTWWWWWWWWWWTB BBTTTTTTTTTTBB .BBBBBBBBBBBB. TTTTTTTTTTTTTT BTTTTTTTTTTTTB .BBBBBBBBBBBB. ..CCCCCCCCCC..", ("coconut", 5, 1), cT="fff0c8"),
    "dosa": picture("...........BB. .........BBAAB .......BBAACAB .....BBAACAABB ...BBAACAAABB. .BBAACAAABBC.. BAAACAAABBC... BDAAAABBC..... BDDABBC....... CBBBC.WWW.RRR. .CCC.SWWWSRRRS .....sSSSsSSSs", cA="ffc864", cB="cc7c28", cD="6c3008", cC="e0983c"),
    "aloo_paratha": picture("....BBBBBB.... ..BBAAAAAABB.. .BAACCAAAAAAB. BAAACCAAACCAAB BAAAAAAAACCAAC BACCAAAAAAAAAC BACCAAACCAAACC BAAAAAACCAACAC BAAACAAAAAAAAC .BAACCAAACCAC. ..BBAAAAACBC.. ....CCCCCC....", ("butter", 6, 6), cA="f0cc84", cC="8c5020"),
    "arepa": picture("...AAAAAAAA... .AAACCAACCAAA. AACCAAAAAACCAB AAAAACCAACAAAB BAAAAAAAAAAABB KBBBBBBBBBBBBK YYKKYYYYKKKYYY YYYYYYKYYYYYYY RRYYGGRRYYGGRR BAAAAAAAAAAAAB .BAAAAAAAAAAB. ..BBBBBBBBBB..", cA="ffeaa8", cB="d8a850", cC="a86c2c"),
    "cheese_bread": picture("......AAA..... ....AAWAAAB... ....AAAAACB... ....AACAAAB... ....BAAAABB... ..AAABBBBAAA.. .AWAAABAWAAAB. AAACAABAAACAAB AAAAABBAAAAAAB BACAABBACAAABB .BBYYYYYYYBBB. ....YY.YY..... ....Y...Y.....", cA="ffd868", cB="d89828", cC="c07c1c", cY="fff0a0"),
    "banh_xeo": picture("....YYYYYY.... ..YYYYCYYYYY.. .YYCYYYYYYCYY. YYYYYYYCYYYYYy YCYYYCYYYYYCYy yyyyyyyyyyyyyy WGWPWGWWPPWGWW SGWWPPGWPWWGWS sSSSSSSSSSSSSs ..ssssssssss..", ("prawn", 10, 8), cY="ffd038", cy="d8901c", cC="c87c18", cP="ff9470"),
    "lokma": picture("......BBB..... .....BAWAB.... .....BAAABC... ...BBBAABBBB.. ..BAWABBAWABC. ..BAAABBAAABC. .BBAABBBBAABBB BAWABCBAWABAWB BAAABCBAAABAAC .BBBCC.BBBCBC. YYSYYYSSYYYYYS sSSSYYSSSYYSSs ..ssssssssss..", cA="e8983c", cB="b05c18", cC="703408", cY="ffbc30"),
    "sweet_potato_pie": picture(SLICE, ("cream", 6, 1), c1="f08030", c3="d86418", c4="f08030"),
    "seafood_pastilla": picture("...WAWWAWWAW.. .WAWCWWCWWCWA. AWWCWWCWWCWWWB WWCWWCWWCWWCAB BACWWCWWCWWABB ABAAWAWAAAWABB BABABAABABAABC ABABBABABBABAC PPOPPYPOPPYPPP PYPPOPPPYPPOPP BABABABABABABC .CCCCCCCCCCCC.", ("prawn", 10, 9), cC="8c4c1c", cP="ffa484"),
    # ---- 그릇 틀로는 살지 않는 요리 ----
    "cold_raw_fish_soup": picture("......g.L.g... ..SSSSLgLgSS.. .S2222gLgLgLS. S1A1qqqLgLgL1S S1qWWWIqgLgA1S SqWIWWIWqqq11S SqIWWIWqWWIq1S S1qqqqqWWIWWqS SA13qWWWIWWIqS .S1CuqIWWIqqS. sSSuC1qqqq1SSs .ssSSSSSSSss. ..ssssssssss.. ....ssssss....", c1="f4501c", c2="b82c0c", c3="ff8444", cq="c87470", cI="ffd0d0", cA="ffe8a0", cS="eef1f8", cs="a8b2c6", cC="fdfdff", cu="b4ccff"),
    # ---- 젤리, 고기 부위, 캔 재료 ----
    "lemon_gelatin": picture(JELLY_FLUTED, ("lemon", 5, 1), at=(1, 4), c1="fce84c", c2="d8ac1c", c3="fff8b0"),
    "lychee_gelatin": picture(JELLY_GOBLET, ("cream", 5, 1), at=(1, 4), c1="fcd8dc", c2="e09ca8", c3="ffffff"),
    "grape_gummy": picture(JELLY_CUBES, at=(1, 4), c1="9c50c8", c2="5c2480", c3="d8a4f0"),
    "orange_gelatin": picture(JELLY_PEEL, at=(1, 4), c1="ffac38", c2="e87818", c3="ffd890", c4="f08010"),
    "watermelon_gelatin": picture(JELLY_PEEL, ("chip", 4, 6), ("chip", 8, 5), at=(1, 4), c1="f84c50", c2="c02834", c3="ff9c98", c4="3c9434"),
    "peach_gelatin": picture(JELLY_GOBLET, ("peach", 5, 0), at=(1, 4), c1="ffb890", c2="ec8468", c3="ffe4d0"),
    "green_grape_gelatin": picture(JELLY_DOME, ("grape", 3, 7), ("grape", 8, 9), ("grape", 7, 5), at=(1, 4), c1="c8ec80", c2="8cbc44", c3="f0ffc8"),
    "melon_gelatin": picture(JELLY_RING, ("mint", 5, 7), at=(1, 4), c1="a4e070", c2="64a83c", c3="dcf8b4"),
    "cherry_gelatin": picture(JELLY_RING, ("cherry", 5, 2), at=(1, 4), c1="e0203c", c2="94102c", c3="ff8c98"),
    "kiwi_gelatin": picture(JELLY_CUBES, ("kiwi", 4, 2), at=(1, 4), c1="98d850", c2="5c9c28", c3="d4f498"),
    "matcha_gelatin": picture(JELLY_CUBES, ("cream", 5, 1), at=(1, 4), c1="5c9c40", c2="34682c", c3="9ccc74"),
    "wine_gelatin": picture(JELLY_GOBLET, ("grape", 2, 1), ("grape", 8, 1), at=(1, 4), c1="a01c44", c2="640c30", c3="e06888"),
    "konjac_gelatin": picture(JELLY_SHEET, ("grape", 3, 8), ("grape", 8, 7), at=(1, 6), c1="d4f0d8", c2="94c4a0", c3="ffffff"),
    "panna_cotta": picture(JELLY_DOME, ("strawberry", 5, 2), at=(1, 4), c1="fff6e4", c2="e0ccac", c3="ffffff"),
    "mango_pudding": picture(JELLY_FLUTED, ("mint", 5, 1), at=(1, 4), c1="ffb42c", c2="e07c14", c3="ffe08c"),
    "black_sesame_pudding": picture(JELLY_RING, ("cream", 5, 3), at=(1, 4), c1="6c6870", c2="3c3840", c3="a8a4b0"),
    "gummy_bears": picture("RR.RR......... RRRRR..YY.YY.. RkRkR..YYYYY.. rRRRr..YkYkY.. .RRR...yYYYy.. RRRRR...YYY... R.RRR..YYYYY.. .RR.RR.Y.YYYY. rr..rr..YY.YY. ..GG.GGyy..yy. ..GGGGG....... ..GkGkG....... .GGGGGGG...... ..gg.gg......."),
    "rainbow_gelatin": picture("..eRRRRRRRRe.. ..eRPRRRRRre.. ..eOOOOOOOoe.. ..eOWOOOOOoe.. ..eYYYYYYYye.. ..eYWYYYYYye.. ..eGGGGGGGge.. ..eGLGGGGGge.. ..eUUUUUUUue.. ..eUcUUUUUue.. ..eVVVVVVVxe.. ..eeeeeeeeee.. ...ssssssss...", ce="dfe8f4"),
    "chocolate_pudding": picture("......WW...... ....WWWWWw.... ...WWwWWKKw... .eWWWWWWKJWwe. .eHHHHHHHHHJe. .eHNHHHHHHHJe. .eHNHHHHHHHJe. ..eHHHHHHHJe.. ..eJJJJJJJJe.. ...eeeeeeee... ......ss...... ....eeeeee....", ce="dfe8f4"),
    "salted_caramel": picture("...NNNN....... ..NAAWNB...... .NAWAAWBn..... .NAAAAABn.NNN. .BBBBBBnnNAWNB .nnnnnnnNAAWAn ....NNNNBBBBBn ...NAWWANnnnn. ..NAAAWAABn... ..NWAAAAABn... ..BBBBBBBnn... ...nnnnnnn...."),
    "salt_bread": picture(".....AAAA..... ...AWAAWAAB... ..AAAAAAAAWB.. .BBBBBBBBBBBB. .AAWAAAAWAAAB. AAAAAWAAAAAABC BBBBBBBBBBBBBC AWAABBBBBAWABC AAABCCCCCBAABC .CC.......CCC."),
    "sausage_bread": picture("....AAABB..... ..AAWAABBBB... .AAAQQQQBBBB.. .AAQRRYYQQBB.. AAQRYRRRRYQBB. ABQRRRYYRRQBB. ABBQRYRRRYRQBC BBBBQRRYRRRQBC .BBBBQQRRRQBC. ..CBBBBQQQBCC. ...CCBBBBCC... .....CCCC....."),
    "salted_caramel_cookie": picture("....AAAAAA.... ..AABNNNBAAB.. .ABNNWNNNNBAB. .ANNNNNWNNNNB. ABNWNNNNNNWNBC ANNNNNWNNNNNBC ABNNNNNNNNNNBC .BNWNNNNWNNBC. .BBNNNWNNNBBC. ..CBBNNNBBCC.. ....CCCCCC...."),
    "pepperoni_pizza": picture("BBAAAAAAAAAABB CBBBBBBBBBBBBC .YYRRYYYYYRRY. .YRPRRYYYRPRR. ..RRRRYYYRRR.. ..YRRYYRRYYY.. ...YYYRPRRY... ...YYYRRRRY... ....YYYRRY.... ....YyYYYY.... .....YYYY..... .....YyYY..... ......YY......"),
    "quiche_lorraine": picture("........YYYAA. .....YYRPYYYAA ...YYYYYRRYYAB YYYRPYYYYYYYAB YYYYRRYGGYYYAB yyyyyyyyyyyyBB YYRPYYYYYRPYBB YYYRRYYYYYRRBC yyyyyyyyyyyyBC BBBBBBBBBBBBBC CCCCCCCCCCCCC."),
    "corn_dog": picture(".......BBBB... ......BABBBB.. .....BABRRBBC. .....BABBRRBC. ....BABRBBBBC. ....BABRRBBC.. ...BABBBRBBC.. ...BABBBBBC... ...BBBBBBCC... ....CCCCC..... ...NN......... ..NN.......... .NN........... NN............"),
    "croque_monsieur": picture("........B..... .....BQYWB.... ...BYYYYYYW... .BYYYYYQYYYYB. .BQYYYYYYYYYYB .YBWYYYYQYBBBy .AYAYWYYBByyBB .PAAYBByyBBBpp .WPPAyBBBpppyy .AWWPBBppyyyBB .BAAYppyyBBBCC ..BBAyyBBCCC.. ....BBBCC..... .....CC.......", cC="b46c30", cA="f0bc6c", cB="cc8a40", cY="ffd84c", cy="e8ac30", cW="fff6c0", cQ="c87024", cP="ff9cb0", cp="dc7088"),
    "jambon_beurre": picture(".........AAAB. .......AAWAABB .....AAWAABBPp ...AAWAABBPPYC .AAWAABBPPYYCC AWAABBPPYYCCC. ABBBPPYYBCCC.. .PPPYYBBCC.... .pYYBBCCC..... ..BBCCC......."),
    "bagel_sandwich": picture("........AA.... ....AAAAAAWAA. ..AAAAAAWAAAA. .AAAAccCCAAAA. .AAAWCCCAAAWC. .AWAAAAAAWACy. .BAAAAAWACCyP. .YBBCCCCCyyrB. .RYYyyyyyPrBC. .ARPrrPrrBBC.. .BAABBBBBCC... ..BBCCCCC.....", cC="b46c30", cc="7c4218", cA="e8a850", cB="c88038", cY="ffd440", cy="dca028", cR="d83c34", cr="982018", cP="ffb4a4", cW="fff4d8"),
    "pastrami_sandwich": picture("........J..... .....JHHHJ.... ...JHHHHHHH... .JHHQHHQHHQHJ. .JHHHHHHHHHHHJ .JJHHHHHHHJJKK .YJJHQHHJKKKey .EYYJJJKKyyyEP .PPEEKKyePEPPe .GPEPyyPEPeeGg .JgGPPEeegGgKK ..JJgePgGKKK.. ....JgGKK..... .....KK.......", cH="8c5430", cJ="643818", cK="44220c", cQ="b87848", cE="c04454", cP="f49498", ce="8c2838", cY="ffcc38", cy="d89c1c", cG="a4cc48", cg="5c8c28"),
    "beef_jerky": picture("..HHJ......... .HQHHJ..HHHJ.. .HHQHJ.HQHHQJ. ..HHHQJHHQHHJ. ..HQHHJ.HHHJ.. ...HHQHJHQHHJ. ...HHHHJ.HHQJ. ..HQHHQJHHHHJ. ..HHHJJ.HQHJ.. ...JJJ..JJJ..."),
    "biltong": picture("nnnnnnnnnnnnnn ..s...s....s.. ..s..QHJ...s.. .QHJ.HRHJ.QHJ. .HRJ.HRRJ.HRHJ QRRJ.HHRJ.HRRJ HRHJ.QRHJ.QHRJ HHRJ.HRRJ.HRHJ QRHJ.HRJ..HRJ. .HJ..HHJ..QHJ. .J....J....J.."),
    "blood_sausage": picture("....JJJJJJ.... ..JKJJJJJKKK.. .JKJKKKKJKKKK. JKJKk....kKKKk JKKk..RR..kKKk JKKk.RWRr.kKKk JKKKk....kKKKk .KKKKkkkkKKKk. ..kKKKKKKKKk.. SSkkkkkkkkkkSS .ssssssssssss."),
    "meatloaf": picture("...RRRRRRRRR.. ..RPRRRRRRRRr. .RRRRRRRRRRrHJ RRRRrRRRRrrHHJ HHrHHHrHHHHHJJ HNHHHYYHHNHHJJ HHHNYWWYHHHHJ. HHNHYWWYHNHHJ. JHHHHYYHHHJJ.. SSSSSSSSSSSSSS .ssssssssssss."),
    "scotch_egg": picture("...BAABB...... .BAABAABBBBBB. .ABAAABBTTTTBB BAABABBTWWWWTB ABAABBTWWYYWWT BAABBBTWYYYYWT ABABBCTWYYYYWT .BBBBCTWWYYWWT .CBBCCBTWWWWTB ..CCCC.BTTTTB. ........CCCC.. SSSSSSSSSSSSSS"),
    "gyukatsu": picture(".....BAABABAB. ...BABRRRRRABB ..BARRPRPRRRAB .BABRPRRRRPRBB BABABRRRRRRABC ABRRRABABABBC. BRPRPRABBBCC.. ARRRRRRABC..GG BRPRRPRBC.GGLG .BABABBC..gGGg SSSSSSSSSSSSSS .ssssssssssss."),
    "cordon_bleu": picture("....BABAABAB.. ..BAABABAABABB .BABAABABABAAB BABABAABABABBC ABABBBBBBBABBC BBTTTTTTTTTBBC BTPPPPPPPPPTBC BTYYYYYYYYYYBC BBTTTTTTTYYBBC .CBBBBBBBYYCC. SSSSSSSSSYSSSS .ssssssssssss."),
    # 고기 부위
    "beef_sirloin": picture("......WWWWW... ....WWRRRRWw.. ..WWRPPRRRRWw. .WRRPRRRWWRRWw .WRPRRRWRRRRWw WRRRRWWRRPRrWw WRPRWRRRPRRrWw WRRRWRRRRRrrWw .WRRRRPRRrrWw. .WWrRRRrrrWw.. ..wWWrrrWWw... ...wwWWWww.... .....www......", cR="c4403e", cr="9a2a30", cP="e07468", cW="f8ece0", cw="dcc4b0"),
    "beef_ribs": picture("....PPPPPPP... ..PPRRRRRRRRr. .PRRWWRRRPRRRr .PRRRRWRRRWWRr PRPRRRRWRRRRRr PRRWWRRRRRPRrd RRRRRWRRWWRRrd rRRPRRRRRRRrrd .rrrrrrrrrrdd. WWWWWWWWWWWWWW WvWWWWWWWWWWvW .wwwwwwwwwwww.", cR="c4403e", cr="9a2a30", cP="e07468", cd="741c26", cW="f8ece0", cw="dcc4b0", cv="c0a48c"),
    "beef_brisket": picture("...WWWWWWWWW.. .WWWWWWWWWWWw. WWWWwWWWWWwWwr WWWWWWWWWWWwRr wwwWWWwwwwwRRr RPRwwwRRPRRRRr RRRRRRRRRRPRRr RRPRRWWRRRRRrd RRRRRRRWRRPRrd rRPRRRRRRRRrrd .rrrrrrrrrrrd. ..ddddddddddd.", cR="b43c3c", cr="8c2830", cP="d4685c", cd="681c24", cW="f8ece0", cw="dcc4b0"),
    "beef_bones": picture(".........WWW.. ........WWWWWW .......WWWWWWw .......WWWWWw. ......WWWWWWWw .....WWWWwWWWw ....WWWWw..ww. ..wWWWWw...... .WPPWWw....... WPRRPWw....... WPRRPWw....... .WPPWw........ ..WWw.........", cR="d8786c", cP="f0a898", cW="f8f0e0", cw="e0d0b4"),
    "oxtail": picture("..RRRRr....... .RPPRRRr...... RPRRRRRrW..... RPRRRRrrWRr... RRRRRRrWRRRr.. .RRRRrWRPRRr.. ..rrrWRPRRRr.. ....WRRRRRrW.. .....RRRRrWRr. ......rrrWRPRr ........WRRRRr .........RRRr. ..........rr..", cR="bc403e", cr="8e2a30", cP="dc6c60", cW="f8f0e0"),
    "tripe": picture("..PPPPPPPPP... .PRRRRRRRRRRr. .RrrrrrrrrrRr. .rRPPPPPPPRRr. .PRRRRRRRRRr.. .PRrrrrrrrr... .PRRPPPPPPPR.. .rRRRRRRRRRRr. ..rrrrrrrrrRr. ..PPPPPPPPRRr. .PRRRRRRRRRr.. .PRrrrrrrrr... .rRR..........", cR="e4a898", cr="bc7468", cP="f8d4c4"),
    "pork_belly": picture("...TTTTTTTTTT. ..TWWWWWWWWWWt .TWWWWWWWWWWRt TTTTTTTTTTTwWt WWWWWWWWWWWrRt WWWWWWWWWWWwWt RRRPRRRRPRRrRt RRRRRWWRRRRwWt WWWWWRRWWWWrRt RPRRWWWRRPRwW. RRRRRRRRRRRrr. WWWWWWWWWWWw..", cR="e07c74", cr="bc5450", cP="f4a898", cW="f8ece0", cw="dcc4b0", cT="ecc8a8", ct="b88c70"),
    "pork_neck": picture("....RRRRR..... ..RRWWRRPRR... .RPRRRWRRRRRr. .RWWRRRWWRPRRr RPRRWRRRRWRRRr RRRRRWWPRRWRRr RRPRRRRWRRRWRr rRRWWRRRWWRRRr .RRRRWRRRRWRRr .rRPRRWRRPRRr. ..rrRRRWRRrr.. ....rrrrrr....", cR="dc7070", cr="b84c50", cP="f09c90", cW="f8ece0"),
    "pork_ribs": picture("..Ww..Ww..Ww.. ..Ww..Ww..Ww.. ..Ww..Ww..Ww.. .RWwRRWwRRWwR. RRPRRPPRRRPRRr RPRRrPRRrPRRrr RPRRrPRRrPRRrr RRRRrRRRrRRRrr RRRRrRRRrRRRrr rRRrrRRrrRRrrd .rrrrrrrrrrdd.", cR="dc7070", cr="b84c50", cP="f09c90", cd="8c343c", cW="f8ece0", cw="dcc4b0"),
    "pig_trotter": picture(".........WWW.. .......WWRRRW. .......WRRRRWr .......PWWWWRr ......PPRRRRRr ......PRRRRRr. .....PPRRRRRr. ....PPRRRRRrr. ...PPRRRRRRr.. ..PRRRRRRRr... .PRRrRRRrr.... .RRrRRRrr..... nnn.nnnr...... .nn..nnn......", cR="e8a898", cr="c47c70", cP="f8ccbc", cW="f8ece0"),
    "pork_fat": picture("...WWWWWWWWW.. .WWWWWWWWWWWw. WWWWwWWWWWwWwv WWWWWWWWWWWwWv wwwWWWwwwwwWWv WWWwwwWWWWWWWv WWWWWWWWTWWWWv WWTWWWWWWWWWvv RRRWWWWRRRWWvv PRRRRRRRRRRRrr .rrrrrrrrrrrr.", cR="e89890", cr="c87470", cP="f4b8ac", cW="f8ece0", cw="dcc4b0", cv="c0a48c", cT="ecc8a8"),
    "blood": picture("....SSSSSS.... ..SSrrrrrrSS.. .SrrRRRRRRrrS. .SrRPRRRRRRrS. .SrrRRRRRrrrS. .SSrrrrrrrrSS. .SWSSSSSSSSss. .SWSSSSSSSsss. ..SSSSSSSsss.. ..sSSSSSSsss.. ....ssssss....", cR="a81c24", cr="6c0c14", cP="e05858"),
    "chicken_leg": picture("........PPPP.. ......PPWPPPP. .....PPWPPPPPp .....PPPPPPPPp ....PPPPPPPPPp ....PPPPPPPPp. ....pPPPPPPp.. ....PPPPppp... ...WWpp....... .WWWw......... WWWw.......... WWWw.......... .Ww...........", cP="fcc4ac", cp="dc8c7c"),
    "chicken_wing": picture(".RR........... RPRr.....RRRr. RPRr....RPPRRr .RPRr..RPPRRRr .RPRRr.RPRRRRr ..RPRr.RRRRRr. ..RPRRrRRRRr.. ...RPRRRRRr... ...RRPRRRr.... ....RRRRr..... .....rrr......", cR="f0b49c", cr="d08c78", cP="fcd8c4"),
    "chicken_feet": picture(".........RR... .RR.....RPr... .RPr...RPr.... ..RPr..RPr.... ..RPr.RPr..RR. ...RPrRPr.RPr. ...RPRPRrRPr.. ....RPRRRPr... ....RPRRRr.... .....RPRr..... ......RPRr.... ......RPRr.... .......RPRr... .......vWWr...", cR="ecc470", cr="c4944c", cP="f8e0a0", cW="f8ece0", cv="c0a48c"),
    "lamb_leg": picture("..........WWW. .........WWvWw .........WWWw. ........RWWw.. .......RRRr... .....RRPRRr... ...RRPPRRRr... ..RPPRRRRRr... .RPRRRWRRRr... .RPRRWRRRRr... RRRRWWRRRrd... RRRRRRRRrd.... .rRRRRrrd..... ..rrrrdd......", cR="b83c40", cr="8c2830", cP="d8685c", cd="681c24", cW="f8ece0", cw="dcc4b0", cv="c0a48c"),
    "sausage": picture("..........QQ.. ....QQQQQQRQq. ..QQRWWRRRRQq. .QRRWRRRRQqq.. QRRRRRQqqq.... QQRQqq....QQ.. .qq..QQQQQRQq. ...QQRWWRRRQq. ..QRRWRRRQqq.. .QRRRRQqqq.... .qQRQqq....... ..qqq........."),
    "salami": picture("....rrrrrr.... ..rrRRRRRRrr.. .rRRWRRRWRRRr. .rRRRRRRRRRWr. rRWRRWRRRRRRRr rRRRRRRRWRRRRr rRRRWRRRRRRWRr rRRRRRWRRRRRRr .rRWRRRRRWRRr. .rRRRRWRRRRRr. ..rrRRRRWRrr.. ....rrrrrr....", cR="c83840", cr="70141c", cW="fcd8cc"),
    "ham": picture("....QQQQQQ.... ..QQPPPPPPQQ.. .QPPWWPPPPPPQ. .QPWPPPPWPPPQQ QPPPPTTPPPPPPQ QPPPTWWTPPPPPQ QPPPTWWTPPWPPQ QPWPPTTPPPPPPQ QPPPPPPPPPPPQQ .QPPWPPPPWPPQ. .QQPPPPPPPPQq. ..qQQQQQQQqq.. ....qqqqqq....", cP="f890a0", cQ="b8583c", cq="7c3020"),
    "prosciutto": picture("...PPPPPP..... .PPRRRRRPPP... PPRRPPRRRRRPP. PRRPPRRPPRRRPw PRRRRPPRRPPRPw .PPRRRRPPRRRPw ..wPPRRRRPPRPw ...wPPRRRRRPPw ..PPRRRPPRRPw. .PPRRPPRRRPPw. .wPPRRRRPPw... ...wwwwwww....", cP="fcd4c8", cR="d84458"),
    "lard": picture("...WWWWWW..... ..WWWWWWWWw... .SWWwWWWWWWS.. .SSSSSSSSSSSS. .bWWWWWWWWWab. .bbbbbbbbbbab. .bUUbbbbUUbab. .bbbbbbbbbbab. .bbUbbbbUbbab. .bbbbbbbbbbab. .abbbbbbbbaaa. ..aaaaaaaaaa..", cb="e4ecf4", ca="a8b4c8"),
    "gelatin": picture(".....33333.... ...331111133.. ..3311111112.. ..3111331112.. .311113311122. .311111111122. 33333111112222 31111333322222 31111111112222 32222222222222 .222222222222.", c1="f8e8a8", c2="d4b45c", c3="fffce4"),
    "bone_broth": picture("...WW....WW... ..WWWW..WWWW.. ...WWWWWWWW... .sSSSSSSSSSSs. .sTTWTTTTTWTs. .SsTTTTTTTTsS. SSSssssssssSSS S.SSSSSSSSSS.S ..SWSSSSSSSs.. ..SWSSSSSSSs.. ..SSSSSSSSss.. ...ssssssss..."),
    "tapioca_pearls": picture("....KKK....... ...KHKKK.KKK.. ...KKKKKKHKKK. .KKKKKkKKKKKK. KHKKKKKKkKKkk. KKKKKKHKKKKK.. KKKKkKKKKKHKK. .kkkKKKKKKKKK. SSSSSSSSSSSSSS .SWSSSSSSSSSs. ..SSSSSSSSss.. ...ssssssss..."),
    "white_pearls": picture("....333....... ...3111.333... ..31111231112. .33111222111.. 31112311122333 31122311122311 1112211122.311 .222.222..1122 UUUUUUUUUUUUUU .UcUUUUUUUUuu. ..UUUUUUUUuu.. ...uuuuuuuu...", c1="e8f0fa", c2="a8bcd8", c3="ffffff"),
    # 캐거나 기른 재료
    "rock_salt_chunk": picture("....FFFF...... ...FWWFFPP.... ..FWWFFPPPP... .FWWFFPPPPpp.. .FFFFPPFFPpp.. .PPPPFFWFFpp.. ..PPFFWFFPPpp. .FFFFFFFPPPpp. FWWFPPPPPPpp.. FFFPPpPPPpp... .PPPpp.ppp.... ..ppp.........", cF="ffe0d4", cP="f4b4a4", cp="c07c74"),
    "salt": picture("......WW...... .....WWWw..... ....WWWWWw.... ....WWwWWw.... ...WWWWWWWw... ..WWwWWWwWWw.. ..WWWWWWWWWw.. .WWWWWwWWWWWw. WWwWWWWWWwWWWw UUUUUUUUUUUUUU .UcUUUUUUUUuu. ..uuuuuuuuuu..", cW="ffffff", cw="c4d0e0"),
    "pork_leg": picture(".....TTTTTTT.. ...TTPRRRRPTT. ..TPRRRRRRRRTt ..TRRRWWWRRRTt .TPRRWWvWWRRTt .TRRRWWvWWRRtt .TRRRRWWWRRTt. .TTRRRRRRRTTt. ..TTTRRRTTTt.. ...TTTTTTTt... ....tTTTTt.... .....tTTt..... .....WWWW..... .....wWWw.....", cR="dc6464", cP="f0988c", cW="f8ece0", cw="dcc4b0", cv="c0a48c", cT="ecc8a8", ct="b88c70"),
    "chicken_breast": picture("......RRRRR... ....RRPPPRRRr. ...RPPPRRRRRRr ..RPPRRRRRRRRr .RRPRRRRRRrRRr .RPRRRRRRrRRRr RRRRRRRRrRRRr. RPRRRRRrRRRRr. RRRRRRrRRRrr.. rRRRRRRRrr.... .rrRRRrr...... ...rrr........", cR="f0b0a0", cr="d08880", cP="fcd4c8"),
    "bamboo_shoot": picture("......G....... .....GGg...... .....NGg...... ....NNnG...... ....NnNNg..... ...NNNnnn..... ...NnnNNNn.... ..NNNNnnNn.... ..TNnnNNNnn... .TTNNNNnnNn... .TTTnnNNNNnn.. .TTTTNNNnnnn.. ..tTTTTNNnn... ....tttttt....", cN="c89858", cn="7c5028"),
    # ---- /끝
    # ---- 싹 요리 ----
    "salmon_hand_roll": picture("..gG.GgG.Gg... ..GgGFFGgGg... .WGFFWFFGGWW.. .WWFWFFWFWWWd. dWWWFFFWWWWdd. ddWWWWWWWWddd. .ddWWWWWWdkdd. .dddWWWWdddd.. ..dkddWddkdd.. ..ddddddddd... ...dddkddd.... ....dddddd.... .....dddd..... ......dd......", cF="ff8c50", cd="28483c", ck="142820"),
    "nokdujeon": picture("....YAABAA.... ..AAWABBLAAB.. .ABWAAWALBAAB. AAAWWABAWWBAAB ABRAAWAAAAWABB ARRBAALBARRAAB AABAWWAABRBABC BALBAAWWAAALBC .BAABAAAWAABC. .CBBALBAABBCC. ..CCBBBBBCCC.. SSSSSSSSSSSSSS .ssssssssssss."),
    "egg_foo_young": picture("....YYYYYY.... ..YYWYYyYYYY.. .YWYYyPPYWYYy. YYYyPPYYYWWYYy YyYYYYWWYYYYyy YYWWYyYYWYPYyy HYYYWYYYYYPyyJ HHyyyyyyyyyyHJ JHHWHHHHHHHHJJ .JJHHHHHHHJJJ. SSSSSSSSSSSSSS .ssssssssssss."),
    "radish_wraps": picture("...Gg.....Gg.. ..GgGg...GgGg. .WWWWWW.WWWWWW .WOOGWw.WGROWw .WOLGRw.WLRPWw .WWGRWw.WWOOWw ..WWww...WWww. ....GgGg...... ...WWWWWW..... ...WORGWw..... ...WLOPWw..... ...WWGOWw..... SSSSWWwwSSSSSS .ssssssssssss."),
    "egg_cress_sandwich": picture(".........BB... .......BTTTB.. .....BTTTTTB.. ...BTTTTTTTB.. .BTTTTTTTTTTB. TTTTTTTTTTTBB. GgGWgGGgGWGgB. YWYYWYYYWYYgC. WYYWYWWYYWYYC. gGWgGGgGWGgGC. TTTTTTTTTTTTC. AAAAAAAAAAAC..", cT="fff0d0", cA="e4c48c", cB="d0944c", cC="9c6028", cG="8cd84c", cg="3c8c28", cY="ffd43c", cW="fffdf0"),
    "lumpia": picture(".........AABB. .......AAWABBC .....AAWABBBC. ...AAWAABBBC.. .AAWAABBBCAABB AWAABBBCAAWABC LOWBBCAAWABBBC WLPCAAWAABBBC. .CAAWAABBBC... .AWAABBBC..... .LOWBBC....... .WLPCC........ SSSSSSSSSSSSSS .ssssssssssss."),
    "buckwheat_galette": picture("....nnnnnn.... ..nnNnnnNnnn.. .nnNnYYYYnnnn. nnnYYYYYYYYnnn nNYYWWWWWYYnNn nnYWWWyyWWYYnn nnYWWyYYyWWYnn nNYWWyYYyWWYNn nnYYWWyyWWYGnn .nnYYWWWYGgGg. ..nnnYYnGgpG.. ...nnnnnn.p... SSSSSSSSSSSSSS", cn="8c6a50", cN="b08c6c"),
    "salmon_sprout_roll": picture(".Gg.gG..Gg.gG. .gGGGg..gGGGg. ..WGW....WGW.. .FFWFFf.FFWFFf .FWFFWf.FWFFWf .FFWFFf.FFWFFf .FWFFWf.FWFFWf .FFWFFf.FFWFFf .ffffff.ffffff YY..VW...VW.YY YWYLLLLLLLLYWY SSSSSSSSSSSSSS .ssssssssssss.", cF="ff8c50", cf="d0582c"),
    "chilled_tofu": picture(".....gG.gG.... ....GgGgGgG... .....WG.WG.... ..WWWWWWWWWWW. .WWWHHHHHWWWWw WWWWWHHHWWWWww wwwwwwwwwwwwwv WWWWWWWWWWWWvv WWWWWWWWWWWWvv HWWWWWWWWWWWvH HHHHHHHHHHHHHH UUUUUUUUUUUUUU .uuuuuuuuuuuu."),
    # ---- /끝
    # ---- 당면과 만두 ----
    "glass_noodles": picture("31.31.12.31.12 3112311231123. .312311231123. ..31131123112. ...31.123112.. ....RRRRRR.... ....rRRRRr.... ...311231123.. ..31123112311. .3112311231123 31123112311231 312.311.231.12 3..1.2..1.3..2", c1="c4d0cc", c2="849494", c3="ffffff"),
    "oyster_sauce": picture(".....RRRR..... .....rRRr..... .....JKKk..... ....JJKKKk.... ...JHJKKKKk... ..JHJKKKKKKk.. ..TTTTTTTTTT.. ..TsSWWSsTTT.. ..TSWWWWSsTT.. ..TsSWcSSsTT.. ..TTsssssTTT.. ..JHKKKKKKKk.. ..kkkkkkkkkk.."),
    "kimchi_dumplings": picture("....T.T.T.T... ...TtTtTtTtT.. ..TWTTTTTTTTt. .TWTRTTTRTTTTt .TTTTRTTTTRTtt ..ttttttttttt. ...T.T.T.T.... ..TtTtTtTtTt.. .TWTTTTTTTTTt. TWTTRTTTRTTTTt TTTRTTTTTRTTtt .tttttttttttt. NNNNNNNNNNNNNN .nnnnnnnnnnnn."),
    "glass_noodle_sundae": picture("....nnnnnn.... ..nn3J31J3nn.. .nJ31J33J13Jn. .n3J3J1J3J3Jn. nJ13J33J1J33Jn n3J3J1J3J3J13n nJ33J3J33J1J3n .n1J3J1J3J33n. .nJ33J33J1J3n. ..nn3J1J33nn.. ....nnnnnn.... SSSSSSSSSSSSSS .ssssssssssss.", cJ="5c2028", c1="b8b0a8", c3="ece8e0", cn="2c1418"),
    "cha_gio": picture("..GG......GG.. .GLGg....GLGg. ..AABB..AABB.. .AWAABCAWAABC. .ABAABCABAABC. .AAWABCAAWABC. .ABAABCABAABC. .AWAABCAWAABC. .ABAABCABAABC. .3O1gC.3O1gC.. .1P3n..1P3n... GLGGLGGGLGGLGG SSSSSSSSSSSSSS .ssssssssssss.", c1="c8d0cc", c3="ffffff"),
    # ---- /끝
    # ---- 튀김과 버거, 피자 ----
    "fried_noodles": picture("..AYAYAYAYAA.. .AYBYAYBYAYBA. YABYABYABYABYB AYAYBYAYBYAYAB YBYAYABYAYABYB AYABYAYAYBYAYB BYAYAYBYAYAYBB YAYBYAYAYBYAYC AYABYAYBYAYABC YBYAYABYAYBYBC .BCBBCBBCBBCC.", cY="ffe08c", cA="f0c060", cB="cc8c34"),
    "hot_bar": picture("....BBBBBB.... ...BABOAABB... ..BABAABAGBC.. ..BAAGBAABBC.. ..BOABAAOABC.. ..BABAGBAABC.. ..BAABAABOBC.. ..BGAOABAABC.. ..BABAABGABC.. ...BBABAABC... ....CCCCCC.... ......NN...... ......Nn...... ......Nn......"),
    "fish_cake_skewers": picture("..N....N....N. .TNTT.TNTT.TNT. tTNTtTTNTtTTNTt .TNTT.TNTT.TNT. tTNTtTTNTtTTNTt .TNTT.TNTT.TNT. RWWWWWWWWWWWWWR .RAAGAAAAAGAAR. .RWWWWWWWWWWWR. ..RWWRWWWRWWR.. ..rRWWWWWWWRr.. ...rrrrrrrrr...", cA="d89c44"),
    "tteok_skewers": picture("...N......N... ..RRRR..RRRR.. .RPWRRrRPWRRr. .RRRRRrRRRRWr. ..rrrr..rrrr.. ..RRRR..RRRR.. .RPRRWrRPRRRr. .RWRRRrRRRWRr. ..rrrr..rrrr.. ..RRRR..RRRR.. .RPRRRrRPWRRr. ..rrrr..rrrr.. ...N......N... ...n......n..."),
    "tornado_potato": picture("......N....... ....YYYYY..... ...YWWWWYB.... ....RBNBB..... ..YYYYYYYYB... ..YWWWWWWWYB.. ...BBRNBBB.... .YYYYYYYYYYB.. .YWWWWWWWWWYB. ..BRBBNBBRB... ..YYYYYYYYB... ..YWWWWWWYB... ....BBNBB..... ......n.......", cR="d8441c"),
    "potato_chips": picture("...RRRRRRRR... ..RrRRRRRRrR.. ..RRWWWWWWRR.. .RRWYyYYyYWRR. .RRWYYyYYYWRR. .RRRWWWWWWRRr. ..RYYARRYYAr.. .RYWYYAYWYYAr. .RYYyYAYYyYAr. ..AYYYA.AYYYA. YAYYAA.YAAYYAA YWYYA.AYWYYA.. .AAAA...AAAA.."),
    "potato_wedges": picture("...Y....Y..... ..YYB..YYB.Y.. ..YYBY.YYBYYB. .YYBYYBYYBYYB. .YYBYYBYBYYBB. .YBYYYBYBYYB.. .WWWWWWWWWWWW. .RRWWRRWWRRWW. .RRWWRRWWRRWW. ..RWWRRWWRRW.. ..RWWRRWWRRW.. ..rwwrrwwrrw.. ...wwrrwwrr...", cB="a85c20"),
    "sweet_potato_fritters": picture("....BBBB...... ..BBAOOABB.... .BAOOOOOOAB... .BAOyOOyOAB... .BBAOOOOABBBB. ...BBBBBBAOOAB ..BBAAABAOOOOB .BAOOOOAOyOOAB BAOOyOOABAAABB BAOOOOOABBBBC. .BBAAABBCCC... SSSSSSSSSSSSSS .ssssssssssss.", cO="f49438", cy="ffb850"),
    "cheese_sticks": picture(".BBB..BBB..... .BABC.BABC.... .BAAC.BAAC.... .BABC.BABCBBB. .BAAC.BAACBABC .BABCBBBBCBAAC .YYYYBAABCBABC .Y.YYBABBCYYYY ...Y.BAABCY.YY .....BABBC..Y. .RRRR.BBCC.... RrRRRR.SSSSSSS SRRRRSSSSSSSSs .ssssssssssss."),
    "nachos": picture("......Y....... .....YAY...B.. ....YABAYYBAB. ...YABAYYYYABB .YYYYYYYyYYABB YABAYrRYYGYYBB YAABYRRYGgGYB. .YABYYYYYGYYY. YYYYYRrYYYYAAB YABAYRRYYYYABB .YAABYYYYYAAB. ..BBBBBBBBBB.. SSSSSSSSSSSSSS .ssssssssssss.", cY="ffcc34", cA="f0c878", cB="b87830"),
    "twisted_doughnut": picture("..........BBB. ........BBAWAB .......BAABBWB ......BAWBCBAB .....BBABCBAWB ....BAWBCBABC. ...BBAABBAWC.. ..BAWBCBABC... .BBABCBAWC.... BAWBCBABC..... BABBBAWC...... BWAABBC....... .BBBCC........", cA="f0b860", cB="b87430", cC="80481c"),
    "curry_bread": picture("....BBBBBB.... ..BBABAABABB.. .BABAABAABABB. .BAABABABAABC. BABAABAABABABC BAABABAABAABBC BBABAoOoOABABC .BBAoOYoOoABC. .CBBoooooBBCC. ..CCCCCCCCCC.. SSSSSSSSSSSSSS .ssssssssssss.", cA="d89444", cB="a8641c", cC="70380c", cO="e89020", co="b86010"),
    "beignets": picture("....WWWWW..... ...WWWWWWW.... ..WWAAAAAWW... ..WAABBAAAW... ..BABBBBABC... .WWWBBBBWWWWW. WWWWWWCWWWWWWW WAAAAWWWAAAAAW AABBAAWAABBBAA BABBBABBABBBBA BBBBBCCBBBBBBC .CCCCC.CCCCCC. SSSSSSSSSSSSSS .ssssssssssss."),
    "cheese_corn_dog": picture(".....BBBB..... ....BABABB.... ...BARBAABC... ...BBABRABC... ...BARBABBC... ...BBABRABC... ...BYYYYYYC... ...YYWYYWYY... ....YYYYYY.... ....Y.YY.Y.... ....Y.NN.Y.... ......Nn...... ......Nn...... ......Nn......"),
    "potato_corn_dog": picture("....YBYYB..... ...YYAYYAYB... ...BAYYBYYY... ..YYYBYAYYBY.. ..YAYYYYBYAB.. ..BYRYYAYYYY.. ..YYYRYYYBYB.. ..YBYYRYYYAY.. ..BYAYYRYBYB.. ..YYYBYYYYYY.. ...BAYYBYAB... ....BBYBBB.... ......NN...... ......Nn......", cY="ffd470", cB="c07c28"),
    "cheese_balls": picture("......BBB..... ....BBAABB.... ....BAWAABC... ....BAAAABC... ..BBBBAABBCBB. .BBAABBBCBAABB BBAWAABYYYWAABB BAAAAABWYYYAABC BBAAABCYYYYABBC .BBBBCCYYYBBCC. ..CCCCYY.YCCC.. SSSSSSSYSSSSSSS .sssssssssssss."),
    "arancini": picture("......BB...... ....BBAABB.... ...BAABAABB... ...BABAABAC... ..BAABAABABC.. ..BABWWWABAC.. .BAABWoWWBABC. .BABWWYYWWABC. .BAAWYYYoWBBC. ..BBWWoYWWBC.. ...CCCCCCCC... RRRRRRRRRRRRRR SrrrrrrrrrrrrS .ssssssssssss."),
    "fried_dumplings": picture(".....TBTB..... ...TBWTWTBT... ..BTWTWTTWTBT. .BTTTTTTTTTTB. .BBAAAAAAAABBC ..CCCCDDCCCC.. .TBTB....TBTB. BWTWTB.TBWTWTB TTWTTTBTTTWTTB TTTTTTBTTTTTTB BAAAABCBAAAABC CCDDCC.CCDDCC. SSSSSSSSSSSSSS .ssssssssssss.", cA="e09a3c", cB="c88838"),
    "chicken_nuggets": picture("...BBB........ ..BABAB..BBB.. ..BAABB.BABAB. ..BABAC.BAABC. ...BBCBBBBABC. .BBB.BABABCC.. BABABBAABC.... BAABCBABAC.RR. BABAC.BBC.RrRR .BBC.....SRRRR SSSSSSSSSSSRRS .ssssssssssss."),
    "chicken_tenders": picture("..BB....BB.... .BABB..BABB... .BAABB.BAABB.. ..BABB..BABB.. ..BAABBBBAABB. ...BABBABBABB. ...BAABBABBAAB ....BABBABBABC .YYYBAABABBAAC YyYYYBABCBABC. SYYYYSBBCSBBCS sSSSSSSSSSSSSs .ssssssssssss.", cY="f0c42c"),
    "calzone": picture(".....CBCB..... ...BBAAAABBC.. ..BAABAAAABAB. .BAAAAABAAAAAB .BAABAAAAABAAC BAAAAABAAAAABC BABAAAAABACBC. CBCBCBCBCBRYY. .RYYRGYYRYYGY. ..YGRYYGRYY... ....YY..Y.Y... SSSSSSSSSSSSSS .ssssssssssss."),
    "quattro_cheese_pizza": picture("....BBBBBB.... ..BBYYYWWWBB.. .BYYYYYWWwWWB. .BYAYYYWWWWWB. BYYYYAYWwWWWWB BYYYYYYWWWWwWB BOOOOOOLLULLLB BOAOOOOLLLLLLB BOOOOAOLULLLLB .BOOOOOLLLLUC. .CBOAOOLLLBC.. ..CCBBBBBBCC.. ....CCCCCC....", cY="ffe050", cO="ffb040", cL="e4e8b0", cU="7c98b0"),
    "hawaiian_pizza": picture("BBAAAAAAAAAABB CBBBBBBBBBBBBC .YYPPPYYYyyYY. .YPpPPYYyYYyY. ..YPPYYYYyyY.. ..YYYyyYYYYY.. ...YyYYyPPY... ...YYyyPpPP... ....YYYPPP.... ....YyyYYY.... .....YYyY..... .....YYYY..... ......YY......", cY="fff0a0", cy="f0b41c"),
    "bulgogi_pizza": picture("....BBBBBB.... ..BBYYYYYYBB.. .BYYJHYYJJYYB. .BYJJJYGYHJYB. BYYHJYYYYJJYYB BYYYYWWYYYYYYB BYGYWYYWYJHYYB BYYYYWWYJJJYYB BYJJYYYYYHYGYB .BHJJYYGYYYYC. .CBJHYYYJJBC.. ..CCBBBBBBCC.. ....CCCCCC....", cY="ffd850"),
    "sweet_potato_pizza": picture("....BBBBBB.... ..BBOOOOOOBB.. .BOOyyyyyyOOB. .BOyYYYYYYyOB. BOyYOOYYYYYyOB BOyYOOYyYOYyOB BOyYYYYYOOYyOB BOyYyYYYOOYyOB BOyYYOOYYYYyOB .BOyYOOYyYyOC. .CBOyyyyyyBC.. ..CCBBBBBBCC.. ....CCCCCC....", cO="f08428", cy="ffb848", cY="fff080"),
    "potato_bacon_pizza": picture("BBAAAAAAAAAABB CBBBBBBBBBBBBC .YTTYYRPRYTTY. .TWWTYYRPRWWT. ..TTYYYYRPRT.. ..YYRPRYYYYY.. ...YYRPRTTY... ...YYYYTWWT... ....YTTYTT.... ....TWWTYY.... .....TTGY..... .....YYYY..... ......YY......", cY="ffd048"),
    "vegetable_pizza": picture("....BBBBBB.... ..BBYYGGGYBB.. .BYkkYGYGYYYB. .BYkYYGGGYRRB. BYYYYYYYYRYYRB BYRRRYYkkYRRYB BYRYRYYkYYYYYB BYRRRYYYYGGGYB BYYYYGYYYGYGYB .BYkkYYYYGGGC. .CBkYYRRYYBC.. ..CCBBBBBBCC.. ....CCCCCC....", cY="ffdc58"),
    "shrimp_pizza": picture("BBAAAAAAAAAABB CBBBBBBBBBBBBC .YYYYYYYYYYYY. .YYYYYYYYYYYY. ..YYYYYYYYYY.. ..YYYYYYYYYY.. ...YYYYYYYY... ...YYYYYYYY... ....YYYYYY.... ....YYGYYY.... .....YYYY..... .....YGYY..... ......YY......", ("prawn", 3, 4), ("prawn", 8, 5), cY="ffc83c"),
    "cheeseburger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. .RRRRRRRRRRRR. JHJJJHJJJJHJJK YYYYYYYYYYYYYY .YYJHYJJHYYJK. JJHJJJHJJJJHJK YYYYYYYYYYYYYY GgGGgGY.GgGYgG .BBBBBBBBBBBB. ..CCCCCCCCCC.."),
    "chicken_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. .WWWWWWWWWWWW. .oOoOOoOoOOoO. oOYOoOOYOoOYOo OoOOYOoOOYOOoO oOoYOoOYOoOOYo .oOoOoOOoOoOo. GLGGLGGLGGLGGL .BBBBBBBBBBBB. ..CCCCCCCCCC..", cO="e08c2c", co="a85814", cY="ffc860"),
    "shrimp_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. .WWWWWWWWWWWW. ..WWWWWWWWWW.. .............. .............. .............. LlLLlLLLlLLlLL .LLlLLLlLLlLL. .BBBBBBBBBBBB. ..CCCCCCCCCC..", ("prawn", 1, 7), ("prawn", 5, 7), ("prawn", 10, 7)),
    "fish_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. .WWGWWWGWWGWW. OOOOOOOOOOOOOO OYOOYOOYOOYOOo OOOYOOOYOOOYOo OYOOOYOOOYOOOo ooooooooooooo. YYYYYYYYYYYYYY .YYYBBYYYBBYY. .BBBBBBBBBBBB. ..CCCCCCCCCC..", cO="e8a03c", co="a86420", cY="ffe070"),
    "bulgogi_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. .WWWWWWWWWWWW. .JHJKHJJHKJHJ. HJWJHKJHJJWHJK JKHJJHWJKHJJHJ KJJHKJJHJJKHJK LGLGGLGLGGLGLG gLgLgGgLgLGgLg .BBBBBBBBBBBB. ..CCCCCCCCCC.."),
    "bacon_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. RR..RRR..RRR.. PPRRPPPRRPPPRR RRPPRRRPPRRRPP ..RR...RR...RR YYYYYYYYYYYYYY JHJYYJHJJYYHJK KJHJJHJJHJJJHK .BBBBBBBBBBBB. ..CCCCCCCCCC..", cR="b83828", cP="ffb8a0"),
    "mushroom_burger": picture("...AAAAAAAA... ..AAWAAAWAAB.. .AAAAAWAAAAAB. .ABBBBBBBBBBB. ..QQQ...QQQ... .QWQQQ.QQWQQ.. QQQQWQQQQQQWQQ ..TTt...TTt... WWTTtWWWTTtWWW JWWWWWJWWWWJWK JJHJJWJJHWJJJK .BBBBBBBBBBBB. ..CCCCCCCCCC..", cQ="b0542c"),
    "bean_burger": picture("...NnNNNnNN... ..NNTNnNNTNn.. .NnNNNTNNnNNn. .nnnnnnnnnnnn. LGLGGLGLGGLGLG .RRRRRRRRRRRR. rRPRRRPRRRPRRr xRrxRrxxRrxRrx RrxxrRxRrxxrRx xxRrxxxRrxRrxx .WLLWWLLWLLWW. .nnnnnnnnnnnn. ..nnnnnnnnnn..", cx="5c2428", cN="b07c44"),
    "bunsik_platter": picture(".N...N........ TNTTTNTT.nnnn. tNTttNTtnWWWWn TNTTTNTTnWkWWn .N...N..n.nnn. RRRRRRRnWWWWn. RWWRPWRnWkWWn. RRRRRRRRnnnn.. rRWWWRWWRdddd. rRRRRRRRRdAAAd SrrrrrrrrrddddS SSSSSSSSSSSSSS .ssssssssssss.", cd="1c4030"),
    "onion_rings": picture("....BAAB...... ..BAAWAAAB.... .BAAB..BAWAB.. .BAB....BAAB.. .BAAB..BAAABB. ..BAABBAABAAAB .BBAAAABBAB.BA BAWAABABAAB..B AAB.BABBAAB.BA AB...BABAWABAB AAB.BABC.BAABC BBAAABCSSSBCCS SSSSSSSSSSSSSs .ssssssssssss.", cB="b87028", cA="eca848"),
    # ---- /끝2
    # ---- 떼로 다니는 것과 타마린드 ----
"anchovy_broth": picture("....EE.EE..... ...E..E..E.... .bbb..E..bbb.. bWWWbbbbbWWWb. bSYYYYYYYYYSb. bbYYNNYYYYYbb. .bSbYNNNYYbSb. .bSSbbbbbbSSb. .bSSSSSSSSSSb. .bbSSSSSSSSbb. ..bbSSSSSSbb.. ...bbbbbbbb...", cE="e8f0f8", cY="f0d080", cb="7c8ca8", cN="8c6438"),
    "anchovy_fillets": picture(".SSSSSSSSSSSS. SsbbbbbbbbbbsS SbYYYYYYYYYYbS SbYQQQQQQQNYbS SbYNPPPPPPQYbS SbYYYYYYYYYYbS SbYQQQQQQQNYbS SbYNPPPPPPQYbS SbYYYYYYYYYYbS SsbbbbbbbbbbsS .uUUUUUUUUUUu. .uUUWWWWWWUUu. .uuuuuuuuuuuu.", cb="6c7890", cY="e8b83c", cQ="a84c34", cN="6c2c20", cP="d88468"),
    "flying_fish_roe_gunkan": picture(".....yOyO..... ...OOWOOOyO... ..yOOOyOOWOOy. ..OOyOOOOOOOO. ..dOOOOyOOOOd. ..ddddddddddd. ..dgdddddddgd. ..ddddddddddd. ..dddgddddddd. ..ddddddddgdd. ...ddddddddd.. SSSSSSSSSSSSSS .ssssssssssss.", cd="1c3828", cg="2c5038", cO="ff7c1c", cy="ffb84c"),
    "sardine_sushi": picture("......aaaaa... ....aabbbbbaa. ..aabbSSSSSbba .abbSSaSSaSSbb abbSSaSSaSSPPb bSSSaSSaSSPPP. bPPPPPPPPPPwW. .WWwWWWWwWWWW. .WWWWwWWWWWwW. ..WwWWWWwWWW.. ...WWWWWWWW... SSSSSSSSSSSSSS .ssssssssssss.", ca="34506c", cb="7c9cb4", cS="d0dce8", cP="e89c94"),
    "nasi_lemak": picture("......WW...... ....WWWWWW.... ...WWwWWWwW... ..WWWWwWWWWW.. ..WwWWWWWwWW.. RrWWWWwWWWWTTT RRrWWWWWWWTWWT rRRrNNnNNTWYYT .rRgNnNNnTWYYT gGGgnNNnNNTWWT GLGGggngngGTTT gGGLGGGGLGGGGg .gggGGGLGGggg. ...gggggggg...", cN="a87440", cn="5c3418", cT="fffdf6", cW="fffaf0", cw="dcd0bc"),
    "fried_anchovies": picture("........BB..B. ..BB...BAABB.. .BAABBBAAAB.B. .BkAAAAAABB... ..BBAAABBBBB.. B...BBBBAAAABB BB.BBAAAAAAAkB .BBAAAAAABBBB. BB.BBBBBBYYYY. B.BAABB.YyWWyY .BkAAAABBYWWYy ..BBBBB.B.YYY. SSSSSSSSSSSSSS .ssssssssssss."),
    "boquerones": picture(".............. .aaaa....aaaa. abSSSaaaabSSSa aSSSSSbbaSSSSS .WWWWWW..WWWWW GyyyWyyyyyGyyy yaaaayTyyaaaay abSSSaaaabSSSa aSSSSSbbaSSSSS yWWWWWWTyWWWWW yyGyyyyyyyyGyy SSSSSSSSSSSSSS .ssssssssssss.", ca="5c7c98", cb="98b4c8", cS="e8f0f4", cy="e0cc50", cT="fff8e8"),
    "grilled_sardines": picture(".aa........... ..aabbbbbbb... ...bSkSkSkSbb. ..aabSkSkSSSkb .aa..bbbbbbbb. ......YYYY.... .aa..YyWWyY... ..aabbbbbYYb.. ...bSkSkSkSbb. ..aabSkSkSSSkb .aa..bbbbbbbb. JJJJJJJJJJJJJJ .KKKKKKKKKKKK.", ca="4c6478", cb="7c94a4", cS="c0ccd0", ck="3c2c28"),
    "stuffed_sardines": picture("..aa....aa.... .aaaa..aaaa... ..aa....aa..aa .aTBTa.aTBT.aa aTBGTaaTBGTaTB aBTTBaaBTTBaBG aSBTSaaSBTSaTT .aSSa..aSSa.aS ..aa....aa...a OOOO..OOOO.... OyWyO.OyWyO.GG .OOO...OOO.GGg SSSSSSSSSSSSSS .ssssssssssss.", ca="4c6c84", cS="c4d4dc"),
    "grilled_gizzard_shad": picture("yy.....mmm.... .yyy.mmMMMmm.. ..yymMMkMMkMm. ..yyMMkMMkMMMm ..yyMkMMkMMkMm ..yyTTTkTTkTTm ..yyTTkTTkTTm. .yyy.TTTTTTm.. yy.....mmm.... .............. GGgGGGgGGGgGGG JJJJJJJJJJJJJJ .KKKKKKKKKKKK.", cm="6c5830", cM="b08c4c", cT="f0dca8", cy="e0b040", ck="4c2c18"),
    "grilled_saury": picture("...........aa. ..........aa.. .......bbba... .....bbSkSbaa. ....bSSkSSb..a ..bbSkSSkSb... .bSSkSSkSb.... akSSSSkSb..... yaSSSbbb..WWW. .aaab....WWwWW ........WWWWWw SSSSSSSSwWWnWW .ssssssssssss.", ca="243c74", cb="4c6ca8", cS="c8d4e0", ck="3c2820", cy="f0c840"),
    "gwamegi": picture("....qQ..qQ.... ...qQQNqQQN... ...qQNQqQNQ... ..qQQNqQQNq... ..qQNQqQNQq.gG .qQQNqQQNq.gGg .qQNQqQNQq.GgG .bbbb.bbbbgGgg rRr..W..GGgGgG RRRr.WWW.gGgg. SSSSSSSSSSSSSS .ssssssssssss.", cQ="a04024", cq="5c1c14", cN="d87850", cb="98b0c0"),
    "krill_croquettes": picture("...BBBBB...... ..BAABAAB..... .BABAAABAB.... .BAABAABAABBB. .BABAABABBAAPB ..BBBBBBBAPPRP ..BBABB.BPRPPB .BABAABBBAPPRB BAABAABABBPPB. BABAABAAB.BB.. .BAABABB.LGLG. ..BBBBB.LGGLGG SSSSSSSSSSSSSS .ssssssssssss.", cP="ffc8b4", cR="f06c5c"),
    "kakiage": picture("....BB..BB.... ..BBOABBAPBB.. .BAOBAAPPABAB. BBABAPPBAOOAB. BAVABPABOABABB .BAVBAAOABPPAB BBABOOABAVAPBB BAPPABAVABAAB. .BAPABOOABABBB BBBABAAOBABAB. ..BBBABBBABB.. ....BB..BB.... SSSSSSSSSSSSSS .ssssssssssss.", cP="ff9484", cV="f4d8e0"),
    "tamarind_fish": picture("QQ.....QQQ.... .QQ..QQNNNQQ.. .QNQQNNNQNNNQ. ..QNNNQNNQNNkQ .QNQQNNNQNNNNQ QQ.HQNNNNNNQQ. Q.HHHHHRHHHHH. .HHRHHHHHGHHHH HHHHGHHTHHHRHH .HHHHHHHHHHHH. SSSSSSSSSSSSSS .ssssssssssss.", cH="6c2810", cN="e89c4c", cQ="b8602c", cT="f8e8c8"),
    "salisbury_steak": picture("...HHHHHHH.... ..HQQQJQQQHH.. .HQJQQQQJQQQH. .HQQTTTQQQJQH. HJKTttTKKKQQJH HKKKTTKTTTKKJH HKKKKKTttTKKKH .KKHHKKTTKKKK. ..KKKKKKKKKK.. .GLGKKKK.YYYY. GLGGLK..YWYYyY SSSSSSSSSSSSSS .ssssssssssss.", cH="6c3c20", cQ="a86838", cK="4c2410", cT="fff0d0", ct="c8a070"),
    "flying_fish_roe_omelet": picture("....YYYYYYY... ..YYWYYYYYYY.. .YYYYYYYYYYYYy .YyyyyyyyyyYyy YyYYYYYYYYyYyy YyYOoOGOOYyYyy YyYoOWOoOYyYyy YyYOOoOOoYyYy. YyYYYYYYYYyyy. .yyyyyyyyyy... .OoO...OOoO... SSSSSSSSSSSSSS .ssssssssssss.", cO="ff7c1c", co="ffa844"),
    "bagna_cauda": picture(".G...G...OO... .LG.LG..OO.... ..LGLG.OOo.... CCLCCCCOOCCCC. CyyLyNyyyOyyC. CyYyyNNyyyYyC. .CyyNNyyyyyC.. .CCCCCCCCCCC.. ..DDDDDDDDD... ....r.R.r..... ...DrRYRrD.... ..DD.rRr.DD... .DDDDDDDDDDD..", cy="c09838", cY="f0d870", cN="6c4020", cC="d07440", cD="84401c", cR="ff9030", cr="e84c1c"),
    "janssons_temptation": picture("...AAYAAAYA... ..YAWYABWYAAY. .AWYABYWAYBWA. AYWAYNNYAWYAYA ABYWNNYAYWNNYB ESSSSSSSSSSSSE EEUUEEUUEEUUEE .EUUEEUUEEUUE. .EEEEEEEEEEEE. ..eeeeeeeeee..", cW="fff4c8", cY="ffdc7c", cN="7c4030", cE="e8ecf4", ce="98a4b8", cU="4874c4", cS="fffdf6"),
    "welsh_rarebit": picture("......CYYC.... ....CYYYWYC... ..CYYYQYYYYC.. .YYYYYYYQWYYC. .CYYYYJJYYQYY. .CCYYYYJJYWCC. .BYCYYYYYYCYY. ..YYCYYYCYBcy. ...BCCCBYcy... ....BYYyc..... .....Yc.......", cC="b46c30", cc="7c4218", cB="cc8a40", cY="ffc434", cy="e09c20", cW="fff0a0", cQ="d8782c", cJ="7c3c18"),
    "anchovy_toast": picture("......CTTC.... ....CTrGRSC... ..CTRrRSGaTC.. .TRRrSaarRRSC. .CTSSaRrRSaaT. .BCaRRGGSaTTC. .cBCTSSaRTCBB. ..cBCaaTCBBcc. ...cBCCBBcc... ....cBBcc..... .....cc.......", cC="b46c30", cc="7c4218", cT="f8dca4", cB="cc8a40", cR="f0483c", cr="c42820", cS="e8b0a0", ca="7c3c30", cG="8cac34"),
    "sardine_banh_mi": picture(".........NNN.. .......NNATNN. .....NNATAANN. ...NNATAANNGG. ..NAATANNGaSa. .NATANNGLaSSaR NAANNGGaSSaRRO NNNGLaSSaRROON NGGaSSaRROONNn .aSSaRROONNnn. .aaRROONNnn... ..OOONNnn..... ...nnnn.......", ca="4c6c84", cS="c0d0dc", cN="d89040"),
    "pani_puri": picture("...BBB........ ..BABBB..BBB.. .BAGGGB.BABBB. .BGgLgB.BGGGGB .BAGGBB.BgLgGB ..BBBB..BAGGB. ....BBB.BBBB.. ...BABBB...... ..BAHHHBB.kkk. ..BHQHHHBkQHHk ..BAAHHBBkHHHk ...BBBBB..kkk. SSSSSSSSSSSSSS .ssssssssssss.", cH="7c3414", cQ="b86030", cG="6cac34", cg="3c7c24", cL="c0e070", ck="d8a840"),
    "anchovy_pizza": picture("BBAAAAAAAAAABB CBBBBBBBBBBBBC .RYYaaaaYYRYY. .YYaSSSSaYYkk. ..YYYYYYYYkkY. ..RkkYYRYYYY.. ...kkYaaaaY... ...YYaSSSSa... ....YYYYRY.... ....RYkkYY.... .....YkkR..... .....YYYY..... ......YY......", ca="7c3c30", cS="d89484", cY="ffc83c", ck="342c3c"),
    "pissaladiere": picture("BBBBBBBBBBBBBB BaNNkNNaTNkNNB BNaNTNaNaNNTaB BNNaNaNTNaNaNB BkNTaNNkNNaNNB BNNaNaTNNaNaNB BNaNNNaNaTNNaB BaNNkTNaNNkNTB BTaNNNaNaNNNaB BNNaTaNNNaNaNB BkNNaNNkNNaNNB CCCCCCCCCCCCCC", ca="7c3828", cN="e8b050", cT="f8d88c", ck="2c2434", cB="c88438"),
    "tamarind_candy": picture("..W........... .WWW..HHH..... .WWWWHQHHHWWW. ..WWHQQHRHWWWW .WWWHHHHHHHWW. .WW.JHRHHHJ.W. .....JJJJJ.... W......W...... WW.HHH.WW..... WWHQHHHWWHHH.. WWHHRHHWHQHHH. WW.JJJ.WHHHRH. W......W.JJJ..", cH="843c1c", cQ="c07040", cJ="4c1c0c", cR="f04c30", cW="f8dc7c"),
    # ---- /끝3
    # ---- 중화 요리 ----
    "menbosha": picture("..AABAAABAA... .ABAAABAAABC.. .BBBBBBBBBCC.. .PFPPIPPFPPp.. .PPIPPFPPIPp.. .CBBCBBBCBBD.. ....AABAAABAA. ...ABAAABAAABC ...BBBBBBBBBCC ...PFPPIPPFPPp ...PPIPPFPPIPp ...CBBCBBBCBBD", cI="ffe8e2", cF="ff7c50", cP="ffb09c", cp="d8745c"),
    "tanghulu": picture(".............N .........RRRN. ........RWWRr. ........RWRRr. ......LLLRRRr. .....LWWLlrr.. .....LWLLl.... ...RRRLLLl.... ..RWWRrll..... ..RWRRr....... ..RRRRr....... ..Nrrr........ .N............ N.............", cL="c4ec6c", cl="6ca030", cN="c89858"),
    "lamb_skewers": picture(".hAhhhA.hQh... shhQQhhsAhhsS. .jjjjjj.jjj... .............. ..hAhhhA.hQh.. .shhQQhhsAhhsS ..jjjjjj.jjj.. .............. .hAhhhA.hQh... shhQQhhsAhhsS. .jjjjjj.jjj... ..............", ch="b06838", cj="6c3418", cQ="e83c20", cA="f0c070", cs="a8b4c4", cS="eef2f8"),
    "char_siu": picture(".........QRRR. ......QRRRPTPR ...QRRRPTPRPPR ..QPPTPRPPRPTr ..RPTPPRPTrPPr ..RPPPTrPPrTPr ..RTPPPrTPrrr. G.GPPTPrrr.... SGgrrrrSSSSSSS SSSSSSSSSSSSSS .ssssssssssss.", cR="cc2c1c", cr="7c1410", cQ="ff7448", cP="e8a484", cT="f8d0b0"),
    "char_siu_bao": picture("....WWW.WWW... ...WWWRRRWWW.. ..WWWRrRQRWWW. .WWWRRQRRrRWWw .WWWWRRrRRWWWw WWWWWWRRRWWWWw WWWwWWWRWWwWWw WWWWwWWWWwWWww .WWWWWWWWWWww. ..wwwwwwwwww.. TTTTTTTTTTTTTT .tttttttttttt.", cR="c8301c", cr="7c1810", cQ="f07838"),
    "cheung_fun": picture("..WWWWWWWWWWW. .WPPIPPPIPPWWv .WWPPPIPPPIWWv ..vvvvvvvvvvv. WWWWWWWWWWWWv. WPPPIPPPIPPWWv WWPIPPPIPPPWWv .vvvvvvvvvvvv. HHGHHgHHHGHHHH SHHHHHGHHHHgHS .SSSSSSSSSSSS. ..ssssssssss..", cI="ffd4c4", cP="ff9474", cH="7c3c18", cv="b4a894"),
    "shaomai": picture(".OOyO....OOyO. YPOOPY..YPOOPY YYPPYY..YYPPYY YyYYyOOyOyYYyY YyYyYPOOPYYyYy yYyYYYPPYYyYyy .yyyYyYYyYyyy. ....YyYyYy.... ....yYyYyy.... NNNNNyyyyNNNNN nnnnnnnnnnnnnn NnNNnNNnNNnNNn nnnnnnnnnnnnnn", cY="fff0a8", cy="dcb458", cO="ff7c24", cP="f0a88c"),
    "zongzi": picture("......TT...... .....TZTT..... ....TTNTZt.... ....ZTTTTt.... ...TTNNTTZt... G.TZTNNTTTt.g. GGGTTTZTTtggg. GLGGGTTtggmgg. .GLGGGggggmgg. .GGLWWWWWWWgg. GGGGLGWWggmmgg GGGGGLGgggggmg .GGGGGGgggggg.", cG="5c9c38", cg="346c24", cL="8cc458", cm="244c18", cT="f0d8a0", cZ="d0a868", ct="b88c50", cN="8c4820", cW="fffae0"),
    "sichuan_hot_pot": picture(".....SSSS..... ...SSRRRsSs... ..SRRRssWWWs.. .SRRRrWWWWWWs. SSRORsWWWGLWss SRkrRsWWWWLWWs SRRRrRssWWWWWs SRRRRRRRwWQWWs SSROORRRsWWWss .SRRGRRRQQWWs. ..sRRRssWWWs.. ...sssWWWss... .....ssss.....", cR="d82010", cr="8c0c08", cO="ff8c34", cW="fff0d0", cw="e8d0a0", cS="d4dce8", cs="7c889c", cQ="b4784c", ck="4c0c08"),
    "jianbing": picture(".GLGBGLGBBGLG. gLBBLGBBLGBBLg YYyYYYWYYYyYYY TTTTTTTTTTTTtH TYYYTTGTTTtHHT TTYYTTTTtHHTTt TGTTTTtHHTTYYt TTTTtHHTTGTYYt TTtHHTTTTTTTWW TtHTTYYTTWWWWw WWWWTTYWWWWwwW UUUUUWWwwwWUUU WWWWWWWWWUUUWw .wwwwwwwwwwww.", cT="ecc07c", ct="b8803c", cB="b86c2c", cH="8c4420", cU="4c84c8"),
    "roujiamo": picture("....TTTTTT.... ..TTBTTTTBTT.. .TTTTCBTTTTTT. .TBTTTTTBBTTt. hhTTTTTTTTTthj jhGhAhhjhGhhAj hhjhhGhhAhjhhj .jhAhhjhhGhjh. BTTjhjTTjhTTTt TTBTTTTTTTTBTt .tTTTTCBTTTTt. ..tttttttttt..", ch="a8582c", cj="6c3014", cA="e0985c", cT="f8e4bc", ct="c8a068", cB="d8a860", cC="b87838", cG="5cb434"),
    "tangyuan": picture("....WWWW...... ...WWWWWw.WW.. ..WWWWWWwWWWW. .WWwWWWwWWKKWw WWWWwwwWWKKKKw WWWWWfWWWwKKKk SwwwwfFwwwfKkS SSfFffffFfffSS UUUUUUUUUUUUUU UcUUUUUUUUUUUu .UUUUUUUUUUUu. ..uUUUUUUUuu.. ....uuuuuu....", cf="f0cc78", cF="fff0b8", cw="d0c8bc", cK="2c2024", ck="54444c"),
    # ---- /끝4
    # ---- 적은 나라 채우기 ----
    "smorrebrod": picture(".......YY..... .....YYhIY.... ...YYhPPhPY... ..YIPhIPhLLY.. YYhIVVIPLGGLY. KYYVWWVPLGGLY. JKYVIPVIPLLJJ. nJKYVVhIYJJKK. .nJKYPLLJKKnn. ..nJKYLGKnn... ...nJJKKn..... ....nKnn...... .....n........", cn="2c180c", cK="5c3a20", cJ="805430", cY="fff0a8", ch="8c3c30", cP="d87464", cI="f8b0a4", cL="d0f080", cG="78ac3c", cV="b058bc", cW="fcf0fc"),
    "semla": picture("......TT...... ....ATWTTA.... ..AATTTWTTAA.. .BATTWTTTTTAB. ..WWwWWWWwWW.. .WWWWwWWWWWWW. WWwWWWWWwWWWWw .WWWWwWWWWWWw. BAAWWAAAWWAABC BAAAAAAAAAAABC BBAAAAAAAAABBC .CBBBBBBBBBCC. ..CCCCCCCCCC..", cT="fff4dc", cA="e8a850", cB="c88038", cC="945420"),
    "aebleskiver": picture(".....W.W.W.... .....AWAWB.... ....AAABBBB... ....RARRBBC... .WAWRRPRrAWAW. .AWABRrBrAAWBB .WAWBBBCAAWBWB AABBBBC.ABBBBC .BBBBCC.BBBBCC .BBBCCC.BBBCCC SSSSSSSSSSSSSS SSSSSSSSSSSSSS .ssssssssssss.", cA="f4c070", cB="d08c3c", cC="8c5020", cR="d02848", cr="8c1430"),
    "toast_skagen": picture("......GTGC.... ....CTWGWTC... ..CTWWWWFoFC.. .TWWFoFFFoFFC. .CTFFoFFWWWoT. .BCFWWWRWWFFC. .cBRTWFFWTCBB. ..cBCGWGCBBcc. ...cBCGBBcc... ....cBBcc..... .....cc.......", cC="b46c30", cc="7c4218", cT="f8dca4", cB="cc8a40", cW="fffaf0", co="e8643c", cF="ff9468", cR="e03428", cG="4ca438"),
    "karelian_pasty": picture(".....DHDH..... ...HDHDHDHD... .DHNWWwWWWNDH. .HNWWWYYWwWND. HDWWWwYYWWWWHD DNWWWWWWwWWWNH HNWBwWWWWWWwND DHWWWWWwWBWWDH .DNwWBWWWWwNH. .HDNWWwWWWNHD. ...DHDHDHDH... .....HDHD.....", cD="6c4020", cH="a06c38", cN="d8b070", cW="fff8e4", cw="e8d8b0", cB="d8a050", cY="ffe060"),
    "princess_cake": picture("......PP...... .....PpPP..... .....PPpP..... ...GGGpPLGG... ..GGWGGGGGWG.. .GGWGGGGGGGGG. .GWGGGGGGGGGg. GGGGGGGGGGWGgg GGGGGGGGGGGggg GGGGGGGGGGgggg PWPWPWPWPWPWPW SSSSSSSSSSSSSS .ssssssssssss.", cG="a4d468", cg="74a440", cL="58943c", cW="d8f4b0", cP="ff94b8", cp="d84c80"),
    "nasi_kuning": picture("......YY...... .....YYYy..... .....YYYy..... ....YWYYyy.... ....YYYYYy.... ...YYYWYYyy... ...YYYYYYYy... ..YYWYYYWYyy.. R.YYYYYYYYyyEE RRYYYYWYYYyEWE LGgLGGLGgLEEEL GLGGgLGGLGGLGg .gGGGgGGGgGGg.", cY="ffd838", cy="d8a01c", cW="fff0a0", cE="fff8e8", cR="e83c28", cL="8cd050", cG="5ca83c", cg="3c7828"),
    "fried_tempeh": picture("..AAAAAAAAA... .ATTATTATTAB.. .ATATTATTAAB.. .AATTATTATAB.. ..BBBBBBBBBC.. ...AAAAAAAAAA. ..ATTATTATTAAB ..AATTATTATTAB ..ATATTATTATAB ...BBBBBBBBBBC .AAAAAAAAA.CC. ATTATTATTAB... AATTATTATAB... .BBBBBBBBBC...", cA="d8923c", cT="f8dc9c", cB="a86424", cC="7c4418"),
    "martabak": picture("...AAAAABAA... ..AABAAAAAABA. .ABAAAABAAAAAC .AAAABAAAABACC BCBCBCBCBCBCGC hGhYhGhhYhGYhC YhhGhYGhhYhhGC CBCBCBCBCBCBC. ..AABAAAABAAA. .ABAAAABAAABAC BCBCBCBCBCBCBC GhYhGhhYGhYhhC hhGhYhGhhhGhYC CBCBCBCBCBCBC.", ch="8c4c28", cG="6cc040", cY="ffdc50", cA="f0bc60", cB="cc8834", cC="8c5420"),
    "klepon": picture(".......W...... .....WLLWG.... ....LLWGGGW... ....WLGGWGg... ..WLLGWGGgLL.. .LLLWGGWLLLWGG .LWGGWGgLWGGWG WLGWGGg.LGWGGg .WGGGgg.WGGGWg .GGWggg.GGWggg MMMMMMMMMMMMMM DDDDDDDDDDDDDD .dddddddddddd.", cW="fffdf0", cL="8ce060", cG="4cb43c", cg="2c7c2c", cM="c89850", cD="a87434", cd="704818"),
    "dadar_gulung": picture("....GGGGGGGGG. ..GGLLLLLLLGGg .JNJGLLLLLGGGg JNJNJGGGGGGGgg NJNJNGGGGGggg. .JNJJgggggg... ...GGGGGGGGGG. ..GGLLLLLLLGGg .JNJGLLLLLGGGg JNJNJGGGGGGGgg NJNJNGGGGGggg. .JNJJggggggg.. SSSSSSSSSSSSSS .ssssssssssss.", cG="6cbc48", cg="3c8030", cL="a8e070", cJ="a86830", cN="f0d098"),
    "cendol": picture("......WW...... ....WWWWWW.... ..WWDDWWGWWW.. .WGWWDDWWGGWW. WWGGWWDDWWWGWW WGWWGWWDWGGWGW EGGWWGGDWWGGWE EEWGGWWWGGWWEE FFEEEEEEEEEEFF FFFFFFFFFFFFFF .FFFFFFFFFFFF. ..ffffffffff.. ....ffffff....", cW="fbfaf4", cG="58b03c", cD="8c4418", cE="ffe8d8", cF="d86848", cf="943820"),
    "lechon": picture("....QQQQQQQQ.. ..QFQQQQQFQQq. .QFQQQQQQQQQqq .IIIIQQQFQQQqq IPPPPIQQQQQQqq PIIIPPIQQFQQqq PIGPIPIQQQQqqq PIPIIPIQQQQqqq IPPPPPIqqqqqq. .IIIIIqqqqqq.. GLGgGLGGgLGGLG SSSSSSSSSSSSSS .ssssssssssss.", cQ="c4541c", cF="ffa050", cq="7c2c10", cI="ffe4cc", cP="e89c80", cG="5cb03c", cL="94d85c", cg="34782c"),
    "turon": picture("..........BA.. .TT.....BABAC. TYYT...BABAAC. TYYTT.ABAACC.. .TTABABAAC.... ..BABAACC..... .BABACC..BA... .ACCC..BABAC.. .TT..BABAACC.. TYYTABAACC.... TYYTTAACC..... .TTCCCC....... SSSSSSSSSSSSSS .ssssssssssss.", cT="f8e8a8", cY="ffd040", cA="f0a840", cB="c87420", cC="8c4814"),
    "puto": picture("....VVYYV..... ...VXVVYVv.... ...VVVVVVv.... ...VVVVVvv.... ....NvNvN..... .WWYYWNNGGYYG. WEWWYWwGLGGYGg WWWWWWwGGGGGGg WWWWWwwGGGGGgg .NwNwN..NgNgN. .NNNNN..NNNNN. SSSSSSSSSSSSSS .ssssssssssss.", cW="fffaf0", cw="d8ccb8", cE="ffffff", cV="b48cd8", cv="7c54a4", cX="dcc0f4", cG="b8e090", cg="80b058", cL="dcf8c0", cY="ffb42c", cN="c8a878"),
    "jamaican_patty": picture("....YYYYYY.... ..YYFYYYYFYY.. .YYYYFYYYYYYy. .YFYYYYYFYYYYy YYYYFYYYYYFYYy YYYYYYYYFYYhhy YFYYYFYYYYhGhh YYYYYYYYYhhRhh yYyYyYyYyYhhhy oyoyoyoyoyoyo. .o.o.o.o.o.o..", cY="ffb828", cF="ffdc70", cy="d88414", co="a85c10", ch="7c3c1c", cG="58b03c", cR="e84030"),
    "cuban_sandwich": picture(".........B.... .......DTAB... ......TADAAA.. ....DAAAADAAA. ..TAADDAAADAB. BDDAAADDAAABy. BBDDAAADDBByp. YBBDDAABByypG. PYBBDBByyppgj. gPYBByyppGgjC. hGPYyppggjjC.. BhGPpgGjjCC... .BhggjjCC..... ..BhjCC.......", cC="b46c30", cT="f8dca4", cA="f0bc6c", cB="cc8a40", cD="8c5020", cY="ffdc50", cy="d8a828", cP="ff9c98", cp="d06868", cG="b0d850", cg="6c9830", ch="c88860", cj="8c5430"),
    "rum_cake": picture(".....WWWW..... ...WWWEEWWW... ..WWEDKKDEWW.. .WWWWEEEEWWWW. .WWAWWWWWWAWW. AWAAWWAAWWAAWB AWABAWABAWABAB AABBAWABAAABBC AABCAAABAABCBC BABCBABBCABCBC .CBCCBBCCBCCC. SSSSSSSSSSSSSS .ssssssssssss.", cW="fff4dc", cE="e0c890", cD="8c5020", cK="4c2810", cA="dc9840", cB="b06c28", cC="7c4418"),
    "gyros": picture("..hHRRhHGG.... .hHhRRWhHGLG.. .HhWWhHhWWGhH. TTHhWhRRhWhHTT TFTThHRhHhTTFt TTTFTTTTTTFTTt .TTTTTFTTTTTt. .WWTTTTTTFTWW. ..WWWTTTTWWWw. ..WUWWWWWUWWw. ...WWUWWUWWw.. ...WWWWWWWww.. ....WUWWUww... ....wwwwww....", ch="a85c30", cH="d08c50", cR="f04438", cG="5cb83c", cL="98dc60", cT="f4d8a0", cF="d09c58", ct="c09050", cU="5c8cd0"),
    "lahmacun": picture(".....AAAACC... ..ACARrQQrAA.. ..AQrRRGRGrA.. .AhGRGQQGRRhA. AAQrGRhRRrQQAA AhRRrQQrRRhRRA AQrRRGRGrGQGRA CRRrQQGRRhGRrA AAGRGRRrQQrRAA .ArGQrRRhRRrA. ..AhRRGQGrRAYY ..AAARRGRRAYWY .....AAAAA.YYY", cA="f0c478", cC="9c6028", cR="c44c24", cr="98341c", cQ="e07038", ch="8c4824", cY="ffe450", cG="5cb03c"),
    "turkish_delight": picture(".....WPWPW.... ....PWPWPp.... ....WPPWpp.... ....PPGPpp.... ....PGPPp..... .WYWYWPPWRWRW. YWYWYy.RWRWRr. WYYWyy.WRRWrr. YYGYyy.RRGRrr. YGYYy..RGRRr.. YYYY...RRRR... SSSSSSSSSSSSSS .ssssssssssss.", cP="ffa8c4", cp="d8708c", cY="ffe49c", cy="d8ac54", cR="e85878", cr="a82c4c", cG="78b840", cW="fffafc"),
    "kaya_toast": picture("......CTTC.... ....CTTBTTC... ..CTTBBAATTC.. .TTABAAABBTTC. .CTAAABBAAATT. .CCTBBAAABATC. .GCCTAABATCCC. .YGCCTATCCCGG. .BYGCCCCCGGYY. ..BYGCCGGYYCC. ...BYGGYYCC... ....BYYCC..... .....BC.......", cC="b46c30", cT="f8dca4", cA="f0bc6c", cB="cc8a40", cG="8cc83c", cY="ffec60"),
    "roti_canai": picture("....BBBB...... ..BBDDDBB..... .BDBBBBDDB.... .BBAABABDBB... BDBADDBABDB... BABBABBABDB... .ABDBAABDBB... .BABDBBSSSSSSS ..BABBBSOOYOOS ...BBBBSOYOOOS .......sSOOOSs ........sssss. ..............", cD="b87430", cB="e0a85c", cA="fbe0a4", cO="d87818", cY="f8b83c", cS="f0f4fc", cs="98a4bc"),
    "jerk_chicken": picture("......RRQ..... ....RRQQRRr... ...RQKRRKRRr.. ..RRKRRKRRKRr. ..RKRRKRRKRrr. ..RRRKRRKRRrr. ...rRRRRRrrr.. .GG.rrrrrW.... GLWg....WWW... LWLLg....wW.Y. gLWLg.LG...YWY .ggg.LGgG..YYY SSSSSSSSSSSSSS .ssssssssssss.", cR="b0541c", cQ="e88c3c", cr="6c2c10", cK="2c140c", cG="54a83c", cL="b8e878", cg="34782c", cW="fffdf0", cw="d0c8b8", cY="ffe050"),
    "cha_ca": picture(".....G..g.G... ..G.gG.GgG.g.. .gGYYYGgYYYYg. ..YYFYYGYFYYYy GgYFYYyGYYYFyy .GyYYyyGgyyyy. gGGyyGgGgGGgG. DGgYYYYGGgGDD. DDYYFYYYgGDDDn DDYFYYYyGDDDnn .DyyyyyDDDDD.. ..DDDDDDDDD... ...dddddd.....", cY="f8b820", cF="ffe470", cy="b87410", cG="5cb83c", cg="348028", cD="4c5460", cd="282e38", cn="8c5a2a"),
    "com_tam": picture("...hhhhh...... ..hKhhKhhWWW.. .hhKhhKhhWWWWW .hhhKhhKWWYYWW .jhhKhhKWYYYYW ..jjhhhjWWYYWW .WWjjjjWWWWWW. WWwWWWWWGGgWWW WWWWwWGLLLLgwW SWWWWGLWLWLgWS SSWWWgLLWLLgSS .SSSSSgggSSSS. ..ssssssssss..", ch="c06c30", cK="5c2c14", cj="7c3c18", cY="ffb828", cG="4c9c34", cL="c8f090", cg="387828", cw="dcd4c4", cW="fffdf6", cS="7ca0dc", cs="4468a4"),
    # ---- /끝5
    # ---- 해초로 만든 것 ----
    "musubi": picture(".WWWWWWWWWWWW. WPPPPddddPPPPw WPhhhddddhhhPw hhhhhddddhhhhj jjjjjddddjjjjj WWWWWddddWWWWw WWwWWddddWwWWw WWWWWddddWWWWw WwWWWddddWWWww WWWWWddddWWwWw .wwwwddddwwww.", cd="1c3828", ch="e87c6c", cj="a84434", cP="ffb0a0"),
    "roasted_laver": picture("..dddddddddd.. .dGdddddGddddd ddddGddddddddd dddddddGddddGd gggggggggggggg .dGddddddGddd. dddddGddddddGd gggggggggggggg .ddddGdddddGd. dGddddddGddddd gggggggggggggg SSSSSSSSSSSSSS .ssssssssssss.", cd="1c3c28", cG="4c8c54", cg="0c1c14"),
    "isobeyaki": picture("...WWWWWWWW... ..WWAAWWAAWWW. .WWBBAWWBBAWWw .WWWWWWWWWWWWw dddddddddddddd dGddddGdddddGd dddddddddddddd .WWWWWWWWWWWWw .WAAWWWAABWWWw .WBBWWWBBAWWww ..wwwwwwwwwww.", cd="1c3828", cG="3c7048"),
    "laverbread": picture("....ddgddd.... ..dgddddgddg.. .dddgdddddddd. .gdddddgddgdd. .ddTdddddddTd. AAAAdgdddAAAAB ABBAAAAAAABBAB AAAAAAAAAAAAAB BAABAAAABAAABC .BBBBBBBBBBBC. ..CCCCCCCCCC..", cd="1c4430", cg="3c7c4c"),
    "seaweed_soda_bread": picture("....BBWWBB.... ..BBgBCCBBgB.. .BgBBBCCBBBBB. BBBBgBCCBBgBBC BWCCCCCCCCCCWC BBCCCCCCCCCCBC BBgBBBCCBgBBBC BBBBBgCCBBBBgC CBgBBBCCBBgBCC .CBBBgCCBBBCC. ..CCBBWWBCCC.. ....CCCCCC....", cB="d8a45c"),
    "laver_crackers": picture("....BABABB.... ..BAABABAABB.. .BABAABAABABB. .dddddddddddd. .dGddddGddddd. .dddddddddddd. BABABBAABABAAB ABAABABABAABAB dddddddddddddd dGddddddGddddd dddddddddddddd BABAABABAABABC .BBABBABBABCC. ..CCCCCCCCCC..", cd="1c3828", cG="3c7048"),
    "yanggaeng": picture("....RRRRRRRRR. ...RPPRRRRRRrx ..RRRRRRRRRrxx .RRRRRRRRRrxxx rrrrrrrrrxxxx. rrrrrrrrrxxx.. rrrrrrrrrxx... xxxxxxxxxx.... SSSSSSSSSSSSS. .sssssssssss..", cR="8c3440", cP="d88890", cr="601c2c", cx="3c0c1c"),
    "chestnut_yanggaeng": picture("....RRYYRRRRR. ...RRYYYRRRRrx ..RRRRRRRYYrxx .RRRRRRRRYrxxx rYYyrrrYyxxxx. rYYyrrrrrxxx.. ryyrrYYyrxx... rrrrryyrrx.... SSSSSSSSSSSSS. .sssssssssss..", cR="9c5a3c", cr="6c3420", cx="44180c", cY="ffe07c", cy="d8a030"),
    "berry_jelly": picture("....RRRRRR.... ...RPPRRRRr... ..RPPRRRRRRr.. ..RPRuURRRRr.. ..RRRUURRppr.. .RRRRRRRRPpRr. .RRrrRRRRRRRr. .RrPprRuURRRr. .RRppRRUURRrr. .rrrrrrrrrrrr. SSSSSSSSSSSSSS .ssssssssssss.", cR="e03050", cr="a01838", cP="ffb0c0"),
    "coconut_agar": picture("......WWWWWWW. .....WWWWWWWwv ....WWWWWWWwvv ...WWWWWWWwvvl WWWWWWWWWwvvll wwwwwwwwwvvlll LLLLLLLLLvlll. LGLLLLLGLlll.. LLLLGLLLLll... WWWWWWWWWl.... GGGGGGGGGGGGG. .ggggggggggg..", cL="b8ecc8", cG="90dca8", cl="68b488"),
    "carrageen_pudding": picture(".....yYYy..... ...WYYYYYYw... ..WWYyWWYYWw.. ..WWyWWWWyWw.. .WWWWWWWWWWWw. .WWWWWWWWWWWw. .WwWWWWWWWwWv. .wwwwwwwwwwwv. SRSSSSSSSSSRSS RrRSSSSSSSRrRs .ssssssssssss.", cR="c03848", cr="7c1c30"),
}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4))


def darker(color, amount):
    return tuple(round(value * amount) for value in color)


def draw(dish_id):
    rows, stamps, at, own = PICTURES[dish_id]
    rows = rows.split()
    width = max(map(len, rows))
    left, top = at or ((16 - width) // 2, min(15 - len(rows), (17 - len(rows)) // 2 + 1))
    colors = {**PALETTE, **own}
    cells = {(left + x, top + y): rgb(colors[char]) for y, row in enumerate(rows) for x, char in enumerate(row) if char != "."}
    for name, sx, sy in stamps:
        stamp = {(sx + x, sy + y): rgb(PALETTE[char] if name != "chip" else colors[char]) for y, row in enumerate(STAMPS[name].split()) for x, char in enumerate(row) if char != "."}
        # 재료 둘레를 어둡게 해서 바탕과 떼어 놓는다
        for x, y in stamp:
            for near in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if near in cells and near not in stamp:
                    cells[near] = darker(cells[near], 0.55)
        cells.update(stamp)
    return outlined(cells)


def bowl(spec, toppings):
    return outlined(dish_bowls.serve(spec, toppings, PALETTE))


def drink(spec, toppings):
    return outlined(dish_drinks.pour(spec, toppings, PALETTE, STAMPS))


def outlined(cells):
    """칸을 찍고 둘레에 어두운 테두리를 두른다."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if (x, y) in cells:
                image.putpixel((x, y), (*cells[x, y], 255))
                continue
            near = [cells[cell] for cell in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if cell in cells]
            if near:
                image.putpixel((x, y), (*darker(min(near, key=sum), 0.36), 255))
    return image
