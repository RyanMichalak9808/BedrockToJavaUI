package dev.bedrockcreative.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Stand-in for a third-party mod: three items whose names share nothing, tagged #c:gems by a data
 * pack, in their own creative tab. The mod should place them in "Items" and fold them into the
 * same group as vanilla's gems.
 */
public class TestContent implements ModInitializer {
	public static final List<Item> GEMS = new ArrayList<>();

	@Override
	public void onInitialize() {
		for (String name : new String[] {"ruby", "sapphire", "topaz"}) {
			ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bctest", name));
			GEMS.add(Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key))));
		}
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("bctest", "gems"),
				CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
						.title(Component.literal("Test Gems"))
						.icon(() -> new ItemStack(GEMS.get(0)))
						.displayItems((params, output) -> GEMS.forEach(output::accept))
						.build());
	}
}
