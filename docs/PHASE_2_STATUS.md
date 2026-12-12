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
- Extracted enabled-generator filtering and immutable spawn-option construction
  into `DungeonSpawnOptionsFactory`; tests preserve the distinction between an
  enabled generator and a positive weighted-selection value. The legacy
  populator now builds this configuration once per chunk and retains Bukkit
  biome checks and generator invocation at the platform boundary.
- Added a versioned, forward-only configuration migration registry and tests.
- Added a platform-neutral ConfigRepository boundary and ConfigService. The service
  persists an upgraded immutable snapshot only after every migration succeeds;
  tests verify missing-step failure leaves the original snapshot untouched.
- Added a thread-safe in-memory repository for service tests and documented the
  legacy YAML/SQLite/JSON precedence and safe migration requirements in
  docs/CONFIGURATION_ARCHITECTURE.md.
- Added two Paper YAML persistence boundaries. `PaperYamlConfigRepository`
  handles individual global/world snapshots with schema metadata, legacy
  filename fallback, logical world-name markers and temporary-file validation.
  `PaperWorldConfigRepository` assembles legacy `global.yml` plus all world
  files into the composite `otd:world-config` snapshot required by the
  version migrator. New saves use immutable per-save generations under
  `worlds/.otd-versions/` and switch the active generation by atomically
  replacing `global.yml` last. The previous global file is backed up under
  `old/`; old legacy world files and generations are retained, while the
  active manifest prevents removed worlds from reappearing. Tests cover legacy
  loading, version inheritance/defaults, logical names including dotted names,
  round-trips, stale-file exclusion and missing-manifest targets. Neither
  repository is connected to legacy startup yet.
- Added an optional integration SPI with plugin lookup, provider registration,
  availability checks, late registration, immediate unregister/disable,
  retry after another plugin becomes enabled, failure isolation and
  reverse-order shutdown. The Paper bootstrap exposes the registrar through
  Bukkit ServicesManager.
- Added a Gradle architecture guard to `buildAll` that rejects Bukkit, NMS
  and selected third-party API imports from platform-neutral modules.
- Added a bounded task queue with queue capacity, per-drain execution budget,
  cancellation, shutdown cleanup and exception isolation. Paper schedules one
  queue drain per tick.
- Changed legacy YAML persistence to capture immutable serialized snapshots on
  the server thread, write strings asynchronously with atomic file replacement,
  skip stale queued revisions and synchronously flush the latest state at shutdown.
- Fixed the 11→12 WorldConfig migration so an empty world map still advances,
  and added an explicit no-field-change 13→14 schema marker.
- Fixed Aether/Lich biome exclusions reading Ant-Man settings and restored
  chunk-seeded Random propagation in Ant-Man and Castle wrappers.
- Removed static filesystem initialization from both Roguelike settings
  classes. The Greymerk resolver now loads once through the existing
  `onEnable` initialization point; deprecated no-argument entry points remain
  as explicit compatibility wrappers.
- Moved the legacy `Main` environment and filesystem initialization out of the
  JavaPlugin constructor into the beginning of `onEnable`, and clear its static
  plugin references after shutdown cleanup.
- Inventoried legacy source families, GUI, NBT helpers and WorldConfig version
  steps.

## CI status

- The repository now commits the official Gradle 9.9.4 Wrapper, including
  `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar`. The
  global `*.jar` ignore rule explicitly un-ignores the Wrapper binary.
- CI runs `./gradlew --no-daemon clean buildAll` through the committed
  Wrapper; it no longer relies on a separately installed global Gradle.
- Added `verifyProjectGraph` to check that all declared modules and build
  scripts exist and required project dependencies are present.
- Added `verifyPluginAssembly` to inspect the assembled plugin JAR and verify
  that `plugin.yml`, the plugin entry point, and representative API/Core/
  Config/Generator/Paper classes are bundled.
- JDK 25 / Gradle 9.9.4 Wrapper build and all module tests passed on
  `cde40913c01559be452562737ef3390085f2ac5d` (workflow run
  `48909166275`).
- The legacy Maven `verify` build passed on the same commit (workflow run
  `48909166165`), including 30 differential cases: 15 source versions
  comparing the pure migration with the old updater, plus 15 source versions
  comparing the production `WorldConfig.update()` entry with the old baseline.
- No live Paper/Purpur server acceptance test has been run yet; runtime
  generation, GUI parity and optional adapter behavior still require it.

## Known migration risks

- `otd.Main` owns too many startup concerns and exposes static plugin state.
- `WorldConfig` still exposes static mutable config/storage state. Its async
  persistence now operates on immutable YAML text snapshots; broader service
  ownership and config migration are still outstanding.
- `AsyncRoguelikeDungeon` still mixes generation planning, scheduler use and
  world mutation; its class-load filesystem side effects have been removed on
  this branch, but the full pipeline still needs to be separated.
- `DungeonPopulator` mixes configuration selection, seeded spawn placement,
  biome checks and Bukkit world/chunk interactions. The pure selection and
  spacing calculation has now been extracted; config access, biome validation
  and actual generator invocation still remain in the legacy populator.
