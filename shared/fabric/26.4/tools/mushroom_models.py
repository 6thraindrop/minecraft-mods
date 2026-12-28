"""버섯의 입체 모델. 통나무 옆면에서 자라는 모양은 남쪽(z=16)이 통나무이고 북쪽으로 자라 나온다.
통나무 윗면과 배지에서 자라는 모양은 바닥(y=0)에서 위로 선다.

그림은 16x16을 네 칸으로 나눠 쓴다: 왼쪽 위 갓 윗면, 오른쪽 위 갓 옆면, 왼쪽 아래 갓 밑면, 오른쪽 아래 자루.
윗면 그림은 갓의 가운데에 맞춰 붙이므로, 상자를 여러 개 겹쳐도 무늬가 이어진다.
"""
import math

import numpy as np
from PIL import Image

from pixel import ramp

SIZES = (0.42, 0.62, 0.82, 1)
PARTS = {"top": (0, 0), "side": (8, 0), "under": (0, 8), "stem": (8, 8)}
WALL = 16
# 45도로 기울이면 면의 방향이 반반으로 갈려 밝기가 들쭉날쭉해지므로 조금 덜 기울인다
LEAN = -40
DROOP = -22.5


def box(low, high, center, sides="side", top="top", under="under", rotation=None, back=False):
    """상자 하나. back이 아니면 통나무에 닿는 뒷면을 뺀다. center는 그림의 가운데가 놓일 x, 갓의 맨 위 y, 그림의 가운데가 놓일 z."""
    cx, crown, cz = center
    across = lambda l, h, c: [min(max(v - c + 4, 0), 8) for v in (l, h)]
    x, z = across(low[0], high[0], cx), across(low[2], high[2], cz)
    down = [min(max(crown - v, 0), 8) for v in (high[1], low[1])]
    faces = {}
    for face, u, v, part in (("up", x, z, top), ("down", x, z, under), ("north", x, down, sides), ("west", z, down, sides), ("east", z, down, sides), ("south", x, down, sides)):
        if face == "south" and not back:
            continue
        px, py = PARTS[part]
        faces[face] = {"uv": [round(n, 3) for n in (px + u[0], py + v[0], px + u[1], py + v[1])], "texture": "#plant"}
    part = {"from": [round(n, 3) for n in low], "to": [round(n, 3) for n in high], "faces": faces}
    if rotation:
        part["rotation"] = rotation
    return part


def disc(x, z, r, bottom, top, crown, rotation):
    """모서리를 깎은 둥근 판. 상자 두 개를 십자로 겹친다."""
    return [box([x - a, bottom + e, z - b], [x + a, top - e, z + b], (x, crown, z), rotation=rotation) for a, b, e in ((r, r * 0.62, 0), (r * 0.62, r, 0.01))]


def stalk(x, y, s, stem, length, lean):
    t = stem * s / 2
    top = y + length * s
    return box([x - t, y - 1.5, WALL - t], [x + t, top, WALL + t], (x, top, WALL), "stem", "stem", "stem", lean)


def capped(x, y, s, cap, height, stem, length):
    """나무에서 비스듬히 위로 뻗은 자루와, 위로 갈수록 좁아지는 둥근 갓."""
    lean = {"origin": [x, y, WALL], "axis": "x", "angle": LEAN}
    r, h, base = cap * s / 2, height * s, y + length * s
    crown = base + h
    return [
        stalk(x, y, s, stem, length, lean),
        *disc(x, WALL, r, base, base + h * 0.55, crown, lean),
        *disc(x, WALL, r * 0.72, base + h * 0.55, crown, crown, lean),
    ]


def shelf(x, y, s, width, depth, thick):
    """선반처럼 옆으로 펼쳐진 반원 모양 갓. 앞쪽이 조금 처져서 앞에서도 윗면이 보이고, 뒤쪽은 통나무 속에 묻힌다."""
    droop = {"origin": [x, y, WALL], "axis": "x", "angle": DROOP}
    w, d, t = width * s / 2, depth * s, thick * s
    parts = []
    for near, far, half, e in ((-1, 0.5, 1, 0), (0.5, 0.8, 0.8, 0.01), (0.8, 1, 0.5, 0.02)):
        back = WALL + 1 if near < 0 else WALL - d * near
        # 윗면 그림의 아래쪽 가운데가 통나무에 닿는 자리에 온다
        parts.append(box([x - w * half, y + e, WALL - d * far], [x + w * half, y + t - e, back], (x, y + t, WALL - 4), rotation=droop))
    return parts


