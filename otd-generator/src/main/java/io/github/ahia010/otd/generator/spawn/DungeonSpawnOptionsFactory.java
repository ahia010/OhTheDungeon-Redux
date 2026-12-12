package io.github.ahia010.otd.generator.spawn;

import java.util.List;
import java.util.Objects;

/**
 * Converts world configuration values into the immutable options consumed by
 * the natural dungeon spawn planner.
 */
public final class DungeonSpawnOptionsFactory {

    private DungeonSpawnOptionsFactory() {
    }

    /**
     * Returns options for enabled generators only. A zero or negative weight is
     * intentionally retained here: the legacy selector ignores it during
     * weighted choice, while the enabled state remains meaningful to callers.
     */
    public static List<DungeonSpawnOption> create(List<DungeonSpawnSetting> settings) {
        Objects.requireNonNull(settings, "settings");
        return settings.stream()
                .filter(DungeonSpawnSetting::enabled)
                .map(setting -> new DungeonSpawnOption(
                        setting.generatorId(),
                        setting.weight(),
                        setting.distanceMultiplier()
                ))
                .toList();
    }

    /**
     * Tests whether at least one generator is enabled, independently of its
     * weight. This preserves the distinction between enabled configuration and
     * eligibility for weighted selection.
     */
    public static boolean hasEnabledGenerator(List<DungeonSpawnSetting> settings) {
        Objects.requireNonNull(settings, "settings");
        return settings.stream().anyMatch(DungeonSpawnSetting::enabled);
    }
}
