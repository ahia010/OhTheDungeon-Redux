package otd.nms;

import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;

public class GetPotential {

	public Object get(Object mob, SpawnPotential sp) {
		return getInner(mob, sp);
	}

	private Object getInner(Object mob, SpawnPotential sp) {
		NBTWrapper potential = NBTWrapper.create();
		potential.getOrCreateCompound("entity").mergeCompound((NBTWrapper) mob);

		NBTWrapper custom_spawn_rules = potential.getOrCreateCompound("custom_spawn_rules");
		NBTWrapper sky_light_limit = custom_spawn_rules.getOrCreateCompound("sky_light_limit");
		sky_light_limit.setInteger("min_inclusive", 0);
		sky_light_limit.setInteger("max_inclusive", 15);
		NBTWrapper block_light_limit = custom_spawn_rules.getOrCreateCompound("block_light_limit");
		block_light_limit.setInteger("min_inclusive", 0);
		block_light_limit.setInteger("max_inclusive", 15);
		return potential;
	}
}
