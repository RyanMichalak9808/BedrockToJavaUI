package dev.bedrockcreative.test;

import dev.bedrockcreative.v1_21_11.BedrockScreen;
import dev.bedrockcreative.v1_21_11.core.BedrockCreativeScreen;
import dev.bedrockcreative.v1_21_11.core.Category;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import dev.bedrockcreative.v1_21_11.core.Catalog;
import dev.bedrockcreative.v1_21_11.core.FlightDrift;
import dev.bedrockcreative.Config;

public class BedrockCreativeGameTest implements FabricClientGameTest {
	private static BedrockCreativeScreen screen(Minecraft mc) {
		return (BedrockCreativeScreen) mc.screen;
	}

	// Each version's real mouse button numbers (26.3 numbers them differently from 1.21.11).
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;
	private static final int MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;

	private static void moveTo(ClientGameTestContext ctx, int[] guiPos) {
		double scale = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos((guiPos[0] + 0.5) * scale, (guiPos[1] + 0.5) * scale);
	}

	private static void click(ClientGameTestContext ctx, int[] guiPos, int button) {
		moveTo(ctx, guiPos);
		ctx.getInput().pressMouse(button);
		ctx.waitTick();
	}

	/**
	 * Shift+left-click. Fabric's test input always sends mouse clicks with no modifier keys (on 26.3
	 * it ignores a held Shift), so this delivers the click to the screen exactly as a real Shift+click
	 * arrives: a press and a release with the Shift modifier set.
	 */
	private static void shiftClick(ClientGameTestContext ctx, int[] guiPos) {
		moveTo(ctx, guiPos);
		ctx.waitTick();
		ctx.runOnClient(mc -> {
			MouseButtonEvent e = new MouseButtonEvent(guiPos[0] + 0.5, guiPos[1] + 0.5, new MouseButtonInfo(LEFT, SHIFT));
			screen(mc).mouseClicked(e, false);
			screen(mc).mouseReleased(e);
		});
		ctx.waitTick();
	}

	private static final int SHIFT = 1; // modifier bit for Shift in both versions

	/** Holds a mouse button and sweeps across player slots, like dragging items in Java. */
	private static void drag(ClientGameTestContext ctx, int button, int... menuSlots) {
		int[] first = ctx.computeOnClient(mc -> screen(mc).slotCenter(menuSlots[0]));
		moveTo(ctx, first);
		ctx.getInput().holdMouse(button);
		ctx.waitTick();
		for (int idx : menuSlots) {
			int[] p = ctx.computeOnClient(mc -> screen(mc).slotCenter(idx));
			moveTo(ctx, p);
			ctx.waitTick();
			moveTo(ctx, new int[] {p[0] + 1, p[1] + 1});
			ctx.waitTick();
		}
		ctx.getInput().releaseMouse(button);
		ctx.waitTicks(3);
	}

