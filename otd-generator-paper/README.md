# otd-generator-paper

BattleTower 等 OTD 生成器的 Paper/Purpur 执行适配模块。

## 职责
- 将 `otd-generator` 的不可变生成计划转换为 Paper 世界操作。
- 提供生成器专属的世界采样、生物群系分类、主题材质解析、方块、刷怪笼、容器和整塔执行流程。
- 通过注入契约连接配置、刷怪笼标记、战利品和事件能力。
- 通过 `PaperBattleTowerGenerationService` 提供可由上层自然生成调度器调用的单区块生成入口。

## 依赖边界
- 依赖 `otd-generator` 的纯 Java 规划结果。
- 依赖 `otd-platform-paper` 的通用 Paper 平台能力。
- 不允许 `otd-platform-paper` 反向依赖本模块或具体生成器。
- Paper API 在生产编译中使用 `compileOnly`，由服务端提供。
- 所有 Bukkit 世界、区块、方块、实体、库存和事件操作必须在服务器主线程完成。

该入口由 Bukkit ServicesManager 暴露，但不会自行监听区块生成事件或绕过自然生成权重/间距调度器。现有通用自然生成选择器接入完成前，旧版 BattleTower 入口仍保持兼容运行。

Java 包根暂沿用 `io.github.ahia010.otd.platform.paper`，以便与已有 Paper 适配 API 保持一致。
