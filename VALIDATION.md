# Validation report

Validation date: 2026-08-14

## Completed

- Compared the implementation points against Create 6.0.10 build 280 source for `MovementBehaviour`，`MovementContext`，`BlockBreakingMovementBehaviour`，`DrillMovementBehaviour`，`DrillBlock`，`DrillBlockEntity`，`FilteringBehaviour`，`FilterItemStack`，`ContraptionCollider`，`AbstractContraptionEntity`，the stock Contraption Controls implementation，and the drill render paths．
- Verified that the Selective Drill first applies Create's normal breakability checks，then evaluates its captured Create filter．
- Verified that an empty filter is explicitly rejected rather than inheriting Create's normal empty-filter match-all semantics．
- Verified that direct block filters，List Filters，and Attribute Filters use Create's `FilterItemStack` semantics．
- Verified that the translating-contraption collision hook recovers the drill's local block information and supplies its captured `Filter` NBT to the breakability check．
- Verified that the Selective Drill preserves Create's falling-block retry and stall handler while preventing a non-matching top falling block from being destroyed．
- Compared the project scaffold against the official NeoForge 1.21.1 NeoGradle MDK settings used by this repository．
- Parsed every JSON resource．
- Expanded and parsed `META-INF/neoforge.mods.toml` as TOML．
- Checked Java delimiters and literal/comment termination across all source files．
- Ran `javac` as a parser over all Java files．Missing dependency diagnostics were ignored because the NeoForge，Minecraft，and Create binaries are unavailable in this environment．
- Checked translation-key parity between `en_us.json` and `ja_jp.json`．
- Tested all controller-frame coordinate transforms for round-trip correctness．
- Tested invariance when the panel and selected Actor are rotated together around the vertical axis．
- Checked expected registrations，recipes，loot tables，tags，blockstate/model references，Mixin declarations，Java 21 settings，required Maven repositories，pinned dependency versions，Apache License 2.0 metadata，and retained Create MIT attribution．
- Confirmed that no Create PNG asset is redistributed by the repository．

Static validation result:

```text
PASS: 1156 static checks
Java files: 19
Resource files: 17
javac parser pass (dependency-resolution diagnostics ignored): PASS
Rotation round-trips and horizontal-rotation invariance: PASS
JSON and expanded NeoForge TOML: PASS
Selective Drill wiring and Apache-2.0 repository checks: PASS
```

Run the same source-only validation with:

```bash
python3 scripts/validate_source.py
```

## Build verification

Performed on 2026-08-14 with JDK 21 (Temurin 21.0.10) and the committed Gradle wrapper (9.2.0) on Windows．

- `./gradlew build` succeeded．All dependencies (NeoForge 21.1.219，Minecraft 1.21.1，Create 6.0.10-280，Ponder，Flywheel，Registrate) resolved and the Minecraft decompile／recompile pipeline completed．
- All 19 Java files compiled against the real dependencies．Only two warnings remain，both for NeoForge's deprecated `EventBusSubscriber.Bus`．
- Produced `build/libs/create_selective_machinery-1.1.0+mc1.21.1.jar`（70 entries）．
- Verified that the packaged `META-INF/neoforge.mods.toml` has all Gradle placeholders expanded and declares the Mixin config．
- Verified that the JAR contains no PNG file，confirming that no Create asset is redistributed．
- Verified against `create-1.21.1-6.0.10-280` that every referenced Create asset ID exists: the two blockstate models，the three item models，the `wrench` texture，`contraption_controls/button`，`indicator_0` through `indicator_7`，`mechanical_drill/head`，and the nine textures those models depend on．
- Verified that the Selective Drill blockstate matches Create's own `mechanical_drill` blockstate rotation-for-rotation．

## Not completed in this environment

- No Minecraft client or dedicated-server launch was possible，so Mixin application was never exercised at runtime．
- No in-game stationary drill，piston，gantry，minecart，or train test was possible．
- Renderer code paths are compile-verified only；no frame has actually been drawn．

The included GitHub Actions workflow reproduces the `./gradlew build` above in a clean runner．A resulting JAR still requires the in-game tests listed in `docs/TEST_PLAN.md` before it should be treated as production-tested．
