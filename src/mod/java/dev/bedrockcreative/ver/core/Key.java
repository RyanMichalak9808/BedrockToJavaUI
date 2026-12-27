package dev.bedrockcreative.ver.core;

import net.minecraft.client.KeyMapping;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//? } else {
import net.minecraft.client.gui.screens.Screen;
//? }

/** A key press, in one shape for every Minecraft version. */
//? if >=1.21.9 {
public record Key(KeyEvent event) {
	public int key() {
		return event.key();
	}

	public boolean control() {
		return event.hasControlDown();
	}

	public boolean matches(KeyMapping mapping) {
		return mapping.matches(event);
	}
}
//? } else {
public record Key(int key, int scanCode, int modifiers) {
	public boolean control() {
		return Screen.hasControlDown();
	}

	public boolean matches(KeyMapping mapping) {
		return mapping.matches(key, scanCode);
	}
}
//? }
