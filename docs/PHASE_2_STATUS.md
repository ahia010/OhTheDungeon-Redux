# Phase 2 status — legacy inventory and characterization

## Audit baseline

- Source baseline: `3298924e05d275d83374ad86a7a14ef1ee4255d8`
- Java source files: 1,166
- `forge_sandbox` sources: 747
- OTD-owned package sources: 419
- Resources: 64
- GUI classes: 37
- `otd.nms` compatibility-helper classes: 11

See [Legacy source inventory](audit/LEGACY_INVENTORY.md) and
[Generator characterization plan](testing/GENERATION_CHARACTERIZATION.md).

## Completed in this phase

- Classified the main historical generator families and proposed destination
  modules without moving or deleting their original source files.
- Identified lifecycle risks in `otd.Main`, `WorldConfig` and
  `AsyncRoguelikeDungeon`.
- Added the platform-neutral `WeightedSelector` implementation as the first
  migrated utility candidate, with deterministic and boundary tests.
- Kept the original `otd.util.RandomCollection` in place until its call sites
  have been moved and compared.
- Added module boundaries for config, dungeon domain and loot/reward logic.

## CI findings and corrections

The first Gradle CI attempt reached Java compilation but failed because the
core test module did not declare JUnit. After adding JUnit 5, tests compiled,
but the Gradle test executors could not load the JUnit Platform launcher.
Both test modules now declare `testRuntimeOnly("org.junit.platform:junit-platform-launcher")`.

A successful CI result for the latest branch head is still required before
calling the new Gradle build verified. The legacy Maven workflow succeeded on
an earlier architecture commit; the latest Gradle-only changes have not
modified the original Maven source tree or `pom.xml`.

## Next migration targets

1. Map imports and callers for each `forge_sandbox` generator family.
2. Extract pure room/segment planning from `DungeonPopulator` and
   `AsyncRoguelikeDungeon` before moving world mutation.
3. Replace `Main` static access with constructor-injected runtime services.
4. Replace `WorldConfig` static singleton and async saver with explicit
   config/persistence services.
5. Migrate the existing GUI registration and screen flows to `otd-ui`
   without changing user-visible behavior.
