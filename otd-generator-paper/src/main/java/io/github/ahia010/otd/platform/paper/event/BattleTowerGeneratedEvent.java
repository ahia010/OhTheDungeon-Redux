package io.github.ahia010.otd.platform.paper.event;

import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * BattleTower 完成生成后的 Paper 事件。
 *
 * <p>事件在结构执行完成后的下一个 tick 同步派发，保留旧版 DungeonGeneratedEvent
 * 的时序。受影响区块使用不可变坐标值，不持有可变 int[]；集合按构造顺序保留 3×3
 * 区块范围。中心坐标使用结构实际采样点。</p>
 */
public final class BattleTowerGeneratedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final World world;
    private final Set<ChunkCoordinate> affectedChunks;
    private final int centerX;
    private final int centerY;
    private final int centerZ;

    public BattleTowerGeneratedEvent(World world, Set<ChunkCoordinate> affectedChunks,
                                     int centerX, int centerY, int centerZ) {
        this.world = Objects.requireNonNull(world, "world");
        this.affectedChunks = Collections.unmodifiableSet(
                new LinkedHashSet<>(Objects.requireNonNull(affectedChunks, "affectedChunks")));
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
    }

    /** 返回结构所在世界。 */
    public World getWorld() {
        return world;
    }

    /** 返回中心点周围的 3×3 区块坐标集合。 */
    public Set<ChunkCoordinate> getAffectedChunks() {
        return affectedChunks;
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

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    /** 不可变区块坐标，避免旧事件中可变 int[] 的引用问题。 */
    public record ChunkCoordinate(int x, int z) {
    }
}
