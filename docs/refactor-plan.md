# OhTheDungeon-Redux 重构方案（具体版）

> 目标：从原版分支新建分支 `refactor/jdk25-mc262`，按功能分类重组代码、升级 JDK25 + MC26.2、精简依赖、
> 配置全部持久化可离线编辑、怪物生成器可配置可扩展、海洋群系水下建筑、指定类型测试命令、全量中文注释。

---

## 0. 现状诊断（重构依据）

| 现状问题 | 证据 |
|---|---|
| 包结构混乱 | `otd.dungeon.dungeonmaze` 60 个文件混放；`otd.addon.com.ohthedungeon.storydungeon` 是 vendored 旧代码；`otd.lib`、`otd.forge_sandbox` 内嵌第三方代码 |
| 配置无持久化 | `SmoofyDungeon.java` 中房间/装饰/生成器全部硬编码在 Java 里；`SpawnerUtils.isXxxAllowed()` 全部硬编码 `return true`（原配置读取被注释掉） |
| 依赖过重 | pom 里 Mythic-Dist / eco / EcoMobs / worldedit / bluemap / squaremap / PlaceholderAPI / Vault / item-nbt-api / paperlib / nashorn 共 12 个外部依赖，其中多个本应只是软依赖 |
| 版本 | pom 已是 JDK 25，但 Paper API 是 26.3，需锁定 26.2 |
| 命令 | `/otd_place <type>` 已有类型参数，但受冷却/距离/自然生成开关限制，无法精确指定坐标与主题做测试 |
| 注释 | 全英文 Javadoc，无中文 |

---

## 1. 代码按功能分类重组 + JDK25/MC26.2 + 依赖精简

### 1.1 新包结构（`otd` 根包下）

```
otd/
├── core/            # Main.java（生命周期、监听器/命令注册）
├── config/          # WorldConfig / SimpleWorldConfig / storage/（持久化层）
├── dungeon/         # 各副本实现，按类型分子包
│   ├── roguelike/   # RoguelikePopulator + 主题
│   ├── doomlike/
│   ├── battletower/ # BattleTower.java, TreasureList.java
│   ├── maze/        # 原 dungeonmaze（房间/层/装饰/生成器房间）
│   ├── draylar/     #  schematic 版
│   ├── aether/
│   ├── lich/
│   ├── antman/
│   ├── castle/
│   └── custom/      # SchematicLoader 迁入
├── populator/       # IPopulator + DungeonPopulator（加权随机调度）
├── spawn/           # 【新】怪物生成服务（见第 3 节）
├── loot/            # 【新】奖励/战利品系统（见第 2 节）
├── world/           # DungeonWorld / ChunkList / DungeonTask / DungeonType
├── command/         # 7 个命令类 + 新测试命令
├── gui/             # 20 个 GUI 类
├── listener/       # SpawnerListener / MobListener / SpawnerOpt
├── integration/    # MythicMobs / EcoBosses / WorldEdit / BlueMap / squaremap / PlaceholderAPI
├── script/         # JSEngine / JSLoader（保留）
├── util/           # RandomCollection / OTDLoottables / ColorUtil 等
└── api/            # MobManager / SpawnerManager / event/*（对外 API 不变）
```

**迁移映射（旧 → 新）**：
- `otd.dungeon.dungeonmaze.*` → `otd.dungeon.maze.*`
- `otd.dungeon.battletower.*` → `otd.dungeon.battletower.*`（不变）
- `otd.dungeon.draylar.*` → `otd.dungeon.draylar.*`（不变）
- `otd.dungeon.aetherlegacy.*` → `otd.dungeon.aether.*`
- `otd.struct.SchematicLoader` → `otd.dungeon.custom.SchematicLoader`
- `otd.commands.*` → `otd.command.*`
- `otd.redux.util.*` → `otd.util.*`（ChatManager/ConsoleManager/MenuHelper）
- `otd.addon.com.ohthedungeon.storydungeon.*` → 删除或迁入 `otd.dungeon.story/`（story dungeon 主题生成器 Valley/Tropic/Tatooine/Slient 迁入 `otd.dungeon.roguelike.theme.*`）
- `otd.forge_sandbox.*`、`otd.lib.*` 保持原包名不动（第三方移植代码，避免大规模改 import）

### 1.2 pom.xml 改动

```xml
<properties>
    <paper.version>26.2.build.112-stable</paper.version>  <!-- 26.3 → 26.2 -->
    <java.version>25</java.version>                        <!-- 已是 25，保留 -->
</properties>
```

依赖处理：

| 依赖 | 当前 scope | 处理 | 理由 |
|---|---|---|---|
| `paper-api` | provided | 保留，版本锁 26.2 | 核心 |
| `VaultAPI` | provided | 不变 | 软依赖，服务器扫到包即用 |
| `item-nbt-api` | **compile** | **改为 provided** | 仅被 `JsonToNBT` 使用（vendored roguelike 代码），Paper API 无 JSON→NBT 原生解析器，**不可删除**；改 provided 避免打包进 jar |
| `PlaceholderAPI` | provided | 不变 | 软依赖 |
| `Mythic-Dist` | provided | 不变 | 软依赖，`MythicMobsImpl` 已有 Class.forName 探测 + API 接口调用 |
| `eco` | provided | 不变 | EcoMobs 核心库，EcoMobs 传递依赖 |
| `EcoMobs` | provided | 不变 | EcoBosses 已合并进 EcoMobs，代码已用 `com.willfp.ecomobs` API |
| `worldedit-bukkit` | provided | 不变 | 仅 SchematicLoader 用 |
| `paperlib` | **compile** | **删除** | 全项目无 import `io.papermc.paper.lib`，AsyncWorldEditor 用自定义 ZoneWorld 内存缓冲实现异步，paperlib 是死代码 |
| `nashorn-core` | compile | 保留 | JDK 25 无内置 Nashorn，脚本功能需要 |
| `bstats` | compile | 保留 | 统计 |
| `bluemap-api` | provided | 不变 | 软依赖 |
| `squaremap-api` | provided | 不变 | 软依赖 |

