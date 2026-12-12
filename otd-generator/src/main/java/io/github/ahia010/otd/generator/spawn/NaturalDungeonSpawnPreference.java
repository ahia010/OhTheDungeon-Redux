package io.github.ahia010.otd.generator.spawn;

/** Plain enable/weight preference projected from a world's legacy config. */
public record NaturalDungeonSpawnPreference(
        String generatorId,
        boolean enabled,
        double weight
) {
    public NaturalDungeonSpawnPreference {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        if (!Double.isFinite(weight)) {
            throw new IllegalArgumentException("weight must be finite");
        }
    }
}