- The populator audit records the Aether/Lich biome-exclusion and Ant-Man/Castle
  random-seed defects that were corrected on this branch. Bukkit-level tests for
  those wrapper methods remain to be added.
- The legacy `WorldConfig` still mutates its static model in place and has not
  yet been migrated to the new versioned migration registry. The 11→12 empty-map
  issue and missing 13→14 marker have been corrected in the legacy updater.
- The new migration transcription expects a composite `otd:world-config`
  snapshot; `PaperWorldConfigRepository` now assembles this shape and stores
  new generations behind a global manifest. It is still not wired into
  production startup, and SQLite/JSON fallback migration is not yet connected.
- The migration suite now runs the actual legacy updater beside the pure-data
  migrator on equivalent serialized WorldConfig fixtures for source versions
  0–14. A second 0–14 suite compares the production update entry point against
  the preserved legacy baseline (30 differential cases total). Golden YAML
  fixtures captured from real persisted files and SQLite/JSON fallback cases
  remain additional acceptance work.

## Next migration targets

1. Add golden YAML fixtures from persisted version 0–14 files and extend the
   differential suite to cover serialized legacy storage cases, including the
   empty-world version-11 case.
2. Bridge SQLite and JSON fallback sources through the composite repository
   migration flow while preserving the loader's precedence and backup rules.
3. Add failure-injection/restart-recovery tests and bounded old-generation
   retention before wiring the new repository into legacy startup.
4. Move config lookup and biome validation behind Paper platform adapters.
5. Extract each generator's pure room/layout planning from its world mutation.
6. Move plugin lifecycle and static global access into explicit services.
7. Implement concrete optional adapters and migrate GUI screens without
   changing existing workflows.


## Gradle module foundation and runtime lifecycle — 2026-12-12

- Completed the Gradle module skeleton before moving further feature code:
  all required modules and six optional integration subprojects have build
  files, source roots, package scaffolds, module READMEs and module metadata.
- The dependency graph is now exact and one-way: platform-neutral domain
  modules depend on `otd-api`; `otd-platform-paper` contains server adapters;
  `otd-plugin` is the composition root; optional adapters compile against
  `otd-api` without bundling it.
- `verifyProjectGraph` checks module inclusion, exact project dependencies,
  Java-library setup, Java source roots, per-module READMEs and metadata.
  `verifyPluginAssembly` verifies the distributable descriptor, required
  classes and module metadata entries.
- The Gradle import guide now explicitly requires linking the repository root
  as one multi-project build. Child modules such as `otd-ui` must not be
  linked as standalone Gradle projects.
- Added the API lifecycle contracts `OtdModule` and `ModuleContext`, plus
  `ModuleManager` in `otd-core`. It validates namespaced module IDs,
  missing dependencies and cycles; initializes in dependency order; publishes
  unique module-owned services; shuts down in reverse order; and rolls back
  partially initialized modules after failure.
- `DungeonRuntime` owns only the generic module manager; it no longer holds
  a generator-specific registry. The API `DungeonGeneratorRegistry` contract
  is in `otd-api`; `otd-generator` owns
  `DefaultDungeonGeneratorRegistry`, which `GeneratorModule` publishes and
  clears through its lifecycle.
- `IntegrationManager` now implements `OtdModule` and publishes the
  `IntegrationRegistrar` service from its initialization callback. The plugin
  composition root registers both `GeneratorModule` and `IntegrationManager`
  before starting the module manager, then exposes the registrar through
  Bukkit's ServicesManager for independent adapter plugins.
- The old Maven build-helper transition now adds `otd-api/src/main/java`
  alongside the modular generator and config source roots, so the legacy
  artifact can continue compiling those transitional sources without adding
  a backwards dependency from generator to core.
- Added focused tests for module ordering, missing dependencies, cycles,
  failed-start rollback, service cleanup, duplicate service publication,
  shutdown-failure isolation, generator registry lifecycle and integration
  service publication.
- CI passed on `7cf59f09542339212c523c77583592f38b1d165a`:
  Gradle architecture build `48917227118` and legacy Maven build
  `48917227202`. No live Paper/Purpur server acceptance test has been run.


## Configuration module composition — 2026-12-12

- Added `ConfigModule` to `otd-config`. The composition root injects the
  `ConfigRepository` and `ConfigMigrationRegistry`; the module publishes the
  API `ConfigurationService` contract through `ModuleContext`. The immutable
  `ConfigSnapshot` value type now lives in `otd-api`.
- The new Paper/Purpur bootstrap injects `PaperWorldConfigRepository` and
  `LegacyWorldConfigMigrations.registry()`. Constructing the adapter does not
  read or rewrite files; the service is available for future modules without
  changing the old startup loader or configuration precedence.
- The runtime currently registers three real modules: `otd:config`,
  `otd:generator` and `otd:integrations`. Dungeon, Loot and UI remain
  structural modules until their actual domain services are migrated.
