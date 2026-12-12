# Changelog

[日本語](CHANGELOG.ja.md) | English

## 1.3.0

- Fixed selection mode being impossible to enter or leave. The panel's `useWithoutItem` override consumed the click before `WrenchItem#useOn` could run, so `WrenchItemMixin` never fired. The panel now returns `SKIP_DEFAULT_BLOCK_INTERACTION` from `useItemOn` while a Create Wrench is held.
- Made the Filtered Drill filter mode box editable without a wrench.
- Added the filter and mode boxes to the drill's rear face, opposite the head, so drills packed side by side on a contraption stay configurable. The head face stays excluded: the drill's `CASING_12PX` collision shape stops 12 voxels along the facing axis rather than at the block boundary, so a box placed for a boundary face would sit 3.5 voxels off that surface and use up almost all of the 4 voxel hit radius, and the spinning head renders over it.
- Moved the filter box to the left half of the drill's lateral faces and the mode box to the right half. Value boxes hit-test as a 4-voxel-radius sphere and the first registered behaviour wins, so the previous 4.5-voxel gap let the filter box swallow clicks aimed at the mode box. That made the mode box unusable while holding a block, because the filter box short-interacts to set the filter instead of opening a board.
- Added a Filtered Drill filter mode on a value box beside the filter box. `Break only filtered blocks` keeps the previous matching behaviour; `Break everything but filtered blocks` inverts it. Blacklist mode also breaks blocks that have no item form, since such blocks can never be listed in a filter. The mode persists under Create's `ScrollValue` key, so drills saved before this option read back as whitelist.
- Changed an unset filter to break everything in both modes, matching a plain Mechanical Drill. Previously an unset filter broke nothing. A drill whose block-entity data cannot be read at all still breaks nothing, because that is a lost configuration rather than a deliberately empty one.
- Added a selection highlight. Actors registered to the bound panel are outlined through Create's `Outliner` while a wrench is in selection mode.
- Dropped the redundant Create Wrench wording from the selection mode messages.
- Restored the static checks that were removed in 1.2.0: javac parser pass, Java delimiter balance, rotation round-trips and horizontal-rotation invariance, no-redistributed-Create-assets, and tag integrity. The javac check now fails loudly when javac is older than 21 instead of silently passing, and CI sets up JDK 21 before running it.
- Added a check that this mod's language files only define keys in its own namespace, so another mod's UI text is never redefined.
- Bumped the mod version to 1.3.0.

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
