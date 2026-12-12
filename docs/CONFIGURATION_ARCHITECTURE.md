# Configuration architecture

## Current migration boundary

The legacy otd.config.WorldConfig remains the compatibility model while
features are migrated. It is not yet safe to replace it: GUI screens and
historical generators still read and mutate its public fields.

The new otd-config module now provides:

- ConfigSnapshot: a deeply immutable, platform-neutral configuration value.
- ConfigMigration and ConfigMigrationRegistry: explicit one-version-at-a-time
  forward migrations.
- ConfigRepository: the persistence boundary.
- ConfigService: loads a snapshot, applies all required migrations, and only
  then writes the upgraded snapshot back.
- InMemoryConfigRepository: a thread-safe reference implementation for tests
  and non-persistent tooling.

## Paper YAML adapter

The Paper platform module now contains PaperYamlConfigRepository. It maps
`otd:global` to `global.yml` and `otd:world:<world-name>` to a
collision-resistant filename under `worlds/`. It reads the previous sanitized
world filename as a compatibility fallback, but writes new snapshots to the
hashed filename. The schema marker is stored separately as
`_otd_schema_version`. Legacy `global.yml` files use their existing
`version` field as the schema version. Legacy `worlds/*.yml` files do not
carry a version of their own: they inherit the schema version from
`global.yml`. A world file with an explicit new schema marker uses that
marker. Tests cover all three cases and snapshot round-tripping.

Writes are staged in a temporary file, parsed again for validation, then
promoted with an atomic move when the filesystem supports it. This adapter is
not yet wired into the legacy WorldConfig startup path; that remains gated on
fixture-based migration parity.

## Safety guarantees

1. A failed migration never overwrites the stored snapshot.
2. Downgrades and missing migration steps fail explicitly.
3. Migration inputs and resulting snapshots are immutable.
4. A current-version snapshot is not rewritten unnecessarily.
5. The repository contract is independent of Bukkit, Paper, Purpur, YAML and
   any optional integration.

## Legacy data sources

The current loader precedence is preserved during the transition:

1. Existing YAML (global.yml and worlds/*.yml).
2. Legacy SQLite (config.db) if YAML is absent.
3. Legacy JSON (world_config.json) if SQLite did not yield a configuration.
4. A new default configuration if no source can be migrated.

Do not archive or delete a legacy source until the migrated destination has
been written and validated. YAML global metadata carries the schema version;
individual world files contain per-world settings.

## Legacy migration transcription

The `otd-config` module now contains `LegacyWorldConfigMigrations`, a pure
Java transcription of the old `WorldConfig.update()` sequence from version
0 through 14. Its input is one composite `otd:world-config` snapshot:
global fields at the root and all per-world values under `dict`. The helper
applies legacy Java field defaults before migration, then reproduces the
post-update plot-world creation and dungeon-count clamp.

Parameterized tests cover each source version 0–14, reset-versus-preserve
semantics for important nested fields, version 11 with an empty world map,
current-schema normalization, and refusal to downgrade future versions.
These are source-derived characterization tests, not yet a differential run
against the legacy Bukkit updater.

## Remaining adapter gap

`PaperYamlConfigRepository` currently exposes a global file and individual
world files as separate snapshots. That does not yet satisfy the composite
`otd:world-config` contract required by the historical migration sequence.
The world files also need a stable logical-name marker for hashed filenames,
and legacy world files must inherit their schema version from `global.yml`.
Do not wire the migration into startup until the adapter can assemble and
persist the composite document safely.

The next slice is to implement and test that composite YAML repository:
read global metadata and every world file, restore logical world names,
preserve the global schema version, stage and validate the complete output,
then promote it without archiving legacy inputs until the destination is
verified. After that, add golden YAML fixtures and a differential harness
against `WorldConfig.update()` before switching the compatibility loader. Before any
startup cutover, add representative fixtures for each historical version and
compare the fully migrated legacy model against the new snapshot migration
output. Keep the original JSON/SQLite/YAML source files until the destination
has been read back and verified.