package io.github.ahia010.otd.generator.battletower;

import java.util.List;

/** Platform-neutral built-in Battle Tower treasure definitions in legacy order. */
public final class BattleTowerTreasureCatalog {

    private static final List<String> REGULAR_BLOCKS = List.of(
            "IRON_BLOCK", "GOLD_BLOCK", "EMERALD_BLOCK", "LAPIS_BLOCK", "COAL_BLOCK", "REDSTONE_BLOCK");
    private static final List<String> REWARD_BLOCKS = List.of("DIAMOND_BLOCK");
    private static final List<LootEntry> REWARD_LOOT = List.of(
            new LootEntry("EGG", 0.6, 16, 16),
            new LootEntry("SNOWBALL", 0.6, 16, 16),
            new LootEntry("STONE", 0.6, 32, 64),
            new LootEntry("STONE_AXE", 0.6, 1, 1),
            new LootEntry("STONE_HOE", 0.6, 1, 1),
            new LootEntry("STONE_SHOVEL", 0.6, 1, 1),
            new LootEntry("STONE_PICKAXE", 0.6, 1, 1),
            new LootEntry("STONE_SWORD", 0.6, 1, 1),
            new LootEntry("ACACIA_LOG", 0.6, 4, 17),
            new LootEntry("SPRUCE_LOG", 0.6, 4, 17),
            new LootEntry("OAK_LOG", 0.6, 4, 17),
            new LootEntry("JUNGLE_LOG", 0.6, 4, 17),
            new LootEntry("DARK_OAK_LOG", 0.6, 4, 17),
            new LootEntry("BIRCH_LOG", 0.6, 4, 17),
            new LootEntry("CHARCOAL", 0.6, 17, 24),
            new LootEntry("COBWEB", 0.6, 2, 12),
            new LootEntry("BONE_MEAL", 0.6, 19, 26),
            new LootEntry("SPONGE", 0.6, 2, 8),
            new LootEntry("FIRE_CHARGE", 0.6, 4, 8));

    private BattleTowerTreasureCatalog() {
    }

    public static List<String> regularBlocks() {
        return REGULAR_BLOCKS;
    }

    public static List<String> rewardBlocks() {
        return REWARD_BLOCKS;
    }

    public static List<LootEntry> rewardLoot() {
        return REWARD_LOOT;
    }

    public record LootEntry(String itemId, double chance, int min, int max) {
    }
}
