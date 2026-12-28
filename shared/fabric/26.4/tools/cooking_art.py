"""요리 모드의 아이템과 화면 그림. 요리와 재료 619가지는 dish_looks.txt의 그림표로, 도구 블록은 cooking_blocks.py에서 그린다."""
from pathlib import Path

from PIL import Image, ImageDraw

import dish_forms
import textures
from dish_forms import shades

LOOKS = dict(line.split(" | ") for line in (Path(__file__).parent / "dish_looks.txt").read_text(encoding="utf-8").splitlines() if " | " in line and not line.startswith("#"))


def food_image(food_id):
    """그림과, 다른 모드의 그림을 썼다면 그 원본의 이름."""
    look = LOOKS[food_id]
    if look.startswith("= "):
        return textures.load(look[2:]), look[2:]
    return dish_forms.image(food_id, look)


def sprite(rows, **colors):
    """글자마다 색 하나. 소문자는 그 색의 어두운 쪽, 대문자는 밝은 쪽이다."""
    lines = rows.split()
    image = Image.new("RGBA", (len(lines[0]), len(lines)))
    for y, line in enumerate(lines):
        for x, char in enumerate(line):
            if char != ".":
                image.putpixel((x, y), shades(colors[char.upper()])[4 if char.isupper() else 1])
    return image


def knife_image():
    return sprite("""
................ .............ss. ............sSSs ...........sSSSs ..........sSSSs. .........sSSSs.. ........sSSSs... .......sSSSs....
......sSSSs..... .....gSSSs...... ....gGgSs....... ...wWgg......... ..wWw........... .wWw............ wWw............. ww..............""", S="b8bcc4", G="8c8c90", W="8a5f34")


def burnt_image():
    return dish_forms.image("burnt_food", "heapw 2c2420,3c322c,1c1614,4a3c34")[0]


def strange_image():
    return dish_forms.image("strange_food", "heap 7c8c4c,a070a8,5c7040,9cb060,6c4c78")[0]


def used_oil_image():
    return dish_forms.image("used_oil", "drink bottle 5c3414,3c200c")[0]


def arrow_image(color):
    """조리가 얼마나 됐는지 보여 주는 화살표."""
    image = Image.new("RGBA", (24, 16))
    draw = ImageDraw.Draw(image)
    draw.rectangle([1, 6, 14, 9], fill=color)
    for i in range(8):
        draw.line([(15 + i, 1 + i), (15 + i, 14 - i)], fill=color)
    return image


def flame_image(burning):
    rows = """
......a....... .....ab....... .....abb...a.. ..a..abbb..a.. ..ab.abccb.ab. ..abbbbccbabb. .abbcbbcccbbb. .abccbccccbcb.
.abccccddccbb. .abccdddddcba. ..abcddddcbb.. ..abbcdddcba.. ...abbccbba... ....aaaaaa....""".split()
    colors = {"a": "b84818", "b": "e87820", "c": "f8b838", "d": "fcf0a0"} if burning else dict.fromkeys("abcd", "8b8b8b")
    image = Image.new("RGBA", (14, 14))
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char != ".":
                code = colors[char]
                image.putpixel((x, y), tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    return image


def cook_clothes_image():
    """주민 옷 위에 덧그리는 요리사 모자와 앞치마. 좌표는 바닐라 주민 모델의 것이다."""
    image = Image.new("RGBA", (64, 64))
    draw = ImageDraw.Draw(image)
    white, crease, scarf = (240, 240, 236, 255), (208, 210, 208, 255), (184, 56, 44, 255)
    # 모자: 윗면과 옆면 위쪽
    draw.rectangle([40, 0, 47, 7], fill=white)
    draw.rectangle([32, 8, 63, 11], fill=white)
    draw.rectangle([32, 11, 63, 11], fill=crease)
    for x in range(33, 64, 3):
        draw.line([(x, 8), (x, 10)], fill=crease)
    # 몸통 앞의 목도리와 앞치마
    draw.rectangle([22, 26, 29, 37], fill=white)
    draw.rectangle([22, 26, 29, 27], fill=scarf)
    # 긴 옷 앞의 앞치마와 허리끈
    draw.rectangle([6, 44, 13, 61], fill=white)
    draw.rectangle([6, 44, 13, 45], fill=scarf)
    draw.rectangle([0, 53, 27, 53], fill=crease)
    draw.rectangle([8, 55, 11, 58], outline=crease)
    return image


def butcher_knife_image():
    """넓적한 도축칼."""
    return sprite("""
................ .......SSSSSSs.. ......SSSSSSSSs. .....SSSSSSSSss. ....SSSSSSSSSss. ....SSSSSSSSss.. ....SSSSSSSss... ....SSSSSSss....
....ssSSSss..... ...wWssss....... ..wWw..s........ .wWw............ wWw............. wWw............. .w.............. ................""", S="c4c8d0", W="8a5f34")


def cookbook_image():
    """붉은 가죽 표지에 냄비를 그린 책."""
    return sprite("""
................ ...rrrrrrrrrr... ..rRRRRRRRRRRr.. ..rkRRRgRgRRRr.. ..rkRRRRgRgRRr.. ..rkRRRgRgRRRr.. ..rkRGGGGGGGRr.. ..rkRRggggggRr..
..rkRRGGGGGgRr.. ..rkRRGGGGGgRr.. ..rkRRRggggRRr.. ..rkRRRRRRRRRr.. ..rrrrrrrrrrrr.. ..rPPPPPPPPPPp.. ..rrrrrrrrrrrr.. ................""", R="b0402c", K="7c2418", G="e8c050", P="f0e8d0")


def tipsy_image():
    """취기 효과의 그림."""
    image = Image.new("RGBA", (18, 18))
    draw = ImageDraw.Draw(image)
    draw.polygon([(3, 5), (11, 5), (10, 15), (4, 15)], fill=(240, 176, 48, 255), outline=(200, 220, 228, 255))
    draw.arc([10, 7, 14, 12], 270, 90, fill=(200, 220, 228, 255))
    draw.rectangle([3, 3, 11, 5], fill=(250, 250, 244, 255))
    for x, y in ((6, 8), (8, 11), (14, 3), (16, 5)):
        image.putpixel((x, y), (255, 236, 150, 255))
    return image
