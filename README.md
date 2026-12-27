# Bedrock Creative Inventory (Fabric, Minecraft 1.21.11, 26.2 and 26.3)

Replaces the Java Edition creative inventory with a Bedrock Edition style menu.
One jar works on all three versions. Download the newest one from the [`releases/`](releases) folder: `releases/bedrockcreative-1.2.0+mc1.21.11-26.2-26.3.jar`. Older versions are kept there too.

![screenshot](dist/screenshot-26.3.png)

**Requires:** Fabric Loader and Fabric API for your Minecraft version. The mod is client-side only and works on any server.

## Features
- Bedrock's four categories (Construction, Equipment, Items, Nature) plus a Search tab. Modded tabs go under Items.
- Collapsible item groups (wool, stairs, logs, potions, enchanted books, and so on). Click a group to expand it; it scrolls into view.
- **Tag-driven auto-grouping, including modded items.** Each item is grouped by the first rule that matches:
  1. it's one of several variants of the same item (potions, enchanted books, ...)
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
Needs JDK 25. Run `./build.sh`.
- `v1_21_11/`, `v26_2/` and `v26_3/` are thin per-version layers (rendering and screen API differences).
- `shared/resources/` holds the textures; run `python3 tools/gen_textures.py` to redraw them after editing the designs.
- `core/` holds the shared UI logic. It's compiled into each version's package, and the parts are merged into one jar in `releases/`.
- `./gradlew runClientGameTest` (dev) and `./gradlew prodGameTest` (merged jar, production launch) in either version folder run the automated in-game test. Use `xvfb-run` on a headless machine.

## Versioning
This project uses [pride versioning](https://pridever.org/): **PROUD.DEFAULT.SHAME**.

![Pride versioning: 2.7.123 = proud . default . shame](docs/pride-versioning.png)

- **Proud**: bump when we're proud of the release, like a big feature set or redesign
- **Default**: just normal, okay releases with new features or improvements
- **Shame**: bump when fixing things too embarrassing to admit

Versions keep the usual three-number form, so loaders and mod sites sort them correctly.
