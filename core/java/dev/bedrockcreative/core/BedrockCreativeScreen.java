package dev.bedrockcreative.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;

import dev.bedrockcreative.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Bedrock Edition style creative inventory: category tabs and collapsible item groups on the
 * left, the player's equipment, inventory and hotbar on the right. All inventory edits use the
 * same creative slot packets as the vanilla creative screen, so it works on any server.
 */
public abstract class BedrockCreativeScreen extends Screen {
	// Bedrock-flavoured palette
	private static final int OUTLINE = 0xFF000000;
	private static final int PANEL = 0xFFC6C6C6;
	private static final int PANEL_HI = 0xFFFFFFFF;
	private static final int PANEL_SH = 0xFF555555;
	private static final int SLOT = 0xFF8B8B8B;
	private static final int SLOT_DARK = 0xFF373737;
	private static final int SLOT_GROUP = 0xFF9AA4B4;
	private static final int SLOT_CHILD = 0xFF707D90;
	private static final int BTN = 0xFFD0D1D4;
	private static final int BTN_EDGE = 0xFF58585A;
	private static final int BTN_SELECTED = 0xFFFFFFFF;
	private static final int BTN_HOVER = 0xFFE4E5E8;
	private static final int TEXT = 0xFF3F3F3F;
	private static final int HOVER = 0x80FFFFFF;

	private static final int PAD = 7;
	private static final int CELL = 18;
	private static final int COLS = 9;
	private static final int SCROLL_W = 8;
	private static final int LEFT_W = COLS * CELL + 4 + SCROLL_W;
	private static final int RIGHT_W = COLS * CELL;
	private static final int GAP = 10;
	private static final int TAB_W = 31;
	private static final int TAB_H = 24;

	// Remembered for the whole session, like Bedrock.
	private static Category lastCategory = Category.CONSTRUCTION;
	private static final Map<Category, Set<String>> EXPANDED = new EnumMap<>(Category.class);
	private static final Map<Category, Integer> SCROLL = new EnumMap<>(Category.class);

	protected final LocalPlayer player;
	private final Catalog catalog = new Catalog();
	private Category category = lastCategory;
	private ItemStack carried = ItemStack.EMPTY;
	private List<Cell> cells = List.of();
	private int scrollRow;
	private boolean draggingScroll;
	private EditBox search;
	private double mouseX = -1, mouseY = -1;

	// layout
	private int px, py, pw, ph;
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
		Catalog.refreshTabs(player, minecraft.options.operatorItemsTab().get());
		catalog.rebuild();
		layout();

