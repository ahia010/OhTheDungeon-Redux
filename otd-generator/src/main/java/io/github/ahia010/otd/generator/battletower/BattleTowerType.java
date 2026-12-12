package io.github.ahia010.otd.generator.battletower;

/** Stable platform-neutral Battle Tower theme identifiers and legacy ordinals. */
public enum BattleTowerType {
    NULL(0),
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

    public static BattleTowerType fromLegacyOrdinal(int ordinal) {
        return switch (ordinal) {
            case 0 -> NULL;
            case 1 -> COBBLESTONE;
            case 2 -> MOSSY_COBBLESTONE;
            case 3 -> SANDSTONE;
            case 4 -> ICE;
            case 5 -> SMOOTH_STONE;
            case 6 -> NETHERRACK;
            case 7 -> JUNGLE;
            default -> throw new ArrayIndexOutOfBoundsException(ordinal);
        };
    }
}
