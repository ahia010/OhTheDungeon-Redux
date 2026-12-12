package io.github.ahia010.otd.generator.battletower;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Plans successful loot rolls without depending on a platform item type. */
public final class BattleTowerLootSelector {

    private BattleTowerLootSelector() {
    }

    public static List<LootRoll> select(List<LootRule> rules, RandomGenerator random) {
        List<LootRoll> rolls = new ArrayList<>();
        for (int index = 0; index < rules.size(); index++) {
            LootRule rule = rules.get(index);
            if (random.nextDouble() < rule.chance()) {
                int amount = rule.min() + random.nextInt(rule.max() - rule.min() + 1);
                rolls.add(new LootRoll(index, amount));
            }
        }
        return List.copyOf(rolls);
    }

    public record LootRule(double chance, int min, int max) {
    }

    public record LootRoll(int ruleIndex, int amount) {
    }
}
