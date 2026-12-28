"""바에 쓰는 작은 숫자 글꼴 그림을 만든다: python tools/make_font.py"""
from pathlib import Path
from PIL import Image

GLYPHS = {
    '0': '.##.|#..#|#..#|#..#|.##.',
    '1': '.#.|##.|.#.|.#.|###',
    '2': '###.|...#|.##.|#...|####',
    '3': '###.|...#|.##.|...#|###.',
    '4': '#..#|#..#|####|...#|...#',
    '5': '####|#...|###.|...#|###.',
    '6': '.##.|#...|###.|#..#|.##.',
    '7': '####|...#|..#.|.#..|.#..',
    '8': '.##.|#..#|.##.|#..#|.##.',
    '9': '.##.|#..#|.###|...#|.##.',
    '+': '...|.#.|###|.#.|...',
    '/': '..#|..#|.#.|#..|#..',
}
CELL = 5

image = Image.new('RGBA', (CELL * len(GLYPHS), CELL), (0, 0, 0, 0))
for i, rows in enumerate(GLYPHS.values()):
    for y, row in enumerate(rows.split('|')):
        for x, dot in enumerate(row):
            if dot == '#':
                image.putpixel((i * CELL + x, y), (255, 255, 255, 255))

image.save(Path(__file__).parent.parent / 'src/client/resources/assets/number_status_bars/textures/font/small.png')
