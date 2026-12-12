# otd-dungeon

Platform-neutral dungeon domain model. This module is a structural scaffold until legacy dungeon behavior is migrated.

## Planned package boundaries
- `model`: dungeon definitions and immutable domain values.
- `instance`: generated/live dungeon instance state.
- `party`: group membership and ownership rules.
- `progression`: completion, stages and progression state.

## Rules
- Depend only on `otd-api`.
- No Bukkit/Paper or generator implementation imports.
- Keep world access and persistence behind contracts; keep generation algorithms in `otd-generator`.

Package root: `io.github.ahia010.otd.dungeon`.
