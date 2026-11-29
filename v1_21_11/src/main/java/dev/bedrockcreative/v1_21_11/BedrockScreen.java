package dev.bedrockcreative.v1_21_11;

import java.util.List;

import dev.bedrockcreative.v1_21_11.core.BedrockCreativeScreen;
import dev.bedrockcreative.v1_21_11.core.Gfx;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class BedrockScreen extends BedrockCreativeScreen {
	public BedrockScreen(LocalPlayer player) {
		super(player);
	}

	@Override
	public void render(GuiGraphics graphics, int mx, int my, float partialTick) {
		Gfx g = new G(graphics, font);
		drawBackLayer(g, mx, my);
		super.render(graphics, mx, my, partialTick);
		drawFrontLayer(g, mx, my);
	}

	private record G(GuiGraphics g, Font font) implements Gfx {
		@Override public void fill(int x0, int y0, int x1, int y1, int argb) { g.fill(x0, y0, x1, y1, argb); }
		@Override public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) { g.fillGradient(x0, y0, x1, y1, top, bottom); }
		@Override public void text(String s, int x, int y, int argb, boolean shadow) { g.drawString(font, s, x, y, argb, shadow); }
		@Override public void text(Component c, int x, int y, int argb, boolean shadow) { g.drawString(font, c, x, y, argb, shadow); }
		@Override public void sprite(Identifier id, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h); }
		@Override public void item(ItemStack stack, int x, int y) { g.renderItem(stack, x, y); }
		@Override public void decorations(ItemStack stack, int x, int y) { g.renderItemDecorations(font, stack, x, y); }
		@Override public void itemTooltip(ItemStack stack, int mx, int my) { g.setTooltipForNextFrame(font, stack, mx, my); }
		@Override public void tooltip(List<Component> lines, int mx, int my) { g.setComponentTooltipForNextFrame(font, lines, mx, my); }
		@Override public void scissor(int x0, int y0, int x1, int y1) { g.enableScissor(x0, y0, x1, y1); }
		@Override public void endScissor() { g.disableScissor(); }
		@Override public void nextLayer() { g.nextStratum(); }
		@Override public void entity(int x0, int y0, int x1, int y1, int size, float mx, float my, LivingEntity e) {
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, size, 0.0625F, mx, my, e);
		}
	}
}
