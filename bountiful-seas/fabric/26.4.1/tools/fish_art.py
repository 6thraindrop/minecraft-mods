"""새로 그리는 물고기. 등뼈를 따라 몸통, 지느러미, 무늬를 얹어 16픽셀로 그린다.

바닐라 물고기처럼 머리는 왼쪽 아래, 꼬리는 오른쪽 위를 보고 빛은 왼쪽 위에서 온다.
s는 머리(0)에서 꼬리(1)까지의 자리, d는 등뼈에서 떨어진 거리(+가 등, -가 배)다. 단위는 픽셀이다.
"""
import math

from PIL import Image

SIZE, SUB = 16, 5
GILL = (0, .055)
LENGTH = {"작은": 15.0, "중간": 17.5, "큰": 20.0}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4))


def shade(color, amount):
    """amount가 음수면 어둡고 차갑게, 양수면 밝고 따뜻하게."""
    if amount < 0:
        k = 1 + amount
        return tuple(max(0, int(c * k * m)) for c, m in zip(color, (0.96, 0.96, 1.06)))
    return tuple(min(255, int(c + (255 - c) * amount)) for c in color)


def curve(points, x):
    """(자리, 값) 목록을 부드럽게 잇는다."""
    if x <= points[0][0]:
        return points[0][1]
    for (a, u), (b, v) in zip(points, points[1:]):
        if x <= b:
            t = (x - a) / (b - a)
            t = t * t * (3 - 2 * t)
            return u + (v - u) * t
    return points[-1][1]


# 몸통의 두께: 등 쪽과 배 쪽을 따로 정한다. 값은 최대 두께에 대한 비율이다
BODIES = {
    "slim": ([(0, .25), (.12, .7), (.35, 1), (.65, .75), (.86, .3)], [(0, .2), (.12, .65), (.4, 1), (.65, .75), (.86, .3)]),
    "fish": ([(0, .2), (.12, .65), (.35, 1), (.6, .8), (.84, .27)], [(0, .2), (.14, .7), (.4, 1), (.62, .75), (.84, .27)]),
    "deep": ([(0, .15), (.1, .5), (.35, 1), (.6, .8), (.82, .2)], [(0, .15), (.12, .55), (.42, 1), (.62, .8), (.82, .2)]),
    "blunt": ([(0, .6), (.05, .95), (.2, 1), (.6, .6), (.84, .22)], [(0, .3), (.12, .7), (.35, .9), (.6, .6), (.84, .22)]),
    "bighead": ([(0, .35), (.1, .85), (.28, 1), (.55, .65), (.84, .28)], [(0, .4), (.1, .9), (.3, 1), (.55, .6), (.84, .28)]),
    "snout": ([(0, .22), (.18, .3), (.3, .8), (.45, 1), (.7, .85), (.86, .32)], [(0, .2), (.18, .3), (.3, .8), (.45, 1), (.7, .8), (.86, .32)]),
    "tube": ([(0, .45), (.1, .9), (.3, 1), (.7, .9), (.88, .5)], [(0, .4), (.1, .85), (.3, 1), (.7, .85), (.88, .5)]),
    "ribbon": ([(0, .5), (.08, 1), (.3, 1), (.7, .75), (1, .2)], [(0, .4), (.08, .9), (.3, 1), (.7, .75), (1, .2)]),
}
STRAIGHT = None
WAVY = [(1.6, 11.6), (3.6, 13.2), (6.4, 12.4), (7.6, 9.6), (8.6, 6.8), (11.2, 5.8), (13.6, 4.6), (14.4, 2.0)]
LOOPED = [(2.0, 9.4), (3.0, 12.4), (6.0, 13.4), (8.6, 11.4), (8.4, 8.2), (9.0, 5.0), (12.0, 3.6), (14.4, 5.4)]

