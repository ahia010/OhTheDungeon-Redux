package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerTypeSelectorTest {

    private static final BattleTowerBiomeTag[] TAGS = BattleTowerBiomeTag.values();

    @Test
    void matchesLegacyThemeSelectionForEveryBiomeTagCombinationAndFixedSeed() {
        for (int mask = 0; mask < (1 << TAGS.length); mask++) {
            Set<BattleTowerBiomeTag> tags = tagsForMask(mask);
            for (long seed = 0; seed < 64; seed++) {
                Random expectedRandom = new Random(seed);
                Random actualRandom = new Random(seed);

                int expectedType = legacySelect(expectedRandom, tags);
                BattleTowerType actualType = BattleTowerTypeSelector.select(actualRandom, tags);

                assertEquals(expectedType, actualType.legacyOrdinal(),
                        "Theme mismatch for tag mask " + mask + " and seed " + seed);
            }
        }
    }

    @Test
    void preservesRandomConsumptionWhenFollowingThemeSelectionWithUndergroundChoice() {
        for (int mask = 0; mask < (1 << TAGS.length); mask++) {
            Set<BattleTowerBiomeTag> tags = tagsForMask(mask);
            for (long seed = 0; seed < 32; seed++) {
                Random expectedRandom = new Random(seed);
                Random actualRandom = new Random(seed);

                int expectedType = legacySelect(expectedRandom, tags);
                boolean expectedUnderground = legacyUnderground(expectedRandom, 78, 5);

                BattleTowerType actualType = BattleTowerTypeSelector.select(actualRandom, tags);
                boolean actualUnderground = BattleTowerTypeSelector.chooseUnderground(actualRandom, 78, 5);

                assertEquals(expectedType, actualType.legacyOrdinal());
                assertEquals(expectedUnderground, actualUnderground,
                        "Random stream mismatch for tag mask " + mask + " and seed " + seed);
            }
        }
    }

    @Test
    void doesNotResolveBiomeTagsWhenRareThemeRollSucceeds() {
        long rareSeed = -1L;
        for (long seed = 0; seed < 10_000; seed++) {
            if (new Random(seed).nextInt(100) == 0) {
                rareSeed = seed;
                break;
            }
        }
        if (rareSeed < 0) {
            throw new AssertionError("Could not find a deterministic rare-theme seed");
        }

        java.util.concurrent.atomic.AtomicBoolean resolved = new java.util.concurrent.atomic.AtomicBoolean();
        BattleTowerType selected = BattleTowerTypeSelector.selectLazy(new Random(rareSeed), () -> {
            resolved.set(true);
            return Set.of(BattleTowerBiomeTag.JUNGLE);
        });

        assertEquals(BattleTowerType.NETHERRACK, selected);
        assertEquals(false, resolved.get());
    }

    @Test
    void doesNotConsumeRandomForUndergroundChoiceBelowThreshold() {
        Random expected = new Random(17L);
        Random actual = new Random(17L);

        assertEquals(false, BattleTowerTypeSelector.chooseUnderground(actual, 10, 5));
        assertEquals(expected.nextInt(), actual.nextInt());
    }

    @Test
    void rejectsNullInputs() {
        assertThrows(NullPointerException.class,
                () -> BattleTowerTypeSelector.select(null, Set.of()));
        assertThrows(NullPointerException.class,
                () -> BattleTowerTypeSelector.select(new Random(1L), null));
        assertThrows(NullPointerException.class,
                () -> BattleTowerTypeSelector.chooseUnderground(null, 80, 5));
    }

    private static Set<BattleTowerBiomeTag> tagsForMask(int mask) {
        EnumSet<BattleTowerBiomeTag> tags = EnumSet.noneOf(BattleTowerBiomeTag.class);
        for (int bit = 0; bit < TAGS.length; bit++) {
            if ((mask & (1 << bit)) != 0) {
                tags.add(TAGS[bit]);
            }
        }
        return tags;
    }

    /** Reference transcription of BattleTowerPopulator's original integer HashSet logic. */
    private static int legacySelect(Random random, Set<BattleTowerBiomeTag> tags) {
        if (random.nextInt(100) == 0) {
            return 6;
        }

        Set<Integer> candidates = new HashSet<>();
        if (tags.contains(BattleTowerBiomeTag.SANDY)) candidates.add(3);
        if (tags.contains(BattleTowerBiomeTag.COLD)) candidates.add(4);
        if (tags.contains(BattleTowerBiomeTag.SNOWY)) candidates.add(4);
        if (tags.contains(BattleTowerBiomeTag.MOUNTAIN)) candidates.add(5);
        if (tags.contains(BattleTowerBiomeTag.HILLS)) candidates.add(5);
        if (tags.contains(BattleTowerBiomeTag.WET)) candidates.add(2);
        if (tags.contains(BattleTowerBiomeTag.OCEAN)) candidates.add(2);
        if (tags.contains(BattleTowerBiomeTag.RIVER)) candidates.add(2);
        if (tags.contains(BattleTowerBiomeTag.JUNGLE)) candidates.add(7);
        if (tags.contains(BattleTowerBiomeTag.PLAINS)) candidates.add(1);

        Integer selected = null;
        if (!candidates.isEmpty()) {
            int selectedIndex = random.nextInt(candidates.size());
            int index = 0;
            for (Integer candidate : candidates) {
                if (index == selectedIndex) {
                    selected = candidate;
                }
                index++;
            }
        }
        return selected == null ? 1 : selected;
    }

    private static boolean legacyUnderground(Random random, int surfaceY, int configuredBottom) {
        boolean underground = false;
        if (surfaceY > configuredBottom + 5) {
            underground = random.nextBoolean();
        }
        return underground;
    }
}
