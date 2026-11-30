package dev.bedrockcreative.core;

import com.mojang.blaze3d.platform.InputConstants;

import dev.bedrockcreative.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

/**
 * Optional "no flight drift": while flying (creative or spectator), letting go of the movement
 * keys stops you on the spot instead of gliding to a halt. Toggled with a rebindable key
 * (default N) and saved in the config file.
 *
 * <p>Works on any server: the client already decides its own movement, and this only removes
 * leftover momentum, never adds speed.
 */
public final class FlightDrift {
	public static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bedrockcreative", "main"));
	public static final KeyMapping TOGGLE_KEY = new KeyMapping("key.bedrockcreative.toggle_flight_drift",
			InputConstants.KEY_N, CATEGORY);

	private FlightDrift() {
	}

	/** Run at the end of every client tick. */
	public static void onEndTick(Minecraft mc) {
		while (TOGGLE_KEY.consumeClick()) {
			boolean on = !Config.noFlightDrift();
			Config.setNoFlightDrift(on);
			if (mc.player != null) {
				Platform.Holder.INSTANCE.overlayMessage(mc.player, Component.literal("Flight drift: ")
						.append(on ? Component.literal("OFF").withStyle(ChatFormatting.GREEN)
								: Component.literal("ON").withStyle(ChatFormatting.YELLOW)));
			}
		}
		LocalPlayer p = mc.player;
		if (!Config.noFlightDrift() || p == null || !p.getAbilities().flying) {
			return;
		}
		Input in = p.input.keyPresses;
		Vec3 v = p.getDeltaMovement();
		boolean moving = in.forward() || in.backward() || in.left() || in.right();
		boolean vertical = in.jump() || in.shift();
		double x = moving ? v.x : 0;
		double z = moving ? v.z : 0;
		double y = vertical ? v.y : 0;
		if (x != v.x || y != v.y || z != v.z) {
			p.setDeltaMovement(x, y, z);
		}
	}
}