		String old = search == null ? "" : search.getValue();
		search = new EditBox(font, gridX + 1, py + PAD + TAB_H + 5, LEFT_W - 2, 14, Component.literal("Search"));
		search.setMaxLength(64);
		search.setValue(old);
		search.setHint(Component.literal("Search " + category.title + "...").withStyle(ChatFormatting.GRAY));
		search.setResponder(s -> refreshCells(true));
		addRenderableWidget(search);
		refreshCells(false);
		scrollRow = Mth.clamp(SCROLL.getOrDefault(category, 0), 0, maxScroll());
	}

	private void layout() {
		pw = PAD + LEFT_W + GAP + RIGHT_W + PAD;
		ph = Mth.clamp(height - 16, 186, 222);
		px = (width - pw) / 2;
		py = (height - ph) / 2;

		gridX = px + PAD;
		gridY = py + PAD + TAB_H + 4 + 16 + 3;
		gridRows = Math.max(1, (py + ph - PAD - gridY) / CELL);
		sbX = gridX + COLS * CELL + 4;
		sbY = gridY;
		sbH = gridRows * CELL;

		rx = px + PAD + LEFT_W + GAP;
		int ey = py + PAD + 14;
		toggleW = font.width("Java") + 10;
		toggleH = 13;
		toggleX = rx + RIGHT_W - toggleW;
		toggleY = py + PAD - 2;

		pslots.clear();
		for (int i = 0; i < 4; i++) {
			pslots.add(new PSlot(5 + i, rx, ey + i * CELL)); // helmet, chestplate, leggings, boots
		}
		modelX0 = rx + CELL + 3;
		modelY0 = ey;
		modelX1 = modelX0 + 66;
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
		scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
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
		scrollRow = Mth.clamp(SCROLL.getOrDefault(c, 0), 0, maxScroll());
		if (c == Category.SEARCH) {
			setFocused(search);
			search.setFocused(true);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!player.hasInfiniteMaterials()) {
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

	@Override
	public void onClose() {
		player.closeContainer();
		super.onClose();
	}

	@Override
	public void removed() {
		SCROLL.put(category, scrollRow);
		if (!carried.isEmpty()) {
			ItemStack rest = insertIntoInventory(carried);
			if (!rest.isEmpty() && player.canDropItems()) {
				drop(rest);
			}
			carried = ItemStack.EMPTY;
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
		minecraft.gameMode.handleCreativeModeItemAdd(s, index);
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
	private static final int[] MAIN_ONLY = range(9, 36);
	private static final int[] HOTBAR_ONLY = range(36, 45);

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
			if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, rest)) {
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
			if (in(mx, my, tabX(i), py + PAD, TAB_W, TAB_H)) {
				return i;
			}
		}
		return -1;
	}

	private int tabX(int i) {
		return px + PAD + i * (TAB_W + 2);
	}

	private boolean overTrash(double mx, double my) {
		return in(mx, my, trashX, trashY, CELL, CELL);
	}

	private boolean overToggle(double mx, double my) {
		return in(mx, my, toggleX, toggleY, toggleW, toggleH);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		boolean shift = event.hasShiftDown();

		if (search.isMouseOver(mx, my)) {
			return super.mouseClicked(event, doubleClick);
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
		if (in(mx, my, gridX, gridY, COLS * CELL, gridRows * CELL)) {
			int idx = cellIndexAt(mx, my);
			if (idx >= 0) {
				clickCell(cells.get(idx), button, shift);
			} else {
				carried = ItemStack.EMPTY;
			}
			return true;
		}
		PSlot ps = pslotAt(mx, my);
		if (ps != null) {
			clickSlot(ps.index, button, shift);
			return true;
		}
		if (overTrash(mx, my)) {
			if (!carried.isEmpty()) {
				carried = ItemStack.EMPTY;
			} else if (shift) {
				for (int i = 1; i <= 45; i++) {
					if (!slot(i).getItem().isEmpty()) {
						setSlot(i, ItemStack.EMPTY);
					}
				}
			}
			return true;
		}
		if (!in(mx, my, px, py, pw, ph)) {
			if (!carried.isEmpty() && player.canDropItems()) {
				if (button == 1) {
					drop(carried.split(1));
				} else {
					drop(carried);
					carried = ItemStack.EMPTY;
				}
			}
			return true;
		}
		return true;
	}

	private void clickCell(Cell cell, int button, boolean shift) {
		if (cell.isHeader()) {
			Set<String> open = expanded(category);
			if (!open.remove(cell.group.key)) {
				open.add(cell.group.key);
			}
			refreshCells(false);
			return;
		}
		ItemStack s = cell.stack;
		ItemStack full = s.copyWithCount(s.getMaxStackSize());
		if (button == 2) {
			carried = full;
		} else if (shift) {
			insertIntoInventory(full);
		} else if (carried.isEmpty()) {
			carried = button == 1 ? s.copyWithCount(1) : full;
		} else if (ItemStack.isSameItemSameComponents(carried, s)) {
			if (button == 0) {
				carried.setCount(Math.min(carried.getCount() + 1, carried.getMaxStackSize()));
			} else {
				carried.shrink(1);
			}
		} else {
			carried = ItemStack.EMPTY;
		}
	}

	private void clickSlot(int index, int button, boolean shift) {
		Slot sl = slot(index);
		ItemStack cur = sl.getItem().copy();

		if (shift && carried.isEmpty()) {
			if (cur.isEmpty()) {
				return;
			}
			int[] targets = index >= 36 && index <= 44 ? MAIN_ONLY : index >= 9 && index <= 35 ? HOTBAR_ONLY : HOTBAR_THEN_MAIN;
			setSlot(index, ItemStack.EMPTY);
			ItemStack rest = insertInto(cur, targets);
			if (!rest.isEmpty()) {
				setSlot(index, rest);
			}
			return;
		}
		if (button == 2) {
			if (carried.isEmpty() && !cur.isEmpty()) {
				carried = cur.copyWithCount(cur.getMaxStackSize());
			}
			return;
		}
		if (carried.isEmpty()) {
			if (cur.isEmpty()) {
				return;
			}
			if (button == 1) {
				carried = cur.split((cur.getCount() + 1) / 2);
				setSlot(index, cur);
			} else {
				carried = cur;
				setSlot(index, ItemStack.EMPTY);
			}
			return;
		}
		if (cur.isEmpty()) {
			if (sl.mayPlace(carried)) {
				int n = button == 1 ? 1 : Math.min(carried.getCount(), sl.getMaxStackSize(carried));
				setSlot(index, carried.split(n));
			}
		} else if (ItemStack.isSameItemSameComponents(cur, carried)) {
			int room = sl.getMaxStackSize(cur) - cur.getCount();
			int n = Math.min(room, button == 1 ? 1 : carried.getCount());
			if (n > 0) {
				cur.grow(n);
				carried.shrink(n);
				setSlot(index, cur);
			}
		} else if (sl.mayPlace(carried) && carried.getCount() <= sl.getMaxStackSize(carried)) {
			setSlot(index, carried);
			carried = cur;
		}
		if (carried.isEmpty()) {
			carried = ItemStack.EMPTY;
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
		scrollRow = Mth.clamp((int) Math.round(t * max), 0, max);
	}

	private int thumbHeight() {
		int total = Math.max(1, totalRows());
		return Mth.clamp(sbH * gridRows / total, 12, sbH);
	}

	@Override
	public void mouseMoved(double mx, double my) {
		mouseX = mx;
		mouseY = my;
		super.mouseMoved(mx, my);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingScroll = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingScroll) {
			dragScroll(event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (in(mx, my, px, py, PAD + LEFT_W + GAP / 2, ph) && sy != 0) {
			scrollRow = Mth.clamp(scrollRow - (int) Math.signum(sy), 0, maxScroll());
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (search.isFocused()) {
			if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
				search.setFocused(false);
				setFocused(null);
				return true;
			}
			search.keyPressed(event);
			return true;
		}
		double mx = mouseX;
		double my = mouseY;
		for (int i = 0; i < 9; i++) {
			if (minecraft.options.keyHotbarSlots[i].matches(event)) {
				int idx = cellIndexAt(mx, my);
				PSlot ps = pslotAt(mx, my);
				if (idx >= 0 && !cells.get(idx).isHeader()) {
					ItemStack s = cells.get(idx).stack;
					setSlot(36 + i, s.copyWithCount(s.getMaxStackSize()));
					return true;
				}
				if (ps != null && ps.index != 36 + i) {
					ItemStack a = slot(ps.index).getItem().copy();
					ItemStack b = slot(36 + i).getItem().copy();
					if ((b.isEmpty() || slot(ps.index).mayPlace(b))) {
						setSlot(ps.index, b);
						setSlot(36 + i, a);
					}
					return true;
				}
			}
		}
		if (minecraft.options.keyDrop.matches(event)) {
			PSlot ps = pslotAt(mx, my);
			if (ps != null && carried.isEmpty() && player.canDropItems()) {
				ItemStack cur = slot(ps.index).getItem().copy();
				if (!cur.isEmpty()) {
					drop(cur.split(event.hasControlDown() ? cur.getCount() : 1));
					setSlot(ps.index, cur);
				}
				return true;
			}
		}
		if (minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}
		if (event.key() == InputConstants.KEY_SLASH || (event.key() == InputConstants.KEY_F && event.hasControlDown())) {
			setFocused(search);
			search.setFocused(true);
			return true;
		}
		return super.keyPressed(event);
	}

	// ------------------------------------------------------------------ automated-test hooks (screen coordinates of UI parts)

	public int[] tabCenter(int tab) {
		return new int[] {tabX(tab) + TAB_W / 2, py + PAD + TAB_H / 2};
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

	public int[] toggleCenter() {
		return new int[] {toggleX + toggleW / 2, toggleY + toggleH / 2};
	}

	public int cellCount() {
		return cells.size();
	}

	public boolean isGroupHeader(int n) {
		return cells.get(n).isHeader();
	}

	public ItemStack cellStack(int n) {
		return cells.get(n).stack;
	}

	public ItemStack carriedStack() {
		return carried;
	}

	public void selectCategoryForTest(Category c) {
		selectCategory(c);
	}

	public void setSearchForTest(String text) {
		search.setValue(text);
	}

	// ------------------------------------------------------------------ drawing

	/** Called by the version-specific subclass before vanilla widgets (the search box) are drawn. */
	protected void drawBackLayer(Gfx g, int mx, int my) {
		bedrockPanel(g, px, py, pw, ph);
		// divider between catalog and inventory
		int dx = px + PAD + LEFT_W + GAP / 2;
		g.fill(dx - 1, py + PAD, dx, py + ph - PAD, PANEL_SH);
		g.fill(dx, py + PAD, dx + 1, py + ph - PAD, PANEL_HI);

		// category tabs
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int x = tabX(i);
			boolean sel = cats[i] == category;
			bedrockButton(g, x, py + PAD, TAB_W, TAB_H, sel, in(mx, my, x, py + PAD, TAB_W, TAB_H));
		}

		// catalog grid
		g.fill(gridX - 1, gridY - 1, gridX + COLS * CELL + 1, gridY + gridRows * CELL + 1, SLOT_DARK);
		for (int r = 0; r < gridRows; r++) {
			for (int c = 0; c < COLS; c++) {
				int idx = (r + scrollRow) * COLS + c;
				int x = gridX + c * CELL;
				int y = gridY + r * CELL;
				int bg = SLOT;
				if (idx < cells.size()) {
					Cell cell = cells.get(idx);
					bg = cell.child ? SLOT_CHILD : cell.isHeader() ? SLOT_GROUP : SLOT;
				}
				slotBox(g, x, y, bg);
			}
		}

		// scrollbar
		g.fill(sbX, sbY, sbX + SCROLL_W, sbY + sbH, SLOT_DARK);
		int max = maxScroll();
		int th = thumbHeight();
		int ty = max == 0 ? sbY : sbY + (int) ((sbH - th) * (scrollRow / (float) max));
		bedrockButton(g, sbX, ty, SCROLL_W, th, false, draggingScroll);

		// right side: header
		g.text(Component.translatable("container.inventory").getString(), rx, py + PAD, TEXT, false);
		bedrockButton(g, toggleX, toggleY, toggleW, toggleH, false, overToggle(mx, my));

		// player preview
		g.fill(modelX0, modelY0, modelX1, modelY1, SLOT_DARK);
		g.fill(modelX0 + 1, modelY0 + 1, modelX1, modelY1, PANEL_HI);
		g.fill(modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 1, 0xFF1C1C1C);

		for (PSlot p : pslots) {
			slotBox(g, p.x, p.y, SLOT);
		}
		slotBox(g, trashX, trashY, 0xFF9B4A4A);
	}

	/** Called by the version-specific subclass after vanilla widgets are drawn. */
	protected void drawFrontLayer(Gfx g, int mx, int my) {
		mouseX = mx;
		mouseY = my;
		// tab icons + toggle label
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			int yOff = cats[i] == category ? 1 : 0;
			g.item(cats[i].icon(), tabX(i) + (TAB_W - 16) / 2, py + PAD + (TAB_H - 18) / 2 + yOff);
		}
		g.text("Java", toggleX + 5, toggleY + 3, TEXT, false);

		g.entity(modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 1, 30, mx, my, player);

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

		// player items
		for (PSlot p : pslots) {
			ItemStack s = slot(p.index).getItem();
			if (!s.isEmpty()) {
				g.item(s, p.x + 1, p.y + 1);
				g.decorations(s, p.x + 1, p.y + 1);
			}
		}

		g.nextLayer();
		// group markers (+ / -) drawn over the item icons
		for (int r = 0; r < gridRows; r++) {
			for (int c = 0; c < COLS; c++) {
				int idx = (r + scrollRow) * COLS + c;
				if (idx >= cells.size()) {
					break;
				}
				Cell cell = cells.get(idx);
				if (cell.isHeader()) {
					boolean open = expanded(category).contains(cell.group.key);
					groupMarker(g, gridX + c * CELL + 11, gridY + r * CELL + 11, open);
				}
			}
		}
		drawTrashIcon(g, trashX, trashY);

		// hover highlight + tooltips
		int idx = cellIndexAt(mx, my);
		PSlot ps = pslotAt(mx, my);
		if (idx >= 0) {
			int rel = idx - scrollRow * COLS;
			int x = gridX + (rel % COLS) * CELL;
			int y = gridY + (rel / COLS) * CELL;
			g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, HOVER);
			if (carried.isEmpty()) {
				Cell cell = cells.get(idx);
				if (cell.isHeader()) {
					boolean open = expanded(category).contains(cell.group.key);
					g.tooltip(List.of(
							Component.literal(cell.group.name + " (" + cell.group.items.size() + ")"),
							Component.literal(open ? "Click to collapse" : "Click to expand").withStyle(ChatFormatting.GRAY)), mx, my);
				} else {
					g.itemTooltip(cell.stack, mx, my);
				}
			}
		} else if (ps != null) {
			g.fill(ps.x + 1, ps.y + 1, ps.x + CELL - 1, ps.y + CELL - 1, HOVER);
			ItemStack s = slot(ps.index).getItem();
			if (carried.isEmpty() && !s.isEmpty()) {
				g.itemTooltip(s, mx, my);
			}
		} else if (overTrash(mx, my)) {
			g.fill(trashX + 1, trashY + 1, trashX + CELL - 1, trashY + CELL - 1, HOVER);
			if (carried.isEmpty()) {
				g.tooltip(List.of(Component.translatable("inventory.binSlot"),
						Component.literal("Shift-click to clear inventory").withStyle(ChatFormatting.GRAY)), mx, my);
			}
		} else if (overToggle(mx, my)) {
			g.tooltip(List.of(Component.literal("Switch to the Java Edition creative menu")), mx, my);
		} else {
			int tab = tabAt(mx, my);
			if (tab >= 0) {
				g.tooltip(List.of(Component.literal(Category.values()[tab].title)), mx, my);
			}
		}

		if (!carried.isEmpty()) {
			g.nextLayer();
			g.item(carried, mx - 8, my - 8);
			g.decorations(carried, mx - 8, my - 8);
		}
	}

	private static void bedrockPanel(Gfx g, int x, int y, int w, int h) {
		g.fill(x + 1, y, x + w - 1, y + h, OUTLINE);
		g.fill(x, y + 1, x + w, y + h - 1, OUTLINE);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
		g.fill(x + 1, y + 1, x + w - 3, y + 3, PANEL_HI);
		g.fill(x + 1, y + 1, x + 3, y + h - 3, PANEL_HI);
		g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, PANEL_SH);
		g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, PANEL_SH);
	}

	/** Bedrock's chunky button: black outline, light face, thick dark lower edge; pressed when selected. */
	private static void bedrockButton(Gfx g, int x, int y, int w, int h, boolean selected, boolean hovered) {
		g.fill(x, y, x + w, y + h, OUTLINE);
		if (selected) {
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BTN_SELECTED);
			g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFFB8B9BC);
		} else {
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BTN_EDGE);
			g.fill(x + 1, y + 1, x + w - 1, y + h - 3, hovered ? BTN_HOVER : BTN);
			g.fill(x + 1, y + 1, x + w - 1, y + 2, PANEL_HI);
		}
	}

	private static void slotBox(Gfx g, int x, int y, int bg) {
		g.fill(x, y, x + CELL, y + CELL, SLOT_DARK);
		g.fill(x + 1, y + 1, x + CELL, y + CELL, PANEL_HI);
		g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, bg);
	}

	private static void groupMarker(Gfx g, int x, int y, boolean open) {
		g.fill(x, y, x + 7, y + 7, OUTLINE);
		g.fill(x + 1, y + 1, x + 6, y + 6, open ? 0xFF4E9A3A : 0xFFE0E0E0);
		int c = open ? 0xFFFFFFFF : 0xFF202020;
		g.fill(x + 2, y + 3, x + 5, y + 4, c);
		if (!open) {
			g.fill(x + 3, y + 2, x + 4, y + 5, c);
		}
	}

	private static void drawTrashIcon(Gfx g, int x, int y) {
		int c = 0xFFEAEAEA;
		g.fill(x + 5, y + 4, x + 13, y + 5, c); // lid
		g.fill(x + 7, y + 3, x + 11, y + 4, c); // handle
		g.fill(x + 6, y + 6, x + 12, y + 14, c); // can
		g.fill(x + 7, y + 7, x + 8, y + 13, 0xFF9B4A4A);
		g.fill(x + 10, y + 7, x + 11, y + 13, 0xFF9B4A4A);
	}
}
