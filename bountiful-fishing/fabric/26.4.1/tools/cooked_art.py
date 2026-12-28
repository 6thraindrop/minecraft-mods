"""익힌 것의 그림. 날것의 그림에서 모양과 무늬를 그대로 두고, 익었을 때의 색으로 바꾼다.

물고기와 오징어는 노릇하게 굽고 석쇠 자국을 낸다. 게와 새우는 붉게, 문어류는 자주색으로 익는다.
조개, 고둥, 성게, 멍게는 벌어진 껍데기 안에 살이 보이게 seafood_art.py에서 따로 그린다.
"""
import art
import seafood_art
import shoal_art
from fish_art import rgb, shade

SIZE = 16
# 어두운 곳에서 밝은 곳까지의 색
GOLDEN = "4c2410 84481c b87434 e0a858 f8dca4"
RED = "5c0808 b01c0c ec3c14 fc7840 fcc898"
PURPLE = "3c1424 7c2c44 b85068 e08c94 fcd4cc"
TOASTED = "5c3018 a0602c dca060 f4d09c fcf0dc"
DRY = "3c2c1c 80643c b89c68 dcc894 f4e8c4"
BROWN = "24140c 4c2c18 784828 a87444 dcb078"

CRUSTACEANS = "crab lobster shrimp crayfish freshwater_prawn swimming_crab snow_crab spiny_lobster mantis_shrimp mitten_crab".split()
CEPHALOPODS = {"octopus": PURPLE, "long_arm_octopus": PURPLE, "webfoot_octopus": PURPLE, "squid": TOASTED, "cuttlefish": TOASTED, "sea_cucumber": BROWN}


def ramp(codes, t):
    colors = [rgb(code) for code in codes.split()]
    place = min(max(t, 0), 1) * (len(colors) - 1)
    i = min(int(place), len(colors) - 2)
    return tuple(round(a + (b - a) * (place - i)) for a, b in zip(colors[i], colors[i + 1]))


def tinted(raw, codes, keep):
    """밝기에 따라 색을 새로 입힌다. keep만큼은 원래 색을 남겨 종마다 색이 조금씩 다르다."""
    out = raw.copy()
    lights = sorted(sum(p[:3]) for p in raw.get_flattened_data() if p[3])
    low, high = lights[0], max(lights[int(len(lights) * .96)], lights[0] + 1)
    for y in range(SIZE):
        for x in range(SIZE):
            *color, alpha = raw.getpixel((x, y))
            if alpha and max(color) > 30:
                new = ramp(codes, (sum(color) - low) / (high - low))
                out.putpixel((x, y), (*(round(a * (1 - keep) + b * keep) for a, b in zip(new, color)), 255))
    return out


def inside(image, x, y):
    return all(0 <= a < SIZE and 0 <= b < SIZE and image.getpixel((a, b))[3] for a, b in ((x, y), (x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))


def grilled(image):
    """몸통을 가로지르는 석쇠 자국. 테두리와 눈은 건드리지 않는다."""
    out = image.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if inside(image, x, y) and (x - y) % 6 in (0, 1) and x - y > -5 and max(image.getpixel((x, y))[:3]) > 60:
                out.putpixel((x, y), (*shade(image.getpixel((x, y))[:3], -.45), 255))
    return out


def dried(name, raw):
    """말린 것. 따로 그린 것이 없으면 날것을 마른 색으로 바꾼다."""
    return shoal_art.draw(f"dried_{name}") if f"dried_{name}" in shoal_art.DRAWN else tinted(raw, DRY, .15)


def draw(name, raw):
    if f"cooked_{name}" in seafood_art.SHAPES:
        return seafood_art.draw(f"cooked_{name}")
    if name == "shrimp":
        # 가져온 분홍 새우는 익은 모습이라 여기에 쓴다
        raw = art.borrowed("cooked_shrimp")
    if name in CRUSTACEANS:
        return tinted(raw, RED, 0)
    if name in CEPHALOPODS:
        cooked = tinted(raw, CEPHALOPODS[name], .1)
        return cooked if CEPHALOPODS[name] == PURPLE else grilled(cooked)
    return grilled(tinted(raw, GOLDEN, .36))
