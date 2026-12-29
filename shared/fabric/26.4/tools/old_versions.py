"""26.x용으로 만든 데이터 파일을 옛 마인크래프트의 형식으로 바꾼다.

사용법: python tools/old_versions.py <모드 폴더> <버전>
예: python tools/old_versions.py irrigation 1.20.1
<모드 폴더>/src/main/generated를 읽어 <모드 폴더>/<버전>/src/main/generated에 새로 쓴다. 결과는 직접 고치지 않는다.

버전은 폴더 이름이다. 그 폴더로 만든 파일은 이웃 버전에서도 쓴다(1.21.4는 1.21.2~1.21.5, 1.21.1은 1.20.5~1.21.1, 1.20.1은 1.20~1.20.4).

지금은 급수 모드가 쓰는 형식만 안다. 모르는 것이 나오면 멈춘다.
"""
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSIONS = ("1.21.4", "1.21.1", "1.20.1")
# 1.21에서 폴더 이름이 바뀌었다
OLD_FOLDERS = {"recipe": "recipes", "advancement": "advancements", "loot_table": "loot_tables", "tags/block": "tags/blocks", "tags/item": "tags/items"}


def ingredient(value):
    """1.21.1까지는 재료를 이름만으로 적지 못한다."""
    if isinstance(value, list):
        return [ingredient(one) for one in value]
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def recipe(data, before_components):
    """재료와 결과를 1.21.1까지의 형식으로 적는다."""
    kind = data["type"]
    if kind == "minecraft:crafting_shaped":
        data["key"] = {key: ingredient(value) for key, value in data["key"].items()}
    elif kind == "minecraft:crafting_shapeless":
        data["ingredients"] = [ingredient(value) for value in data["ingredients"]]
    else:
        raise ValueError(f"모르는 조합법: {kind}")
    if before_components:
        result = data["result"]
        if set(result) - {"id", "count"}:
            raise ValueError(f"1.20.4까지는 조합 결과에 정보를 붙이지 못한다: {result}")
        data["result"] = {"item": result["id"], "count": result.get("count", 1)}


def advancement(data, before_components):
    for criterion in data["criteria"].values():
        # 26.3부터 쓰는 이름. 옛 이름도 함께 적혀 있다
        criterion["conditions"].pop("recipes", None)
        if before_components:
            for item in criterion["conditions"].get("items", ()):
                if item["items"].startswith("#"):
                    item["tag"] = item.pop("items")[1:]
                else:
                    item["items"] = [item["items"]]


def item_model(data):
    """1.21.3까지는 아이템마다 모델 파일이 바로 있다."""
    model = data["model"]
    if model["type"] != "minecraft:model" or set(model) != {"type", "model"}:
        raise ValueError(f"모르는 아이템 모양: {model}")
    return {"parent": model["model"]}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8", newline="\n")


def convert(source, target, version):
    before_components = version == "1.20.1"
    for path in sorted(source.rglob("*")):
        if path.is_dir():
            continue
        parts = path.relative_to(source).as_posix().split("/", 3)
        side, namespace, kind, rest = parts if len(parts) == 4 else (*parts, "")
        data = json.loads(path.read_text(encoding="utf-8")) if path.suffix == ".json" else None
        if side == "data":
            if kind == "tags":
                group, rest = rest.split("/", 1)
                kind = f"tags/{group}"
            elif kind == "recipe":
                if version != "1.21.4":
                    recipe(data, before_components)
            elif kind == "advancement":
                advancement(data, before_components)
            elif kind != "loot_table":
                raise ValueError(f"모르는 데이터: {path}")
            if before_components:
                kind = OLD_FOLDERS[kind]
        elif kind == "items":
            if version == "1.21.4":
                # 1.21.2와 1.21.3은 옛 모델 파일을, 1.21.4와 1.21.5는 새 파일을 읽는다
                write(target / side / namespace / kind / rest, data)
            kind, data = "models/item", item_model(data)
        out = target / side / namespace / kind / rest
        if data is None:
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, out)
        else:
            write(out, data)


def main():
    folder, version = sys.argv[1:]
    if version not in VERSIONS:
        raise SystemExit(f"아는 버전: {', '.join(VERSIONS)}")
    target = ROOT / folder / version / "src/main/generated"
    if target.exists():
        shutil.rmtree(target)
    convert(ROOT / folder / "src/main/generated", target, version)


if __name__ == "__main__":
    main()
