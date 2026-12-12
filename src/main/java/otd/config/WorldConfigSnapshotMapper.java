package otd.config;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.config.LegacyWorldConfigMigrations;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Converts the legacy mutable WorldConfig model to and from the pure-data
 * configuration migration contract.
 *
 * <p>The old YAML, SQLite and JSON paths already use Gson to map persisted
 * values into WorldConfig. Reusing that same serialization model here keeps
 * the bridge independent of Bukkit storage details and preserves typed enums,
 * UUID map keys and legacy nested configuration classes.</p>
 */
public final class WorldConfigSnapshotMapper {

    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() { }.getType();

    private WorldConfigSnapshotMapper() {
    }

    public static ConfigSnapshot toSnapshot(WorldConfig source) {
        Objects.requireNonNull(source, "source");
        Map<String, Object> values = GSON.fromJson(GSON.toJson(source), MAP_TYPE);
        if (values == null) {
            throw new IllegalStateException("Unable to serialize the legacy WorldConfig model");
        }
        values.put("version", source.version);
        return new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                source.version,
                values
        );
    }

    public static WorldConfig fromSnapshot(ConfigSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (!LegacyWorldConfigMigrations.CONFIG_ID.equals(snapshot.configId())) {
            throw new IllegalArgumentException("Unsupported config ID: " + snapshot.configId());
        }

        WorldConfig result = GSON.fromJson(GSON.toJson(snapshot.values()), WorldConfig.class);
        if (result == null) {
            throw new IllegalStateException("Unable to restore the legacy WorldConfig model");
        }
        result.version = snapshot.version();
        if (result.dict == null) {
            result.dict = new HashMap<>();
        }
        if (result.custom_dungeon == null) {
            result.custom_dungeon = new HashMap<>();
        }
        if (result.dungeon_world == null) {
            result.dungeon_world = new DungeonWorldConfig();
        }
        return result;
    }

    public static boolean hasSameSerializedValues(WorldConfig first, WorldConfig second) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        return GSON.toJson(first).equals(GSON.toJson(second));
    }
}
