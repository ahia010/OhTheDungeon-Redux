package otd.nms;

import java.util.*;

/**
 * NBT 复合对象列表 —— 替代 item-nbt-api 的 NBTCompoundList。
 * 内部使用 List<NBTWrapper> 存储。
 */
public class NBTCompoundList {

	private List<NBTWrapper> compounds = new ArrayList<>();

	/** 添加复合对象并返回 */
	public NBTWrapper addCompound() {
		NBTWrapper compound = new NBTWrapper();
		compounds.add(compound);
		return compound;
	}

	/** 获取指定索引的复合对象 */
	public NBTWrapper get(int index) {
		return compounds.get(index);
	}

	/** 列表大小 */
	public int size() {
		return compounds.size();
	}
}

