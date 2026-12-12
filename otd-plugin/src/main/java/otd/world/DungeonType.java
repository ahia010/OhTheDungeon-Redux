package otd.world;

/**
 * 旧版 OhTheDungeon 事件 API 使用的地牢类型枚举兼容类型。
 *
 * <p>枚举名称与旧版保持一致，确保 ChestEvent 的构造器和 getType() 方法具有
 * 相同的 JVM 类型签名，便于旧版二进制监听器在新插件中继续运行。</p>
 */
public enum DungeonType {
    BattleTower,
    Roguelike,
    Doomlike,
    DungeonMaze,
    Draylar,
    Aether,
    Lich,
    AntMan,
    Castle,
    CustomDungeon
}
