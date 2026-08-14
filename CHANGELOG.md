# Changelog

## 1.2.0

- Renamed the Selective Drill display name to `Filtered Drill` / `フィルタードリル`. The existing `selective_drill` registry ID is retained for world compatibility.
- Removed the dedicated Contraption Actor Selector item, model, and recipe.
- Integrated actor selection into Create's standard Wrench.
- Added an explicit selection-mode exit by right-clicking the currently bound control panel again.
- Removed the one-block-type restriction from Individual Contraption Controls. One panel can now select mixed Create actor types up to the existing 64-target limit.
- Kept Create's `MovementBehaviour#canBeDisabledVia` result authoritative at runtime, so actors Create marks as non-disableable are not force-disabled.
- Added a dedicated `Create: Selective Machinery` creative tab containing all items added by this mod.
- Added migration cleanup for the v1.1 single-target-block NBT field while retaining existing stored target offsets.
- Bumped the mod version to 1.2.0.

## 1.1.0

- Renamed the mod to Create: Selective Machinery. The mod ID is now `create_selective_machinery` and the Java package is now `dev.yattu.createselectivemachinery`.
- Fixed the `jar` task failing under Gradle's configuration cache.
- Committed a Gradle wrapper and switched CI to build through it.
- Added the Selective Drill.
- Added direct block, List Filter, and Attribute Filter support.
- Added filter enforcement for both stationary drills and moving contraptions.
- Added filter-aware terrain-collision preflight for translating contraptions.
- Preserved Create's falling-block retry and stall logic while preventing non-matching falling blocks from being destroyed.
- Made an empty drill filter break no blocks.
- Added compatibility with standard Contraption Controls and Individual Contraption Controls.
- Matched the Mechanical Drill stress impact of 4 SU/RPM.
- Relicensed the repository from MIT to Apache License 2.0 while retaining the required Create MIT notice.

## 1.0.0

- Initial Individual Contraption Controls and Contraption Actor Selector implementation.