> **说明**：所有 `provided` scope 依赖在编译期可用，运行时由服务器提供。`MythicMobsImpl`/`EcoBossesImpl` 虽用 `Class.forName` 探测插件是否安装，但实际调用走 API 接口（非反射），可读性良好，保持现状即可。

plugin.yml 同步：`softdepend` 保留 WorldEdit/Vault/PlaceholderAPI/MythicMobs/Boss/EcoMobs/BlueMap/squaremap。

### 1.3 编译验证

```
mvn clean package -DskipTests
```
要求零编译错误；`get_errors` 逐文件校验。

---

## 2. 配置持久化（离线可编辑）

### 2.1 数据目录结构（运行时 `plugins/OhTheDungeon-Redux/`）

```
plugins/OhTheDungeon-Redux/
├── config.yml                 # 全局（WorldConfig 现有字段）
├── worlds/<世界名>.yml        # 每世界（SimpleWorldConfig 现有字段）
├── dungeons/                  # 【新】副本内容定义
│   ├── maze.yml               # 房间/层/装饰/生成器房间/宝箱
│   ├── roguelike.yml          # 主题、方块、掉落
│   ├── battletower.yml
│   ├── draylar.yml
│   ├── aether.yml
│   ├── lich.yml
│   ├── antman.yml
│   └── castle.yml
├── spawners/                  # 【新】怪物生成器配置（见第 3 节）
│   └── <副本名>.yml
└── loots/                     # 【新】奖励表
    └── <副本名>.yml
```

### 2.2 内容定义格式示例（`dungeons/maze.yml`）

```yaml
# 迷宫副本内容定义 —— 可离线直接编辑
dungeon: maze
version: 1

# 环境方块（墙体/地面/天花板等）
blocks:
  wall: [STONE_BRICKS, MOSSY_STONE_BRICKS, CRACKED_STONE_BRICKS]
  floor: [STONE_BRICKS, COBBLESTONE]
  ceiling: [STONE_BRICKS]
  decoration:
    torch: {chance: 0.3, materials: [TORCH, REDSTONE_TORCH]}
    lantern: {chance: 0.1, materials: [LANTERN]}

# 宝箱奖励项
chests:
  - {id: treasure, chance: 0.5, lootTable: loots/maze.yml#treasure}
  - {id: equipment, chance: 0.3, lootTable: loots/maze.yml#equipment}

# 生成器房间
spawnerRooms:
  creeper:
    enabled: true
    coreBlock: NETHER_BRICK
    spawner: CREEPER
    minDistanceFromSpawn: 12
  bossInsane:
    enabled: true
    coreSpawners: [GHAST, ZOMBIE, ZOMBIFIED_PIGLIN, SKELETON]
    rewardChests: 2
```

### 2.3 Java 侧实现

- 新增 `otd.config.content.DungeonContentRegistry`（单例）：
  - `loadAll()`：启动时扫描 `dungeons/*.yml`、`loots/*.yml`，用现有 `YamlConfig`（Gson 序列化）反序列化为强类型对象
  - `reload()`：`/otd_reload` 时重载
- 新增内容类（放 `otd.config.content`）：
  - `BlockPalette`（方块列表 + 随机取方块）
  - `LootTable`（复用现有 `LootNode`：item/material/chance/amount/minAmount）
  - `SpawnerRoomDef`（生成器房间定义）
- 改造点：
  - `SmoofyDungeon.java` 的静态 `ROOMS/layer/decoration` 列表改为从 `DungeonContentRegistry.get("maze")` 读取
  - `ChestUtils.addCustomLoots()` 改为读 `loots/<dungeon>.yml`
  - `SpawnerUtils.isXxxAllowed(world)` 恢复被注释的配置读取，改为查 `spawners/<dungeon>.yml` 的 `enabled` 字段
- 现有 `WorldConfig`/`SimpleWorldConfig` 的 YAML 持久化机制（`YamlConfig` + Gson）**保留复用**，不重写存储层，只把"内容"从 Java 常量搬到 YAML。

---

## 3. 怪物生成器配置存储 + MythicMobs/EcoMobs + 等级/楼层参数

### 3.1 新包 `otd.spawn`

```
otd/spawn/
├── SpawnerConfig.java     # 生成器配置（强类型，对应 spawners/<dungeon>.yml）
├── MobSource.java         # 枚举：VANILLA / MYTHIC / ECO
├── MobSpawnService.java   # 统一生成入口
└── MobScaler.java         # 等级/楼层参数缩放
```

### 3.2 `spawners/maze.yml` 示例

```yaml
dungeon: maze
version: 1

spawners:
  creeper:
    source: VANILLA            # VANILLA / MYTHIC / ECO
    mythicId: ""              # source=MYTHIC 时填 MythicMobs ID，如 "OTD_Creeper"
    ecoId: ""                 # source=ECO 时填 EcoMobs ID
    levelBase: 1              # 基础等级
    levelPerFloor: 1          # 每层 +N 级
    count: 4                  # 生成数量
    countPerFloor: 1          # 每层 +N 只
    healthScale: 1.0          # 血量倍率基数
    healthPerLevel: 0.15      # 每级 +15% 血量
    damageScale: 1.0
    damagePerLevel: 0.10      # 每级 +10% 伤害
    floorRange: [1, 7]        # 出现的楼层范围
```

### 3.3 生成流程（MobSpawnService）

