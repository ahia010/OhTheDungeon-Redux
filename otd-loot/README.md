# otd-loot

Platform-neutral loot tables and reward calculation. This module is a structural scaffold until legacy loot behavior is migrated.

## Planned package boundaries
- `table`: named tables and table composition.
- `entry`: item/reward candidates and weighted entries.
- `condition`: deterministic eligibility predicates.
- `context`: immutable inputs such as dungeon, source and player context.
- `reward`: resolved reward results and calculations.

## Rules
- Depend only on `otd-api`.
- Do not create Bukkit ItemStacks or access inventories here.
- The Paper adapter converts resolved reward data into server objects.

Package root: `io.github.ahia010.otd.loot`.