- Added a ConfigModule service-publication test. The plugin assembly guard now
  verifies `ConfigModule.class` and the config module metadata in the final JAR.
- The legacy Maven build-helper source roots now include `otd-api`,
  `otd-generator` and `otd-config`, keeping the old artifact buildable while
  the Gradle modules evolve independently.
- CI passed on `dd8412765170450c591dc3c9c7822cc4711dd75c`:
  Gradle architecture build `48917871275` and Maven build
  `48917871229`. No live Paper/Purpur acceptance test has been run.


## Public service contracts and immutable config data — 2026-12-12

- Moved `ConfigSnapshot` from `otd-config` to `otd-api` as a public immutable
  value type. Config migration, repository and Paper/YAML adapter
  implementations now consume this API type.
- Added the `ConfigurationService` API contract. `ConfigService` remains the
  implementation in `otd-config`, and `ConfigModule` publishes it under the
  API interface rather than exposing its implementation class to consumers.
- Added the `DungeonGeneratorRegistry` API contract. The concrete registry is
  now `DefaultDungeonGeneratorRegistry` in `otd-generator`; the generator
  module publishes the API interface and clears its implementation on shutdown.
- Updated the legacy WorldConfig model and snapshot mapper to use the new API
  package. No duplicate compatibility `ConfigSnapshot` class is retained.
- Updated Gradle plugin assembly validation to require the API snapshot,
  configuration service, registry contract and concrete registry implementation
  in the distributable JAR.
- Validation passed on `018bfab60e68ceb77b30a9d788adbb3328229168`:
  Gradle architecture build `48919405432` and Maven build
  `48919405436`. No live Paper/Purpur acceptance test has been run.


## Battle Tower theme selection extraction — 2026-12-12

- Added platform-neutral `BattleTowerBiomeTag`, `BattleTowerType` and
  `BattleTowerTypeSelector` to `otd-generator`.
- The selector owns the biome-tag-to-theme mapping, rare Netherrack roll,
  default Cobblestone fallback, candidate ordering and underground boolean
  decision. The legacy `BattleTowerPopulator` now translates Bukkit biome
  dictionary tags into plain values and delegates those decisions to the
  generator module.
- Biome lookup remains lazy: the historical rare-theme branch does not read
  the biome dictionary, and the adapter now uses a supplier to preserve that
  behavior. The same `Random` instance is passed through theme selection and
  the underground decision, preserving the subsequent random stream.
- Characterization tests compare every one of the 1,024 possible combinations
  of the ten biome tags against the previous integer-`HashSet` implementation
  over fixed seeds, and separately verify the following underground random
  draw, rare-branch lazy lookup and explicit legacy theme indexes.
- The existing `BattleTower.generate` implementation, `TowerTypes` material
  definitions, terrain sampling, block edits, spawner placement, chest/loot
  generation and Bukkit event scheduling remain unchanged.
- Validation passed on `fd1bcab7100905384be87a4763cf9a7be7310622`:
  Gradle architecture build `48920384279` and legacy Maven build
  `48920384259`. No live Paper/Purpur placement acceptance test has been run.


## Natural dungeon spawn catalog extraction — 2026-12-12

- Added `NaturalDungeonSpawnPreference` and
  `NaturalDungeonGeneratorCatalog` to `otd-generator`. The catalog owns the
  stable natural generator identifiers, the exact legacy weighted-selection
  order and the per-generator spacing multipliers.
- The original `DungeonPopulator.createSettings` mapping still reads the
  legacy `SimpleWorldConfig` flags and weights, creates each Bukkit-backed
  `IPopulator`, and decides whether the optional WorldEdit custom schematic
  provider is available. It now projects these values into plain preferences
  and delegates catalog ordering and multiplier assignment to the generator
  module.
- Historical ordering remains Roguelike, Doomlike, Battle Tower, Smoofy,
  Draylar Battle Tower, Ant-Man, Aether, Lich Tower, Castle, then optional
  Custom. The old `getDungeonConstant()` behavior is preserved as explicit
  catalog data: Roguelike uses multiplier 3; all other current generators use
  multiplier 1.
- Preferences retain disabled entries and zero/negative weights exactly as
  before; the existing options factory continues to filter disabled entries,
  and the weighted selector continues to ignore non-positive weights.
- Added tests for canonical ordering regardless of preference input order,
  spacing multipliers, optional custom generator presence, preservation of
  disabled/non-positive values, and rejection of unknown/duplicate IDs.
- Validation passed after the adapter import correction on
  `7e068541f01219391b066712e69e6cbf260bdfdd`: Gradle architecture build
  `48997117454` and legacy Maven build `48997117422`.
  No live Paper/Purpur natural-spawn acceptance test has been run.


## Roguelike theme selector extraction — 2026-12-12

- Added `RoguelikeTheme` and `RoguelikeThemeSelector` under
  `otd-generator/roguelike`. The generator module now owns the stable 11-theme
  enum order, filtering of enabled themes and seeded selection.
