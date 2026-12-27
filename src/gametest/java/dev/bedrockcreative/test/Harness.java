//? if <1.21.11 {
package dev.bedrockcreative.test;

import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Runs the same test as Fabric's client game test API on versions that do not have it. The test
 * runs on its own thread; mouse and keyboard events go through the game window's real callbacks.
 */
public final class Harness implements ClientModInitializer {
	private static volatile long ticks;

	@Override
	public void onInitializeClient() {
		if (!Boolean.getBoolean("bedrockcreative.test")) {
			return;
		}
		ClientTickEvents.END_CLIENT_TICK.register(mc -> ticks++);
		Thread t = new Thread(Harness::run, "Test thread");
		t.setDaemon(true);
		t.start();
	}

	private static void run() {
		int code = 0;
		try {
			Ctx ctx = new Ctx();
			ctx.waitFor(mc -> mc.screen != null && mc.getOverlay() == null, 2400);
			// The first launch shows an accessibility screen before the title screen.
			ctx.runOnClient(mc -> mc.setScreen(new TitleScreen()));
			ctx.waitFor(mc -> mc.screen instanceof TitleScreen);
			new BedrockCreativeGameTest().runTest(ctx);
		} catch (Throwable e) {
			e.printStackTrace();
			code = 1;
		}
		System.out.flush();
		System.err.flush();
		Runtime.getRuntime().halt(code);
	}

	public static final class Ctx {
		private final Input input = new Input(this);

		public Input getInput() {
			return input;
		}

		public <T> T computeOnClient(Function<Minecraft, T> f) {
			CompletableFuture<T> result = new CompletableFuture<>();
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> {
				try {
					result.complete(f.apply(mc));
				} catch (Throwable e) {
					result.completeExceptionally(e);
				}
			});
			try {
				return result.get(60, TimeUnit.SECONDS);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		}

		public void runOnClient(Consumer<Minecraft> f) {
			computeOnClient(mc -> {
				f.accept(mc);
				return null;
			});
		}

		public void waitTick() {
			waitTicks(1);
		}

		public void waitTicks(int n) {
			long end = ticks + n + 1;
			long limit = System.currentTimeMillis() + 60_000;
			while (ticks < end) {
				if (System.currentTimeMillis() > limit) {
					throw new AssertionError("the game stopped ticking");
				}
				sleep();
			}
		}

		public void waitFor(Predicate<Minecraft> p) {
			waitFor(p, 400);
		}

		public void waitFor(Predicate<Minecraft> p, int maxTicks) {
			long limit = System.currentTimeMillis() + maxTicks * 50L;
			while (!computeOnClient(p::test)) {
				if (System.currentTimeMillis() > limit) {
					throw new AssertionError("timed out; screen is " + computeOnClient(mc -> String.valueOf(mc.screen)));
				}
				sleep();
			}
		}

		public void waitForScreen(Class<? extends Screen> type) {
			waitFor(mc -> type.isInstance(mc.screen));
		}

		public void clickScreenButton(String label) {
			int[] pos = computeOnClient(mc -> mc.screen.children().stream()
					.filter(c -> c instanceof AbstractButton b && b.getMessage().getString().equals(label))
					.map(c -> (AbstractButton) c).findFirst().map(b -> new int[] {b.getX() + 5, b.getY() + 5}).orElseThrow());
			double scale = computeOnClient(mc -> mc.getWindow().getGuiScale() * 1.0);
			input.setCursorPos(pos[0] * scale, pos[1] * scale);
			input.pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			waitTick();
		}

		public void takeScreenshot(String name) {
			waitTicks(2);
			File dir = new File(System.getProperty("bedrockcreative.testShots", "shots"));
			dir.mkdirs();
			//? if >=1.21.6 {
			runOnClient(mc -> Screenshot.grab(dir, name + ".png", mc.getMainRenderTarget(), 1, msg -> { }));
			//? } else {
			runOnClient(mc -> Screenshot.grab(dir, name + ".png", mc.getMainRenderTarget(), msg -> { }));
			//? }
			waitTicks(2);
		}

