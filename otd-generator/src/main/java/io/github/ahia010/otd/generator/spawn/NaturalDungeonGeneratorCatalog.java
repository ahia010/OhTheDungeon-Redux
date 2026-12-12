package io.github.ahia010.otd.generator.spawn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Canonical legacy natural-generator ordering and chunk-spacing multipliers.
 *
 * <p>The order is intentionally the same as the historical
 * {@code DungeonPopulator.createSettings}: Roguelike, Doomlike, Battle Tower,
 * Smoofy, Draylar Battle Tower, Ant-Man, Aether, Lich Tower, Castle, then the
 * optional custom schematic generator. Weighted selection consumes the
 * supplied random stream in this order.</p>
 *
 * <p>Only Roguelike overrides {@code IPopulator#getDungeonConstant()} in the
 * legacy implementation (3); all other populators use the base value (1).
 * These values are now explicit data rather than properties of Bukkit wrappers.</p>
 */
public final class NaturalDungeonGeneratorCatalog {

    public static final String ROGUELIKE = "otd:roguelike";
    public static final String DOOMLIKE = "otd:doomlike";
    public static final String BATTLE_TOWER = "otd:battle_tower";
    public static final String SMOOFY = "otd:smoofy";
    public static final String DRAYLAR_BATTLE_TOWER = "otd:draylar_battle_tower";
    public static final String ANT_MAN = "otd:ant_man";
    public static final String AETHER = "otd:aether";
    public static final String LICH_TOWER = "otd:lich_tower";
    public static final String CASTLE = "otd:castle";
    public static final String CUSTOM = "otd:custom";

    private static final List<Definition> DEFINITIONS = List.of(
            new Definition(ROGUELIKE, 3),
            new Definition(DOOMLIKE, 1),
            new Definition(BATTLE_TOWER, 1),
            new Definition(SMOOFY, 1),
            new Definition(DRAYLAR_BATTLE_TOWER, 1),
            new Definition(ANT_MAN, 1),
            new Definition(AETHER, 1),
            new Definition(LICH_TOWER, 1),
            new Definition(CASTLE, 1),
            new Definition(CUSTOM, 1)
    );

    private NaturalDungeonGeneratorCatalog() {
    }

    /** Returns stable generator IDs in their historical weighted-selection order. */
    public static List<String> ids() {
        return DEFINITIONS.stream().map(Definition::id).toList();
    }

    /** Returns immutable spawn settings in historical order. */
    public static List<DungeonSpawnSetting> createSettings(
            Collection<NaturalDungeonSpawnPreference> preferences
    ) {
        Objects.requireNonNull(preferences, "preferences");
        Map<String, NaturalDungeonSpawnPreference> byId = new HashMap<>();
        for (NaturalDungeonSpawnPreference preference : preferences) {
            Objects.requireNonNull(preference, "preference");
            if (DEFINITIONS.stream().noneMatch(definition -> definition.id().equals(preference.generatorId()))) {
                throw new IllegalArgumentException(
                        "Unknown natural dungeon generator id: " + preference.generatorId()
                );
            }
            if (byId.putIfAbsent(preference.generatorId(), preference) != null) {
                throw new IllegalArgumentException(
                        "Duplicate natural dungeon generator preference: " + preference.generatorId()
                );
            }
        }

        List<DungeonSpawnSetting> settings = new ArrayList<>(byId.size());
        for (Definition definition : DEFINITIONS) {
            NaturalDungeonSpawnPreference preference = byId.get(definition.id());
            if (preference != null) {
                settings.add(new DungeonSpawnSetting(
                        definition.id(),
                        preference.enabled(),
                        preference.weight(),
                        definition.distanceMultiplier()
                ));
            }
        }
        return List.copyOf(settings);
    }

    private record Definition(String id, int distanceMultiplier) {
    }
}
