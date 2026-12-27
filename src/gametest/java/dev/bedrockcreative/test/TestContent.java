package dev.bedrockcreative.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Stand-in for third-party mods. Three items whose names share nothing, tagged #c:gems; and one
 * "attachment" item holding five variants told apart only by hidden data, spread over two creative
 * tabs, which is how gun mods like TaCZ store scopes and muzzles.
 */
public class TestContent implements ModInitializer {
	public static final List<Item> GEMS = new ArrayList<>();
	public static final int PARTS = 5;

	@Override
	public void onInitialize() {
		for (String name : new String[] {"ruby", "sapphire", "topaz"}) {
			GEMS.add(item(name));
		}
		tab("gems", "Test Gems", () -> GEMS.stream().map(ItemStack::new).toList());
		Item attachment = item("attachment");
		tab("scope", "Gun Scopes", () -> List.of(part(attachment, "red_dot"), part(attachment, "acog"), part(attachment, "sniper")));
		tab("muzzle", "Muzzles", () -> List.of(part(attachment, "silencer"), part(attachment, "brake")));
	}

	private static Item item(String name) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bctest", name));
		//? if >=1.21.2 {
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
		//? } else {
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties()));
		//? }
	}

	private static ItemStack part(Item item, String id) {
		ItemStack s = new ItemStack(item);
		CompoundTag data = new CompoundTag();
		data.putString("AttachmentId", "bctest:" + id);
		//? if >=1.20.5 {
		s.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
		//? } else {
		s.setTag(data);
		//? }
		return s;
	}

	private static void tab(String id, String title, java.util.function.Supplier<List<ItemStack>> stacks) {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("bctest", id),
				CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
						.title(Component.literal(title))
						.icon(() -> stacks.get().get(0))
						.displayItems((params, output) -> stacks.get().forEach(output::accept))
						.build());
	}
}
