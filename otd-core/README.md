# otd-core

Runtime coordination that does not know about a Minecraft server implementation.

## Owns
- Runtime startup/shutdown state.
- Registries and service coordination.
- Bounded execution primitives.
- Optional integration lifecycle orchestration through `otd-api`.

## Rules
- Depend only on `otd-api`.
- No Bukkit/Paper, platform-owned filesystem, or third-party APIs.
- Platform-specific work is requested through API contracts and implemented by platform modules.

Package root: `io.github.ahia010.otd.core`.
