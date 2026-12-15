# OhTheDungeon-Redux 实际开发计划

> 基于代码实际情况制定，按可并行/可独立交付分组。
> 迁移顺序：BattleTower → Roguelike → 其他副本

---

## 代码量实测

| 副本类型 | 文件数 | 行数 | 依赖复杂度 | 硬编码配置 |
|---|---|---|---|---|
| BattleTower | 4 | 635 | 低（自包含） | 怪物类型 switch |
| Roguelike | 149 + 20+ vendored | 大 | 中（AsyncRoguelikeDungeon） | SettingsContainer 预设 |
| Draylar | 3 | 734 | 低（schematic） | LootTable |
| Aether | 3 | 1,078 | 低（legacy port） | 结构组件 |
| AntMan | 3 | ~200 | 低 | 少量 |
| Lich | 22 | ~2000 | 中（TwilightForest port） | 结构组件 |
| Castle | 20+ | ~3000 | 中（CQR port） | 结构组件 |
| Doomlike | 20+ | ~3000 | 中（vendored dldungeons） | 主题/房间 |
| Smoofy/Maze | 40+ | 3,246+ | 高（内部 30+ 类引用） | 房间/装饰/生成器 |
| Custom | 1 | 274 | 低（WorldEdit） | 无（已文件驱动） |

---

## 阶段 0：基础设施（所有副本的前置依赖）

> 必须最先完成，后续所有副本迁移都依赖此阶段产出。

### 0.1 分支 + pom + 包骨架

```
git checkout -b refactor/jdk25-mc262
```

- pom.xml：Paper API 26.3 → 26.2，item-nbt-api compile → provided，删除 paperlib
- 创建新包目录骨架（otd.core / otd.dungeon.maze / otd.dungeon.roguelike / otd.spawn / otd.loot / otd.command 等）
- 不移动文件，只建目录，后续阶段逐步迁移

### 0.2 配置存储层

- `config.yml` 改名（原 global.yml），新增全局字段（generation_rate / min_spacing / furniture / preciousBlocks 等）
- `DungeonContentRegistry` 单例：loadAll() / reload() / get(dungeonName)
- 内容类：`BlockPalette` / `LootTable` / `SpawnerRoomDef` / `ChestLockConfig`
- 复用现有 `YamlConfig`（Gson 序列化），不重写存储层

### 0.3 汉化修复

- `I18n.extractBundledLangs()`：从 jar 提取 lang_*.json 到数据目录
- `save_english()` 改为仅在文件不存在时写入
- `LanguageGUI` 切换后热重载

### 0.4 forge_sandbox 配置格式统一

- `ThemeReader.java`：手写 Tokenizer → `YamlConfiguration`
- `Externalizer.java`：提取 .yml 而非 .cfg
- 17 个 .cfg → .yml 转换（common/classic/desert/...）
- 保留旧格式读取作为迁移兼容

