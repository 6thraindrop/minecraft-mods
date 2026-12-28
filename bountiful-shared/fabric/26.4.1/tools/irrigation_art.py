"""급수 장치의 그림과, 그 그림을 입힌 모델의 조각들. 좌표는 모두 16칸 기준이다."""
import math

from PIL import Image

# 어두운 색부터 밝은 색까지
COPPER = "7a3b28 944a33 b0603f c77354 db8566 f0a184"
IRON = "6f7076 94969b b4b6ba cfd1d4 e6e7e9 fafafa"
GOLD = "a8651c cf8f24 edb52c fbd543 ffe96a fff7b0"
DIAMOND = "14868c 1fb0b3 3cd3d3 68ecdf 9ff7e9 dcfff8"
NETHERITE = "1c1718 2c2526 3b3435 4b4547 5e585b 7b7374"
BRASS = "7d5418 a3742a c2933a d9b04f edcb73 fae6a8"
RED = "5e1414 861c1a ab2a24 c93a30 de5546 f08a74"
STEEL = "2b2e36 3a3e48 4a4f5a 5c626e 70767f 8a9097"
GLASS = "141a26 1b2434 243146 33445f 5f7596 9db4cf"
WATER = "1f7fd0 2f9fe6 4cc0f5 7adcff a6edff e2fbff"
HOLE = "2e1710"

SIDES = ("down", "up", "north", "south", "west", "east")


def color(palette, shade):
    return (*bytes.fromhex(palette.split()[max(0, min(5, shade))]), 255)


def blank(height=16):
    return Image.new("RGBA", (16, height))


def stamp(image, left, top, palette, rows):
    """숫자로 적은 밝기를 그대로 찍는다. 점은 비워 두고 o는 구멍이다."""
    for y, row in enumerate(rows):
        for x, shade in enumerate(row):
            if shade != ".":
                image.putpixel((left + x, top + y), (*bytes.fromhex(HOLE), 255) if shade == "o" else color(palette, int(shade)))


# ---- 그림 ----

def pipe():
    """왼쪽 6칸은 관, 그 옆 2칸은 이음 고리의 옆면, 오른쪽 위는 갈라지는 곳, 오른쪽 아래는 관의 끝."""
    image = blank()
    tube = "135431"
    worn = {3: "134431", 8: "135331", 9: "125431", 13: "134431"}
    stamp(image, 0, 0, COPPER, [worn.get(y, tube) for y in range(16)])
    stamp(image, 6, 0, COPPER, ["43", "54", "54", "43", "43", "32", "32", "21"])
    stamp(image, 8, 0, COPPER, ["55444443", "53333332", "43522531", "43233231", "43233231", "43522531", "43333331", "32111111"])
    stamp(image, 8, 8, COPPER, ["55444443", "54333332", "43o00o31", "430oo031", "430oo031", "43o00o31", "43333321", "32111111"])
    return image


def pump():
    """구리 틀에 강철판을 끼우고 가운데에 놋쇠 테를 두른 둥근 창을 냈다. 창은 물이 없어 어둡다."""
    image = blank()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            lit = x + y < 15
            if edge == 0:
                pixel = color(COPPER, 5 if lit else 1)
            elif edge == 1:
                pixel = color(COPPER, 3 + ((x * 3 + y * 5) % 7 == 0))
            elif edge == 2:
                pixel = color(COPPER, 1 if lit else 4)
            else:
                pixel = color(STEEL, 2 + ((x * 7 + y * 3) % 11 == 0) - (y in (3, 12)))
            distance = math.hypot(x - 7.5, y - 7.5)
            if distance <= 3.7:
                pixel = color(GLASS, 4 if (x, y) in ((6, 5), (5, 6)) else 0 if distance > 3 else 2 if x + y < 14 else 1)
            elif distance <= 5:
                pixel = color(BRASS, round(2.6 - (x + y - 15) * 0.32))
            image.putpixel((x, y), pixel)
    for x in (1, 14):
        for y in (1, 14):
            image.putpixel((x, y), color(COPPER, 0))
    return image


FRAMES = 8


def pump_light():
    """창 안에서 출렁이는 물. 위에서 아래로 한 장면씩 이어 붙인 움직이는 그림이다."""
    image = blank(16 * FRAMES)
    for frame in range(FRAMES):
        turn = frame / FRAMES * 2 * math.pi
        bubbles = {(6, 10 - frame % 6), (9, 10 - (frame + 3) % 6)}
        for y in range(16):
            for x in range(16):
                distance = math.hypot(x - 7.5, y - 7.5)
                if distance <= 3.7:
                    wave = math.sin((x + 2 * y) * math.pi / 5 + turn)
                    shade = 5 if (x, y) in bubbles else 1 if distance > 3 else round(2.5 + wave)
                    image.putpixel((x, 16 * frame + y), color(WATER, shade))
    return image


TANK_LEVELS = 8


