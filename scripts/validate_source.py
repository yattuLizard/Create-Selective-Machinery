#!/usr/bin/env python3
"""Static consistency checks for Create: Selective Machinery."""

from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
import tempfile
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


def check_drill_filter_mode() -> None:
    base = "src/main/java/dev/yattu/createselectivemachinery/content/"
    for relative in ("DrillFilterMode.java", "SelectiveDrillModeSlot.java"):
        check((ROOT / base / relative).is_file(), f"Missing drill filter mode source: {relative}")
    if not (ROOT / base / "DrillFilterMode.java").is_file():
        return

    mode = read(base + "DrillFilterMode.java")
    # WHITELIST must stay ordinal 0 so pre-existing drills keep their behaviour.
    check(mode.index("WHITELIST(") < mode.index("BLACKLIST("),
          "WHITELIST must remain the first enum constant so ordinal 0 stays whitelist")
    check("INamedIconOptions" in mode, "Filter mode must use Create's scroll option contract")
    check("AllIcons.I_WHITELIST" in mode and "AllIcons.I_BLACKLIST" in mode,
          "Filter mode must reuse Create's own icons rather than bundled assets")

    entity = read(base + "SelectiveDrillBlockEntity.java")
    check("ScrollOptionBehaviour<DrillFilterMode>" in entity,
          "Drill must expose the filter mode as a scroll option")
    check("resetBreakingProgress" in entity and "filterMode.withCallback" in entity,
          "Changing the filter mode must reset breaking progress")
    # Strip comments first: the source explains why requiresWrench() is deliberately absent.
    entity_code = strip_java_comments_and_literals(entity, "SelectiveDrillBlockEntity.java")
    check("requiresWrench()" not in entity_code,
          "The filter mode box must stay editable without a wrench")

    # Value boxes hit-test as a sphere of scale/2 = 4 voxels, and the first match wins. Overlapping
    # spheres let the filter box swallow clicks meant for the mode box, so keep them 8 voxels apart.
    mode_slot = read(base + "SelectiveDrillModeSlot.java")
    filter_slot = read(base + "SelectiveDrillFilterSlot.java")
    check("SelectiveDrillFilterSlot.CENTRE_Y" in mode_slot
          and "SelectiveDrillFilterSlot.SURFACE_Z" in mode_slot,
          "Mode box must share the filter box's Y and Z so only X separates them")
    # Both boxes must cover the same faces, and the drill head face must stay excluded: its
    # collision surface stops 12 voxels in, so a boundary-face offset would not line up there.
    check("isBoxFace" in filter_slot and "SelectiveDrillFilterSlot.isBoxFace" in mode_slot,
          "Both boxes must share one face rule")
    check("direction != state.getValue(DrillBlock.FACING)" in filter_slot,
          "Value boxes must cover every face except the drill head")
    offsets = []
    for source, name in ((filter_slot, "filter"), (mode_slot, "mode")):
        found = re.search(r"voxelSpace\(\s*([0-9.]+)F", source)
        check(found is not None, f"Could not read the {name} box X offset")
        offsets.append(float(found.group(1)) if found else 0.0)
    check(abs(offsets[0] - offsets[1]) >= 8.0,
          f"Filter and mode boxes must be at least 8 voxels apart, got {abs(offsets[0] - offsets[1])}")

    matcher = read(base + "SelectiveDrillFilterMatcher.java")
    check('MODE_KEY = "ScrollValue"' in matcher,
          "Moving drills must read the mode from the persisted ScrollValue key")
    # An unset filter means "no narrowing" in both modes, so it breaks everything.
    for source, name in ((matcher, "matcher"), (entity, "block entity")):
        empty_branch = re.search(r"[Ff]ilter\(?\)?\.isEmpty\(\)\) \{\n(?:.*\n)?\s*return (\w+);",
                                 source)
        check(empty_branch is not None and empty_branch.group(1) == "true",
              f"An unset filter must break everything in both modes ({name})")
    # A block entity with no readable data at all is a lost config, not an empty filter.
    check("blockEntityData == null" in matcher and matcher.count("return false;") >= 2,
          "Unreadable block-entity data must still break nothing")
    # Inverted semantics: an item-less block cannot be listed, so a blacklist must still break it.
    check("return blacklist;" in matcher and "!= blacklist" in matcher,
          "Blacklist mode must invert matching and cover blocks without an item form")

    for lang, label in (("en_us", "Filter Mode"), ("ja_jp", "フィルターモード")):
        text = json.loads(read(f"src/main/resources/assets/create_selective_machinery/lang/{lang}.json"))
        check(text.get("create_selective_machinery.drill_mode") == label,
              f"{lang} filter mode label is missing")
        for suffix in ("whitelist", "blacklist"):
            key = f"create_selective_machinery.drill_mode.{suffix}"
            check(key in text, f"{lang} is missing {key}")
        # Redefining another mod's key would change its UI everywhere, not just ours.
        foreign = sorted(key for key in text if "create_selective_machinery" not in key)
        check(not foreign,
              f"{lang} must only define keys in this mod's namespace, found: {foreign}")


