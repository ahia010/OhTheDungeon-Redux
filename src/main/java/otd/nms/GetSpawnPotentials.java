package otd.nms;

import java.util.Random;

import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;
import forge_sandbox.greymerk.roguelike.worldgen.spawners.Spawnable;
import forge_sandbox.greymerk.roguelike.worldgen.spawners.Spawner;

public class GetSpawnPotentials {
	public Object get(Random rand, int level, Spawnable s) {
		return getInner(rand, level, s);
	}

	private Object getInner(Random rand, int level, Spawnable s) {
		if (s.type != null) {
			SpawnPotential potential = new SpawnPotential(Spawner.getName(s.type));
			return potential.getNBTTagList(rand, level);
		}

		NBTWrapper root = NBTWrapper.create();
		NBTCompoundList potentials = root.getCompoundList("SpawnPotentials");

		for (SpawnPotential potential : s.potentials) {
			NBTWrapper nbt = (NBTWrapper) potential.getNBTTagCompound(level);
			NBTWrapper holder = potentials.addCompound();
			holder.getOrCreateCompound("data").mergeCompound(nbt);
			holder.setInteger("weight", potential.weight);
		}

		return root;
	}
}
