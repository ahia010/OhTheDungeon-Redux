# otd-ui

Platform-neutral user-interface definitions and interaction flows. Existing GUI behavior remains in the legacy implementation until migrated.

## Planned package boundaries
- `menu`: menu definitions and navigation.
- `screen`: screen/view models and state.
- `component`: reusable UI elements and layout descriptions.
- `session`: per-viewer state and lifecycle.
- `flow`: interaction and confirmation flows.

## Rules
- Depend only on `otd-api`.
- No Bukkit Inventory, Player, ItemStack or event imports.
- Paper inventory creation, event translation and rendering belong in `otd-platform-paper`.
- Preserve current user-visible GUI behavior during migration.

Package root: `io.github.ahia010.otd.ui`.
