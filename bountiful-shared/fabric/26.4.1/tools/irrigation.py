"""급수 모드의 모델, 그림, 조합법, 번역을 만든다. 그림은 irrigation_art.py에서 그린다.

사용법: python tools/irrigation.py
결과는 irrigation/src/main/generated에 쓰이며, 직접 고치지 않는다.
"""
import irrigation_art as art
from generate import CORE, Module, item, table, write_json

ID = "bountiful_irrigation"
SPRINKLERS = {
    "copper_sprinkler": ("Copper Sprinkler", "구리 스프링클러", art.COPPER, "minecraft:copper_ingot", f"{ID}:water_pipe"),
    "iron_sprinkler": ("Iron Sprinkler", "철 스프링클러", art.IRON, "minecraft:iron_ingot", f"{ID}:copper_sprinkler"),
    "golden_sprinkler": ("Golden Sprinkler", "금 스프링클러", art.GOLD, "minecraft:gold_ingot", f"{ID}:iron_sprinkler"),
    "diamond_sprinkler": ("Diamond Sprinkler", "다이아몬드 스프링클러", art.DIAMOND, "minecraft:diamond", f"{ID}:golden_sprinkler"),
    "netherite_sprinkler": ("Netherite Sprinkler", "네더라이트 스프링클러", art.NETHERITE, "minecraft:netherite_ingot", f"{ID}:diamond_sprinkler"),
}
# 위를 보는 모델을 각 방향으로 돌리는 각도. 바닐라 피뢰침과 같다
FACINGS = {
    "up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90},
}
# 북쪽을 보는 모델을 각 방향으로 돌리는 각도
ARMS = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}


def bends():
    """파이프가 곧게 지나가지 않는 경우: 꺾이거나 갈라지는 두 방향, 끝나는 한 방향, 아무것도 없는 칸."""
    axes = (("north", "south"), ("east", "west"), ("up", "down"))
    turns = [{a: "true", b: "true"} for one in axes for other in axes if one < other for a in one for b in other]
    ends = [{side: str(side == end).lower() for side in ARMS} for end in (None, *ARMS)]
    return {"OR": turns + ends}