- `RoguelikePopulator.generateDungeonWithRandomTheme()` still reads the
  existing `SimpleWorldConfig` theme flags and maps the selected enum back to
  the original Greymerk `SettingsContainer` instances. The Greymerk dungeon
  algorithm, `AsyncWorldEditor`, chunk calculations and world edits remain
  unchanged.
- The selector uses the caller's random stream for exactly one bounded draw.
  With no world-specific config, the adapter enables all themes as before. If
  all configured themes are disabled, the same zero-bound
  `IllegalArgumentException` is retained.
- Added exhaustive characterization over all 2,048 combinations of the 11
  theme flags and fixed seeds, comparing both the selected theme and the next
  random value against the original list-building implementation.
- CI passed on `665505787142fd3392ac31b1559282d8f411a38d`:
  Gradle architecture build `48997671289` and Maven build
  `48997664953`. No live Paper/Purpur Roguelike generation test has been run.


## Battle Tower spawner mob selection — 2026-12-12

- Added `BattleTowerMob` and `BattleTowerMobSelector` to
  `otd-generator/battletower`. The selector owns the historical one-in-ten
  roll and returns a platform-neutral mob category.
- The existing `BattleTower.generate` implementation now maps the selected
  category to Bukkit `EntityType` and continues to write the spawner exactly
  as before. No tower geometry, spawner coordinates, scheduling, loot or
  block placement logic was changed.
- Preserved the original distribution: Skeleton 3/10, Zombie 4/10, Spider
  2/10, Cave Spider 1/10. Tests cover all ten outcomes and verify the next
  random value matches the legacy implementation across 1,000 seeds.
- Validation passed on `24664138a81e78e90b4a51be78da481de3246370`:
  Gradle architecture build `48998052686` and Maven build
  `48998052680`. No live Paper/Purpur acceptance test has been run.


## Custom schematic candidate selection extraction — 2026-12-13

- Added immutable platform-neutral `CustomDungeonCandidate` data and
  `CustomDungeonSelector` under `otd-generator/custom`.
- The selector owns exact biome-exclusion filtering and cumulative weighted
  selection. It accepts candidate IDs, integer weights, and biome identifiers;
  it has no Bukkit, WorldEdit, file, or legacy config dependency.
- `SchematicLoader` remains the compatibility adapter: it resolves the
  configured UUID set and `CustomDungeon` objects, preserves the source set's
  iteration order, retains the historical missing-ID log behavior for the
  biome-aware overload, and maps the selected UUID back to the original
  configuration object. Clipboard loading, schematic transforms, block writes,
  asynchronous scheduling, loot/spawner handling and generation events are
  unchanged.
- The no-biome overload continues to bypass exclusion filtering. The biome-aware
  overload continues to use exact `Set.contains(biome)` matching. Non-positive
  weights remain in the candidate data but are ignored by weighted selection.
- Characterization tests compare 10,000 fixed-seed draws against the legacy
  `RandomCollection`, cover exact biome filtering, empty/all-excluded pools,
  non-positive weights, random-stream preservation and immutable exclusion data.
- This is a selection-layer migration only; it does not claim that custom
  schematic I/O or WorldEdit integration has moved out of the legacy adapter.

- Final JDK 25 / Gradle 9.9.4 verification passed on
  `f47c1c2806fc6ee996737f3cbefaac56ca1d6e06`: push run `48999899726`
  and PR run `48999903369`. The legacy Maven build also passed on that
  commit: push run `48999899727` and PR run `48999903438`.
- No live Paper/Purpur generation test has been run for this migration.



### Natural dungeon sample location and biome policy

- Added platform-neutral `NaturalDungeonSpawnLocation` to own the historical chunk sample coordinate calculation (`chunk * 16 + 7`) and `NaturalDungeonBiomePolicy` to own exact biome exclusion matching.
- The legacy `DungeonPopulator` remains responsible for querying Bukkit's biome at the calculated location, but delegates coordinate planning and exclusion evaluation to `otd-generator`.
- Preserved exact identifier matching, negative chunk coordinate behavior and legacy 32-bit integer arithmetic.
- Added tests for positive/negative chunk coordinates, integer overflow compatibility, exact/case-sensitive biome matching and empty exclusion sets.


### Battle Tower floor-hole candidate selection

- Extracted the legacy random floor-hole offset roll and geometry rejection rule into the platform-neutral `BattleTowerHoleSelector`.
- The Paper/Bukkit generator still checks live block materials and performs block removal; only random candidate planning moved to `otd-generator`.
- The selector preserves the exact draw order and bounds (`nextInt(12)`, then `nextInt(10)`), including consuming both draws for rejected candidates.
- Added exhaustive coverage of all 120 possible roll pairs and 2,000 seeded random-stream characterization cases.

### Battle Tower vertical floor planning

- Added immutable platform-neutral `BattleTowerHeightPlan` to own the legacy
  surface/underground starting height, maximum height, seven-block floor step,
  loop bound and top-floor threshold.
