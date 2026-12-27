package dev.bedrockcreative.ver.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** The four Bedrock Edition creative categories, plus the "all items" search tab. */
public enum Category {
	CONSTRUCTION("Construction"),
	EQUIPMENT("Equipment"),
	ITEMS("Items"),
	NATURE("Nature"),
	SEARCH("Search");

	public final String title;
	private ItemStack icon;

	Category(String title) {
		this.title = title;
	}

	public ItemStack icon() {
		if (icon == null) {
			String id = switch (this) {
				case CONSTRUCTION -> "bricks";
				case EQUIPMENT -> "iron_sword";
				case ITEMS -> "red_bed";
				case NATURE -> "grass_block";
				case SEARCH -> "compass";
			};
			//? if >=1.21.2 {
			icon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)));
			//? } else {
			icon = new ItemStack(BuiltInRegistries.ITEM.get(Identifier.withDefaultNamespace(id)));
			//? }
		}
		return icon;
	}

	/** Maps a Java creative tab (by registry path) onto a Bedrock category. */
	public static Category forJavaTab(String namespace, String path) {
		if ("minecraft".equals(namespace)) {
			switch (path) {
				case "building_blocks", "colored_blocks":
					return CONSTRUCTION;
				case "natural_blocks":
					return NATURE;
				case "combat", "tools_and_utilities":
					return EQUIPMENT;
				default:
					return ITEMS;
			}
		}
		return ITEMS;
	}
}