def main():
    module = Module("irrigation", ID, "Bountiful Irrigation", "풍성한 급수")
    module.en, module.ko = {}, {}

    def model(name, textures, elements, **extra):
        textures = {key: f"{ID}:block/{texture}" for key, texture in textures.items()}
        module.asset(f"models/block/{name}", {
            "parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, **extra,
        })
        return {"model": f"{ID}:block/{name}"}

    def block(name, en, ko, item_model):
        module.name("block", name, en, ko)
        module.asset(f"items/{name}", {"model": {"type": "minecraft:model", "model": f"{ID}:block/{item_model}"}})
        module.data(f"loot_table/blocks/{name}", table("block", item(f"{ID}:{name}")))
        module.tag("minecraft:block/mineable/pickaxe", f"{ID}:{name}")

    def recipe(name, unlocked_by, pattern, key, count=1):
        module.recipe(name, unlocked_by, {
            "type": "minecraft:crafting_shaped", "pattern": pattern, "key": key, "result": {"id": f"{ID}:{name}", "count": count},
        })

    # 펌프
    # 물이 들어오면 여섯 면 가운데의 창에 불이 켜진다. 둘레를 밝히면 물이 얼지 않게 되므로 창만 빛나 보이게 한다
    module.texture("block/pump", art.pump())
    module.texture("block/pump_light", art.pump_light())
    write_json(module.out / "assets" / ID / "textures/block/pump_light.png.mcmeta", {"animation": {"frametime": 4, "interpolate": True}})
    module.asset("models/block/pump", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{ID}:block/pump"}})
    faces = lambda uv, texture, sides, **extra: {side: {"uv": uv, "texture": texture, **extra} for side in sides}
    window = lambda low, high, *sides: {"from": low, "to": high, "shade": False, "light_emission": 15, "faces": faces([4, 4, 12, 12], "#light", sides)}
    pumping = model("pump_on", {"case": "pump", "light": "pump_light"}, [
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {side: {"texture": "#case", "cullface": side} for side in art.SIDES}},
        window([4, 4, -0.02], [12, 12, 16.02], "north", "south"),
        window([-0.02, 4, 4], [16.02, 12, 12], "west", "east"),
        window([4, -0.02, 4], [12, 16.02, 12], "down", "up"),
    ])
    module.asset("blockstates/pump", {"variants": {"pumping=false": {"model": f"{ID}:block/pump"}, "pumping=true": pumping}})
    block("pump", "Pump", "펌프", "pump")
    recipe("pump", "minecraft:copper_ingot", ["CTC", "CBC", "CCC"], {"C": "minecraft:copper_ingot", "T": "minecraft:piston", "B": "minecraft:bucket"})

    # 파이프: 곧게 지나가면 매끈한 관, 꺾이거나 갈라지면 이음쇠
    module.texture("block/water_pipe", art.pipe())
    arm = model("water_pipe_arm", {"pipe": "water_pipe"}, [art.collar("z", 0, 1), art.tube("z", 1, 4.5)])
    straight = model("water_pipe_straight", {"pipe": "water_pipe"}, [art.tube("z", 4.5, 11.5)])
    joint = model("water_pipe_joint", {"pipe": "water_pipe"}, [art.joint()])
    model("water_pipe_inventory", {"pipe": "water_pipe"}, [art.collar("z", 0, 1), art.tube("z", 1, 15), art.collar("z", 15, 16)])
    only = lambda *sides: {side: str(side in sides).lower() for side in ARMS}
    module.asset("blockstates/water_pipe", {"multipart": [
        {"when": bends(), "apply": joint},
        {"when": only("north", "south"), "apply": straight},
        {"when": only("east", "west"), "apply": {**straight, "y": 90}},
        {"when": only("up", "down"), "apply": {**straight, "x": 90}},
        *({"when": {side: "true"}, "apply": {**arm, **turn}} for side, turn in ARMS.items()),
    ]})
    block("water_pipe", "Water Pipe", "파이프", "water_pipe_inventory")
    recipe("water_pipe", "minecraft:copper_ingot", ["CCC", "   ", "CCC"], {"C": "minecraft:copper_ingot"}, 6)

    # 밸브: 손잡이가 파이프와 나란하면 열림, 가로지르면 막힘
    module.texture("block/valve", art.valve())
    module.texture("block/valve_handle", art.handle())
    parts = {"body": "valve", "pipe": "water_pipe", "handle": "valve_handle"}
    states = {"true": model("valve_open", parts, art.valve_parts(True)), "false": model("valve_closed", parts, art.valve_parts(False))}
    # 누운 밸브는 손잡이가 위로 온다
    axes = {"x": {"x": 270, "y": 90}, "y": {}, "z": {"x": 270}}
    module.asset("blockstates/valve", {"variants": {f"axis={axis},open={open_}": {**ref, **turn} for axis, turn in axes.items() for open_, ref in states.items()}})
    block("valve", "Valve", "밸브", "valve_open")
    recipe("valve", f"{ID}:water_pipe", [" L ", "PIP"], {"L": "minecraft:lever", "P": f"{ID}:water_pipe", "I": "minecraft:iron_ingot"})

    # 물탱크: 창에 보이는 물의 높이가 아홉 단계다
    module.texture("block/water_tank_end", art.tank_end())
    for level in range(art.TANK_LEVELS + 1):
        module.texture(f"block/water_tank_{level}", art.tank_side(level))
        module.asset(f"models/block/water_tank_{level}", {
            "parent": "minecraft:block/cube_column", "textures": {"end": f"{ID}:block/water_tank_end", "side": f"{ID}:block/water_tank_{level}"},
        })
    module.asset("blockstates/water_tank", {"variants": {f"water={level}": {"model": f"{ID}:block/water_tank_{level}"} for level in range(art.TANK_LEVELS + 1)}})
    block("water_tank", "Water Tank", "물탱크", "water_tank_0")
    recipe("water_tank", f"{ID}:water_pipe", ["CGC", "CPC", "CCC"], {"C": "minecraft:copper_ingot", "G": "minecraft:glass", "P": f"{ID}:water_pipe"})

    # 논 급수구
    module.texture("block/paddy_inlet_side", art.inlet_side())
    for name, is_open in (("open", True), ("closed", False)):
        module.texture(f"block/paddy_inlet_{name}", art.inlet_front(is_open))
        module.asset(f"models/block/paddy_inlet_{name}", {"parent": "minecraft:block/orientable_with_bottom", "textures": {
            "front": f"{ID}:block/paddy_inlet_{name}", **{key: f"{ID}:block/paddy_inlet_side" for key in ("side", "top", "bottom")},
        }})
    module.asset("blockstates/paddy_inlet", {"variants": {
        f"facing={facing},open={str(is_open).lower()}": {"model": f"{ID}:block/paddy_inlet_{name}", **ARMS[facing]}
        for facing in ("north", "east", "south", "west") for name, is_open in (("open", True), ("closed", False))
    }})
    block("paddy_inlet", "Paddy Inlet", "논 급수구", "paddy_inlet_open")
    recipe("paddy_inlet", f"{ID}:valve", ["CCC", " V ", " P "], {"C": "minecraft:copper_ingot", "V": f"{ID}:valve", "P": f"{ID}:water_pipe"})

    # 급수구가 채우는 논물. 바닐라의 물처럼 그려지고, 아이템은 없다
    module.name("block", "paddy_water", "Paddy Water", "논물")
    module.asset("blockstates/paddy_water", {"variants": {"": {"model": "minecraft:block/water"}}})
    module.data("tags/block/paddy_water", {"values": [f"{ID}:paddy_water"]}, CORE)

    # 스프링클러
    for name, (en, ko, palette, material, base) in SPRINKLERS.items():
        module.texture(f"block/{name}", art.sprinkler(palette))
        ref = model(name, {"head": name, "pipe": "water_pipe"}, art.sprinkler_parts(),
                    display={"gui": {"rotation": [30, 225, 0], "translation": [0, 2, 0], "scale": [0.95, 0.95, 0.95]}})
        module.asset(f"blockstates/{name}", {"variants": {f"facing={facing}": {**ref, **turn} for facing, turn in FACINGS.items()}})
        block(name, en, ko, name)
        # 네더라이트는 귀해서 주괴 1개만 든다
        recipe(name, base, ["M", "B"] if name == "netherite_sprinkler" else ["MMM", " B "], {"M": material, "B": base})

    module.data("tags/block/watered_crops", {"values": ["#minecraft:crops"]})
    # 온실의 유리 지붕 아래에 급수 장치를 달아도 온실로 인정한다
    module.data("tags/block/allowed_under_greenhouse_roof", {"values": [f"{ID}:{name}" for name in ("water_pipe", "valve", *SPRINKLERS)]}, CORE)

    for key, en, ko in (
        (f"tooltip.{ID}.pump", "Draws still water touching it and pushes it through up to %s pipes. Uses up the water, so place it by a pool that refills. Add another pump along the pipes to go farther", "닿은 고인 물을 퍼서 파이프 %s칸까지 보낸다. 물을 계속 쓰므로 다시 차오르는 물가에 놓는다. 파이프 중간에 하나 더 끼우면 더 멀리 간다"),
        (f"tooltip.{ID}.valve", "Use it or send a redstone signal to stop or start the water", "우클릭이나 레드스톤 신호로 물을 막고 연다"),
        (f"tooltip.{ID}.water_tank", "Holds up to %s blocks of water from rain, pumps or buckets and never freezes. Tanks touching each other share water. A pump next to it uses the stored water", "비, 펌프, 양동이로 물을 %s칸까지 모은다. 얼지 않는다. 붙여 놓은 탱크는 물을 나눈다. 옆에 붙은 펌프가 모은 물을 쓴다"),
        (f"tooltip.{ID}.paddy_inlet", "Set into the bank of a paddy, floods up to %s blocks in front of it. Use it or send a redstone signal to drain or flood", "둑에 끼우면 앞쪽 논에 물을 %s칸까지 채운다. 우클릭이나 레드스톤 신호로 물을 빼고 채운다"),
        (f"message.{ID}.not_a_paddy", "This is not a closed paddy. Check the bank and the floor, and keep it within %s blocks", "막힌 논이 아닙니다. 둑과 바닥이 뚫렸는지, %s칸보다 넓은지 살펴보세요"),
        (f"tooltip.{ID}.sprinkler", "Waters %s×%s blocks and grows crops %s%% faster. Place on a floor, ceiling or wall", "%s×%s칸에 물을 뿌려 작물을 %s%% 더 빨리 키운다. 바닥, 천장, 벽에 놓을 수 있다"),
    ):
        module.en[key], module.ko[key] = en, ko
    module.asset("lang/en_us", module.en)
    module.asset("lang/ko_kr", module.ko)
    for path, values in module.tags.items():
        namespace, name = path.split(":")
        module.data(f"tags/{name}", {"values": values}, namespace)


if __name__ == "__main__":
    main()
