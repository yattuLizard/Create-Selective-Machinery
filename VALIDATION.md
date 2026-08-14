# Validation

Target: Create: Selective Machinery 1.3.0

The repository contains two validation layers．

1. `python3 scripts/validate_source.py` checks source/resource consistency without resolving Minecraft dependencies．
2. GitHub Actions runs the static validator and then `./gradlew build --stacktrace` with Java 21，which performs the real NeoForge/Create compilation and resource processing．

The 1.3.0 validator checks，among other things:

- the dedicated Contraption Actor Selector item，model，and recipe are absent;
- Create Wrench integration is present through `WrenchItemMixin` and `WrenchSelectionHandler`;
- Individual Contraption Controls no longer stores or enforces a single target block type;
- the runtime still honours `MovementBehaviour#canBeDisabledVia`;
- the dedicated creative tab is registered and contains both mod-added block items;
- the drill translation is `Filtered Drill` / `フィルタードリル` while the `selective_drill` registry ID remains stable;
- JSON，expanded NeoForge TOML，translation parity，version metadata，Apache-2.0 licensing，and required resources are consistent;
- the Filtered Drill exposes whitelist／blacklist as a scroll option whose `WHITELIST` constant stays at ordinal 0，so drills stored before the option existed keep their behaviour;
- an unset filter breaks everything in both modes，while unreadable block-entity data still breaks nothing;
- the filter and mode value boxes sit at least 8 voxels apart，because a value box hit-tests as a 4 voxel radius sphere and the first registered behaviour wins;
- both value boxes cover every face except the drill head，whose collision surface stops short of the block boundary;
- the selection highlight is client-only，draws through Create's `Outliner`，reuses Create's own selection texture，and is cleared when selection mode ends;
- the mode box is not gated behind a wrench;
- no PNG is redistributed and this mod's language files define keys only in its own namespace．

## In-game verification

The author ran `docs/TEST_PLAN.md` against 1.3.0 in a Minecraft 1.21.1 client with Create 6.0.10 and reported no failures．Selection mode entry and exit，the selection highlight，the Filtered Drill filter mode box，and the value box placement on the lateral and rear faces were each confirmed directly while the corresponding change was made．

This is the author's own manual run rather than an automated suite，so re-running the plan remains the way to verify future changes．

A GitHub Actions build result should be treated as the authoritative compile check for this branch．
