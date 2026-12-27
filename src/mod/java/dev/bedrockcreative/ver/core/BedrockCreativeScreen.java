package dev.bedrockcreative.ver.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;

import dev.bedrockcreative.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? }
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Bedrock Edition style creative inventory: category tabs and collapsible item groups on the
 * left, the player's equipment, inventory and hotbar on the right. All inventory edits use the
 * same creative slot packets as the vanilla creative screen, so it works on any server.
 */
public abstract class BedrockCreativeScreen extends Screen {
	// Bedrock-flavoured palette
	private static final int TEXT = 0xFF3F3F3F;
	private static final int TEXT_DIM = 0xFF5E5E5E;
	private static final int TEXT_MOD = 0xFF3B5B9A;
	private static final String[] ARMOR_NAMES = {"helmet", "chestplate", "leggings", "boots"};

	/** The mod's own hand-drawn sprites (see tools/gen_textures.py). */
	private static Identifier sprite(String name) {
		return Identifier.fromNamespaceAndPath("bedrockcreative", name);
	}

	private static final Identifier PANEL_S = sprite("panel");
	private static final Identifier HEADER_S = sprite("header");
	private static final Identifier INSET_S = sprite("inset");
	private static final Identifier BUTTON_S = sprite("button");
	private static final Identifier BUTTON_HOVER_S = sprite("button_hover");
	private static final Identifier TAB_S = sprite("tab");
	private static final Identifier TAB_HOVER_S = sprite("tab_hover");
	private static final Identifier TAB_SELECTED_S = sprite("tab_selected");
	private static final Identifier SLOT_S = sprite("slot");
	private static final Identifier SLOT_GROUP_S = sprite("slot_group");
	private static final Identifier SLOT_CHILD_S = sprite("slot_child");
	private static final Identifier SLOT_TRASH_S = sprite("slot_trash");
	private static final Identifier SLOT_HOVER_S = sprite("slot_hover");
	private static final Identifier SLOT_SELECTED_S = sprite("slot_selected");
	private static final Identifier SCROLL_TRACK_S = sprite("scroll_track");
	private static final Identifier SCROLL_THUMB_S = sprite("scroll_thumb");
	private static final Identifier SCROLL_THUMB_HOVER_S = sprite("scroll_thumb_hover");
	private static final Identifier GRIP_S = sprite("grip");
	private static final Identifier PREVIEW_S = sprite("preview");
	private static final Identifier BADGE_PLUS_S = sprite("badge_plus");
	private static final Identifier BADGE_MINUS_S = sprite("badge_minus");
	private static final Identifier ICON_CLOSE_S = sprite("icon_close");
	private static final Identifier ICON_SEARCH_S = sprite("icon_search");
	private static final Identifier ICON_TRASH_S = sprite("icon_trash");
	private static final Identifier FIELD_S = sprite("field");
	private static final Identifier FIELD_FOCUSED_S = sprite("field_focused");

	private static final int PAD = 7;
	private static final int CELL = 18;
	private static final int COLS = 9;
	private static final int SCROLL_W = 8;
	private static final int BOX_PAD = 4;
	private static final int LEFT_W = COLS * CELL + 4 + SCROLL_W + 2 * BOX_PAD;
	private static final int RIGHT_W = COLS * CELL;
	private static final int GAP = 10;
	private static final int HEADER = 18;
	private static final int TAB_W = 34;
	private static final int TAB_H = 22;
	private static final int STATUS_H = 12;
	private static final int PANEL_H = 196;

	// Remembered for the whole session, like Bedrock.
	private static Category lastCategory = Category.CONSTRUCTION;
	private static final Map<Category, Set<String>> EXPANDED = new EnumMap<>(Category.class);
	private static final Map<Category, Integer> SCROLL = new EnumMap<>(Category.class);

	protected final LocalPlayer player;
	private final Catalog catalog = new Catalog();
	private Category category = lastCategory;
	private CreativeInventoryListener listener;
	// vanilla AbstractContainerScreen click state
	private Target lastClickTarget;
	private boolean doubleclick;
	private boolean skipNextRelease;
	private boolean isQuickCrafting;
	private int quickCraftingButton;
	private int quickCraftingType;
	private int quickCraftingRemainder;
	private final Set<Integer> quickCraftSlots = new LinkedHashSet<>();
	private ItemStack lastQuickMoved = ItemStack.EMPTY;
	private List<Cell> cells = List.of();
	private int scrollRow;
	private boolean draggingScroll;
	private EditBox search;
	private double mouseX = -1, mouseY = -1;

	// layout
	private int px, py, pw, ph;
	private int boxX, boxY, boxW, boxH, statusY, tabsY;
	private int closeX, closeY;
	private int eqTop;
	private int fieldX, fieldY, fieldW;
	private static final int FIELD_H = 14;
	private int gridX, gridY, gridRows;
	private int sbX, sbY, sbH;
	private int rx;
	private int modelX0, modelY0, modelX1, modelY1;
	private int trashX, trashY;
	private int toggleX, toggleY, toggleW, toggleH;
	private final List<PSlot> pslots = new ArrayList<>();

	private record Cell(ItemStack stack, Catalog.Group group, boolean child) {
		boolean isHeader() {
			return group != null && !child;
		}
	}

	/** A player inventory slot, addressed by its index in {@code player.inventoryMenu}. */
	private record PSlot(int index, int x, int y) {
	}

	protected BedrockCreativeScreen(LocalPlayer player) {
		super(Component.translatable("itemGroup.inventory"));
		this.player = player;
		// The vanilla creative screen (if it was constructed first) points this at its picker menu.
		player.containerMenu = player.inventoryMenu;
	}

	// ------------------------------------------------------------------ setup

