package io.github.ahia010.otd.generator.battletower;

/** Complete platform-neutral decision for one sampled Battle Tower chunk. */
public record BattleTowerSpawnDecision(BattleTowerType type, boolean underground) {
    public BattleTowerSpawnDecision {
        if (type == null) throw new NullPointerException("type");
    }

    public int legacyOrdinal() { return type.legacyOrdinal(); }
}
