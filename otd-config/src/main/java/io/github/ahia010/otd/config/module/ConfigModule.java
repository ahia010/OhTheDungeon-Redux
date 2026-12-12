package io.github.ahia010.otd.config.module;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.OtdModule;
import io.github.ahia010.otd.api.config.ConfigurationService;
import io.github.ahia010.otd.config.ConfigMigrationRegistry;
import io.github.ahia010.otd.config.ConfigRepository;
import io.github.ahia010.otd.config.ConfigService;

import java.util.Objects;

/**
 * Publishes the configuration service configured by the plugin composition root.
 *
 * <p>The module receives its repository and migration registry through its
 * constructor. This keeps Paper persistence details outside the configuration
 * domain while allowing the runtime to own the service lifecycle.</p>
 */
public final class ConfigModule implements OtdModule {

    private final ConfigService configService;

    public ConfigModule(ConfigRepository repository, ConfigMigrationRegistry migrations) {
        this.configService = new ConfigService(
                Objects.requireNonNull(repository, "repository"),
                Objects.requireNonNull(migrations, "migrations")
        );
    }

    @Override
    public String id() {
        return "otd:config";
    }

    @Override
    public void initialize(ModuleContext context) {
        Objects.requireNonNull(context, "context")
                .registerService(ConfigurationService.class, configService);
    }
}
