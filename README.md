# Bedrock Creative Inventory (Fabric, Minecraft 1.21.11 + 26.3)

Replaces the Java Edition creative inventory with a Bedrock Edition style menu.
One jar, `dist/bedrockcreative-1.0.0+mc1.21.11-26.3.jar`, works on both versions.

**Requires:** Fabric Loader and Fabric API for your Minecraft version. The mod is client-side only and works on any server.

## Features
- Bedrock's four categories (Construction, Equipment, Items, Nature) plus a Search tab. Modded tabs go under Items.
- Collapsible item groups (wool, stairs, logs, potions, enchanted books, and so on). Click a group to expand or collapse it.
- Search box: type to filter, or `@namespace` to filter by mod. Press `/` or Ctrl+F to focus it.
- Armor, offhand, player preview, 27-slot inventory, hotbar and a trash slot in one view.
- Left-click: full stack · right-click: one item · middle-click: full stack · shift-click: send straight to inventory
- Number keys put the hovered item in that hotbar slot. Q drops from inventory slots. Shift-click the trash slot to clear your inventory.
- The **Java** button switches to the vanilla creative menu, and the **B** button there switches back. The choice is saved in `config/bedrockcreative.properties`.

## Building
Needs JDK 25. Run `./build.sh`.
- `v1_21_11/` and `v26_3/` are thin per-version layers (rendering and screen API differences).
- `core/` holds the shared UI logic. It's compiled into each version's package, and the two halves are merged into one jar.
- `./gradlew runClientGameTest` (dev) and `./gradlew prodGameTest` (merged jar, production launch) in either version folder run the automated in-game test. Use `xvfb-run` on a headless machine.
