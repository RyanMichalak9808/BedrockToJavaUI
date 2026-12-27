package dev.bedrockcreative.ver.core;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** Small calls whose name or shape differs between Minecraft versions. */
final class Compat {
	private Compat() {
	}

	static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	static boolean sameItem(ItemStack a, ItemStack b) {
		//? if >=1.20.5 {
		return ItemStack.isSameItemSameComponents(a, b);
		//? } else {
		return ItemStack.isSameItemSameTags(a, b);
		//? }
	}

	static boolean canDrop(LocalPlayer player) {
		//? if >=1.21.4 {
		return player.canDropItems();
		//? } else {
		return true;
		//? }
	}

	static int selectedSlot(LocalPlayer player) {
		//? if >=1.21.5 {
		return player.getInventory().getSelectedSlot();
		//? } else {
		return player.getInventory().selected;
		//? }
	}
}
