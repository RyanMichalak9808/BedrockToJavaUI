package dev.bedrockcreative.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;

/**
 * Builds the Bedrock-style catalog: the Java creative tabs folded into Bedrock's four categories,
 * with related items (all wool, all stairs, all potions, ...) collapsed into expandable groups.
 */
public final class Catalog {
	/** A collapsible group of related items. */
	public static final class Group {
		public final String key;
		public final String name;
		public final List<ItemStack> items = new ArrayList<>();

		Group(String key, String name) {
			this.key = key;
			this.name = name;
		}
	}

	/** Suffixes that define Bedrock-like groups. Longer/more specific entries must come first. */
	private static final String[] SUFFIXES = {
			"_glazed_terracotta", "_stained_glass_pane", "_stained_glass", "_concrete_powder", "_concrete",
			"_terracotta", "_wool", "_carpet", "_bed", "_banner_pattern", "_banner", "_candle", "_shulker_box",
			"_dye", "_hanging_sign", "_sign", "_fence_gate", "_fence", "_pressure_plate", "_button",
			"_trapdoor", "_door", "_stairs", "_slab", "_wall", "_planks", "_log", "_wood", "_stem", "_hyphae",
			"_leaves", "_sapling", "_propagule", "_chest_boat", "_chest_raft", "_boat", "_raft", "_spawn_egg",
			"_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_spear", "_helmet", "_chestplate", "_leggings",
			"_boots", "_horse_armor", "_nautilus_armor", "_ore", "_coral_block", "_coral_fan", "_coral",
			"_pottery_sherd", "_smithing_template", "_harness", "_bundle", "_shelf", "_bulb", "_grate",
			"_lantern", "_chain", "_bars", "_golem_statue", "_head", "_skull", "_froglight", "_tulip",
			"_mushroom_block", "_bricks", "_tiles", "_copper", "_lightning_rod"
	};

	/** Plain items that belong with a suffix group (e.g. undyed "candle" with the coloured candles). */
	private static final Map<String, String> EXACT = Map.ofEntries(
			Map.entry("candle", "candle"), Map.entry("shulker_box", "shulker_box"), Map.entry("glass", "stained_glass"),
			Map.entry("glass_pane", "stained_glass_pane"), Map.entry("terracotta", "terracotta"),
			Map.entry("bundle", "bundle"), Map.entry("copper_bulb", "bulb"), Map.entry("copper_grate", "grate"),
			Map.entry("copper_lantern", "lantern"), Map.entry("lantern", "lantern"), Map.entry("soul_lantern", "lantern"),
			Map.entry("copper_chain", "chain"), Map.entry("iron_chain", "chain"), Map.entry("chain", "chain"),
			Map.entry("copper_bars", "bars"), Map.entry("iron_bars", "bars"), Map.entry("copper_door", "door"),
			Map.entry("dragon_head", "head"), Map.entry("lightning_rod", "lightning_rod"),
			Map.entry("copper_block", "copper"), Map.entry("copper_trapdoor", "trapdoor"), Map.entry("chest", "chest"),
			Map.entry("copper_chest", "chest"), Map.entry("copper_golem_statue", "golem_statue")
	);

	private final Map<Category, List<ItemStack>> items = new EnumMap<>(Category.class);
	private final Map<Category, List<Object>> grouped = new EnumMap<>(Category.class);

	public List<ItemStack> items(Category c) {
		return items.getOrDefault(c, List.of());
	}

	/** Entries in display order: each is either an {@link ItemStack} or a {@link Group}. */
	public List<Object> grouped(Category c) {
		return grouped.getOrDefault(c, List.of());
	}

	public static boolean hasPermissions(LocalPlayer player, boolean operatorTab) {
		return operatorTab && player.canUseGameMasterBlocks();
	}

	/** Rebuilds the vanilla tab contents if needed. Returns true if anything changed. */
	public static boolean refreshTabs(LocalPlayer player, boolean operatorTab) {
		return CreativeModeTabs.tryRebuildTabContents(player.connection.enabledFeatures(),
				hasPermissions(player, operatorTab), player.level().registryAccess());
	}

	public void rebuild() {
		items.clear();
		grouped.clear();
		Map<Category, Set<ItemStack>> sets = new EnumMap<>(Category.class);
		for (Category c : Category.values()) {
			sets.put(c, ItemStackLinkedSet.createTypeAndComponentsSet());
		}
		for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
			if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
				continue;
			}
			Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
			Category cat = id == null ? Category.ITEMS : Category.forJavaTab(id.getNamespace(), id.getPath());
			for (ItemStack s : tab.getDisplayItems()) {
				sets.get(cat).add(s);
			}
		}
		for (ItemStack s : CreativeModeTabs.searchTab().getDisplayItems()) {
			sets.get(Category.SEARCH).add(s);
		}
		for (Category c : Category.values()) {
			List<ItemStack> list = new ArrayList<>(sets.get(c));
			items.put(c, list);
			grouped.put(c, group(list));
		}
	}

	private static List<Object> group(List<ItemStack> list) {
		Map<Item, Integer> perItem = new HashMap<>();
		for (ItemStack s : list) {
			perItem.merge(s.getItem(), 1, Integer::sum);
		}
		List<Object> out = new ArrayList<>();
		Map<String, Group> groups = new LinkedHashMap<>();
		for (ItemStack s : list) {
			String key;
			String name;
			if (perItem.get(s.getItem()) > 1) {
				// Many variants of one item: potions, enchanted books, goat horns, paintings, fireworks...
				key = "item:" + path(s);
				name = s.getItem().getName(s.getItem().getDefaultInstance()).getString();
			} else {
				key = suffixKey(path(s));
				name = key == null ? null : pretty(key);
			}
			if (key == null) {
				out.add(s);
				continue;
			}
			Group g = groups.get(key);
			if (g == null) {
				g = new Group(key, name);
				groups.put(key, g);
				out.add(g);
			}
			g.items.add(s);
		}
		// A "group" of one item is just that item.
		for (int i = 0; i < out.size(); i++) {
			if (out.get(i) instanceof Group g && g.items.size() == 1) {
				out.set(i, g.items.get(0));
			}
		}
		return out;
	}

	static String path(ItemStack s) {
		Identifier id = BuiltInRegistries.ITEM.getKey(s.getItem());
		return id.getPath();
	}

	static String id(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
	}

	private static String suffixKey(String path) {
		String exact = EXACT.get(path);
		if (exact != null) {
			return exact;
		}
		if (path.startsWith("music_disc_")) {
			return "music_disc";
		}
		boolean stripped = path.startsWith("stripped_");
		for (String suf : SUFFIXES) {
			if (path.endsWith(suf) && path.length() > suf.length()) {
				String base = suf.substring(1);
				return stripped ? "stripped_" + base : base;
			}
		}
		return null;
	}

	private static String pretty(String key) {
		StringBuilder sb = new StringBuilder();
		for (String part : key.split("_")) {
			if (part.isEmpty()) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.toString();
	}

	public static boolean matches(ItemStack s, String query) {
		if (query.startsWith("@")) {
			String ns = query.substring(1);
			return BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().contains(ns);
		}
		String name = s.getHoverName().getString().toLowerCase(Locale.ROOT);
		return name.contains(query) || id(s).contains(query.replace(' ', '_'));
	}
}
