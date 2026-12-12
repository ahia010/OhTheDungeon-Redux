package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.config.ConfigRepository;
import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.config.LegacyWorldConfigMigrations;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * YAML repository for the complete legacy WorldConfig document.
 *
 * <p>The old format stores one schema version in {@code global.yml}, while
 * each file under {@code worlds/} stores a single SimpleWorldConfig. This
 * adapter assembles those files into the composite snapshot required by the
 * version migrator. New world files include their logical name in reserved
 * metadata so hashed filenames can be reversed without guessing.</p>
 *
 * <p>Each save writes an immutable generation below {@code worlds/.otd-versions}
 * and atomically switches {@code global.yml} last. The old global file is
 * backed up, and old generations and legacy world files are retained. A crash
 * before the global switch leaves the prior generation active; an ordinary
 * write/verification failure rolls back promoted files.</p>
 */
public final class PaperWorldConfigRepository implements ConfigRepository {

    public static final String CONFIG_ID = LegacyWorldConfigMigrations.CONFIG_ID;

    private static final String VERSION_KEY = "_otd_schema_version";
    private static final String WORLD_NAME_KEY = "_otd_world_name";
    private static final String WORLD_NAMES_KEY = "_otd_world_names";
    private static final String WORLD_FILES_KEY = "_otd_world_files";
    private static final String GLOBAL_ID = "otd:global";
    private static final String WORLD_PREFIX = "otd:world:";

    private final Path dataDirectory;
    private final Path worldsDirectory;
    private final Path backupDirectory;

