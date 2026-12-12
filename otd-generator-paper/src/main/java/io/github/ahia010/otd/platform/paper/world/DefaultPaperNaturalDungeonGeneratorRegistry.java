package io.github.ahia010.otd.platform.paper.world;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 线程安全的 Paper 自然地牢执行器注册表。
 *
 * <p>注册由插件组合根在启用阶段完成，运行时允许安全查询。插件关闭时由同一组合根
 * 调用 {@link #clear()}，避免服务注册表继续引用上一轮插件实例。</p>
 */
public final class DefaultPaperNaturalDungeonGeneratorRegistry
        implements PaperNaturalDungeonGeneratorRegistry {

    private final ConcurrentMap<String, PaperNaturalDungeonGenerator> generators =
            new ConcurrentHashMap<>();

    @Override
    public void register(PaperNaturalDungeonGenerator generator) {
        Objects.requireNonNull(generator, "generator");
        String id = Objects.requireNonNull(generator.id(), "generator.id()");
        if (id.isBlank()) {
            throw new IllegalArgumentException("generator id must not be blank");
        }
        if (generators.putIfAbsent(id, generator) != null) {
            throw new IllegalStateException("A Paper natural dungeon generator is already registered: " + id);
        }
    }

    @Override
    public Optional<PaperNaturalDungeonGenerator> find(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(generators.get(id));
    }

    @Override
    public List<String> ids() {
        return generators.keySet().stream().sorted(Comparator.naturalOrder()).toList();
    }

    @Override
    public boolean contains(String id) {
        return find(id).isPresent();
    }

    @Override
    public int size() {
        return generators.size();
    }

    @Override
    public void clear() {
        generators.clear();
    }
}