```
生成器房间触发
  → SpawnerConfig 读 spawners/<dungeon>.yml
  → source 路由：
      VANILLA  → SpawnerUtils.createSpawner(block, EntityType)（现有逻辑）
      MYTHIC   → integration.MythicMobsImpl.spawnCustom(loc, mythicId)
      ECO      → integration.EcoBossesImpl.spawn(loc, ecoId)   # EcoBosses 已并入 EcoMobs，走 com.willfp.ecomobs API
  → MobScaler.scale(config, floor, level)：
      level   = config.levelBase + floor * config.levelPerFloor
      health  = base * (1 + (level-1) * config.healthPerLevel)
      damage  = base * (1 + (level-1) * config.damagePerLevel)
      count   = config.count + floor * config.countPerFloor
```

- MythicMobs/EcoMobs 走现有 `integration/` 软依赖探测（`MythicMobsImpl.enable()` 已有 Class.forName 机制，`EcoBossesImpl.enable()` 同理），**未安装时自动回退 VANILLA**，不报错。
- `MobScaler` 对 MythicMobs 生成的怪通过 PDC 标记（复用 `MobManager.setOtdMobTag`）后由 `listener/MobListener` 在 spawn 事件里按等级缩放属性。
- EcoMobs 侧：`EcoMob.spawn(loc, SpawnReason.COMMAND)` 生成后同样打 PDC 标记，`MobListener` 统一缩放（血量/伤害），与 MythicMobs 路径一致。

### 3.4 恢复被注释的开关

`SpawnerUtils.isCreeperAllowed/isBlazeAllowed/isZombieAllowed/isSkeletonAllowed/isSpiderAllowed/isPigZombieAllowed/isGhastAllowed` 七个方法：删除 `return true`，改为读 `spawners/<dungeon>.yml` 对应条目的 `enabled`。

---

## 4. 水下建筑选项（不限于海洋群系，水流动用 Later 机制）

### 4.1 配置项（`dungeons/<dungeon>.yml`，不绑定群系）

```yaml
# 水下建筑配置 —— 独立开关，不限于海洋/河流群系
placement:
  underwater:
    enabled: false              # 总开关
    biomes: []                  # 留空 = 所有群系都生效；填群系名则仅这些群系生效
                                # 例: [OCEAN, DEEP_OCEAN, RIVER, BEACH, JUNGLE, ...]
    seaLevelOffset: 0           # 相对海平面的偏移（负数=更深）
    wallMaterial: GLASS         # 水下可见外壳材质
    entranceType: SHAFT        # SHAFT=垂直竖井 / TUNNEL=水平隧道
    waterFlow: true             # 是否触发水流动刷新
```

- 不再用 `WorldParameter.oceanSubmerge` 全局开关，改为**每个副本独立配置**，管理员可精确控制哪些群系、哪种入口、水是否流动。
- 群系列表留空 = 所有群系都尝试水下生成（满足"不一定只会生成在海洋河流"的需求）。

### 4.2 水流动实现（复用项目已有 Later 机制）

你实验遇到的问题是对的：**Populator 阶段放置水方块不会流动**，因为区块还在生成中，水的流体力学不会在区块生成时重新计算。

项目已有 `otd.lib.async.later` 机制（`Spawner_Later`、`Chest_Later` 在建筑生成完成后延迟执行），复用同样模式：

```
1. Populator 阶段：建筑外壳用 WATER 方块填充（ZoneWorld 内存缓冲，不触发流动）
2. 建筑生成完成 → commitDungeon() 提交方块
3. 提交后注册 Later 任务（复用现有 later_task 队列）：
   - 遍历建筑范围内所有 WATER 方块
   - 逐个 setType(WATER, false) + update(true, false) 触发方块更新
   - 或直接调用 Paper API: world.getBlockAt(x,y,z).setType(Material.WATER, false)
4. Later 任务在区块加载后执行（getCriticalLater/getLaterChunks 已有机制）
```

- `waterFlow: false` 时跳过第 3 步，水方块保持静态（适合性能敏感场景）。
- `waterFlow: true` 时触发刷新，水会自然流动填充建筑内部空间。

### 4.3 生成逻辑（`otd.util.UnderwaterPlacement`）

```
1. 读 dungeons/<dungeon>.yml 的 placement.underwater
2. enabled == false → 维持现有地表生成
3. enabled == true：
   a. 判定群系：biomes 列表为空 → 所有群系；否则仅列表内群系
   b. 命中 → 目标高度 = world.getSeaLevel() + seaLevelOffset - 建筑高度/2
   c. 外壳材质替换为 wallMaterial
   d. 入口按 entranceType 生成竖井/隧道
   e. 内部空间填充 WATER 方块（ZoneWorld 缓冲）
   f. 注册 Later 任务触发水流动（若 waterFlow=true）
4. 未命中 → 维持现有地表生成
```

- 海平面取值：Paper `world.getSeaLevel()`（MC26.2 API）。
- 每个副本 Populator 在开头调用 `UnderwaterPlacement.applyIfNeeded(world, chunk, contentConfig)`，其余逻辑不变。

---

## 5. 优化现有 `/otd_place` 命令（不新建命令）

现有 `/otd_place <type>` 已支持类型参数和两步确认，优化方向是**增加坐标/世界/主题参数**，让管理员能精确指定生成位置，无需站在目标位置。

### 5.1 新用法（在现有命令上扩展参数）

```
# 现有用法（不变）：在玩家当前位置生成
/otd_place roguelike house

# 新增用法：指定世界 + 坐标（管理员测试用）
/otd_place roguelike house world 100 200
/otd_place roguelike world 100 200          # 主题随机
/otd_place maze world 100 200
/otd_place battletower world 100 200
/otd_place doomlike world 100 200
/otd_place draylar world 100 200
/otd_place aether world 100 200
/otd_place lich world 100 200
/otd_place antman world 100 200
/otd_place castle world 100 200
/otd_place custom                           # 打开 GUI 选择（不变）
```

### 5.2 参数解析规则

