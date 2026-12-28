"""그릇에 담는 요리의 그림: 국, 덮밥, 면, 볶음.

"그릇 담는법 색" 위에 대표 재료를 크게 얹는다. 재료는 그릇 테두리 위로 솟아서 윤곽도 요리마다 달라진다.
색 글자는 dish_pixels.PALETTE와 아래 MORE에 있다.
"""
MORE = {
    "I": "ffe8e2", "i": "d8a4a0", "E": "c4506c", "e": "7c2844", "F": "ff8c60", "f": "d45c34", "X": "5c5450", "Z": "f0e4c0", "z": "c8b48c",
    "a": "4c6c84", "b": "a4c0d0", "h": "cc8454", "j": "94502c", "d": "1c3828",
}

STAMPS = {
    # 바다와 강
    "crab": "RR....RR R.R..R.R .RRRRRR. RRkRRkRR RRRRRRRR R.rrrr.R", "browncrab": "nn....nn n.n..n.n .nNNNNn. NNkNNkNN nNNNNNNn N.nnnn.N", "crableg": "RR.... .RR... ..RWR. ...RRr ....Rr", "claw": "..RR.. .RRRR. RRR.R. RRRRR. .RRrr. ..Rr.. ..Rr..", "crayfish": "R....R RR..RR .RRRR. .rRRr. .RRRR. ..rr.. .RrrR.",
    "prawn": ".oFo.. FTFTF. o..FFo ..TFf. ..RR..", "bigprawn": "RR.... rRBB.. .BAAB. .BAAAB ..BAAB ...BB.",
    "clam": ".tTTt. TtTtTt tTtTtT zOOOOz .zTTz.", "mussel": ".kkkk. kOOOOk kOOOkk .kkkk.", "oyster": ".XXXX. XWWwsX XWSSwX XwwwXX .XXXX.", "cockle": ".QNQ. QWQWQ NQNQN .QRQ.", "smallclam": ".XsX. XsXsX sXsXs .ww.", "scallop": ".BAB. BWWWB AWWWA BWWWv .vvv.",
    "abalone": ".XXXX. XyTTyX XTTTTX XyTTyX .XXXX.", "snail": ".NNn.. NDDNn. NDNDnn NDDNNn .NNnnn ..nnn.", "conch": "...QN. ..QNNQ .QNTTQ QNTTQ. .QQQ..",
    "squid": "..II.. .IIII. .IIIi. .IIIi. .IkIk. I.I.I.", "squidring": ".III. IIiII Ii.iI IIiII .III.", "friedring": ".ABA. AB.BA B...B AB.BC .BCB.", "tentacle": ".EEE.. EePeE. E...EE E.EEeE .EePE. ..EE..", "octopus": ".EEE. EEEEE EkEkE EEEEE E.E.E e.e.e",
    "fishcut": ".bbbb. bWWWWa bWWPWa aWWWWa .aaaa.", "fishtail": "b...b bb.bb bbbbb .bba. .baa.", "fishhead": ".bbb.. bbbbb. bWkbba bbbbba .baaa.", "smallfish": "..bbbb..b .bbWbbbbb bkbbbbbab .aaaaa..a", "whitefish": "..WWWW..W .WWWWWWWW WWWWWWWwW .wwwww..w", "carp": "..OOOO..O .OOWOOOOO OkOOOOOoO .ooooo..o",
    "catfish": ".aaaa. aYaaYa aaaaaa W.aa.W", "piranha": "..aaa.. .aaaaab akaaaab WkWRRRa .RRRRa.", "olm": "PP....P kPPP.PP .PPPPP. ..p.p..", "oarfish": "R....... RsSSSs.. ..SsSSSs ...sSs.", "puffer": ".tttt. tkttkt tttttt WWWWWW .WWWW.", "loach": "nn...... nNNn.nn. .nNNNNn. ...nn...",
    "salmon": ".FFWFF FFWFFf FWFFf. fffff.", "tuna": ".RRPRR RRPRRr RPRRr. rrrrr.", "eel": "HJHJHJHJH QHQHQHQHQ HJHJHJHJH DDDDDDDDD", "roe": "OyOO OWOy yOWO .OO.", "urchin": ".yOy. yOyOy OyOyO .yOo.", "squirt": ".OO.. ORRO. RROOR .ROOo ..Ro.", "cucumber_sea": ".XkX.. XkXXkX kXXkXX .XkXk.",
    "naruto": ".WWWW. WWPPPW WPWWPW WPPWWW .WWWW.", "fishcake": "..n.. .AAA. ABABA .AAA. ABABA .AAA. ..n..", "fishball": ".WW. WWWw WWww .ww.",
    # 고기와 달걀
    "drum": ".hhhj. hAhhhj hhhhjj .jjjj. ...WW. ....WW", "hen": "...TTTT... .TTWTTTTT. TTWTTTTTTt TtTTTTTTtT WWtTTTTtWW W..tttt..W", "chunk": ".AAA.. AWAAB. AAABBC .BBCC.", "meat": ".hhhh. hhWhhj hWhhWj jhhhj. .jjj..", "belly": "hhhhh WWWWW PPPPP hWWWh", "rib": "WW.... WWhhh. .hAhhj .hhhjj ..jjj.", "sausage": ".QRRR. QRWRRQ .RRRQ.", "meatball": ".hh. hAhj hhjj .jj.", "minced": ".jh. hjhj jhjj .jj.",
    "egg": ".WWWW. WWyyWW WyYYyW WWyyWW .WWWW.", "halfegg": ".WWW. WWYYW WYYyW WWyWw .www.", "yolk": ".YY. YWYy YYYy .yy.", "eggbits": "YY..Y .YWYY YYyY. .Y.YY",
    # 두부, 떡, 빵
    "tofu": "WWWWz WWWWz WWWWz zzzzz", "paneer": "TWTT TTTB TTTB BBBB", "wonton": "..WW.. .WTTW. WTPPTW WTTTTW .wwww.", "ricecake": "FFFFF. FWFFFf .fffff", "rice": ".WWWW. WWwWWW WwWWwW .wwww.", "crust": "TAtAT AtATA TAtAT tAtAt", "crouton": "AAB ABB CCC", "chip": "...y. ..yYy .yYyY yYyYy", "breadfork": "....ss ...ss. .AAs.. ABBC.. .BCC..", "fritter": ".ABA. ABgBA BABBC .CBC.", "fry": "Y.Y.Y YyYyY YyYyY yYyYy", "nori": "dddd dgdd dddd dddg dddd",
    # 버섯
    "shroom": ".QQQ. QWQQq QQQqq ..T.. ..t..", "shiitake": ".jDj. jTjTj DjTjD jTjTj .DjD.", "enoki": "W.W.W TWTWT .T.T. .TTT. .TTT.", "matsutake": ".NNN. NNnNn .TTT. ..Tt. ..Tt.", "kingmush": ".NNN. nNNNn .TTT. .TTt. .TTt. .TTt.", "woodear": "kK.K. KJKKk kKkK.",
    # 채소와 과일
    "scallion": "GL..g .gGL. L..Gg", "chili": "....g ..RRg .RRR. RRR.. R....", "greenchili": "....n ..GGn .GLG. GGG.. G....", "lime": ".ggg. gLWLg gWLWg gLWLg .ggg.", "lemon": ".YYY. YyWyY YWWWY YyWyY .YYY.", "basil": ".GG.. GGgGG .GgGg ..gg.", "perilla": "..G.. .GgG. GGgGG GgGgG .GGG. ..g..", "herb": "G.G .Gg g.G", "rosemary": "g.G.g .GgG. g.G.g .Gg..", "bay": "..m.. .mMm. .mMm. ..m..", "mint": ".G..G GGgGG .GgG. ..g..",
    "bokchoy": ".gGGg. gGgGGg .gWWg. ..WW.. ..WWw.", "cabbage": ".LLWL LWLLW WLLWL .LWL.", "kimchi": ".RRoR. RTRRTR RRTRRo oRRRTR .oRRo.", "spinach": ".gGg. GgGGg gGgGG .gGg.",
    "radish": ".WWWW. WWwWWW WWWWwW wWWWWw .LLLL.", "turnip": "..gG.. .VVVV. VWWWWv WWWWWv .WWWv.", "carrot": ".OOO. OOyOO OyOyO OOyOo .ooo.", "potato": ".AAA. AWAAB AAABB .BBB.", "corn": ".YYY. YyYyY YYyYY YyYyY .YyY.", "kernels": "Y.YY YYy. .YYY", "pea": "GG. GLG .GG", "blackbean": ".kk.. kJkkk kkkJk .kkk.", "chickpea": "yBy. ByBy .yBy",
    "tomato": ".RRR. RYRYR RRWRR RYRYR .RRR.", "eggplant": "..gG. .gVV. VVcVx VVVxx VVxx. .xx..", "broccoli": ".GgG. GGGGg gGgGG .gLg. ..L..", "cauliflower": ".WwW. WWWWw wWwWW .wLw. ..L..", "zucchini": ".ggg. gLLLg gLWLg gLLLg .ggg.", "avocado": ".ggg. gLLLg gLnLg gLLLg .ggg.", "sprout": "Y.... WW..Y .WW.W ..WWW", "brussels": ".GLG. GLgLG LgLgL GLgLG .GgG.", "lotus": ".TTTT. TnTTnT TTnnTT TnTTnT .TTTT.", "burdock": "jh...j. .hj.jh. ..hjh.j jh.jhj.", "root": "WW... .WWT. ..TWW ...WT", "konjac": "..X.. .XsX. XsXsX XXXXX", "sunchoke": ".NNn. NTNNn NNNn. .nn..", "sweetpotato": "..ppp ppPpr pPYYr pYYr. .rr..",
    "garlic": ".WT. WWTw WWWw .ww.", "onion": "VWVW. .VWVW V..VW", "whiteonion": "wWWw W..W wWWw", "olive": ".ll. lmRl lmml .mm.", "ginseng": "..T.. .TTT. ..TT. ..Tt. .T.T. T...t", "jujube": ".rr. rRrr rrrr .rr.", "chestnut": ".YYy. YWYYy YYYYy .yyy.", "pineapple": "YYyY yYYy YyYY", "orange": ".OOO. OoWoO OWWWO OoWoO .OOO.", "seeds": "R.rR RrR. .RrR", "coconut": ".nnnn. nWWWWn nWwwWn nnWWnn .nnnn.", "apple": "..n. RRgR RWRr .Rr.",
    # 샐러드
    "lettuce": ".GGLG. GLGGLG LGLLGG .GLGG.", "mozzarella": ".WWW. WWWWw WWWWw .www.", "fig": "..g.. .xVx. xPPPx VPYPV xPPPx .xxx.", "grapefruit": ".OOO. ORPRO OPWPO ORPRO .OOO.", "redradish": ".pWWp. pWWWWp pWWWWp .pWWp.", "dragonfruit": ".GpG. pWkWp pkWkp pWkWp .ppp.", "lychee": ".RRR. RWWWr RWnWr rWWWr .rrr.", "mangosteen": "..g.. .xVx. xWWWx xWwWx .xxx.",
    # 해초와 해초로 만든 것
    "wakame": ".gGg.. gGggGg ggdGgd .dggd. ..gd..", "hijiki": "k..k.k .kk.k. kJkkkJ .k.kk. k..k.k", "sealettuce": ".GgG. GGLGg gGGgG .gGg.", "maesaengi": "dgdgd. gdGdgd dgdgdg .gdgd.", "kelpknot": "mm..mm .mMMm. ..MM.. .mMMm. mm..mm", "stem": "G..gG. .Gg..g g.GgG. .g..Gg", "redweed": "R.r.R .RrR. r.R.r .rR.. ..r..",
    "agar": "WWWWs WccSs WcSSs sssss", "whitecube": ".WWW. WWWWw WWWWw .www.", "darkcube": "HJJK JJKK JKKK KKKk", "ricecoin": ".WWW. WWWWw .www.",
    "roll": ".dddd. dWWWWd dWWWWd dWWWWd .dddd.", "tunagimbap": ".ddddd. dWWWWWd dWOPYWd dWPGPWd dWWWWWd .ddddd.", "tunaroll": ".ddd. dWWWd dWRWd dWWWd .ddd.", "cucumberroll": ".ddd. dWWWd dWGWd dWWWd .ddd.", "kelpwrap": ".WWWW. gWwWWg GggggG gggggd .dddd.", "kelproll": ".gggg. gFFWFg gFWFFg gFFFFg .gggg.",
    "isobe": ".ABABA. AGBAGBA BABGABC .CCCCC.", "gimmari": ".ABAB. ABAdTd BABdWd .CCdTd", "bugak": "dWdTd TdWdW dTdWd WdTdd", "kelpchip": ".mGm. mGmmm mmGmm .mmd.", "gochujang": ".RR. RPRr rrr.", "redbean": ".xrx. rxrxr xrxrx", "strawberry": "gGgG. RRRRR RYRRr .RRYr ..Rr.",
    # ---- 부위와 나물 ----
    "steak": ".hhhhh.. hAhWhhhW hhWhhhhW hhhhWhhW .jhhhhjW ..jjjj..", "ribbone": "WW....WW WhhhhhhW .hAhWhhj .hhWhhhj .jjjjjj.", "oxtail": ".jhhj. hhPPhh hPWWPh hPWWPh hhPPhh .jhhj.",
    "tripe": ".QTTQ.. QT..TQ. .QTTQTQ TQ..QTQ .TQQTQ.", "bloodcube": "rrrj rrrj rrrj jjjk", "trotter": "..WPPh. .PPPPhh PPhPhhj PhPhhj. hh.hj..", "wing": "...hhA. .hhhhhA hhhhhhh hj.hhhj hh...jj .hh....", "foot": "N...N N.N.N .NNN. ..Nn. ..Nn. ..NNn", "lambleg": "...hhh. ..hAhhh .hAhhhj .hhhhj. WWhjj.. .WW....",
    "bacon": "RPWR..RP .RPWRRPW ..RRWWRR RP.RRRR. PWRR.RPW .RRWRRRR", "ham": ".PPPPP. PPWPPPP PPPPPPE PWPPPPE EPPPPEE .EEEEE.", "salami": ".rRRr. rRWRRr RRRRWR RWRRRR rRRWRr .rRRr.", "hamroll": ".PPPp. PWWPPp PPPWWp .pppp.", "wurst": "..QQQQ. .QBQQQq QBQQqq. QQqq... .qq....",
    "shootslice": "..TT.. .TttT. TTttTT TttttT TTttTT .TTTT.", "shoot": "...G.. ..GN.. .NnNG. .TNnN. TNnNnN TTNNTT", "salt": "W.w .WW WwW .W.", "pickle": "GgGg lGlG GgGg",
    "sundaeslice": ".kkkk. kKWKWk kWKKKk kKKWKk kWKKWk .kkkk.", "noodlebundle": "TYTYTY YTYTYT TYTYTY .TYTY.", "eggjeon": ".YYYYY. YYhYGYY YhhhhYy YYhGhYy .yyyyy.", "dongpo": "QQQQQQQ rWWWWWr hhhhhhh WWWWWWW jhhhhhj jjjjjjj", "schwein": "..QQQQ.. .QBQQQQq QBQQQQQq QQQQQQqq .qQQQqq. ...WW... ...WW...", "hamburg": ".hhhhhh. hRRRRRRh hhRRRRhj jhhhhhhj .jjjjjj.", "baconroll": ".W.W.W. .WWWWW. RPRRPRR PRWWRPR RRPRRPR", "wingd": "...qqQ. .qqqqqQ qqqqqqq qj.qqqj qq...jj .qq....", "footr": "R...R R.R.R .RRR. ..Rr. ..Rr. ..RRr", "lambchop": ".....WW ....WW. .hhWW.. hhPhh.. hPPPhj. hhPhhj. .jjjj..", "aspic": "TTTTT TWhTt ThTYt tGttt", "whitechunk": ".TTT.. TWWTt. tTWWTt .ttTt.", "shootstrip": "TtT.... .TtTT.. ...TtTT .....TT", "duckegg": "..SS.. .SWWS. SWWWWS SWWWWs SSWWss .ssss.",
    # ---- /끝
    # ---- 시루에서 기른 것 ----
    "soysprout": ".YYy.... YYYyo... YyoYYW.. oyYYWWW. .oo.wWWw .....wWw",
    "mungsprout": "LL...... lWWW.... ..wWWWw. LL..wWWW lWWWw..w ..wWWWWw",
    "radishsprout": "gG.gG.gG GgGGgGGg .GW.GW.. ..W..W.. ..WWW...", "buckwheatsprout": "LG.GL... lLGLl.LG ..P..lLG ..P...P. ...P.P..",
    "nori2": "dddd dkdd dddk dddd", "jelly": "WWWWWW TTTTTT WWWWWW TTTTTT",
    # ---- /끝
    # ---- 당면과 굴소스 요리 ----
    "glassnoodle": ".ZWWWZ.. ZWzzzWZ. Wz.WWzWZ WZWzzWzW .zWWWWz.", "pepperstrip": ".GG..RR YGGg.RR YYGGRRr .YYGGr. ..YYGG.", "asparagus": "gG..gG gGg.gG .LG.LG .LG.LG .LL.LL", "cucumbersea": ".kJk.J. kJHJJJk JHJkJHk .kkJkk.",
    "sauce": ".JHJJ.. JHJJJKJ .KJJK.K ..K....",
    # ---- /끝
    # ---- 튀김과 분식 ----
    "crispy": ".BAAB. BAWABB ABAAAB BAABBC .CBCC.", "soycrisp": ".HNNH. HNWHHJ NHHNHJ HHNHJK .JJKK.", "redcrisp": ".RRRR. RPWRRr RPRRRr rRRRrr .rrrr.",
    "honeyd": ".Yy. YWyy yyyo .oo.", "leekheap": ".G..L.G. LGgLGLgG GLGWgGLG .gLGGLg. ..g..g..", "tartar": ".WWWWW. WWGWWWW WWWWGWw .wW.Ww.",
    "katsu": "BABBABBAB BTBWTBTBC BTBTWBWBC BWBTTBTBC CBCCBCCBC", "cheesekatsu": "BABBABBAB BTYYYYTBC BTYWYYTBC CBYYYYBBC .YY..Y.Y. .Y...Y...",
    "menchi": ".BAAB. BABAAB BJHJJB BHJJHB BBCCBC", "fishcutlet": "...BABB.. .BABABAB. BABAABABB BBABABABC .CBBBCBC. ..CCCC.BB", "flatpork": ".OYOO.. OYWYYOo OYYYOYo oOOYYOo .ooooo.",
    "friedtentacle": ".BB... BABB.. BA.BB. .B..AB BA..AB BABBAB .BBBB.", "friedsundae": ".BAAB. BnWnWB AWnWnC BnWnnC .BBCC.", "onionring": ".BAAAB. BAABBAB AAB.BAC BAABBAC .BBBCC.",
    "pepperfry": ".gG. .GG. BABB BAAB ABAB BAAB BABC BAAC .CC.", "perillafry": "..gg... .BgBAB. BAGgBAB BgGGgBC .BAgBC. ..CgC..", "mushfry": ".BAAB. BAWAAB BBBBBC ..TT.. ..Tt..", "tofufry": "BABBAB AWWWWB BWWWWC BWWWWC .CCCC.",
    "cheesemelt": ".YYYYYY. YYWYYYYY YYYYYWYY .YYYYYY. ..Y..Y..",
    # ---- /끝2
    # ---- 떼로 다니는 것과 타마린드 ----
    "anchovy": "a.aaa... .abWkb.. a.WWW... ..a.aaa. ...abWkb ..a.WWW.", "dryanchovy": "n.nnn... .nNTkN.. n.TTT... ..n.nnn. ...nNTkN ..n.TTT.", "whitebait": "WWwW.... .bWWWk.. ...WWwWW ..bWWWWk WWwWW...",
    "sardine": "a..aaaa.. .aabbbba. ..aWWWWka a..WWWWW.", "sauryfish": "a..aaaaaa.. .aabbbbbba. ..WWWWWWWky a..WWWWWWW.", "shadfish": "y..mmmm.. .ymMMMMm. .yMTTTTkm y..TTTTT.", "longfish": "m..mmmmmm. .mmWWWWWkm m..WWWWWW.", "longdry": "n..nnnnnn. .nnNNNNNkn n..TTTTTT.",
    "krill": ".PPIP.. PIPPIP. Pp..pPP PI..... pPp.... .PRR...", "dryshrimp": ".OOYO.. OYOOYO. Oo..oOO OY..... oOo.... .OQQ...", "roeheap": "..OyO.. .yOOOy. OOWOyOO yOOyOOO .ooooo.",
    "tamarind": ".jj..... jhhj.... jhQjjj.. .jjhhhj. ..jhQhjj ...jjhhj ....jhhj .....jj.", "filletroll": "QQQq.... PPPQQQq. qQQPPPPQ ..qqqQQq", "rawstrip": "aaaaaaa bbbbbbb PPPPPPP .IIIII.", "greyball": ".sss. sSWSs sSSSs .sss.",
    "eggstrip": "YYYYY. .yyyyy YYYYY. .yyyyy", "zucchinistrip": "gLLLg. .gLLLg gLLLg. .gLLLg", "doughflake": ".WWWW. WWTWWW WTWWWT .WWWT.", "eggribbon": "YYY..Y .YWYYY YYYWY. Y..YYY", "napa": "LGGL.. GLWLG. LWWWLG GWWWWL .WWWW.",
    "ginger2": "P.P.P PIPIP .PIP. P.P.P", "seeds2": "TT.T .TT. T.TT", "papayacube": "OOOO. OFFOo OFFOo .oooo", "plum": ".gg.. .QQQ. QPQQq QQQQq .qqq.", "friedegg2": ".BAAB. BAAAAB BAYYAB BAYYAC .BCCC.", "cucumber2": ".ggg. gLLLg gLWLg gLLLg .ggg.",
    # ---- /끝3
    "friedfish": ".YyY.. YyYYyC yYYyYC .CCCC.",
    # 견과와 고명
    "peanut": "NT.N .NTn N.N.", "cashew": ".TTT TT.. T... TTt.", "almond": ".T. TNT TNT .t.", "walnut": ".NnN. NnNNn NNnNN .nNn.", "sesame": "W..W .W.. ..W.", "anise": "n.n.n .nRn. nRnRn .nRn. n.n.n", "cinnamon": "....QQ ...QQq ..QQq. .QQq.. QQq... Qq....", "cream": ".WWw WwWW .WW.", "wasabi": ".LL LLl", "butter": "WYYY YYYy yyyy", "ice": "ScWS WScc cSWS", "cheese": "WWW.W .WWWW WW.WW",
}

