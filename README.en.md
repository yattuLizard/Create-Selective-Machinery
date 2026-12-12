# Create: Selective Machinery

[日本語](README.md) | English

A small addon for Minecraft 1.21.1, NeoForge 21.1.219 and Create 6.0.10.
It adds `Individual Contraption Controls`, which control moving contraption actors one by one, and the `Filtered Drill`, which uses a filter to choose the blocks it breaks.

## Contents

### Individual Contraption Controls

Register up to 64 Create contraption actors by position, then stop and restart only the registered ones.
Not only Mechanical Rollers: any actor with a Create `MovementBehaviour` can be selected, such as the Mechanical Drill, Deployer, Harvester and Portable Storage Interface.
One panel can hold actors of different types at the same time.

At runtime the mod checks Create's `MovementBehaviour#canBeDisabledVia`. Actors that Create itself treats as impossible to disable from Contraption Controls are not stopped by this mod either. Create's own Contraption Controls cannot be selected.

- Right-click the panel with an empty hand to toggle the registered actors on or off.
- While stationary, the panel also responds to redstone: a signal stops the actors, no signal runs them.
- Works alongside Create's standard Contraption Controls. An actor stops if either of them requests a stop.
- Each panel registers up to 64 actors, within 128 blocks of the panel.
- On trains, only actors in the same Carriage Contraption as the panel are actually controlled.

### Selecting actors with the Create Wrench

Selection uses Create's standard Wrench. No dedicated tool is needed.

1. Place Individual Contraption Controls before assembling the train or contraption.
2. Right-click the panel with a Create Wrench to put that wrench into selection mode.
3. Right-click each Create actor you want to control with the same wrench. Right-click it again to deselect it.
4. Actors of different types, such as rollers, drills and deployers, can be registered to the same panel.
5. Right-click the same panel again during selection mode to leave selection mode.
6. Shift + right-click the panel to clear all registrations and bind the wrench to that panel.
7. Assemble the vehicle, then right-click the moving panel to switch the registered actors on or off.

Even in selection mode, using the wrench on an ordinary block without a MovementBehaviour performs Create's normal wrench action.

During selection mode, the actors registered to the panel are highlighted with a glowing outline. Adding or removing an actor updates the outline immediately, and the outline disappears when selection mode ends. Blocks in the world cannot carry the enchantment glint, so the mod uses the same highlight Create uses for chassis ranges and glue selections.

### Filtered Drill

A filtered drill based on Create's Mechanical Drill. The blocks it breaks depend on the combination of the filter and the mode. It works both as a stationary rotating machine and as an actor on trains and moving contraptions.

- Setting a block item directly makes that block the filter target.
- Create's List Filter can be used for whitelists or blacklists of several block types.
- Create's Attribute Filter can also be used.
- Two setting slots sit side by side: the filter slot on the left and the filter mode slot on the right.
- The slots appear on the four lateral faces and on the face opposite the drill head (the shaft side), but not on the drill head face. Drills on contraptions and trains need no rotational input, so even when drills are packed side by side and their lateral faces are covered, they can be configured from the shaft side.
- Hold right-click on the mode slot to switch between `Break only filtered blocks` and `Break everything but filtered blocks`. No wrench is needed, and it works while holding a block.
- With no filter set, the drill breaks everything in both modes, like a normal Mechanical Drill.
- Create's standard check for unbreakable blocks still applies.
- Stress impact is `4 SU/RPM`, the same as the Mechanical Drill.
- It can be stopped from both Create's standard Contraption Controls and this mod's Individual Contraption Controls.

The registry ID is `create_selective_machinery:selective_drill`. The ID was kept after the display name changed to Filtered Drill so that existing worlds stay compatible. Use this ID with `/give` and data packs.

## Using the Filtered Drill

