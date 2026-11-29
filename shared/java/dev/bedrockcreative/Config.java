package dev.bedrockcreative;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Tiny persistent config: whether the Bedrock-style creative menu replaces the Java one. */
public final class Config {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bedrockcreative.properties");
	private static boolean bedrockMode = true;

	private Config() {
	}

	public static boolean bedrockMode() {
		return bedrockMode;
	}

	public static void setBedrockMode(boolean value) {
		bedrockMode = value;
		save();
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(FILE)) {
			p.load(r);
			bedrockMode = !"false".equalsIgnoreCase(p.getProperty("bedrockMode", "true").trim());
		} catch (IOException e) {
			BedrockCreativeClient.LOGGER.warn("Could not read {}", FILE, e);
		}
	}

	private static void save() {
		Properties p = new Properties();
		p.setProperty("bedrockMode", Boolean.toString(bedrockMode));
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				p.store(w, "Bedrock Creative Inventory - set bedrockMode=false to use the Java creative menu");
			}
		} catch (IOException e) {
			BedrockCreativeClient.LOGGER.warn("Could not write {}", FILE, e);
		}
	}
}
