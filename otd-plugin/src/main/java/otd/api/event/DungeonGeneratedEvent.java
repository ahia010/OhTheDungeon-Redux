package otd.api.event;

import forge_sandbox.ChunkPos;
import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import otd.world.DungeonType;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 旧版插件生态使用的地牢生成完成事件兼容类型。
 *
 * <p>保持旧版包名、构造器、访问器和 Bukkit HandlerList 契约。迁移中的 BattleTower
 * 会在结构全部放置后的下一个 tick 同步触发此事件，事件类型为 BattleTower，
 * 自定义结构名为空字符串，受影响区块保持旧版 ChunkPos 坐标表现。</p>
 */
public class DungeonGeneratedEvent extends Event {

    private static final HandlerList handlers = new HandlerList();
    private final Set<ChunkPos> ichunks;
    private final DungeonType itype;
    private final int centerX;
    private final int centerY;
    private final int centerZ;
    private final String extra;
    private final World world;

    /** 创建不带自定义结构名的旧版事件。 */
    public DungeonGeneratedEvent(World world, Set<int[]> chunks, DungeonType type,
                                 int centerX, int centerY, int centerZ) {
        this(world, chunks, type, centerX, centerY, centerZ, "");
    }

    /** 创建带自定义结构名的旧版事件，保持原有构造器签名。 */
    public DungeonGeneratedEvent(World world, Set<int[]> chunks, DungeonType type,
                                 int centerX, int centerY, int centerZ, String extra) {
        this.ichunks = new HashSet<>();
        for (int[] chunk : chunks) {
            this.ichunks.add(new ChunkPos(chunk[0], chunk[1]));
        }
        this.itype = type;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.extra = extra;
        this.world = world;
    }

    public World getWorld() {
        return world;
    }

    public String getExtra() {
        return getCustomStructureName();
    }

    public String getCustomStructureName() {
        return this.extra;
    }

    public int getCenterX() {
        return centerX;
    }

    public int getCenterY() {
        return centerY;
    }

    public int getCenterZ() {
        return centerZ;
    }

    public DungeonType getType() {
        return itype;
    }

    public Set<ChunkPos> getChunks() {
        return Collections.unmodifiableSet(ichunks);
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
