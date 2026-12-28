"""모양을 0~16 좌표로 정의하면 픽셀 그림으로 그려 주는 도구. 빛은 왼쪽 위에서 온다."""
import math

import numpy as np
from PIL import Image

SUB = 6


def _srgb_to_oklab(rgb):
    c = np.where(rgb <= 0.04045, rgb / 12.92, ((rgb + 0.055) / 1.055) ** 2.4)
    m1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
    m2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
    return m2 @ np.cbrt(m1 @ c)


def _oklab_to_srgb(lab):
    m2 = np.array([[1, 0.3963377774, 0.2158037573], [1, -0.1055613458, -0.0638541728], [1, -0.0894841775, -1.2914855480]])
    m1 = np.array([[4.0767416621, -3.3077115913, 0.2309699292], [-1.2684380046, 2.6097574011, -0.3413193965], [-0.0041960863, -0.7034186147, 1.7076147010]])
    c = np.clip(m1 @ ((m2 @ lab) ** 3), 0, 1)
    return np.where(c <= 0.0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - 0.055)


def ramp(color, steps, contrast=1.0, saturation=1.0):
    """기준색에서 어두운 색부터 밝은 색까지 만든다. 어두운 쪽은 차갑게, 밝은 쪽은 노랗게 색상을 조금 옮긴다."""
    rgb = np.array([int(color[i:i + 2], 16) for i in (1, 3, 5)]) / 255
    light, a, b = _srgb_to_oklab(rgb)
    chroma, hue = math.hypot(a, b) * saturation, math.atan2(b, a)
    out = []
    for i in range(steps):
        t = (i / (steps - 1) - 0.55) * 2 * contrast
        level = light + (0.20 * t if t > 0 else 0.27 * t)
        toward = math.radians(100) if t > 0 else math.radians(-60)
        turn = (toward - hue + math.pi) % (2 * math.pi) - math.pi
        h = hue + turn * (0.10 if t > 0 else 0.09) * abs(t)
        c = chroma * (1 - 0.30 * max(t, 0) - 0.12 * max(-t, 0))
        out.append(tuple(int(round(v * 255)) for v in _oklab_to_srgb(np.array([min(max(level, 0.12), 0.985), c * math.cos(h), c * math.sin(h)]))))
    return out


class Style:
    def __init__(self, size, steps, outline, contrast=1.0, saturation=1.0):
        self.size, self.steps, self.outline, self.contrast, self.saturation = size, steps, outline, contrast, saturation


