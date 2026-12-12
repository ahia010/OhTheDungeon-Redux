package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BattleTowerThemeCatalogTest {

    @Test
    void coversEveryLegacyOrdinalExactlyOnce() {
        assertEquals(8, BattleTowerThemeCatalog.themes().size());
        Set<Integer> ordinals = new HashSet<>();
        for (int index = 0; index < BattleTowerThemeCatalog.themes().size(); index++) {
            BattleTowerThemeDefinition definition = BattleTowerThemeCatalog.themes().get(index);
            assertEquals(index, definition.type().legacyOrdinal());
            assertEquals(definition, BattleTowerThemeCatalog.get(definition.type()));
            assertTrue(ordinals.add(definition.type().legacyOrdinal()));
        }
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7), ordinals);
    }

    @Test
    void mapsLegacyOrdinalsWithoutDependingOnEnumDeclarationOrder() {
        for (int ordinal = 0; ordinal <= 7; ordinal++) {
            assertEquals(ordinal, BattleTowerType.fromLegacyOrdinal(ordinal).legacyOrdinal());
        }
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> BattleTowerType.fromLegacyOrdinal(-1));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> BattleTowerType.fromLegacyOrdinal(8));
    }

    @Test
    void preservesExactLegacyBlockStateIdentifiers() {
        assertEquals("minecraft:stone_slab[type=double]",
                BattleTowerThemeCatalog.get(BattleTowerType.COBBLESTONE).floorBlockData());
        assertEquals("minecraft:sandstone_slab[type=double]",
                BattleTowerThemeCatalog.get(BattleTowerType.SANDSTONE).floorBlockData());
        assertEquals("minecraft:petrified_oak_slab[type=double]",
                BattleTowerThemeCatalog.get(BattleTowerType.SMOOTH_STONE).floorBlockData());
        assertEquals("minecraft:clay",
                BattleTowerThemeCatalog.get(BattleTowerType.ICE).floorBlockData());
        assertEquals("TORCH",
                BattleTowerThemeCatalog.get(BattleTowerType.COBBLESTONE).lightMaterialId());
    }

    @Test
    void exposesImmutableCatalog() {
        assertThrows(UnsupportedOperationException.class,
                () -> BattleTowerThemeCatalog.themes().clear());
    }
}