- `BattleTower.generate` now consumes this plan while all Bukkit world reads,
  block placement, spawners, chests and loot remain in the legacy adapter.
- Preserved the original `int` arithmetic and overflow behavior, including
  the underground world-bottom clamp and the exact top-floor comparison.
- Added tests for surface and underground bounds, world-bottom selection,
  loop/top-floor boundaries and integer overflow compatibility.

### Battle Tower coordinate layout

- Added platform-neutral `BattleTowerLayout` and immutable relative `Offset` values for
  stairwell progression, spawner locations, chest pedestals, lights and second-floor
  reinforcement blocks.
- Updated the Bukkit builder to consume those offsets while retaining the same
  block operation order, materials, physics flags and random-number flow.
- Added characterization tests for the exact coordinate sets and all seven
  stairwell layer offsets.


### Battle Tower floor-state and reward policy

- Added platform-neutral `BattleTowerFloorPolicy` for second-floor reinforcement eligibility,
  the surface/underground reward-floor decision, the legacy second-floor transition
  threshold and the floor-hole attempt count.
- Replaced the corresponding inline decisions in `BattleTower.generate` with the
  policy calls. Bukkit block placement, chest material selection, random draws and
  loop order remain in the legacy adapter.
- Kept the original unclamped attempt count and Java `int` overflow behavior.
- Added focused tests for surface/underground reward floors, transition boundaries,
  reinforcement floor selection and hole-attempt arithmetic.


### Battle Tower entrance and top-ledge floor policy

- Extended `BattleTowerFloorPolicy` with pure decisions for the initial floor's
  skipped layers, the underground entrance staircase exception and top-floor
  ledge placement.
- The Bukkit builder now delegates those conditions to the policy while
  retaining its original nested-loop order and all block operations.
- Added tests for every initial-layer boundary, surface/underground staircase
  behavior and top-ledge eligibility.


### Battle Tower chest material planning

- Added platform-neutral `BattleTowerChestSelector` and immutable `ChestPlan`.
  The selector returns material-pool indexes and the reward-container choice;
  the Bukkit adapter remains responsible for resolving `Material` values and
  placing the chest blocks.
- Preserved the ordinary-floor two-draw sequence from the regular treasure
  pool, and the reward-floor single draw from the top treasure pool. Reward
  container selection still follows the per-world `ChestType` setting.
- Added seeded random-stream tests for both paths and empty-pool validation.
- Corrected the stairwell-layout characterization expectation to match the
  existing formula for all seven layers: `[-2, -1, 0, 1, 2, 3, -3]`.


### Battle Tower loot roll planning

- Added platform-neutral `BattleTowerLootSelector` with immutable chance/range rules and indexed amount rolls.
- The legacy adapter now delegates chance checks and quantity randomization for built-in and per-world custom loot. Bukkit `ItemStack` cloning, custom item resolution, inventory insertion and chest events remain in the adapter.
- Preserved list iteration order and the exact random stream: one `nextDouble()` per configured entry, followed by `nextInt(max - min + 1)` only when its chance succeeds. Built-in loot remains conditional on `builtinLoot`; custom loot remains conditional on a world config.
- Added seeded tests for successful/failed chance paths and random-stream equivalence. No live Paper/Purpur chest acceptance test has been run.


### Battle Tower built-in treasure catalog

- Added immutable, platform-neutral `BattleTowerTreasureCatalog` for the regular/reward block pools and all 19 built-in reward-loot definitions.
- Preserved every legacy material identifier, list order, chance and quantity range.
- `TreasureList` is now a thin Bukkit compatibility adapter that resolves catalog identifiers to `Material` and `ItemStack`; generator policy no longer needs Bukkit item classes.
- Added catalog characterization tests for pool order, representative loot entries, complete entry count and immutable lists.
- This does not change chest selection, random rolls, custom per-world loot, or inventory behavior.


### Battle Tower floor generation planning

- Added immutable `BattleTowerGenerationPlan`, which computes the ordered floor sequence from the existing height plan.
- Each floor entry captures the legacy floor number at build start, top-floor state, reinforcement decision, reward-spawner decision, post-transition chest floor/reward decision, and hole-attempt limit.
- The Bukkit builder now consumes this plan rather than mutating floor/top-floor state during world placement.
- Kept the historical transition point: floor advancement occurs after the current floor's spawner/pedestal work and before chest selection and hole attempts. The next iteration observes the incremented floor value.
- Added surface and underground transition tests. Block placement remains in the Bukkit adapter.


### Battle Tower 14×14 floor shell planning

- Added platform-independent `BattleTowerBlockPlan` for the complete seven-layer, 14×14 floor shell.
- Extracted ordered wall, floor, clear, conditional-clear, stair, and first-floor foundation-fill instructions.
- Preserved legacy layer/X/Z traversal, mutable initial-layer skip, surface window behavior, underground wall behavior, stairwell offset, top ledge, and chest-preserving clear operation.
- Bukkit now interprets the plan and performs world reads/writes; the plan has no Bukkit dependency.
- Added tests for operation ordering/immutability, foundation fill, window differences, initial-layer skip, and top ledge/stair placement.


