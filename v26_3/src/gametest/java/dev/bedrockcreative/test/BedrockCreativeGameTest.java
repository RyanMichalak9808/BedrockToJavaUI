package dev.bedrockcreative.test;

import dev.bedrockcreative.v26_3.BedrockScreen;
import dev.bedrockcreative.v26_3.core.BedrockCreativeScreen;
import dev.bedrockcreative.v26_3.core.Category;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import dev.bedrockcreative.v26_3.core.Catalog;

public class BedrockCreativeGameTest implements FabricClientGameTest {
	private static BedrockCreativeScreen screen(Minecraft mc) {
		return (BedrockCreativeScreen) mc.gui.screen();
	}

	private static void click(ClientGameTestContext ctx, int[] guiPos, int button) {
		double scale = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos((guiPos[0] + 0.5) * scale, (guiPos[1] + 0.5) * scale);
		ctx.getInput().pressMouse(button);
		ctx.waitTick();
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError("FAILED: " + what);
		}
		System.out.println("[bedrockcreative-test] OK: " + what);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode creative @a");
			ctx.waitTicks(10);

			ctx.getInput().pressKey(o -> o.keyInventory);
			ctx.waitForScreen(BedrockScreen.class);
			check(true, "inventory key opens the Bedrock creative screen");
			ctx.waitTicks(5);
			ctx.takeScreenshot("bc-01-construction");

			int header = ctx.computeOnClient(mc -> {
				BedrockCreativeScreen s = screen(mc);
				for (int i = 0; i < s.cellCount(); i++) if (s.isGroupHeader(i)) return i;
				return -1;
			});
			check(header >= 0, "construction category has collapsible groups");
			int before = ctx.computeOnClient(mc -> screen(mc).cellCount());
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(header)), 0);
			int after = ctx.computeOnClient(mc -> screen(mc).cellCount());
			check(after > before, "clicking a group expands it (" + before + " -> " + after + " cells)");
			ctx.takeScreenshot("bc-02-group-expanded");

			int item = header + 1; // first child of the expanded group
			ItemStack picked = ctx.computeOnClient(mc -> screen(mc).cellStack(item).copy());
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(item)), 0);
			check(ctx.computeOnClient(mc -> !screen(mc).carriedStack().isEmpty()), "clicking an item picks up a stack");
			click(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(36)), 0);
			sp.getConnection().waitForServerboundPackets();
			ctx.waitTicks(5);
			ItemStack onServer = sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().getItem(0).copy());
			check(ItemStack.isSameItem(onServer, picked) && onServer.getCount() == picked.getMaxStackSize(),
					"server received " + onServer + " in hotbar slot 1");

			// right-click a cell for a single item, drop it into an inventory slot
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(item + 1)), 1);
			click(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(9)), 0);
			sp.getConnection().waitForServerboundPackets();
			ctx.waitTicks(5);
			int single = sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().getItem(9).getCount());
			check(single == 1, "right-click gives a single item (server count " + single + ")");

			String[] names = {"bc-03-equipment", "bc-04-items", "bc-05-nature", "bc-06-search"};
			Category[] cats = {Category.EQUIPMENT, Category.ITEMS, Category.NATURE, Category.SEARCH};
			for (int i = 0; i < cats.length; i++) {
				int tab = cats[i].ordinal();
				click(ctx, ctx.computeOnClient(mc -> screen(mc).tabCenter(tab)), 0);
				ctx.waitTicks(2);
				ctx.takeScreenshot(names[i]);
			}
			// Tag-driven grouping: the modded #c:gems items must share a group with vanilla gems in "Items".
			String gemGroup = ctx.computeOnClient(mc -> {
				for (Object o : screen(mc).catalogForTest().grouped(Category.ITEMS)) {
					if (o instanceof Catalog.Group g) {
						List<String> ids = g.items.stream().map(st -> BuiltInRegistries.ITEM.getKey(st.getItem()).toString()).toList();
						if (ids.contains("bctest:ruby")) {
							return g.name + " " + ids;
						}
					}
				}
				return null;
			});
			check(gemGroup != null && gemGroup.contains("bctest:sapphire") && gemGroup.contains("bctest:topaz")
					&& gemGroup.contains("minecraft:diamond"), "modded items are grouped by tag with vanilla: " + gemGroup);
			ctx.runOnClient(mc -> screen(mc).setSearchForTest("@bctest"));
			ctx.waitTicks(2);
			check(ctx.computeOnClient(mc -> screen(mc).cellCount()) == 3, "@mod search finds the 3 modded items");
			ctx.takeScreenshot("bc-07a-search-mod");
			ctx.runOnClient(mc -> screen(mc).setSearchForTest(""));
			int gemHeader = ctx.computeOnClient(mc -> {
				BedrockCreativeScreen s = screen(mc);
				for (int i = 0; i < s.cellCount(); i++) {
					if ("gem".equals(s.groupKey(i))) return i;
				}
				return -1;
			});
			check(gemHeader >= 0, "gems group exists in the Search tab");
			ctx.runOnClient(mc -> screen(mc).selectCategoryForTest(Category.ITEMS));
			ctx.waitTicks(2);
			int itemsGem = ctx.computeOnClient(mc -> {
				BedrockCreativeScreen s = screen(mc);
				for (int i = 0; i < s.cellCount(); i++) {
					if ("gem".equals(s.groupKey(i))) return i;
				}
				return -1;
			});
			int[] gemPos = ctx.computeOnClient(mc -> {
				BedrockCreativeScreen s = screen(mc);
				for (int guard = 0; guard < 200 && s.cellCenter(itemsGem) == null; guard++) {
					s.mouseScrolled(mc.getWindow().getGuiScaledWidth() / 2.0 - 100, mc.getWindow().getGuiScaledHeight() / 2.0, 0, -1);
				}
				return s.cellCenter(itemsGem);
			});
			check(itemsGem >= 0 && gemPos != null, "gems group is in the Items tab");
			if (gemPos != null) {
				click(ctx, gemPos, 0);
				double scale = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
				ctx.getInput().setCursorPos((gemPos[0] + 0.5) * scale, (gemPos[1] + 0.5) * scale);
				ctx.waitTicks(2);
				ctx.takeScreenshot("bc-07b-gems-group-expanded");
			}
			ctx.runOnClient(mc -> screen(mc).selectCategoryForTest(Category.SEARCH));
			ctx.runOnClient(mc -> screen(mc).setSearchForTest("diamond"));
			ctx.waitTicks(2);
			int found = ctx.computeOnClient(mc -> screen(mc).cellCount());
			check(found > 5, "search for 'diamond' finds " + found + " items");
			ctx.takeScreenshot("bc-07-search-diamond");

			click(ctx, ctx.computeOnClient(mc -> screen(mc).toggleCenter()), 0);
			ctx.waitForScreen(CreativeModeInventoryScreen.class);
			check(true, "Java toggle opens the vanilla creative screen");
			ctx.waitTicks(2);
			ctx.takeScreenshot("bc-08-java-mode");
			ctx.clickScreenButton("B");
			ctx.waitForScreen(BedrockScreen.class);
			check(true, "'B' button switches back to the Bedrock screen");
			ctx.getInput().pressKey(o -> o.keyInventory);
			ctx.waitFor(mc -> mc.gui.screen() == null);
			check(true, "inventory key closes the screen");
		}
	}
}
