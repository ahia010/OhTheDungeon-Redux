package io.github.ahia010.otd.generator.roguelike;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Pure theme filtering and seeded selection for the legacy Roguelike dungeon.
 *
 * <p>The enum declaration order is the historical candidate insertion order
 * used by {@code RoguelikePopulator.generateDungeonWithRandomTheme()}.
 * Exactly one bounded random draw is used to choose a theme. An empty enabled
 * set still reaches {@link RandomGenerator#nextInt(int)} with a zero bound,
 * retaining the legacy {@link IllegalArgumentException} behavior.</p>
 */
public final class RoguelikeThemeSelector {

    private RoguelikeThemeSelector() {
    }

    /** Returns enabled themes in the legacy order, without consuming randomness. */
    public static List<RoguelikeTheme> enabledInLegacyOrder(Set<RoguelikeTheme> enabledThemes) {
        Objects.requireNonNull(enabledThemes, "enabledThemes");
        List<RoguelikeTheme> enabled = new ArrayList<>();
        for (RoguelikeTheme theme : RoguelikeTheme.values()) {
            if (enabledThemes.contains(theme)) {
                enabled.add(theme);
            }
        }
        return List.copyOf(enabled);
    }

    /** Selects one enabled theme using exactly one bounded draw from the caller's random stream. */
    public static RoguelikeTheme select(
            RandomGenerator random,
            Set<RoguelikeTheme> enabledThemes
    ) {
        Objects.requireNonNull(random, "random");
        List<RoguelikeTheme> enabled = enabledInLegacyOrder(enabledThemes);
        return enabled.get(random.nextInt(enabled.size()));
    }
}
