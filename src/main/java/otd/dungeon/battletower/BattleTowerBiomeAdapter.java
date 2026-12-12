package otd.dungeon.battletower;

import java.util.HashSet;
import java.util.Set;

import org.bukkit.World;
import org.bukkit.block.Biome;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import otd.MultiVersion;
import otd.lib.BiomeDictionary;
import otd.lib.BiomeDictionary.Type;

/** Converts the legacy Bukkit biome dictionary into generator-domain tags. */
public final class BattleTowerBiomeAdapter {
    private BattleTowerBiomeAdapter() {
    }

    public static Set<BattleTowerBiomeTag> tagsAt(World world, int x, int z) {
        Biome biome = MultiVersion.getBiome(world, x, z);
        Set<Type> biomeTypes = BiomeDictionary.getTypes(biome);
        Set<BattleTowerBiomeTag> tags = new HashSet<>();
        if (biomeTypes.contains(Type.SANDY)) tags.add(BattleTowerBiomeTag.SANDY);
        if (biomeTypes.contains(Type.COLD)) tags.add(BattleTowerBiomeTag.COLD);
        if (biomeTypes.contains(Type.SNOWY)) tags.add(BattleTowerBiomeTag.SNOWY);
        if (biomeTypes.contains(Type.MOUNTAIN)) tags.add(BattleTowerBiomeTag.MOUNTAIN);
        if (biomeTypes.contains(Type.HILLS)) tags.add(BattleTowerBiomeTag.HILLS);
        if (biomeTypes.contains(Type.WET)) tags.add(BattleTowerBiomeTag.WET);
        if (biomeTypes.contains(Type.OCEAN)) tags.add(BattleTowerBiomeTag.OCEAN);
        if (biomeTypes.contains(Type.RIVER)) tags.add(BattleTowerBiomeTag.RIVER);
        if (biomeTypes.contains(Type.JUNGLE)) tags.add(BattleTowerBiomeTag.JUNGLE);
        if (biomeTypes.contains(Type.PLAINS)) tags.add(BattleTowerBiomeTag.PLAINS);
        return tags;
    }
}
