# Generator characterization test plan

## Goal

Capture the observable behavior of the historical generators before moving
their implementation. These tests are a compatibility contract, not a demand
that every implementation detail remain unchanged.

## Completed pure-selection characterization

The first extracted planning slice is the natural dungeon spawn selector from
`otd.populator.DungeonPopulator`:

- generator selection by configured weights;
- per-generator distance multiplier when configured distance is below 25;
- world-seed/world-name/chunk-coordinate spacing seed;
- deterministic chunk spacing decision.

The implementation lives in `otd-generator` as
`DungeonSpawnPlanner`. Its test compares against the original
`otd.util.RandomCollection` and legacy spacing formula across 500 selection
seeds and multiple positive/negative chunk coordinates.

The planner intentionally does not check biomes or access Bukkit worlds. Those
remain platform-side operations and have not yet been migrated.

## Required fixtures for each legacy generator family

For each family, record:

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
3. Compare fixed-seed outputs byte-for-byte where the algorithm is intended
   to remain identical.
4. Where a platform/API update necessarily changes output, assert structural
   invariants and document the intentional difference.
5. Keep world mutation tests separate from pure generator tests.

## Concurrency and safety tests

- A generator planning method must not access Bukkit/Paper World, Chunk, Block
  or Entity objects.
- The platform adapter must apply a plan only through the owning server
  scheduler and bounded per-tick queue.
- Cancelling or disabling the plugin must prevent queued plan-application tasks
  from mutating the world afterwards.
- Repeated requests for the same world/chunk/seed must follow the configured
  duplicate-generation policy.
- Exceptions during a piece application must leave a diagnosable, recoverable
  generation status.

## Exit criteria

Do not migrate a generator family until its fixture, fixed-seed baseline,
invariants and platform mutation boundary are documented. Do not remove the
legacy family until all existing configurations have either migrated or have
a documented unsupported/deprecated path.


## Battle Tower theme selection

The Battle Tower theme selector is now pure code in
`otd-generator/battletower`. It accepts only a seeded `Random` and a set of
platform-neutral biome tags. The legacy Paper wrapper performs the Bukkit biome
lookup and translates the resulting tags.

`BattleTowerTypeSelectorTest` compares every possible subset of the ten
biome tags against a reference transcription of the previous integer
`HashSet` selection logic over fixed random seeds. It also checks the follow-up
underground boolean draw, the rare Netherrack branch's lazy biome lookup, and
the explicit legacy theme ordinal mapping. The tower builder, terrain sampling,
loot placement, spawner placement and block mutations remain unchanged.


## Natural generator catalog and spawn settings

`NaturalDungeonGeneratorCatalogTest` verifies the legacy generator ordering,
the explicit spacing multipliers (Roguelike = 3, all other current populators =
1), optional custom-schematic inclusion, and preservation of disabled and
non-positive-weight configuration. Unknown and duplicate generator IDs are
rejected before a spawn plan is created. The legacy Paper wrapper remains
responsible for translating `SimpleWorldConfig` and WorldEdit availability
into plain preferences; the module owns ordering and spacing metadata.


## Roguelike theme selection

The legacy `RoguelikePopulator.generateDungeonWithRandomTheme()` used a
fixed-order `ArrayList` filtered by the 11 world-config theme flags, then
selected one entry with a single `Random.nextInt(size)` call. The pure
`RoguelikeThemeSelector` now owns the enum order, filtering and bounded random
choice. The legacy adapter only translates config booleans to enum values and
maps the selected enum back to the existing Greymerk `SettingsContainer`
object.

The exhaustive test compares every one of the 2,048 theme-flag combinations
over fixed seeds against the original list-building logic, including the empty
set's zero-bound exception and random-stream preservation. The underlying
Greymerk generator and its world-editing pipeline remain unchanged.


## Battle Tower spawner mob selection

`BattleTowerMobSelector` now owns the legacy `nextInt(10)` roll and returns
platform-neutral mob categories. The Paper/legacy Battle Tower builder maps
those values to Bukkit `EntityType` and performs the same spawner updates.
Tests exercise every roll result and compare the next random value for 1,000
fixed seeds to ensure the random stream is unchanged. The distribution remains
3/10 skeleton, 4/10 zombie, 2/10 spider and 1/10 cave spider.
