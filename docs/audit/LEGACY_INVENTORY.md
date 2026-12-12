# Legacy source inventory

Audit baseline: Fork `ahia010/OhTheDungeon-Redux`, branch baseline commit
`3298924e05d275d83374ad86a7a14ef1ee4255d8` (the source tree inherited from
upstream `main`). Counts below are derived from the recursive Git tree, not
from a local build.

## Repository size

| Area | Count |
| --- | ---: |
| Java source files under `src/main/java` | 1,166 |
| `forge_sandbox` Java files | 747 |
| `otd` Java files | 419 |
| Resource files under `src/main/resources` | 64 |
| GUI classes under `otd/gui` | 37 |
| Compatibility helpers under `otd/nms` | 11 |

Resource file extensions in the audited tree: 41 JSON, 17 CFG, 3 JS, 2 TXT and
1 YAML. This inventory is a baseline; rerun it when upstream is merged.

## Main source families

| Source family | Java files | Intended destination |
| --- | ---: | --- |
| `forge_sandbox/greymerk` | 365 | `otd-generator` Roguelike family |
| `forge_sandbox/com` | 124 | `otd-generator` Dungeons2 family and shared templates |
| `forge_sandbox/team` | 99 | `otd-generator` CQR/castle family |
| `forge_sandbox/twilightforest` | 83 | `otd-generator` tower/maze family |
| `forge_sandbox/jaredbgreat` | 64 | `otd-generator` DLDungeons family |
| `otd/addon` | 107 | instance/add-on services; split between dungeon and integration modules after dependency mapping |
| `otd/lib` | 101 | classify each package; separate embedded libraries from OTD-owned utilities |
| `otd/dungeon` | 60 | `otd-generator` for pure planning; `otd-platform-paper` for world mutation |
| `otd/gui` | 37 | `otd-ui`, preserving current screens and permissions |
| `otd/util` | 27 | split into API, core, generator or platform utilities by dependency direction |
| `otd/config` | 15 | `otd-config` and storage adapters |
| `otd/populator` | 12 | generator planning plus Paper block-populator bridge |
| `otd/nms` | 11 | compatibility audit; migrate only necessary version-specific behavior into platform adapters |
| `otd/world` | 10 | Paper world/chunk adapters and world-gen lifecycle |
| `otd/integration` | 8 | optional integration modules |
| `otd/commands` | 7 | plugin/bootstrap command layer |
| `otd/script` | 7 | optional scripting capability; isolate engine and execution permissions |
| `otd/api` | 4 | review and consolidate into the new public `otd-api` |

## Largest source files

These files are migration hotspots because they combine substantial behavior in
single compilation units. File size alone is not a reason to rewrite them.

| File | Bytes |
| --- | ---: |
| `forge_sandbox/com/someguyssoftware/dungeons2/builder/LevelBuilder.java` | 107,307 |
| `forge_sandbox/twilightforest/structures/darktower/ComponentTFDarkTowerMain.java` | 69,167 |
| `forge_sandbox/twilightforest/structures/lichtower/ComponentTFTowerWing.java` | 67,698 |
| `otd/util/I18n.java` | 50,728 |
| `forge_sandbox/twilightforest/structures/darktower/ComponentTFDarkTowerWing.java` | 47,638 |
| `forge_sandbox/team/cqr/cqrepoured/world/structure/generation/generators/castleparts/CastleRoomSelector.java` | 46,965 |
| `forge_sandbox/com/someguyssoftware/dungeons2/builder/DungeonBuilderTopDown.java` | 41,271 |
| `otd/gui/WorldEditor.java` | 25,426 |

## Startup and lifecycle findings

### `otd.Main`

- Holds static plugin references (`instance`, `main`, `mainInstance`) and a
  static `disabled` flag.
- Performs version checks, compatibility initialization, directory creation
  and backup-directory initialization in the plugin constructor.
- `onEnable` combines configuration loading, translation and theme loading,
  GUI listener registration, command registration, metrics, integrations,
  asynchronous dungeon initialization and delayed startup tasks.
