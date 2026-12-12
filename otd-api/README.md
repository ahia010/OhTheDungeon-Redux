# otd-api

Public contracts shared by the OTD modules and optional adapters.

## Owns
- Platform-neutral interfaces and immutable transfer objects.
- Generator input/output contracts.
- Integration provider SPI and task-dispatch contracts.
- Module lifecycle and module-scoped service publication contracts.

## Rules
- No Bukkit, Paper, NMS, database-driver, or third-party plugin imports.
- Keep contracts small and stable; implementations and plugin lifecycle logic belong elsewhere.
- No OTD project dependency.

Package root: `io.github.ahia010.otd.api`.
