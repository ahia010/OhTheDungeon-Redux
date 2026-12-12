# Legacy migration plan

## Non-negotiable preservation rules

- Keep the existing GUI behavior and migrate it without removing user-facing workflows.
- Migrate historical generators incrementally; preserve proven algorithms and compare outputs using fixed seeds.
- Keep third-party integrations optional and isolate each integration in its own module.
- Keep the original Maven build and source tree until the Gradle build has feature parity.
- Never mix Bukkit/Paper world mutation into asynchronous planning code.

## Migration sequence

### Phase 1 — Architecture foundation

- Establish Gradle multi-project build and JDK 25 toolchain.
- Add API, core, generator, Paper platform, UI, plugin and optional integration module boundaries.
- Add the first platform-neutral generation contract, registry and deterministic random source.
- Add a Paper scheduler adapter with task ownership and shutdown cancellation.
- Add CI build verification.

### Phase 2 — Legacy inventory and characterization tests

- Inventory commands, permissions, configuration keys, GUI flows, themes, dungeon types and generators.
- Add fixed-seed characterization tests around existing generation behavior.
- Map each legacy package/class to its destination module.
- Identify NMS and version-sensitive code before moving it.

### Phase 3 — Platform and lifecycle migration

- Move plugin startup/shutdown ownership into the composition root.
- Replace static global service access with constructor-injected services.
- Route scheduler operations through the platform task dispatcher.
- Isolate any unavoidable version-specific code behind platform adapters.

### Phase 4 — Generator migration (vertical slices)

- Migrate one complete generator family at a time, from spawn admission through
  planning, platform execution, rewards and generation events.
- Finish BattleTower as the first end-to-end reference implementation before
  resuming broad extraction work on Roguelike or other generators.
- Keep planning platform-neutral and all Bukkit/Paper world access in
  `otd-platform-paper`.
- Compare fixed-seed decisions and observable output against the legacy
  implementation before declaring a generator complete.
- Do not count a family as migrated until the new Gradle plugin can register,
  invoke and execute it without its legacy Populator entry point.

### Phase 5 — GUI and integration migration

- Port GUI flows while retaining current behavior and permissions.
- Implement optional MythicMobs, Oraxen, CraftEngine, WorldGuard, economy and PlaceholderAPI adapters.
- Verify startup and core dungeon generation with every optional plugin absent.

### Phase 6 — Cutover

- Verify command/configuration parity and persisted-data migration.
- Run Paper and Purpur integration tests on MC 26.3.
- Switch the default artifact only after acceptance checks pass.
- Retire the Maven build only after a documented rollback window.

## Acceptance gates

A phase is not complete just because it compiles. Each phase must have tests, a migration note, and a rollback path. The new bootstrap jar must not replace the legacy jar before feature parity is demonstrated.

## Current vertical-slice status

See [BattleTower vertical migration](BATTLETOWER_MIGRATION.md). BattleTower remains
in progress: the aggregate immutable geometry plan is now consumed by the
legacy execution adapter, but registration in the new runtime, Paper-module
execution, configuration/reward migration and server acceptance are still
outstanding.
