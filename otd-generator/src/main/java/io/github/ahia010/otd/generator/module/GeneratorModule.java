package io.github.ahia010.otd.generator.module;

import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.OtdModule;
import io.github.ahia010.otd.api.generation.DungeonGeneratorRegistry;
import io.github.ahia010.otd.generator.registry.DefaultDungeonGeneratorRegistry;

import java.util.Objects;

/**
 * Owns the generator registry and exposes it to other runtime modules.
 *
 * <p>Generator implementations are registered through this service by future
 * built-in dungeon generators and optional generator modules. The registry
 * lifetime is bounded by this module's lifecycle.</p>
 */
public final class GeneratorModule implements OtdModule {

    private final DefaultDungeonGeneratorRegistry registry = new DefaultDungeonGeneratorRegistry();

    @Override
    public String id() {
        return "otd:generator";
    }

    @Override
    public void initialize(ModuleContext context) {
        Objects.requireNonNull(context, "context")
                .registerService(DungeonGeneratorRegistry.class, registry);
    }

    @Override
    public void shutdown(ModuleContext context) {
        registry.clear();
    }
}
