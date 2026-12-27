package dev.bedrockcreative;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Version-agnostic entrypoint. The jar carries one implementation per supported Minecraft
 * version; this picks the right one at runtime so the same file works on 1.20.1 through 26.4.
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
		String part = partFor(mc);
		if (part == null) {
			LOGGER.error("Unsupported Minecraft version {} - Bedrock Creative is disabled", mc);
			return;
		}
		String impl = "dev.bedrockcreative." + part + ".Init";
		try {
			Class.forName(impl).getMethod("init").invoke(null);
			LOGGER.info("Bedrock creative inventory enabled for Minecraft {}", mc);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException("Failed to start Bedrock Creative for Minecraft " + mc, e);
		}
	}

	/** The part of this jar built for the given Minecraft version, or null if there is none. */
	static String partFor(String mc) {
		return switch (mc) {
			case "1.20", "1.20.1" -> "v1_20_1";
			case "1.20.2", "1.20.3", "1.20.4" -> "v1_20_4";
			case "1.20.5", "1.20.6" -> "v1_20_6";
			case "1.21", "1.21.1" -> "v1_21_1";
			case "1.21.2", "1.21.3", "1.21.4" -> "v1_21_4";
			case "1.21.5" -> "v1_21_5";
			case "1.21.6", "1.21.7", "1.21.8" -> "v1_21_8";
			case "1.21.9", "1.21.10" -> "v1_21_10";
			case "1.21.11" -> "v1_21_11";
			default -> mc.startsWith("26.1") ? "v26_1_2"
					: mc.startsWith("26.2") ? "v26_2"
					: mc.startsWith("26.3") ? "v26_3"
					: mc.startsWith("26.4") ? "v26_4_1" : null;
		};
	}
}
