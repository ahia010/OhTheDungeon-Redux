package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerTreasureCatalogTest {

    @Test
    void preservesLegacyBlockPoolOrder() {
        assertEquals(List.of("IRON_BLOCK", "GOLD_BLOCK", "EMERALD_BLOCK", "LAPIS_BLOCK",
                "COAL_BLOCK", "REDSTONE_BLOCK"), BattleTowerTreasureCatalog.regularBlocks());
        assertEquals(List.of("DIAMOND_BLOCK"), BattleTowerTreasureCatalog.rewardBlocks());
    }

    @Test
    void preservesEveryBuiltInRewardLootEntryAndItsOrder() {
        List<BattleTowerTreasureCatalog.LootEntry> loot = BattleTowerTreasureCatalog.rewardLoot();

        assertEquals(19, loot.size());
        assertEquals(new BattleTowerTreasureCatalog.LootEntry("EGG", 0.6, 16, 16), loot.get(0));
        assertEquals(new BattleTowerTreasureCatalog.LootEntry("STONE", 0.6, 32, 64), loot.get(2));
        assertEquals(new BattleTowerTreasureCatalog.LootEntry("ACACIA_LOG", 0.6, 4, 17), loot.get(8));
        assertEquals(new BattleTowerTreasureCatalog.LootEntry("FIRE_CHARGE", 0.6, 4, 8), loot.get(18));
        assertThrows(UnsupportedOperationException.class,
                () -> loot.add(new BattleTowerTreasureCatalog.LootEntry("DIRT", 1.0, 1, 1)));
    }
}
