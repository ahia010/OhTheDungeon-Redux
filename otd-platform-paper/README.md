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

## 旧版持久化命名空间兼容
- 旧版正式插件名称 `Oh_the_dungeons_youll_go_Redux` 对应的命名空间为 `oh_the_dungeons_youll_go_redux`；监听器同时读取当前命名空间、该旧正式命名空间及历史手动命名空间 `oh_the_dungeons_youll_go`。
- 兼容范围包含刷怪笼 `decry`、实体 `otd_mob`、普通刷怪笼掉落控制、`lightrule`、区块扫描标记及 Lich/CastleKing 特殊刷怪笼标记。
- 对尚未迁移的新版 Lich/CastleKing 执行器，监听器会识别专用标记、取消错误的普通刷怪/破坏行为并按世界+类型输出一次警告；不会把这些特殊刷怪笼静默降级成原版刷怪笼。特殊 Boss 的实际召唤仍需对应功能模块完成迁移。
