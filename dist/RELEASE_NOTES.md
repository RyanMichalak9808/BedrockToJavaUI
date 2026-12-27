Bedrock Edition style creative inventory for Fabric. **One jar works on every Minecraft version from 1.20 to 26.4.1.** It picks the right implementation at startup.

### New in 1.3.0
- Works on every Minecraft version from 1.20 to 26.4.1, from the same jar
- Fixed strange group names with mods like TaCZ: groups now follow the mod's own creative tabs (Scopes, Muzzles, Pistols, ...)

### New in 1.2.0
- Minecraft 26.2 support. The same jar works on 1.21.11, 26.2 and 26.3.

### New in 1.1.1
- Fixed clicks so they behave exactly like Java's creative menu. On 26.3, left-click acted as a right-click.
- Item list: left-click gives one item (click again for more), right-click removes one, shift-click or middle-click gives a full stack
- Your inventory now supports Java's drag-to-split (left-drag evenly, right-drag one per slot), double-click to collect, and F to swap with the offhand

### New in 1.1.0
- New **No Flight Drift** switch: while flying, letting go of the movement keys stops you on the spot instead of gliding to a halt (same for up and down). Press **N** to toggle it; you can rebind it under Options → Controls → Key Binds → Bedrock Creative. It's off by default and remembered between sessions.

### New in 1.0.3
- The Bedrock menu is now a fixed, compact size about as tall as Java's creative menu, so switching between them no longer makes it jump to fill the screen
- It dims the world behind it like Java's menu, instead of blurring it
- Your player name moved to a tooltip on the player preview

### New in 1.0.2
- Shift-clicking armor equips it, and shift-clicking a shield puts it in your offhand, if that slot is empty. This works from the item list and from your inventory, like Java's survival inventory.
- Fixed a crash when you got disconnected while holding an item in the creative menu

### New in 1.0.1
- Original hand-drawn Bedrock-style textures, in a soft, low-glare palette: panels, title bar, tabs, buttons, slots, search field, scrollbar, group badges, and search, trash and close icons
- Smaller, quieter +/- group badges
- New search field look; right-click it to clear it

### Install
1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version (**1.20** to **26.4.1**).
2. Put **Fabric API** for that version in your `mods` folder.
3. Put `bedrockcreative-1.3.0+mc1.20-26.4.jar` in the same `mods` folder.

The mod only needs to be on your game, not the server, and works on any server. Java needs are the game's own: 17+ for 1.20 to 1.20.4, 21+ for 1.20.5 to 1.21.11, and 25+ for 26.x.

### Features
- Bedrock's categories (Construction, Equipment, Items, Nature) plus a Search tab.
- Collapsible item groups that also cover **modded items**. Groups come from item variants, naming patterns (`*_stairs`) and tags (`#minecraft:planks`, `#c:gems`, `#c:ingots`, ...).
- Items from modded creative tabs are sorted into the matching Bedrock category.
- Search by name, `@mod` or `#tag`.
- Equipment, player preview, inventory, hotbar and trash slot side by side, with a status bar naming the hovered item and its mod.
- **Java** button to switch to the vanilla creative menu, and **B** button there to switch back. The choice is saved in `config/bedrockcreative.properties`.

### Tested
An automated in-game test ran against this exact jar in normal launches of all 26 Minecraft versions from 1.20 to 26.4.1 (33/33 checks passed on each). It covers opening the menu, groups, Java-style clicks and drags (verified on the server), equipping armor, grouping of modded items, search, the flight-drift switch and the Java/Bedrock switch.
