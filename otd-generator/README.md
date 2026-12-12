# otd-generator

Platform-neutral algorithms for selecting, planning and describing dungeon generation.

## Current foundation
- Deterministic random and weighted-selection helpers.
- Pure dungeon spawn planning, spawn-option construction and canonical natural-generator catalog (stable identifiers, legacy order and spacing multipliers).
- A module-owned, thread-safe `DefaultDungeonGeneratorRegistry` exposed through the API `DungeonGeneratorRegistry` contract.
- Pure Battle Tower biome-tag to theme selection with the legacy random stream and theme index mapping preserved.
- Pure Battle Tower spawner mob-category selection with the legacy 3/4/2/1 distribution preserved.
- Pure Roguelike theme filtering and seeded selection with the original candidate order and random-call behavior.

## Planned package boundaries
- `random`: seeded randomness and weighted selection.
- `registry`: the concrete registration/lookup implementation behind the API `DungeonGeneratorRegistry` contract.
- `battletower`: platform-neutral biome-tag to tower-theme selection; world sampling and block placement stay in the Paper/legacy adapter.
- `roguelike`: theme enablement filtering and seeded theme selection; mapping to Greymerk `DungeonSettings` and world editing stay in the legacy adapter.
- `module`: generator registry lifecycle and service publication.
- `spawn`: world/chunk-level spawn decisions expressed as plain data.
- `planning`: high-level generation plans.
- `layout`: room, corridor and topology planning.
- `structure`: structure-piece transformation and placement descriptions.

## Rules
- Depend only on `otd-api`.
- A generator returns data; it must not mutate a Minecraft world.
- Paper world reads and writes are performed by `otd-platform-paper` after planning.

Package root: `io.github.ahia010.otd.generator`.

### Custom schematic selection

`custom.CustomDungeonCandidate` and `custom.CustomDungeonSelector` contain
platform-neutral custom schematic eligibility and weighted-choice logic. They
receive already-resolved candidate metadata; Bukkit configuration lookup,
WorldEdit clipboard loading and all world mutation remain in the legacy adapter.