# ---- 윗면과 배지 ----

def tilt(x, z, axis, angle):
    return {"origin": [x, 0, z], "axis": axis, "angle": angle}


def standing(cap, height, stem, length, spots=None, grow=1.12):
    """바닥에서 곧게 서는 버섯 무리."""
    def draw(stage):
        parts = []
        for x, z, k, axis, angle in (spots or STANDS)[: (1, 2, 3, 3)[stage]]:
            s = SIZES[stage] * k * grow
            lean = tilt(x, z, axis, angle)
            r, h, t, base = cap * s / 2, height * s, stem * s / 2, length * s
            crown = base + h
            parts.append(box([x - t, -1, z - t], [x + t, base, z + t], (x, base, z), "stem", "stem", "stem", lean, True))
            for scale, low, high in ((1, base, base + h * 0.55), (0.72, base + h * 0.55, crown)):
                for a, b, e in ((r * scale, r * scale * 0.62, 0), (r * scale * 0.62, r * scale, 0.01)):
                    parts.append(box([x - a, low + e, z - b], [x + a, high - e, z + b], (x, crown, z), rotation=lean, back=True))
        return parts
    return draw


def enoki_standing(stage):
    s, parts = SIZES[stage], []
    for x, z, n, axis, angle in ((8, 8, 9, "x", 3), (6.4, 7.2, 7.4, "z", 11), (9.8, 8.8, 7.8, "z", -10), (7.4, 9.8, 6.4, "x", 13), (8.8, 6.2, 6.8, "x", -12), (5.4, 9, 5, "z", 18), (10.8, 6.8, 5.4, "z", -17))[: (3, 5, 7, 7)[stage]]:
        x, z, lean = 8 + (x - 8) * s, 8 + (z - 8) * s, tilt(8 + (x - 8) * s, 8 + (z - 8) * s, axis, angle)
        t, r, top, h = 0.6 * s, 1.3 * s, n * s, 1.8 * s
        parts.append(box([x - t, -1, z - t], [x + t, top, z + t], (x, top, z), "stem", "stem", "stem", lean, True))
        parts.append(box([x - r, top, z - r], [x + r, top + h, z + r], (x, top + h, z), rotation=lean, back=True))
    return parts


def lions_mane_standing(stage):
    s = SIZES[stage]
    y, parts = 5.6 * s, []
    for w, b, t, d in ((4.6, 2.2, 2.8, 3.4), (3.4, 2.2, 2.8, 4.6), (3.6, 3, 4.2, 3.6)):
        parts.append(box([8 - w * s, y - b * s, 8 - d * s], [8 + w * s, y + t * s, 8 + d * s], (8, y + 4.2 * s, 8), back=True))
    # 둘레를 따라 바닥까지 늘어진 수염
    for i in range(12):
        a = math.radians(i * 30 + 10)
        x, z, top, low = 8 + 4.1 * s * math.cos(a), 8 + 4.1 * s * math.sin(a), y - 1.2 * s, (i * 5 % 3) * 0.5 * s
        parts.append(box([x - 0.5 * s, low, z - 0.5 * s], [x + 0.5 * s, top, z + 0.5 * s], (x, top, z), "stem", "stem", "stem", back=True))
    return parts


def truffle_standing(stage):
    s, parts = SIZES[stage], []
    for x, z, r, d in ((6, 6.4, 3.4, 4.4), (11.4, 9.4, 2.9, 3.6), (6.2, 12, 2.3, 2.6))[: (1, 2, 3, 3)[stage]]:
        r, d = r * s, d * s
        for a, b, high in ((1, 0.62, 0.72), (0.62, 1, 0.71), (0.7, 0.7, 1)):
            parts.append(box([x - r * a, 0, z - r * b], [x + r * a, d * high, z + r * b], (x, d, z), back=True))
    return parts


# 놓는 자리 x, z, 크기, 기울기
STANDS = ((6, 7, 1, "z", 8), (11.4, 10.4, 0.8, "z", -12), (6.6, 12.2, 0.64, "x", 14))
FANS = ((6.6, 6.4, 1, "x", -20), (10.8, 9.4, 0.86, "z", -22), (6, 11.2, 0.74, "x", 22))


# ---- 통나무 옆면 ----

