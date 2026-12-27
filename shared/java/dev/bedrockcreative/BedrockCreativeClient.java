package dev.bedrockcreative;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Version-agnostic entrypoint. The jar carries one implementation per supported Minecraft
 * version; this picks the right one at runtime so the same file works on 1.21.11, 26.2 and 26.3.
 */
public final class BedrockCreativeClient implements ClientModInitializer {
	public static final String MOD_ID = "bedrockcreative";
	public static final Logger LOGGER = LoggerFactory.getLogger("Bedrock Creative");

	@Override
	public void onInitializeClient() {
		Config.load();
		String mc = FabricLoader.getInstance().getModContainer("minecraft")
				.map(c -> c.getMetadata().getVersion().getFriendlyString())
				.orElse("");
		String impl;
		if (mc.startsWith("1.21")) {
			impl = "dev.bedrockcreative.v1_21_11.Init";
		} else if (mc.startsWith("26.2")) {
			impl = "dev.bedrockcreative.v26_2.Init";
		} else if (mc.startsWith("26.")) {
			impl = "dev.bedrockcreative.v26_3.Init";
		} else {
			LOGGER.error("Unsupported Minecraft version {} - Bedrock Creative is disabled", mc);
			return;
		}
		try {
			Class.forName(impl).getMethod("init").invoke(null);
			LOGGER.info("Bedrock creative inventory enabled for Minecraft {}", mc);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to start Bedrock Creative for Minecraft " + mc, e);
		}
	}
}