```
args[0] = type          # 副本类型（必填）
args[1] = theme        # 主题（仅 roguelike 可选，不填则随机）
args[2] = world        # 世界名（可选，不填用玩家当前世界）
args[3] = x            # X 坐标（可选，不填用玩家位置）
args[4] = z            # Z 坐标（可选，不填用玩家位置）
```

- 指定 world+x+z 时**绕过**两步确认（管理员精确指令，无需确认）、绕过 `rollCoolDownInSecond` 冷却、绕过 `doNaturalSpawn` 开关与 `ChunkList` 距离规则。
- 未指定坐标时维持现有行为（玩家位置 + 两步确认）。
- TabComplete 增强：
  - args[0]：10 种类型
  - args[1]（type=roguelike 时）：`Theme.values()` 列表（house/desert/bunker/jungle/swamp/mountain/forest/mesa/ice/ruin/rare 等）
  - args[2]：在线玩家有权限的世界名
  - args[3]/args[4]：不补全（自由输入坐标）

### 5.3 实现要点

- `Otd_Place.onCommand()` 开头解析参数：若 args.length >= 3 且 args[2] 是世界名 → 进入"精确模式"，用 `Bukkit.getWorld(args[2])` + `Location(world, x, y, z)` 替代 `p.getLocation()`。
- 精确模式下跳过 `players.contains(p)` 两步确认逻辑，直接生成。
- 主题参数：现有代码 args[1] 已处理 roguelike 主题（`Theme.valueOf(args[1].toUpperCase())`），保持不变。
- 现有 `/otd_place` 的所有分支（doomlike/roguelike/battletower/smoofy/draylar/antman/aether/lich/castle/custom/text）都加上坐标参数支持。

---

## 6. 中文注释规范

所有重构后的文件统一模板：

```java
/**
 * 类用途：<一句话中文说明>。
 * <补充说明：所属模块、依赖关系>
 *
 * @author OTD-Redux
 * @since 26.2
 */
public class Xxx {

    /**
     * 字段用途中文说明
     */
    private int foo;

    /**
     * 方法用途中文说明
     *
     * @param bar 参数说明
     * @return 返回值说明
     */
    public int doSomething(int bar) { ... }
}
```

- 每个类有类级中文 Javadoc（用途 + 模块归属）；
- 每个公开方法有中文 Javadoc（用途 + 参数 + 返回值）；
- 关键逻辑行内中文注释（`// 中文说明`）；
- 配置 YAML 文件头部加中文注释说明各字段含义；
- 保留原英文版权头（GPL），在其后追加中文说明段。

---

## 7. 实施顺序（里程碑）

