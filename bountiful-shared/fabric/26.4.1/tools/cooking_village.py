"""마을 식당 건물 5가지를 구조물 파일로 만든다. tools/cooking.py가 부른다.

건물의 평면은 같고 재료와 지붕이 다르다. 문은 서쪽(x=0)을 보고, y=0은 길보다 한 칸 높은 바닥이다.
"""
import gzip
import struct

SIZE_X, SIZE_Z = 11, 9
WEST, EAST, FRONT, BACK = 1, 10, 1, 7  # 벽의 자리
DOOR_Z = 4
CEILING = 4
DATA_VERSION = 5141

GABLE, FLAT, EAVES = "gable", "flat", "eaves"

STYLES = {
    # 기초, 벽 아래, 벽 위, 기둥, 바닥, 지붕 재료, 나무, 지붕 모양
    "plains": {"base": "cobblestone", "low": "cobblestone", "high": "oak_planks", "pillar": "oak_log", "floor": "oak_planks", "roof": "oak", "wood": "oak", "seat": "oak", "shape": GABLE},
    "taiga": {"base": "cobblestone", "low": "spruce_log", "high": "spruce_planks", "pillar": "spruce_log", "floor": "spruce_planks", "roof": "spruce", "wood": "spruce", "seat": "spruce", "shape": GABLE},
    "snowy": {"base": "stone_bricks", "low": "stripped_spruce_log", "high": "white_terracotta", "pillar": "stripped_spruce_log", "floor": "spruce_planks", "roof": "spruce", "wood": "spruce", "seat": "spruce", "shape": GABLE},
    "desert": {"base": "smooth_sandstone", "low": "cut_sandstone", "high": "smooth_sandstone", "pillar": "cut_sandstone", "floor": "terracotta", "roof": "smooth_sandstone", "wood": "jungle", "seat": "smooth_sandstone", "shape": FLAT},
    "savanna": {"base": "acacia_planks", "low": "orange_terracotta", "high": "yellow_terracotta", "pillar": "acacia_log", "floor": "acacia_planks", "roof": "acacia", "wood": "acacia", "seat": "acacia", "shape": EAVES},
}


# ---- NBT 쓰기 ----

