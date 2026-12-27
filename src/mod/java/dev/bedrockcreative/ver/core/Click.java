package dev.bedrockcreative.ver.core;

/**
 * Mirror of vanilla's container click types, which are called {@code ClickType} on 1.21.11 and
 * {@code ContainerInput} on 26.3. The platform layer converts by name.
 */
public enum Click {
	PICKUP, QUICK_MOVE, SWAP, CLONE, THROW, QUICK_CRAFT, PICKUP_ALL
}
