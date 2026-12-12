package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoguelikeThemeSelectorTest {

    @Test
    void matchesLegacyListFilteringAndRandomSelectionForEveryThemeCombination() {
        RoguelikeTheme[] themes = RoguelikeTheme.values();

        for (int mask = 0; mask < (1 << themes.length); mask++) {
            Set<RoguelikeTheme> enabled = enabledForMask(mask);
            for (long seed = 0; seed < 48; seed++) {
                Random expectedRandom = new Random(seed);
                Random actualRandom = new Random(seed);

                if (enabled.isEmpty()) {
                    assertThrows(IllegalArgumentException.class,
                            () -> legacySelect(expectedRandom, enabled));
                    assertThrows(IllegalArgumentException.class,
                            () -> RoguelikeThemeSelector.select(actualRandom, enabled));
                    assertEquals(expectedRandom.nextInt(), actualRandom.nextInt(),
                            "Empty theme set consumed randomness for seed=" + seed);
                    continue;
                }

                RoguelikeTheme expected = legacySelect(expectedRandom, enabled);
                RoguelikeTheme actual = RoguelikeThemeSelector.select(actualRandom, enabled);

                assertEquals(expected, actual,
                        "Theme mismatch for mask=" + mask + ", seed=" + seed);
                assertEquals(expectedRandom.nextInt(), actualRandom.nextInt(),
                        "Random stream mismatch for mask=" + mask + ", seed=" + seed);
            }
        }
    }

    @Test
    void returnsTheLegacyCandidateOrderRegardlessOfSetIterationOrder() {
        Set<RoguelikeTheme> enabled = EnumSet.of(
                RoguelikeTheme.RARE,
                RoguelikeTheme.FOREST,
                RoguelikeTheme.HOUSE,
                RoguelikeTheme.ICE,
                RoguelikeTheme.BUNKER
        );

        assertEquals(
                List.of(
                        RoguelikeTheme.HOUSE,
                        RoguelikeTheme.BUNKER,
                        RoguelikeTheme.FOREST,
                        RoguelikeTheme.ICE,
                        RoguelikeTheme.RARE
                ),
                RoguelikeThemeSelector.enabledInLegacyOrder(enabled)
        );
    }

    @Test
    void emptyThemeSetRetainsLegacyZeroBoundExceptionAndConsumesNoRandomValue() {
        Random expected = new Random(2026L);
        Random actual = new Random(2026L);

        assertThrows(IllegalArgumentException.class, () -> legacySelect(expected, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> RoguelikeThemeSelector.select(actual, Set.of()));

        assertEquals(expected.nextInt(), actual.nextInt());
    }

    private static Set<RoguelikeTheme> enabledForMask(int mask) {
        EnumSet<RoguelikeTheme> enabled = EnumSet.noneOf(RoguelikeTheme.class);
        RoguelikeTheme[] themes = RoguelikeTheme.values();
        for (int bit = 0; bit < themes.length; bit++) {
            if ((mask & (1 << bit)) != 0) {
                enabled.add(themes[bit]);
            }
        }
        return enabled;
    }

    /** Reference transcription of the old ArrayList insertion and selection order. */
    private static RoguelikeTheme legacySelect(Random random, Set<RoguelikeTheme> enabled) {
        List<RoguelikeTheme> candidates = new ArrayList<>();
        if (enabled.contains(RoguelikeTheme.HOUSE)) candidates.add(RoguelikeTheme.HOUSE);
        if (enabled.contains(RoguelikeTheme.DESERT)) candidates.add(RoguelikeTheme.DESERT);
        if (enabled.contains(RoguelikeTheme.BUNKER)) candidates.add(RoguelikeTheme.BUNKER);
        if (enabled.contains(RoguelikeTheme.JUNGLE)) candidates.add(RoguelikeTheme.JUNGLE);
        if (enabled.contains(RoguelikeTheme.SWAMP)) candidates.add(RoguelikeTheme.SWAMP);
        if (enabled.contains(RoguelikeTheme.MOUNTAIN)) candidates.add(RoguelikeTheme.MOUNTAIN);
        if (enabled.contains(RoguelikeTheme.FOREST)) candidates.add(RoguelikeTheme.FOREST);
        if (enabled.contains(RoguelikeTheme.MESA)) candidates.add(RoguelikeTheme.MESA);
        if (enabled.contains(RoguelikeTheme.ICE)) candidates.add(RoguelikeTheme.ICE);
        if (enabled.contains(RoguelikeTheme.RUIN)) candidates.add(RoguelikeTheme.RUIN);
        if (enabled.contains(RoguelikeTheme.RARE)) candidates.add(RoguelikeTheme.RARE);

        return candidates.get(random.nextInt(candidates.size()));
    }
}
