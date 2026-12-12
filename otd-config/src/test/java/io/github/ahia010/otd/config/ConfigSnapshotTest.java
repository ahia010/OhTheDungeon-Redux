package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfigSnapshotTest {

    @Test
    void deeplyCopiesAndFreezesNestedConfigurationMapsAndLists() {
        Map<String, Object> nested = new LinkedHashMap<>();
        List<Object> stages = new ArrayList<>(List.of("layout", "place"));
        nested.put("enabled", true);
        nested.put("stages", stages);

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("generator", nested);

        ConfigSnapshot snapshot = new ConfigSnapshot("otd:world", 3, source);

        stages.add("mutate-after-snapshot");
        nested.put("new-key", 42);

        @SuppressWarnings("unchecked")
        Map<String, Object> frozenNested = (Map<String, Object>) snapshot.values().get("generator");

        assertEquals(List.of("layout", "place"), frozenNested.get("stages"));
        assertThrows(UnsupportedOperationException.class, () -> frozenNested.put("blocked", true));

        @SuppressWarnings("unchecked")
        List<Object> frozenStages = (List<Object>) frozenNested.get("stages");
        assertThrows(UnsupportedOperationException.class, () -> frozenStages.add("blocked"));
    }

    @Test
    void rejectsNonStringConfigurationMapKeys() {
        Map<Object, Object> invalid = new LinkedHashMap<>();
        invalid.put(1, "value");

        assertThrows(
                IllegalArgumentException.class,
                () -> new ConfigSnapshot("otd:world", 1, Map.of("nested", invalid))
        );
    }

    @Test
    void rejectsUnknownMutableObjectTypes() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ConfigSnapshot("otd:world", 1, Map.of("unsupported", new StringBuilder("mutable")))
        );
    }
}
