# Natural dungeon populator audit

The following mapping is based on the current `otd.populator` source files.
It distinguishes the OTD integration/placement wrapper from the historical
algorithm it invokes.

| Populator | Current generation implementation | Migration destination |
| --- | --- | --- |
| Roguelike | `AsyncRoguelikeDungeon` + `AsyncWorldEditor` + `forge_sandbox.greymerk` task pipeline | Pure settings/layout planning in `otd-generator`; chunk/block application in `otd-platform-paper` |
| Doomlike | `forge_sandbox.jaredbgreat.dldungeons.builder.Builder.placeDungeonAsync` | DLDungeons planning adapter, then Paper application adapter |
| Battle Tower | OTD-owned `otd.dungeon.battletower.BattleTower`; selects type from OTD biome dictionary | Separate pure tower-type selection from Paper terrain and block placement |
| Smoofy | OTD-owned `SmoofyDungeonPopulator.SmoofyDungeonInstance` and `AsyncWorldEditor` | Pure maze/layout plan, then bounded Paper application |
| Draylar Battle Tower | OTD-owned `otd.dungeon.draylar.BattleTowerSchematics` | Schematic/template plan plus Paper placement adapter |
| Ant-Man | `forge_sandbox.com.someguyssoftware.dungeons2.BukkitDungeonGenerator` | Preserve Dungeons2 algorithm and isolate its Bukkit bridge |
| Aether | OTD-owned `otd.dungeon.aetherlegacy.AetherBukkitGenerator` | Isolate Aether layout from world application |
| Lich Tower | `forge_sandbox.twilightforest.TFBukkitGenerator` | Preserve Twilight Forest tower logic and isolate Paper bridge |
| Custom dungeon | `SchematicLoader` with WorldEdit availability check | Optional WorldEdit adapter; preserve schematic selection rules |
| Castle | `forge_sandbox.team.cqr.cqrepoured.BukkitCastleGenerator` | Preserve CQR castle logic and isolate Paper bridge |

## Findings requiring targeted fixes

1. `AetherPopulator.getBiomeExclusions()` currently returns
   `swc.ant_man_dungeon.biomeExclusions`, not the Aether settings.
2. `LichTowerPopulator.getBiomeExclusions()` also returns the Ant-Man
   exclusions instead of the Lich Tower settings.
3. `AntManPopulator.generateDungeon()` accepts a seeded `Random` argument
   but passes `new Random()` to Dungeons2.
4. `CastlePopulator.generateDungeon()` also accepts a seeded `Random` argument
   but passes `new Random()` to CQR castle generation.

The two biome-exclusion lookups appear to be wrong configuration routing. The
two unseeded random sources make those generators non-repeatable from the
chunk-populator seed. They are recorded here for explicit correction and
characterization, rather than being silently folded into the spawn-planner
migration.

## Migration boundaries

- Keep generator selection and chunk spacing pure; this is now implemented by
  `otd.generator.spawn.DungeonSpawnPlanner`.
- Keep biome lookup, height sampling, world/chunk reads and block/entity writes
  in Paper platform adapters.
- Treat WorldEdit as optional and do not load its classes unless the plugin is
  present and the adapter is activated.
- Preserve algorithm provenance and GPL headers for imported
  Greymerk/DLDungeons/Dungeons2/Twilight Forest/CQR source families.
- Do not make an entire existing generator asynchronous. Each algorithm must
  be audited to determine which calculations are pure and which operations
  touch Bukkit/Paper state.
