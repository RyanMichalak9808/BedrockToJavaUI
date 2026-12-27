//? if <1.20.2 {
package dev.bedrockcreative.ver;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** GUI sprites with stretchable borders, which Minecraft only gained in 1.20.2. Reads the same files. */
final class NineSlice {
	private record Info(Identifier texture, int w, int h, int border) {
	}

	private static final Map<Identifier, Info> CACHE = new HashMap<>();

	private NineSlice() {
	}

	static void draw(GuiGraphics g, Identifier id, int x, int y, int w, int h) {
		Info i = CACHE.computeIfAbsent(id, NineSlice::load);
		RenderSystem.enableBlend();
		int b = Math.min(i.border, Math.min(w, h) / 2);
		if (b == 0) {
			g.blit(i.texture, x, y, w, h, 0, 0, i.w, i.h, i.w, i.h);
			return;
		}
		int[] dx = {x, x + b, x + w - b, x + w}, dy = {y, y + b, y + h - b, y + h};
		int[] sx = {0, b, i.w - b, i.w}, sy = {0, b, i.h - b, i.h};
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				int dw = dx[c + 1] - dx[c], dh = dy[r + 1] - dy[r];
				if (dw > 0 && dh > 0) {
					g.blit(i.texture, dx[c], dy[r], dw, dh, sx[c], sy[r], sx[c + 1] - sx[c], sy[r + 1] - sy[r], i.w, i.h);
				}
			}
		}
	}

	private static Info load(Identifier id) {
		Identifier tex = Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/gui/sprites/" + id.getPath() + ".png");
		ResourceManager rm = Minecraft.getInstance().getResourceManager();
		int w = 16, h = 16, border = 0;
		try (InputStream in = rm.open(tex); NativeImage img = NativeImage.read(in)) {
			w = img.getWidth();
			h = img.getHeight();
			var meta = rm.getResource(Identifier.fromNamespaceAndPath(tex.getNamespace(), tex.getPath() + ".mcmeta"));
			if (meta.isPresent()) {
				try (var reader = meta.get().openAsReader()) {
					JsonObject scaling = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("gui").getAsJsonObject("scaling");
					border = scaling.get("border").getAsInt();
				}
			}
		} catch (java.io.IOException e) {
			dev.bedrockcreative.BedrockCreativeClient.LOGGER.warn("Could not read {}", tex, e);
		}
		return new Info(tex, w, h, border);
	}
}
//? }
