package dev.bedrockcreative.v1_21_11;

import dev.bedrockcreative.Config;
import dev.bedrockcreative.v1_21_11.core.FlightDrift;
import dev.bedrockcreative.v1_21_11.core.Platform;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Init implements Platform {
	public static void init() {
		Platform.Holder.INSTANCE = new Init();
		KeyBindingHelper.registerKeyBinding(FlightDrift.TOGGLE_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(FlightDrift::onEndTick);
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof CreativeModeInventoryScreen) || client.player == null) {
				return;
			}
			if (Config.bedrockMode()) {
				client.setScreen(new BedrockScreen(client.player));
			} else {
				Screens.getButtons(screen).add(Button.builder(Component.literal("B"), b -> {
					Config.setBedrockMode(true);
					Platform.Holder.INSTANCE.openBedrockCreative();
				}).bounds((w - 195) / 2 - 24, (h - 136) / 2 + 4, 20, 20)
						.tooltip(Tooltip.create(Component.literal("Switch to the Bedrock Edition creative menu"))).build());
			}
		});
	}

	@Override
	public void setScreen(Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}

	@Override
	public void dropPredicted(Player player, ItemStack stack) {
		player.drop(stack, true);
	}

	@Override
	public void openJavaCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
		}
	}

	@Override
	public void openBedrockCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.setScreen(new BedrockScreen(mc.player));
		}
	}

	@Override
	public void overlayMessage(net.minecraft.client.player.LocalPlayer player, Component message) {
		player.displayClientMessage(message, true);
	}

	@Override
	public void menuClick(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, int button,
			dev.bedrockcreative.v1_21_11.core.Click click, Player player) {
		menu.clicked(slot, button, net.minecraft.world.inventory.ClickType.valueOf(click.name()), player);
	}
}