# 몸: 모양, 최대 두께(등+배의 반), 색: 등, 옆, 배, 지느러미
# tail: 갈래(fork)·초승달(moon)·둥근(round)·곧은(flat)·없음, 크기
# dorsal, anal: (시작, 끝, 높이)의 목록
SPECIES = {
    "horse_mackerel": dict(body="fish", h=2.3, c="4c8c84 b4ccb8 ecf0e0 c8b048", tail=("fork", 2.6), dorsal=[(.3, .45, 1.3), (.5, .8, .8)], anal=[(.55, .8, .8)], line="e8c448"),
    "sardine": dict(body="fish", h=2.3, c="2c5c80 a4bccc f4f8f8 6c8ca0", tail=("fork", 2.4), dorsal=[(.4, .54, 1.2)], anal=[(.68, .8, .6)], ovals="24405c"),
    "gizzard_shad": dict(body="deep", h=3.3, c="54705c b4c4a0 f0f0dc c8b050", tail=("fork", 2.8), dorsal=[(.36, .5, 1.7)], anal=[(.62, .78, .7)], line="8ca488", cheek="2c3c38"),
    "saury": dict(body="slim", h=1.8, c="1c3c78 5c8cc0 f0f8fc 4c6890", tail=("fork", 2.4), dorsal=[(.68, .84, .9)], anal=[(.68, .84, .9)], bill=.1),
    "sardinella": dict(body="fish", h=2.7, c="5c8c98 d4e4e4 fcfcfc a8b8a0", tail=("fork", 2.5), dorsal=[(.38, .52, 1.2)], anal=[(.62, .8, .7)], line="f0e4a8"),
    "rockfish": dict(body="bighead", h=3.3, c="5c4c44 8c7c6c c8bca4 4c3c38", tail=("flat", 2.2), dorsal=[(.22, .55, 1.7), (.58, .76, 1.3)], anal=[(.6, .76, 1.2)], bars=("443830", 3), spiny=True, pectoral=1.8),
    "flounder": dict(body="deep", h=4.0, c="8a6c40 a08050 b09468 6c5230", tail=("round", 2.2), dorsal=[(.12, .8, 1.5)], anal=[(.2, .8, 1.5)], spots="5c4426", two_eyes=True),
    "flying_fish": dict(body="slim", h=2.0, c="2c5498 6c9cd0 eef4f8 9cc4ec", tail=("fork", 2.6), wing="b4d8f4"),
    "mahi_mahi": dict(body="blunt", h=3.4, c="2c9870 78c050 f4dc48 2468b0", tail=("fork", 3.6), dorsal=[(.1, .82, 1.6)], anal=[(.5, .8, .9)], dots="2c78b8"),
    "longtooth_grouper": dict(body="bighead", h=3.7, c="7c4c30 b07c50 c8a07c 5c3824", tail=("round", 2.6), dorsal=[(.25, .78, 1.5)], anal=[(.6, .78, 1.3)], bars=("5c3622", 3), spiny=True, pectoral=2.0),
    "herring": dict(body="slim", h=2.2, c="3c6c94 a8c0d0 f0f4f4 7898ac", tail=("fork", 2.4), dorsal=[(.42, .56, 1.2)], anal=[(.68, .8, .6)]),
    "pollock": dict(body="slim", h=2.3, c="6c6c4c a4a084 ece8d8 54543c", tail=("flat", 2.2), dorsal=[(.26, .38, 1.3), (.44, .6, 1.1), (.66, .8, .9)], anal=[(.46, .6, .9), (.66, .8, .8)], line="e8e4cc"),
    "halibut": dict(body="deep", h=4.3, c="58563c 747050 98946c 48462e", tail=("moon", 3.0), dorsal=[(.14, .8, 1.3)], anal=[(.2, .8, 1.3)], dots="c4c094", two_eyes=True),
    "capelin": dict(body="slim", h=1.9, c="4c7868 a4c4b4 f0f8f0 88a89c", tail=("fork", 2.2), dorsal=[(.45, .58, 1.0)], line="dcf4e8"),
    "arctic_char": dict(body="fish", h=2.6, c="3c5c68 5c7c80 ec7c44 d85030", tail=("flat", 2.6), dorsal=[(.4, .56, 1.5)], anal=[(.64, .78, 1.2)], dots="d8e4dc", fin_edge="f8f4ec"),
    "toothfish": dict(body="bighead", h=2.9, c="4c4c60 747488 b8b8c4 40404e", tail=("flat", 2.4), dorsal=[(.3, .42, 1.4), (.48, .8, 1.0)], anal=[(.52, .8, .9)], pectoral=2.0, jaw=True),
    "hairtail": dict(body="ribbon", h=1.7, c="b8c4d4 dce4ee f8fcff 8ca0b8", spine=LOOPED, jaw=True, long=True),
    "blue_marlin": dict(body="fish", h=2.9, c="1c3c88 3c68b8 d4e0ec 142c68", tail=("moon", 4.0), dorsal=[(.33, .43, 3.6)], anal=[(.66, .76, 1.3)], bars=("7cb0f0", 4), bill=.24),
    "oarfish": dict(body="ribbon", h=1.7, c="b0bccc d8e0e8 f0f4f8 e03838", spine=WAVY, dorsal=[(.02, .12, 2.6), (.12, .95, .9)], long=True),
    "sweetfish": dict(body="slim", h=2.1, c="6c7c44 b0b878 f4f0dc e09c3c", tail=("fork", 2.4), dorsal=[(.4, .54, 1.4)], anal=[(.64, .8, .9)], cheek="f0d040"),
    "mandarin_fish": dict(body="deep", h=3.4, c="a08038 c8a850 e8dca8 7c5c24", tail=("round", 2.4), dorsal=[(.28, .56, 1.6), (.6, .76, 1.4)], anal=[(.62, .76, 1.2)], spots="4c3414", spiny=True),
    "sturgeon": dict(body="snout", h=2.7, c="5c5c54 8c8a7c e4e0d0 505048", tail=("shark", 3.4), dorsal=[(.7, .8, 1.4)], anal=[(.74, .82, 1.0)], scutes="d4d0bc", whiskers="c8c4b4"),
    "trout": dict(body="fish", h=2.6, c="687840 a8a878 f0e4cc b87858", tail=("flat", 2.6), dorsal=[(.38, .54, 1.5)], anal=[(.64, .78, 1.1)], line="e87880", dots="38401c"),
    "crucian_carp": dict(body="deep", h=3.6, c="74743c a49c5c dcd4a0 5c5c30", tail=("fork", 2.8), dorsal=[(.32, .68, 1.2)], anal=[(.62, .74, 1.0)], scales="7c7844"),
    "northern_pike": dict(body="snout", h=2.2, c="48682c 749048 e4e0a4 b06c30", tail=("fork", 3.0), dorsal=[(.68, .8, 1.7)], anal=[(.7, .8, 1.5)], dots="d4d88c"),
    "smelt": dict(body="slim", h=1.8, c="88a4a0 c8dcd4 f8fcf8 a8c4c0", tail=("fork", 2.0), dorsal=[(.44, .56, .9)], line="ffffff"),
    "loach": dict(body="tube", h=1.75, c="80602c b08c50 e0cc94 6c5024", spine=WAVY, tail=("round", 1.5), dorsal=[(.5, .62, 1.0)], bars=("5c4020", 6), whiskers="d8c088", long=True),
    "snakehead": dict(body="tube", h=2.1, c="48542c 747c48 bcb888 343c20", tail=("round", 2.3), dorsal=[(.3, .84, 1.2)], anal=[(.48, .84, 1.0)], bars=("2c3418", 4)),
    "piranha": dict(body="deep", h=4.4, c="485c6c 7890a0 e84c30 b83020", tail=("fork", 2.8), dorsal=[(.42, .58, 1.4)], anal=[(.56, .78, 1.3)], teeth=True),
    "tilapia": dict(body="deep", h=3.6, c="66767e 9cacb0 dce0dc a85c60", tail=("flat", 2.6), dorsal=[(.26, .74, 1.4)], anal=[(.6, .74, 1.2)], bars=("54626c", 3), spiny=True),
    "arowana": dict(body="tube", h=2.4, c="a87828 d8ac40 f4e08c d05c2c", tail=("round", 2.2), dorsal=[(.62, .84, 1.4)], anal=[(.54, .84, 1.6)], scales="b88830", whiskers="e8c860"),
    "arapaima": dict(body="tube", h=2.6, c="3c5c54 6c8c7c c4c4a8 b03028", tail=("round", 2.2), dorsal=[(.62, .85, 1.2)], anal=[(.62, .85, 1.2)], scales="3c5450", rear="d04034"),
    "masu_salmon": dict(body="fish", h=2.4, c="5c7048 a4b088 f4e8d4 d88c70", tail=("fork", 2.6), dorsal=[(.38, .52, 1.4)], anal=[(.64, .78, 1.1)], ovals="50645c", line="e87068"),
    "lenok": dict(body="fish", h=2.6, c="6c4838 a47458 ecd0b0 a83c34", tail=("fork", 2.8), dorsal=[(.36, .54, 1.7)], anal=[(.64, .78, 1.2)], dots="3c2418", line="d06858"),
    "blind_cavefish": dict(body="fish", h=2.3, c="e8a8a4 f4c8c0 fce8e0 f0b8b4", tail=("fork", 2.6), dorsal=[(.42, .58, 1.3)], anal=[(.58, .8, 1.0)], blind=True),
    "cave_loach": dict(body="tube", h=1.7, c="c8a49c e4c8bc f8e8e0 b89890", spine=LOOPED, tail=("round", 1.7), dorsal=[(.5, .6, .9)], whiskers="f4e0d8", bars=("b48c88", 6), long=True),
    "cave_catfish": dict(body="bighead", h=2.8, c="a49098 c8b4b8 eadcdc 8c7880", tail=("fork", 2.6), dorsal=[(.32, .44, 1.6)], anal=[(.52, .8, 1.1)], whiskers="f0e4e4", pectoral=1.8),
    "cave_sculpin": dict(body="bighead", h=3.0, c="8c7c68 b0a088 dcd0b8 746450", tail=("round", 2.0), dorsal=[(.3, .46, 1.2), (.5, .78, 1.1)], anal=[(.52, .78, .9)], bars=("746450", 3), pectoral=2.6),
    "olm": dict(body="tube", h=1.6, c="f0c4b8 f8dcd2 fff0ea ec7484", spine=WAVY, tail=("flat", 1.5), gills="e04c5c", legs="f0c4b8", blind=True, long=True),
}


