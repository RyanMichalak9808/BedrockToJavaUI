package dev.bedrockcreative.test;

import net.fabricmc.api.ClientModInitializer;

/** Starts the built-in harness on versions without Fabric's client game test API. */
public final class HarnessEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		//? if <1.21.11 {
		new Harness().onInitializeClient();
		//? }
	}
}
