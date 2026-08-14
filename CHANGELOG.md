# Changelog

## 1.1.0

- Renamed the mod to Create: Selective Machinery. The mod ID is now `create_selective_machinery` and the Java package is now `dev.yattu.createselectivemachinery`. The Individual Contraption Controls block, the Contraption Actor Selector, and the Selective Drill keep their own registry names.
- Fixed the `jar` task failing under Gradle's configuration cache. The `LICENSE`/`NOTICE` rename closure read the `base` extension from inside the closure, which is not available at execution time.
- Committed a Gradle wrapper (9.2.0) and switched CI to build through it instead of installing a separate Gradle.
- Added the Selective Drill.
- Added direct block, List Filter, and Attribute Filter support.
- Added filter enforcement for both stationary drills and moving contraptions.
- Added filter-aware terrain-collision preflight for translating contraptions.
- Preserved Create's falling-block retry and stall logic while preventing non-matching falling blocks from being destroyed.
- Made an empty Selective Drill filter break no blocks.
- Added compatibility with standard Contraption Controls and Individual Contraption Controls.
- Matched the Mechanical Drill stress impact of 4 SU/RPM.
- Relicensed the repository from MIT to Apache License 2.0 while retaining the required Create MIT notice.

## 1.0.0

- Initial Individual Contraption Controls and Contraption Actor Selector implementation.