### Battle Tower complete floor layout bundle

- Added immutable platform-independent `BattleTowerFloorPlan` to assemble each floor's ordered shell operations and fixed reinforcement, spawner, chest-pedestal and lighting coordinates.
- The Paper adapter now consumes this single floor layout bundle instead of independently rebuilding shell operations and looking up each coordinate list during placement.
- Reinforcement coordinates are emitted only for the legacy second-floor reinforcement state. The floor-state record remains the source of reward-floor and hole-attempt decisions.
- The plan defensively copies every operation/coordinate list. It deliberately does not pre-roll mobs, chest materials, loot or hole candidates: those random draws remain at their original execution points, and live block checks remain in the Paper adapter to preserve random-stream and world-state behavior.
- Added tests for complete plan assembly, exact coordinate groups, immutability, reinforcement eligibility and surface/underground shell differences.


### Battle Tower Bukkit execution adapters

- Extracted spawner placement and Bukkit entity mapping into `BattleTowerSpawnerAdapter`; it retains reward-floor no-op behavior, Null tower cleanup, two-spawner order, mob random draws, delayed decryption registration and failure cleanup.
- Extracted floor-hole world checks and block mutation into `BattleTowerHoleAdapter`. Candidate selection remains at the original per-attempt point; top-floor and Null-tower paths consume no additional random values.
- Extracted chest/shulker inventory population into `BattleTowerChestLootAdapter`. Built-in loot remains before custom world loot, each rule list is rolled and inserted in legacy order, and `ChestEvent` is still fired by the orchestration method after population.
- These are Paper/Bukkit adapters: world reads, tile-state access, inventory writes, scheduler use and plugin events remain platform-bound. The generator selectors remain the pure decision layer.
- No live Paper/Purpur acceptance test has been run.


### Battle Tower world-execution adapter consolidation — 2026-12-13

- Moved ordered shell-plan interpretation, stair block-data creation, conditional chest-preserving clears and first-floor ground filling into `BattleTowerShellAdapter`.
- Moved reinforcement, chest-pedestal and light block writes into `BattleTowerFloorDecorationAdapter`; TORCH continues to use the existing special BlockData.
- Replaced the parallel deferred chest-location/material lists with typed `BattleTowerChestPlacementAdapter.Placement` records. Deferred block placement, loot population and `ChestEvent` dispatch now live together in the chest-placement adapter.
- Kept the floor orchestration sequence unchanged: shell, reinforcements, spawners, pedestals, chest random selection, lights, hole attempts; all selected chests are still placed after the floor loop in insertion order.
- Chest selection still uses the same random source at the same point, and each deferred chest still receives the same material, location, physics flag, loot handling and event.
- Paper/Bukkit execution adapters remain covered by compilation rather than a claim of live-server validation. No live Paper/Purpur acceptance test has been run.


### Battle Tower floor execution and world-config boundary — 2026-12-13

- Reduced `BattleTower.generate` to resolve the selected legacy theme, create the height/floor plans, iterate those plans, and perform the final deferred chest pass.
- Moved the complete per-floor Paper execution sequence into `BattleTowerFloorExecutionAdapter`: shell operations, reinforcements, spawners, chest pedestals, chest selection, lights and hole attempts.
- Moved the legacy world-config reads into `BattleTowerWorldConfigAdapter`. The configured bottom is read once before height planning; the reward-floor chest preference is still queried lazily only on reward chest floors, at the same point before chest selection.
- Preserved floor execution ordering, reward-floor config lookup timing, chest selection inputs, random source, chest placement coordinates/materials, and the final deferred chest placement order.
- The adapters are validated by Maven/Gradle compilation and tests. No live Paper/Purpur acceptance test has been run.


### Battle Tower theme definition and material boundary — 2026-12-13

- Added platform-neutral `BattleTowerThemeDefinition` and the ordered
  `BattleTowerThemeCatalog` to `otd-generator`. The catalog now owns all
  eight historical theme definitions, including the Null theme, stable legacy
  ordinals, display identifiers, wall/light/stair material IDs and exact
  floor block-state strings.
- Added explicit `BattleTowerType.fromLegacyOrdinal` mapping for values 0–7.
  Invalid indexes retain the legacy array-index exception category instead
  of silently falling back to a different theme.
- Added `BattleTowerThemeAdapter` as the Paper boundary for resolving
  catalog identifiers into Bukkit `Material` and `BlockData` values.
  `BattleTower.generate` and the floor executor now use the resolved theme;
  spawner and hole adapters receive only the enabled/disabled decision.
- Reduced `TowerTypes` to a compatibility bridge. Its historical enum names,
  declaration order, ordinals and package-level material accessors remain
  available, while material definitions are no longer stored in that enum.
- Preserved the special double-slab states for cobblestone, sandstone and
  petrified-oak themes, the legacy clay floor for Ice, and the existing
  south-facing wall-torch data in `BlockConst`.