def payload(value):
    """값의 종류 번호와 바이트."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        data = value.encode("utf-8")
        return 8, struct.pack(">H", len(data)) + data
    if isinstance(value, list):
        items = [payload(item) for item in value]
        return 9, struct.pack(">bi", items[0][0] if items else 0, len(items)) + b"".join(data for _, data in items)
    parts = []
    for key, item in value.items():
        kind, data = payload(item)
        parts.append(struct.pack(">b", kind) + payload(key)[1] + data)
    return 10, b"".join(parts) + b"\0"


def write_nbt(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    # 시각을 넣지 않아야 다시 만들어도 파일이 그대로다
    path.write_bytes(gzip.compress(b"\x0a\0\0" + payload(value)[1], mtime=0))


# ---- 건물 ----

class Building:
    def __init__(self):
        self.blocks = {}

    def put(self, x, y, z, name, **properties):
        self.blocks[x, y, z] = (name if ":" in name else f"minecraft:{name}", {key: str(value).lower() for key, value in properties.items()}, None)

    def fill(self, xs, ys, zs, name, **properties):
        for x in xs:
            for y in ys:
                for z in zs:
                    self.put(x, y, z, name, **properties)

    def entrance(self, x, y, z, final_state):
        """길과 이어지는 자리. 땅을 만들 때 final_state로 바뀐다."""
        self.blocks[x, y, z] = ("minecraft:jigsaw", {"orientation": "west_up"}, {
            "id": "minecraft:jigsaw", "name": "minecraft:building_entrance", "target": "minecraft:building_entrance",
            "pool": "minecraft:empty", "joint": "aligned", "final_state": final_state,
        })

    def nbt(self):
        palette, blocks = {}, []
        for (x, y, z), (name, properties, data) in sorted(self.blocks.items(), key=lambda entry: (entry[0][1], entry[0][2], entry[0][0])):
            state = palette.setdefault((name, tuple(sorted(properties.items()))), len(palette))
            blocks.append({"pos": [x, y, z], "state": state, **({"nbt": data} if data else {})})
        return {
            "DataVersion": DATA_VERSION,
            "size": [SIZE_X, max(y for _, y, _ in self.blocks) + 1, SIZE_Z],
            "entities": [],
            "palette": [{"id": name, **({"properties": dict(properties)} if properties else {})} for name, properties in palette],
            "blocks": blocks,
        }


def restaurant(style, mod_id):
    look = STYLES[style]
    wood = look["wood"]
    inside_x, inside_z = range(WEST + 1, EAST), range(FRONT + 1, BACK)
    house = Building()

    # 바닥과 벽
    house.fill(range(WEST, EAST + 1), [0], range(FRONT, BACK + 1), look["base"])
    house.fill(inside_x, [0], inside_z, look["floor"])
    house.fill(range(7, EAST), [0], inside_z, "smooth_stone")
    log = lambda name, axis: {"axis": axis} if name.endswith("_log") else {}
    for y in range(1, CEILING):
        name = look["low"] if y == 1 else look["high"]
        for x in range(WEST, EAST + 1):
            house.fill([x], [y], [FRONT, BACK], name, **log(name, "x"))
        for z in range(FRONT, BACK + 1):
            house.fill([WEST, EAST], [y], [z], name, **log(name, "z"))
        house.fill([WEST, EAST], [y], [FRONT, BACK], look["pillar"], **log(look["pillar"], "y"))
    house.fill(inside_x, range(1, CEILING), inside_z, "air")

    # 창문, 문, 바깥의 불빛
    house.fill([3, 4, 8], [2], [FRONT, BACK], "glass_pane", east=True, west=True)
    house.fill([WEST], [2], [2, 6], "glass_pane", north=True, south=True)
    for y, half in ((1, "lower"), (2, "upper")):
        house.put(WEST, y, DOOR_Z, f"{wood}_door", facing="east", half=half, hinge="left", open=False, powered=False)
    house.entrance(0, 0, DOOR_Z, f"minecraft:{look['seat']}_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]")
    house.fill([0], [2], [3, 5], "wall_torch", facing="west")

    # 식탁 두 개와 의자
    for z in (2, 6):
        house.put(3, 1, z, f"{wood}_fence")
        house.put(3, 2, z, f"{wood}_pressure_plate")
        for x, back in ((2, "west"), (4, "east")):
            house.put(x, 1, z, f"{look['seat']}_stairs", facing=back, half="bottom", shape="straight", waterlogged=False)

    # 계산대와 주방
    house.fill([6], [1], [2, 3, 4], "smooth_stone_slab", type="double", waterlogged=False)
    house.put(6, 2, 2, "flower_pot")
    house.put(6, 2, 4, f"{mod_id}:cutting_board", facing="east", lit=False)
    house.put(9, 1, DOOR_Z, f"{mod_id}:oven", facing="west", lit=False)
    house.fill([9], [1], [2, 3, 5, 6], "smooth_stone_slab", type="double", waterlogged=False)
    house.put(9, 2, 2, f"{mod_id}:mortar", facing="west", lit=False)

    top = ROOFS[look["shape"]](house, look)
    # 등불은 들보나 천장에 매단다
    house.fill([4, 8], [CEILING - 1], [DOOR_Z], "lantern", hanging=True, waterlogged=False)
    # 오븐의 굴뚝
    house.fill([EAST], range(1, top + 2), [DOOR_Z], "bricks")
    house.put(EAST, top + 2, DOOR_Z, "campfire", facing="west", lit=True, signal_fire=False, waterlogged=False)
    return house


def gable(house, look):
    """용마루가 앞뒤로 뻗은 뾰족지붕."""
    roof = look["roof"]
    for step in range(DOOR_Z):
        for z, facing in ((step, "south"), (SIZE_Z - 1 - step, "north")):
            house.fill(range(WEST, EAST + 1), [CEILING - 1 + step], [z], f"{roof}_stairs", facing=facing, half="bottom", shape="straight", waterlogged=False)
        if step:
            inside = range(step + 1, SIZE_Z - 1 - step)
            house.fill(range(WEST + 1, EAST), [CEILING - 1 + step], inside, "air")
            house.fill([WEST, EAST], [CEILING - 1 + step], inside, look["high"])
    top = CEILING - 1 + DOOR_Z
    house.fill(range(WEST, EAST + 1), [top], [DOOR_Z], f"{roof}_slab", type="bottom", waterlogged=False)
    house.fill([4, 8], [CEILING], range(FRONT + 1, BACK), look["pillar"], axis="z")
    return top


def flat(house, look):
    """난간을 두른 평평한 지붕."""
    roof = look["roof"]
    house.fill(range(WEST, EAST + 1), [CEILING], range(FRONT, BACK + 1), roof)
    house.fill(range(WEST, EAST + 1), [CEILING + 1], [FRONT, BACK], f"{roof}_slab", type="bottom", waterlogged=False)
    house.fill([WEST, EAST], [CEILING + 1], range(FRONT, BACK + 1), f"{roof}_slab", type="bottom", waterlogged=False)
    return CEILING


def eaves(house, look):
    """처마가 나온 낮은 지붕."""
    roof = look["roof"]
    house.fill(range(WEST, EAST + 1), [CEILING], range(SIZE_Z), f"{roof}_slab", type="bottom", waterlogged=False)
    house.fill(range(WEST, EAST + 1), [CEILING], range(FRONT, BACK + 1), f"{roof}_planks")
    house.fill(range(WEST + 1, EAST), [CEILING + 1], range(FRONT + 1, BACK), f"{roof}_slab", type="bottom", waterlogged=False)
    return CEILING + 1


ROOFS = {GABLE: gable, FLAT: flat, EAVES: eaves}


def generate(module, weights):
    for style in STYLES:
        write_nbt(module.out / f"data/{module.id}/structure/village/{style}/restaurant.nbt", restaurant(style, module.id).nbt())
        mossy = "minecraft:mossify_10_percent" if style in ("plains", "taiga") else "minecraft:empty"
        for folder, processors in ((style, mossy), (f"{style}/zombie", f"minecraft:zombie_{style}")):
            module.data(f"worldgen/template_pool/village/{folder}/restaurants", {"fallback": "minecraft:empty", "elements": [{"weight": weights[style], "element": {
                "element_type": "minecraft:single_pool_element", "location": f"{module.id}:village/{style}/restaurant", "processors": processors, "projection": "rigid",
            }}]})
