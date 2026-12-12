package io.github.ahia010.otd.generator.random;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedSelectorTest {

    @Test
    void emptySelectorHasNoChoice() {
        WeightedSelector<String> selector = new WeightedSelector<>(new Random(1L));

        assertTrue(selector.isEmpty());
        assertEquals(Optional.empty(), selector.choose());
    }

    @Test
    void ignoresNonPositiveWeightsLikeLegacySelector() {
        WeightedSelector<String> selector = new WeightedSelector<String>(new Random(1L))
                .add(0.0D, "zero")
                .add(-3.0D, "negative");

        assertTrue(selector.isEmpty());
        assertEquals(0.0D, selector.totalWeight());
    }

    @Test
    void rejectsNonFiniteWeights() {
        WeightedSelector<String> selector = new WeightedSelector<>(new Random(1L));

        assertThrows(IllegalArgumentException.class, () -> selector.add(Double.NaN, "nan"));
        assertThrows(IllegalArgumentException.class, () -> selector.add(Double.POSITIVE_INFINITY, "infinity"));
    }

    @Test
    void rejectsNullValuesForPositiveWeights() {
        WeightedSelector<String> selector = new WeightedSelector<>(new Random(1L));

        assertThrows(NullPointerException.class, () -> selector.add(1.0D, null));
    }

    @Test
    void returnsOnlyRegisteredValues() {
        WeightedSelector<String> selector = new WeightedSelector<String>(new Random(2603L))
                .add(1.0D, "common")
                .add(4.0D, "rare");

        assertFalse(selector.isEmpty());
        for (int index = 0; index < 1_000; index++) {
            String selected = selector.choose().orElseThrow();
            assertTrue(selected.equals("common") || selected.equals("rare"));
        }
        assertEquals(2, selector.size());
        assertEquals(5.0D, selector.totalWeight());
    }

    @Test
    void sameSeedProducesSameSelectionSequence() {
        WeightedSelector<String> first = new WeightedSelector<String>(new Random(99L))
                .add(2.0D, "a")
                .add(3.0D, "b");
        WeightedSelector<String> second = new WeightedSelector<String>(new Random(99L))
                .add(2.0D, "a")
                .add(3.0D, "b");

        for (int index = 0; index < 100; index++) {
            assertEquals(first.choose(), second.choose());
        }
    }
}
