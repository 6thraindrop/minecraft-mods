package bountifulcrops.irrigation;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Fabric has no client game tests before 1.21.4. This runs a test on its own thread while the game runs as usual. */
final class ScreenTest {
	private static final int TIMEOUT_TICKS = 1200;
	private final Minecraft client = Minecraft.getInstance();
	private final Path pictures = FabricLoader.getInstance().getGameDir().resolve("screenshots");
	private boolean started;
	private long ticks;

	private ScreenTest() {
	}

	/** The game closes by itself after the test, with an error if it failed. */
	static void run(final Consumer<ScreenTest> test) {
		ScreenTest context = new ScreenTest();
		ClientTickEvents.END_CLIENT_TICK.register(client -> context.tick(test));
	}

	private synchronized void tick(final Consumer<ScreenTest> test) {
		this.ticks++;
		this.notifyAll();
		if (this.started || this.client.getOverlay() != null || this.client.screen == null) {
			return;
		}
		this.started = true;
		this.client.options.pauseOnLostFocus = false;
		this.client.options.onboardAccessibility = false;
		this.client.getTutorial().setStep(TutorialSteps.NONE);
		this.client.setScreen(new TitleScreen());
		Thread thread = new Thread(() -> {
			try {
				test.accept(this);
				System.out.println("[screens] all passed");
				this.client.execute(this.client::stop);
			} catch (Throwable error) {
				error.printStackTrace();
				Runtime.getRuntime().halt(1);
			}
		}, "Screen test");
		thread.setDaemon(true);
		thread.start();
	}

	synchronized void waitTicks(final int count) {
		long end = this.ticks + count;
		while (this.ticks < end) {
			try {
				this.wait();
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	/** Moves the mouse as if the window had it, also while another window is in front. The place is in pixels of the window. */
	void moveMouse(final double x, final double y) {
		this.runOnClient(client -> {
			try {
				String name = FabricLoader.getInstance().getMappingResolver().mapMethodName("intermediary", "net.minecraft.class_312", "method_1600", "(JDD)V");
				Method onMove = MouseHandler.class.getDeclaredMethod(name, long.class, double.class, double.class);
				onMove.setAccessible(true);
				onMove.invoke(client.mouseHandler, client.getWindow().getWindow(), x, y);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	void waitFor(final Predicate<Minecraft> condition) {
		for (int i = 0; !this.computeOnClient(condition::test); i++) {
			if (i == TIMEOUT_TICKS) {
				throw new AssertionError("FAILED: waited too long");
			}
			this.waitTicks(1);
		}
	}

	<T> T computeOnClient(final Function<Minecraft, T> action) {
		return CompletableFuture.supplyAsync(() -> action.apply(this.client), this.client).join();
	}

	void runOnClient(final Consumer<Minecraft> action) {
		CompletableFuture.runAsync(() -> action.accept(this.client), this.client).join();
	}

	void runOnServer(final Consumer<MinecraftServer> action) {
		MinecraftServer server = this.client.getSingleplayerServer();
		CompletableFuture.runAsync(() -> action.accept(server), server).join();
	}

	<T> T computeOnServer(final Function<MinecraftServer, T> action) {
		MinecraftServer server = this.client.getSingleplayerServer();
		return CompletableFuture.supplyAsync(() -> action.apply(server), server).join();
	}

	void runCommand(final String command) {
		this.runOnServer(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
	}

	/** A new flat world with cheats, played by one player in creative mode, or in hardcore. */
	void openWorld(final boolean hardcore) {
		LevelSettings settings = new LevelSettings(
			"Screen test", hardcore ? GameType.SURVIVAL : GameType.CREATIVE, hardcore, Difficulty.NORMAL, true, new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT
		);
		this.runOnClient(client -> client.createWorldOpenFlows().createFreshLevel(
			"screen-test-" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
			registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen()
		));
		this.waitFor(client -> client.player != null && client.screen == null);
		this.waitTicks(60);
	}

	void closeWorld() {
		this.runOnClient(client -> {
			client.level.disconnect();
			client.disconnect();
			client.setScreen(new TitleScreen());
		});
		this.waitTicks(5);
	}

	/** Saves what was drawn after the latest tick. */
	Path takeScreenshot(final String name) {
		return this.computeOnClient(client -> {
			Path file = this.pictures.resolve(name + ".png");
			try (NativeImage picture = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
				Files.createDirectories(this.pictures);
				picture.writeToFile(file);
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			return file;
		});
	}
}
