package io.github.ahia010.otd.generator.random;

import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/**
 * Deterministic weighted selection for platform-independent generation logic.
 *
 * <p>Non-positive weights are ignored to preserve the legacy
 * {@code RandomCollection} behavior. Non-finite weights, null values and
 * cumulative precision overflow are rejected explicitly. Instances are not
 * thread-safe; create one per generation operation.</p>
 *
 * @param <T> selected value type
 */
public final class WeightedSelector<T> {

    private final NavigableMap<Double, T> cumulativeEntries = new TreeMap<>();
    private final RandomGenerator random;
    private double totalWeight;

    public WeightedSelector(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Adds a value to the weighted pool.
     *
     * @param weight positive finite weight; non-positive values are ignored
     * @param value non-null selected value
     * @return this selector
     */
    public WeightedSelector<T> add(double weight, T value) {
        if (!Double.isFinite(weight)) {
            throw new IllegalArgumentException("weight must be finite");
        }
        if (weight <= 0.0D) {
            return this;
        }

        Objects.requireNonNull(value, "value");
        double nextTotal = totalWeight + weight;
        if (!Double.isFinite(nextTotal) || nextTotal <= totalWeight) {
            throw new IllegalArgumentException("weight cannot be represented in the cumulative total");
        }

        cumulativeEntries.put(nextTotal, value);
        totalWeight = nextTotal;
        return this;
    }

    public boolean isEmpty() {
        return cumulativeEntries.isEmpty();
    }

    public int size() {
        return cumulativeEntries.size();
    }

    public double totalWeight() {
        return totalWeight;
    }

    /**
     * Selects one value proportionally to its configured weight.
     */
    public Optional<T> choose() {
        if (isEmpty()) {
            return Optional.empty();
        }

        double value = random.nextDouble(totalWeight);
        var entry = cumulativeEntries.higherEntry(value);
        if (entry == null) {
            throw new IllegalStateException("Random generator returned a value outside the configured bound");
        }
        return Optional.of(entry.getValue());
    }
}
