# otd-generator

Platform-neutral algorithms for selecting, planning and describing dungeon generation.

## Current foundation
- Deterministic random and weighted-selection helpers.
- Pure dungeon spawn planning and spawn-option construction.
- A module-owned, thread-safe generator registry exposed through the runtime service container.

## Planned package boundaries
- `random`: seeded randomness and weighted selection.
- `registry`: registration and lookup of built-in or extension-provided generators.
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