	@Override
	protected void init() {
		player.containerMenu = player.inventoryMenu;
		// Same as vanilla's creative screen: slot changes are sent to the server as creative slot packets.
		if (listener != null) {
			player.inventoryMenu.removeSlotListener(listener);
		}
		listener = new CreativeInventoryListener(minecraft);
		player.inventoryMenu.addSlotListener(listener);
		Catalog.refreshTabs(player, minecraft.options.operatorItemsTab().get());
		catalog.rebuild();
		layout();

		String old = search == null ? "" : search.getValue();
		fieldX = boxX + BOX_PAD;
		fieldY = boxY + 16;
		fieldW = boxW - 2 * BOX_PAD;
		// Unbordered: the field itself is our own sprite, drawn underneath.
		search = new EditBox(font, fieldX + 4, fieldY + 3, fieldW - 8, FIELD_H - 4, Component.literal("Search"));
		search.setBordered(false);
		search.setMaxLength(64);
		search.setValue(old);
		search.setHint(Component.literal("Search " + category.title + "...").withStyle(ChatFormatting.GRAY));
		search.setResponder(s -> refreshCells(true));
		addRenderableWidget(search);
		refreshCells(false);
		scrollRow = Compat.clamp(SCROLL.getOrDefault(category, 0), 0, maxScroll());
	}

