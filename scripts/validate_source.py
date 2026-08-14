#!/usr/bin/env python3
"""Static consistency checks for Create: Selective Machinery."""

from __future__ import annotations

import json
import re
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ERRORS: list[str] = []
CHECKS = 0


def check(condition: bool, message: str) -> None:
    global CHECKS
    CHECKS += 1
    if not condition:
        ERRORS.append(message)


def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")


def properties() -> dict[str, str]:
    result: dict[str, str] = {}
    for raw in read("gradle.properties").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        result[key.strip()] = value.strip()
    return result


def check_json() -> dict[Path, object]:
    parsed: dict[Path, object] = {}
    paths = sorted((ROOT / "src/main/resources").rglob("*.json"))
    paths.append(ROOT / "src/main/resources/pack.mcmeta")
    for path in paths:
        try:
            parsed[path] = json.loads(path.read_text(encoding="utf-8"))
            check(True, f"JSON parsed: {path.relative_to(ROOT)}")
        except Exception as exc:  # noqa: BLE001
            check(False, f"Invalid JSON {path.relative_to(ROOT)}: {exc}")
    return parsed


def check_toml(props: dict[str, str]) -> None:
    source = read("src/main/resources/META-INF/neoforge.mods.toml")
    for key, value in props.items():
        source = source.replace("${" + key + "}", value)
    check(not re.findall(r"\$\{[^}]+}", source), "Unexpanded TOML placeholder")
    try:
        parsed = tomllib.loads(source)
    except Exception as exc:  # noqa: BLE001
        check(False, f"Expanded neoforge.mods.toml is invalid: {exc}")
        return
    check(parsed.get("license") == "Apache-2.0", "Expanded TOML license must be Apache-2.0")
    deps = parsed.get("dependencies", {}).get(props["mod_id"], [])
    create_ranges = [d.get("versionRange") for d in deps if d.get("modId") == "create"]
    check(create_ranges == ["[6.0.10,6.1.0)"], "Create dependency range mismatch")


def check_languages(parsed: dict[Path, object]) -> None:
    lang = ROOT / "src/main/resources/assets/create_selective_machinery/lang"
    en = parsed.get(lang / "en_us.json", {})
    ja = parsed.get(lang / "ja_jp.json", {})
    check(isinstance(en, dict) and isinstance(ja, dict), "Language JSON must be objects")
    if not isinstance(en, dict) or not isinstance(ja, dict):
        return
    check(set(en) == set(ja), "en_us and ja_jp key sets differ")
    check(en.get("block.create_selective_machinery.selective_drill") == "Filtered Drill",
          "English drill name must be Filtered Drill")
    check(ja.get("block.create_selective_machinery.selective_drill") == "フィルタードリル",
          "Japanese drill name must be フィルタードリル")
    check(en.get("itemGroup.create_selective_machinery") == "Create: Selective Machinery",
          "Creative tab translation is missing")
    check("item.create_selective_machinery.actor_selector" not in en,
          "Removed Actor Selector translation remains")


def check_resources(parsed: dict[Path, object]) -> None:
    resources = ROOT / "src/main/resources"
    expected = [
        "assets/create_selective_machinery/blockstates/individual_contraption_controls.json",
        "assets/create_selective_machinery/blockstates/selective_drill.json",
        "assets/create_selective_machinery/models/item/individual_contraption_controls.json",
        "assets/create_selective_machinery/models/item/selective_drill.json",
        "data/create_selective_machinery/recipe/individual_contraption_controls.json",
        "data/create_selective_machinery/recipe/selective_drill.json",
        "data/create_selective_machinery/loot_table/blocks/individual_contraption_controls.json",
        "data/create_selective_machinery/loot_table/blocks/selective_drill.json",
        "create_selective_machinery.mixins.json",
    ]
    for relative in expected:
        check((resources / relative).is_file(), f"Missing resource: {relative}")

    check(not (resources / "assets/create_selective_machinery/models/item/actor_selector.json").exists(),
          "Removed Actor Selector model remains")
    check(not (resources / "data/create_selective_machinery/recipe/actor_selector.json").exists(),
          "Removed Actor Selector recipe remains")

    mixins = parsed.get(resources / "create_selective_machinery.mixins.json", {})
    names = mixins.get("mixins", []) if isinstance(mixins, dict) else []
    for name in ("AbstractContraptionEntityMixin", "ContraptionColliderMixin", "WrenchItemMixin"):
        check(name in names, f"Mixin is not registered: {name}")

    drill_recipe = parsed.get(resources / "data/create_selective_machinery/recipe/selective_drill.json", {})
    check(isinstance(drill_recipe, dict) and
          drill_recipe.get("result", {}).get("id") == "create_selective_machinery:selective_drill",
          "Filtered Drill registry ID changed unexpectedly")


