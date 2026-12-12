# otd-platform-paper

Paper/Purpur implementation of server-facing ports and adapters.

## Owns
- Scheduler and world-task dispatch.
- World, chunk, block, entity and inventory access adapters.
- Paper-backed configuration persistence.
- Bukkit ServicesManager and plugin lookup bridge.

## Rules
- Paper API is `compileOnly` for production code; the Minecraft server supplies it.
- Depend on API contracts and the specific OTD modules required by concrete adapters.
- No optional plugin API may become a mandatory dependency of the main plugin.
- Keep platform calls on the correct server thread and expose bounded operations.

Package root: `io.github.ahia010.otd.platform.paper`.
