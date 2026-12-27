package dev.bedrockcreative.ver.core;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Version-specific game calls. */
public interface Platform {
	void setScreen(Screen screen);

	/** Client-side predicted drop, matching what the vanilla creative screen does. */
	void dropPredicted(Player player, ItemStack stack);

	/** Opens the vanilla Java Edition creative inventory. */
	void openJavaCreative();

	/** Opens the Bedrock-style creative inventory. */
	void openBedrockCreative();

	/** Runs vanilla's own container click logic ({@code AbstractContainerMenu.clicked}). */
	void menuClick(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, int button, Click click,
			net.minecraft.world.entity.player.Player player);

	/** Shows a short message above the hotbar. */
	void overlayMessage(net.minecraft.client.player.LocalPlayer player, net.minecraft.network.chat.Component message);

	final class Holder {
		public static Platform INSTANCE;

		private Holder() {
		}
	}
}
