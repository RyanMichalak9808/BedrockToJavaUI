package dev.bedrockcreative.ver.core;

import net.minecraft.client.KeyMapping;
//? if >=1.21.9 {
import net.minecraft.client.input.MouseButtonEvent;
//? } else {
import net.minecraft.client.gui.screens.Screen;
//? }

/** A mouse press, release or drag, in one shape for every Minecraft version. */
//? if >=1.21.9 {
public record Mouse(MouseButtonEvent event) {
	public double x() {
		return event.x();
	}

	public double y() {
		return event.y();
	}

	public int button() {
		return event.button();
	}

	public boolean shift() {
		return event.hasShiftDown();
	}

	public boolean matches(KeyMapping key) {
		return key.matchesMouse(event);
	}
}
//? } else {
public record Mouse(double x, double y, int button, boolean shift) {
	public Mouse(double x, double y, int button) {
		this(x, y, button, Screen.hasShiftDown());
	}

	public boolean matches(KeyMapping key) {
		return key.matchesMouse(button);
	}
}
//? }
