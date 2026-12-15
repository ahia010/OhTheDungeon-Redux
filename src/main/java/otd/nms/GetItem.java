package otd.nms;

public class GetItem {

	public Object get(String itemName) {
		return getInner(itemName);
	}

	private Object getInner(String itemName) {
		NBTWrapper item = NBTWrapper.create();
		if (itemName == null)
			return item;
		item.setString("id", itemName);
		item.setInteger("count", 1);
		return item;
	}
}