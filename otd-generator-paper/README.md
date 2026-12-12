# otd-generator-paper

BattleTower 等 OTD 生成器的 Paper/Purpur 执行适配模块。

## 职责
- 将 `otd-generator` 的不可变生成计划转换为 Paper 世界操作。
- 维护生成器专属的世界采样、主题材质解析、方块、刷怪笼、容器和楼层执行流程。
- 通过注入契约连接配置、刷怪笼标记、战利品和事件能力。

## 依赖边界
- 依赖 `otd-generator` 的纯 Java 规划结果。
- 依赖 `otd-platform-paper` 的通用 Paper 平台能力。
- 不允许 `otd-platform-paper` 反向依赖本模块或具体生成器。
- Paper API 在生产编译中使用 `compileOnly`，由服务端提供。
- 所有 Bukkit 世界、区块、方块、实体、库存和事件操作必须在服务器主线程完成。

当前 BattleTower 执行器尚需由插件组合根注入世界配置、刷怪笼标记、战利品和事件实现，并接入区块生成入口；本模块不宣称已替代旧版运行时。

Java 包根暂沿用 `io.github.ahia010.otd.platform.paper`，以便与已有 Paper 适配 API 保持一致。
