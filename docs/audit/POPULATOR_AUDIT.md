# Natural dungeon populator audit

The following mapping is based on the current `otd.populator` source files.
It distinguishes the OTD integration/placement wrapper from the historical
algorithm it invokes.

| Populator | Current generation implementation | Migration destination |
| --- | --- | --- |
| Roguelike | `AsyncRoguelikeDungeon` + `AsyncWorldEditor` + `forge_sandbox.greymerk` task pipeline | Pure theme filtering and seeded selection now in `otd-generator`; Greymerk settings mapping and chunk/block application remain in the legacy/Paper adapter |
| Doomlike | `forge_sandbox.jaredbgreat.dldungeons.builder.Builder.placeDungeonAsync` | DLDungeons planning adapter, then Paper application adapter |
| Battle Tower | OTD-owned `otd.dungeon.battletower.BattleTower`; selects type from OTD biome dictionary | Pure biome-tag/theme selection is now in `otd-generator`; biome sampling, spawner mob placement and the unchanged tower builder remain in the Paper/legacy adapter |
| Smoofy | OTD-owned `SmoofyDungeonPopulator.SmoofyDungeonInstance` and `AsyncWorldEditor` | Pure maze/layout plan, then bounded Paper application |
| Draylar Battle Tower | OTD-owned `otd.dungeon.draylar.BattleTowerSchematics` | Schematic/template plan plus Paper placement adapter |
| Ant-Man | `forge_sandbox.com.someguyssoftware.dungeons2.BukkitDungeonGenerator` | Preserve Dungeons2 algorithm and isolate its Bukkit bridge |
| Aether | OTD-owned `otd.dungeon.aetherlegacy.AetherBukkitGenerator` | Isolate Aether layout from world application |
| Lich Tower | `forge_sandbox.twilightforest.TFBukkitGenerator` | Preserve Twilight Forest tower logic and isolate Paper bridge |
| Custom dungeon | `SchematicLoader` with WorldEdit availability check | Optional WorldEdit adapter; preserve schematic selection rules |
| Castle | `forge_sandbox.team.cqr.cqrepoured.BukkitCastleGenerator` | Preserve CQR castle logic and isolate Paper bridge |

## Defects found and corrected on the refactor branch

1. `AetherPopulator.getBiomeExclusions()` read Ant-Man exclusions instead of
   `swc.aether_dungeon.biomeExclusions`. Corrected to the Aether settings.
2. `LichTowerPopulator.getBiomeExclusions()` read Ant-Man exclusions instead
   of `swc.lich_tower.biomeExclusions`. Corrected to the Lich Tower settings.
3. `AntManPopulator.generateDungeon()` accepted a chunk-seeded `Random`
   argument but passed `new Random()` to Dungeons2. Corrected to pass the
   supplied random source.
4. `CastlePopulator.generateDungeon()` accepted a chunk-seeded `Random`
   argument but passed `new Random()` to CQR castle generation. Corrected to
   pass the supplied random source.

The first two corrections route exclusions to the settings belonging to the
selected generator. The last two restore reproducible generation from the
server-supplied chunk random stream; the underlying Dungeons2 and CQR algorithms
are otherwise unchanged. Maven CI must pass after these changes; there are not
yet isolated Bukkit-level behavioral tests for these four wrapper methods.

## Migration boundaries

- Keep the natural generator catalog, enable/weight projection, weighted selection
  and chunk spacing pure. `NaturalDungeonGeneratorCatalog` owns the stable IDs,
  legacy list order and spacing multipliers; `DungeonSpawnPlanner` owns the seeded
  selection and chunk-spacing algorithm. Bukkit wrappers only project legacy
  config flags and bind selected IDs to their Populator instances.
- Keep Battle Tower theme choice pure; `otd.generator.battletower.BattleTowerTypeSelector`
  now owns biome-tag mapping and deterministic selection, while world sampling
  and the existing `BattleTower.generate` builder remain in the platform/legacy layer.
- Keep biome lookup, height sampling, world/chunk reads and block/entity writes
  in Paper platform adapters.
- Treat WorldEdit as optional and do not load its classes unless the plugin is
  present and the adapter is activated.
- Preserve algorithm provenance and GPL headers for imported
  Greymerk/DLDungeons/Dungeons2/Twilight Forest/CQR source families.
- Do not make an entire existing generator asynchronous. Each algorithm must
  be audited to determine which calculations are pure and which operations
  touch Bukkit/Paper state.