		public World createWorld() {
			// Creating a world blocks the client thread for a while, so do not wait for this call itself.
			Minecraft.getInstance().execute(() -> {
				Minecraft mc = Minecraft.getInstance();
				mc.options.pauseOnLostFocus = false;
				String name = "bctest" + System.currentTimeMillis();
				LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
						//? if >=1.21.2 {
						new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT);
						//? } else {
						new GameRules(), WorldDataConfiguration.DEFAULT);
						//? }
				createFreshLevel(mc, name, settings, new WorldOptions(1L, false, false));
			});
			long limit = System.currentTimeMillis() + 240_000;
			while (Minecraft.getInstance().player == null) {
				if (System.currentTimeMillis() > limit) {
					throw new AssertionError("the test world did not load");
				}
				sleep();
			}
			waitFor(mc -> mc.player != null && mc.level != null && mc.screen == null && mc.getOverlay() == null, 3600);
			return new World(this);
		}

		/** This method gained a Screen parameter in 1.20.3, so look it up by its parameter types. */
		private static void createFreshLevel(Minecraft mc, String name, LevelSettings settings, WorldOptions options) {
			Function<net.minecraft.core.HolderLookup.Provider, net.minecraft.world.level.levelgen.WorldDimensions> dimensions = Ctx::flat;
			Object flows = mc.createWorldOpenFlows();
			for (var m : flows.getClass().getMethods()) {
				Class<?>[] p = m.getParameterTypes();
				if (p.length >= 4 && p[0] == String.class && p[1] == LevelSettings.class && p[2] == WorldOptions.class && p[3] == Function.class) {
					try {
						m.invoke(flows, p.length == 4 ? new Object[] {name, settings, options, dimensions}
								: new Object[] {name, settings, options, dimensions, mc.screen});
						return;
					} catch (ReflectiveOperationException e) {
						throw new RuntimeException(e);
					}
				}
			}
			throw new AssertionError("no way to create a world on this version");
		}

		private static net.minecraft.world.level.levelgen.WorldDimensions flat(net.minecraft.core.HolderLookup.Provider registries) {
			return registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
					.getOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
		}

		private static void sleep() {
			try {
				Thread.sleep(5);
			} catch (InterruptedException e) {
				throw new RuntimeException(e);
			}
		}
	}

	/** The integrated server. */
	public record World(Ctx ctx) implements AutoCloseable {
		public World getServer() {
			return this;
		}

		public <T> T computeOnServer(Function<MinecraftServer, T> f) {
			MinecraftServer server = ctx.computeOnClient(Minecraft::getSingleplayerServer);
			return server.submit(() -> f.apply(server)).join();
		}

		@Override
		public void close() {
		}
	}

	public static final class Input {
		private final Ctx ctx;

		Input(Ctx ctx) {
			this.ctx = ctx;
		}

		public void setCursorPos(double x, double y) {
			ctx.runOnClient(mc -> {
				long w = window(mc);
				var cb = GLFW.glfwSetCursorPosCallback(w, null);
				GLFW.glfwSetCursorPosCallback(w, cb);
				cb.invoke(w, x * mc.getWindow().getScreenWidth() / mc.getWindow().getWidth(), y * mc.getWindow().getScreenHeight() / mc.getWindow().getHeight());
			});
			settle();
		}

		private void mouse(int button, int action) {
			ctx.runOnClient(mc -> {
				long w = window(mc);
				var cb = GLFW.glfwSetMouseButtonCallback(w, null);
				GLFW.glfwSetMouseButtonCallback(w, cb);
				cb.invoke(w, button, action, 0);
			});
			settle();
		}

		public void holdMouse(int button) {
			mouse(button, GLFW.GLFW_PRESS);
		}

		public void releaseMouse(int button) {
			mouse(button, GLFW.GLFW_RELEASE);
		}

		public void pressMouse(int button) {
			holdMouse(button);
			releaseMouse(button);
		}

		public void pressKey(Function<Options, KeyMapping> key) {
			KeyMapping mapping = ctx.computeOnClient(mc -> key.apply(mc.options));
			pressKey(mapping);
		}

		public void pressKey(KeyMapping key) {
			InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(key);
			for (int action : new int[] {GLFW.GLFW_PRESS, GLFW.GLFW_RELEASE}) {
				ctx.runOnClient(mc -> {
					long w = window(mc);
					var cb = GLFW.glfwSetKeyCallback(w, null);
					GLFW.glfwSetKeyCallback(w, cb);
					cb.invoke(w, bound.getValue(), 0, action, 0);
				});
				settle();
			}
		}

		/** The callbacks queue their work on the client thread; wait until it has run. */
		private void settle() {
			ctx.runOnClient(mc -> { });
		}

		private static long window(Minecraft mc) {
			//? if >=1.21.9 {
			return mc.getWindow().handle();
			//? } else {
			return mc.getWindow().getWindow();
			//? }
		}
	}
}
//? }