def check_selection_highlight() -> None:
    relative = "src/main/java/dev/yattu/createselectivemachinery/client/SelectionHighlightHandler.java"
    check((ROOT / relative).is_file(), "Selection highlight handler is missing")
    if not (ROOT / relative).is_file():
        return
    handler = read(relative)
    check("ClientTickEvent.Post" in handler, "Highlight must refresh on the client tick")
    check("Outliner.getInstance()" in handler and "showCluster" in handler,
          "Highlight must draw through Create's Outliner")
    check("AllSpecialTextures.SELECTION" in handler,
          "Highlight must reuse Create's selection texture rather than a bundled asset")
    check("Outliner.getInstance().remove(" in handler,
          "Highlight must be cleared when selection mode ends")
    check("Dist.CLIENT" in handler, "Highlight handler must be client-only")

    panel = read("src/main/java/dev/yattu/createselectivemachinery/content/"
                 "IndividualContraptionControlsBlockEntity.java")
    check("getSelectedWorldPositions" in panel,
          "Panel must expose resolved world positions for the highlight")
    wrench = read("src/main/java/dev/yattu/createselectivemachinery/content/WrenchSelectionHandler.java")
    check("getBoundPanelPos" in wrench,
          "Wrench handler must expose its binding for the client highlight")

    for lang in ("en_us", "ja_jp"):
        text = read(f"src/main/resources/assets/create_selective_machinery/lang/{lang}.json")
        for stale in ("Create Wrench to", "Createのレンチを", "Createのレンチの"):
            check(stale not in text,
                  f"{lang} selection messages must not name the Create Wrench redundantly")


def strip_java_comments_and_literals(source: str, source_name: str) -> str:
    """Blanks out comments and literals so delimiter balancing sees code only."""
    output: list[str] = []
    i = 0
    state = "code"
    while i < len(source):
        c = source[i]
        n = source[i + 1] if i + 1 < len(source) else ""
        if state == "code":
            if c == "/" and n == "/":
                output.extend("  ")
                i += 2
                state = "line_comment"
                continue
            if c == "/" and n == "*":
                output.extend("  ")
                i += 2
                state = "block_comment"
                continue
            if c == '"':
                output.append(" ")
                i += 1
                state = "string"
                continue
            if c == "'":
                output.append(" ")
                i += 1
                state = "char"
                continue
            output.append(c)
            i += 1
            continue
        if state == "line_comment":
            if c == "\n":
                output.append("\n")
                state = "code"
            else:
                output.append(" ")
            i += 1
            continue
        if state == "block_comment":
            if c == "*" and n == "/":
                output.extend("  ")
                i += 2
                state = "code"
            else:
                output.append("\n" if c == "\n" else " ")
                i += 1
            continue
        if state in {"string", "char"}:
            if c == "\\":
                output.extend("  " if n else " ")
                i += 2 if n else 1
                continue
            terminator = '"' if state == "string" else "'"
            output.append(" ")
            i += 1
            if c == terminator:
                state = "code"
            continue
    check(state in {"code", "line_comment"},
          f"Unclosed Java literal or block comment in {source_name}")
    return "".join(output)


def check_java_balance() -> None:
    for path in sorted((ROOT / "src/main/java").rglob("*.java")):
        relative = str(path.relative_to(ROOT))
        clean = strip_java_comments_and_literals(path.read_text(encoding="utf-8"), relative)
        stack: list[tuple[str, int]] = []
        pairs = {"}": "{", ")": "(", "]": "["}
        for index, char in enumerate(clean):
            if char in "{([":
                stack.append((char, index))
            elif char in "})]":
                check(bool(stack) and stack[-1][0] == pairs[char],
                      f"Unbalanced {char} in {relative}")
                if stack and stack[-1][0] == pairs[char]:
                    stack.pop()
        check(not stack, f"Unclosed delimiter in {relative}")