**交付物**：可编译的分支，config.yml + worlds/*.yml + dungeons/*.yml + loots/*.yml + spawners/*.yml 存储层就绪，汉化可用，forge_sandbox 配置 YAML 化。

---

## 阶段 1：BattleTower 迁移（第一个副本）

> 最小自包含副本（635 行 / 4 文件），作为配置系统验证案例。

### 1.1 包迁移

```
otd.dungeon.battletower → otd.dungeon.battletower（不变）
```

- BattleTower.java / TreasureList.java / TowerTypes.java / BlockConst.java
- 改 package 声明 + import 路径

### 1.2 配置外化

- `BattleTower.java` 的 `switch(towerchoice)` 怪物类型映射 → `dungeons/battletower.yml` 的 `mobTypes` 列表
- `TreasureList.java` 的 `ItemStackNode` → `loots/battletower.yml`
- `TowerTypes.java` 的塔类型定义 → `dungeons/battletower.yml` 的 `towerTypes`

### 1.3 中文注释

- 4 个文件全部加中文 Javadoc

**交付物**：BattleTower 配置可离线编辑，编译通过。

---

## 阶段 2：Roguelike 迁移（第二个副本）

> vendored 代码量大（20+ 文件），但 Populator 入口薄（149 行），配置已部分 YAML 驱动。

### 2.1 包迁移

```
otd.populator.RoguelikePopulator → otd.dungeon.roguelike.RoguelikePopulator
otd.addon.com.ohthedungeon.storydungeon.generator.* → otd.dungeon.roguelike.theme.*
```

- storydungeon 的 Valley/Tropic/Tatooine/Slient 生成器迁入 roguelike.theme
- `forge_sandbox.greymerk.roguelike.*` 保持原包名不动（vendored 代码）

### 2.2 配置外化

- `SettingsContainer.house/desert/bunker/...` 静态预设 → `dungeons/roguelike.yml` 的 `themes` 节点
- 每个主题的方块列表 / 怪物列表 / 尺寸概率 → YAML
- `SimpleWorldConfig.Roguelike.Themes` 的布尔开关保留（已 YAML 驱动），但主题内容从 YAML 读取

### 2.3 中文注释

- RoguelikePopulator.java + SettingsContainer.java + DungeonSettings.java 加中文注释
- vendored 的 20+ Theme*.java 不加注释（第三方代码）

**交付物**：Roguelike 主题可离线编辑，编译通过。

---

## 阶段 3：其他副本迁移（可并行）

> 以下副本互不依赖，可并行开发或按优先级串行。

### 3.1 Draylar（734 行 / 3 文件）

- 包迁移：`otd.dungeon.draylar`（不变）
- `LootTable.java` → `loots/draylar.yml`
- `BattleTowerSchematics.java` 的 schematic 路径 → `dungeons/draylar.yml` 的 `schematicSets`
- 中文注释

### 3.2 Aether（1,078 行 / 3 文件）

- 包迁移：`otd.dungeon.aetherlegacy` → `otd.dungeon.aether`
- `ComponentSilverDungeon.java` 的结构组件 → `dungeons/aether.yml`（如可配置）
- 中文注释

### 3.3 AntMan（3 文件 / ~200 行）

- 包迁移：`otd.dungeon.antman`（新建）
- `forge_sandbox.com.someguyssoftware.dungeons2.*` 保持原包名
- 配置外化（如有硬编码）
- 中文注释

### 3.4 Lich（22 文件 / ~2000 行）

- 包迁移：`otd.dungeon.lich`（新建）
- `forge_sandbox.twilightforest.*` 保持原包名
- `LichTowerPopulator.java` + `LichTowerConfig.java` 迁入
- 中文注释

### 3.5 Castle（20+ 文件 / ~3000 行）

- 包迁移：`otd.dungeon.castle`（新建）
- `forge_sandbox.team.cqr.*` 保持原包名
- `CastlePopulator.java` 迁入
- 中文注释

### 3.6 Doomlike（20+ 文件 / ~3000 行）

- 包迁移：`otd.dungeon.doomlike`（新建）
- `forge_sandbox.jaredbgreat.dldungeons.*` 保持原包名
- `DoomlikePopulator.java` 迁入
- 主题/房间配置已在阶段 0 YAML 化
- 中文注释

### 3.7 Smoofy/Maze（40+ 文件 / 3,246+ 行）—— 最后做

- 包迁移：`otd.dungeon.dungeonmaze` → `otd.dungeon.maze`
- `SmoofyDungeon.java` 的 ROOMS/layer/decoration 静态列表 → `dungeons/maze.yml`
- `ChestUtils.java` → 读 `loots/maze.yml`
- `SpawnerUtils.java` → 读 `spawners/maze.yml`
- 40+ 文件中文注释（工作量最大）
- 中文注释

**交付物**：所有副本包迁移完成，配置可离线编辑，编译通过。

---

## 阶段 4：怪物生成系统 + 钥匙系统

> 依赖阶段 0 的 spawners/*.yml 存储层 + 阶段 3 的副本迁移完成。

### 4.1 otd.spawn 包

```
otd/spawn/
├── SpawnerConfig.java     # 从 spawners/<dungeon>.yml 读取
├── MobSource.java         # VANILLA / MYTHIC / ECO
├── MobSpawnService.java   # 统一生成入口
├── MobScaler.java         # 等级/楼层缩放
├── KeyDropService.java    # 钥匙掉落
├── KeyItem.java           # 钥匙物品定义
└── ChestLockConfig.java   # 宝箱锁定配置
```

### 4.2 集成

- `SpawnerListener.spawnerNormalLogic()` 调用 `KeyDropService.onMobSpawn()`
- `ChestUtils.addItemsToChest()` 检查 `ChestLockConfig`
- `ChestLockListener` 拦截 BlockInteractEvent / BlockBreakEvent
- `SpawnerUtils.isXxxAllowed()` 恢复配置读取

### 4.3 配置文件

- `spawners/maze.yml` / `spawners/roguelike.yml` / ... （每种副本一份）
- `dungeons/*.yml` 的 chests 节点扩展 locked / keyRequired / breakableBeforeOpen

**交付物**：怪物生成器可配置，钥匙-宝箱联动可用。

---

## 阶段 5：水下建筑 + 命令优化 + GUI

### 5.1 水下建筑

- `otd.util.UnderwaterPlacement` 工具类
- `dungeons/*.yml` 的 placement.underwater 配置
- Later 任务触发水流动

### 5.2 /otd_place 命令优化

- 扩展 world / x / z 参数
- 精确模式绕过冷却/距离/两步确认
- TabComplete 增强

### 5.3 GUI 修复 + 完善

- `WorldEditor` 自动创建缺失的 SimpleWorldConfig
- `DungeonSpawnSetting` 重构（全局 distance + 每副本独立 distance）
- `DungeonTypeToggle` 新增页面
- `ConfigMenu` 新增页面（全局配置 GUI）
- 所有 GUI 保存加 try-catch

### 5.4 距离/权重重构

- `DungeonPopulator` 两阶段选择（generation_rate + 权重）
- `SimpleWorldConfig` 新增 `dungeon_distances` Map
- `min_spacing` 最小间距强制

**交付物**：水下建筑可用，测试命令可用，GUI 修复完成。

---

## 阶段 6：清理 + 中文注释补齐

### 6.1 过时 API 清理

- `block.getState()` → `block.getState(CreatureSpawner.class)`（10 处）
- `EntityType.PIGZOMBIE` → `ZOMBIFIED_PIGLIN`
- `MobListener.openBook` 新签名
- 删除 `SpawnerOpt.java` 死代码
- 删除 `SpawnerApi.SpawnerHandler` 空 stub

### 6.2 逻辑 Bug 修复

- `ChestPopulator:55` 守卫反转
- `ChestUtils:249` inv.clear() 取消注释
- `ChestUtils:199,222,259` addItem 返回值处理
- `LootNode` 构造函数参数顺序
- `SpawnerDecryAPI` NamespacedKey 线程安全

### 6.3 重复代码消除

- 7 个 `Spawner_Later` 坐标计算提取到 `Later` 基类
- `ChestUtils` 4 个重载统一
- `SimpleWorldConfig` 9 个 inner class 提取公共基类

### 6.4 中文注释补齐

- 所有阶段 1-5 未加注释的文件补齐
- 配置 YAML 文件头部中文注释

### 6.5 dungeons2 JSON → YAML

- `DungeonConfigLoader.java` Gson → YamlConfiguration
- 6 个 JSON 文件 → YAML

**交付物**：`mvn clean package` 零错误，全量中文注释，过时 API 清理完成。

---

## 并行度说明

```
阶段 0（基础设施）───────────────────────── 串行，必须最先
    │
    ├─ 阶段 1（BattleTower）────────────── 串行，第二个
    │
    ├─ 阶段 2（Roguelike）──────────────── 串行，第三个
    │
    ├─ 阶段 3（其他副本）──────────────── 可并行
    │   ├─ 3.1 Draylar     ─┐
    │   ├─ 3.2 Aether      ─┤
    │   ├─ 3.3 AntMan      ─┤ 互不依赖
    │   ├─ 3.4 Lich        ─┤ 可并行开发
    │   ├─ 3.5 Castle      ─┤
    │   ├─ 3.6 Doomlike    ─┤
    │   └─ 3.7 Smoofy/Maze ─┘ 最后做（最大）
    │
    ├─ 阶段 4（怪物+钥匙）────────────── 依赖阶段 3
    │
    ├─ 阶段 5（水下+命令+GUI）────────── 依赖阶段 0+3
    │
    └─ 阶段 6（清理+注释）────────────── 最后收尾
```

## 重点优先级

| 优先级 | 内容 | 理由 |
|---|---|---|
| P0 | 阶段 0 基础设施 | 所有后续工作的前置依赖 |
| P1 | 阶段 1 BattleTower | 最小副本，验证配置系统 |
| P1 | 阶段 2 Roguelike | 用户最关注的副本类型 |
| P2 | 阶段 3.1 Draylar | 小巧快速完成 |
| P2 | 阶段 3.7 Smoofy/Maze | 最大最复杂，放最后 |
| P3 | 阶段 4 怪物+钥匙 | 新功能，依赖副本迁移完成 |
| P3 | 阶段 5 水下+命令+GUI | 用户体验优化 |
| P4 | 阶段 6 清理+注释 | 收尾工作 |

