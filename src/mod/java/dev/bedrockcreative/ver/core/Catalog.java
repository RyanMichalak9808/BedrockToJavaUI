package dev.bedrockcreative.ver.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//? }
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;

/**
 * Builds the Bedrock-style catalog: the Java creative tabs folded into Bedrock's four categories,
 * with related items collapsed into expandable groups.
 *
 * <p>Grouping is decided per item, in this order:
 * <ol>
 *   <li>several variants of the same item (potions, enchanted books, goat horns, ...)</li>
 *   <li>naming conventions ({@code *_stairs}, {@code *_wool}, ...), which catch most vanilla and modded blocks</li>
 *   <li>well-known item tags ({@code #minecraft:planks}, {@code #c:ingots}, ...), mapped onto the same groups</li>
 *   <li>any other shared item tag, so modded items that only share a tag still collapse together</li>
 * </ol>
 * Items from modded creative tabs are placed into the Bedrock category their group belongs to,
 * or inferred from what the item is (block, tool/armor, other).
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

	/** Name suffixes that define groups. Longer / more specific entries must come first. */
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
			"_mushroom_block", "_bricks", "_tiles", "_copper", "_lightning_rod", "_ingot", "_nugget"
	};

	/** Plain items that belong with a suffix group (e.g. undyed "candle" with the coloured candles). */
	private static final Map<String, String> EXACT = Map.ofEntries(
			Map.entry("candle", "candle"), Map.entry("shulker_box", "shulker_box"), Map.entry("glass", "stained_glass"),
			Map.entry("glass_pane", "stained_glass_pane"), Map.entry("terracotta", "terracotta"),
			Map.entry("bundle", "bundle"), Map.entry("copper_bulb", "bulb"), Map.entry("copper_grate", "grate"),
			Map.entry("copper_lantern", "lantern"), Map.entry("lantern", "lantern"), Map.entry("soul_lantern", "lantern"),
			Map.entry("copper_chain", "chain"), Map.entry("iron_chain", "chain"), Map.entry("chain", "chain"),
			Map.entry("copper_bars", "bars"), Map.entry("iron_bars", "bars"),
			Map.entry("dragon_head", "head"), Map.entry("lightning_rod", "lightning_rod"),
			Map.entry("diamond", "gem"), Map.entry("emerald", "gem"), Map.entry("lapis_lazuli", "gem"),
			Map.entry("quartz", "gem"), Map.entry("amethyst_shard", "gem"), Map.entry("prismarine_crystals", "gem"),
			Map.entry("copper_block", "copper"), Map.entry("chest", "chest"),
			Map.entry("copper_chest", "chest"), Map.entry("copper_golem_statue", "golem_statue")
	);

	/** Well-known tags (vanilla and the shared {@code c:} convention tags) mapped onto group keys. */
	private static final Map<String, String> TAG_KEYS = new LinkedHashMap<>();

	static {
		String[][] t = {
				{"minecraft:wool", "wool"}, {"minecraft:wool_carpets", "carpet"}, {"c:glazed_terracottas", "glazed_terracotta"},
				{"c:concretes", "concrete"}, {"c:concrete_powders", "concrete_powder"}, {"minecraft:terracotta", "terracotta"},
				{"c:glass_panes", "stained_glass_pane"}, {"c:glass_blocks", "stained_glass"}, {"minecraft:beds", "bed"},
				{"minecraft:banners", "banner"}, {"minecraft:candles", "candle"}, {"c:shulker_boxes", "shulker_box"},
				{"minecraft:shulker_boxes", "shulker_box"}, {"c:dyes", "dye"}, {"minecraft:hanging_signs", "hanging_sign"},
				{"minecraft:signs", "sign"}, {"minecraft:fence_gates", "fence_gate"}, {"minecraft:fences", "fence"},
				{"minecraft:wooden_fences", "fence"}, {"minecraft:buttons", "button"}, {"minecraft:trapdoors", "trapdoor"},
				{"minecraft:doors", "door"}, {"minecraft:stairs", "stairs"}, {"minecraft:slabs", "slab"},
				{"minecraft:walls", "wall"}, {"minecraft:planks", "planks"}, {"minecraft:logs", "log"},
				{"minecraft:leaves", "leaves"}, {"minecraft:saplings", "sapling"}, {"minecraft:chest_boats", "chest_boat"},
				{"minecraft:boats", "boat"}, {"minecraft:swords", "sword"}, {"minecraft:pickaxes", "pickaxe"},
				{"minecraft:axes", "axe"}, {"minecraft:shovels", "shovel"}, {"minecraft:hoes", "hoe"},
				{"minecraft:spears", "spear"}, {"minecraft:head_armor", "helmet"}, {"minecraft:chest_armor", "chestplate"},
				{"minecraft:leg_armor", "leggings"}, {"minecraft:foot_armor", "boots"},
				{"minecraft:decorated_pot_sherds", "pottery_sherd"}, {"minecraft:harnesses", "harness"},
				{"minecraft:bundles", "bundle"}, {"minecraft:shelves", "shelf"}, {"minecraft:lanterns", "lantern"},
				{"minecraft:chains", "chain"}, {"minecraft:bars", "bars"}, {"minecraft:copper_golem_statues", "golem_statue"},
				{"minecraft:small_flowers", "flower"}, {"c:music_discs", "music_disc"}, {"c:ores", "ore"},
				{"c:raw_materials", "raw_material"}, {"c:ingots", "ingot"}, {"c:nuggets", "nugget"}, {"c:gems", "gem"},
				{"c:dusts", "dust"}, {"c:storage_blocks", "storage_block"}, {"c:seeds", "seed"},
				{"c:spawn_eggs", "spawn_egg"}, {"c:buckets", "bucket"}, {"c:potions", "potion"},
				{"c:tools/fishing_rod", "fishing_rod"}, {"c:tools/bow", "bow"}, {"c:tools/crossbow", "crossbow"}
		};
		for (String[] e : t) {
			TAG_KEYS.put(e[0], e[1]);
		}
	}

	/** Display names for group keys (anything missing is title-cased from the key). */
	private static final Map<String, String> NAMES = Map.ofEntries(
			Map.entry("log", "Logs"), Map.entry("wood", "Wood"), Map.entry("stripped_log", "Stripped Logs"),
			Map.entry("stripped_wood", "Stripped Wood"), Map.entry("leaves", "Leaves"), Map.entry("sapling", "Saplings"),
			Map.entry("stairs", "Stairs"), Map.entry("slab", "Slabs"), Map.entry("wall", "Walls"), Map.entry("fence", "Fences"),
			Map.entry("fence_gate", "Fence Gates"), Map.entry("door", "Doors"), Map.entry("trapdoor", "Trapdoors"),
			Map.entry("button", "Buttons"), Map.entry("pressure_plate", "Pressure Plates"), Map.entry("sign", "Signs"),
			Map.entry("hanging_sign", "Hanging Signs"), Map.entry("bed", "Beds"), Map.entry("banner", "Banners"),
			Map.entry("candle", "Candles"), Map.entry("carpet", "Carpets"), Map.entry("dye", "Dyes"),
			Map.entry("stained_glass", "Glass"), Map.entry("stained_glass_pane", "Glass Panes"),
			Map.entry("concrete_powder", "Concrete Powder"), Map.entry("glazed_terracotta", "Glazed Terracotta"),
			Map.entry("shulker_box", "Shulker Boxes"), Map.entry("boat", "Boats"), Map.entry("chest_boat", "Boats with Chest"),
			Map.entry("raft", "Rafts"), Map.entry("chest_raft", "Rafts with Chest"), Map.entry("spawn_egg", "Spawn Eggs"),
			Map.entry("sword", "Swords"), Map.entry("pickaxe", "Pickaxes"), Map.entry("axe", "Axes"), Map.entry("shovel", "Shovels"),
			Map.entry("hoe", "Hoes"), Map.entry("spear", "Spears"), Map.entry("helmet", "Helmets"),
			Map.entry("chestplate", "Chestplates"), Map.entry("leggings", "Leggings"), Map.entry("boots", "Boots"),
			Map.entry("horse_armor", "Horse Armor"), Map.entry("ore", "Ores"), Map.entry("coral", "Coral"),
			Map.entry("coral_block", "Coral Blocks"), Map.entry("coral_fan", "Coral Fans"), Map.entry("pottery_sherd", "Pottery Sherds"),
			Map.entry("smithing_template", "Smithing Templates"), Map.entry("harness", "Harnesses"), Map.entry("bundle", "Bundles"),
			Map.entry("shelf", "Shelves"), Map.entry("bulb", "Copper Bulbs"), Map.entry("grate", "Copper Grates"),
			Map.entry("lantern", "Lanterns"), Map.entry("chain", "Chains"), Map.entry("bars", "Bars"), Map.entry("head", "Heads"),
			Map.entry("skull", "Skulls"), Map.entry("froglight", "Froglights"), Map.entry("tulip", "Tulips"),
			Map.entry("mushroom_block", "Mushroom Blocks"), Map.entry("bricks", "Bricks"), Map.entry("tiles", "Tiles"),
			Map.entry("copper", "Copper Blocks"), Map.entry("music_disc", "Music Discs"), Map.entry("ingot", "Ingots"),
			Map.entry("nugget", "Nuggets"), Map.entry("gem", "Gems"), Map.entry("dust", "Dusts"),
			Map.entry("raw_material", "Raw Materials"), Map.entry("storage_block", "Storage Blocks"), Map.entry("seed", "Seeds"),
			Map.entry("flower", "Flowers"), Map.entry("banner_pattern", "Banner Patterns"), Map.entry("golem_statue", "Golem Statues"),
			Map.entry("bucket", "Buckets"), Map.entry("chest", "Chests"), Map.entry("armor", "Armor"), Map.entry("food", "Food")
	);

	/** Tags that say nothing about what an item looks like / is used for, so they make poor groups. */
	private static final String[] TAG_BLACKLIST = {
			"enchantable", "preferred", "piglin", "villager", "repair", "decorated_pot", "duplicat", "bookshelf",
			"lectern", "noteblock", "_food", "tempt", "dampen", "freeze", "smelt", "drop", "hidden", "ignored",
			"breed", "can_", "is_", "breaks", "sniffer", "fuel", "loved", "trim_material", "beacon_payment",
			"cluster_max", "tool_materials", "crafting_materials", "map_invisibility", "gaze_disguise", "dyeable",
			"furnace_minecart", "egg_layer", "non_flammable", "flammable", "tools/", "mining", "melee",
			"ranged", "_tool", "lightning", "panda", "parrot", "llama", "horse", "chicken", "pig_", "rabbit",
			"strider", "ocelot", "goat", "frog", "axolotl", "camel", "armadillo", "happy_ghast", "wolf", "cat_",
			"sheep", "cow", "nautilus", "uncraftable", "experimental", "c:tools", "c:enchantables", "rarity"
	};

	private static final int GENERIC_TAG_MAX = 48;

	private final Map<Category, List<ItemStack>> items = new EnumMap<>(Category.class);
	private final Map<Category, List<Object>> grouped = new EnumMap<>(Category.class);
	private final Map<Item, List<String>> tagCache = new IdentityHashMap<>();
	/** Which modded creative tab each stack came from. */
	private final Map<ItemStack, ModTab> modTabs = new IdentityHashMap<>();

	private record ModTab(String id, String title) {
	}

	public List<ItemStack> items(Category c) {
		return items.getOrDefault(c, List.of());
	}

	/** Entries in display order: each is either an {@link ItemStack} or a {@link Group}. */
	public List<Object> grouped(Category c) {
		return grouped.getOrDefault(c, List.of());
	}

	public int groupCount(Category c) {
		int n = 0;
		for (Object o : grouped(c)) {
			if (o instanceof Group) {
				n++;
			}
		}
		return n;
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
		tagCache.clear();
		modTabs.clear();
		Map<Category, Set<ItemStack>> sets = new EnumMap<>(Category.class);
		for (Category c : Category.values()) {
			//? if >=1.20.5 {
			sets.put(c, ItemStackLinkedSet.createTypeAndComponentsSet());
			//? } else {
			sets.put(c, ItemStackLinkedSet.createTypeAndTagSet());
			//? }
		}
		List<ItemStack> modded = new ArrayList<>();
		for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
			if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
				continue;
			}
			Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
			if (id != null && "minecraft".equals(id.getNamespace())) {
				Category cat = Category.forJavaTab(id.getNamespace(), id.getPath());
				sets.get(cat).addAll(tab.getDisplayItems());
			} else {
				modded.addAll(tab.getDisplayItems());
				ModTab source = new ModTab(String.valueOf(id), tab.getDisplayName().getString());
				tab.getDisplayItems().forEach(s -> modTabs.putIfAbsent(s, source));
				tab.getSearchTabDisplayItems().forEach(s -> modTabs.putIfAbsent(s, source));
			}
		}

		// Learn which Bedrock category each group lives in from the vanilla items...
		Map<String, Map<Category, Integer>> votes = new HashMap<>();
		for (Category c : Category.values()) {
			if (c == Category.SEARCH) {
				continue;
			}
			for (ItemStack s : sets.get(c)) {
				String key = baseKey(s);
				if (key != null) {
					votes.computeIfAbsent(key, k -> new EnumMap<>(Category.class)).merge(c, 1, Integer::sum);
				}
			}
		}
		// ...and send modded items to the same place (modded stairs next to vanilla stairs, etc.).
		for (ItemStack s : modded) {
			String key = baseKey(s);
			Category cat = null;
			if (key != null && votes.containsKey(key)) {
				cat = votes.get(key).entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
			}
			if (cat == null) {
				cat = inferCategory(s);
			}
			sets.get(cat).add(s);
		}

		sets.get(Category.SEARCH).addAll(CreativeModeTabs.searchTab().getDisplayItems());
		for (Category c : Category.values()) {
			List<ItemStack> list = new ArrayList<>(sets.get(c));
			items.put(c, list);
			grouped.put(c, group(list));
		}
	}

	private static Category inferCategory(ItemStack s) {
		//? if >=1.21.2 {
		boolean equipment = s.has(DataComponents.EQUIPPABLE) || s.has(DataComponents.TOOL) || s.has(DataComponents.MAX_DAMAGE);
		boolean food = s.has(DataComponents.FOOD);
		//? } else if >=1.20.5 {
		boolean equipment = s.has(DataComponents.TOOL) || s.has(DataComponents.MAX_DAMAGE)
				|| s.getItem() instanceof net.minecraft.world.item.Equipable;
		boolean food = s.has(DataComponents.FOOD);
		//? } else {
		boolean equipment = s.getItem().canBeDepleted() || s.getItem() instanceof net.minecraft.world.item.Equipable;
		boolean food = s.getItem().isEdible();
		//? }
		if (equipment) {
			return Category.EQUIPMENT;
		}
		if (food) {
			return Category.ITEMS;
		}
		if (s.getItem() instanceof BlockItem) {
			String p = path(s);
			if (p.contains("ore") || p.contains("log") || p.contains("leaves") || p.contains("sapling")
					|| p.contains("dirt") || p.contains("grass") || p.contains("flower")) {
				return Category.NATURE;
			}
			return Category.CONSTRUCTION;
		}
		return Category.ITEMS;
	}

	/** The group an item belongs to from its name or a well-known tag, ignoring variant grouping. */
	private String baseKey(ItemStack s) {
		String key = suffixKey(path(s));
		return key != null ? key : curatedTagKey(s);
	}

	private String curatedTagKey(ItemStack s) {
		List<String> tags = tags(s.getItem());
		for (Map.Entry<String, String> e : TAG_KEYS.entrySet()) {
			if (tags.contains(e.getKey())) {
				return e.getValue();
			}
		}
		return null;
	}

	private List<String> tags(Item item) {
		return tagCache.computeIfAbsent(item, i -> BuiltInRegistries.ITEM.wrapAsHolder(i).tags()
				.map(TagKey::location).map(Identifier::toString).toList());
	}

	private List<Object> group(List<ItemStack> list) {
		Map<Item, Integer> perItem = new HashMap<>();
		for (ItemStack s : list) {
			perItem.merge(s.getItem(), 1, Integer::sum);
		}
		String[] keys = new String[list.size()];
		Map<String, String> names = new HashMap<>();

		// Passes 1-3: variants, naming conventions, well-known tags.
		for (int i = 0; i < list.size(); i++) {
			ItemStack s = list.get(i);
			if (perItem.get(s.getItem()) > 1) {
				// Some mods put everything in one item and tell the variants apart by hidden data (all of
				// TaCZ's scopes, grips and muzzles are one "attachment" item). Their creative tabs are the
				// real categories, so group by tab.
				ModTab tab = modTabs.get(s);
				keys[i] = "item:" + id(s) + (tab == null ? "" : "@" + tab.id);
				names.computeIfAbsent(keys[i], k -> variantGroupName(s, tab, tabsOf(s.getItem(), list)));
			} else {
				keys[i] = baseKey(s);
				if (keys[i] != null) {
					names.putIfAbsent(keys[i], NAMES.getOrDefault(keys[i], pretty(keys[i])));
				}
			}
		}

		// Pass 4: any other shared tag among the items still on their own, biggest groups first.
		while (true) {
			Map<String, Integer> counts = new HashMap<>();
			for (int i = 0; i < list.size(); i++) {
				if (keys[i] == null) {
					for (String tag : tags(list.get(i).getItem())) {
						if (usableTag(tag)) {
							counts.merge(tag, 1, Integer::sum);
						}
					}
				}
			}
			String best = null;
			int bestCount = 1;
			for (Map.Entry<String, Integer> e : counts.entrySet()) {
				int n = e.getValue();
				if (n < 2 || n > GENERIC_TAG_MAX) {
					continue;
				}
				if (n > bestCount || n == bestCount && best != null && e.getKey().compareTo(best) < 0) {
					best = e.getKey();
					bestCount = n;
				}
			}
			if (best == null) {
				break;
			}
			String key = "tag:" + best;
			names.put(key, tagName(best));
			for (int i = 0; i < list.size(); i++) {
				if (keys[i] == null && tags(list.get(i).getItem()).contains(best)) {
					keys[i] = key;
				}
			}
		}

		List<Object> out = new ArrayList<>();
		Map<String, Group> groups = new LinkedHashMap<>();
		for (int i = 0; i < list.size(); i++) {
			ItemStack s = list.get(i);
			if (keys[i] == null) {
				out.add(s);
				continue;
			}
			Group g = groups.get(keys[i]);
			if (g == null) {
				g = new Group(keys[i], names.getOrDefault(keys[i], pretty(keys[i])));
				groups.put(keys[i], g);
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

	/** How many different modded tabs the variants of this item come from. */
	private long tabsOf(Item item, List<ItemStack> list) {
		return list.stream().filter(s -> s.getItem() == item).map(modTabs::get).filter(java.util.Objects::nonNull).distinct().count();
	}

	private static String variantGroupName(ItemStack s, ModTab tab, long tabs) {
		String item = s.getItem().getName(s.getItem().getDefaultInstance()).getString();
		if (tab != null && !isRawName(tab.title) && (tabs > 1 || isRawName(item))) {
			return tab.title;
		}
		if (!isRawName(item)) {
			return item;
		}
		return tab != null && tabs > 1 ? readable(tab.title) : pretty(path(s));
	}

	/** True for untranslated keys and ids such as "item.tacz.attachment" or "tacz:attachment". */
	static boolean isRawName(String name) {
		return name.isBlank() || name.matches("[A-Za-z0-9_\\-]+([.:/][A-Za-z0-9_\\-]+)+");
	}

	/** Turns "itemGroup.tab.guns" into "Guns"; leaves real names alone. */
	private static String readable(String name) {
		if (!name.matches("[A-Za-z0-9_\\-]+([.:/][A-Za-z0-9_\\-]+)+")) {
			return name;
		}
		String[] parts = name.split("[.:/]");
		int last = parts.length - 1;
		return pretty(last > 0 && parts[last].matches("name|title|desc") ? parts[last - 1] : parts[last]);
	}

	private static boolean usableTag(String tag) {
		if (tag.startsWith("fabric:")) {
			return false;
		}
		for (String bad : TAG_BLACKLIST) {
			if (tag.contains(bad)) {
				return false;
			}
		}
		return true;
	}

	/** Uses the tag's translation when a mod or the {@code c:} conventions provide one. */
	private static String tagName(String tag) {
		Identifier id = Identifier.parse(tag);
		String lang = "tag.item." + id.getNamespace() + "." + id.getPath().replace('/', '.');
		Language language = Language.getInstance();
		if (language.has(lang) && !isRawName(language.getOrDefault(lang))) {
			return language.getOrDefault(lang);
		}
		String p = id.getPath();
		return pretty(p.substring(p.lastIndexOf('/') + 1));
	}

	static String path(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
	}

	static String id(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
	}

	/** The display name of the mod that adds this item, e.g. "Minecraft". */
	public static String modName(ItemStack s) {
		String ns = BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace();
		return FabricLoader.getInstance().getModContainer(ns).map(m -> m.getMetadata().getName()).orElse(ns);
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
		for (String part : key.replace(':', '_').split("_")) {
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
			return BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().contains(ns)
					|| modName(s).toLowerCase(Locale.ROOT).contains(ns);
		}
		if (query.startsWith("#")) {
			String tag = query.substring(1);
			return BuiltInRegistries.ITEM.wrapAsHolder(s.getItem()).tags()
					.anyMatch(t -> t.location().toString().contains(tag));
		}
		String name = s.getHoverName().getString().toLowerCase(Locale.ROOT);
		return name.contains(query) || id(s).contains(query.replace(' ', '_'));
	}
}
