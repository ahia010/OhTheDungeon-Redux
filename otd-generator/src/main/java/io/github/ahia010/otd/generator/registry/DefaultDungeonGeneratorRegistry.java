package io.github.ahia010.otd.generator.registry;

import io.github.ahia010.otd.api.generation.DungeonGenerator;
import io.github.ahia010.otd.api.generation.DungeonGeneratorRegistry;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Thread-safe registry for generation providers. */
public final class DefaultDungeonGeneratorRegistry implements DungeonGeneratorRegistry {

    private final ConcurrentMap<String, DungeonGenerator> generators = new ConcurrentHashMap<>();

    public void register(DungeonGenerator generator) {
        Objects.requireNonNull(generator, "generator");
        String id = Objects.requireNonNull(generator.id(), "generator.id()");
        if (id.isBlank()) {
            throw new IllegalArgumentException("generator id must not be blank");
        }

        DungeonGenerator previous = generators.putIfAbsent(id, generator);
        if (previous != null) {
            throw new IllegalStateException("A dungeon generator is already registered with id: " + id);
        }
    }

    public Optional<DungeonGenerator> find(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(generators.get(id));
    }

    public List<String> ids() {
        return generators.keySet().stream().sorted(Comparator.naturalOrder()).toList();
    }

    public int size() {
        return generators.size();
    }

    /** Clears all providers when the owning generator module shuts down. */
    public void clear() {
        generators.clear();
    }
}