# X는 음식 자리, E는 테두리, F는 몸통, G는 그늘, D는 손잡이
SHAPES = {
    "bowl": "...EEEEEEEE... .EEXXXXXXXXEE. EXXXXXXXXXXXXE EXXXXXXXXXXXXE EXXXXXXXXXXXXE EEXXXXXXXXXXEE FEEEXXXXXXEEEF FFFEEEEEEEEFFF .FFFFFFFFFFFF. .GFFFFFFFFFFG. ...GGGGGGGG...",
    "pot": "..EEEEEEEEEE.. .EXXXXXXXXXXE. EXXXXXXXXXXXXE EXXXXXXXXXXXXE EXXXXXXXXXXXXE EEXXXXXXXXXXEE FFEEXXXXXXEEFF FFFEEEEEEEEFFF FFFFFFFFFFFFFF .GFFFFFFFFFFG. .GGGGGGGGGGGG.",
    "casserole": "..EEEEEEEEEE.. .EXXXXXXXXXXE. .EXXXXXXXXXXE. .EXXXXXXXXXXE. .EXXXXXXXXXXE. DEEXXXXXXXXEED D.EEEEEEEEEE.D DFFFFFFFFFFFFD .FFFFFFFFFFFF. .GGGGGGGGGGGG.",
    "pan": "..EEEEEEEE.... .EXXXXXXXXE... EXXXXXXXXXXE.. EXXXXXXXXXXE.. EXXXXXXXXXXE.. EXXXXXXXXXXEDD FEXXXXXXXXEFDD .FEEEEEEEEF... ..GGGGGGGG....",
    "wide": "...EEEEEEEE... .EEXXXXXXXXEE. EXXXXXXXXXXXXE DXXXXXXXXXXXXD DXXXXXXXXXXXXD DXXXXXXXXXXXXD EXXXXXXXXXXXXE .EEXXXXXXXXEE. ..FFFFFFFFFF.. ...GGGGGGGG...",
    "plate": "....XXXXXX.... ..XXXXXXXXXX.. .XXXXXXXXXXXX. .XXXXXXXXXXXX. .XXXXXXXXXXXX. EEXXXXXXXXXXEE EEEEXXXXXXEEEE .FEEEEEEEEEEF. ..GGGGGGGGGG..",
    "hot": "....XXXXXX.... ..XXXXXXXXXX.. .XXXXXXXXXXXX. EXXXXXXXXXXXXE EEEXXXXXXXXEEE FEEEEEEEEEEEEF DDDDDDDDDDDDDD .DDDDDDDDDDDD.",
    "tagine": "...EEEEEEEE... .EEXXXXXXXXEE. EXXXXXXXXXXXXE EXXXXXXXXXXXXE EEXXXXXXXXXXEE DEDEEEEEEEEDED .FFFFFFFFFFFF. ..GGGGGGGGGG..",
}
# 이름: 모양, 테두리, 몸통, 그늘, 손잡이
VESSELS = {
    "white": ("bowl", "f6f7fc", "ccd3e0", "96a1b6", ""), "blue": ("bowl", "e4ecfa", "4a74c4", "2a4484", ""), "wood": ("bowl", "c48c50", "8c5a2a", "5a3616", ""), "red": ("bowl", "e85440", "a81c1c", "5c0c10", ""), "green": ("bowl", "d0e8d0", "8cb89c", "587c68", ""),
    "coco": ("bowl", "fff6e4", "7c4a28", "4a2814", ""), "bread": ("bowl", "ffdc94", "d09040", "8c5418", ""), "kbowl": ("bowl", "6c6864", "2c2828", "141212", ""), "steamer": ("plate", "ecd090", "b88c44", "7c5824", ""),
    "navy": ("bowl", "8494c4", "343e6c", "1c2444", ""),
    "ttuk": ("pot", "6c625a", "3a322e", "201a18", ""), "clay": ("pot", "e89460", "b85c2c", "7c3818", ""),
    "brass": ("casserole", "ffe684", "dca83c", "94681c", "b88424"), "steel": ("casserole", "eef2f8", "a8b2c4", "6c768c", "7c869c"), "iron": ("casserole", "6c7684", "3a424e", "20262e", "545e6c"), "enamel": ("casserole", "ff8468", "cc3828", "7c1814", "f0e0d0"), "copper": ("wide", "f8b080", "c46c3c", "7c3c1c", "ffd484"),
    "pan": ("pan", "707a88", "3c444e", "22282e", "8c5a2a"), "paella": ("wide", "6c7684", "3a424e", "20262e", "b4bccc"),
    "plate": ("plate", "f6f7fc", "ccd3e0", "96a1b6", ""), "bplate": ("plate", "d0def8", "6c90d4", "38589c", ""), "wplate": ("plate", "c48c50", "8c5a2a", "5a3616", ""), "kplate": ("plate", "5c6470", "383e48", "1c2026", ""), "leaf": ("plate", "8cd050", "4c9c34", "2c6420", ""), "hot": ("hot", "5c6470", "383e48", "1c2026", "a86c34"),
    "tagine": ("tagine", "f0a868", "b85c2c", "7c3818", "3c78a8"),
}
# 재료가 놓이는 가운데 자리
SPOTS = {
    1: ((8, 6),), 2: ((5, 5.5), (11, 7)), 3: ((8.5, 4), (4, 7), (11.5, 8)), 4: ((5, 4.5), (11, 4.5), (4, 8.5), (10, 8.5)), 5: ((4, 6), (8.5, 3.5), (12.5, 6), (5.5, 9), (10.5, 9)), 6: ((8, 3.5), (4, 5.5), (12, 5.5), (4.5, 9), (11.5, 9), (8, 8)),
}
SHIFT = {"casserole": (0, 1), "pan": (-1, 1.5), "wide": (0, 0.5), "plate": (0, 1), "hot": (0, 0.5), "tagine": (0, 1.5)}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4))


