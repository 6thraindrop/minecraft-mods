"""상자를 쌓아 블록 모양을 만든다. 직접 칠한 면은 그림 한 장에 모아 담는다.

자리는 앞에서 본 대로 적는다: X는 왼쪽에서 오른쪽, Y는 아래에서 위, Z는 앞에서 뒤이고 모두 0~16이다.
마인크래프트 모델은 앞이 북쪽이라 x만 뒤집힌다.
"""
import random
import zlib
from math import ceil

from PIL import Image, ImageColor

SIDES = ("north", "south", "east", "west", "up", "down")


def rgb(color):
    return ImageColor.getrgb(color)[:3]


def shade(color, amount):
    return tuple(max(0, min(255, round(c * (1 + amount)))) for c in rgb(color)) if isinstance(color, str) else tuple(
        max(0, min(255, round(c * (1 + amount)))) for c in color)


# ---- 칠하는 방법: (난수, 면, 너비, 높이)를 받아 그림을 돌려준다 ----

def flat(color, noise=0.06, edge=0.12):
    """조금 얼룩지고, 위쪽 가장자리는 밝고 아래쪽은 어두운 면."""
    def paint(rng, side, w, h):
        image = Image.new("RGB", (w, h))
        for x in range(w):
            for y in range(h):
                light = rng.uniform(-noise, noise)
                if h > 2:
                    light += edge if y == 0 else -edge if y == h - 1 else 0
                if w > 3 and x in (0, w - 1):
                    light -= edge / 2
                image.putpixel((x, y), shade(color, light))
        return image
    return paint


def wood(color, board=4, upright=False):
    """널빤지. board칸마다 홈이 있다."""
    def paint(rng, side, w, h):
        image = Image.new("RGB", (w, h))
        tones = [rng.uniform(-0.07, 0.07) for _ in range(40)]
        for x in range(w):
            for y in range(h):
                across, along = (x, y) if upright else (y, x)
                light = tones[across // board] + rng.uniform(-0.05, 0.05)
                if across % board == board - 1 and (w if upright else h) > board:
                    light -= 0.28
                elif (along + 5 * (across // board)) % 9 == 0:
                    light -= 0.08
                image.putpixel((x, y), shade(color, light))
        return image
    return paint


def bricks(color, joint, length=4, height=3):
    def paint(rng, side, w, h):
        image = Image.new("RGB", (w, h))
        tones = {}
        for x in range(w):
            for y in range(h):
                row = y // height
                along = x + (row % 2) * (length // 2)
                key = (row, along // length)
                tone = tones.setdefault(key, rng.uniform(-0.12, 0.12))
                gap = y % height == height - 1 or along % length == length - 1
                image.putpixel((x, y), shade(joint, rng.uniform(-0.05, 0.05)) if gap else shade(color, tone + rng.uniform(-0.04, 0.04)))
        return image
    return paint


def stripes(colors, width=2, upright=True):
    def paint(rng, side, w, h):
        image = Image.new("RGB", (w, h))
        for x in range(w):
            for y in range(h):
                image.putpixel((x, y), shade(colors[((x if upright else y) // width) % len(colors)], rng.uniform(-0.05, 0.05)))
        return image
    return paint


def speckle(colors):
    """여러 색 알갱이."""
    def paint(rng, side, w, h):
        image = Image.new("RGB", (w, h))
        for x in range(w):
            for y in range(h):
                image.putpixel((x, y), shade(rng.choice(colors), rng.uniform(-0.05, 0.05)))
        return image
    return paint


def art(rows, colors, noise=0.03):
    """글자 하나가 한 칸인 그림. 면의 크기와 꼭 맞아야 한다. 윗면은 앞에 선 사람이 보는 대로 적는다."""
    rows = rows.split()

    def paint(rng, side, w, h):
        assert len(rows) == h and all(len(row) == w for row in rows), (side, w, h, rows)
        image = Image.new("RGB", (w, h))
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                image.putpixel((x, y), shade(colors[letter], rng.uniform(-noise, noise)))
        return image.rotate(180) if side == "up" else image
    return paint


class Model:
    def __init__(self, name, particle):
        self.name = name
        self.particle = particle
        self.elements = []
        self.random = random.Random(zlib.crc32(name.encode()))

    def box(self, x1, y1, z1, x2, y2, z2, paint, turn=None, skip=(), **sides):
        """paint는 칠하는 방법이나 바닐라 그림 이름이다. front, back, left, right, up, down으로 면마다 바꾼다.

        turn=(축, 각도, (X, Y, Z))이면 그 점을 중심으로 돌린다.
        """
        assert x1 < x2 and y1 < y2 and z1 < z2, (x1, y1, z1, x2, y2, z2)
        named = {"front": "north", "back": "south", "left": "east", "right": "west", "up": "up", "down": "down"}
        paints = dict.fromkeys(SIDES, paint) | {named[side]: value for side, value in sides.items()}
        element = {"from": [16 - x2, y1, z1], "to": [16 - x1, y2, z2], "paints": {s: p for s, p in paints.items() if s not in {named[k] for k in skip}}}
        if turn:
            axis, angle, (x, y, z) = turn
            element["rotation"] = {"origin": [16 - x, y, z], "axis": axis, "angle": angle}
        self.elements.append(element)
        return self

    @staticmethod
    def _size(element, side):
        dx, dy, dz = (b - a for a, b in zip(element["from"], element["to"]))
        return {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}[side]

    def build(self, namespace):
        """(모델, 그림)을 만든다."""
        patches = []
        for element in self.elements:
            for side, paint in element["paints"].items():
                if callable(paint):
                    w, h = self._size(element, side)
                    patches.append((element, side, w, h, paint(self.random, side, ceil(w), ceil(h))))
        for size in (32, 64, 128):
            places = self._pack(patches, size)
            if places:
                break
        sheet = Image.new("RGB", (size, size), self.particle_color())
        textures = {"paint": f"{namespace}:block/{self.name}"}
        textures["particle"] = self.particle if isinstance(self.particle, str) and ":" in self.particle else "#paint"
        uvs = {}
        scale = 16 / size
        for (element, side, w, h, image), (px, py) in zip(patches, places):
            sheet.paste(image, (px, py))
            uvs[id(element), side] = [round(v * scale, 4) for v in (px, py, px + w, py + h)]
        elements = []
        for element in self.elements:
            faces = {}
            for side, paint in element["paints"].items():
                if callable(paint):
                    face = {"uv": uvs[id(element), side], "texture": "#paint"}
                else:
                    key = paint.rpartition("/")[2]
                    textures[key] = paint
                    face = {"texture": f"#{key}"}
                axis = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}[side]
                near = side in ("west", "down", "north")
                if "rotation" not in element and element["from" if near else "to"][axis] == (0 if near else 16):
                    face["cullface"] = side
                faces[side] = face
            elements.append({key: element[key] for key in ("from", "to", "rotation") if key in element} | {"faces": faces})
        return {"parent": "minecraft:block/block", "textures": textures, "elements": elements}, sheet

    def particle_color(self):
        return "#8a6a42"

    @staticmethod
    def _pack(patches, size):
        """큰 조각부터 줄지어 놓는다. 다 못 놓으면 None이다."""
        places = [None] * len(patches)
        x = y = row = 0
        for index in sorted(range(len(patches)), key=lambda i: (-patches[i][4].height, -patches[i][4].width)):
            w, h = patches[index][4].size
            if x + w > size:
                x, y, row = 0, y + row, 0
            if y + h > size:
                return None
            places[index] = (x, y)
            x, row = x + w, max(row, h)
        return places
