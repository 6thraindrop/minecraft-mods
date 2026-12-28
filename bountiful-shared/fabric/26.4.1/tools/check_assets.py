"""생성한 모델, 그림, 번역, 데이터에 빠진 것이 없는지 확인한다. 게임은 빠진 그림을 오류 없이 보라색으로 보여주므로 따로 본다.

사용법: python tools/check_assets.py
"""
import json
import sys
from pathlib import Path

from generate import MODULES, ROOT

FOLDERS = {"bountiful_core": "core", "bountiful_seasons": "seasons", "bountiful_irrigation": "irrigation", "bountiful_cooking": "cooking"} | {mod_id: folder for folder, mod_id, *_ in MODULES.values()}
problems = []


def asset(ref, kind, suffix):
    namespace, path = ref.split(":")
    if namespace in FOLDERS and not (ROOT.parents[2] / f"bountiful-{FOLDERS[namespace]}/fabric/26.4.1" / "src/main/generated/assets" / namespace / kind / (path + suffix)).exists():
        problems.append(f"{kind} 없음: {ref}")


def walk(value, key=None):
    """모델 파일 안의 다른 모델과 그림 이름을 모두 찾는다."""
    if isinstance(value, dict):
        for name, child in value.items():
            if name == "textures":
                for texture in child.values():
                    if ":" in texture:
                        asset(texture, "textures", ".png")
            else:
                walk(child, name)
    elif isinstance(value, list):
        for child in value:
            walk(child, key)
    elif key in ("model", "parent") and isinstance(value, str) and ":" in value:
        asset(value, "models", ".json")


blocks = items = 0
for mod_id, folder in FOLDERS.items():
    base = ROOT.parents[2] / f"bountiful-{folder}/fabric/26.4.1" / "src/main/generated"
    assets = base / "assets" / mod_id
    en, ko = (json.loads((assets / "lang" / f"{lang}.json").read_text(encoding="utf-8")) for lang in ("en_us", "ko_kr"))
    problems += [f"번역 짝 없음: {key}" for key in en.keys() ^ ko.keys()]
    for path in assets.rglob("*.json"):
        if path.parent.name != "lang":
            walk(json.loads(path.read_text(encoding="utf-8")))
    for path in (assets / "blockstates").glob("*.json"):
        blocks += 1
        if f"block.{mod_id}.{path.stem}" not in en:
            problems.append(f"블록 이름 없음: {path.stem}")
    for path in (assets / "items").glob("*.json"):
        items += 1
        if f"item.{mod_id}.{path.stem}" not in en and f"block.{mod_id}.{path.stem}" not in en:
            problems.append(f"아이템 이름 없음: {path.stem}")
print(f"블록 {blocks}개, 아이템 {items}개, 문제 {len(problems)}개")
print("\n".join(sorted(set(problems))))
sys.exit(bool(problems))