1. Place the Filtered Drill and connect rotation to the rear shaft.
2. Look at any face other than the drill head. The filter slot appears on the left and the mode slot on the right.
3. Right-click the filter slot while holding the item of the block you want to target, a configured List Filter, or an Attribute Filter.
4. Hold right-click on the mode slot and choose `Break only filtered blocks` or `Break everything but filtered blocks`.
5. To remove the filter, right-click the filter slot with an empty hand. Once the filter is unset, the drill breaks everything in both modes.
6. For trains and moving contraptions, set the filter and the mode before assembling.

When a block is set directly, the drill converts the BlockState to its block item for matching. As a result it does not distinguish BlockState properties such as facing, waterlogging or growth stage. Blocks without a corresponding item cannot be set directly.

### Filter modes

| Mode | Filter set | No filter |
|---|---|---|
| Break only filtered blocks | Breaks only matching blocks | Breaks everything |
| Break everything but filtered blocks | Breaks non-matching blocks | Breaks everything |

An unset filter is treated as "no narrowing", so in both modes the drill behaves like a normal Mechanical Drill.

Blocks without a corresponding item cannot be put in a filter, so they cannot be excluded. That is why `Break everything but filtered blocks` also breaks such blocks, while `Break only filtered blocks` does not break them.

Create's standard check for unbreakable blocks applies in both modes. The same mode applies to stationary drills, moving contraptions and the terrain collision pre-check for trains. Set the mode before assembling.

Blocks that are not targeted are left unbroken. However, this does not guarantee that a train or contraption can physically pass through them. A solid block in the way that is not targeted may cause a collision or a stop as usual.

## Creative tab

The mod adds its own `Create: Selective Machinery` creative tab. It adds these two items:

- Individual Contraption Controls
- Filtered Drill

## Recipes

- Individual Contraption Controls: made from Create's Contraption Controls.
- Filtered Drill: made from a Mechanical Drill, a Brass Sheet and an Electron Tube.

See the JSON files in `src/main/resources/data/create_selective_machinery/recipe/` for the exact layouts.

## Supported versions

```text
Minecraft: 1.21.1
NeoForge: 21.1.219 or later in the 21.1 line
Create: 6.0.10 build 280 or later, below 6.1.0
Java: 21
Mod: 1.3.0
```

## Installation

1. Set up Minecraft 1.21.1 with NeoForge 21.1.219 or later in the 21.1 line.
2. Put Create 6.0.10 in the `mods` folder. Flywheel and Ponder are bundled inside the Create JAR, so they do not need to be installed separately.
3. Put this mod's JAR in the same `mods` folder.

If Create is missing, the mod is treated as having an unmet dependency and is not loaded. For multiplayer, install it on both the server and the clients.

## Building

Requires JDK 21. The Gradle Wrapper is included, so after cloning run:

Linux / macOS:

```bash
./gradlew build
```

Windows:

```powershell
.\gradlew.bat build
```

The output JAR is:

```text
build/libs/create_selective_machinery-1.3.0+mc1.21.1.jar
```

To run only the static consistency checks, use:

```bash
python3 scripts/validate_source.py
```

GitHub Actions runs the static checks and then the actual Gradle build.

## Implementation notes

Individual Contraption Controls store the selected actors' positions relative to the panel's facing. As a result, the registrations survive moving the panel and its actors together and rotating them horizontally.

Per-actor stopping at runtime is built into `AbstractContraptionEntity#tickActors`, where Create's per-type stop state and this mod's per-position stop state are combined with OR. The Filtered Drill's moving checks also apply to the terrain collision pre-check in `ContraptionCollider#isCollidingWithWorld`. The selection feature built into the Create Wrench runs at the start of `WrenchItem#useOn` and takes over from Create only when this mod handles the click.

## License

The code in this repository is licensed under the Apache License 2.0. See `LICENSE` for details. See `NOTICE` for attribution of code and designs derived from Create. Create's asset files are not redistributed in this repository; the mod refers to them by resource ID from an installed copy of Create.
