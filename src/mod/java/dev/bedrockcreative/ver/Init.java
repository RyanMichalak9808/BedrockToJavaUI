package dev.bedrockcreative.ver;

import dev.bedrockcreative.Config;
import dev.bedrockcreative.ver.core.FlightDrift;
import dev.bedrockcreative.ver.core.Platform;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//? } else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//? }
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
//? if >=26.3 {
import net.minecraft.util.Prediction;
//? }

public final class Init implements Platform {
	public static void init() {
		Platform.Holder.INSTANCE = new Init();
		//? if >=26.1 {
		KeyMappingHelper.registerKeyMapping(FlightDrift.TOGGLE_KEY);
		//? } else {
		KeyBindingHelper.registerKeyBinding(FlightDrift.TOGGLE_KEY);
		//? }
		ClientTickEvents.END_CLIENT_TICK.register(FlightDrift::onEndTick);
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof CreativeModeInventoryScreen) || client.player == null) {
				return;
			}
			if (Config.bedrockMode()) {
				show(new BedrockScreen(client.player));
			} else {
				widgets(screen).add(Button.builder(Component.literal("B"), b -> {
					Config.setBedrockMode(true);
					Platform.Holder.INSTANCE.openBedrockCreative();
				}).bounds((w - 195) / 2 - 24, (h - 136) / 2 + 4, 20, 20)
						.tooltip(Tooltip.create(Component.literal("Switch to the Bedrock Edition creative menu"))).build());
			}
		});
	}

	private static void show(Screen screen) {
		//? if >=26.2 {
		Minecraft.getInstance().gui.setScreen(screen);
		//? } else {
		Minecraft.getInstance().setScreen(screen);
		//? }
	}

	private static java.util.List<net.minecraft.client.gui.components.AbstractWidget> widgets(Screen screen) {
		//? if >=26.1 {
		return Screens.getWidgets(screen);
		//? } else {
		return Screens.getButtons(screen);
		//? }
	}

	@Override
	public void setScreen(Screen screen) {
		show(screen);
	}

	@Override
	public void dropPredicted(Player player, ItemStack stack) {
		//? if >=26.3 {
		player.drop(stack, true, Prediction.PREDICTED);
		//? } else {
		player.drop(stack, true);
		//? }
	}

	@Override
	public void openJavaCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			show(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
		}
	}

	@Override
	public void openBedrockCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			show(new BedrockScreen(mc.player));
		}
	}

	@Override
	public void overlayMessage(net.minecraft.client.player.LocalPlayer player, Component message) {
		//? if >=26.1 {
		player.sendOverlayMessage(message);
		//? } else {
		player.displayClientMessage(message, true);
		//? }
	}

	@Override
	public void menuClick(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, int button,
			dev.bedrockcreative.ver.core.Click click, Player player) {
		//? if >=26.1 {
		menu.clicked(slot, button, net.minecraft.world.inventory.ContainerInput.valueOf(click.name()), player);
		//? } else {
		menu.clicked(slot, button, net.minecraft.world.inventory.ClickType.valueOf(click.name()), player);
		//? }
	}
}
