package io.github.ahia010.otd.generator.battletower;

/**
 * Battle tower material theme identifiers.
 *
 * <p>The legacy generator receives the corresponding ordinal from its
 * historical {@code TowerTypes} enum. Explicit values keep that bridge stable
 * even if this enum's declaration order changes.</p>
 */
public enum BattleTowerType {
    COBBLESTONE(1),
    MOSSY_COBBLESTONE(2),
    SANDSTONE(3),
    ICE(4),
    SMOOTH_STONE(5),
    NETHERRACK(6),
    JUNGLE(7);

    private final int legacyOrdinal;

    BattleTowerType(int legacyOrdinal) {
        this.legacyOrdinal = legacyOrdinal;
    }

    public int legacyOrdinal() {
        return legacyOrdinal;
    }
}
