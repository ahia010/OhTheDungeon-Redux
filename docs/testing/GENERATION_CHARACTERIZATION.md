# Generator characterization test plan

## Goal

Capture the observable behavior of the historical generators before moving
their implementation. These tests are a compatibility contract, not a demand
that every implementation detail remain unchanged.

## Required fixtures

For each legacy generator family, record:

- generator identifier and configuration fixture;
- Minecraft/world settings used by the generator;
- fixed seed and any additional random source state;
- selected dungeon type and theme;
- origin coordinates and relevant biome/height inputs;
- expected room/segment count and connectivity invariants;
- expected bounding box and block-placement request summary;
- expected mob, spawner and loot request summary.

The initial matrix must include at least one representative configuration for
each enabled generator family discovered in `DungeonPopulator`: Roguelike,
Doomlike, Battle Tower, Smoofy, Draylar Battle Tower, Ant-Man, Aether, Lich
Tower, custom schematic dungeon and Castle.

## Comparison strategy

1. Extract pure layout decisions into immutable plans before asserting world
   output.
2. Serialize plans in a stable, sorted representation that excludes runtime
   object identity and timestamps.
3. Compare fixed-seed outputs byte-for-byte where the algorithm is intended to
   remain identical.
4. Where a platform/API update necessarily changes output, assert structural
   invariants and document the intentional difference.
5. Keep world mutation tests separate from pure generator tests.

## Concurrency and safety tests

- A generator planning method must not access Bukkit/Paper World, Chunk, Block
  or Entity objects.
- The platform adapter must apply a plan only through the owning server
  scheduler.
- Cancelling or disabling the plugin must prevent queued plan-application tasks
  from mutating the world afterwards.
- Repeated requests for the same world/chunk/seed must follow the configured
  duplicate-generation policy.
- Exceptions during a piece application must leave a diagnosable, recoverable
  generation status.

## Exit criteria

Do not migrate a generator family until its fixture, fixed-seed baseline,
invariants and platform mutation boundary are documented. Do not remove the
legacy family until all existing configurations have either migrated or have a
documented unsupported/deprecated path.