class Spine:
    """점을 지나는 곡선. 가까운 자리와 거리를 찾는다."""

    def __init__(self, points):
        self.points = []
        padded = [points[0], *points, points[-1]]
        for a, b, c, d in zip(padded, padded[1:], padded[2:], padded[3:]):
            for i in range(12):
                t = i / 12
                self.points.append(tuple(0.5 * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - w) * t * t + (3 * q - p - 3 * r + w) * t ** 3) for p, q, r, w in zip(a, b, c, d)))
        self.points.append(points[-1])
        self.at = [0.0]
        for a, b in zip(self.points, self.points[1:]):
            self.at.append(self.at[-1] + math.dist(a, b))
        self.length = self.at[-1]

    def find(self, x, y):
        """(s, d). 끝을 넘어간 자리는 s가 0보다 작거나 1보다 크다."""
        best = None
        for i, (a, b) in enumerate(zip(self.points, self.points[1:])):
            ux, uy = b[0] - a[0], b[1] - a[1]
            size = math.hypot(ux, uy) or 1e-6
            along = ((x - a[0]) * ux + (y - a[1]) * uy) / size
            low = -9 if i == 0 else 0
            high = 9 if i == len(self.points) - 2 else size
            t = min(max(along, low), high)
            px, py = a[0] + ux / size * t, a[1] + uy / size * t
            gap = math.hypot(x - px, y - py)
            if best is None or gap < best[0]:
                # 머리에서 꼬리를 볼 때 왼쪽이 등이다
                side = 1 if ux * (y - a[1]) - uy * (x - a[0]) < 0 else -1
                best = (gap, (self.at[i] + t) / self.length, side * gap)
        return best[1], best[2]