def check_java() -> None:
    root = ROOT / "src/main/java/dev/yattu/createselectivemachinery"
    all_java = "\n".join(p.read_text(encoding="utf-8") for p in sorted(root.rglob("*.java")))
    registry = read("src/main/java/dev/yattu/createselectivemachinery/registry/ModContent.java")
    panel = read("src/main/java/dev/yattu/createselectivemachinery/content/IndividualContraptionControlsBlockEntity.java")
    runtime = read("src/main/java/dev/yattu/createselectivemachinery/content/IndividualControlRuntime.java")
    selection = read("src/main/java/dev/yattu/createselectivemachinery/content/SelectionData.java")
    wrench = read("src/main/java/dev/yattu/createselectivemachinery/content/WrenchSelectionHandler.java")
    wrench_mixin = read("src/main/java/dev/yattu/createselectivemachinery/mixin/WrenchItemMixin.java")
    main = read("src/main/java/dev/yattu/createselectivemachinery/CreateSelectiveMachinery.java")

    check(not (root / "content/ActorSelectorItem.java").exists(), "ActorSelectorItem source remains")
    check("ACTOR_SELECTOR" not in registry, "Actor Selector is still registered")
    check("CreativeModeTabs." not in main and "BuildCreativeModeTabContentsEvent" not in main,
          "Items are still injected into vanilla creative tabs")
    check("DeferredRegister<CreativeModeTab>" in registry and "itemGroup.create_selective_machinery" in registry,
          "Dedicated creative tab registration is missing")
    check("INDIVIDUAL_CONTRAPTION_CONTROLS_ITEM" in registry and "SELECTIVE_DRILL_ITEM" in registry,
          "Dedicated creative tab does not expose both mod items")

    check("targetBlockId" not in panel, "Panel still enforces a single target block type")
    check("WRONG_TYPE" not in panel, "Single-type selection result remains")
    check("SelectionData.blockId" not in runtime and "readTargetBlock" not in runtime,
          "Runtime still filters selections by one block type")
    check("canBeDisabledVia(context)" in runtime,
          "Runtime must honour Create's disableability contract")
    check("LEGACY_TARGET_BLOCK_KEY" in selection and "tag.remove(LEGACY_TARGET_BLOCK_KEY)" in selection,
          "v1.1 target-block NBT migration cleanup is missing")

    check("CreateSelectiveMachineryBinding" in wrench and "MovementBehaviour.REGISTRY.get" in wrench,
          "Create Wrench selection handler is incomplete")
    check("isBoundTo" in wrench and "clearBinding" in wrench,
          "Wrench selection mode exit is missing")
    check("@Mixin(WrenchItem.class)" in wrench_mixin and 'method = "useOn"' in wrench_mixin,
          "Create Wrench Mixin is not targeting WrenchItem#useOn")

    check("MAX_TARGETS = 64" in all_java or "MAX_TARGETS = SelectionData.MAX_TARGETS" in all_java,
          "64-target limit is missing")
    check("MAX_DISTANCE = 128" in all_java, "128-block selection range is missing")
    check("new SelectiveDrillMovementBehaviour()" in main, "Filtered Drill movement behaviour is not registered")
    check("4.0D" in main, "Filtered Drill stress impact is not 4 SU/RPM")


def check_metadata(props: dict[str, str]) -> None:
    check(props.get("minecraft_version") == "1.21.1", "Unexpected Minecraft version")
    check(props.get("neo_version") == "21.1.219", "Unexpected NeoForge version")
    check(props.get("create_version") == "6.0.10-280", "Unexpected Create version")
    check(props.get("mod_version") == "1.2.0", "Mod version must be 1.2.0")
    check(props.get("mod_license") == "Apache-2.0", "License metadata must be Apache-2.0")

    readme = read("README.md")
    for value in ("1.2.0", "フィルタードリル", "Createのレンチ", "Apache License 2.0"):
        check(value in readme, f"README does not mention {value}")
    check("create_selective_machinery:selective_drill" in readme,
          "README must document the stable Filtered Drill registry ID")

    license_text = read("LICENSE")
    notice_text = read("NOTICE")
    check("Apache License" in license_text and "Version 2.0, January 2004" in license_text,
          "LICENSE is not Apache License 2.0")
    check("MIT License" in notice_text and "The Create Team / The Creators of Create" in notice_text,
          "NOTICE must retain Create attribution")


def main() -> int:
    props = properties()
    parsed = check_json()
    check_toml(props)
    check_languages(parsed)
    check_resources(parsed)
    check_java()
    check_metadata(props)

    if ERRORS:
        print(f"FAILED: {len(ERRORS)} of {CHECKS} checks failed")
        for error in ERRORS:
            print(f"- {error}")
        return 1

    print(f"PASS: {CHECKS} static checks")
    print("Create Wrench integration: PASS")
    print("Mixed actor selection: PASS")
    print("Dedicated creative tab: PASS")
    print("Filtered Drill naming and registry compatibility: PASS")
    print("JSON/TOML/license consistency: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
