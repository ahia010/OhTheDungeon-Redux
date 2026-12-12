package io.github.ahia010.otd.generator.random;

import java.util.SplittableRandom;

/**
 * Deterministic random source for platform-independent generation planning.
 * Create a new instance per generation request; do not share across threads.
 */
public final class SeededRandom {

    private final SplittableRandom random;

    public SeededRandom(long seed) {
        this.random = new SplittableRandom(seed);
    }

    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    public int nextInt(int origin, int bound) {
        return random.nextInt(origin, bound);
    }

    public long nextLong() {
        return random.nextLong();
    }

    public boolean nextBoolean() {
        return random.nextBoolean();
    }
}