def frame(inside):
    """구리 틀을 두르고, 안쪽 12칸은 inside(x, y)가 고른 색으로 채운다."""
    image = blank()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            lit = x + y < 15
            pixel = inside(x, y)
            if edge == 0:
                pixel = color(COPPER, 5 if lit else 1)
            elif edge == 1:
                pixel = color(COPPER, 3 - (not lit) + ((x * 3 + y * 5) % 7 == 0))
            image.putpixel((x, y), pixel)
    for x in (1, 14):
        for y in (1, 14):
            image.putpixel((x, y), color(COPPER, 0))
    return image


def tank_side(level):
    """유리창으로 물의 높이가 보이는 탱크의 옆면. 오른쪽에 놋쇠 눈금이 있다."""
    top = 14 - round(12 * level / TANK_LEVELS)

    def inside(x, y):
        if x == 13 and y % 3 == 1:
            return color(BRASS, 4)
        shine = x - 2 in (1, 2) and y < 12 or x == 6 and y in (3, 4, 5)
        if y < top:
            return color(GLASS, (3 if shine else 1) + (y == 2))
        depth = 0 if y > 11 else 1
        return color(WATER, 4 if y == top else depth + shine + ((x * 5 + y * 3) % 11 == 0))

    return frame(inside)


def tank_end():
    """강철 뚜껑 가운데에 빗물을 받는 구멍이 뚫린 윗면. 아랫면에도 쓴다."""
    def inside(x, y):
        distance = math.hypot(x - 7.5, y - 7.5)
        if distance <= 2.7:
            return color(GLASS, 2 if (x + y) % 2 else 0)
        if distance <= 4:
            return color(BRASS, round(2.6 - (x + y - 15) * 0.32))
        return color(STEEL, 3 + ((x * 7 + y * 3) % 11 == 0) - (x + y > 18))

    return frame(inside)


def inlet_front(is_open):
    """물이 나오는 네모난 구멍. 열리면 물이 보이고, 닫히면 빨간 문이 내려온다."""
    def inside(x, y):
        if 4 <= x <= 11 and 5 <= y <= 12:
            if x in (4, 11) or y in (5, 12):
                return color(BRASS, 4 if x == 4 or y == 5 else 1)
            if is_open:
                return color(WATER, 0 if y == 6 else 1 + ((x * 2 + y) % 5 == 0) + (x in (6, 9)))
            return color(RED, 4 if y == 6 else 1 if y in (8, 10) else 3 - (x > 8))
        return color(STEEL, 3 + ((x * 7 + y * 3) % 11 == 0) - (y > 12))

    return frame(inside)


def inlet_side():
    """파이프가 붙는 면. 가운데에 이음 구멍이 있다."""
    def inside(x, y):
        if 5 <= x <= 10 and 5 <= y <= 10:
            if x in (5, 10) or y in (5, 10):
                return color(COPPER, 5 if x == 5 or y == 5 else 1)
            return (*bytes.fromhex(HOLE), 255)
        return color(STEEL, 3 + ((x * 7 + y * 3) % 11 == 0) - (x + y > 18))

    return frame(inside)


def valve():
    """왼쪽 위는 놋쇠 몸통, 그 옆은 손잡이 축."""
    image = blank()
    stamp(image, 0, 0, BRASS, ["55444443", "51333312", "43444331", "43433231", "43433231", "43322231", "41333311", "32111110"])
    stamp(image, 8, 0, BRASS, ["5443", "4332", "4332", "3221"])
    stamp(image, 8, 4, BRASS, ["4332", "3221"])
    return image


def handle():
    """위 두 줄은 손잡이의 앞, 셋째 줄은 옆, 그 아래는 끝의 잡는 곳."""
    image = blank()
    stamp(image, 0, 0, RED, ["344444444443", "233322223332", "122222222221"])
    stamp(image, 0, 4, RED, ["5443", "4332", "3221"])
    return image


def sprinkler(palette):
    """왼쪽 위는 머리의 윗면, 그 아래는 옆면과 꼭지, 오른쪽은 팔과 노즐."""
    image = blank()
    stamp(image, 0, 0, palette, ["554443", "543332", "433332", "433331", "433321", "322111"])
    stamp(image, 0, 6, palette, ["554443", "433332", "221110"])
    stamp(image, 0, 9, palette, ["554", "543", "432"])
    stamp(image, 0, 12, palette, ["543", "321"])
    stamp(image, 6, 0, palette, ["4444", "3322", "2211"])
    stamp(image, 10, 0, palette, ["54", "42", "54", "32", "21"])
    stamp(image, 12, 0, palette, ["55", "53"])
    stamp(image, 6, 4, palette, ["1111", "1000"])
    return image


# ---- 모델 조각 ----

def part(low, high, texture, faces):
    """faces는 면마다 (그림 자리, 돌리는 각도). 적지 않은 면은 그리지 않는다."""
    return {"from": low, "to": high, "faces": {
        side: {"uv": uv, "texture": f"#{texture}", **({"rotation": turn} if turn else {})} for side, (uv, turn) in faces.items()
    }}


