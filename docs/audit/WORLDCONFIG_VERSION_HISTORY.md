# WorldConfig legacy migration history

This document records the existing imperative migration logic in
`otd.config.WorldConfig.update()`. It is a characterization record, not a
replacement implementation. Do not silently change these defaults during the
port: each change must be covered by a fixture and a migration test.

## Loading and persistence precedence

The legacy loader behaves as follows:

1. If YAML configuration files already exist, load all YAML files, call
   `update()`, and return.
2. Otherwise, try `config.db` (SQLite) and deserialize the `config` value.
3. If no SQLite configuration is loaded, try `world_config.json`.
4. Move the legacy database/JSON files into the `old/` directory using unique
   names.
5. If no legacy configuration was migrated, add an `example_otd` world config.
6. Run `update()` and save the current YAML configuration.

The new migration process must preserve this precedence and retain the original
legacy files until the migrated YAML has been written and validated.

## Recorded version steps

| From → to | Existing behavior |
| --- | --- |
| 0 → 1 | Set each Battle Tower chest type to `BOX`. |
| 1 → 2 | Set Smoofy weight to 3 and initialize Smoofy dungeon settings. |
| 2 → 3 | Enable egg-based spawner changes; set dice cooldown/range and default dice texture/UUID. |
| 3 → 4 | Enable built-in Roguelike loot. |
| 4 → 5 | Set Draylar weight to 3 and initialize Draylar Battle Tower settings. |
| 5 → 6 | Set vanilla/dungeon spawner silk and mob-drop flags; reset both disappearance rates to 0. |
| 6 → 7 | Set Ant-Man weight to 3 and initialize Ant-Man dungeon settings. |
| 7 → 8 | Set Aether weight to 3; clear spawner prevention flags; initialize Aether settings. |
| 8 → 9 | Set Lich Tower weight to 3 and initialize Lich Tower settings. |
| 9 → 10 | Add the default dungeon-plot world configuration. |
| 10 → 11 | Initialize Roguelike themes; set spawner rejection rate to 0; reset map marker IDs to -1. |
| 11 → 12 | Replace the custom-dungeon map; initialize custom dungeon settings and set custom dungeon weight to 3. |
| 12 → 13 | Set Castle weight to 3; initialize Castle settings; set boss type to Vanilla and chance to 5; initialize world parameters. |

After the version steps, the old code also ensures the dungeon-plot world config
exists and clamps dungeon count to the range 1–30.

## Risks found in the old updater and corrections

1. The field default is `version = 14`, but the original `update()` method had
   explicit transitions only through version 13. This branch now adds an
   explicit no-field-change 13 → 14 schema marker and persists it.
2. In the original 11 → 12 block, `wc.version = 12` was inside the loop over
   world entries. An empty dictionary therefore never advanced. This branch
   now advances to 12 after the loop, including when there are no world entries.
3. The updater still mutates the live static `WorldConfig.wc` object in place;
   replacing it with the new migration registry remains a later step.
4. Corrected on this branch: YAML persistence captures immutable serialized
   strings on the server thread and performs file writes asynchronously using
   atomic per-file replacement. The final shutdown save is synchronous and
   serialized behind any in-flight write.
5. YAML, SQLite and JSON migration paths still need separate fixtures; the
   source data formats are not interchangeable.

## Porting rules

- Create fixtures for versions 0 through 13, including an empty world map for
  version 11 and a version-13 document.
- Preserve the documented field defaults unless a deliberate breaking change
  is approved.
- Move each legacy version step into one `ConfigMigration` implementation
  with a stable identifier and one-version increment.
- Write migrated data to a temporary destination, validate it, then atomically
  promote it; keep the original source as a backup until validation succeeds.
- Do not assume the default value 14 proves all version-13 files were migrated.


## New pure-data migration transcription

The Gradle `otd-config` module now contains
`LegacyWorldConfigMigrations`, a platform-neutral transcription of the
recorded version steps. It expects one composite `otd:world-config` snapshot:
global fields at the root and all per-world `SimpleWorldConfig` values under
`dict`. This shape is required because the schema version in the legacy
format is global, not stored independently in each world YAML file.

The migration helper overlays the field defaults from `WorldConfig` and
`SimpleWorldConfig` before applying the version steps, then reproduces the
non-versioned tail rules: add the dungeon-plot world if missing and clamp
`dungeon_world.dungeon_count` to 1–30. Tests exercise every source version
0–14, field resets versus preserved settings, an empty world map at version
11, current-schema normalization, and future-version non-downgrade behavior.

These are synthetic, source-derived characterization snapshots. They test the
new pure-data implementation against the behavior recorded above; they do not
yet execute the legacy Bukkit updater side-by-side or prove byte-for-byte YAML
parity. The migration must remain disconnected from production startup until
that differential validation and composite YAML repository support are added.


## Composite Paper YAML repository

The Paper platform module now includes `PaperWorldConfigRepository`, which
reconstructs one composite legacy snapshot from `global.yml` and
`worlds/*.yml`. The schema version is read from `_otd_schema_version` or
the legacy global `version` value. When only world files exist, it defaults
to version 14, matching the legacy `WorldConfig` field initializer.
Per-world YAML files continue to inherit the global version.

New writes produce immutable world-file generations under
`worlds/.otd-versions/<generation>/`. Each file stores `_otd_world_name`.
The global file records `_otd_world_names` and a `_otd_world_files` list of
{name, file} entries. The logical world name is a value rather than a YAML
mapping key so names containing dots are not interpreted as configuration
paths. Generated world files are staged and validated first; the global file
is replaced last and acts as the active-generation pointer. A crash before
that pointer switch leaves the previous generation selected.

The prior global file is copied to a unique directory under `old/` before
replacement. Legacy top-level world files and older generations are retained
rather than deleted. The active manifest prevents retained files for removed
worlds from reappearing. There is not yet a generation-retention policy or
startup recovery routine for a damaged global file.

This composite repository remains disconnected from legacy startup. The next
compatibility gate is golden YAML fixtures plus a differential test that runs
the actual legacy `WorldConfig.update()` behavior against the pure-data
migration on equivalent inputs. SQLite and JSON fallback sources also remain
to be bridged before replacing the existing loader.
