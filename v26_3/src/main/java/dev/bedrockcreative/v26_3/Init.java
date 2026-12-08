package dev.bedrockcreative.v26_3;

import dev.bedrockcreative.Config;
import dev.bedrockcreative.v26_3.core.FlightDrift;
import dev.bedrockcreative.v26_3.core.Platform;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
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
import net.minecraft.util.Prediction;

public final class Init implements Platform {
	public static void init() {
		Platform.Holder.INSTANCE = new Init();
		KeyMappingHelper.registerKeyMapping(FlightDrift.TOGGLE_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(FlightDrift::onEndTick);
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof CreativeModeInventoryScreen) || client.player == null) {
				return;
			}
			if (Config.bedrockMode()) {
				client.gui.setScreen(new BedrockScreen(client.player));
			} else {
				Screens.getWidgets(screen).add(Button.builder(Component.literal("B"), b -> {
					Config.setBedrockMode(true);
					Platform.Holder.INSTANCE.openBedrockCreative();
				}).bounds((w - 195) / 2 - 24, (h - 136) / 2 + 4, 20, 20)
						.tooltip(Tooltip.create(Component.literal("Switch to the Bedrock Edition creative menu"))).build());
			}
		});
	}

	@Override
	public void setScreen(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}

	@Override
	public void dropPredicted(Player player, ItemStack stack) {
		player.drop(stack, true, Prediction.PREDICTED);
	}

	@Override
	public void openJavaCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
		}
	}

	@Override
	public void openBedrockCreative() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.gui.setScreen(new BedrockScreen(mc.player));
		}
	}

	@Override
	public void overlayMessage(net.minecraft.client.player.LocalPlayer player, Component message) {
		player.sendOverlayMessage(message);
	}

	@Override
	public void menuClick(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, int button,
			dev.bedrockcreative.v26_3.core.Click click, Player player) {
		menu.clicked(slot, button, net.minecraft.world.inventory.ContainerInput.valueOf(click.name()), player);
	}
}
