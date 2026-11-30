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
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import dev.bedrockcreative.v26_3.core.Catalog;
import dev.bedrockcreative.v26_3.core.FlightDrift;
import dev.bedrockcreative.Config;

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

	private static int findCell(ClientGameTestContext ctx, String path) {
		ctx.runOnClient(mc -> screen(mc).setSearchForTest(path));
		ctx.waitTick();
		return ctx.computeOnClient(mc -> {
			BedrockCreativeScreen s = screen(mc);
			for (int i = 0; i < s.cellCount(); i++) {
				if (!s.isGroupHeader(i) && BuiltInRegistries.ITEM.getKey(s.cellStack(i).getItem()).getPath().equals(path)) return i;
			}
			throw new AssertionError("item not found in catalog: " + path);
		});
	}

	private static void shiftClickCatalogItem(ClientGameTestContext ctx, String path) {
		int cell = findCell(ctx, path);
		int[] pos = ctx.computeOnClient(mc -> screen(mc).cellCenter(cell));
		ctx.runOnClient(mc -> screen(mc).mouseClicked(new MouseButtonEvent(pos[0], pos[1], new MouseButtonInfo(0, 1)), false));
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

			// Shift-click equips armor / offhand items, like the vanilla survival inventory.
			ctx.runOnClient(mc -> screen(mc).selectCategoryForTest(Category.SEARCH));
			shiftClickCatalogItem(ctx, "iron_chestplate");
			shiftClickCatalogItem(ctx, "shield");
			ctx.waitTicks(5);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)),
					"shift-click iron chestplate in the item list equips it");
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)),
					"shift-click shield in the item list puts it in the offhand");
			shiftClickCatalogItem(ctx, "iron_chestplate");
			ctx.waitTicks(5);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().countItem(Items.IRON_CHESTPLATE)) >= 2,
					"a second chestplate goes to the inventory when the chest slot is full");
			// From the inventory: put boots on the (empty) last hotbar slot, then shift-click them.
			int bootsCell = findCell(ctx, "iron_boots");
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(bootsCell)), 0);
			click(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(44)), 0);
			int[] hotbar9 = ctx.computeOnClient(mc -> screen(mc).slotCenter(44));
			ctx.runOnClient(mc -> screen(mc).mouseClicked(new MouseButtonEvent(hotbar9[0], hotbar9[1], new MouseButtonInfo(0, 1)), false));
			ctx.waitTicks(5);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)
					&& s.getPlayerList().getPlayers().get(0).getInventory().getItem(8).isEmpty()),
					"shift-click boots in the hotbar equips them");
			ctx.takeScreenshot("bc-02b-equipped");
			ctx.runOnClient(mc -> screen(mc).setSearchForTest(""));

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

			// Flight drift toggle: the keybind turns it on, and flying then stops dead on key release.
			check(!Config.noFlightDrift(), "flight drift removal is off by default");
			check(ctx.computeOnClient(mc -> FlightDrift.CATEGORY.label().getString().equals("Bedrock Creative")
					&& net.minecraft.network.chat.Component.translatable(FlightDrift.TOGGLE_KEY.getName()).getString().equals("Toggle Flight Drift")),
					"Controls shows a 'Bedrock Creative' section with 'Toggle Flight Drift'");
			ctx.getInput().pressKey(FlightDrift.TOGGLE_KEY);
			ctx.waitTicks(2);
			check(Config.noFlightDrift(), "the keybind turns flight drift removal on");
			ctx.runOnClient(mc -> {
				mc.player.getAbilities().flying = true;
				mc.player.setDeltaMovement(0.6, 0.3, 0.6);
			});
			ctx.waitTicks(2);
			double stopped = ctx.computeOnClient(mc -> mc.player.getDeltaMovement().length());
			check(stopped < 0.001, "with the switch on, flight stops when no keys are held (speed " + stopped + ")");
			ctx.getInput().pressKey(FlightDrift.TOGGLE_KEY);
			ctx.waitTicks(2);
			ctx.runOnClient(mc -> mc.player.setDeltaMovement(0.6, 0, 0.6));
			ctx.waitTicks(2);
			double drifting = ctx.computeOnClient(mc -> Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z));
			check(!Config.noFlightDrift() && drifting > 0.1, "with the switch off, flight still drifts (speed " + drifting + ")");
		}
	}
}
