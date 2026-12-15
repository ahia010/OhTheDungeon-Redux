package otd.nms;

import java.util.Random;

import forge_sandbox.greymerk.roguelike.treasure.loot.Equipment;
import forge_sandbox.greymerk.roguelike.treasure.loot.Quality;
import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;
import forge_sandbox.greymerk.roguelike.worldgen.spawners.Spawner;

public class GetNBTTagList {
	public Object get(Random rand, int level, SpawnPotential sp) {
		NBTWrapper root = NBTWrapper.create();
		NBTCompoundList potentials = root.getCompoundList("SpawnPotentials");

		if (sp.name.equals(Spawner.getName(Spawner.ZOMBIE))) {
			for (int i = 0; i < 24; ++i) {
				NBTWrapper mob = NBTWrapper.create();
				mob = (NBTWrapper) sp.getRoguelike(level, sp.name, mob);

				Equipment tool;
				switch (rand.nextInt(4)) {
				case 0:
					tool = Equipment.SHOVEL;
					break;
				case 1:
					tool = Equipment.AXE;
					break;
				case 2:
					tool = Equipment.PICK;
					break;
				case 3:
					tool = Equipment.SPEAR;
					break;
				default:
					tool = Equipment.PICK;
					break;
				}

				mob = (NBTWrapper) sp.equipHands(mob,
						Equipment.getName(tool, Quality.getToolQuality(rand, level)), "minecraft:shield");
				mob = (NBTWrapper) sp.equipArmour(mob, rand, level);

				NBTWrapper data = potentials.addCompound();
				data.getOrCreateCompound("data").mergeCompound((NBTWrapper) sp.getPotential(mob));
				data.setInteger("weight", sp.weight);
			}

			return root;
		}

		if (sp.name.equals(Spawner.getName(Spawner.SKELETON))) {
			for (int i = 0; i < 12; ++i) {
				NBTWrapper mob = NBTWrapper.create();
				mob = (NBTWrapper) sp.getRoguelike(level, sp.name, mob);
				mob = (NBTWrapper) sp.equipHands(mob, "minecraft:bow", null);
				mob = (NBTWrapper) sp.equipArmour(mob, rand, level);

				NBTWrapper data = potentials.addCompound();
				data.getOrCreateCompound("data").mergeCompound((NBTWrapper) sp.getPotential(mob));
				data.setInteger("weight", sp.weight);
			}

			return root;
		}

		{
			NBTWrapper data = potentials.addCompound();
			data.getOrCreateCompound("data")
					.mergeCompound((NBTWrapper) sp.getPotential(sp.getRoguelike(level, sp.name, NBTWrapper.create())));
			data.setInteger("weight", sp.weight);
			return root;
		}
	}
}