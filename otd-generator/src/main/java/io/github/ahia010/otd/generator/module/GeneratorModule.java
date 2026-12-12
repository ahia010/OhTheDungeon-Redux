package io.github.ahia010.otd.generator.module;

import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.OtdModule;
import io.github.ahia010.otd.api.generation.DungeonGeneratorRegistry;
import io.github.ahia010.otd.generator.registry.DefaultDungeonGeneratorRegistry;

import java.util.Objects;

/**
 * 拥有地牢生成器注册表，并通过公共 API 向其他运行时模块发布服务。
 *
 * <p>后续内置地牢生成器和可选扩展模块通过该注册表注册实现。注册表的创建、发布和
 * 清理均受本模块生命周期约束；模块关闭时清空注册，避免跨插件重载残留实例。</p>
 */
public final class GeneratorModule implements OtdModule {

    private final DefaultDungeonGeneratorRegistry registry = new DefaultDungeonGeneratorRegistry();

    @Override
    public String id() {
        return "otd:generator";
    }

    @Override
    /** 在模块初始化阶段发布注册表公共接口，供其他模块按接口类型获取。 */
    public void initialize(ModuleContext context) {
        Objects.requireNonNull(context, "context")
                .registerService(DungeonGeneratorRegistry.class, registry);
    }

    @Override
    /** 模块停止时清空所有生成器，释放注册表持有的实现引用。 */
    public void shutdown(ModuleContext context) {
        registry.clear();
    }
}
