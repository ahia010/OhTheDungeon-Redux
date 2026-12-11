package io.github.ahia010.otd.generator.random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SeededRandomTest {

    @Test
    void sameSeedProducesSameSequence() {
        SeededRandom first = new SeededRandom(2603L);
        SeededRandom second = new SeededRandom(2603L);

        for (int index = 0; index < 100; index++) {
            assertEquals(first.nextInt(1_000_000), second.nextInt(1_000_000));
        }
    }

    @Test
    void differentSeedsProduceDifferentInitialValues() {
        SeededRandom first = new SeededRandom(1L);
        SeededRandom second = new SeededRandom(2L);

        assertNotEquals(first.nextLong(), second.nextLong());
    }
}