- Added catalog tests for all eight unique ordinals, explicit legacy mapping,
  exact block-state identifiers and catalog immutability.
- No live Paper/Purpur block-placement acceptance test has been run.


### Battle Tower spawn sampling and biome adapter boundary — 2026-12-13

- Added pure `BattleTowerSpawnLocation` to own the historical chunk-to-sample
  coordinate calculation (`chunk * 16 + 7`), including negative coordinates
  and Java integer overflow behavior; added focused characterization tests.
- Moved the Bukkit biome and legacy `BiomeDictionary` conversion into
  `BattleTowerBiomeAdapter`. The adapter produces only generator-domain
  `BattleTowerBiomeTag` values.
- Kept biome lookup lazy through `BattleTowerTypeSelector.selectLazy`: the
  biome is still not queried when the rare Netherrack roll succeeds.
- Routed the populator's configured-bottom read through
  `BattleTowerWorldConfigAdapter`, removing duplicate world-config access
  while preserving the read point before the underground random decision.
- Preserved terrain sampling order, random consumption, tower generation call,
  affected-chunk set construction, delayed `DungeonGeneratedEvent`, and log
  output. No live Paper/Purpur acceptance test has been run.


### Battle Tower spawn decision pipeline — 2026-12-13

- Added pure `BattleTowerSpawnPlanner` and immutable `BattleTowerSpawnDecision` to coordinate theme selection and underground selection for each sampled chunk.
- The Paper populator now supplies biome tags and configured world bottom lazily; the planner owns the decision order and returns a platform-neutral theme plus underground flag.
- Preserved the legacy order exactly: theme rare roll, biome lookup only when the rare Netherrack path misses, candidate roll when candidates exist, configured-bottom lookup, then underground boolean only when the sampled surface is more than five blocks above bottom.
- Added supplier-order tests for rare and ordinary theme paths, threshold behavior, null validation, and exhaustive biome-tag combinations across 256 seeds with next-random-value equivalence.
- The Bukkit populator remains responsible for terrain sampling, invoking `BattleTower.generate`, affected-chunk event scheduling and logging. No live Paper/Purpur acceptance test has been run.


### Natural dungeon spawn eligibility pipeline — 2026-12-13

- Added platform-neutral `NaturalDungeonSpawnPlanner` to coordinate weighted generator selection, deterministic chunk spacing, and a final lazily evaluated platform-eligibility gate.
- Updated `DungeonPopulator` to provide the final eligibility stage as an adapter callback. The selected generator's biome exclusions and the Bukkit biome query are now evaluated only after a generator has been selected and the chunk has passed spacing.
- Preserved the legacy ordering: weighted selection and spacing first; selected-populator lookup next; biome-exclusion config read and sample-biome query only for a valid selected generator; generation only when the biome is not excluded.
- Kept the exact biome identifier comparison in `NaturalDungeonBiomePolicy`, existing `DungeonSpawnPlanner` weighted random stream, spacing seed/formula, and generator invocation with the caller's original `Random` and `Chunk`.
- Added tests for eligibility callback timing, no-candidate and spacing-rejection short circuits, rejected-gate random-stream equivalence, and null validation. No live Paper/Purpur natural-spawn acceptance test has been run.


### Roguelike asynchronous task and chunk-completion pipeline — 2026-12-13

- Added platform-neutral RoguelikeTaskPipeline to own sequential task-stage execution and indexed retry semantics. Each Greymerk task still starts at sub-index zero and retries until its existing execute method returns true; task order and caller-provided Random are unchanged. The loot stage uses the same pipeline after the final critical chunk completes.
- Added thread-safe RoguelikeGenerationTracker to otd-generator and replaced the Bukkit-side static UUID/count map. Registration, active-generation checks and one-time completion transition now live in the platform-neutral module.
- Preserved the legacy chunk completion contract: one decrement per completed critical chunk, loot is triggered only by the callback that transitions the count from one to zero, unknown/removed generation IDs do not trigger completion, and a zero-critical-chunk registration remains active (the historical behavior is documented rather than silently changed).
- Kept Bukkit scheduling, async chunk acquisition, block commit, delayed block physics, Later callbacks, protected-block checks and treasure inventory writes in AsyncRoguelikeDungeon.
- Added tests for stage order/retry indexes, tracker completion, independent generations, unknown IDs and legacy zero-chunk behavior.
- Corrected the natural-spawn spacing test fixture: spacing rejection is determined by world seed/name/chunk coordinates, not the weighted-selection Random seed. The test now searches a deterministic rejected coordinate.
- No live Paper/Purpur asynchronous generation acceptance test has been run.


### Roguelike Bukkit chunk commit adapter — 2026-12-13

