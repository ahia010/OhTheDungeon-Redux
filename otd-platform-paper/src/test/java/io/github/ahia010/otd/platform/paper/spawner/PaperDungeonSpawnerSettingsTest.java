package io.github.ahia010.otd.platform.paper.spawner;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** 验证共享刷怪笼配置投影使用旧版默认值与逐世界字段。 */
class PaperDungeonSpawnerSettingsTest {

    @Test
    void missingWorldUsesLegacyDefaults() {
        PaperDungeonSpawnerSettings settings = new PaperDungeonSpawnerSettings(
                new ConfigSnapshot("world-config", 1, Map.of("dict", Map.of()))
        );

        assertFalse(settings.hasWorld("survival"));
        assertFalse(settings.preventSpawnerBreaking("survival"));
        assertFalse(settings.preventSpawnerDropping("survival"));
        assertTrue(settings.eggChangeSpawner("survival"));
        assertEquals(0.0f, settings.dungeonDisappearanceRate("survival"));
        assertEquals(0.0f, settings.vanillaDisappearanceRate("survival"));
        assertTrue(settings.mobDropInVanillaSpawner("survival"));
        assertFalse(settings.mobDropInDungeonSpawner("survival"));
    }

    @Test
    void readsPerWorldSpawnerRules() {
        Map<String, Object> world = Map.of(
                "prevent_spawner_breaking", true,
                "prevent_spawner_dropping", true,
                "egg_change_spawner", false,
                "disappearance_rate_dungeon", 12.5,
                "disappearance_rate_vanilla", 3.0,
                "mob_drop_in_vanilla_spawner", false,
                "mob_drop_in_dungeon_spawner", true
        );
        PaperDungeonSpawnerSettings settings = new PaperDungeonSpawnerSettings(
                new ConfigSnapshot("world-config", 1, Map.of("dict", Map.of("survival", world)))
        );

        assertTrue(settings.hasWorld("survival"));
        assertTrue(settings.preventSpawnerBreaking("survival"));
        assertTrue(settings.preventSpawnerDropping("survival"));
        assertFalse(settings.eggChangeSpawner("survival"));
        assertEquals(12.5f, settings.dungeonDisappearanceRate("survival"));
        assertEquals(3.0f, settings.vanillaDisappearanceRate("survival"));
        assertFalse(settings.mobDropInVanillaSpawner("survival"));
        assertTrue(settings.mobDropInDungeonSpawner("survival"));
    }
}