	private void layout() {
		pw = PAD + LEFT_W + GAP + RIGHT_W + PAD;
		// Fixed size, matching the height of Java's creative menu (with its tabs), so switching
		// between the two doesn't make the screen jump. Only shrinks if the window is tiny.
		ph = Math.min(PANEL_H, height - 8);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		closeX = px + pw - PAD - 13;
		closeY = py + 3;

		// left: tabs sitting on a recessed content box
		tabsY = py + HEADER + 2;
		boxX = px + PAD;
		boxY = tabsY + TAB_H;
		boxW = LEFT_W;
		boxH = py + ph - PAD - boxY;
		statusY = boxY + boxH - STATUS_H - 2;
		gridX = boxX + BOX_PAD;
		gridY = boxY + 34;
		gridRows = Math.max(1, (statusY - 2 - gridY) / CELL);
		sbX = gridX + COLS * CELL + 4;
		sbY = gridY;
		sbH = gridRows * CELL;

		// right: equipment, then inventory anchored to the bottom
		rx = px + PAD + LEFT_W + GAP;
		int top = py + HEADER + 2;
		toggleW = font.width("Java") + 10;
		toggleH = 13;
		toggleX = rx + RIGHT_W - toggleW;
		toggleY = top - 1;
		eqTop = top + 14;
		int ey = eqTop;

		pslots.clear();
		for (int i = 0; i < 4; i++) {
			pslots.add(new PSlot(5 + i, rx, ey + i * CELL)); // helmet, chestplate, leggings, boots
		}
		modelX0 = rx + CELL + 3;
		modelY0 = ey;
		modelX1 = modelX0 + 68;
		modelY1 = ey + 4 * CELL;
		pslots.add(new PSlot(45, modelX1 + 3, ey + 3 * CELL)); // offhand
		trashX = rx + RIGHT_W - CELL;
		trashY = ey + 3 * CELL;

		int hy = py + ph - PAD - CELL;
		int iy = hy - 4 - 3 * CELL;
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) {
				pslots.add(new PSlot(9 + r * 9 + c, rx + c * CELL, iy + r * CELL));
			}
		}
		for (int c = 0; c < 9; c++) {
			pslots.add(new PSlot(36 + c, rx + c * CELL, hy));
		}
	}

	private void refreshCells(boolean resetScroll) {
		String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
		List<Cell> out = new ArrayList<>();
		if (!q.isEmpty()) {
			for (ItemStack s : catalog.items(category)) {
				if (Catalog.matches(s, q)) {
					out.add(new Cell(s, null, false));
				}
			}
		} else {
			Set<String> open = expanded(category);
			for (Object e : catalog.grouped(category)) {
				if (e instanceof ItemStack s) {
					out.add(new Cell(s, null, false));
				} else if (e instanceof Catalog.Group g) {
					out.add(new Cell(g.items.get(0), g, false));
					if (open.contains(g.key)) {
						for (ItemStack s : g.items) {
							out.add(new Cell(s, g, true));
						}
					}
				}
			}
		}
		cells = out;
		if (resetScroll) {
			scrollRow = 0;
		}
		scrollRow = Compat.clamp(scrollRow, 0, maxScroll());
	}

	private static Set<String> expanded(Category c) {
		return EXPANDED.computeIfAbsent(c, k -> new HashSet<>());
	}

	private int totalRows() {
		return (cells.size() + COLS - 1) / COLS;
	}

	private int maxScroll() {
		return Math.max(0, totalRows() - gridRows);
	}

	private void selectCategory(Category c) {
		if (c == category) {
			return;
		}
		SCROLL.put(category, scrollRow);
		category = c;
		lastCategory = c;
		search.setHint(Component.literal("Search " + c.title + "...").withStyle(ChatFormatting.GRAY));
		refreshCells(false);
		scrollRow = Compat.clamp(SCROLL.getOrDefault(c, 0), 0, maxScroll());
		if (c == Category.SEARCH) {
			setFocused(search);
			search.setFocused(true);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!player.getAbilities().instabuild) {
			Platform.Holder.INSTANCE.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player));
			return;
		}
		if (Catalog.refreshTabs(player, minecraft.options.operatorItemsTab().get())) {
			catalog.rebuild();
			refreshCells(false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	//? if >=1.21.9 {
	/** Dims the world like vanilla inventory screens instead of blurring it, so switching from Java's menu is seamless. */
	@Override
	public boolean isInGameUi() {
		return true;
	}
	//? }

	@Override
	public void onClose() {
		player.closeContainer();
		super.onClose();
	}

	@Override
	public void removed() {
		SCROLL.put(category, scrollRow);
		// When the screen closes because we disconnected there is nowhere to send the item; drop it
		// silently instead of crashing (vanilla's creative screen also just discards it).
		boolean connected = minecraft.gameMode != null && minecraft.getConnection() != null;
		if (!connected && listener != null) {
			player.inventoryMenu.removeSlotListener(listener);
			listener = null;
		}
		if (!carried().isEmpty() && connected) {
			ItemStack rest = insertIntoInventory(carried());
			if (!rest.isEmpty() && Compat.canDrop(player)) {
				drop(rest);
			}
		}
		setCarried(ItemStack.EMPTY);
		if (listener != null) {
			player.inventoryMenu.removeSlotListener(listener);
			listener = null;
		}
		super.removed();
	}

	// ------------------------------------------------------------------ inventory helpers

	private Slot slot(int index) {
		return player.inventoryMenu.getSlot(index);
	}

	private void setSlot(int index, ItemStack stack) {
		ItemStack s = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
		slot(index).set(s);
		player.inventoryMenu.broadcastChanges(); // the creative listener sends the change to the server
	}

	private void drop(ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		ItemStack s = stack.copy();
		Platform.Holder.INSTANCE.dropPredicted(player, s);
		minecraft.gameMode.handleCreativeModeItemDrop(s);
	}

	private static final int[] HOTBAR_THEN_MAIN = range(36, 45, 9, 36);

	private static int[] range(int... bounds) {
		List<Integer> l = new ArrayList<>();
		for (int i = 0; i < bounds.length; i += 2) {
			for (int j = bounds[i]; j < bounds[i + 1]; j++) {
				l.add(j);
			}
		}
		return l.stream().mapToInt(Integer::intValue).toArray();
	}

	/** Merges into matching stacks, then empty slots. Returns whatever did not fit. */
	private ItemStack insertInto(ItemStack stack, int[] targets) {
		ItemStack rest = stack.copy();
		for (int i : targets) {
			if (rest.isEmpty()) {
				break;
			}
			Slot sl = slot(i);
			ItemStack cur = sl.getItem();
			if (!cur.isEmpty() && Compat.sameItem(cur, rest)) {
				int room = sl.getMaxStackSize(cur) - cur.getCount();
				if (room > 0) {
					int n = Math.min(room, rest.getCount());
					setSlot(i, cur.copyWithCount(cur.getCount() + n));
					rest.shrink(n);
				}
			}
		}
		for (int i : targets) {
			if (rest.isEmpty()) {
				break;
			}
			Slot sl = slot(i);
			if (sl.getItem().isEmpty() && sl.mayPlace(rest)) {
				int n = Math.min(sl.getMaxStackSize(rest), rest.getCount());
				setSlot(i, rest.copyWithCount(n));
				rest.shrink(n);
			}
		}
		return rest.isEmpty() ? ItemStack.EMPTY : rest;
	}

	private ItemStack insertIntoInventory(ItemStack stack) {
		return insertInto(stack, HOTBAR_THEN_MAIN);
	}

	// ------------------------------------------------------------------ hit testing

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	private int cellIndexAt(double mx, double my) {
		if (!in(mx, my, gridX, gridY, COLS * CELL, gridRows * CELL)) {
			return -1;
		}
		int col = (int) ((mx - gridX) / CELL);
		int row = (int) ((my - gridY) / CELL) + scrollRow;
		int idx = row * COLS + col;
		return idx < cells.size() ? idx : -1;
	}

	private PSlot pslotAt(double mx, double my) {
		for (PSlot p : pslots) {
			if (in(mx, my, p.x, p.y, CELL, CELL)) {
				return p;
			}
		}
		return null;
	}

	private int tabAt(double mx, double my) {
		for (int i = 0; i < Category.values().length; i++) {
			if (in(mx, my, tabX(i), tabsY, TAB_W, TAB_H)) {
				return i;
			}
		}
		return -1;
	}

	private int tabX(int i) {
		return boxX + i * (TAB_W + 2);
	}

	private boolean overTrash(double mx, double my) {
		return in(mx, my, trashX, trashY, CELL, CELL);
	}

	private boolean overToggle(double mx, double my) {
		return in(mx, my, toggleX, toggleY, toggleW, toggleH);
	}

	// ------------------------------------------------------------------ input
	//
	// Click handling is a port of vanilla's AbstractContainerScreen (drag-to-split, double-click
	// collect, hotbar/offhand keys, pick and drop keys) and CreativeModeInventoryScreen.slotClicked
	// (the item-list rules), so every click does what it does in Java's creative menu. Clicks on the
	// player's slots run vanilla's own InventoryMenu click logic.

	private enum TargetKind { PLAYER, CATALOG, TRASH }

	/** A clickable slot: a player slot (by inventory-menu index), an item-list cell, or the trash. */
	private record Target(TargetKind kind, int index) {
	}

	private ItemStack carried() {
		return player.inventoryMenu.getCarried();
	}

	private void setCarried(ItemStack stack) {
		player.inventoryMenu.setCarried(stack);
	}

	/** Vanilla's container button numbers (0 left, 1 right, 2 middle), whatever the mouse API calls them. */
	private static int containerButton(int mouseButton) {
		if (mouseButton == InputConstants.MOUSE_BUTTON_LEFT) {
			return 0;
		}
		if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT) {
			return 1;
		}
		if (mouseButton == InputConstants.MOUSE_BUTTON_MIDDLE) {
			return 2;
		}
		return mouseButton;
	}

	private Target targetAt(double mx, double my) {
		PSlot ps = pslotAt(mx, my);
		if (ps != null) {
			return new Target(TargetKind.PLAYER, ps.index);
		}
		if (overTrash(mx, my)) {
			return new Target(TargetKind.TRASH, 0);
		}
		if (in(mx, my, gridX, gridY, COLS * CELL, gridRows * CELL)) {
			int col = (int) ((mx - gridX) / CELL);
			int row = (int) ((my - gridY) / CELL) + scrollRow;
			int idx = row * COLS + col;
			// Group headers are buttons, not slots; empty cells act like vanilla's empty picker slots.
			if (idx < cells.size() && cells.get(idx).isHeader()) {
				return null;
			}
			return new Target(TargetKind.CATALOG, idx);
		}
		return null;
	}

	private ItemStack itemAt(Target t) {
		if (t == null) {
			return ItemStack.EMPTY;
		}
		return switch (t.kind) {
			case PLAYER -> slot(t.index).getItem();
			case CATALOG -> t.index < cells.size() ? cells.get(t.index).stack : ItemStack.EMPTY;
			case TRASH -> ItemStack.EMPTY;
		};
	}

	private boolean clickedOutside(double mx, double my) {
		return !in(mx, my, px, py, pw, ph);
	}

	// Minecraft's input methods changed shape in 1.21.9; both shapes lead to the same handlers below.
	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return onMouseClicked(new Mouse(event), doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return onMouseDragged(new Mouse(event)) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return onMouseReleased(new Mouse(event));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return onKeyPressed(new Key(event));
	}

	private boolean superKeyPressed(Key key) {
		return super.keyPressed(key.event());
	}

	private void searchKeyPressed(Key key) {
		search.keyPressed(key.event());
	}

	private void searchClicked(Mouse mouse, boolean doubleClick) {
		super.mouseClicked(mouse.event(), doubleClick);
	}
	//? } else {
	private long lastClickTime;
	private int lastClickButton = -1;

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		long now = net.minecraft.Util.getMillis();
		boolean doubleClick = now - lastClickTime < 250L && lastClickButton == button;
		lastClickTime = now;
		lastClickButton = button;
		return onMouseClicked(new Mouse(mx, my, button), doubleClick);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		return onMouseDragged(new Mouse(mx, my, button)) || super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		return onMouseReleased(new Mouse(mx, my, button));
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		return onKeyPressed(new Key(key, scanCode, modifiers));
	}

	private boolean superKeyPressed(Key key) {
		return super.keyPressed(key.key(), key.scanCode(), key.modifiers());
	}

	private void searchKeyPressed(Key key) {
		search.keyPressed(key.key(), key.scanCode(), key.modifiers());
	}

	private void searchClicked(Mouse mouse, boolean doubleClick) {
		super.mouseClicked(mouse.x(), mouse.y(), mouse.button());
	}
	//? }

	public boolean onMouseClicked(Mouse event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		// --- our own widgets first
		if (in(mx, my, fieldX, fieldY, fieldW, FIELD_H)) {
			setFocused(search);
			search.setFocused(true);
			if (search.isMouseOver(mx, my)) {
				searchClicked(event, doubleClick);
			}
			if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
				search.setValue("");
			}
			return true;
		}
		if (search.isFocused()) {
			search.setFocused(false);
			setFocused(null);
		}
		int tab = tabAt(mx, my);
		if (tab >= 0) {
			selectCategory(Category.values()[tab]);
			return true;
		}
		if (in(mx, my, closeX, closeY, 13, 13)) {
			onClose();
			return true;
		}
		if (overToggle(mx, my)) {
			Config.setBedrockMode(false);
			Platform.Holder.INSTANCE.openJavaCreative();
			return true;
		}
		if (in(mx, my, sbX, sbY, SCROLL_W, sbH)) {
			draggingScroll = maxScroll() > 0;
			dragScroll(my);
			return true;
		}
		int cellIdx = cellIndexAt(mx, my);
		if (cellIdx >= 0 && cells.get(cellIdx).isHeader()) {
			toggleGroup(cells.get(cellIdx));
			return true;
		}

		// --- vanilla AbstractContainerScreen.mouseClicked
		Target t = targetAt(mx, my);
		boolean cloning = event.matches(minecraft.options.keyPickItem) && player.getAbilities().instabuild;
		doubleclick = t != null && t.equals(lastClickTarget) && doubleClick;
		skipNextRelease = false;
		int b = event.button();
		if (b != InputConstants.MOUSE_BUTTON_LEFT && b != InputConstants.MOUSE_BUTTON_RIGHT && !cloning) {
			checkHotbarMouseClicked(event, t);
		} else {
			int slotId = t != null ? 0 : -1;
			if (clickedOutside(mx, my)) {
				slotId = -999;
			}
			if (slotId != -1 && !isQuickCrafting) {
				if (carried().isEmpty()) {
					if (cloning) {
						slotClicked(t, slotId, containerButton(b), Click.CLONE);
					} else {
						boolean quickKey = slotId != -999 && event.shift();
						Click click = Click.PICKUP;
						if (quickKey) {
							lastQuickMoved = itemAt(t).copy();
							click = Click.QUICK_MOVE;
						} else if (slotId == -999) {
							click = Click.THROW;
						}
						slotClicked(t, slotId, containerButton(b), click);
					}
					skipNextRelease = true;
				} else {
					isQuickCrafting = true;
					quickCraftingButton = b;
					quickCraftSlots.clear();
					if (b == InputConstants.MOUSE_BUTTON_LEFT) {
						quickCraftingType = 0;
					} else if (b == InputConstants.MOUSE_BUTTON_RIGHT) {
						quickCraftingType = 1;
					} else if (cloning) {
						quickCraftingType = 2;
					}
				}
			}
		}
		lastClickTarget = t;
		return true;
	}

	private void toggleGroup(Cell cell) {
		Set<String> open = expanded(category);
		boolean opening = !open.remove(cell.group.key);
		if (opening) {
			open.add(cell.group.key);
		}
		refreshCells(false);
		if (opening) {
			// Like Bedrock: bring the freshly opened group into view.
			for (int i = 0; i < cells.size(); i++) {
				if (cells.get(i).isHeader() && cells.get(i).group == cell.group) {
					int headerRow = i / COLS;
					int lastRow = (i + cell.group.items.size()) / COLS;
					if (lastRow >= scrollRow + gridRows) {
						scrollRow = Compat.clamp(Math.min(headerRow, lastRow - gridRows + 1), 0, maxScroll());
					}
					break;
				}
			}
		}
	}

	private void checkHotbarMouseClicked(Mouse event, Target t) {
		if (t != null && carried().isEmpty()) {
			if (event.matches(minecraft.options.keySwapOffhand)) {
				slotClicked(t, 0, 40, Click.SWAP);
				return;
			}
			for (int i = 0; i < 9; i++) {
				if (event.matches(minecraft.options.keyHotbarSlots[i])) {
					slotClicked(t, 0, i, Click.SWAP);
				}
			}
		}
	}

	private boolean onMouseDragged(Mouse event) {
		if (draggingScroll) {
			dragScroll(event.y());
			return true;
		}
		Target t = targetAt(event.x(), event.y());
		ItemStack c = carried();
		if (t != null && t.kind == TargetKind.PLAYER && shouldAddSlotToQuickCraft(slot(t.index), c)
				&& quickCraftSlots.add(t.index)) {
			recalculateQuickCraftRemaining();
			return true;
		}
		return t != null || !c.isEmpty(); // otherwise let the search box handle it
	}

	public boolean onMouseReleased(Mouse event) {
		if (draggingScroll) {
			draggingScroll = false;
			return true;
		}
		// --- vanilla AbstractContainerScreen.mouseReleased
		double mx = event.x();
		double my = event.y();
		Target t = targetAt(mx, my);
		int slotId = t != null ? 0 : -1;
		if (clickedOutside(mx, my)) {
			slotId = -999;
		}
		int b = event.button();
		int cb = containerButton(b);
		if (doubleclick && t != null && t.kind == TargetKind.PLAYER && b == InputConstants.MOUSE_BUTTON_LEFT
				&& player.inventoryMenu.canTakeItemForPickAll(ItemStack.EMPTY, slot(t.index))) {
			if (event.shift()) {
				if (!lastQuickMoved.isEmpty()) {
					Slot clicked = slot(t.index);
					for (PSlot p : pslots) {
						Slot target = slot(p.index);
						if (target.mayPickup(player) && target.hasItem() && target.container == clicked.container
								&& AbstractContainerMenu.canItemQuickReplace(target, lastQuickMoved, true)) {
							slotClicked(new Target(TargetKind.PLAYER, p.index), 0, cb, Click.QUICK_MOVE);
						}
					}
				}
			} else {
				slotClicked(t, slotId, cb, Click.PICKUP_ALL);
			}
			doubleclick = false;
		} else {
			if (isQuickCrafting && quickCraftingButton != b) {
				isQuickCrafting = false;
				quickCraftSlots.clear();
				skipNextRelease = true;
				return true;
			}
			if (skipNextRelease) {
				skipNextRelease = false;
				return true;
			}
			if (isQuickCrafting && !quickCraftSlots.isEmpty()) {
				quickCraftToSlots();
			} else if (!carried().isEmpty()) {
				if (event.matches(minecraft.options.keyPickItem)) {
					slotClicked(t, slotId, cb, Click.CLONE);
				} else {
					boolean quickKey = slotId != -999 && event.shift();
					if (quickKey) {
						lastQuickMoved = itemAt(t).copy();
					}
					slotClicked(t, slotId, cb, quickKey ? Click.QUICK_MOVE : Click.PICKUP);
				}
			}
		}
		isQuickCrafting = false;
		return true;
	}

	private boolean shouldAddSlotToQuickCraft(Slot slot, ItemStack c) {
		return isQuickCrafting
				&& !c.isEmpty()
				&& (c.getCount() > quickCraftSlots.size() || quickCraftingType == 2)
				&& AbstractContainerMenu.canItemQuickReplace(slot, c, true)
				&& slot.mayPlace(c)
				&& player.inventoryMenu.canDragTo(slot);
	}

	private static int quickCraftPlaceCount(int slots, int type, ItemStack stack) {
		return switch (type) {
			case 0 -> stack.getCount() / slots;
			case 1 -> 1;
			case 2 -> stack.getMaxStackSize();
			default -> stack.getCount();
		};
	}

	private void recalculateQuickCraftRemaining() {
		ItemStack c = carried();
		if (!c.isEmpty() && isQuickCrafting) {
			if (quickCraftingType == 2) {
				quickCraftingRemainder = c.getMaxStackSize();
			} else {
				quickCraftingRemainder = c.getCount();
				for (int index : quickCraftSlots) {
					Slot s = slot(index);
					int carry = s.getItem().isEmpty() ? 0 : s.getItem().getCount();
					int maxSize = Math.min(c.getMaxStackSize(), s.getMaxStackSize(c));
					int newCount = Math.min(quickCraftPlaceCount(quickCraftSlots.size(), quickCraftingType, c) + carry, maxSize);
					quickCraftingRemainder -= newCount - carry;
				}
			}
		}
	}

	private void quickCraftToSlots() {
		slotClicked(null, -999, AbstractContainerMenu.getQuickcraftMask(0, quickCraftingType), Click.QUICK_CRAFT);
		for (int index : quickCraftSlots) {
			slotClicked(new Target(TargetKind.PLAYER, index), 0, AbstractContainerMenu.getQuickcraftMask(1, quickCraftingType), Click.QUICK_CRAFT);
		}
		slotClicked(null, -999, AbstractContainerMenu.getQuickcraftMask(2, quickCraftingType), Click.QUICK_CRAFT);
	}

	/** Port of CreativeModeInventoryScreen.slotClicked. */
	private void slotClicked(Target t, int slotId, int button, Click click) {
		boolean quickKey = click == Click.QUICK_MOVE;
		if (slotId == -999 && click == Click.PICKUP) {
			click = Click.THROW;
		}
		if (click == Click.THROW && !Compat.canDrop(player)) {
			return;
		}
		if (t == null) {
			if (click == Click.QUICK_CRAFT) {
				Platform.Holder.INSTANCE.menuClick(player.inventoryMenu, slotId, button, click, player);
				player.inventoryMenu.broadcastChanges();
			} else if (!carried().isEmpty() && slotId == -999) {
				if (button == 0) {
					drop(carried());
					setCarried(ItemStack.EMPTY);
				}
				if (button == 1) {
					drop(carried().split(1));
				}
			}
			return;
		}
		switch (t.kind) {
			case TRASH -> {
				if (quickKey) {
					for (int i = 0; i < player.inventoryMenu.slots.size(); i++) {
						slot(i).set(ItemStack.EMPTY);
					}
					player.inventoryMenu.broadcastChanges();
				} else {
					setCarried(ItemStack.EMPTY);
				}
			}
			case PLAYER -> {
				Slot s = slot(t.index);
				if (!s.mayPickup(player)) {
					return;
				}
				if (click == Click.THROW && s.hasItem()) {
					drop(s.remove(button == 0 ? 1 : s.getItem().getMaxStackSize()));
				} else {
					Platform.Holder.INSTANCE.menuClick(player.inventoryMenu, t.index, button, click, player);
				}
				player.inventoryMenu.broadcastChanges();
			}
			case CATALOG -> {
				if (click == Click.QUICK_CRAFT) {
					return;
				}
				ItemStack c = carried();
				ItemStack clicked = itemAt(t);
				if (click == Click.SWAP) {
					if (!clicked.isEmpty()) {
						player.getInventory().setItem(button, clicked.copyWithCount(clicked.getMaxStackSize()));
						player.inventoryMenu.broadcastChanges();
					}
					return;
				}
				if (click == Click.CLONE) {
					if (c.isEmpty() && !clicked.isEmpty()) {
						setCarried(clicked.copyWithCount(clicked.getMaxStackSize()));
					}
					return;
				}
				if (click == Click.THROW) {
					if (!clicked.isEmpty()) {
						drop(clicked.copyWithCount(button == 0 ? 1 : clicked.getMaxStackSize()));
					}
					return;
				}
				if (!c.isEmpty() && !clicked.isEmpty() && Compat.sameItem(c, clicked)) {
					if (button == 0) {
						if (quickKey) {
							c.setCount(c.getMaxStackSize());
						} else if (c.getCount() < c.getMaxStackSize()) {
							c.grow(1);
						}
					} else {
						c.shrink(1);
					}
				} else if (!clicked.isEmpty() && c.isEmpty()) {
					int count = quickKey ? clicked.getMaxStackSize() : clicked.getCount();
					setCarried(clicked.copyWithCount(count));
				} else if (button == 0) {
					setCarried(ItemStack.EMPTY);
				} else if (!c.isEmpty()) {
					c.shrink(1);
				}
			}
		}
	}

	private void dragScroll(double my) {
		int max = maxScroll();
		if (max <= 0) {
			scrollRow = 0;
			return;
		}
		int thumb = thumbHeight();
		double t = (my - sbY - thumb / 2.0) / (sbH - thumb);
		scrollRow = Compat.clamp((int) Math.round(t * max), 0, max);
	}

	private int thumbHeight() {
		int total = Math.max(1, totalRows());
		return Compat.clamp(sbH * gridRows / total, 12, sbH);
	}

	@Override
	public void mouseMoved(double mx, double my) {
		mouseX = mx;
		mouseY = my;
		super.mouseMoved(mx, my);
	}

	//? if >=1.20.2 {
	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return onMouseScrolled(mx, my, sy) || super.mouseScrolled(mx, my, sx, sy);
	}
	//? } else {
	@Override
	public boolean mouseScrolled(double mx, double my, double sy) {
		return onMouseScrolled(mx, my, sy) || super.mouseScrolled(mx, my, sy);
	}
	//? }

	public boolean onMouseScrolled(double mx, double my, double sy) {
		if (in(mx, my, px, boxY, PAD + LEFT_W + GAP / 2, boxH) && sy != 0) {
			scrollRow = Compat.clamp(scrollRow - (int) Math.signum(sy), 0, maxScroll());
			return true;
		}
		return false;
	}

	private boolean onKeyPressed(Key event) {
		if (search.isFocused()) {
			if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
				search.setFocused(false);
				setFocused(null);
				return true;
			}
			searchKeyPressed(event);
			return true;
		}
		if (event.key() == InputConstants.KEY_SLASH || (event.key() == InputConstants.KEY_F && event.control())) {
			setFocused(search);
			search.setFocused(true);
			return true;
		}
		// --- vanilla AbstractContainerScreen.keyPressed
		if (superKeyPressed(event)) {
			return true;
		}
		if (event.matches(minecraft.options.keyInventory)) {
			onClose();
			return true;
		}
		Target hovered = targetAt(mouseX, mouseY);
		if (carried().isEmpty() && hovered != null) {
			if (event.matches(minecraft.options.keySwapOffhand)) {
				slotClicked(hovered, 0, 40, Click.SWAP);
				return true;
			}
			for (int i = 0; i < 9; i++) {
				if (event.matches(minecraft.options.keyHotbarSlots[i])) {
					slotClicked(hovered, 0, i, Click.SWAP);
					return true;
				}
			}
		}
		if (hovered != null && !itemAt(hovered).isEmpty()) {
			if (event.matches(minecraft.options.keyPickItem)) {
				slotClicked(hovered, 0, 0, Click.CLONE);
				return true;
			}
			if (event.matches(minecraft.options.keyDrop)) {
				slotClicked(hovered, 0, event.control() ? 1 : 0, Click.THROW);
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ automated-test hooks (screen coordinates of UI parts)

	public int[] tabCenter(int tab) {
		return new int[] {tabX(tab) + TAB_W / 2, tabsY + TAB_H / 2};
	}

	/** Centre of the n-th visible catalog cell, or null when it is not on screen. */
	public int[] cellCenter(int n) {
		int rel = n - scrollRow * COLS;
		if (n >= cells.size() || rel < 0 || rel >= gridRows * COLS) {
			return null;
		}
		return new int[] {gridX + (rel % COLS) * CELL + CELL / 2, gridY + (rel / COLS) * CELL + CELL / 2};
	}

	public int[] slotCenter(int menuIndex) {
		for (PSlot p : pslots) {
			if (p.index == menuIndex) {
				return new int[] {p.x + CELL / 2, p.y + CELL / 2};
			}
		}
		return null;
	}

	public int[] trashCenter() {
		return new int[] {trashX + CELL / 2, trashY + CELL / 2};
	}

	public int[] toggleCenter() {
		return new int[] {toggleX + toggleW / 2, toggleY + toggleH / 2};
	}

	public int cellCount() {
		return cells.size();
	}

	public boolean isGroupHeader(int n) {
		return cells.get(n).isHeader();
	}

	public String groupKey(int n) {
		Cell c = cells.get(n);
		return c.isHeader() ? c.group.key : null;
	}

	public ItemStack cellStack(int n) {
		return cells.get(n).stack;
	}

	public ItemStack carriedStack() {
		return carried();
	}

	public void selectCategoryForTest(Category c) {
		selectCategory(c);
	}

	public Catalog catalogForTest() {
		return catalog;
	}

	public void setSearchForTest(String text) {
		search.setValue(text);
	}


	// ------------------------------------------------------------------ drawing

	/** Called by the version-specific subclass before vanilla widgets (the search box) are drawn. */
	protected void drawBackLayer(Gfx g, int mx, int my) {
		g.sprite(PANEL_S, px, py, pw, ph);

		// title bar + close button
		g.sprite(HEADER_S, px + 3, py + 3, pw - 6, HEADER - 1);
		button(g, closeX, closeY, 13, 13, in(mx, my, closeX, closeY, 13, 13));

		// left: recessed content box, then tabs on top of it (selected tab flows into the box)
		g.sprite(INSET_S, boxX, boxY, boxW, boxH);
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int x = tabX(i);
			if (cats[i] == category) {
				g.sprite(TAB_SELECTED_S, x, tabsY, TAB_W, boxY - tabsY + 2);
			} else {
				g.sprite(in(mx, my, x, tabsY, TAB_W, TAB_H) ? TAB_HOVER_S : TAB_S, x, tabsY + 3, TAB_W, TAB_H - 4);
			}
		}

		// search field
		g.sprite(search.isFocused() ? FIELD_FOCUSED_S : FIELD_S, fieldX, fieldY, fieldW, FIELD_H);

		// catalog slots
		for (int r = 0; r < gridRows; r++) {
			for (int c = 0; c < COLS; c++) {
				int idx = (r + scrollRow) * COLS + c;
				Identifier bg = SLOT_S;
				if (idx < cells.size()) {
					Cell cell = cells.get(idx);
					bg = cell.child ? SLOT_CHILD_S : cell.isHeader() ? SLOT_GROUP_S : SLOT_S;
				}
				g.sprite(bg, gridX + c * CELL, gridY + r * CELL, CELL, CELL);
			}
		}

		// scrollbar
		g.sprite(SCROLL_TRACK_S, sbX, sbY, SCROLL_W, sbH);
		int max = maxScroll();
		if (max > 0) {
			int th = thumbHeight();
			int ty = sbY + (int) ((sbH - th) * (scrollRow / (float) max));
			boolean hot = draggingScroll || in(mx, my, sbX, ty, SCROLL_W, th);
			g.sprite(hot ? SCROLL_THUMB_HOVER_S : SCROLL_THUMB_S, sbX, ty, SCROLL_W, th);
			if (th >= 12) {
				g.sprite(GRIP_S, sbX + 2, ty + th / 2 - 3, 4, 5);
			}
		}

		// status bar separator (engraved line)
		g.fill(boxX + BOX_PAD, statusY, boxX + boxW - BOX_PAD, statusY + 1, 0xFF8C8D93);
		g.fill(boxX + BOX_PAD, statusY + 1, boxX + boxW - BOX_PAD, statusY + 2, 0xFFDEDFE3);

		// right: divider, toggle, player preview, slots
		int dx = px + PAD + LEFT_W + GAP / 2;
		g.fill(dx - 1, py + HEADER + 4, dx, py + ph - PAD, 0xFF8C8D93);
		g.fill(dx, py + HEADER + 4, dx + 1, py + ph - PAD, 0xFFEAEBEF);
		button(g, toggleX, toggleY, toggleW, toggleH, overToggle(mx, my));

		g.sprite(PREVIEW_S, modelX0, modelY0, modelX1 - modelX0, modelY1 - modelY0);
		g.gradient(modelX0 + 1, modelY0 + 1, modelX1 - 1, (modelY0 + modelY1) / 2, 0x22A0C0FF, 0x00000000);

		for (PSlot p : pslots) {
			g.sprite(SLOT_S, p.x, p.y, CELL, CELL);
		}
		g.sprite(SLOT_TRASH_S, trashX, trashY, CELL, CELL);
	}

	//? if <1.21.6 {
	protected void drawSearch(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float partialTick) {
		search.render(g, mx, my, partialTick);
	}
	//? }

	/** Called by the version-specific subclass after vanilla widgets are drawn. */
	protected void drawFrontLayer(Gfx g, int mx, int my) {
		mouseX = mx;
		mouseY = my;

		// texts
		Component title = Component.literal("Creative Inventory");
		g.text(title, px + (pw - font.width(title)) / 2, py + 6, TEXT, false);
		g.sprite(ICON_CLOSE_S, closeX + 2, closeY + 2, 9, 9);
		String count = catalog.items(category).size() + " items";
		int groups = catalog.groupCount(category);
		Component catTitle = Component.literal(category.title).withStyle(ChatFormatting.BOLD);
		int room = boxW - 2 * BOX_PAD - font.width(catTitle) - 8;
		if (groups > 0 && search.getValue().isBlank() && font.width(groups + " groups · " + count) <= room) {
			count = groups + " groups · " + count;
		}
		g.text(catTitle, boxX + BOX_PAD + 1, boxY + 5, TEXT, false);
		g.text(count, boxX + boxW - BOX_PAD - font.width(count), boxY + 5, TEXT_DIM, false);
		g.text("Java", toggleX + 5, toggleY + 3, TEXT, false);
		g.text(Component.translatable("container.inventory").getString(), rx, toggleY + 3, TEXT, false);

		// tab icons
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int yOff = cats[i] == category ? 0 : 2;
			int ix = tabX(i) + (TAB_W - 16) / 2;
			if (cats[i] == Category.SEARCH) {
				g.sprite(ICON_SEARCH_S, ix, tabsY + 3 + yOff, 16, 16);
			} else {
				g.item(cats[i].icon(), ix, tabsY + 3 + yOff);
			}
		}

		g.entity(modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 1, 30, mx, my, player);

		// empty-slot silhouettes
		for (int i = 0; i < 4; i++) {
			PSlot p = pslotFor(5 + i);
			if (p != null && slot(p.index).getItem().isEmpty()) {
				g.silhouette(ARMOR_NAMES[i], p.x + 1, p.y + 1);
			}
		}
		PSlot off = pslotFor(45);
		if (off != null && slot(45).getItem().isEmpty()) {
			g.silhouette("shield", off.x + 1, off.y + 1);
		}

		// catalog items
		g.scissor(gridX, gridY, gridX + COLS * CELL, gridY + gridRows * CELL);
		for (int r = 0; r < gridRows; r++) {
			for (int c = 0; c < COLS; c++) {
				int idx = (r + scrollRow) * COLS + c;
				if (idx >= cells.size()) {
					break;
				}
				g.item(cells.get(idx).stack, gridX + c * CELL + 1, gridY + r * CELL + 1);
			}
		}
		g.endScissor();
		if (cells.isEmpty()) {
			String msg = "No items match \"" + search.getValue().trim() + "\"";
			msg = font.plainSubstrByWidth(msg, COLS * CELL - 8);
			g.text(msg, gridX + (COLS * CELL - font.width(msg)) / 2, gridY + gridRows * CELL / 2 - 4, 0xFFF2F3F6, true);
		}

		// player items
		for (PSlot p : pslots) {
			ItemStack s = slot(p.index).getItem();
			if (isQuickCrafting && quickCraftSlots.size() > 1 && quickCraftSlots.contains(p.index) && !carried().isEmpty()) {
				// Like vanilla: preview what each slot will hold when the drag is released.
				ItemStack c = carried();
				int carry = s.isEmpty() ? 0 : s.getCount();
				int maxSize = Math.min(c.getMaxStackSize(), slot(p.index).getMaxStackSize(c));
				s = c.copyWithCount(Math.min(quickCraftPlaceCount(quickCraftSlots.size(), quickCraftingType, c) + carry, maxSize));
				g.fill(p.x + 1, p.y + 1, p.x + CELL - 1, p.y + CELL - 1, 0x80FFFFFF);
			}
			if (!s.isEmpty()) {
				g.item(s, p.x + 1, p.y + 1);
				g.decorations(s, p.x + 1, p.y + 1);
			}
		}

		g.nextLayer();
		// group markers (+ / -) over the item icons
		for (int r = 0; r < gridRows; r++) {
			for (int c = 0; c < COLS; c++) {
				int idx = (r + scrollRow) * COLS + c;
				if (idx >= cells.size()) {
					break;
				}
				Cell cell = cells.get(idx);
				if (cell.isHeader()) {
					boolean open = expanded(category).contains(cell.group.key);
					g.sprite(open ? BADGE_MINUS_S : BADGE_PLUS_S, gridX + c * CELL + 11, gridY + r * CELL + 11, 7, 7);
				}
			}
		}
		g.sprite(ICON_TRASH_S, trashX + 1, trashY + 1, 16, 16);
		PSlot selected = pslotFor(36 + Compat.selectedSlot(player));
		if (selected != null) {
			g.sprite(SLOT_SELECTED_S, selected.x - 2, selected.y - 2, 22, 22);
		}

		// hover highlight, status bar, tooltips
		int idx = cellIndexAt(mx, my);
		PSlot ps = pslotAt(mx, my);
		String statusL;
		String statusR = "";
		int statusRColor = TEXT_MOD;
		if (idx >= 0) {
			int rel = idx - scrollRow * COLS;
			hover(g, gridX + (rel % COLS) * CELL, gridY + (rel / COLS) * CELL);
			Cell cell = cells.get(idx);
			if (cell.isHeader()) {
				boolean open = expanded(category).contains(cell.group.key);
				statusL = cell.group.name + " · " + cell.group.items.size() + " items";
				statusR = open ? "Click to collapse" : "Click to expand";
				statusRColor = TEXT_DIM;
				if (carried().isEmpty()) {
					g.tooltip(List.of(
							Component.literal(cell.group.name).withStyle(ChatFormatting.YELLOW),
							Component.literal(cell.group.items.size() + " items").withStyle(ChatFormatting.GRAY),
							Component.literal(open ? "Click to collapse" : "Click to expand").withStyle(ChatFormatting.DARK_GRAY)), mx, my);
				}
			} else {
				statusL = cell.stack.getHoverName().getString();
				statusR = Catalog.modName(cell.stack);
				if (carried().isEmpty()) {
					g.itemTooltip(cell.stack, mx, my);
				}
			}
		} else if (ps != null) {
			hover(g, ps.x, ps.y);
			ItemStack s = slot(ps.index).getItem();
			statusL = s.isEmpty() ? slotName(ps.index) : s.getHoverName().getString();
			statusR = s.isEmpty() ? "" : Catalog.modName(s);
			if (carried().isEmpty() && !s.isEmpty()) {
				g.itemTooltip(s, mx, my);
			}
		} else if (overTrash(mx, my)) {
			hover(g, trashX, trashY);
			statusL = "Destroy item";
			statusR = "Shift-click: clear all";
			statusRColor = TEXT_DIM;
			if (carried().isEmpty()) {
				g.tooltip(List.of(Component.translatable("inventory.binSlot"),
						Component.literal("Shift-click to clear inventory").withStyle(ChatFormatting.GRAY)), mx, my);
			}
		} else {
			statusL = search.getValue().isBlank() ? "Shift-click: add to inventory"
					: cells.size() + " results";
			statusRColor = TEXT_DIM;
			if (in(mx, my, modelX0, modelY0, modelX1 - modelX0, modelY1 - modelY0)) {
				statusL = player.getName().getString();
				g.tooltip(List.of(player.getName()), mx, my);
			} else if (overToggle(mx, my)) {
				g.tooltip(List.of(Component.literal("Switch to the Java Edition creative menu")), mx, my);
			} else if (in(mx, my, closeX, closeY, 13, 13)) {
				g.tooltip(List.of(Component.translatable("gui.done")), mx, my);
			} else {
				int tab = tabAt(mx, my);
				if (tab >= 0) {
					Category c = Category.values()[tab];
					g.tooltip(List.of(Component.literal(c.title),
							Component.literal(catalog.items(c).size() + " items").withStyle(ChatFormatting.GRAY)), mx, my);
				}
			}
		}
		int statusW = boxW - 2 * BOX_PAD - 2;
		int rw = statusR.isEmpty() ? 0 : font.width(statusR) + 6;
		g.text(font.plainSubstrByWidth(statusL, statusW - rw), boxX + BOX_PAD + 1, statusY + 4, TEXT, false);
		if (rw > 0) {
			g.text(statusR, boxX + boxW - BOX_PAD - 1 - font.width(statusR), statusY + 4, statusRColor, false);
		}

		if (!carried().isEmpty()) {
			g.nextLayer();
			ItemStack shown = carried();
			if (isQuickCrafting && quickCraftSlots.size() > 1) {
				shown = shown.copyWithCount(quickCraftingRemainder); // what's left on the cursor while dragging
			}
			if (!shown.isEmpty()) {
				g.item(shown, mx - 8, my - 8);
				g.decorations(shown, mx - 8, my - 8);
			}
		}
	}

	private PSlot pslotFor(int index) {
		for (PSlot p : pslots) {
			if (p.index == index) {
				return p;
			}
		}
		return null;
	}

	private static String slotName(int index) {
		return switch (index) {
			case 5 -> "Helmet slot";
			case 6 -> "Chestplate slot";
			case 7 -> "Leggings slot";
			case 8 -> "Boots slot";
			case 45 -> "Offhand slot";
			default -> index >= 36 ? "Hotbar slot " + (index - 35) : "Inventory slot";
		};
	}

	private static void hover(Gfx g, int x, int y) {
		g.sprite(SLOT_HOVER_S, x, y, CELL, CELL);
	}

	private static void button(Gfx g, int x, int y, int w, int h, boolean hovered) {
		g.sprite(hovered ? BUTTON_HOVER_S : BUTTON_S, x, y, w, h);
	}
}
