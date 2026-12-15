package otd.nms;

import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;

public class GetNBTTagCompound {
	public Object get(int level, String name, Object inbt, SpawnPotential sp) {
		NBTWrapper nbt = NBTWrapper.create();
		if (inbt != null) {
			// copy the supplied compound so we don't mutate the shared template
			nbt.mergeCompound((NBTWrapper) inbt);
		}
		return sp.getPotential(sp.getRoguelike(level, name, nbt));
	}
}