- Extracted the loaded-chunk write path from AsyncRoguelikeDungeon into RoguelikeChunkCommitAdapter. The orchestration class now handles scheduling/loading and generation completion; the adapter owns Bukkit block writes, protected-block checks, physics-sensitive delayed writes, and per-chunk Later operations.
- Preserved the exact three-stage commit order: ordinary block writes first, physics-sensitive blocks second, then Later callbacks. The same vertical offset, BlockData/material handling, update flags, and protection checks are retained.
- Async chunk acquisition, callback registration, and completion/loot transition remain in AsyncRoguelikeDungeon; Greymerk generation and loot algorithms are unchanged.
- This is a platform-specific adapter extraction; behavior still requires runtime validation on Paper/Purpur. CI validates compilation and module tests only.


### Roguelike delayed chunk-dispatch planning — 2026-12-13

- Added platform-neutral `RoguelikeChunkDispatchPlanner` to turn the critical-chunk set into an immutable ordered dispatch plan. Each accepted chunk carries its coordinates and the exact legacy delay tick; the input set's iteration order is retained, and rejected filter entries do not consume a delay.
- Updated `AsyncRoguelikeDungeon` to consume that plan while keeping critical block/Later snapshots, Bukkit scheduler calls, PaperLib chunk acquisition, block commits, generation tracking and final loot execution at the existing Paper boundary.
- Preserved the legacy completion registration count (the original critical-set size), the string-form chunk filter, zero-based delay progression, and the current future callback behavior. In particular, this extraction does not introduce new failure/cancellation completion semantics or alter when loot runs.
- Added tests for iteration order, positive/negative chunk coordinates, filter behavior, delay assignment, completion-count compatibility and immutable dispatch output.
- CI compilation/tests are required before this change is considered validated; no live Paper/Purpur asynchronous generation test has been run.


### Maven compatibility import correction — 2026-12-13

- The first CI run after the delayed-dispatch extraction passed the Gradle architecture build but exposed a missing import in the legacy Maven source set: `AsyncRoguelikeDungeon` referenced the new generator-module planner without importing its package.
- Added the explicit import. No runtime behavior or planner logic changed.
- The failure was isolated to Maven compilation; the Gradle module build and tests had passed. Both Maven push and PR workflows will be rerun on this correction.


### Roguelike generation preparation boundary — 2026-12-13

- Extracted the Greymerk preparation phase into `RoguelikeGenerationPreparation`: level construction, ordered task-stage execution, critical-chunk planning, and per-chunk block/`Later` snapshots now form one explicit preparation result.
- `AsyncRoguelikeDungeon` now owns only generation admission/settings resolution, async scheduling, generation registration, delayed chunk loading, commit callbacks and final loot transition.
- Preserved the original task array order, shared `Random` instance, per-stage retry index reset, level creation order, critical-chunk iteration order, dispatch delays, and the timing of each critical-node/`Later` snapshot (all snapshots are prepared before any delayed Bukkit task is scheduled).
- The prepared result keeps the existing critical-set completion count, including the historical filtered-chunk behavior. No failure/cancellation or loot-trigger semantics were changed.
- The extraction is validated through the existing Gradle and Maven CI pipelines; no live Paper/Purpur asynchronous-generation acceptance test has been run.

### Roguelike async chunk-dispatch coordination — 2026-12-13

- Added platform-neutral `RoguelikeChunkDispatchCoordinator` to execute delayed chunk dispatches through injected scheduler, async loader, commit callback and completion policy ports.
- Added `RoguelikeChunkDispatchAdapter` as the Paper boundary for Bukkit delayed tasks, PaperLib chunk acquisition and the existing chunk commit adapter. `AsyncRoguelikeDungeon` now delegates the full dispatch callback loop.
- Preserved input order and per-entry delay ticks, the active-generation check at scheduled execution time, and the exact successful callback order: load, commit, decrement completion, then trigger loot only on the final transition.
- Deliberately preserved existing failure behavior: failed chunk futures and failed commits do not decrement completion; no automatic cancellation, retry, exceptional completion or loot-on-failure policy was introduced.
- Added coordinator tests for scheduling order/delays, inactive generations, asynchronous loads, successful final completion, failed loads and failed commits. No live Paper/Purpur asynchronous-generation acceptance test has been run.

### Roguelike generation admission, execution and loot completion — 2026-12-13

- Extracted settings resolution and per-world built-in-loot configuration into `RoguelikeGenerationAdmissionAdapter`. The legacy entry point still rejects a missing resolver before creating an ID, creates the ID before settings resolution, and returns false for null settings or caught resolver/config exceptions.
- Added pure `RoguelikeGenerationIdFactory` with collision-retry tests; the active-generation tracker now has one clear owner in `RoguelikeGenerationExecutionAdapter`.
- Moved async preparation scheduling, generation registration and dispatch startup into the execution adapter. The compatibility entry point now coordinates admission and delegates execution.
- Extracted Greymerk loot-task execution and buffered treasure insertion into `RoguelikeLootCompletionAdapter`. The public `AsyncRoguelikeDungeon.addLoot` method remains as a compatibility delegate.
- Preserved the same Random instance, loot task retry sequence, chest iteration order, built-in-loot clearing point, generation ID collision check, async scheduler boundary and final-chunk loot trigger. No live Paper/Purpur generation or inventory acceptance test has been run.
