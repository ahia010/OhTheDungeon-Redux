# otd-generator-paper

BattleTower 等 OTD 生成器的 Paper/Purpur 执行适配模块。

## 职责
- 将 `otd-generator` 的不可变生成计划转换为 Paper 世界操作。
- 提供生成器专属的世界采样、生物群系分类、主题材质解析、方块、刷怪笼、容器和整塔执行流程。
- 通过注入契约连接配置、刷怪笼标记、战利品和事件能力。
- 通过 `PaperNaturalDungeonSpawnService` 提供统一的自然地牢权重、间距、生物群系排除与执行分发入口。
- 通过 `PaperNaturalDungeonGeneratorRegistry` 管理已迁移执行器；BattleTower 已注册为真实实现，尚未迁移的生成器返回 `UNHANDLED` 和原始决策，供兼容执行器继续处理。
- 通过 `PaperBattleTowerGenerationService` 提供可由上层自然生成调度器调用的单区块生成入口。
- 通过 `PaperNaturalDungeonChunkListener` 在 `ChunkPopulateEvent` LOW 优先级接入自然生成；世界中所有启用的自然生成器都必须有已注册执行器，否则为保护未迁移功能而暂缓该世界的新自然生成。

## 依赖边界
- 依赖 `otd-generator` 的纯 Java 规划结果。
- 依赖 `otd-platform-paper` 的通用 Paper 平台能力。
- 不允许 `otd-platform-paper` 反向依赖本模块或具体生成器。
- Paper API 在生产编译中使用 `compileOnly`，由服务端提供。
- 所有 Bukkit 世界、区块、方块、实体、库存和事件操作必须在服务器主线程完成。

自然生成分发服务、生成器注册表与 BattleTower 执行服务由 Bukkit ServicesManager 暴露；插件组合根还会注册 `PaperNaturalDungeonChunkListener`，接管新插件运行时的区块自然生成入口。选择器完整复用旧版权重顺序、Roguelike 间距倍率、世界间距和生物群系排除时点；当前只有 BattleTower 已注册新执行器，其他候选会以 `UNHANDLED` 状态返回，调用方必须转交旧执行器或对应的迁移模块，不得忽略。注册表由插件组合根创建，并在关闭时清空。

Java 包根暂沿用 `io.github.ahia010.otd.platform.paper`，以便与已有 Paper 适配 API 保持一致。

## BattleTower 刷怪笼光照规则
- `PaperBattleTowerSpawnerLightRuleUpdater` 使用 Paper 的 `SpawnRule` / `SpawnerEntry` API 复刻旧版 `lightrule` 行为，不再依赖 NBT API 或 NMS。
- 规则将天空光照与方块光照允许范围都设为 0–15，并同时更新当前生成实体和所有候选实体。
- 更新候选实体时保留原权重、实体快照与装备数据；执行仍由刷怪笼标记器延迟一个 tick 后在主线程完成。
- `PaperBattleTowerGenerationService` 通过注入的 `BattleTowerGeneratedEventDispatcher` 发布完成通知；生成模块不直接耦合具体事件管理器或旧版 API，兼容桥由 `otd-plugin` 组合根提供。
