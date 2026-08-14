# In-game test plan

## Required environment

- Minecraft 1.21.1
- NeoForge 21.1.219 or newer in the 21.1 line
- Create 6.0.10 build 280
- Create: Selective Machinery 1.1.0
- Java 21

## Individual control panel static tests

1. Place an Individual Contraption Controls block.
2. Bind the Actor Selector to it.
3. Select two Mechanical Rollers and verify that the selection count becomes 2.
4. Select a third Roller and select it again, verifying the add and remove messages.
5. Try selecting a different Actor type and verify that it is rejected.
6. Shift-use the selector on the panel and verify that all selections are cleared.
7. Toggle the panel by hand.
8. Apply and remove a redstone signal, verifying that signal present means disabled.

## Individual control panel moving tests

1. Assemble a train carriage containing three Mechanical Rollers and one panel.
2. Register only Roller A and Roller C before assembly.
3. Move the train over terrain and toggle the moving panel.
4. Verify that A and C stop while B remains active.
5. Toggle the panel again and verify that A and C resume.
6. Save and reload the world, then repeat the test.
7. Disassemble and reassemble the carriage, then repeat the test.

## Control composition tests

1. Configure two custom panels to select the same Roller.
2. Verify that the Roller remains disabled while either panel is disabled.
3. Add standard Create Contraption Controls filtered to Mechanical Rollers.
4. Verify that a standard type-wide disable overrides enabled custom panels.
5. Re-enable the standard panel while one custom panel remains disabled, and verify that the selected Roller stays disabled.

## Rotation and boundary tests

1. Disassemble the carriage, rotate the whole structure horizontally by 90 degrees, and reassemble it.
2. Verify that the originally selected Rollers remain selected.
3. Verify rejection beyond 128 blocks.
4. Verify the 64-target limit.
5. Verify that a panel cannot control an Actor in another carriage contraption.

## Selective Drill stationary tests

1. Place a Selective Drill facing a line of stone, dirt, gravel, obsidian, and bedrock.
2. Connect rotational power and verify that an empty filter breaks nothing.
3. Apply a stone block item to a lateral filter slot.
4. Verify that stone breaks and dirt does not break.
5. Replace the filter with dirt and verify that the previous crack animation is cleared and only dirt breaks.
6. Clear the filter with an empty hand and verify that all breaking stops.
7. Set a whitelist List Filter containing stone and dirt and verify that both break.
8. Set a blacklist List Filter containing stone and verify that breakable non-stone blocks break while stone does not.
9. Set an Attribute Filter and verify its item-attribute semantics against representative block items.
10. Verify that bedrock and Create non-breakable-tagged blocks remain unbreakable even when a filter matches.
11. Verify that drops and the inherited cobblestone-generator optimization behave like the standard Mechanical Drill.
12. Verify that changing shaft speed changes breaking speed and that the stress tooltip reports 4 SU/RPM.

## Selective Drill moving contraption tests

1. Set a Selective Drill to stone before assembly.
2. Assemble it on a piston contraption, bearing contraption, minecart contraption, and train carriage where practical.
3. Move it into stone and verify that stone breaks and drops are collected or dropped according to Create configuration.
4. Move it into dirt and verify that dirt is not broken.
5. On piston and gantry contraptions，drive the drill into an unmatched solid block and verify that terrain collision blocks or stops the contraption instead of treating the block as breakable.
6. Verify that an empty-filter drill assembled onto a contraption breaks nothing and is blocked by an ordinary solid block.
7. Save and reload the world while the contraption exists，then repeat the matching and non-matching tests.
8. Disassemble and verify that the configured filter is restored on the placed Selective Drill.
9. Verify whitelist and blacklist List Filters after assembly.
10. Put a matching falling block below a non-matching falling block，complete the lower block's break cycle，and verify that the non-matching top block remains intact while the contraption remains stalled or blocked for retry.
11. Put only matching falling blocks in the stack and verify that Create's normal top-to-bottom retry behaviour still completes without phasing.

## Selective Drill control and rendering tests

1. Add Selective Drill to standard Contraption Controls and verify type-wide disable and re-enable.
2. Select two of three Selective Drills with Individual Contraption Controls and verify position-specific control.
3. Verify OR composition when both control systems target the same Selective Drill.
4. Verify the stationary drill head rotates with Flywheel enabled and disabled.
5. Verify the configured filter item is rendered on the drill casing.
6. Verify the moving drill head is rendered on trains and other moving contraptions.
7. Verify all six facing directions and waterlogging states render with the correct orientation.

## Client/server and persistence tests

1. Repeat filter changes on a dedicated server with two clients observing.
2. Verify filter changes synchronize without relogging.
3. Verify breaking particles, progress, sounds, and drops are not duplicated client-side.
4. Restart the dedicated server and verify all filters and panel selections persist.
5. Verify removing a drill containing a Create filter item returns that filter according to Create's normal FilteringBehaviour rules.
