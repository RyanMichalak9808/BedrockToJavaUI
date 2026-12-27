package dev.bedrockcreative.ver.core;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The small set of drawing operations the Bedrock screen needs; implemented once per Minecraft version. */
public interface Gfx {
	void fill(int x0, int y0, int x1, int y1, int argb);

	void gradient(int x0, int y0, int x1, int y1, int top, int bottom);

	void text(String s, int x, int y, int argb, boolean shadow);

	void text(Component c, int x, int y, int argb, boolean shadow);

	/** Draws a GUI atlas sprite, e.g. {@code bedrockcreative:panel}. */
	void sprite(net.minecraft.resources.Identifier sprite, int x, int y, int w, int h);

	/** Vanilla's empty-slot outline: helmet, chestplate, leggings, boots or shield. */
	void silhouette(String name, int x, int y);

	void item(ItemStack stack, int x, int y);

	void decorations(ItemStack stack, int x, int y);

	void itemTooltip(ItemStack stack, int mx, int my);

	void tooltip(List<Component> lines, int mx, int my);

	void scissor(int x0, int y0, int x1, int y1);

	void endScissor();

	/** Starts a new render layer so later draws sit on top of earlier items. */
	void nextLayer();

	void entity(int x0, int y0, int x1, int y1, int size, float mx, float my, LivingEntity entity);
}
