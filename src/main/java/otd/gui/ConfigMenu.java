package otd.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import otd.config.WorldConfig;
import otd.util.ChatManager;
import otd.util.I18n;
import otd.util.MenuHelper;

/**
 * 全局配置菜单 —— 编辑 config.yml 中的全局字段。
 * 方块保护开关、怪物行为开关、地图标记开关、骰子设置、语言切换。
 */
public class ConfigMenu extends Content {

	public final static ConfigMenu instance = new ConfigMenu();
	private final static int SLOT = 27;
	private final Content parent;

	public ConfigMenu() {
		super(MenuHelper.color(MenuHelper.SECONDARY) + "Config", SLOT);
		this.parent = null;
	}

	public ConfigMenu(Content parent) {
		super(MenuHelper.color(MenuHelper.SECONDARY) + "Config", SLOT);
		this.parent = parent;
	}

	@Override
	public void init() {
		inv.clear();
		MenuHelper.fillBorder(this, 3);

		// 方块保护开关（row 1: slot 9-17）
		addToggle(1, 1, "Furniture", WorldConfig.wc.furniture);
		addToggle(1, 2, "Precious Blocks", WorldConfig.wc.preciousBlocks);
		addToggle(1, 3, "Rogue Spawners", WorldConfig.wc.rogueSpawners);

		// 怪物行为开关（row 2: slot 18-26）
		addToggle(2, 1, "Disable API", WorldConfig.wc.disableAPI);
		addToggle(2, 2, "No Mob Changes", WorldConfig.wc.noMobChanges);

		// 地图标记开关（row 2 后半）
		addToggle(2, 4, "BlueMap", WorldConfig.wc.enable_bluemap_markers);
		addToggle(2, 5, "SquareMap", WorldConfig.wc.enable_squaremap_markers);

		// 语言切换
		{
			ItemStack is = new ItemStack(Material.PAPER);
			ItemMeta im = is.getItemMeta();
			im.setDisplayName(MenuHelper.color(MenuHelper.SECONDARY) + I18n.instance.Language);
			java.util.List<String> lores = new java.util.ArrayList<>();
			lores.add(MenuHelper.muted(I18n.instance.Currently_Selected + ": " + WorldConfig.wc.language));
			lores.add(MenuHelper.actionHint(I18n.instance.Click_To_Open));
			im.setLore(lores);
			is.setItemMeta(im);
			addItem(26, is);
		}

		// 返回按钮
		addItem(8, MenuHelper.back());
	}

	private void addToggle(int x, int y, String name, boolean current) {
		ItemStack is = MenuHelper.toggleMaterial(current) == Material.LIME_DYE ? new ItemStack(Material.LIME_DYE)
				: new ItemStack(Material.GRAY_DYE);
		ItemMeta im = is.getItemMeta();
		im.setDisplayName(MenuHelper.color(MenuHelper.SUCCESS) + name + " : " + (current ? I18n.instance.Enable : I18n.instance.Disable));
		is.setItemMeta(im);
		addItem(x * 9 + y, is);
	}

	@Override
	public void onInventoryClick(InventoryClickEvent e) {
		super.onInventoryClick(e);
		if (e.getRawSlot() == 8) {
			Player p = (Player) e.getWhoClicked();
			if (parent != null) parent.openInventory(p);
			else p.closeInventory();
			return;
		}
		if (e.getRawSlot() == 26) {
			Player p = (Player) e.getWhoClicked();
			LanguageGUI lg = new LanguageGUI(this);
			lg.openInventory(p);
			return;
		}
		// 开关切换
		int slot = e.getRawSlot();
		if (slot >= 0 && slot < 27) {
			switch (slot) {
				case 10: WorldConfig.wc.furniture = !WorldConfig.wc.furniture; break;
				case 11: WorldConfig.wc.preciousBlocks = !WorldConfig.wc.preciousBlocks; break;
				case 12: WorldConfig.wc.rogueSpawners = !WorldConfig.wc.rogueSpawners; break;
				case 19: WorldConfig.wc.disableAPI = !WorldConfig.wc.disableAPI; break;
				case 20: WorldConfig.wc.noMobChanges = !WorldConfig.wc.noMobChanges; break;
				case 22: WorldConfig.wc.enable_bluemap_markers = !WorldConfig.wc.enable_bluemap_markers; break;
				case 23: WorldConfig.wc.enable_squaremap_markers = !WorldConfig.wc.enable_squaremap_markers; break;
				default: break;
			}
			WorldConfig.save();
			init();
		}
	}
}