- Registers many GUI singleton instances directly from the composition root.
- `onDisable` currently focuses on cancelling the world-config async saver,
  closing world config and setting the static disabled flag. All other owned
  resources need an explicit lifecycle audit.

### `otd.config.WorldConfig`

- Exposes static storage/configuration references and a static world-config
  singleton.
- Contains an async saver that schedules work through the Bukkit scheduler.
- The loader prefers existing YAML, then falls back to SQLite and legacy JSON;
  legacy files are moved to `old/` after migration.
- Originally, the field default was version 14 while the updater had explicit
  transitions only through version 13; its 11→12 update was inside the world
  entry loop. Both defects are now corrected on this branch: 11→12 advances
  even for an empty map, and a no-field-change 13→14 marker is persisted.
- Corrected on this branch: YAML persistence now creates an immutable
  serialized snapshot on the server thread. Async workers only write captured
  YAML strings using atomic file replacement; they no longer traverse the live
  mutable `wc` object. Snapshot revisions prevent an older queued write from
  replacing a newer config, and shutdown performs a synchronous final flush.
- Detailed version-by-version behavior is recorded in
  [WorldConfig migration history](WORLDCONFIG_VERSION_HISTORY.md).
- Must be split into configuration model, migration pipeline, persistence
  implementation and scheduler-owned save service.

### `otd.lib.async.AsyncRoguelikeDungeon`

- The legacy class had a static settings path and a static initializer that
  read JSON files as soon as the class was loaded.
- It duplicated Greymerk `Dungeon.settingsResolver` initialization, although
  the generation path actually uses the Greymerk resolver.
- On this refactor branch, both static initializers were removed. The existing
  `Main.onEnable()` call now initializes the settings explicitly after the
  plugin data folder exists. Greymerk `Dungeon` owns the single resolver
  loader; the old no-argument initializer remains only as a deprecated
  compatibility wrapper.
- Error-report path initialization now also occurs inside the explicit init
  method rather than as a static field initializer.
- The class still mixes pure layout work, scheduling and world editing. This
  change only removes class-loading side effects; it does not make the entire
  generation pipeline safe to run asynchronously.

### Generation and world access

- `otd.populator.DungeonPopulator` selects between the configured built-in
  dungeon populators and optional custom-dungeon generation.
- Its generation path uses Bukkit world/chunk data. Separate deterministic
  layout planning from block/chunk/entity mutations before moving any section
  to asynchronous execution.
- The legacy `AsyncRoguelikeDungeon` is a mixed planning/world-edit path;
  audit each task and callback rather than treating the entire class as safe
  for asynchronous execution.

## Compatibility layer findings

The `otd.nms` package contains 11 classes and is reached through the static
`otd.MultiVersion` facade. An import-level review of all 11 files found no
active `net.minecraft` or `org.bukkit.craftbukkit` imports. Most of the helpers
use the third-party NBT-API and Bukkit spawner/block types. `Get.java` contains
only commented-out CraftBukkit 1.20 R4 examples. The correct migration target
is therefore a Paper platform NBT/spawner compatibility adapter, not a bulk
NMS rewrite. Keep NBT-API isolated there until its behavior has been replaced
or its runtime dependency has been deliberately retained.

## External dependency inventory

The legacy Maven build declares APIs/libraries for Paper, Vault, NBT-API,
PlaceholderAPI, MythicMobs, Eco/EcoMobs, WorldEdit, PaperLib, Nashorn, bStats,
BlueMap and Squaremap. Several are optional integrations and must not become
transitive compile/runtime dependencies of `otd-core`.

## Preservation requirements

- Preserve the upstream license headers and provenance of imported generator
  families when files are moved or split.
- Do not delete old source files until the new implementation passes
  characterization tests and all call sites have been migrated.
- Do not change persisted configuration keys or data formats without a
  versioned migration path.
- Do not replace the current plugin artifact until command, GUI, generator,
  configuration and integration parity is verified.
