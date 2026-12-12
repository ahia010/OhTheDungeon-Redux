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

## 刷怪笼生命周期
- `PaperDungeonSpawnerSettings` 将旧版逐世界防拆、防掉落、刷怪蛋交互、刷怪消失率和怪物掉落选项投影为只读配置。
- `PaperDungeonSpawnerListener` 处理带 OTD 持久化标记的刷怪笼及普通刷怪笼生命周期，并识别旧版 `oh_the_dungeons_youll_go` 命名空间标签。
- 刷怪笼光照更新通过 `Consumer<Block>` 注入；平台模块不依赖具体地牢生成器或 NMS。
- Lich/CastleKing 特殊刷怪笼和可选 Boss 提供商不属于此通用监听器，保留给对应生成器/集成模块迁移。