class Canvas:
    def __init__(self, style):
        self.style = style
        n = style.size
        self.pixels = np.zeros((n, n, 4), np.uint8)
        axis = (np.arange(n * SUB) + 0.5) / (n * SUB) * 16
        self.x, self.y = np.meshgrid(axis, axis)

    def _put(self, mask, shade, color, edge=True, flat=None):
        """mask는 잘게 나눈 칸의 안쪽 여부, shade는 0(어두움)~1(밝음)."""
        n, st = self.style.size, self.style
        cells = lambda a: a.reshape(n, SUB, n, SUB)
        cover = cells(mask.astype(float)).mean((1, 3))
        inside = cover >= 0.45
        total = np.maximum(cells(mask.astype(float)).sum((1, 3)), 1)
        value = cells(np.where(mask, shade, 0)).sum((1, 3)) / total
        colors = ramp(color, st.steps, st.contrast, st.saturation)
        index = np.clip((value * (st.steps - 1) + 0.5).astype(int), 1, st.steps - 1)
        if edge:
            pad = np.pad(inside, 1)
            low = ~pad[2:, 1:-1] | ~pad[1:-1, 2:]
            high = ~pad[:-2, 1:-1] | ~pad[1:-1, :-2]
            if st.outline == "soft":
                index = np.where(low, 0, np.where(high, np.maximum(index - 1, 1), index))
            elif st.outline == "fine":
                index = np.where(low, np.maximum(index - 2, 0), np.where(high, np.maximum(index - 1, 0), index))
        for y, x in zip(*np.nonzero(inside)):
            self.pixels[y, x] = (*colors[index[y, x]], 255)

    # ---- 모양 ----

    def ball(self, cx, cy, rx, ry=None, color="#ffffff", rot=0, edge=True, gloss=1.0):
        ry = ry or rx
        # 16픽셀에서 아주 작은 알갱이는 테두리가 모양을 다 덮으므로 뺀다
        edge = edge and min(rx, ry) * self.style.size / 16 >= 1.6
        a = math.radians(rot)
        dx, dy = self.x - cx, self.y - cy
        u, v = (dx * math.cos(a) + dy * math.sin(a)) / rx, (-dx * math.sin(a) + dy * math.cos(a)) / ry
        r2 = u * u + v * v
        z = np.sqrt(np.clip(1 - r2, 0, 1))
        nx, ny = u * math.cos(a) - v * math.sin(a), u * math.sin(a) + v * math.cos(a)
        lit = -0.52 * nx - 0.62 * ny + 0.58 * z
        self._put(r2 <= 1, np.clip(0.42 + 0.55 * lit * gloss, 0, 1), color, edge)

    def poly(self, points, color, edge=True, tilt=(-0.045, -0.05), base=0.55):
        inside = np.zeros_like(self.x, bool)
        for (x1, y1), (x2, y2) in zip(points, points[1:] + points[:1]):
            crosses = (y1 > self.y) != (y2 > self.y)
            with np.errstate(divide="ignore", invalid="ignore"):
                inside ^= crosses & (self.x < (x2 - x1) * (self.y - y1) / (y2 - y1) + x1)
        cx, cy = np.mean([p[0] for p in points]), np.mean([p[1] for p in points])
        self._put(inside, np.clip(base + tilt[0] * (self.x - cx) + tilt[1] * (self.y - cy), 0, 1), color, edge)

    def line(self, points, width, color, end=None, edge=False, base=0.5):
        """굵기가 width에서 end까지 변하는 꺾은선."""
        end = width if end is None else end
        lengths = [math.dist(p, q) for p, q in zip(points, points[1:])]
        done, best, side = 0, np.full_like(self.x, np.inf), np.zeros_like(self.x)
        for (p, q), length in zip(zip(points, points[1:]), lengths):
            dx, dy = (q[0] - p[0]) / length, (q[1] - p[1]) / length
            t = np.clip((self.x - p[0]) * dx + (self.y - p[1]) * dy, 0, length)
            ox, oy = self.x - p[0] - t * dx, self.y - p[1] - t * dy
            half = (width + (end - width) * (done + t) / sum(lengths)) / 2
            d = np.hypot(ox, oy) / np.maximum(half, 1e-6)
            side = np.where(d < best, (-ox - oy) / np.maximum(half, 1e-6), side)
            best = np.minimum(best, d)
            done += length
        self._put(best <= 1, np.clip(base + 0.28 * side, 0, 1), color, edge)

    def leaf(self, base, tip, width, color, vein=True, bend=0.0, edge=True, tone=0.5):
        """가운데 잎맥을 두고 한쪽이 밝은 잎."""
        length = math.dist(base, tip)
        dx, dy = (tip[0] - base[0]) / length, (tip[1] - base[1]) / length
        t = ((self.x - base[0]) * dx + (self.y - base[1]) * dy) / length
        s = -(self.x - base[0]) * dy + (self.y - base[1]) * dx - bend * np.sin(np.clip(t, 0, 1) * math.pi)
        half = width / 2 * np.clip(np.sin(np.clip(t, 0, 1) ** 0.8 * math.pi), 0, 1) ** 0.75
        mask = (t > 0) & (t < 1) & (np.abs(s) <= half)
        lit = 1 if (dy - dx) > 0 else -1
        shade = tone + 0.2 * np.sign(s) * lit + 0.12 * (0.5 - t)
        if vein:
            shade = np.where(np.abs(s) < 0.07 * width, tone - 0.18, shade)
        self._put(mask, np.clip(shade, 0, 1), color, edge)

    def dot(self, x, y, color, light=0.55, size=1.0):
        half = size / 2 if self.style.size == 16 else size * 0.42
        self._put((np.abs(self.x - x) <= half) & (np.abs(self.y - y) <= half), np.full_like(self.x, light), color, False)

    def image(self):
        if self.style.outline == "dark":
            solid = np.pad(self.pixels[..., 3] > 0, 1)
            near = solid[2:, 1:-1] | solid[:-2, 1:-1] | solid[1:-1, 2:] | solid[1:-1, :-2]
            for y, x in zip(*np.nonzero(near & ~solid[1:-1, 1:-1])):
                neighbours = [self.pixels[j, i, :3] for j, i in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)) if 0 <= j < len(solid) - 2 and 0 <= i < len(solid) - 2 and solid[j + 1, i + 1]]
                self.pixels[y, x] = (*[int(v * 0.22 + 14) for v in np.mean(neighbours, 0)], 254)
        out = self.pixels.copy()
        out[..., 3] = np.where(out[..., 3] > 0, 255, 0)
        return Image.fromarray(out)
