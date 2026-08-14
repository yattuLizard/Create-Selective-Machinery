# Validation

Target: Create: Selective Machinery 1.2.0

The repository contains two validation layers．

1. `python3 scripts/validate_source.py` checks source/resource consistency without resolving Minecraft dependencies．
2. GitHub Actions runs the static validator and then `./gradlew build --stacktrace` with Java 21，which performs the real NeoForge/Create compilation and resource processing．

The 1.2.0 validator checks，among other things:

- the dedicated Contraption Actor Selector item，model，and recipe are absent;
- Create Wrench integration is present through `WrenchItemMixin` and `WrenchSelectionHandler`;
- Individual Contraption Controls no longer stores or enforces a single target block type;
- the runtime still honours `MovementBehaviour#canBeDisabledVia`;
- the dedicated creative tab is registered and contains both mod-added block items;
- the drill translation is `Filtered Drill` / `フィルタードリル` while the `selective_drill` registry ID remains stable;
- JSON，expanded NeoForge TOML，translation parity，version metadata，Apache-2.0 licensing，and required resources are consistent．

A GitHub Actions build result should be treated as the authoritative compile check for this branch．
