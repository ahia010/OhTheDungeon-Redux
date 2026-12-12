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
- 新插件组合根还注册共享 `PaperDungeonSpawnerListener`，使 BattleTower 写入的 OTD 标记参与世界配置控制的防拆、防掉落、消失概率与普通怪物掉落规则；旧版区块中缺少 `lightrule` 的 OTD 刷怪笼会通过 Paper 原生更新器修复。
- Lich/CastleKing 特殊刷怪笼、Boss 生成和完整 MobManager 生态尚未迁移，不包含在当前共享监听器承诺范围内。
- 刷怪笼监听器同时兼容旧版正式插件命名空间 `oh_the_dungeons_youll_go_redux` 与早期手动命名空间 `oh_the_dungeons_youll_go`，识别 Lich/CastleKing 专用标记，避免特殊刷怪笼被普通刷怪逻辑误处理；特殊 Boss 的召唤适配尚未迁移。
