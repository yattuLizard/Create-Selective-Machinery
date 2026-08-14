#!/usr/bin/env python3
"""Static consistency checks that do not require Minecraft dependencies."""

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


def read_properties(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def strip_java_comments_and_literals(source: str, source_name: str) -> str:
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
    """Ask javac to parse every source file and ignore expected missing-class errors."""
    javac = shutil.which("javac")
    check(javac is not None, "javac is required for parser validation")
    if javac is None:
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
    with tempfile.TemporaryDirectory(prefix="icc-javac-parse-") as output_dir:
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
            diagnostics = result.stdout
            found = [marker for marker in syntax_diagnostics if marker in diagnostics]
            check(not found,
                  f"javac syntax diagnostics in {path.relative_to(ROOT)}: {found}")


def check_json_files() -> dict[Path, object]:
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


def expanded_toml(properties: dict[str, str]) -> tuple[str, dict[str, object] | None]:
    path = ROOT / "src/main/resources/META-INF/neoforge.mods.toml"
    source = path.read_text(encoding="utf-8")
    for key, value in properties.items():
        source = source.replace("${" + key + "}", value)
    leftovers = sorted(set(re.findall(r"\$\{[^}]+}", source)))
    check(not leftovers, f"Unexpanded TOML placeholders: {leftovers}")
    try:
        return source, tomllib.loads(source)
    except Exception as exc:  # noqa: BLE001
        check(False, f"Expanded neoforge.mods.toml is invalid: {exc}")
        return source, None


def check_toml(properties: dict[str, str]) -> None:
    _, parsed = expanded_toml(properties)
    if parsed is None:
        return
    check(parsed.get("modLoader") == "javafml", "modLoader must be javafml")
    mods = parsed.get("mods", [])
    check(isinstance(mods, list) and len(mods) == 1,
          "Exactly one [[mods]] entry is expected")
    if isinstance(mods, list) and mods:
        check(mods[0].get("modId") == properties.get("mod_id"), "TOML modId mismatch")
        check(mods[0].get("license", properties.get("mod_license")) == properties.get("mod_license"),
              "TOML license mismatch")
    check(parsed.get("license") == "Apache-2.0", "Expanded TOML license must be Apache-2.0")
    mixins = parsed.get("mixins", [])
    check(isinstance(mixins, list) and mixins and
          mixins[0].get("config") == "create_selective_machinery.mixins.json",
          "Mixin config is not declared")

    dependencies = parsed.get(f"dependencies", {})
    # tomllib represents [[dependencies.modid]] as a nested table.
    mod_deps = dependencies.get(properties["mod_id"], []) if isinstance(dependencies, dict) else []
    create_ranges = [dep.get("versionRange") for dep in mod_deps
                     if isinstance(dep, dict) and dep.get("modId") == "create"]
    check(create_ranges == ["[6.0.10,6.1.0)"], "Create dependency range mismatch")


def check_translation_keys(parsed_json: dict[Path, object]) -> None:
    java_text = "\n".join(
        path.read_text(encoding="utf-8")
        for path in sorted((ROOT / "src/main/java").rglob("*.java"))
    )
    used = set(re.findall(
        r'"((?:block|item|message|tooltip|filter)\.create_selective_machinery\.[a-z0-9_.]+)"',
        java_text,
    ))
    lang_dir = ROOT / "src/main/resources/assets/create_selective_machinery/lang"
    en = parsed_json.get(lang_dir / "en_us.json", {})
    ja = parsed_json.get(lang_dir / "ja_jp.json", {})
    check(isinstance(en, dict), "en_us.json must be an object")
    check(isinstance(ja, dict), "ja_jp.json must be an object")
    if isinstance(en, dict) and isinstance(ja, dict):
        check(not (used - set(en)), f"Missing en_us keys: {sorted(used - set(en))}")
        check(not (used - set(ja)), f"Missing ja_jp keys: {sorted(used - set(ja))}")
        check(set(en) == set(ja), "en_us and ja_jp key sets differ")
        for key in (
            "block.create_selective_machinery.selective_drill",
            "filter.create_selective_machinery.selective_drill",
        ):
            check(key in en and key in ja, f"Missing Selective Drill translation: {key}")


def to_controller(offset: tuple[int, int, int], facing: str) -> tuple[int, int, int]:
    x, y, z = offset
    return {
        "NORTH": (x, y, z),
        "EAST": (z, y, -x),
        "SOUTH": (-x, y, -z),
        "WEST": (-z, y, x),
    }[facing]


def from_controller(offset: tuple[int, int, int], facing: str) -> tuple[int, int, int]:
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


def require_json(parsed_json: dict[Path, object], relative: str) -> object:
    path = ROOT / "src/main/resources" / relative
    check(path.is_file(), f"Missing resource: {path.relative_to(ROOT)}")
    return parsed_json.get(path, {})


def check_resources(parsed_json: dict[Path, object], properties: dict[str, str]) -> None:
    resources = ROOT / "src/main/resources"
    expected = [
        "assets/create_selective_machinery/blockstates/individual_contraption_controls.json",
        "assets/create_selective_machinery/blockstates/selective_drill.json",
        "assets/create_selective_machinery/models/item/individual_contraption_controls.json",
        "assets/create_selective_machinery/models/item/actor_selector.json",
        "assets/create_selective_machinery/models/item/selective_drill.json",
        "data/create_selective_machinery/recipe/individual_contraption_controls.json",
        "data/create_selective_machinery/recipe/actor_selector.json",
        "data/create_selective_machinery/recipe/selective_drill.json",
        "data/create_selective_machinery/loot_table/blocks/individual_contraption_controls.json",
        "data/create_selective_machinery/loot_table/blocks/selective_drill.json",
        "data/create/tags/item/contraption_controlled.json",
        "data/minecraft/tags/block/mineable/pickaxe.json",
        "create_selective_machinery.mixins.json",
    ]
    for relative in expected:
        check((resources / relative).is_file(), f"Missing resource: src/main/resources/{relative}")

    pack = parsed_json.get(resources / "pack.mcmeta", {})
    check(isinstance(pack, dict) and pack.get("pack", {}).get("pack_format") == 34,
          "Minecraft 1.21.1 resource pack_format must be 34")

    mixin = parsed_json.get(resources / "create_selective_machinery.mixins.json", {})
    check(isinstance(mixin, dict) and mixin.get("compatibilityLevel") == "JAVA_21",
          "Mixin compatibility level must be JAVA_21")
    check(isinstance(mixin, dict) and "AbstractContraptionEntityMixin" in mixin.get("mixins", []),
          "Actor runtime mixin is not listed")
    check(isinstance(mixin, dict) and "ContraptionColliderMixin" in mixin.get("mixins", []),
          "Selective Drill collision mixin is not listed")

    recipe_dir = resources / "data/create_selective_machinery/recipe"
    for path in sorted(recipe_dir.glob("*.json")):
        recipe = parsed_json.get(path, {})
        check(isinstance(recipe, dict) and "id" in recipe.get("result", {}),
              f"1.21 recipe result must use id: {path.relative_to(ROOT)}")

    selector_recipe = parsed_json.get(recipe_dir / "actor_selector.json", {})
    check(isinstance(selector_recipe, dict) and selector_recipe.get("category") == "equipment",
          "Actor Selector recipe category must be equipment")

    drill_recipe = parsed_json.get(recipe_dir / "selective_drill.json", {})
    check(isinstance(drill_recipe, dict) and
          drill_recipe.get("result", {}).get("id") ==
          "create_selective_machinery:selective_drill",
          "Selective Drill recipe result mismatch")
    drill_key = drill_recipe.get("key", {}) if isinstance(drill_recipe, dict) else {}
    check(drill_key.get("D", {}).get("item") == "create:mechanical_drill",
          "Selective Drill recipe must use the Mechanical Drill")

    panel_blockstate = parsed_json.get(
        resources / "assets/create_selective_machinery/blockstates/individual_contraption_controls.json", {})
    check("create:block/contraption_controls/block" in json.dumps(panel_blockstate),
          "Control panel blockstate must reference the Create model")

    drill_blockstate = parsed_json.get(
        resources / "assets/create_selective_machinery/blockstates/selective_drill.json", {})
    variants = drill_blockstate.get("variants", {}) if isinstance(drill_blockstate, dict) else {}
    check(len(variants) == 12, "Selective Drill blockstate must contain 12 facing/water variants")
    check(all(value.get("model") == "create:block/mechanical_drill/block"
              for value in variants.values() if isinstance(value, dict)),
          "Selective Drill blockstate must reference the Create Mechanical Drill block model")

    drill_item_model = parsed_json.get(
        resources / "assets/create_selective_machinery/models/item/selective_drill.json", {})
    check(isinstance(drill_item_model, dict) and
          drill_item_model.get("parent") == "create:block/mechanical_drill/item",
          "Selective Drill item model must reference the Create Mechanical Drill item model")

    drill_loot = parsed_json.get(
        resources / "data/create_selective_machinery/loot_table/blocks/selective_drill.json", {})
    check("create_selective_machinery:selective_drill" in json.dumps(drill_loot),
          "Selective Drill loot table must drop the Selective Drill")

    controlled_tag = parsed_json.get(
        resources / "data/create/tags/item/contraption_controlled.json", {})
    check(isinstance(controlled_tag, dict) and not controlled_tag.get("replace", True) and
          "create_selective_machinery:selective_drill" in controlled_tag.get("values", []),
          "Selective Drill must be appended to create:contraption_controlled")

    pickaxe_tag = parsed_json.get(
        resources / "data/minecraft/tags/block/mineable/pickaxe.json", {})
    check(isinstance(pickaxe_tag, dict) and
          "create_selective_machinery:selective_drill" in pickaxe_tag.get("values", []),
          "Selective Drill must be mineable with a pickaxe")

    check(not list((resources / "assets/create_selective_machinery").rglob("*.png")),
          "Create asset PNG files must not be copied into this repository")

    check(properties.get("minecraft_version") == "1.21.1", "Unexpected Minecraft version")
    check(properties.get("neo_version") == "21.1.219", "Unexpected NeoForge version")
    check(properties.get("create_version") == "6.0.10-280", "Unexpected Create artifact version")
    check(properties.get("vanillin_version") == "1.1.3-41", "Unexpected Vanillin version")
    check(properties.get("mod_version") == "1.1.0", "Mod version must be 1.1.0")
    check(properties.get("mod_license") == "Apache-2.0", "Mod license must be Apache-2.0")


def check_java_feature_wiring() -> None:
    java_root = ROOT / "src/main/java/dev/yattu/createselectivemachinery"
    all_java = "\n".join(
        path.read_text(encoding="utf-8")
        for path in sorted(java_root.rglob("*.java"))
    )
    files = {
        path.name: path.read_text(encoding="utf-8")
        for path in sorted((java_root / "content").glob("*.java"))
    }

    check("MAX_TARGETS = 64" in all_java or "MAX_TARGETS = SelectionData.MAX_TARGETS" in all_java,
          "64-target limit is not present in Java")
    check("MAX_DISTANCE = 128" in all_java or "MAX_DISTANCE_SQUARED" in all_java,
          "128-block target range is not present in Java")

    required_classes = (
        "SelectiveDrillBlock.java",
        "SelectiveDrillBlockEntity.java",
        "SelectiveDrillFilterMatcher.java",
        "SelectiveDrillFilterSlot.java",
        "SelectiveDrillMovementBehaviour.java",
        "SelectiveDrillRenderer.java",
    )
    for name in required_classes:
        check(name in files, f"Missing Selective Drill source file: {name}")

    block = files.get("SelectiveDrillBlock.java", "")
    be = files.get("SelectiveDrillBlockEntity.java", "")
    matcher = files.get("SelectiveDrillFilterMatcher.java", "")
    movement = files.get("SelectiveDrillMovementBehaviour.java", "")
    renderer = files.get("SelectiveDrillRenderer.java", "")

    check("extends DrillBlock" in block, "SelectiveDrillBlock must extend DrillBlock")
    check("SELECTIVE_DRILL_BLOCK_ENTITY.get()" in block,
          "SelectiveDrillBlock must return the custom block entity type")
    check("SelectiveDrillPlacementHelper" in block,
          "SelectiveDrillBlock must have a placement helper for its own item")

    check("extends DrillBlockEntity" in be,
          "SelectiveDrillBlockEntity must extend DrillBlockEntity")
    check("new FilteringBehaviour" in be and "SelectiveDrillFilterSlot" in be,
          "SelectiveDrillBlockEntity must register FilteringBehaviour")
    check("instanceof BlockItem" in be and "instanceof FilterItem" in be,
          "Selective Drill filter predicate must accept blocks and Create filters")
    check("filtering.getFilter().isEmpty()" in be and "return false" in be,
          "Stationary Selective Drill must break nothing with an empty filter")
    check("super.canBreak" in be and "filtering.test" in be,
          "Stationary Selective Drill must compose Create breakability and filter matching")
    check("resetBreakingProgress" in be and "destroyBlockProgress" in be,
          "Changing the stationary drill filter must clear breaking progress")

    check("state.getBlock().asItem()" in matcher,
          "Selective Drill must convert BlockState to its block item")
    check("context.getFilterFromBE()" in matcher,
          "Moving Selective Drill must read the captured FilteringBehaviour NBT")
    check('blockEntityData.getCompound("Filter")' in matcher and
          "FilterItemStack.of" in matcher and "level.registryAccess()" in matcher,
          "Collision checks must be able to decode the captured filter NBT directly")
    check("filter.isEmpty()" in matcher and "return false" in matcher,
          "Moving Selective Drill must break nothing with an empty filter")
    check("filter.test(level, candidate)" in matcher,
          "Moving Selective Drill must use Create filter semantics")

    check("extends DrillMovementBehaviour" in movement,
          "SelectiveDrillMovementBehaviour must extend DrillMovementBehaviour")
    check("super.canBreak" in movement and "SelectiveDrillFilterMatcher.matches" in movement,
          "Moving drill must compose stock breakability and filter matching")
    check("shouldDestroyStartBlock" in movement,
          "Moving drill must protect non-matching falling blocks")
    check("protected void onBlockBroken" not in movement,
          "Moving drill must preserve Create's falling-block retry/stall logic")
    check("ThreadLocal<MovementContext>" in movement and "finally" in movement,
          "Movement context bridge must be thread-local and restored in finally")
    check("canBreakWithFilter" in movement and "CompoundTag blockEntityData" in movement,
          "Moving drill must expose a filter-aware collision preflight")

    collision_mixin_path = java_root / "mixin/ContraptionColliderMixin.java"
    check(collision_mixin_path.is_file(), "Selective Drill collision mixin source is missing")
    collision_mixin = (collision_mixin_path.read_text(encoding="utf-8")
                       if collision_mixin_path.is_file() else "")
    check("com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour" in collision_mixin,
          "Collision mixin imports the wrong Create BlockBreakingMovementBehaviour class")
    check("@Mixin(value = ContraptionCollider.class" in collision_mixin and
          "@Redirect" in collision_mixin and
          'method = "isCollidingWithWorld"' in collision_mixin,
          "Collision mixin must intercept Create's terrain-collision breakability check")
    check("breakingPos.subtract(anchor)" in collision_mixin and
          "contraption.getBlocks().get(localPos)" in collision_mixin,
          "Collision mixin must recover the drill's local contraption position")
    check("canBreakWithFilter" in collision_mixin and "drillInfo.nbt()" in collision_mixin,
          "Collision mixin must supply captured drill NBT to the filter check")

    check("extends KineticBlockEntityRenderer" in renderer,
          "Selective Drill must use a kinetic block-entity renderer")
    check("AllPartialModels.DRILL_HEAD" in renderer,
          "Selective Drill renderer must render the standard drill head")
    check("FilteringRenderer.renderOnBlockEntity" in renderer,
          "Selective Drill renderer must render its configured filter")

    mod_main = (java_root / "CreateSelectiveMachinery.java").read_text(encoding="utf-8")
    registry = (java_root / "registry/ModContent.java").read_text(encoding="utf-8")
    client = (java_root / "client/ClientEvents.java").read_text(encoding="utf-8")
    check("SELECTIVE_DRILL" in registry and "SELECTIVE_DRILL_BLOCK_ENTITY" in registry,
          "Selective Drill block, item, and block entity registration is missing")
    check("new SelectiveDrillMovementBehaviour()" in mod_main,
          "Selective Drill movement behaviour registration is missing")
    check("BlockStressValues.IMPACTS.register" in mod_main and "4.0D" in mod_main,
          "Selective Drill stress impact must be registered as 4.0")
    check("SELECTIVE_DRILL_ITEM" in mod_main and "CreativeModeTabs.FUNCTIONAL_BLOCKS" in mod_main,
          "Selective Drill creative-tab entry is missing")
    check("SelectiveDrillRenderer::new" in client,
          "Selective Drill block-entity renderer registration is missing")


def check_gradle_and_license(properties: dict[str, str]) -> None:
    build = (ROOT / "build.gradle").read_text(encoding="utf-8")
    workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    license_text = (ROOT / "LICENSE").read_text(encoding="utf-8")
    notice_text = (ROOT / "NOTICE").read_text(encoding="utf-8") if (ROOT / "NOTICE").is_file() else ""

    check("net.neoforged.gradle.userdev' version '7.1.38'" in build,
          "Unexpected NeoGradle userdev plugin")
    check('com.simibubi.create:create-${minecraft_version}:${create_version}:slim' in build,
          "Create slim dependency is missing")
    check("https://raw.githubusercontent.com/Fuzss/modresources/main/maven" in build,
          "Fuzss modresources Maven repository is missing")
    check('dev.engine-room.vanillin:vanillin-neoforge-${minecraft_version}:${vanillin_version}' in build,
          "Vanillin runtime dependency is missing")
    check("java.toolchain.languageVersion = JavaLanguageVersion.of(21)" in build,
          "Java 21 toolchain is missing")
    check("from('LICENSE')" in build and "from('NOTICE')" in build,
          "JAR must include LICENSE and NOTICE")
    check("NOTICE.md" not in build, "Build still references obsolete NOTICE.md")
    check("./gradlew build" in workflow,
          "CI must build through the committed Gradle wrapper")
    check("gradle-version:" not in workflow,
          "CI must not pin a Gradle version separate from the wrapper")
    check((ROOT / "gradle/wrapper/gradle-wrapper.properties").is_file(),
          "Gradle wrapper is missing from the repository")

    for value in (
        properties["minecraft_version"],
        properties["neo_version"],
        "Create 6.0.10",
        "1.1.0",
        "選別ドリル",
        "Apache License 2.0",
    ):
        check(value in readme, f"README does not mention {value}")
    check("create_selective_machinery-1.1.0+mc1.21.1.jar" in readme,
          "README build output name is stale")
    check("フィルター未設定時" in readme and "何も破壊しません" in readme,
          "README must document safe empty-filter behaviour")
    check("BlockStateプロパティまでは区別しません" in readme,
          "README must document block-item matching granularity")
    check("Mixinを1か所" not in readme,
          "README still claims that only one Mixin is used")
    check("AbstractContraptionEntity#tickActors" in readme and
          "ContraptionCollider#isCollidingWithWorld" in readme,
          "README must document both runtime integration Mixins")

    check("Apache License" in license_text and "Version 2.0, January 2004" in license_text,
          "LICENSE is not Apache License 2.0")
    check("TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION" in license_text,
          "Apache License terms are incomplete")
    check((ROOT / "NOTICE").is_file(), "NOTICE file is missing")
    check("MIT License" in notice_text and
          "The Create Team / The Creators of Create" in notice_text,
          "NOTICE must retain the Create MIT attribution")
    check("Permission is hereby granted, free of charge" in notice_text and
          "THE SOFTWARE IS PROVIDED \"AS IS\"" in notice_text,
          "NOTICE does not contain the complete MIT notice")
    check(not (ROOT / "NOTICE.md").exists(), "Obsolete NOTICE.md remains in repository")
    distributable_text = "\n".join(
        path.read_text(encoding="utf-8", errors="replace")
        for root in (ROOT / "src", ROOT / "README.md", ROOT / "CHANGELOG.md", ROOT / "build.gradle")
        for path in ([root] if root.is_file() else root.rglob("*"))
        if path.is_file() and path.suffix not in {".png"}
    )
    stale_mit_notice = "Licensed under the MIT License; see " + "NOTICE.md"
    check(stale_mit_notice not in distributable_text,
          "A source file still claims the repository is MIT-licensed")
    check("SPDX-License-Identifier: Apache-2.0" in distributable_text,
          "No Apache-2.0 SPDX source header was found")


def main() -> int:
    properties = read_properties(ROOT / "gradle.properties")
    parsed_json = check_json_files()
    check_toml(properties)
    check_java_balance()
    check_javac_parser()
    check_translation_keys(parsed_json)
    check_rotations()
    check_resources(parsed_json, properties)
    check_java_feature_wiring()
    check_gradle_and_license(properties)

    if ERRORS:
        print(f"FAILED: {len(ERRORS)} of {CHECKS} checks failed")
        for error in ERRORS:
            print(f"- {error}")
        return 1

    java_files = len(list((ROOT / "src/main/java").rglob("*.java")))
    resource_files = len(list((ROOT / "src/main/resources").rglob("*.*")))
    print(f"PASS: {CHECKS} static checks")
    print(f"Java files: {java_files}")
    print(f"Resource files: {resource_files}")
    print("javac parser pass (dependency-resolution diagnostics ignored): PASS")
    print("Rotation round-trips and horizontal-rotation invariance: PASS")
    print("JSON and expanded NeoForge TOML: PASS")
    print("Selective Drill wiring and Apache-2.0 repository checks: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
