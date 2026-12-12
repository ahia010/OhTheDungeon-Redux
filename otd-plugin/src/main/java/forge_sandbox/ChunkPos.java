package forge_sandbox;

/**
 * 旧版 DungeonGeneratedEvent 使用的区块坐标兼容值。
 *
 * <p>保持旧版包名、公开 x/z 字段以及二整数构造器，供旧版事件监听器读取受影响区块。
 * 该兼容类型只覆盖事件 API 实际暴露的坐标用途，不迁移旧版几何工具类。</p>
 */
public class ChunkPos {
    public final int x;
    public final int z;

    public ChunkPos(int x, int z) {
        this.x = x;
        this.z = z;
    }
}
