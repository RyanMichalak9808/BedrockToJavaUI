# Changelog

Versions follow pride versioning (PROUD.DEFAULT.SHAME). Versions up to 1.1.1 work on Minecraft **1.21.11** and **26.3**; 1.2.0 also works on **26.2**; from 1.3.0 one jar works on every version from **1.20** to **26.4.1**. They need Fabric Loader and Fabric API.

## 1.3.0
### Added
- **Support for every Minecraft version from 1.20 to 26.4.1**, all from the same jar: 1.20 to 1.20.6, 1.21 to 1.21.11, 26.1 to 26.1.2, 26.2, 26.3, 26.4 and 26.4.1. Each one was tested in the real game.

### Fixed
- Strange group names with mods like TaCZ, which store many things in a single item. Their groups now follow the mod's own creative tabs and use the tabs' names (Scopes, Muzzles, Pistols, ...), and raw code names such as `item.tacz.attachment` are no longer used for groups.

## 1.2.0
### Added
- **Minecraft 26.2 support.** The one jar now works on 1.21.11, 26.2 and 26.3, and picks the right code for your version at startup. Everything works the same on 26.2: tested with the same 31 in-game checks.
- Release jars now live in the `releases/` folder, newest and older versions alike.

## 1.1.1
### Fixed
- Clicks now behave exactly like Java's creative menu:
  - **26.3 mouse buttons:** left-click acted as a right-click, and right-click did nothing, because 26.3 numbers its mouse buttons differently. Each version's own numbering is now used.
  - **Item list:** the clicks follow Java's creative rules. Left-click gives one item (click again for more), right-click removes one, shift-click or middle-click gives a full stack, and clicking a different item while holding one deletes it.
  - **Your inventory:** clicks now run Minecraft's own inventory code, which adds drag-to-split (left-drag evenly, right-drag one per slot), double-click to collect a stack, and F to swap with the offhand. Number keys, Q and middle-click also now work as in Java.
- Shift-clicking armor or a shield in your inventory still equips it, now using Java's own rules. Shift-clicking it in the item list gives a full stack on your cursor, as in Java.

## 1.1.0
### Added
- **No Flight Drift** switch. While flying in creative or spectator, letting go of the movement keys stops you on the spot instead of gliding to a halt. Releasing jump or sneak stops vertical movement the same way.
- Toggle it with **N**, rebindable under Options → Controls → Key Binds → Bedrock Creative. A message above the hotbar shows whether drift is on or off.
- Off by default, and saved as `noFlightDrift` in `config/bedrockcreative.properties`. Works on any server.

## 1.0.3
### Changed
- The Bedrock menu is now a fixed, compact size, about as tall as Java's creative menu, instead of growing to fill the window. Switching between the Java and Bedrock menus no longer makes it jump in size.
- The world behind the menu is dimmed like Java's inventory screens, instead of blurred.
- The item list shows 5 rows, the same as Java's creative menu.
- Your player name is now shown in a tooltip on the player preview. The "Backpack" label was removed to fit the smaller size.
- Shorter status-bar tip, so it no longer gets cut off.

## 1.0.2
### Added
- Shift-clicking armor puts it straight into the matching armor slot, and shift-clicking a shield puts it in your offhand, if that slot is empty. This works from the item list and from your inventory, like Java's survival inventory. If the slot is taken, the item goes to your inventory as before.

### Fixed
- The game crashed if you were disconnected (kicked, server stopped) while holding an item in the creative menu.

## 1.0.1
### Added
- Original hand-drawn Bedrock-style textures in a soft, low-glare palette:
  - panels and title bar
  - tabs and buttons
  - slots, including group, opened-group, hover, selected hotbar and trash slots
  - search field and scrollbar
  - +/− group badges
  - search, trash and close icons
- Textures are regular GUI sprites, so resource packs can restyle them.
- Right-clicking the search field clears it.

### Changed
- Smaller, quieter +/− badges on item groups.
- Softer search field instead of a black box.

## 1.0.0
First release.
- Replaces the Java creative inventory with a Bedrock Edition style menu.
- Bedrock's categories (Construction, Equipment, Items, Nature) plus a Search tab.
- Collapsible item groups (wool, stairs, logs, potions, enchanted books, and more). Opening a group scrolls it into view.
- Tag-driven auto-grouping that includes modded items. Groups come from item variants, naming patterns (`*_stairs`), well-known tags (`#minecraft:planks`, `#c:gems`, `#c:ingots`, ...) and other shared tags.
- Items from modded creative tabs are sorted into the matching Bedrock category.
- Search by name, `@mod` or `#tag`.
- Armor, offhand, player preview, inventory, hotbar and trash slot next to the item list.
- Status bar showing the hovered item's name and the mod it comes from.
- **Java** button to switch to the vanilla creative menu, and **B** button there to switch back. The choice is saved in `config/bedrockcreative.properties`.
- Client-side only; works on any server.
