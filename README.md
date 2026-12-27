# Bedrock Creative Inventory (Fabric, Minecraft 1.20 to 26.4)

Replaces the Java Edition creative inventory with a Bedrock Edition style menu.
**One jar works on every Minecraft version from 1.20 to 26.4.1.** Download the newest one from the [`releases/`](releases) folder: `releases/bedrockcreative-1.3.0+mc1.20-26.4.jar`. Older versions are kept there too.

![screenshot](dist/screenshot-26.3.png)

**Requires:** Fabric Loader and Fabric API for your Minecraft version. The mod is client-side only and works on any server.

## Features
- Bedrock's four categories (Construction, Equipment, Items, Nature) plus a Search tab. Items from modded tabs go to the category they fit.
- Collapsible item groups (wool, stairs, logs, potions, enchanted books, and so on). Click a group to expand it; it scrolls into view.
- **Tag-driven auto-grouping, including modded items.** Each item is grouped by the first rule that matches:
  1. it's one of several variants of the same item (potions, enchanted books, ...). Mods that pack everything into one item, like TaCZ's gun attachments, are grouped by the mod's own creative tabs (Scopes, Muzzles, Grips, ...)
  2. its name follows a common pattern (`*_stairs`, `*_wool`, `*_ingot`, ...)
  3. it has a well-known tag (`#minecraft:planks`, `#c:gems`, `#c:ingots`, `#c:ores`, ...)
  4. it shares any other descriptive tag with other items in the same category

  A mod's ruby tagged `#c:gems` therefore lands in the same **Gems** group as diamond and emerald. Items from modded creative tabs are also sorted into the matching Bedrock category, instead of all going under Items.
- Search box: type to filter, use `@mod` to filter by mod and `#tag` to filter by tag. Press `/` or Ctrl+F to focus it.
- **Original hand-drawn textures** in a soft, low-glare Bedrock style: panels, title bar, tabs, buttons, slots, search field, scrollbar, group badges, and search, trash and close icons. They're drawn pixel by pixel by `tools/gen_textures.py` (no Mojang files used or traced) and stored as regular GUI sprites under `assets/bedrockcreative/textures/gui/sprites`, so resource packs can restyle them.
- **No Flight Drift** switch (press **N**, rebindable in Controls): while flying, letting go of the movement keys stops you instantly instead of gliding. Saved as `noFlightDrift` in the config.
- Bedrock-style details: a title bar with a close button, tabs that connect to the content area, a category header with group and item counts, a status bar naming the hovered item and its mod, armor/shield slot icons, a highlight on the selected hotbar slot, and the player's name under the preview.
- Armor, offhand, player preview, 27-slot inventory, hotbar and a trash slot in one view.
- **Clicks work exactly like Java's creative menu:**
  - **Item list:** left-click takes one item and clicking again adds one; right-click removes one; shift-click or middle-click gives a full stack; Q drops one (Ctrl+Q drops a stack).
  - **Your inventory:** it runs Minecraft's own inventory click logic, so drag to spread items (left-drag splits evenly, right-drag places one each), double-click to collect a stack, and shift-click to move items or equip armor and shields.
  - **Keys:** number keys swap with the hotbar, F swaps with the offhand, and middle-click copies a stack. Shift-click the trash slot to clear your inventory.
- The **Java** button switches to the vanilla creative menu, and the **B** button there switches back. The choice is saved in `config/bedrockcreative.properties`.

## Building
Needs JDK 25. Run `./build.sh`; the jar ends up in `releases/`.
- `src/mod/` is the mod, written once for every version. Lines between `//? if >=1.21.9 {` and `//? }` are only kept for matching Minecraft versions (see `version.gradle`). Each version is compiled into its own package, and `build.sh` merges them into one jar.
- `src/shared/` is code and textures that are the same everywhere, including the entry point that picks the right part at startup. Run `python3 tools/gen_textures.py` to redraw the textures.
- `versions/<minecraft version>/gradle.properties` is all a version needs. To support a new one, copy a folder, change the numbers, and add it to `partFor` in `BedrockCreativeClient`.
- `./test.sh` plays through an automated in-game test of the release jar on every version. `./test.sh 1.21.1 26.4.1` runs just those, and `./test.sh 1.21.1@1.21` runs the 1.21.1 part on Minecraft 1.21. Needs `xvfb-run`.

## Versioning
This project uses [pride versioning](https://pridever.org/): **PROUD.DEFAULT.SHAME**.

![Pride versioning: 2.7.123 = proud . default . shame](docs/pride-versioning.png)

- **Proud**: bump when we're proud of the release, like a big feature set or redesign
- **Default**: just normal, okay releases with new features or improvements
- **Shame**: bump when fixing things too embarrassing to admit

Versions keep the usual three-number form, so loaders and mod sites sort them correctly.
