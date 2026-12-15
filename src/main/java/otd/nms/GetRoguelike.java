package otd.nms;

import forge_sandbox.greymerk.roguelike.worldgen.spawners.SpawnPotential;
import otd.config.WorldConfig;

public class GetRoguelike {
	public Object get(int level, String type, Object otag, SpawnPotential sp) {
		return getInner(level, type, otag, sp);
	}

	private Object getInner(int level, String type, Object otag, SpawnPotential sp) {
		NBTWrapper tag = (NBTWrapper) otag;
		tag.setString("id", type);

		if (!(WorldConfig.wc.rogueSpawners && sp.equip))
			return tag;

		NBTCompoundList activeEffects = tag.getCompoundList("active_effects");
		NBTWrapper buff = activeEffects.addCompound();
		buff.setString("id", "minecraft:mining_fatigue");
		buff.setByte("amplifier", (byte) level);
		buff.setInteger("duration", 10);
		buff.setBoolean("ambient", false);

		return tag;
	}
}