def tube(axis, low, high, radius=3):
    """축을 따라 뻗은 관. 밝은 줄이 관을 따라가도록 그림을 돌린다."""
    left, right = 3 - radius, 3 + radius
    a, b = 8 - radius, 8 + radius
    along, across = ([left, low, right, high], 0), ([left, low, right, high], 90)
    if axis == "z":
        return part([a, a, low], [b, b, high], "pipe", {"up": along, "down": along, "west": across, "east": across})
    return part([a, low, a], [b, high, b], "pipe", {side: along for side in ("north", "south", "west", "east")})


def collar(axis, low, high, radius=4):
    """관의 끝을 두른 이음 고리."""
    a, b = 8 - radius, 8 + radius
    strip, turned, end = ([6, 0, 7, 8], 0), ([6, 0, 7, 8], 90), ([8, 8, 16, 16], 0)
    if axis == "z":
        return part([a, a, low], [b, b, high], "pipe", {"up": turned, "down": turned, "west": strip, "east": strip, "north": end, "south": end})
    return part([a, low, a], [b, high, b], "pipe", {"up": end, "down": end, **{side: turned for side in ("north", "south", "west", "east")}})


def solid(low, high, texture, top, side, bottom=None):
    """윗면과 옆면, 아랫면에 정해진 자리를 입힌 상자."""
    return part(low, high, texture, {"up": (top, 0), "down": (bottom or top, 0), **{face: (side, 0) for face in ("north", "south", "west", "east")}})


def joint():
    """파이프가 꺾이거나 갈라지거나 끝나는 곳."""
    return solid([4.5, 4.5, 4.5], [11.5, 11.5, 11.5], "pipe", [8, 0, 16, 8], [8, 0, 16, 8])


def valve_parts(is_open):
    """위아래로 뻗은 밸브. 북쪽의 손잡이가 관과 나란하면 열림, 가로지르면 막힘이다."""
    bar, edge, cap = [0, 0, 12, 2], [0, 2, 12, 3], [0, 0, 1, 2]
    grip_face, grip_side = [0, 4, 4, 7], [0, 6, 4, 7]
    parts = [
        tube("y", 1, 15), collar("y", 0, 1), collar("y", 15, 16),
        solid([4, 4, 4], [12, 12, 12], "body", [0, 0, 8, 8], [0, 0, 8, 8]),
        solid([6, 6, 2.5], [10, 10, 4], "body", [8, 4, 12, 6], [8, 0, 12, 4]),
        solid([7, 7, 1.5], [9, 9, 2.5], "body", [8, 4, 10, 5], [8, 0, 10, 2]),
    ]
    if is_open:
        parts.append(part([7, 2, 0.5], [9, 14, 1.5], "handle", {
            "north": (bar, 90), "south": (bar, 90), "west": (edge, 90), "east": (edge, 90), "up": (cap, 90), "down": (cap, 90),
        }))
        grips = ([6.5, 1, 0.25], [9.5, 4, 1.75]), ([6.5, 12, 0.25], [9.5, 15, 1.75])
    else:
        parts.append(part([2, 7, 0.5], [14, 9, 1.5], "handle", {
            "north": (bar, 0), "south": (bar, 0), "up": (edge, 0), "down": (edge, 0), "west": (cap, 0), "east": (cap, 0),
        }))
        grips = ([1, 6.5, 0.25], [4, 9.5, 1.75]), ([12, 6.5, 0.25], [15, 9.5, 1.75])
    for low, high in grips:
        parts.append(solid(low, high, "handle", grip_side, grip_face))
    return parts


def sprinkler_parts():
    """구리 관 위에서 네 팔로 물을 뿌리는 머리. 재료의 색은 머리에만 나온다."""
    parts = [
        tube("y", 1, 6, 2), collar("y", 0, 1, 3),
        solid([5.5, 5, 5.5], [10.5, 6, 10.5], "head", [6, 4, 10, 6], [6, 4, 10, 5]),
        solid([5, 6, 5], [11, 9, 11], "head", [0, 0, 6, 6], [0, 6, 6, 9], [6, 4, 10, 6]),
        solid([6.5, 9, 6.5], [9.5, 11, 9.5], "head", [0, 9, 3, 12], [0, 12, 3, 14]),
    ]
    arm, arm_turned, arm_side, tip = ([6, 0, 10, 2], 0), ([6, 0, 10, 2], 90), ([6, 1, 10, 3], 0), ([10, 0, 12, 2], 0)
    for low, high in (([1, 7, 7], [5, 8.5, 9]), ([11, 7, 7], [15, 8.5, 9])):
        parts.append(part(low, high, "head", {"up": arm, "down": arm_side, "north": arm_side, "south": arm_side, "west": tip, "east": tip}))
    for low, high in (([7, 7, 1], [9, 8.5, 5]), ([7, 7, 11], [9, 8.5, 15])):
        parts.append(part(low, high, "head", {"up": arm_turned, "down": arm_turned, "west": arm_side, "east": arm_side, "north": tip, "south": tip}))
    for x, z in ((1, 7), (13, 7), (7, 1), (7, 13)):
        parts.append(solid([x, 8.5, z], [x + 2, 10, z + 2], "head", [12, 0, 14, 2], [10, 2, 12, 4]))
    return parts
