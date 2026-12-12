package io.github.ahia010.otd.platform.paper.event;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Objects;

/**
 * BattleTower 容器完成放置与战利品填充后的 Paper 事件。
 *
 * <p>事件在服务器主线程同步派发。坐标在构造时复制，读取时再次返回副本，避免监听器
 * 修改内部事件数据。普通奖励方块不触发此事件，只有 CHEST 与 SHULKER_BOX 会触发。</p>
 */
public final class BattleTowerChestPlacedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final World world;
    private final Location location;

    public BattleTowerChestPlacedEvent(World world, Location location) {
        this.world = Objects.requireNonNull(world, "world");
        this.location = Objects.requireNonNull(location, "location").clone();
    }

    /** 返回容器所在世界。 */
    public World getWorld() {
        return world;
    }

    /** 返回容器坐标副本，调用方修改不会影响事件对象。 */
    public Location getLocation() {
        return location.clone();
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