| 阶段 | 内容 | 产出 |
|---|---|---|
| M1 | git 建分支 `refactor/jdk25-mc262`；pom 改 26.2 + item-nbt-api 改 provided + 删 paperlib | 可编译 |
| M2 | 包迁移（§1.1 映射表批量改 package/import）；编译通过 | 目录成型 |
| M3 | `DungeonContentRegistry` + dungeons/*.yml + loots/*.yml；SmoofyDungeon/ChestUtils 改读配置 | 内容可离线编辑 |
| M4 | `otd.spawn` 包 + spawners/*.yml + MobScaler；SpawnerUtils 开关恢复 | 怪物可配置 |
| M5 | UnderwaterPlacement + dungeons/*.yml 的 placement.underwater 配置 | 水下建筑 |
| M6 | `/otd_place` 扩展坐标/世界/主题参数 + TabComplete 增强 | 测试命令 |
| M7 | 全量中文注释补齐；`mvn clean package` 零错误 | 交付 |

每个里程碑结束跑 `mvn clean package` + `get_errors` 校验，保证分支始终可编译。

---

## 8. 过时方法清理（10 年跨度的技术债）

项目由多个不同项目合并而来，时间跨度 10 年，存在大量过时 API 和未接线入口：

### 8.1 过时 API 替换

| 位置 | 过时写法 | 现代替代 | 说明 |
|---|---|---|---|
| `SpawnerUtils:49-52` | `block.getState()` + `instanceof` + cast | `block.getState(CreatureSpawner.class)` | Bukkit 1.20+ 泛型 getState |
| `SpawnerDecryAPI:82,91` | 同上 | 同上 | 同上 |
| `SpawnerListener:126-127,146-147,166-167,216,394` | 同上 | 同上 | 同上 |
| `Spawner.java:15` | `EntityType.PIGZOMBIE` | `EntityType.ZOMBIFIED_PIGLIN` | 1.11 弃用，`toEntityType` 已返回正确值但枚举名遗留 |
| `SpawnerUtils:125` | `spawner.update(true, false)` | 保留（Paper 仍支持），但标记 `@Deprecated` 注释 | TileEntity 更新走 Paper 内部 API |
| `MobListener:102` | `p.openBook(ItemStack)` | `player.openBook(ItemStack, OpenBookAction)` | 1.20+ 新签名 |
| `MobListener:60-68` | `Material.values()` 扫描 `"SPAWN_EGGS"` | `EntityType` 注册表过滤 | 字符串匹配脆弱 |
| `BlockUtils:26,39` | `EntityType.valueOf(mob.toUpperCase())` | 加 try-catch + 白名单校验 | 未知名直接抛异常 |
| `SpawnerOpt.java` 全文 | `// NO_UCD` 死代码 | **删除** | 未使用，用 `sendBlockChange` 过时 API |
| `SpawnerApi.SpawnerHandler` | 空 stub | **删除或接线** | 从未被调用 |

### 8.2 逻辑 Bug 修复

| 位置 | 问题 | 修复 |
|---|---|---|
| `ChestPopulator:55` | `if (!(floor == AIR))` 守卫反转（仅当地面非空气时放箱子） | 改为 `if (floor == AIR)` |
| `ChestUtils:249` | `inv.clear()` 被注释，箱子填充前不清空 | 取消注释，填充前清空 |
| `ChestUtils:199,222,259` | `inv.addItem(stack)` 返回值被忽略，溢出物品静默丢弃 | 处理返回的 `Map<Integer,ItemStack>`，溢出放入附近箱子或地面 |
| `LootNode` 构造函数 | 参数顺序 `(item, chance, max, min)` 与字段语义 `(min, max)` 相反 | 改为 `(item, chance, min, max)` 或加注释明确 |
| `CreeperSpawnerRoomPopulator:56` | `CHANCE_SPAWNER_ADDITION_EACH_LEVEL` / `CHANCE_CHEST_ADDITION_EACH_LEVEL` 标注 `TODO: Implement this!` 未实现 | 在 M4 怪物生成器配置化时实现：每层增加刷怪笼/宝箱概率 |
| `SpawnerDecryAPI:59-60,63-66,104-107` | 懒加载 `NamespacedKey` 非线程安全 | 改为 `static final` 常量初始化 |
| `BossRoomInsanePopulator:177-179` | `zombie`/`pigzombie`/`skeleton` 局部变量计算但 `blaze`/`ghast` 检查缺失 | 补全 core spawners 检查 |
| `ChestUtils.addCustomLoots(Block,...)` vs `(Chest,...)` | Block 变体不触发 `ChestEvent`，Chest 变体触发 | 统一为 Chest 变体，Block 变体委托调用 |

### 8.3 重复代码消除

| 位置 | 问题 | 修复 |
|---|---|---|
| 7 个 `Spawner_Later` 实现 | 每个重复 `bx = this.bx % 16; if (bx < 0) bx += 16;` 坐标计算 | 提取到 `Later` 基类的 `getBlockX()`/`getBlockZ()` 方法 |
| `ChestUtils` 4 个 `addItemsToChest` 重载 | 逻辑重复 | 统一为一个内部方法 + 参数重载 |
| `SimpleWorldConfig` 9 个副本类型 inner class | 结构几乎相同（biomeExclusions + doNaturalSpawn + builtinLoot + loots） | 提取公共基类 `DungeonTypeConfig`，子类只加特有字段 |

---

## 9. 新功能：试炼秘境钥匙系统（刷怪笼 ↔ 宝箱联动）

> MC 试炼秘境（Trial Chambers）引入的钥匙-宝箱联动设计：刷怪笼刷出的怪物有几率掉落钥匙，钥匙用于开启特定箱子，箱子可配置为锁定（打开前不可破坏）或可破坏。

### 9.1 配置结构（`spawners/<dungeon>.yml` 扩展）

```yaml
dungeon: maze
version: 1

spawners:
  creeper:
    source: VANILLA
    # ... 现有字段 ...
    # 【新】钥匙掉落配置
    keyDrop:
      enabled: true              # 是否掉落钥匙
      chance: 0.3                # 每次刷怪掉落钥匙的概率
      minKeys: 1                 # 最少掉落钥匙数
      maxKeys: 3                 # 最多掉落钥匙数
      keyItem: PAPER             # 钥匙物品材质（可改为自定义物品）
      keyName: "试炼钥匙"         # 钥匙显示名
      keyLore: ["用于开启试炼宝箱"]  # 钥匙描述
      # 刷怪笼类型：RANDOM = 原版随机刷怪 + 可掉落钥匙 / FIXED = 固定刷怪 + 可掉落钥匙
      spawnerMode: RANDOM        # RANDOM / FIXED
      fixedType: CREEPER         # spawnerMode=FIXED 时指定 EntityType

# 【新】宝箱锁定配置（dungeons/<dungeon>.yml 扩展）
chests:
  - {id: treasure, chance: 0.5, lootTable: loots/maze.yml#treasure, locked: true, keyRequired: true}
  - {id: equipment, chance: 0.3, lootTable: loots/maze.yml#equipment, locked: false, keyRequired: false}
  - {id: lockedChest, chance: 0.2, lootTable: loots/maze.yml#rare, locked: true, keyRequired: true, breakableBeforeOpen: false}
```

### 9.2 数据流

```
刷怪笼触发 SpawnerSpawnEvent
  → SpawnerListener.onSpawner()
  → spawnerNormalLogic()
  → 【新】KeyDropService.onMobSpawn(entity, spawnerConfig):
      if (config.keyDrop.enabled && random < config.keyDrop.chance):
          keys = random(minKeys..maxKeys)
          for i in keys:
              dropItemStack(keyItem, keyName, keyLore) at entity location
  → 怪物死亡 EntityDeathEvent
  → 【新】KeyDropService.onMobDeath() — 钥匙已在 spawn 时掉落，无需额外处理

玩家右键箱子 BlockInteractEvent
  → 【新】ChestLockListener.onChestInteract()
  → if (chestConfig.keyRequired && !player.hasKey()):
      sendMessage("需要钥匙才能开启")
      cancel event
  → if (chestConfig.keyRequired && player.hasKey()):
      consume 1 key from player inventory
      open chest (allow loot access)
  → if (!chestConfig.keyRequired):
      open chest normally

玩家破坏箱子 BlockBreakEvent
  → 【新】ChestLockListener.onChestBreak()
  → if (chestConfig.locked && !chestConfig.breakableBeforeOpen && !chest.isOpen()):
      sendMessage("箱子已锁定，无法破坏")
      cancel event
  → if (chestConfig.locked && chestConfig.breakableBeforeOpen):
      allow break (箱子掉落为物品，不含 loot)
  → if (!chestConfig.locked):
      allow break normally
```

### 9.3 实现类（`otd.spawn` + `otd.listener` 扩展）

```
otd/spawn/
├── KeyDropService.java     # 钥匙掉落逻辑（onMobSpawn 调用）
├── KeyItem.java            # 钥匙物品定义（材质/名称/lore/PDC 标记）
└── ChestLockConfig.java    # 宝箱锁定配置（从 dungeons/*.yml 读取）

otd/listener/
├── ChestLockListener.java  # 【新】宝箱交互/破坏监听
└── (现有 SpawnerListener / MobListener 保留)
```

### 9.4 钥匙物品设计

- 钥匙用 PDC 标记 `otd:key_id` = 箱子 ID（如 `"treasure"`），一把钥匙只能开对应 ID 的箱子
- 钥匙可堆叠（最多 64 把），玩家可持有多种钥匙
- `KeyItem` 类封装：材质、显示名、lore、PDC key_id
- 掉落时 `KeyDropService` 创建 `ItemStack` + PDC 标记，调用 `entity.getWorld().dropItemNaturally(loc, keyStack)`

### 9.5 刷怪笼模式（RANDOM / FIXED）

| 模式 | 行为 | 用途 |
|---|---|---|
| `RANDOM` | 刷怪笼用原版随机刷怪（`setSpawnedType` 不固定），怪物死亡时按 `keyDrop.chance` 掉落钥匙 | 试炼秘境风格：不确定怪物类型，但都有几率掉钥匙 |
| `FIXED` | 刷怪笼固定刷 `fixedType` 指定的怪物，怪物死亡时按 `keyDrop.chance` 掉落钥匙 | 固定挑战：管理员指定怪物类型，测试用 |

- `RANDOM` 模式：现有 `Spawner_Later` 逻辑不变（`setSpawnedType(type)` 仍设一个默认类型，但 `SpawnerListener` 不强制）
- `FIXED` 模式：`Spawner_Later` 强制 `setSpawnedType(config.fixedType)`，不允许随机
- 两种模式都支持 `keyDrop.enabled` 控制是否掉钥匙

### 9.6 与现有系统的集成

- `SpawnerListener.spawnerNormalLogic()` 在 `MobManager.setOtdMobTag(entity)` 之后调用 `KeyDropService.onMobSpawn(entity, spawnerConfig)`
- `ChestUtils.addItemsToChest()` 填充 loot 之前检查 `ChestLockConfig`，若 `keyRequired=true` 则箱子初始为锁定状态（PDC 标记 `otd:locked` = true）
- `ChestLockListener` 拦截 `BlockInteractEvent`（右键箱子）和 `BlockBreakEvent`（破坏箱子）
- 现有 `ChestEvent` 保留，钥匙开箱后正常触发
- 配置热重载：`/otd_reload` 重载 `spawners/*.yml` + `dungeons/*.yml` 的 keyDrop/chest 锁定字段

### 9.7 里程碑更新

| 阶段 | 内容 |
|---|---|
| M4 | `otd.spawn` 包 + spawners/*.yml + MobScaler + **KeyDropService + KeyItem + ChestLockConfig** |
| M5 | UnderwaterPlacement + **ChestLockListener** + 宝箱锁定交互 |


---

## 10. GUI 配置修复 + 汉化修复 + 配置结构重构

### 10.1 汉化系统修复

**问题根因**：`I18n.init()` 从 `Main.instance.getDataFolder()`（即 `plugins/OhTheDungeon-Redux/`）读取语言文件，但 `save_english()` 只把英文默认值写入 `plugins/OhTheDungeon-Redux/lang/lang_en.json`。jar 包内 `src/main/resources/lang/lang_zh-CN.json` 等文件**从未被提取到数据目录**，所以选中文后找不到文件，回退到英文默认值。

**修复方案**：

```
I18n.init() 流程改为：
1. 确保 plugins/OhTheDungeon-Redux/lang/ 目录存在
2. 遍历 jar 内 resources/lang/ 下所有 lang_*.json：
   - 若数据目录中不存在对应文件 → 从 jar 提取复制过去
   - 若已存在 → 跳过（不覆盖用户自定义翻译）
3. save_english() 仅在 lang_en.json 不存在时写入默认值（不再每次覆盖）
4. 按 WorldConfig.wc.language 读取对应文件
5. check_update() 迁移旧版本语言字段
```

- 新增 `I18n.extractBundledLangs()`：用 `Main.instance.getResource("lang/lang_" + lang + ".json")` 逐个提取
- `save_english()` 改为 `if (!file.exists()) { write defaults }`（不覆盖已有翻译）
- `LanguageGUI` 切换语言后调用 `I18n.init()` 重新加载，无需重启

### 10.2 配置文件结构重构

**问题**：`global.yml` 命名不直观，且全局配置项太少（furniture/preciousBlocks/rogueSpawners/disableAPI/noMobChanges/map markers/rollCoolDown/dice 等均无 GUI 入口，只能手动编辑 YAML）。

**重构方案**：

```
plugins/OhTheDungeon-Redux/
├── config.yml                 # 原 global.yml 改名（全局配置）
├── worlds/<世界名>.yml        # 每世界配置（保留）
├── dungeons/                  # 副本内容定义
├── spawners/                  # 怪物生成器
└── loots/                     # 奖励表
```

**config.yml 新增字段**（原 WorldConfig 缺失的 GUI 入口）：

```yaml
# 全局配置 —— config.yml
version: 14
language: en
chat_prefix: "&8[&2OTD-&eREDUX&8] &8| "

# 方块保护
furniture: true           # 保护副本内家具不被破坏
preciousBlocks: true     # 保护珍贵方块
rogueSpawners: true       # 允许 rogue 刷怪笼

# 怪物行为
disableAPI: false         # 禁用外部 API 怪物
noMobChanges: false       # 禁止修改怪物属性

# 地图标记
enable_bluemap_markers: false
enable_squaremap_markers: false

# 主题地图 ID（-1 = 随机）
map_house: -1
map_desert: -1
# ... 其余 map_* 同

# 骰子设置
rollCoolDownInSecond: 11
rollRange: 15
diceUUID: "afbe4c67-..."
diceTexture: "eyJ0ZXh0..."

# 副本世界
dungeon_world:
  # ... 现有 DungeonWorldConfig 字段
```

**新增 GUI 页面**：`ConfigMenu`（主菜单新增入口），分页编辑以上所有全局字段：
- 方块保护开关（3 个按钮）
- 怪物行为开关（2 个按钮）
- 地图标记开关（2 个按钮）
- 骰子设置（冷却/范围/UUID/贴图）
- 语言切换（复用 LanguageGUI）

### 10.3 距离/权重配置重构

**问题**：
- `distance` 是每世界单值，用作区块网格模数（`(chunkX + xrand) % distance == 0`），不是"两个地牢之间的距离"
- 权重是相对概率（`RandomCollection` 累积 TreeMap），高权重 = 更可能被选中，但用户期望"高权重 = 高生成概率"
- 无法为每种副本类型单独设置距离

**重构方案**：

#### 10.3.1 权重 → 生成概率

`DungeonPopulator` 改为两阶段选择：

```
阶段 1：决定本区块是否生成地牢
  → 生成概率 = baseRate（config.yml 新增，默认 0.3 = 30% 区块有机会）
  → random < baseRate 才进入阶段 2

阶段 2：从已启用副本中选哪种
  → 现有 RandomCollection 权重选择（权重高 = 概率高）
  → 权重归一化：weight / sum(all weights) = 该类型被选中的概率
```

- `config.yml` 新增 `generation_rate: 0.3`（每区块生成地牢的基础概率）
- `SimpleWorldConfig` 保留 `*_weight`（相对概率），GUI 显示为"生成概率占比"

#### 10.3.2 距离 → 副本间距

`SimpleWorldConfig` 的 `distance` 改为**每副本类型独立**：

```yaml
# worlds/<世界名>.yml
distance: 62              # 全局默认间距（区块数）
dungeon_distances:        # 每种副本的独立间距（可选，不填用全局）
  roguelike: 50
  doomlike: 80
  battletower: 40
  smoofy: 60
  draylar: 70
  antman: 55
  aether: 90
  lich: 45
  castle: 75
```

- `DungeonPopulator` 选中副本类型后，用 `dungeon_distances.get(type)` 替代 `swc.distance`
- 间距含义：两个同类型地牢之间的平均区块距离（值越小越密集）
- GUI `DungeonSpawnSetting` 改为：全局 distance + 每种副本的独立 distance 输入框

#### 10.3.3 最小间距强制

新增 `min_spacing: 10`（config.yml），防止两个地牢生成在过近的位置：

```
生成前检查：目标区块周围 min_spacing 区块内是否已有地牢（查 DungeonLog）
  → 有 → 跳过本次生成
  → 无 → 正常生成
```

### 10.4 GUI 修复

**问题**：`WorldEditor` 讲台（lectern）创建地牢异常。

**排查方向**：
- `WorldEditor` slot 30 右键打开帮助 URL，左键打开 `WorldParameter` GUI
- `DungeonSpawnSetting` 编辑权重/距离时可能触发 `WorldConfig.actualSave()` 异常
- `WorldSpawnerManager` 编辑刷怪笼参数时可能 NPE（`WorldConfig.wc.dict` 未包含当前世界）

**修复**：
- `WorldEditor` 打开时检查 `WorldConfig.wc.dict.containsKey(world.getName())`，不存在则自动创建 `SimpleWorldConfig` 条目
- 所有 GUI 保存操作加 try-catch，异常时提示用户而非崩溃
- `DungeonSpawnSetting` 权重输入范围限制 0-100，距离限制 10-200

### 10.5 每世界配置完善

**问题**：每世界配置项不够完善，缺少副本类型开关的集中管理。

**完善方案**：

`WorldEditor` 新增 `DungeonTypeToggle` 页面（slot 31）：

```
┌─────────────────────────────┐
│  副本类型开关（集中管理）      │
│                             │
│  [Roguelike] [Doomlike]     │
│  [BattleTower] [Smoofy]     │
│  [Draylar] [AntMan]         │
│  [Aether] [Lich] [Castle]   │
│  [Custom]                   │
│                             │
│  全局距离: [62]              │
│  生成概率: [30%]             │
│  最小间距: [10]              │
│                             │
│  [Back]                     │
└─────────────────────────────┘
```

- 一键开关所有副本类型（全开/全关）
- 集中编辑全局 distance / generation_rate / min_spacing
- 每种副本点击进入对应配置页（RoguelikeConfig / SmoofyConfig 等）

### 10.6 里程碑更新

| 阶段 | 内容 |
|---|---|
| M3 | `DungeonContentRegistry` + dungeons/*.yml + loots/*.yml + **config.yml 改名 + 新增全局字段 + ConfigMenu GUI** |
| M3.5 | **I18n 修复：extractBundledLangs + save_english 不覆盖 + LanguageGUI 热重载** |
| M6 | `/otd_place` 扩展 + **DungeonPopulator 两阶段选择 + 每副本独立 distance + min_spacing** + **DungeonSpawnSetting GUI 重构 + DungeonTypeToggle** |


---

## 11. forge_sandbox 配置格式统一（.cfg + JSON → YAML）

### 11.1 现状

`forge_sandbox` 下存在两套不统一的配置格式：

| 格式 | 位置 | 解析器 | 用途 | 文件数 |
|---|---|---|---|---|
| `.cfg`（自定义文本） | `forge_sandbox/jaredbgreat/dldungeons/res/themes/` | `ThemeReader` + 手写 `Tokenizer` | Doomlike Dungeons 主题/宝箱/方块配置 | 17 |
| `.json`（标准 JSON） | `dungeons2/` | `DungeonConfigLoader` + Gson | Dungeons2/DungeonsEngine 副本配置 | 6 |

两套格式都由 `Externalizer.java` 从 jar 提取到 `plugins/OhTheDungeon-Redux/forge_sandbox/` 下供用户离线编辑，但格式不统一、解析器不统一、注释支持不一致。

### 11.2 统一为 YAML

**选择 YAML 的理由**：
- 项目已全面使用 YAML（config.yml、worlds/*.yml、dungeons/*.yml、loots/*.yml、spawners/*.yml），Bukkit 内置 `YamlConfiguration` 无需额外依赖
- YAML 支持注释（JSON 不支持），比 .cfg 自定义格式更可读、更不易出错
- .cfg 的 `key = value` 格式本质就是 YAML 的子集，迁移成本低
- 统一后所有配置文件格式一致，降低维护成本

### 11.3 迁移方案

#### 11.3.1 .cfg → YAML（Doomlike Dungeons 主题）

`common.cfg` 迁移为 `common.yml`：

```yaml
# Doomlike Dungeons 主题配置 —— common
# 可离线编辑，修改后重启或 /otd_reload 生效

# 适用群系类型（FOREST, PLAINS, MOUNTAIN, HILLS, SWAMP, WATER, DESERT, FROZEN, JUNGLE, WASTELAND, NETHER, END, MUSHROOM, MAGICAL）
biomes: [FOREST, PLAINS, MOUNTAINS, HILLS, DESERT, FROZEN, WASTELAND]
# 排除群系
notInBiomes: [NETHER, END, MESA, SWAMP]

# 副本类型（用于 API 分配怪物）
type: DUNGEON

# 维度白名单（ALL 或维度 ID 列表）
dimensionWhitelist: ALL

# 高度范围
minY: 25
maxY: 50

# 宝箱文件名（相对于 themes 目录）
chestsFile: chests.yml

# 尺寸概率（tiny, small, medium, large, huge）
sizes: [2, 5, 10, 5, 1]

# 风格元素（none, few, some, plenty, heaps, always）
outside:  [25, 0, 0, 0, 0, 0]
liquids:  [1, 30, 50, 20, 10, 0]
subrooms: [5, 20, 50, 45, 5, 0]
islands:  [5, 50, 10, 50, 20, 0]
pillars:  [5, 30, 60, 40, 20, 0]
fences:   [5, 15, 30, 75, 25, 0]
symmetry: [5, 15, 30, 75, 25, 0]
variability: [5, 10, 25, 75, 50, 25]
degeneracy: [50, 5, 15, 50, 10, 0]
complexity: [5, 10, 25, 75, 15, 0]
verticle: [5, 10, 25, 20, 10, 0]
entrances: [2, 5, 25, 50, 15, 3]
naturals: [5, 10, 25, 10, 15, 5]

# 方块列表
walls: [minecraft:stone_bricks, minecraft:cobblestone, minecraft:cracked_stone_bricks]
floors: [minecraft:stone_bricks, minecraft:cobblestone, minecraft:cracked_stone_bricks, minecraft:dirt, minecraft:stone]
ceilings: [minecraft:stone_bricks, minecraft:cobblestone, minecraft:cracked_stone_bricks, minecraft:oak_planks, minecraft:stone_slab]
fencing: [minecraft:cobblestone_wall]
liquid: [minecraft:water, minecraft:lava]
pillarBlock: [minecraft:stone_bricks, minecraft:cracked_stone_bricks, minecraft:sandstone, minecraft:oak_planks, minecraft:stone_slab, minecraft:polished_andesite, minecraft:polished_diorite, minecraft:granite]
caveblock: [minecraft:stone]

# 怪物列表
commonMobs: [minecraft:zombie, minecraft:skeleton, minecraft:spider]
hardMobs: [minecraft:creeper, minecraft:enderman, minecraft:cave_spider]
bruteMobs: [minecraft:witch]
eliteMobs: []
bossMobs: []
```

`chests.cfg` 迁移为 `chests.yml`：

```yaml
# Doomlike Dungeons 宝箱配置 —— chests
# 每行：type, level, modid.name, minAmount, maxAmount
# type: gear / heal / loot
# level: 1-8（守卫难度）

loots:
  - {type: gear, level: 1, item: minecraft:stone_sword, min: 1, max: 1}
  - {type: gear, level: 1, item: minecraft:leather_helmet, min: 1, max: 1}
  - {type: gear, level: 1, item: minecraft:arrow, min: 4, max: 12}
  - {type: gear, level: 2, item: minecraft:iron_sword, min: 1, max: 1}
  # ... 其余条目
```

#### 11.3.2 JSON → YAML（Dungeons2 配置）

`dungeons2/dungeons/config/default.json` 等迁移为 `.yml`，用 `YamlConfiguration` 替代 Gson 解析。

#### 11.3.3 解析器统一

- `ThemeReader.java`：删除手写 `Tokenizer`，改用 `YamlConfiguration.loadConfiguration(file)`
- `DungeonConfigLoader.java`：Gson → `YamlConfiguration`
- `Externalizer.java`：提取 `.yml` 而非 `.cfg`/`.json`
- 保留旧格式读取作为迁移兼容（启动时检测旧文件 → 自动转换 → 删除旧文件）

### 11.4 运行时目录结构

```
plugins/OhTheDungeon-Redux/forge_sandbox/
├── doomlike/
│   ├── themes/              # 原 .cfg → .yml
│   │   ├── common.yml
│   │   ├── classic.yml
│   │   ├── desert.yml
│   │   └── ... (13 个主题)
│   └── SpecialChests/       # 原 .cfg → .yml
│       └── oceanic_chests.yml
└── dungeons2/
    └── dungeons/
        └── config/
            ├── default.yml       # 原 default.json
            └── builtin/
                ├── basic.yml     # 原 basic.json
                └── pyramids.yml  # 原 pyramids.json
```

### 11.5 里程碑更新

| 阶段 | 内容 |
|---|---|
| M2 | 包迁移 + **forge_sandbox .cfg → .yml 转换 + ThemeReader 改用 YamlConfiguration** |
| M3 | **dungeons2 JSON → YAML 转换 + DungeonConfigLoader 改用 YamlConfiguration** |