def tone(color, amount):
    """1보다 크면 흰색 쪽으로, 작으면 어둡게."""
    return tuple(round(v * amount) if amount <= 1 else round(v + (255 - v) * (amount - 1)) for v in color)


def fill(kind, colors, cells):
    """음식 바탕을 칠한다. 무늬는 무작위가 아니라 정해진 결이다."""
    base, other = rgb(colors[0]), rgb(colors[-1])
    inside, result = set(cells), {}
    top = min(y for _, y in cells)
    for x, y in cells:
        if kind == "soup":
            color = tone(base, 0.8) if (x, y - 1) not in inside else tone(base, 1.35) if (x * 3 + y * 7) % 23 == 5 else base
        elif kind == "rice":
            color = tone(base, 0.84) if (x * 3 + y * 5) % 7 == 0 else other if len(colors) > 1 and (x * 5 + y * 3) % 8 == 1 else base
        elif kind == "noodle":
            level = (y * 2 + (x // 3) * (1 if x < 8 else -1) + x // 5) % 3
            edge = len(colors) > 1 and ((x - 1, y) not in inside or (x + 1, y) not in inside or (x, y + 1) not in inside)
            color = other if edge else tone(base, (1.4, 1, 0.72)[level])
        else:
            color = tone(base, 1.25) if y == top or (x * 3 + y * 5) % 11 == 2 else tone(base, 0.78) if (x * 5 + y * 3) % 7 == 0 else base
        result[x, y] = color
    return result


def serve(spec, toppings, palette):
    """그림의 칸과 색. spec은 "그릇 담는법 색,색"이고 재료는 "이름" 또는 "이름@x:y"(가운데 자리)다."""
    vessel, kind, colors = spec.split()
    shape, *tones = VESSELS[vessel]
    codes = dict(zip("EFGD", tones))
    rows = SHAPES[shape].split()
    top = 15 - len(rows)
    cells, food = {}, []
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char == "X":
                food.append((x + 1, y + top))
            elif char != ".":
                cells[x + 1, y + top] = rgb(codes[char])
    if kind in ("rice", "noodle", "mound") and shape not in ("plate", "hot"):
        # 밥과 면은 그릇 위로 소복하다
        food += [(x, top) for x in range(4, 13)] + [(x, top - 1) for x in range(6, 11)]
        if shape in ("wide", "pan", "tagine"):
            food = [cell for cell in food if cell[1] >= top]
    cells.update(fill(kind, colors.split(","), food))
    dx, dy = SHIFT.get(shape, (0, 0))
    spots = iter(SPOTS[max(1, min(6, sum("@" not in name for name in toppings)))])
    table = {**palette, **MORE}
    for name in toppings:
        name, _, spot = name.partition("@")
        cx, cy = map(float, spot.split(":")) if spot else (lambda s: (s[0] + dx, s[1] + dy))(next(spots))
        stamp_rows = STAMPS[name].split()
        left, up = round(cx + 0.01 - len(stamp_rows[0]) / 2), round(cy + 0.01 - len(stamp_rows) / 2)
        stamp = {(left + x, up + y): rgb(table[char]) for y, row in enumerate(stamp_rows) for x, char in enumerate(row) if char != "." and 1 <= left + x <= 14 and 1 <= up + y <= 14}
        for x, y in stamp:
            for near in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if near in cells and near not in stamp:
                    cells[near] = tone(cells[near], 0.8 if kind == "soup" else 0.66)
        cells.update(stamp)
    return cells