	private static ItemStack cursor(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> screen(mc).carriedStack().copy());
	}

	/** Item counts on the server's copy of the player, by inventory index. */
	private static List<Integer> serverCounts(TestSingleplayerContext sp, int... inventoryMenuOrInvIndex) {
		return sp.getServer().computeOnServer(s -> {
			var inv = s.getPlayerList().getPlayers().get(0).getInventory();
			List<Integer> out = new java.util.ArrayList<>();
			for (int i : inventoryMenuOrInvIndex) {
				// inventory-menu indices 9..35 are the same as inventory indices; 36..44 map to 0..8
				int invIndex = i >= 36 && i <= 44 ? i - 36 : i;
				out.add(inv.getItem(invIndex).getCount());
			}
			return out;
		});
	}

	/** Takes one of an item from the list and drops it onto a hotbar slot (inventory-menu index). */
	private static void putOnHotbar(ClientGameTestContext ctx, String path, int menuSlot) {
		int cell = findCell(ctx, path);
		click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(cell)), LEFT);
		click(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(menuSlot)), LEFT);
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

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError("FAILED: " + what);
		}
		System.out.println("[bedrockcreative-test] OK: " + what);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getClientWorld().waitForChunksRender();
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
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(header)), LEFT);
			int after = ctx.computeOnClient(mc -> screen(mc).cellCount());
			check(after > before, "clicking a group expands it (" + before + " -> " + after + " cells)");
			ctx.takeScreenshot("bc-02-group-expanded");

			// ---- Clicks must behave exactly like Java's creative menu (real mouse input, real buttons).
			ctx.runOnClient(mc -> screen(mc).selectCategoryForTest(Category.SEARCH));
			int stone = findCell(ctx, "stone");
			int[] stonePos = ctx.computeOnClient(mc -> screen(mc).cellCenter(stone));
			click(ctx, stonePos, LEFT);
			check(cursor(ctx).is(Items.STONE) && cursor(ctx).getCount() == 1, "left-click an item gives one, like Java (" + cursor(ctx) + ")");
			click(ctx, stonePos, LEFT);
			check(cursor(ctx).getCount() == 2, "left-click the same item adds one (" + cursor(ctx).getCount() + ")");
			click(ctx, stonePos, RIGHT);
			check(cursor(ctx).getCount() == 1, "right-click the same item removes one (" + cursor(ctx).getCount() + ")");
			shiftClick(ctx, stonePos);
			check(cursor(ctx).getCount() == 64, "shift-click fills the stack (" + cursor(ctx).getCount() + ")");
			int dirt = findCell(ctx, "dirt");
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(dirt)), LEFT);
			check(cursor(ctx).isEmpty(), "left-click a different item deletes the held one");
			int stone2 = findCell(ctx, "stone");
			click(ctx, ctx.computeOnClient(mc -> screen(mc).cellCenter(stone2)), MIDDLE);
			check(cursor(ctx).getCount() == 64, "middle-click picks a full stack (" + cursor(ctx).getCount() + ")");

			// Left-drag splits evenly across slots (vanilla quick-craft).
			drag(ctx, LEFT, 18, 19, 20, 21);
			check(cursor(ctx).isEmpty() && serverCounts(sp, 18, 19, 20, 21).equals(List.of(16, 16, 16, 16)),
					"left-drag 64 over 4 slots puts 16 in each (server: " + serverCounts(sp, 18, 19, 20, 21) + ")");
			ctx.takeScreenshot("bc-02c-drag-split");
			// Double-click collects them back.
			int[] s18 = ctx.computeOnClient(mc -> screen(mc).slotCenter(18));
			double scale = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
			ctx.getInput().setCursorPos((s18[0] + 0.5) * scale, (s18[1] + 0.5) * scale);
			ctx.getInput().pressMouse(LEFT);
			ctx.getInput().pressMouse(LEFT);
			ctx.waitTicks(3);
			check(cursor(ctx).getCount() == 64 && serverCounts(sp, 18, 19, 20, 21).equals(List.of(0, 0, 0, 0)),
					"double-click collects the stack back (cursor " + cursor(ctx).getCount() + ", server " + serverCounts(sp, 18, 19, 20, 21) + ")");
			// Right-drag places one per slot.
			drag(ctx, RIGHT, 27, 28, 29);
			check(cursor(ctx).getCount() == 61 && serverCounts(sp, 27, 28, 29).equals(List.of(1, 1, 1)),
					"right-drag places one in each slot (cursor " + cursor(ctx).getCount() + ", server " + serverCounts(sp, 27, 28, 29) + ")");
			click(ctx, ctx.computeOnClient(mc -> screen(mc).trashCenter()), LEFT);
			check(cursor(ctx).isEmpty(), "clicking the trash deletes the held stack");

			// Number keys over the item list put a full stack on that hotbar slot.
			int gold = findCell(ctx, "gold_ingot");
			int[] goldPos = ctx.computeOnClient(mc -> screen(mc).cellCenter(gold));
			ctx.getInput().setCursorPos((goldPos[0] + 0.5) * scale, (goldPos[1] + 0.5) * scale);
			ctx.waitTick();
			ctx.getInput().pressKey(o -> o.keyHotbarSlots[4]);
			ctx.waitTicks(3);
			check(serverCounts(sp, 4).equals(List.of(64)), "number key 5 over an item fills hotbar slot 5 (server " + serverCounts(sp, 4) + ")");

			// Shift-click in the inventory equips armor and shields (vanilla InventoryMenu rules).
			putOnHotbar(ctx, "iron_chestplate", 42);
			putOnHotbar(ctx, "shield", 43);
			putOnHotbar(ctx, "iron_boots", 44);
			for (int idx : new int[] {42, 43, 44}) {
				shiftClick(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(idx)));
			}
			ctx.waitTicks(5);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)),
					"shift-click a chestplate in the inventory equips it");
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)),
					"shift-click a shield in the inventory puts it in the offhand");
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)),
					"shift-click boots in the inventory equips them");
			putOnHotbar(ctx, "iron_chestplate", 42);
			shiftClick(ctx, ctx.computeOnClient(mc -> screen(mc).slotCenter(42)));
			ctx.waitTicks(5);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().countItem(Items.IRON_CHESTPLATE)) >= 2
					&& serverCounts(sp, 6).equals(List.of(0)),
					"with the chest slot full, shift-click moves a chestplate into the inventory");
			ctx.takeScreenshot("bc-02b-equipped");
			ctx.runOnClient(mc -> screen(mc).setSearchForTest(""));

			String[] names = {"bc-03-equipment", "bc-04-items", "bc-05-nature", "bc-06-search"};
			Category[] cats = {Category.EQUIPMENT, Category.ITEMS, Category.NATURE, Category.SEARCH};
			for (int i = 0; i < cats.length; i++) {
				int tab = cats[i].ordinal();
				click(ctx, ctx.computeOnClient(mc -> screen(mc).tabCenter(tab)), LEFT);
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
				click(ctx, gemPos, LEFT);
				moveTo(ctx, gemPos);
				ctx.waitTicks(2);
				ctx.takeScreenshot("bc-07b-gems-group-expanded");
			}
			ctx.runOnClient(mc -> screen(mc).selectCategoryForTest(Category.SEARCH));
			ctx.runOnClient(mc -> screen(mc).setSearchForTest("diamond"));
			ctx.waitTicks(2);
			int found = ctx.computeOnClient(mc -> screen(mc).cellCount());
			check(found > 5, "search for 'diamond' finds " + found + " items");
			ctx.takeScreenshot("bc-07-search-diamond");

			click(ctx, ctx.computeOnClient(mc -> screen(mc).toggleCenter()), LEFT);
			ctx.waitForScreen(CreativeModeInventoryScreen.class);
			check(true, "Java toggle opens the vanilla creative screen");
			ctx.waitTicks(2);
			ctx.takeScreenshot("bc-08-java-mode");
			ctx.clickScreenButton("B");
			ctx.waitForScreen(BedrockScreen.class);
			check(true, "'B' button switches back to the Bedrock screen");
			ctx.getInput().pressKey(o -> o.keyInventory);
			ctx.waitFor(mc -> mc.screen == null);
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
