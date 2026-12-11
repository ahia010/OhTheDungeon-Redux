package io.github.ahia010.otd.generator.random;

import otd.util.RandomCollection;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyRandomCollectionCompatibilityTest {

    @Test
    void preservesLegacySelectionSequenceForValidWeights() {
        RandomCollection<String> legacy = new RandomCollection<>(new Random(20261212L));
        WeightedSelector<String> current = new WeightedSelector<>(new Random(20261212L));

        legacy.add(1.0D, "common");
        current.add(1.0D, "common");
        legacy.add(2.5D, "uncommon");
        current.add(2.5D, "uncommon");
        legacy.add(0.25D, "rare");
        current.add(0.25D, "rare");

        for (int index = 0; index < 10_000; index++) {
            assertEquals(legacy.next(), current.choose().orElseThrow());
        }
    }

    @Test
    void preservesLegacyTreatmentOfNonPositiveWeights() {
        RandomCollection<String> legacy = new RandomCollection<>(new Random(77L));
        WeightedSelector<String> current = new WeightedSelector<>(new Random(77L));

        legacy.add(-1.0D, "ignored-negative");
        current.add(-1.0D, "ignored-negative");
        legacy.add(0.0D, "ignored-zero");
        current.add(0.0D, "ignored-zero");
        legacy.add(3.0D, "only-choice");
        current.add(3.0D, "only-choice");

        for (int index = 0; index < 100; index++) {
            assertEquals(legacy.next(), current.choose().orElseThrow());
        }
    }

    @Test
    void representsLegacyEmptySelectionAsOptional() {
        RandomCollection<String> legacy = new RandomCollection<>(new Random(1L));
        WeightedSelector<String> current = new WeightedSelector<>(new Random(1L));

        assertNull(legacy.next());
        assertEquals(java.util.Optional.empty(), current.choose());
    }
}