def draw(name, size):
    look = SPECIES[name]
    back, side, belly, fin = (rgb(c) for c in look["c"].split())
    if look.get("spine"):
        spine = Spine(look["spine"])
    else:
        reach = (LENGTH[size] - 1.6) / 2 / math.sqrt(2)
        spine = Spine([(8 - reach, 8 + reach), (8 + reach, 8 - reach)])
    upper, lower = BODIES[look["body"]]
    long_body = look.get("long")
    # 테두리를 바깥에 두르므로 굵은 몸은 그만큼 줄이고, 가는 몸은 색이 보일 만큼 남긴다
    h = max(look["h"] - .65, 1.0 if long_body else 1.5)
    bill = look.get("bill", 0)
    tail = look.get("tail")
    tail_from = .9 if long_body else .84 if tail and tail[0] in ("fork", "moon", "shark") else .78

    def body_half(s, d):
        t = (s - bill) / (1 - bill)
        if t < 0:
            return -1
        waist = 1 if long_body or t < .6 else 1 - .45 * min(1, (t - .6) / (tail_from - .6))
        return h * waist * curve(upper if d >= 0 else lower, t)

    def material(x, y):
        s, d = spine.find(x, y)
        a = abs(d)
        length = spine.length
        if bill and 0 <= s < bill + .02 and a < .5:
            return "body", s, d, .5
        half = body_half(s, d)
        end = tail_from if tail else 1
        if 0 <= s <= end and a <= half:
            return "body", s, d, half
        if tail and s > tail_from - .03:
            kind, spread = tail
            t = (s - tail_from + .03) / (1 - tail_from + .03)
            if t <= 1.02:
                hollow = {"fork": .75, "moon": .95, "shark": .6}.get(kind, 0)
                base = min(h * .25, .6)
                wide = base + (spread - base) * min(1, t) ** (.8 if hollow else 1.1)
                if kind == "round":
                    wide = (spread - .5) * math.sin(min(1, t * .75 + .25) * math.pi) ** .5 if t < 1 else 0
                inside = a <= wide and not (hollow and t > .35 and a < spread * hollow * (t - .35) / .65)
                if kind == "shark" and d < 0:
                    inside = a <= wide * .55 and t < .7
                if inside:
                    return "fin", s, d, wide
        for key, sign in (("dorsal", 1), ("anal", -1)):
            for start, stop, height in look.get(key, ()):
                if d * sign > 0 and start <= s <= stop:
                    t = (s - start) / (stop - start)
                    rise = max(.8, height - .5) * min(1, t / .25 + .35) * (1 - .55 * max(0, t - .4) / .6)
                    if look.get("spiny") and key == "dorsal":
                        rise *= .72 + .28 * (math.sin(s * length * 3.1) > 0)
                    if a <= half + rise:
                        return "fin", s, d, half + rise
        return None

    gill_from = .27 + bill * .7 if look["body"] != "snout" else .38
    out = Image.new("RGBA", (SIZE, SIZE))
    kinds = {}
    for py in range(SIZE):
        for px in range(SIZE):
            hits = [m for j in range(SUB) for i in range(SUB) if (m := material(px + (i + .5) / SUB, py + (j + .5) / SUB))]
            if len(hits) < SUB * SUB * (.4 if long_body or h < 1.6 else .5):
                continue
            kind = "body" if sum(m[0] == "body" for m in hits) * 2 >= len(hits) else "fin"
            same = [m for m in hits if m[0] == kind]
            s, d, half = (sum(m[i] for m in same) / len(same) for i in (1, 2, 3))
            r = d / max(half, .1)
            if kind == "fin":
                # 지느러미 살. 꼬리는 가운데가 어둡고 끝이 밝다
                color = shade(fin, (.22 if abs(r) > .45 else -.12) if s > tail_from else .22 if int(s * spine.length) % 2 else -.02)
            else:
                color = shade(back, .06) if r > .3 else side if r > -.34 else belly
                color = pattern(look, color, px, py, s, r)
                if not long_body and GILL[0] < s - gill_from < GILL[1] and h > 1.6:
                    color = shade(color, -.3)
            kinds[px, py] = (kind, s, r)
            out.putpixel((px, py), (*color, 255))

    # 테두리: 몸 바깥 한 픽셀. 빛을 받는 왼쪽 위는 조금 밝다
    done = out.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if (x, y) in kinds:
                continue
            near = [(kinds[p][0], p, kinds[p][1]) for p in ((x + 1, y), (x, y + 1), (x - 1, y), (x, y - 1)) if p in kinds]
            if not near:
                continue
            lit = all(p[0] > x or p[1] > y for _, p, _ in near)
            edge = fin if all(kind == "fin" for kind, _, _ in near) else back
            color = outline(edge, -.45 if lit else -.62)
            if look.get("fin_edge") and all(kind == "fin" and at < tail_from for kind, _, at in near):
                color = rgb(look["fin_edge"])
            done.putpixel((x, y), (*color, 255))
    details(look, done, body_half, spine, h)
    return done


