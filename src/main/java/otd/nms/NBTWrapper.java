package otd.nms;

import java.util.*;

/**
 * NBT 包装类 —— 替代 item-nbt-api 的 ReadWriteNBT / NBTCompound / NBTContainer。
 * 使用 Java Map 内部存储，提供与 item-nbt-api 相同的 API 接口。
 * vendored 代码通过 Object 传递 NBT 对象，无需 NMS 访问。
 */
public class NBTWrapper {

	private Map<String, Object> data = new LinkedHashMap<>();

	/** 创建新的 NBT 复合对象（对应 NBT.createNBTObject()） */
	public static NBTWrapper create() {
		return new NBTWrapper();
	}

	/** 设置字符串值 */
	public void setString(String key, String value) {
		data.put(key, value);
	}

	/** 设置整数值 */
	public void setInteger(String key, int value) {
		data.put(key, value);
	}

	/** 设置字节值 */
	public void setByte(String key, byte value) {
		data.put(key, value);
	}

	/** 设置布尔值 */
	public void setBoolean(String key, boolean value) {
		data.put(key, value);
	}

	/** 获取或创建子复合对象 */
	public NBTWrapper getOrCreateCompound(String key) {
		Object existing = data.get(key);
		if (existing instanceof NBTWrapper) {
			return (NBTWrapper) existing;
		}
		NBTWrapper compound = new NBTWrapper();
		data.put(key, compound);
		return compound;
	}

	/** 合并另一个复合对象的内容 */
	public void mergeCompound(NBTWrapper other) {
		for (Map.Entry<String, Object> entry : other.data.entrySet()) {
			data.put(entry.getKey(), entry.getValue());
		}
	}

	/** 获取复合对象列表 */
	public NBTCompoundList getCompoundList(String key) {
		Object existing = data.get(key);
		if (existing instanceof NBTCompoundList) {
			return (NBTCompoundList) existing;
		}
		NBTCompoundList list = new NBTCompoundList();
		data.put(key, list);
		return list;
	}

	/** 添加复合对象到列表并返回 */
	public NBTWrapper addCompound() {
		return new NBTWrapper();
	}

	/** 内部数据访问（供 JsonToNBT 和 NBTCompoundList 使用） */
	public Map<String, Object> getData() {
		return data;
	}

	/** 检查是否有指定键 */
	public boolean hasTag(String key) {
		return data.containsKey(key);
	}
}