    public PaperWorldConfigRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.worldsDirectory = this.dataDirectory.resolve("worlds");
        this.backupDirectory = this.dataDirectory.resolve("old");
    }

    @Override
    public Optional<ConfigSnapshot> load(String configId) {
        requireConfigId(configId);

        Path globalFile = dataDirectory.resolve("global.yml");
        if (!Files.isRegularFile(globalFile) && listWorldFiles().isEmpty()) {
            return Optional.empty();
        }

        try {
            Map<String, Object> values = new LinkedHashMap<>();
            int version = LegacyWorldConfigMigrations.CURRENT_VERSION;
            List<String> activeWorldNames = null;
            Map<String, String> activeWorldFiles = null;

            if (Files.isRegularFile(globalFile)) {
                YamlConfiguration global = loadYaml(globalFile);
                version = global.contains(VERSION_KEY)
                        ? global.getInt(VERSION_KEY, LegacyWorldConfigMigrations.CURRENT_VERSION)
                        : global.getInt("version", LegacyWorldConfigMigrations.CURRENT_VERSION);
                values.putAll(readSection(global));
                values.remove(VERSION_KEY);

                if (global.contains(WORLD_NAMES_KEY)) {
                    Object rawWorldNames = values.remove(WORLD_NAMES_KEY);
                    if (!(rawWorldNames instanceof List<?> names)) {
                        throw new ConfigStorageException("global.yml world manifest must be a YAML list", null);
                    }
                    activeWorldNames = new ArrayList<>(names.size());
                    for (Object rawName : names) {
                        if (!(rawName instanceof String worldName) || worldName.isBlank()) {
                            throw new ConfigStorageException("global.yml world manifest contains an invalid name", null);
                        }
                        if (activeWorldNames.contains(worldName)) {
                            throw new ConfigStorageException("global.yml world manifest contains a duplicate: " + worldName, null);
                        }
                        activeWorldNames.add(worldName);
                    }
                }

                if (global.contains(WORLD_FILES_KEY)) {
                    Object rawWorldFiles = values.remove(WORLD_FILES_KEY);
                    if (!(rawWorldFiles instanceof List<?> fileEntries)) {
                        throw new ConfigStorageException("global.yml world-file manifest must be a YAML list", null);
                    }
                    activeWorldFiles = new LinkedHashMap<>();
                    for (Object rawEntry : fileEntries) {
                        if (!(rawEntry instanceof Map<?, ?> entry)
                                || !(entry.get("world") instanceof String worldName) || worldName.isBlank()
                                || !(entry.get("file") instanceof String relativePath) || relativePath.isBlank()) {
                            throw new ConfigStorageException("global.yml world-file manifest contains an invalid entry", null);
                        }
                        if (activeWorldFiles.putIfAbsent(worldName, relativePath) != null) {
                            throw new ConfigStorageException("global.yml world-file manifest contains a duplicate: " + worldName, null);
                        }
                    }
                    if (activeWorldNames != null && !activeWorldFiles.keySet().equals(new java.util.LinkedHashSet<>(activeWorldNames))) {
                        throw new ConfigStorageException("global.yml world manifests disagree", null);
                    }
                }
                values.put("version", version);
            }

            Map<String, Object> worldValues = new LinkedHashMap<>();
            Object embeddedWorlds = values.remove("dict");
            Map<String, Object> embeddedMap;
            if (embeddedWorlds instanceof Map<?, ?> map) {
                embeddedMap = copyStringMap(map);
            } else if (embeddedWorlds == null) {
                embeddedMap = new LinkedHashMap<>();
            } else {
                throw new ConfigStorageException("global.yml dict value must be a YAML object", null);
            }

            if (activeWorldFiles != null) {
                // The active manifest points to an immutable generation. All
                // world files are promoted before global.yml is atomically switched,
                // so a crash during save leaves the previous generation active.
                for (Map.Entry<String, String> entry : activeWorldFiles.entrySet()) {
                    String worldName = entry.getKey();
                    Path relativePath = Path.of(entry.getValue()).normalize();
                    if (relativePath.isAbsolute()
                            || relativePath.getNameCount() != 3
                            || !".otd-versions".equals(relativePath.getName(0).toString())
                            || relativePath.startsWith("..")) {
                        throw new IOException("Invalid world-file manifest path for " + worldName);
                    }
                    Path file = worldsDirectory.resolve(relativePath).normalize();
                    if (!file.startsWith(worldsDirectory) || !Files.isRegularFile(file)) {
                        throw new IOException("World manifest references a missing file: " + worldName);
                    }

                    YamlConfiguration yaml = loadYaml(file);
                    if (!worldName.equals(yaml.getString(WORLD_NAME_KEY, ""))) {
                        throw new IOException("World file metadata does not match logical name " + worldName);
                    }
                    Map<String, Object> perWorld = readSection(yaml);
                    perWorld.remove(WORLD_NAME_KEY);
                    perWorld.remove(VERSION_KEY);
                    worldValues.put(worldName, perWorld);
                }
            } else if (activeWorldNames != null) {
                // Read an interim development manifest created before versioned
                // world-file generations were introduced.
                for (String worldName : activeWorldNames) {
                    Path hashedFile = resolveWorldFile(worldName);
                    Path legacyFile = resolveLegacyWorldFile(worldName);
                    Path file = Files.isRegularFile(hashedFile)
                            ? hashedFile
                            : Files.isRegularFile(legacyFile) ? legacyFile : null;

                    if (file == null) {
                        if (embeddedMap.containsKey(worldName)) {
                            worldValues.put(worldName, embeddedMap.get(worldName));
                            continue;
                        }
                        throw new IOException("World manifest references a missing file: " + worldName);
                    }

                    YamlConfiguration yaml = loadYaml(file);
                    if (yaml.contains(WORLD_NAME_KEY)
                            && !worldName.equals(yaml.getString(WORLD_NAME_KEY, ""))) {
                        throw new IOException("World file metadata does not match logical name " + worldName);
                    }
                    Map<String, Object> perWorld = readSection(yaml);
                    perWorld.remove(WORLD_NAME_KEY);
                    perWorld.remove(VERSION_KEY);
                    worldValues.put(worldName, perWorld);
                }
            } else {
                worldValues.putAll(embeddedMap);
                Map<String, WorldFile> selectedWorlds = new LinkedHashMap<>();
                for (Path worldFile : listWorldFiles()) {
                    YamlConfiguration yaml = loadYaml(worldFile);
                    boolean hasLogicalName = yaml.isString(WORLD_NAME_KEY)
                            && !yaml.getString(WORLD_NAME_KEY, "").isBlank();
                    String worldName = hasLogicalName
                            ? yaml.getString(WORLD_NAME_KEY)
                            : stripYamlSuffix(worldFile.getFileName().toString());

                    Map<String, Object> perWorld = readSection(yaml);
                    perWorld.remove(WORLD_NAME_KEY);
                    perWorld.remove(VERSION_KEY);

                    WorldFile candidate = new WorldFile(worldName, hasLogicalName, perWorld, worldFile);
                    WorldFile previous = selectedWorlds.get(worldName);
                    if (previous == null || (candidate.hasLogicalName() && !previous.hasLogicalName())) {
                        selectedWorlds.put(worldName, candidate);
                    }
                }
                for (WorldFile worldFile : selectedWorlds.values()) {
                    worldValues.put(worldFile.worldName(), worldFile.values());
                }
            }

            values.put("dict", worldValues);
            return Optional.of(new ConfigSnapshot(CONFIG_ID, version, values));
        } catch (IOException | InvalidConfigurationException | RuntimeException exception) {
            if (exception instanceof ConfigStorageException storageException) {
                throw storageException;
            }
            throw new ConfigStorageException(
                    "Unable to load legacy WorldConfig from " + dataDirectory,
                    exception
            );
        }
    }

    @Override
    public void save(ConfigSnapshot snapshot) {
        if (snapshot == null) {
            throw new NullPointerException("snapshot");
        }
        requireConfigId(snapshot.configId());

        Map<String, Object> values = mutableStringMap(snapshot.values());
        Object rawWorlds = values.remove("dict");
        if (!(rawWorlds instanceof Map<?, ?> worldMap)) {
            throw new IllegalArgumentException("Composite WorldConfig snapshot must contain a dict object");
        }
        if (values.containsKey(VERSION_KEY)
                || values.containsKey(WORLD_NAME_KEY)
                || values.containsKey(WORLD_NAMES_KEY)
                || values.containsKey(WORLD_FILES_KEY)) {
            throw new IllegalArgumentException("Snapshot contains a reserved OTD YAML metadata key");
        }

        Map<Path, String> documents = new LinkedHashMap<>();
        YamlConfiguration global = new YamlConfiguration();
        values.put("version", snapshot.version());
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            global.set(entry.getKey(), toYamlValue(entry.getValue()));
        }
        global.set(VERSION_KEY, snapshot.version());

        String generationId = UUID.randomUUID().toString();
        List<String> activeWorldNames = new ArrayList<>();
        Map<String, String> activeWorldFiles = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : worldMap.entrySet()) {
            if (!(entry.getKey() instanceof String worldName) || worldName.isBlank()) {
                throw new IllegalArgumentException("World names must be non-blank strings");
            }
            if (!(entry.getValue() instanceof Map<?, ?> worldConfig)) {
                throw new IllegalArgumentException("World config must be an object: " + worldName);
            }

            activeWorldNames.add(worldName);
            YamlConfiguration worldYaml = new YamlConfiguration();
            for (Map.Entry<String, Object> worldEntry : copyStringMap(worldConfig).entrySet()) {
                if (WORLD_NAME_KEY.equals(worldEntry.getKey()) || VERSION_KEY.equals(worldEntry.getKey())) {
                    throw new IllegalArgumentException("World config contains a reserved OTD YAML metadata key");
                }
                worldYaml.set(worldEntry.getKey(), toYamlValue(worldEntry.getValue()));
            }
            worldYaml.set(WORLD_NAME_KEY, worldName);

            Path worldFile = resolveVersionedWorldFile(worldName, generationId);
            String relativePath = ".otd-versions/" + generationId + "/" + worldFile.getFileName();
            activeWorldFiles.put(worldName, relativePath);
            documents.put(worldFile, worldYaml.saveToString());
        }

        activeWorldNames.sort(String::compareTo);
        List<Map<String, String>> worldFileEntries = new ArrayList<>();
        for (String worldName : activeWorldNames) {
            worldFileEntries.add(Map.of(
                    "world", worldName,
                    "file", activeWorldFiles.get(worldName)
            ));
        }
        global.set(WORLD_NAMES_KEY, activeWorldNames);
        // World names are values, not YAML map keys; this preserves names that
        // contain dots without ConfigurationSection path interpretation.
        global.set(WORLD_FILES_KEY, worldFileEntries);
        // global.yml is inserted last and acts as the commit pointer to the
        // complete immutable generation of per-world files.
        documents.put(dataDirectory.resolve("global.yml"), global.saveToString());

        promoteDocuments(documents, snapshot);
    }

    private void promoteDocuments(Map<Path, String> documents, ConfigSnapshot snapshot) {
        Path stagingDirectory = null;
        Path backupDirectoryForSave = null;
        Map<Path, Path> stagedFiles = new LinkedHashMap<>();
        Map<Path, Path> backups = new LinkedHashMap<>();
        List<Path> promoted = new ArrayList<>();
        boolean saveSucceeded = false;
        boolean preserveBackups = false;

        try {
            Files.createDirectories(dataDirectory);
            Files.createDirectories(worldsDirectory);
            stagingDirectory = Files.createTempDirectory(dataDirectory, ".otd-config-stage-");
            Path stagedWorlds = stagingDirectory.resolve("worlds");

            // Stage and parse every document before touching a live file.
            for (Map.Entry<Path, String> document : documents.entrySet()) {
                Path target = document.getKey();
                Path staged;
                if (target.equals(dataDirectory.resolve("global.yml"))) {
                    staged = stagingDirectory.resolve("global.yml");
                } else {
                    Path relativeWorldPath = worldsDirectory.relativize(target);
                    staged = stagedWorlds.resolve(relativeWorldPath);
                }
                Files.createDirectories(staged.getParent());
                Files.writeString(staged, document.getValue(), StandardCharsets.UTF_8);
                validateStagedDocument(staged, target, snapshot.version());
                stagedFiles.put(target, staged);
            }

            // Preserve every existing destination before the first replacement.
            backupDirectoryForSave = backupDirectory.resolve("world-config-" + UUID.randomUUID());
            for (Path target : documents.keySet()) {
                if (Files.isRegularFile(target)) {
                    Path relative = dataDirectory.relativize(target);
                    Path backup = backupDirectoryForSave.resolve(relative);
                    Files.createDirectories(backup.getParent());
                    Files.copy(target, backup, StandardCopyOption.COPY_ATTRIBUTES);
                    backups.put(target, backup);
                }
            }

            for (Map.Entry<Path, Path> staged : stagedFiles.entrySet()) {
                Files.createDirectories(staged.getKey().getParent());
                moveReplacing(staged.getValue(), staged.getKey());
                promoted.add(staged.getKey());
            }

            // Read the promoted documents back. Logical names and schema version
            // are checked before the original legacy files can be considered migrated.
            ConfigSnapshot verified = load(CONFIG_ID).orElseThrow(
                    () -> new IOException("Promoted WorldConfig could not be read back")
            );
            if (verified.version() != snapshot.version()) {
                throw new IOException("Promoted schema version does not match the requested snapshot");
            }

            Object verifiedWorlds = verified.values().get("dict");
            if (!(verifiedWorlds instanceof Map<?, ?> map) || map.size() != worldMapSize(snapshot.values())) {
                throw new IOException("Promoted world configuration set does not match the requested snapshot");
            }
            for (Object worldName : worldNames(snapshot.values())) {
                if (!map.containsKey(worldName)) {
                    throw new IOException("Promoted configuration is missing world " + worldName);
                }
            }
            saveSucceeded = true;
        } catch (IOException | InvalidConfigurationException | RuntimeException exception) {
            IOException rollbackFailure = rollback(promoted, backups);
            if (rollbackFailure != null) {
                preserveBackups = true;
                exception.addSuppressed(rollbackFailure);
            }
            throw new ConfigStorageException(
                    "Unable to save composite WorldConfig to " + dataDirectory,
                    exception
            );
        } finally {
            if (stagingDirectory != null) {
                deleteTreeQuietly(stagingDirectory);
            }
            // Successful backups are intentionally retained for recovery.
            // On rollback, backups are no longer needed and are removed.
            if (!saveSucceeded && !preserveBackups && backupDirectoryForSave != null) {
                deleteTreeQuietly(backupDirectoryForSave);
            }
        }
    }

    private IOException rollback(List<Path> promoted, Map<Path, Path> backups) {
        IOException failure = null;
        for (int index = promoted.size() - 1; index >= 0; index--) {
            Path target = promoted.get(index);
            try {
                Path backup = backups.get(target);
                if (backup == null) {
                    Files.deleteIfExists(target);
                } else {
                    Path temporary = Files.createTempFile(target.getParent(), "otd-rollback-", ".tmp");
                    try {
                        Files.copy(backup, temporary, StandardCopyOption.REPLACE_EXISTING);
                        moveReplacing(temporary, target);
                    } finally {
                        Files.deleteIfExists(temporary);
                    }
                }
            } catch (IOException exception) {
                if (failure == null) {
                    failure = new IOException("One or more WorldConfig files could not be rolled back");
                }
                failure.addSuppressed(exception);
            }
        }
        return failure;
    }

    private static void validateStagedDocument(Path staged, Path target, int expectedVersion)
            throws IOException, InvalidConfigurationException {
        YamlConfiguration validation = loadYaml(staged);
        if (target.getFileName().toString().equals("global.yml")) {
            if (validation.getInt(VERSION_KEY, -1) != expectedVersion
                    || validation.getInt("version", -1) != expectedVersion) {
                throw new IOException("Staged global YAML has an invalid schema version");
            }
        } else if (validation.getString(WORLD_NAME_KEY, "").isBlank()) {
            throw new IOException("Staged world YAML has no logical world name");
        }
    }

    private List<Path> listWorldFiles() {
        if (!Files.isDirectory(worldsDirectory)) {
            return List.of();
        }
        try (var stream = Files.list(worldsDirectory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".yml"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
        } catch (IOException exception) {
            throw new ConfigStorageException("Unable to list world configuration files", exception);
        }
    }

    private Path resolveWorldFile(String worldName) {
        String safeName = sanitizeWorldName(worldName);
        return worldsDirectory.resolve(safeName + "-" + digest(worldName).substring(0, 12) + ".yml");
    }

    private Path resolveVersionedWorldFile(String worldName, String generationId) {
        String safeName = sanitizeWorldName(worldName);
        return worldsDirectory.resolve(".otd-versions")
                .resolve(generationId)
                .resolve(safeName + "-" + digest(worldName).substring(0, 12) + ".yml");
    }

    private Path resolveLegacyWorldFile(String worldName) {
        return worldsDirectory.resolve(sanitizeWorldName(worldName) + ".yml");
    }

    private static String sanitizeWorldName(String worldName) {
        String safeName = worldName.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
        if (safeName.isBlank() || ".".equals(safeName) || "..".equals(safeName)) {
            return "world";
        }
        return safeName;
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

    private static YamlConfiguration loadYaml(Path file) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(Files.readString(file, StandardCharsets.UTF_8));
        return yaml;
    }

    private static Map<String, Object> readSection(ConfigurationSection section) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            if (value instanceof ConfigurationSection child) {
                values.put(key, readSection(child));
            } else if (value instanceof Map<?, ?> map) {
                values.put(key, copyStringMap(map));
            } else if (value instanceof List<?> list) {
                values.put(key, copyList(list));
            } else {
                values.put(key, value);
            }
        }
        return values;
    }

    private static Map<String, Object> copyStringMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("YAML configuration map keys must be strings");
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
            return copyStringMap(map);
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
        if (value instanceof Character || value instanceof Enum<?> || value instanceof UUID) {
            return value.toString();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("YAML configuration map keys must be strings");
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

    private static Map<String, Object> mutableStringMap(Map<String, Object> source) {
        return copyStringMap(source);
    }

    private static List<?> worldNames(Map<String, Object> values) {
        Object raw = values.get("dict");
        if (!(raw instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Composite WorldConfig snapshot must contain a dict object");
        }
        return new ArrayList<>(map.keySet());
    }

    private static int worldMapSize(Map<String, Object> values) {
        return worldNames(values).size();
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteTreeQuietly(Path root) {
        if (!Files.exists(root)) {
            return;
        }
        try (var paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Cleanup failure must not hide the storage result.
                }
            });
        } catch (IOException ignored) {
            // Cleanup failure must not hide the storage result.
        }
    }

    private static String stripYamlSuffix(String filename) {
        return filename.substring(0, filename.length() - ".yml".length());
    }

    private static void requireConfigId(String configId) {
        if (!CONFIG_ID.equals(configId)) {
            throw new IllegalArgumentException("Unsupported configuration ID: " + configId);
        }
    }

    private record WorldFile(String worldName, boolean hasLogicalName, Map<String, Object> values, Path path) {
    }

    public static final class ConfigStorageException extends RuntimeException {
        public ConfigStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
