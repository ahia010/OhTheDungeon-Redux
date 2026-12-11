# Phase 2 status — legacy inventory and characterization

## Audit baseline

- Source baseline: `3298924e05d275d83374ad86a7a14ef1ee4255d8`
- Java source files: 1,166
- `forge_sandbox` sources: 747
- OTD-owned package sources: 419
- Resources: 64
- GUI classes: 37
- `otd.nms` compatibility-helper classes: 11

See [Legacy source inventory](audit/LEGACY_INVENTORY.md),
[Populator migration map](audit/POPULATOR_AUDIT.md),
[WorldConfig migration history](audit/WORLDCONFIG_VERSION_HISTORY.md) and
[Generator characterization plan](testing/GENERATION_CHARACTERIZATION.md).

## Completed

- Established the Gradle multi-project architecture and Paper/Purpur 26.3 platform boundary.
- Added platform-neutral generation plan contracts and generator registration.
- Added deterministic seeded random and a replacement weighted selector.
- Compiled the legacy `RandomCollection` as a test-only fixture and verified
  10,000 fixed-seed selections match the new selector for normal positive
  weights; verified legacy non-positive weight behavior and empty selection.
- Extracted the weighted generator choice and chunk-spacing calculation from
  `DungeonPopulator` into the pure `DungeonSpawnPlanner`. Its tests compare
  against the legacy algorithm across 500 seeds and multiple chunk coordinates.
- Added a versioned, forward-only configuration migration registry and tests.
- Added a bounded task queue with queue capacity, per-drain execution budget,
  cancellation, shutdown cleanup and exception isolation. Paper schedules one
  queue drain per tick.
- Fixed Aether/Lich biome exclusions reading Ant-Man settings and restored
  chunk-seeded Random propagation in Ant-Man and Castle wrappers.
- Inventoried legacy source families, GUI, NBT helpers and WorldConfig version
  steps.

## CI status

- JDK 25 / Gradle 9.9.4 architecture build and tests passed on
  `a93b67331dc861adf59448f7b8e566d501e0b83c`.
- The legacy Maven build passed on the same commit.
- The tick-budget queue and spawn-planner commits require a fresh CI run before
  being marked validated.

## Known migration risks

- `otd.Main` owns too many startup concerns and exposes static plugin state.
- `WorldConfig` uses static mutable config/storage state and saves live data
  through an asynchronous task.
- `AsyncRoguelikeDungeon` performs filesystem initialization from a static
  initializer that depends on `Main.instance`.
- `DungeonPopulator` mixes configuration selection, seeded spawn placement,
  biome checks and Bukkit world/chunk interactions. The pure selection and
  spacing calculation has now been extracted; config access, biome validation
  and actual generator invocation still remain in the legacy populator.
- The populator audit records the Aether/Lich biome-exclusion and Ant-Man/Castle
  random-seed defects that were corrected on this branch. Bukkit-level tests for
  those wrapper methods remain to be added.
- The legacy `WorldConfig` default version is 14 while the visible updater
  has steps only through 13; the 11→12 transition is inside the world map loop.

## Next migration targets

1. Add characterization fixtures for legacy world config versions 0–13.
2. Move config lookup and biome validation behind Paper platform adapters.
3. Extract each generator's pure room/layout planning from its world mutation.
4. Introduce a snapshot-based config repository before porting YAML persistence.
5. Move plugin lifecycle and static global access into explicit services.
6. Migrate GUI screens without changing existing workflows.
