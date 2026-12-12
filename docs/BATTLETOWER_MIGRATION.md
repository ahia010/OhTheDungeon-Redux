# BattleTower vertical migration

## Current status

**In progress — legacy runtime remains authoritative.**

The existing BattleTower work has extracted substantial platform-neutral policy
and geometry, but it is not yet a standalone generator in the new runtime.
The legacy `BattleTowerPopulator` still samples the world and invokes the
legacy execution adapter chain. `GeneratorModule` currently publishes an empty
registry; it does not register or execute BattleTower.

This document tracks the first complete vertical migration slice. Do not mark
BattleTower migrated merely because its planning classes compile.

## Completed planning boundary

- Theme identifiers, catalog and biome-based selection.
- Spawn decision ordering and legacy random-call behavior.
- Height bounds and floor-state policy.
- Ordered shell block operations and fixed decoration coordinates.
- Per-floor immutable plans.
- A new `BattleTowerDungeonPlan` that assembles theme, height and all ordered
  floor geometry into one immutable generation plan.
- The legacy Bukkit builder now consumes this aggregate plan, so its floor
  execution is driven by the same explicit plan that the new runtime will use.

The current plan deliberately does not claim to contain all runtime decisions.
World-dependent hole checks, configured loot, chest material choices, mob
selection, spawner decryption, Bukkit events and block mutation remain in the
legacy execution adapters.

## Remaining work, in dependency order

1. **Characterize the full legacy boundary**
   - Capture all BattleTower configuration fields and defaults.
   - Characterize the random stream from spawn decision through mob, chest and
     loot generation with fixed seeds.
   - Record exact event timing, affected chunks, chest events and spawner
     decryption behavior.
2. **Move execution behind the Paper platform module**
   - Replace direct references to `otd.Main`, static `WorldConfig`, legacy
     `TreasureList` and legacy event types with injected Paper/config/event
     services.
   - Keep every Bukkit world read/write on the server thread.
   - Preserve deferred chest placement and one-tick event/decryption scheduling.
3. **Connect the new generation runtime**
   - Register a stable `otd:battle_tower` generator.
   - Add a generation request that carries sampled surface height, world bottom,
     biome tags, world identity and the original seeded random stream.
   - Execute the generated plan through the Paper adapter, not through
     `BattleTowerPopulator`.
4. **Migrate configuration and rewards**
   - Read BattleTower settings from the new configuration service.
   - Preserve custom loot, built-in-loot switch, shulker option and configured
     biome exclusions.
5. **Acceptance**
   - Pure planner differential tests against the legacy baseline.
   - Paper integration tests for blocks, entities, containers, loot and events.
   - Manual Paper and Purpur server generation test.
   - Confirm optional integrations are not required for BattleTower startup.

## Completion gate

BattleTower is complete only when the new Gradle plugin registers and invokes
it without the legacy Populator/WorldConfig/treasure/event path, its generated
world output and behavior pass the characterization suite, and Paper/Purpur
runtime acceptance succeeds. Until then, the old Maven runtime remains the
rollback and behavior baseline.
