package dev.bedrockcreative.ver;

import java.util.List;

import dev.bedrockcreative.ver.core.BedrockCreativeScreen;
import dev.bedrockcreative.ver.core.Gfx;
import net.minecraft.client.gui.Font;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } else {
import net.minecraft.client.gui.GuiGraphics;
//? }
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
//? } else if >=1.21.6 {
import net.minecraft.client.renderer.RenderPipelines;
//? }
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Connects the shared screen to this Minecraft version's drawing API. */
public final class BedrockScreen extends BedrockCreativeScreen {
	public BedrockScreen(LocalPlayer player) {
		super(player);
	}

	//? if >=26.1 {
	//? if >=26.4 {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int mx = graphics.mouseX();
		int my = graphics.mouseY();
		Gfx g = new G(graphics, font);
		drawBackLayer(g, mx, my);
		super.extractRenderState(graphics);
		drawFrontLayer(g, mx, my);
	}
	//? } else {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float partialTick) {
		Gfx g = new G(graphics, font);
		drawBackLayer(g, mx, my);
		super.extractRenderState(graphics, mx, my, partialTick);
		drawFrontLayer(g, mx, my);
	}
	//? }

	private record G(GuiGraphicsExtractor g, Font font) implements Gfx {
		@Override public void fill(int x0, int y0, int x1, int y1, int argb) { g.fill(x0, y0, x1, y1, argb); }
		@Override public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) { g.fillGradient(x0, y0, x1, y1, top, bottom); }
		@Override public void text(String s, int x, int y, int argb, boolean shadow) { g.text(font, s, x, y, argb, shadow); }
		@Override public void text(Component c, int x, int y, int argb, boolean shadow) { g.text(font, c, x, y, argb, shadow); }
		//? if >=26.4 {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) { g.blitSprite(GuiPipeline.TEXTURED, id, x, y, w, h); }
		//? } else {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h); }
		//? }
		@Override public void silhouette(String name, int x, int y) { sprite(Identifier.withDefaultNamespace("container/slot/" + name), x, y, 16, 16); }
		@Override public void item(ItemStack stack, int x, int y) { g.item(stack, x, y); }
		@Override public void decorations(ItemStack stack, int x, int y) { g.itemDecorations(font, stack, x, y); }
		@Override public void itemTooltip(ItemStack stack, int mx, int my) { g.setTooltipForNextFrame(font, stack, mx, my); }
		@Override public void tooltip(List<Component> lines, int mx, int my) { g.setComponentTooltipForNextFrame(font, lines, mx, my); }
		@Override public void scissor(int x0, int y0, int x1, int y1) { g.enableScissor(x0, y0, x1, y1); }
		@Override public void endScissor() { g.disableScissor(); }
		@Override public void nextLayer() { g.nextStratum(); }
		@Override public void entity(int x0, int y0, int x1, int y1, int size, float mx, float my, LivingEntity e) {
			//? if >=26.4 {
			EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, size, 0.0625F, e);
			//? } else {
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, size, 0.0625F, mx, my, e);
			//? }
		}
	}
	//? } else {
	@Override
	public void render(GuiGraphics graphics, int mx, int my, float partialTick) {
		Gfx g = new G(graphics, font);
		//? if >=1.21.6 {
		drawBackLayer(g, mx, my);
		super.render(graphics, mx, my, partialTick);
		drawFrontLayer(g, mx, my);
		//? } else {
		// Before 1.21.6 a screen draws its own background, and layers are real depth offsets.
		//? if >=1.20.2 {
		renderTransparentBackground(graphics);
		//? } else {
		renderBackground(graphics);
		//? }
		graphics.pose().pushPose();
		drawBackLayer(g, mx, my);
		drawSearch(graphics, mx, my, partialTick);
		drawFrontLayer(g, mx, my);
		graphics.pose().popPose();
		//? }
	}

	//? if >=1.21.6 && <1.21.9 {
	/** Dims the world like vanilla inventory screens instead of blurring it. */
	@Override
	public void renderBackground(GuiGraphics graphics, int mx, int my, float partialTick) {
		renderTransparentBackground(graphics);
	}
	//? }

	private record G(GuiGraphics g, Font font) implements Gfx {
		@Override public void fill(int x0, int y0, int x1, int y1, int argb) { g.fill(x0, y0, x1, y1, argb); }
		@Override public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) { g.fillGradient(x0, y0, x1, y1, top, bottom); }
		@Override public void text(String s, int x, int y, int argb, boolean shadow) { g.drawString(font, s, x, y, argb, shadow); }
		@Override public void text(Component c, int x, int y, int argb, boolean shadow) { g.drawString(font, c, x, y, argb, shadow); }
		@Override public void item(ItemStack stack, int x, int y) { g.renderItem(stack, x, y); }
		@Override public void decorations(ItemStack stack, int x, int y) { g.renderItemDecorations(font, stack, x, y); }
		@Override public void scissor(int x0, int y0, int x1, int y1) { g.enableScissor(x0, y0, x1, y1); }
		@Override public void endScissor() { g.disableScissor(); }

		//? if >=1.21.6 {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) { g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h); }
		@Override public void itemTooltip(ItemStack stack, int mx, int my) { g.setTooltipForNextFrame(font, stack, mx, my); }
		@Override public void tooltip(List<Component> lines, int mx, int my) { g.setComponentTooltipForNextFrame(font, lines, mx, my); }
		@Override public void nextLayer() { g.nextStratum(); }
		//? } else {
		@Override public void itemTooltip(ItemStack stack, int mx, int my) { g.renderTooltip(font, stack, mx, my); }
		@Override public void tooltip(List<Component> lines, int mx, int my) { g.renderComponentTooltip(font, lines, mx, my); }
		@Override public void nextLayer() { g.pose().translate(0, 0, 200); }
		//? if >=1.21.2 {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) {
			g.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured, id, x, y, w, h);
		}
		//? } else if >=1.20.2 {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) {
			com.mojang.blaze3d.systems.RenderSystem.enableBlend();
			g.blitSprite(id, x, y, w, h);
		}
		//? } else {
		@Override public void sprite(Identifier id, int x, int y, int w, int h) { NineSlice.draw(g, id, x, y, w, h); }
		//? }
		//? }

		@Override
		public void silhouette(String name, int x, int y) {
			//? if >=1.21.4 {
			sprite(Identifier.withDefaultNamespace("container/slot/" + name), x, y, 16, 16);
			//? } else {
			Identifier id = Identifier.withDefaultNamespace("textures/item/empty_armor_slot_" + name + ".png");
			//? if >=1.21.2 {
			g.blit(net.minecraft.client.renderer.RenderType::guiTextured, id, x, y, 0, 0, 16, 16, 16, 16);
			//? } else {
			g.blit(id, x, y, 0, 0, 16, 16, 16, 16);
			//? }
			//? }
		}

		@Override
		public void entity(int x0, int y0, int x1, int y1, int size, float mx, float my, LivingEntity e) {
			//? if >=1.20.2 {
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, size, 0.0625F, mx, my, e);
			//? } else {
			int cx = (x0 + x1) / 2;
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, y1 - 4, size, cx - mx, y1 - 54 - my, e);
			//? }
		}
	}
	//? }
}
