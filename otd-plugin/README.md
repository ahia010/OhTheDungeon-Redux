# otd-plugin

The composition root and distributable Paper plugin bootstrap.

## Owns
- Plugin descriptor and entry point.
- Construction and lifecycle wiring for required modules.
- Runtime ownership and shutdown order.
- Packaging of required OTD project modules into one plugin JAR.

## Rules
- It may depend on all required OTD modules; lower-level modules must not depend on this module.
- Keep feature behavior in its owning module, not in the plugin entry point.
- Paper API is supplied by the server and remains `compileOnly`.
- Optional integrations are separate artifacts and are not bundled into the main JAR.

Package root: `io.github.ahia010.otd.plugin`.

## 旧版事件兼容
- 插件组合根提供与旧版二进制签名一致的 `otd.api.event.ChestEvent` 和 `otd.world.DungeonType` 兼容类。
- BattleTower 容器完成战利品填充后，先同步发布新平台事件，再同步发布旧版 `ChestEvent(BattleTower, "", location)`，让依赖旧事件的外部监听器继续工作。
- 兼容类由可分发插件 JAR 提供；不把旧版主程序依赖反向引入领域模块。
- BattleTower 完成结构放置后，兼容桥还会同步派发旧版 `otd.api.event.DungeonGeneratedEvent`（类型 `BattleTower`、原始中心坐标、3×3 受影响区块和空自定义名），维持旧版 `on_dungeon_placed` 脚本与外部监听器的事件时点。