def check_javac_parser() -> None:
    """Ask javac to parse every source file, ignoring the expected missing-class errors."""
    javac = shutil.which("javac")
    check(javac is not None, "javac is required for parser validation")
    if javac is None:
        return

    probe = subprocess.run([javac, "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           text=True, encoding="utf-8", errors="replace", check=False)
    match = re.search(r"javac (\d+)", probe.stdout or "")
    major = int(match.group(1)) if match else 0
    check(major >= 21, f"javac 21 or newer is required for parser validation (found {major or 'unknown'})")
    if major < 21:
        return

    syntax_diagnostics = (
        "compiler.err.expected",
        "compiler.err.illegal.start.of",
        "compiler.err.premature.eof",
        "compiler.err.unclosed",
        "compiler.err.reached.end.of.file.while.parsing",
        "compiler.err.else.without.if",
        "compiler.err.catch.without.try",
        "compiler.err.try.without.catch.finally.or.resource.decls",
        "compiler.err.invalid.meth.decl.ret.type.req",
        "compiler.err.class.or.intf.expected",
    )
    with tempfile.TemporaryDirectory(prefix="csm-javac-parse-") as output_dir:
        for path in sorted((ROOT / "src/main/java").rglob("*.java")):
            result = subprocess.run(
                [
                    javac,
                    "-XDrawDiagnostics",
                    "-Xmaxerrs", "1000",
                    "-proc:none",
                    "--release", "21",
                    "-d", output_dir,
                    str(path),
                ],
                cwd=output_dir,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
                encoding="utf-8",
                errors="replace",
                check=False,
            )
            found = [marker for marker in syntax_diagnostics if marker in result.stdout]
            check(not found,
                  f"javac syntax diagnostics in {path.relative_to(ROOT)}: {found}")


def to_controller(offset: tuple[int, int, int], facing: str) -> tuple[int, int, int]:
    """Mirrors SelectionData#toControllerFrame."""
    x, y, z = offset
    return {
        "NORTH": (x, y, z),
        "EAST": (z, y, -x),
        "SOUTH": (-x, y, -z),
        "WEST": (-z, y, x),
    }[facing]


def from_controller(offset: tuple[int, int, int], facing: str) -> tuple[int, int, int]:
    """Mirrors SelectionData#fromControllerFrame."""
    x, y, z = offset
    return {
        "NORTH": (x, y, z),
        "EAST": (-z, y, x),
        "SOUTH": (-x, y, -z),
        "WEST": (z, y, -x),
    }[facing]


def rotate_y(offset: tuple[int, int, int], quarter_turns: int) -> tuple[int, int, int]:
    x, y, z = offset
    for _ in range(quarter_turns % 4):
        x, z = -z, x
    return x, y, z


def check_rotations() -> None:
    facings = ["NORTH", "EAST", "SOUTH", "WEST"]
    samples = [(0, 0, 0), (1, 2, 3), (-7, 4, 9), (128, -64, -5)]
    for facing in facings:
        for sample in samples:
            check(from_controller(to_controller(sample, facing), facing) == sample,
                  f"Rotation round-trip failed for {facing} {sample}")

    for base_facing_index in range(4):
        for sample in samples:
            stored = to_controller(sample, facings[base_facing_index])
            for turns in range(4):
                rotated_sample = rotate_y(sample, turns)
                rotated_facing = facings[(base_facing_index + turns) % 4]
                check(to_controller(rotated_sample, rotated_facing) == stored,
                      f"Controller-frame invariance failed for {facings[base_facing_index]} "
                      f"{sample}, turns={turns}")


def check_source_java_matches_rotation_model() -> None:
    """Guards the Python rotation model above against edits to the Java implementation."""
    selection = read("src/main/java/dev/yattu/createselectivemachinery/content/SelectionData.java")
    for fragment in (
        "case EAST -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());",
        "case WEST -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());",
        "case EAST -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());",
        "case WEST -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());",
    ):
        check(fragment in selection,
              "SelectionData rotation no longer matches the validated model: " + fragment)


def check_no_redistributed_assets() -> None:
    resources = ROOT / "src/main/resources"
    check(not list((resources / "assets").rglob("*.png")),
          "Create asset PNG files must not be copied into this repository")
    for relative, value in (
        ("data/create/tags/item/contraption_controlled.json",
         "create_selective_machinery:selective_drill"),
        ("data/minecraft/tags/block/mineable/pickaxe.json",
         "create_selective_machinery:selective_drill"),
    ):
        path = resources / relative
        check(path.is_file(), f"Missing tag file: {relative}")
        if path.is_file():
            values = json.loads(path.read_text(encoding="utf-8")).get("values", [])
            check(value in values, f"{relative} must list {value}")


def check_metadata(props: dict[str, str]) -> None:
    check(props.get("minecraft_version") == "1.21.1", "Unexpected Minecraft version")
    check(props.get("neo_version") == "21.1.219", "Unexpected NeoForge version")
    check(props.get("create_version") == "6.0.10-280", "Unexpected Create version")
    check(props.get("mod_version") == "1.3.0", "Mod version must be 1.3.0")
    check(props.get("mod_license") == "Apache-2.0", "License metadata must be Apache-2.0")

    readme = read("README.md")
    for value in ("1.3.0", "フィルタードリル", "Createのレンチ", "Apache License 2.0"):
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
    check_selection_highlight()
    check_drill_filter_mode()
    check_java_balance()
    check_javac_parser()
    check_rotations()
    check_source_java_matches_rotation_model()
    check_no_redistributed_assets()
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
    print("Selection highlight wiring: PASS")
    print("Filtered Drill whitelist/blacklist mode: PASS")
    print("Java delimiters and javac parser pass: PASS")
    print("Rotation round-trips and horizontal-rotation invariance: PASS")
    print("No redistributed Create assets, tags intact: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
