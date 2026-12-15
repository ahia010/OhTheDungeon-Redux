package otd.nms;

import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;

public class EquipHands {
	public Object get(Object mob, String weapon, String offhand, SpawnPotential sp) {
		NBTWrapper nbt = (NBTWrapper) mob;
		NBTWrapper equipment = nbt.getOrCreateCompound("equipment");

		if (weapon != null) {
			equipment.getOrCreateCompound("mainhand").mergeCompound((NBTWrapper) sp.getItem(weapon));
		}
		if (offhand != null) {
			equipment.getOrCreateCompound("offhand").mergeCompound((NBTWrapper) sp.getItem(offhand));
		}
		return nbt;
	}
}