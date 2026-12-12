# otd-generator-paper

BattleTower 等 OTD 生成器的 Paper/Purpur 执行适配模块。

## 职责
- 将 `otd-generator` 的不可变生成计划转换为 Paper 世界操作。
- 提供生成器专属的世界采样、生物群系分类、主题材质解析、方块、刷怪笼、容器和整塔执行流程。
- 通过注入契约连接配置、刷怪笼标记、战利品和事件能力。
- 通过 `PaperNaturalDungeonSpawnService` 提供旧版等价的自然地牢权重、间距与生物群系排除决策；选中 BattleTower 后由调用方把同一随机数流交给 `PaperBattleTowerGenerationService`。
- 通过 `PaperBattleTowerGenerationService` 提供可由上层自然生成调度器调用的单区块生成入口。

## 依赖边界
- 依赖 `otd-generator` 的纯 Java 规划结果。
- 依赖 `otd-platform-paper` 的通用 Paper 平台能力。
- 不允许 `otd-platform-paper` 反向依赖本模块或具体生成器。
- Paper API 在生产编译中使用 `compileOnly`，由服务端提供。
- 所有 Bukkit 世界、区块、方块、实体、库存和事件操作必须在服务器主线程完成。

自然生成选择服务与 BattleTower 生成服务均由 Bukkit ServicesManager 暴露，但不会自行监听区块生成事件。选择器完整复用旧版权重顺序、Roguelike 间距倍率、世界间距和生物群系排除时点；当前仅 BattleTower 有新执行服务，其他生成器的决策结果由调用方转发至后续迁移模块。旧版 BattleTower 入口仍保持兼容运行。

Java 包根暂沿用 `io.github.ahia010.otd.platform.paper`，以便与已有 Paper 适配 API 保持一致。