def outline(color, amount):
    """밝은 색의 테두리도 배경과 갈리게 충분히 어둡게 한다."""
    color = shade(color, amount)
    light = sum(color) / 3
    return color if light <= 78 else tuple(int(c * 78 / light) for c in color)


def pattern(look, color, px, py, s, r):
    """몸통의 무늬."""
    if look.get("scales") and (px + py) % 2 and -.6 < r < .8:
        color = tuple((a + b) // 2 for a, b in zip(color, rgb(look["scales"])))
    if look.get("rear") and s > .5 and (s > .68 or (px + py) % 2):
        color = shade(rgb(look["rear"]), .1 * r)
    if look.get("mottle") and (px + 2 * py) % 5 < 2 and (px - py) % 4 < 2 and .28 < s and r > -.4:
        color = rgb(look["mottle"])
    if "bars" in look and .2 < s < .84 and r > -.55:
        code, count = look["bars"]
        if .3 < s and (s - .3) / .54 * count % 1 < .45:
            color = rgb(code)
    if look.get("ovals") and .22 < s < .84 and abs(r) < .4 and (s - .2) / .64 * 4 % 1 < .5:
        color = rgb(look["ovals"])
    if look.get("spots") and .28 < s and r > -.45 and (px + 2 * py) % 5 == 0:
        color = rgb(look["spots"])
    if look.get("line") and .3 < s < .86 and -.3 < r < .26:
        color = rgb(look["line"])
    if look.get("dots") and .3 < s < .86 and r > -.2 and (px + 2 * py) % 5 == 2:
        color = rgb(look["dots"])
    if look.get("scutes") and .3 < s < .84 and r > .45 and (px + py) % 3 == 0:
        color = rgb(look["scutes"])
    if look.get("cheek") and .2 < s < .3 and abs(r) < .5:
        color = rgb(look["cheek"])
    return color


def details(look, image, body_half, spine, h):
    """눈, 입, 수염처럼 한 픽셀로 찍는 것."""
    def spot(s, d):
        """등뼈의 s 자리에서 d만큼 떨어진 픽셀."""
        target = s * spine.length
        i = next((i for i, at in enumerate(spine.at) if at >= target), len(spine.at) - 1)
        i = max(1, i)
        a, b = spine.points[i - 1], spine.points[i]
        size = math.dist(a, b) or 1e-6
        ux, uy = (b[0] - a[0]) / size, (b[1] - a[1]) / size
        t = target - spine.at[i - 1]
        return int(a[0] + ux * t + uy * d), int(a[1] + uy * t - ux * d)

    def put(place, color):
        if 0 <= place[0] < SIZE and 0 <= place[1] < SIZE:
            image.putpixel(place, (*color, 255))

    bill = look.get("bill", 0)
    head = bill + .13 * (1 - bill) if look["body"] != "snout" else .27
    if look.get("wing"):
        # 펼친 가슴지느러미
        wing = []
        for i in range(6):
            for j in range(3):
                x, y = spot(.34 + i * .05 + j * .055, -(h * .2 + i * 1.0))
                feather = shade(rgb(look["wing"]), -.25 if j == 1 else .2)
                for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    if 0 <= nx < SIZE and 0 <= ny < SIZE and not image.getpixel((nx, ny))[3]:
                        put((nx, ny), outline(rgb(look["c"].split()[0]), -.45))
                wing.append(((x, y), feather))
        for place, feather in wing:
            put(place, feather)
    if look.get("pectoral"):
        for i in range(int(look["pectoral"] * 1.5)):
            fin = rgb(look["c"].split()[3])
            put(spot(.38 + i * .05, -h * .1 - i * .8), shade(fin, .5))
            put(spot(.45 + i * .05, -h * .1 - i * .8), shade(fin, -.35))
    if look.get("whiskers"):
        for start, bend in ((.06, -.5),) if look["body"] != "snout" else ((.12, -.4), (.2, -.4)):
            for i in range(3 if look["body"] != "snout" else 2):
                edge = max(body_half(start, -1), .4)
                put(spot(start + i * .03, bend - edge - i * .7), shade(rgb(look["whiskers"]), -.12 * i))
    if look.get("gills"):
        for s in (.16, .22, .28):
            for i in range(3):
                put(spot(s + .02 + i * .02, h * .9 + i * .8), shade(rgb(look["gills"]), -.3 if i == 2 else .1))
    if look.get("legs"):
        for s, d in ((.36, -h - .4), (.37, -h - 1.3), (.72, -h - .4), (.73, -h - 1.3)):
            put(spot(s, d), shade(rgb(look["legs"]), -.12))
    if look.get("teeth"):
        for s, d in ((.04, -1.2), (.12, -1.7)):
            put(spot(s, d), (248, 248, 240))
    if look.get("jaw"):
        put(spot(.08, -h * .35), shade(rgb(look["c"].split()[0]), -.55))
    if not look.get("blind"):
        eye = spot(head, h * (.35 if not look.get("long") else .1))
        put((eye[0] + 1, eye[1]), (244, 244, 236))
        put(eye, (12, 12, 16))
        if look.get("two_eyes"):
            put(spot(head + .1, h * .05), (16, 16, 20))