def many(shape, spots):
    """어릴 때는 앞의 것부터 나고, 자라면서 수가 늘어난다."""
    return lambda stage: [part for spot in spots[: (1, 2, len(spots), len(spots))[stage]] for part in shape(spot, SIZES[stage])]


def enoki(stage):
    spots = ((8, 4.6, 7), (5.4, 5.2, 6), (10.6, 5, 6.2), (6.7, 7, 5), (9.4, 7.2, 5.2), (3.8, 7, 4.4), (12.2, 7, 4.6))
    s, parts = SIZES[stage], []
    for i, (x, y, n) in enumerate(spots[: (3, 5, 7, 7)[stage]]):
        # 다발의 자루마다 기울기를 조금씩 달리한다
        lean = {"origin": [x, y, WALL], "axis": "x", "angle": LEAN + (0, 7, -3, 10, 4, 12, 8)[i]}
        top = y + n * s
        r, h = 1.25 * s, 1.7 * s
        parts += [stalk(x, y, s, 1.1, n, lean), box([x - r, top, WALL - r], [x + r, top + h, WALL + r], (x, top + h, WALL), rotation=lean)]
    return parts


def lions_mane(stage):
    s = SIZES[stage]
    middle = (8, 9 + 4.4 * s, WALL - 3 * s)
    parts = [box([8 - w * s, 9 - b * s, WALL - d * s], [8 + w * s, 9 + t * s, WALL], middle) for w, b, t, d in ((4.4, 2, 2.6, 4.6), (3.4, 3, 4.4, 4), (3.3, 2.4, 3.2, 5.8))]
    # 아래로 늘어진 수염. 가운데가 가장 길다
    for i, (x, z, n) in enumerate(((-3.6, 3.4, 2.4), (-2.2, 5, 3.6), (-0.7, 5.2, 4.8), (0.8, 5, 4), (2.3, 5.1, 3.4), (3.6, 3.6, 2.2), (-2.9, 2, 3), (-1.2, 3, 5.4), (0.4, 2.6, 5), (1.8, 3, 4.6), (3, 1.8, 2.8))[: (6, 8, 11, 11)[stage]]):
        top = 9 - 1.9 * s
        parts.append(box([8 + (x - 0.5) * s, top - n * s, WALL - (z + 0.5) * s], [8 + (x + 0.5) * s, top, WALL - (z - 0.5) * s], (8 + x * s, top, WALL - z * s), "stem", "stem", "stem"))
    return parts


def truffle(stage):
    s, parts = SIZES[stage], []
    for x, y, r, d in ((5, 5.6, 3, 4), (10.8, 8.4, 3.3, 4.6), (6, 11.4, 2.3, 3))[: (1, 2, 3, 3)[stage]]:
        r, d = r * s, d * s
        for a, b, out in ((1, 0.62, 0.7), (0.62, 1, 0.69), (0.7, 0.7, 1)):
            parts.append(box([x - r * a, y - r * b, WALL - d * out], [x + r * a, y + r * b, WALL], (x, y + r, WALL - d / 2)))
    return parts


CAPS = ((9.6, 3, 1), (4.2, 6.6, 0.78), (11.8, 9.8, 0.68))
SHELVES = ((7, 4.4, 1), (10, 8.4, 0.88), (5.8, 12, 0.76))


def caps(cap, height, stem, length):
    return many(lambda spot, s: capped(spot[0], spot[1], s * spot[2], cap, height, stem, length), CAPS)


def shelves(width, depth, thick):
    return many(lambda spot, s: shelf(spot[0], spot[1], s * spot[2], width, depth, thick), SHELVES)


GROUND = {
    "shiitake": standing(7.6, 3, 1.8, 3),
    "matsutake": standing(6.4, 3, 2.8, 4),
    "king_oyster_mushroom": standing(5.8, 1.9, 3.2, 6),
    "button_mushroom": standing(6.6, 3.8, 2.6, 2),
    "neungi": standing(7.8, 2, 2.2, 3.6),
    "oyster_mushroom": standing(8.2, 1.8, 2, 3.4, FANS),
    "reishi": standing(8, 2.2, 1.7, 4.4, FANS),
    "wood_ear": standing(7.6, 1.7, 2, 1.4, FANS),
    "enoki": enoki_standing,
    "lions_mane": lions_mane_standing,
    "truffle": truffle_standing,
}

