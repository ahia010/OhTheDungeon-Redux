package io.github.ahia010.otd.generator.battletower;

import java.util.Comparator;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Pure selection rules for the legacy OTD Battle Tower themes.
 *
 * <p>This class contains no Bukkit types. The platform adapter translates its
 * biome dictionary into {@link BattleTowerBiomeTag} values and performs the
 * actual terrain sampling and tower construction.</p>
 *
 * <p>Candidate ordering intentionally follows the historical HashSet iteration
 * order for the integer theme indexes 1 through 7. Those values occupy
 * ascending buckets in the legacy HashSet, so the sorted set preserves the
 * existing seeded choice sequence.</p>
 */
public final class BattleTowerTypeSelector {

    private static final int RARE_CHANCE_BOUND = 100;

    private static final Comparator<BattleTowerType> LEGACY_ORDER =
            Comparator.comparingInt(BattleTowerType::legacyOrdinal);

    private BattleTowerTypeSelector() {
    }

    /**
     * Selects a tower theme while preserving the legacy random-call sequence.
     * The rare Netherrack theme is selected when the first random draw is zero.
     * If no biome tag maps to a theme, the legacy Cobblestone default is used
     * without consuming a second random draw.
     */
    public static BattleTowerType select(Random random, Set<BattleTowerBiomeTag> biomeTags) {
        Objects.requireNonNull(biomeTags, "biomeTags");
        return selectLazy(random, () -> biomeTags);
    }

    /**
     * Selects a theme while resolving biome tags lazily. The legacy code did
     * not query the biome dictionary when the rare Netherrack roll succeeded;
     * using a supplier preserves that behavior and avoids unnecessary world
     * reads on the rare path.
     */
    public static BattleTowerType selectLazy(
            Random random,
            Supplier<Set<BattleTowerBiomeTag>> biomeTagsSupplier
    ) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(biomeTagsSupplier, "biomeTagsSupplier");

        if (random.nextInt(RARE_CHANCE_BOUND) == 0) {
            return BattleTowerType.NETHERRACK;
        }

        Set<BattleTowerBiomeTag> biomeTags = Objects.requireNonNull(
                biomeTagsSupplier.get(),
                "biomeTagsSupplier result"
        );
        NavigableSet<BattleTowerType> candidates = new TreeSet<>(LEGACY_ORDER);
        if (biomeTags.contains(BattleTowerBiomeTag.SANDY)) {
            candidates.add(BattleTowerType.SANDSTONE);
        }
        if (biomeTags.contains(BattleTowerBiomeTag.COLD)
                || biomeTags.contains(BattleTowerBiomeTag.SNOWY)) {
            candidates.add(BattleTowerType.ICE);
        }
        if (biomeTags.contains(BattleTowerBiomeTag.MOUNTAIN)
                || biomeTags.contains(BattleTowerBiomeTag.HILLS)) {
            candidates.add(BattleTowerType.SMOOTH_STONE);
        }
        if (biomeTags.contains(BattleTowerBiomeTag.WET)
                || biomeTags.contains(BattleTowerBiomeTag.OCEAN)
                || biomeTags.contains(BattleTowerBiomeTag.RIVER)) {
            candidates.add(BattleTowerType.MOSSY_COBBLESTONE);
        }
        if (biomeTags.contains(BattleTowerBiomeTag.JUNGLE)) {
            candidates.add(BattleTowerType.JUNGLE);
        }
        if (biomeTags.contains(BattleTowerBiomeTag.PLAINS)) {
            candidates.add(BattleTowerType.COBBLESTONE);
        }

        if (candidates.isEmpty()) {
            return BattleTowerType.COBBLESTONE;
        }

        int selectedIndex = random.nextInt(candidates.size());
        int currentIndex = 0;
        for (BattleTowerType candidate : candidates) {
            if (currentIndex++ == selectedIndex) {
                return candidate;
            }
        }

        throw new IllegalStateException("Battle tower candidate selection was inconsistent");
    }

    /**
     * Preserves the legacy underground choice: only chunks whose sampled
     * surface height is more than five blocks above the configured bottom
     * consume a random boolean.
     */
    public static boolean chooseUnderground(Random random, int surfaceY, int configuredBottom) {
        Objects.requireNonNull(random, "random");
        return surfaceY > configuredBottom + 5 && random.nextBoolean();
    }
}
