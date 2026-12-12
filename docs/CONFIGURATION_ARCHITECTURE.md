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

## Next migration slice

The next implementation step is a YAML-backed ConfigRepository adapter with a
read/validate/write/atomic-promote workflow. It must preserve the existing
flat dotted-key YAML representation, sanitize world filenames without
collisions, and keep legacy backups until validation succeeds. The old
WorldConfig.update() remains authoritative until fixture parity is proven
for versions 0 through 14 and for empty-world configurations. Before any
startup cutover, add representative fixtures for each historical version and
compare the fully migrated legacy model against the new snapshot migration
output. Keep the original JSON/SQLite/YAML source files until the destination
has been read back and verified.