# 옆면 모양, 갓, 갓 테두리, 테두리가 시작되는 줄, 밑면, 자루, 무늬
KINDS = {
    "shiitake": (caps(7.6, 3, 1.8, 3), "#8a5631", "#c79a68", 2, "#ecdfc2", "#ecdfc2", "#e0bf92"),
    "matsutake": (caps(6.4, 3, 2.8, 4), "#c0925c", "#d8b384", 2, "#f1e6cd", "#f1e6cd", "#8f6438"),
    "king_oyster_mushroom": (caps(5.8, 1.9, 3.2, 5.4), "#b08055", "#c99c70", 1, "#f5eedd", "#f5eedd", None),
    "button_mushroom": (caps(6.6, 3.8, 2.4, 2), "#f1ecdf", "#e2d9c6", 3, "#c9a994", "#ece3d0", None),
    "neungi": (caps(7.8, 2, 2.2, 3.4), "#7f6144", "#cdb592", 1, "#d6c4af", "#c9b199", "#46302a"),
    "oyster_mushroom": (shelves(9.4, 7, 2.2), "#a89a8c", "#e2dacd", 1, "#efe8da", "#efe8da", None),
    "reishi": (shelves(9.4, 7.4, 2.8), "#b5432a", "#f0c878", 1, "#f3e3bd", "#7a2f1f", None),
    "wood_ear": (shelves(8.4, 6.2, 1.9), "#7a443b", "#b47c6a", 1, "#b98270", "#6e3b34", None),
    "enoki": (enoki, "#fdf7e4", "#f3e8c8", 1, "#efe3c2", "#ece0bd", None),
    "lions_mane": (lions_mane, "#f7f1e0", "#f3ebd6", 0, "#e3d7b6", "#fbf6e8", None),
    "truffle": (truffle, "#5c4a42", "#5c4a42", 0, "#40332d", "#40332d", "#8c7465"),
}
RINGED = ("oyster_mushroom", "reishi", "wood_ear")
ROUGH = ("truffle", "lions_mane")


def on_wall(crop, stage):
    return KINDS[crop][0](stage)


def on_ground(crop, stage):
    return GROUND[crop](stage)


def image(crop):
    _, top, rim, rim_row, under, stem, spots = KINDS[crop]
    colors = {name: ramp(color, 6) for name, color in (("top", top), ("rim", rim), ("under", under), ("stem", stem))}
    pixels = np.zeros((16, 16, 4), np.uint8)

    def put(part, i, j, color, level):
        x, y = PARTS[part]
        pixels[y + j, x + i] = (*colors[color][level], 255)

    for j in range(8):
        for i in range(8):
            noise = (i * 5 + j * 3 + i * j) % 7
            if crop in RINGED:
                # 통나무에 닿는 자리에서 바깥으로 퍼지는 나이테
                r = math.hypot(i - 3.5, 7.5 - j)
                color, level = ("rim", 3) if r > 6.4 else ("top", (2, 3, 2, 3, 4, 3, 4)[int(r)])
                put("top", i, j, color, level)
            elif crop in ROUGH:
                put("top", i, j, "top", 4 if noise < 2 else 2 if noise == 4 else 3)
            else:
                # 가운데가 밝고 가장자리로 갈수록 어두워서 볼록해 보인다
                r = math.hypot(i - 3.5, j - 3.5)
                put("top", i, j, "top", (4 if r < 1.8 else 3 if r < 3.4 else 2) - (noise == 3 and r > 1.8))
            if crop in ROUGH:
                put("side", i, j, "top", (4 if noise < 2 else 2 if noise == 4 else 3) - (j > 5))
            elif j < rim_row:
                put("side", i, j, "top", 3 if (i + j) % 5 else 2)
            else:
                put("side", i, j, "rim", 3 if i % 3 else 4)
            put("under", i, j, "under", 3 if i % 2 else 2)
            # 자루는 갓 바로 밑만 살짝 어둡고 세로결이 있다
            put("stem", i, j, "stem", 2 if j == 0 else (4, 3, 4, 4, 3, 4, 3, 4)[i])
    if spots:
        speckle = ramp(spots, 6)[3]
        dots = [(1, 2), (3, 1), (6, 1), (5, 3), (2, 5), (4, 6), (6, 5), (0, 4)]
        for i, j in dots:
            pixels[j, i] = (*speckle, 255)
        for i, j in ((1, 0), (4, 0), (6, 1), (2, 1)) if crop not in ROUGH else ((1, 1), (4, 2), (6, 4), (2, 5), (5, 6)):
            pixels[j, 8 + i] = (*speckle, 255)
    return Image.fromarray(pixels, "RGBA")
