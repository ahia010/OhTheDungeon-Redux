package otd.spawn;

import java.util.Random;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EntityType;

import otd.integration.MythicMobsImpl;
import otd.integration.EcoBossesImpl;

/**
 * 怪物生成服务 —— 统一生成入口，按 SpawnerConfig.source 路由到不同来源。
 * VANILLA → 原版刷怪笼
 * MYTHIC  → MythicMobs 插件（未安装时回退 VANILLA）
 * ECO     → EcoMobs 插件（未安装时回退 VANILLA）
 */
public class MobSpawnService {

    /**
     * 按配置生成怪物
     * @param world 世界
     * @param loc 生成位置
     * @param config 生成器配置
     * @param floor 当前楼层
     * @param rand 随机数
     * @return 生成的怪物实体，失败返回 null
     */
    public static org.bukkit.entity.Entity spawn(World world, Location loc, SpawnerConfig config, int floor, Random rand) {
        if (config == null || loc == null) return null;

        // 检查楼层范围
        if (floor < config.floorMin || floor > config.floorMax) return null;

        // 计算等级和数量
        int level = MobScaler.calculateLevel(config, floor);
        int count = MobScaler.calculateCount(config, floor);

        org.bukkit.entity.Entity entity = null;
        switch (config.source) {
            case VANILLA:
                // 原版生成（通过刷怪笼或直接 spawn）
                entity = spawnVanilla(world, loc, config, rand);
                break;
            case MYTHIC:
                if (MythicMobsImpl.isMythicMobsReady() && !config.mythicId.isEmpty()) {
                    entity = spawnMythic(loc, config.mythicId);
                } else {
                    // 回退 VANILLA
                    entity = spawnVanilla(world, loc, config, rand);
                }
                break;
            case ECO:
                if (EcoBossesImpl.isEcoBossesReady() && !config.ecoId.isEmpty()) {
                    entity = spawnEco(loc, config.ecoId);
                } else {
                    // 回退 VANILLA
                    entity = spawnVanilla(world, loc, config, rand);
                }
                break;
        }

        // 按等级缩放属性
        if (entity != null) {
            scaleEntity(entity, config, level);
        }

        return entity;
    }

    /**
     * 原版生成
     */
    private static org.bukkit.entity.Entity spawnVanilla(World world, Location loc, SpawnerConfig config, Random rand) {
        EntityType type = config.keyDrop.fixedType != null ? config.keyDrop.fixedType : EntityType.CREEPER;
        return world.spawnEntity(loc, type);
    }

    /**
     * MythicMobs 生成（通过 MythicBukkit API）
     * TODO: 当前返回 null，后续集成 MythicBukkit API
     */
    private static org.bukkit.entity.Entity spawnMythic(Location loc, String mythicId) {
        // TODO: 集成 MythicBukkit API 生成自定义怪物
        return null;
    }

    /**
     * EcoMobs 生成（通过 EcoBossesImpl）
     */
    private static org.bukkit.entity.Entity spawnEco(Location loc, String ecoId) {
        // EcoBossesImpl 当前只有 spawnLich/spawnCastleKing，小型怪物生成待扩展
        return null;
    }

    /**
     * 按等级缩放怪物属性（血量/伤害）
     */
    private static void scaleEntity(org.bukkit.entity.Entity entity, SpawnerConfig config, int level) {
        if (entity == null || !(entity instanceof org.bukkit.entity.LivingEntity)) return;
        org.bukkit.entity.LivingEntity living = (org.bukkit.entity.LivingEntity) entity;

        double healthScale = MobScaler.calculateHealthScale(config, level);
        double damageScale = MobScaler.calculateDamageScale(config, level);

        // 血量缩放
        living.setMaxHealth(living.getMaxHealth() * healthScale);
        living.setHealth(living.getMaxHealth());

        // 伤害缩放（PDC 标记，由 MobListener 在 damage 事件中处理）
        living.getPersistentDataContainer().set(
                new org.bukkit.NamespacedKey(otd.Main.instance, "otd_level"),
                org.bukkit.persistence.PersistentDataType.INTEGER, level);
        living.getPersistentDataContainer().set(
                new org.bukkit.NamespacedKey(otd.Main.instance, "otd_damage_scale"),
                org.bukkit.persistence.PersistentDataType.DOUBLE, damageScale);
    }
}
