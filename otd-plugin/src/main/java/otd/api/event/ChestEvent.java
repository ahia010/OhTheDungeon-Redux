package otd.api.event;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import otd.world.DungeonType;

/**
 * 旧版插件生态使用的容器放置事件兼容类型。
 *
 * <p>保持旧版包名、构造参数、访问器及 Bukkit HandlerList 签名，以便已按旧 API
 * 编译的外部监听器继续接收事件。BattleTower 事件在战利品填充完成后同步触发。</p>
 */
public class ChestEvent extends Event {

    private static final HandlerList handlers = new HandlerList();
    private final DungeonType itype;
    private final Location loc;
    private final String extra;

    /**
     * 创建旧版兼容事件。
     *
     * @param itype 地牢类型
     * @param extra 自定义结构名；BattleTower 使用空字符串
     * @param loc 容器方块坐标
     */
    public ChestEvent(DungeonType itype, String extra, Location loc) {
        this.itype = itype;
        this.loc = loc;
        this.extra = extra;
    }

    /** 返回容器坐标，保持旧版直接返回原 Location 的行为。 */
    public Location getLocation() {
        return loc;
    }

    /** 返回旧版地牢类型。 */
    public DungeonType getType() {
        return itype;
    }

    /** 返回旧版自定义结构名称访问器。 */
    public String getExtra() {
        return getCustomStructureName();
    }

    /** 返回自定义结构名称；BattleTower 的值为空字符串。 */
    public String getCustomStructureName() {
        return this.extra;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
