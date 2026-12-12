package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.config.ConfigRepository;
import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Paper YAML persistence adapter for platform-neutral configuration snapshots.
 *
 * <p>IDs are deliberately mapped to a fixed set of locations. World names are
 * sanitized and suffixed with a stable digest so different names cannot
 * overwrite one another after sanitization.</p>
 */
public final class PaperYamlConfigRepository implements ConfigRepository {

    private static final String GLOBAL_ID = "otd:global";
    private static final String WORLD_PREFIX = "otd:world:";
    private static final String VERSION_KEY = "_otd_schema_version";
    private static final String WORLD_NAME_KEY = "_otd_world_name";

    private final Path dataDirectory;
    private final Path worldsDirectory;

    public PaperYamlConfigRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.worldsDirectory = this.dataDirectory.resolve("worlds");
    }

    @Override
    public Optional<ConfigSnapshot> load(String configId) {
        Path file = resolveFile(configId);
        if (!Files.isRegularFile(file) && configId.startsWith(WORLD_PREFIX)) {
            // Read the pre-refactor filename once; the next successful save writes
            // to the collision-resistant hashed filename.
            Path legacyFile = resolveLegacyWorldFile(configId.substring(WORLD_PREFIX.length()));
            if (Files.isRegularFile(legacyFile)) {
                file = legacyFile;
            }
        }
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }

        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(source);

            boolean hasSchemaMarker = yaml.contains(VERSION_KEY);
            boolean globalConfig = GLOBAL_ID.equals(configId);
            if (!globalConfig && configId.startsWith(WORLD_PREFIX) && yaml.contains(WORLD_NAME_KEY)) {
                String expectedWorldName = configId.substring(WORLD_PREFIX.length());
                String storedWorldName = yaml.getString(WORLD_NAME_KEY, "");
                if (!expectedWorldName.equals(storedWorldName)) {
                    throw new IllegalArgumentException("World configuration filename metadata does not match " + configId);
                }
                yaml.set(WORLD_NAME_KEY, null);
            }
            int version;
            if (hasSchemaMarker) {
                version = yaml.getInt(VERSION_KEY, 0);
                yaml.set(VERSION_KEY, null);
            } else if (globalConfig) {
                // Legacy global.yml owns the schema version for the entire
                // WorldConfig document; it is not part of the new value tree.
                version = yaml.getInt("version", 0);
                yaml.set("version", null);
            } else {
                // Legacy worlds/*.yml files contain only SimpleWorldConfig.
                // Their schema version was stored in global.yml, not per world.
                version = readGlobalSchemaVersion();
            }
            return Optional.of(new ConfigSnapshot(configId, version, readSection(yaml)));
        } catch (IOException | InvalidConfigurationException | RuntimeException exception) {
            throw new ConfigStorageException("Unable to load configuration " + configId + " from " + file, exception);
        }
    }

    @Override
    public void save(ConfigSnapshot snapshot) {
        if (snapshot == null) {
            throw new NullPointerException("snapshot");
        }

        Path target = resolveFile(snapshot.configId());
        Path temporary = null;
        try {
            Files.createDirectories(target.getParent());
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, Object> entry : snapshot.values().entrySet()) {
                if (VERSION_KEY.equals(entry.getKey()) || WORLD_NAME_KEY.equals(entry.getKey())) {
                    throw new IllegalArgumentException("Configuration values must not contain reserved metadata key " + entry.getKey());
                }
                yaml.set(entry.getKey(), toYamlValue(entry.getValue()));
            }
            yaml.set(VERSION_KEY, snapshot.version());
            if (snapshot.configId().startsWith(WORLD_PREFIX)) {
                yaml.set(WORLD_NAME_KEY, snapshot.configId().substring(WORLD_PREFIX.length()));
            }

            String serialized = yaml.saveToString();
            temporary = Files.createTempFile(target.getParent(), "otd-config-", ".tmp");
            Files.writeString(temporary, serialized, StandardCharsets.UTF_8);

            // Validate the complete temporary document before it can replace the live file.
            YamlConfiguration validation = new YamlConfiguration();
            validation.loadFromString(Files.readString(temporary, StandardCharsets.UTF_8));
            if (validation.getInt(VERSION_KEY, -1) != snapshot.version()) {
                throw new IOException("Temporary YAML validation failed for " + snapshot.configId());
            }

            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            temporary = null;
        } catch (IOException | InvalidConfigurationException | RuntimeException exception) {
            throw new ConfigStorageException("Unable to save configuration " + snapshot.configId() + " to " + target, exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Preserve the original write failure; orphaned temp files are harmless.
                }
            }
        }
    }

    private int readGlobalSchemaVersion() throws IOException, InvalidConfigurationException {
        Path globalFile = dataDirectory.resolve("global.yml");
        if (!Files.isRegularFile(globalFile)) {
            return 0;
        }

        YamlConfiguration global = new YamlConfiguration();
        global.loadFromString(Files.readString(globalFile, StandardCharsets.UTF_8));
        return global.contains(VERSION_KEY)
                ? global.getInt(VERSION_KEY, 0)
                : global.getInt("version", 0);
    }

    private Path resolveLegacyWorldFile(String worldName) {
        String safeName = worldName.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
        if (safeName.isBlank() || ".".equals(safeName) || "..".equals(safeName)) {
            safeName = "world";
        }
        return worldsDirectory.resolve(safeName + ".yml");
    }

    private Path resolveFile(String configId) {
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId must not be blank");
        }
        if (GLOBAL_ID.equals(configId)) {
            return dataDirectory.resolve("global.yml");
        }
        if (configId.startsWith(WORLD_PREFIX)) {
            String worldName = configId.substring(WORLD_PREFIX.length());
            if (worldName.isBlank()) {
                throw new IllegalArgumentException("World configuration ID must include a world name");
            }
            String safeName = worldName.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
            if (safeName.isBlank() || ".".equals(safeName) || "..".equals(safeName)) {
                safeName = "world";
            }
            return worldsDirectory.resolve(safeName + "-" + digest(worldName).substring(0, 12) + ".yml");
        }
        throw new IllegalArgumentException("Unsupported configuration ID: " + configId);
    }

    private static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte item : bytes) {
                result.append(Character.forDigit((item >>> 4) & 0xF, 16));
                result.append(Character.forDigit(item & 0xF, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static Map<String, Object> readSection(ConfigurationSection section) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            if (value instanceof ConfigurationSection child) {
                values.put(key, readSection(child));
            } else if (value instanceof Map<?, ?> map) {
                values.put(key, copyMap(map));
            } else if (value instanceof List<?> list) {
                values.put(key, copyList(list));
            } else {
                values.put(key, value);
            }
        }
        return values;
    }

    private static Map<String, Object> copyMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("YAML map keys must be strings");
            }
            result.put(key, normalizeLoadedValue(entry.getValue()));
        }
        return result;
    }

    private static List<Object> copyList(List<?> source) {
        List<Object> result = new ArrayList<>(source.size());
        for (Object value : source) {
            result.add(normalizeLoadedValue(value));
        }
        return result;
    }

    private static Object normalizeLoadedValue(Object value) {
        if (value instanceof ConfigurationSection section) {
            return readSection(section);
        }
        if (value instanceof Map<?, ?> map) {
            return copyMap(map);
        }
        if (value instanceof List<?> list) {
            return copyList(list);
        }
        if (value instanceof java.util.Set<?> set) {
            return copyList(new ArrayList<>(set));
        }
        return value;
    }

    private static Object toYamlValue(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        if (value instanceof Character || value instanceof Enum<?> || value instanceof java.util.UUID) {
            return value.toString();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("YAML map keys must be strings");
                }
                result.put(key, toYamlValue(entry.getValue()));
            }
            return result;
        }
        if (value instanceof Iterable<?> iterable) {
            List<Object> result = new ArrayList<>();
            for (Object item : iterable) {
                result.add(toYamlValue(item));
            }
            return result;
        }
        throw new IllegalArgumentException("Unsupported YAML configuration value type: " + value.getClass().getName());
    }

    /** Unchecked storage failure that keeps the platform-neutral repository API free of Bukkit exceptions. */
    public static final class ConfigStorageException extends RuntimeException {
        public ConfigStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
