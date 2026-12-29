package statusbars.test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import statusbars.client.StatusBars;

/** Puts the player in each state, takes a picture and checks the colors of the bars in it. */
public class StatusBarsClientTest implements FabricClientGameTest {
	/** From the bottom of the screen to the top of the hearts in the game without mods. */
	private static final int BOTTOM_OFFSET = 39;
	private static final boolean METABOLISM_BOOST = FabricLoader.getInstance().isModLoaded("metabolism_boost");
	private ClientGameTestContext context;
	private TestServerContext server;
	private BufferedImage picture;
	private int scale;
	private int guiWidth;
	private int guiHeight;

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.prepare(world);
			this.testFull();
			this.testPartial();
			this.testMoreFood();
			this.testSaturationSync();
			this.testEffects();
			this.testAbsorption();
			this.testManyHearts();
			this.testHit();
			this.testEmpty();
			this.testArmorAndAir();
			this.testMount();
			this.testMountWithoutHearts();
			this.testDamageOverTime();
			this.testCreative();
		}

		try (TestSingleplayerContext world = context.worldBuilder()
			.adjustSettings(settings -> settings.setGameMode(WorldCreationUiState.SelectedGameMode.HARDCORE))
			.create()) {
			this.prepare(world);
			this.testHardcore();
		}
	}

	private void prepare(final TestSingleplayerContext world) {
		this.server = world.getServer();
		this.command("gamemode survival @a");
		this.command("gamerule minecraft:spawn_mobs false");
		this.command("kill @e[type=!player]");
		this.command("gamerule minecraft:natural_health_regeneration false");
		this.command("time set day");
		// Messages would cover the row above the bars.
		this.command("gamerule minecraft:show_advancement_messages false");
		this.command("gamerule minecraft:send_command_feedback false");
	}

	private void testFull() {
		this.set(20, 20, 20);
		this.shoot("1-full");
		this.checkHealth(0.02, StatusBars.HEALTH, "full health starts at the left end");
		this.checkHealth(0.98, StatusBars.HEALTH, "full health reaches the right end");
		this.checkFood(0.02, StatusBars.FOOD, "full food reaches the left end");
		this.checkFood(0.98, StatusBars.FOOD, "full food reaches the right end");
		this.checkSaturation(0.02, true, "full saturation reaches the left end");
		this.checkSaturation(0.98, true, "full saturation reaches the right end");
		this.checkSprite("heart/full", -StatusBars.SIDE_OFFSET, 0, "a heart is at the left end of the health bar");
		this.checkSprite("food_full", StatusBars.SIDE_OFFSET - StatusBars.WIDTH, 0, "food is at the left end of the food bar");
	}

	private void testPartial() {
		this.set(14, 15, 6);
		this.shoot("2-partial");
		this.checkHealth(0.68, StatusBars.HEALTH, "14 of 20 health fills 70%");
		this.checkHealth(0.72, StatusBars.HEALTH_EMPTY, "and the rest is empty");
		this.checkFood(0.27, StatusBars.FOOD, "15 of 20 food fills 75% from the right");
		this.checkFood(0.23, StatusBars.FOOD_EMPTY, "and the rest is empty");
		this.checkSaturation(0.72, true, "6 saturation covers 30% from the right");
		this.checkSaturation(0.68, false, "and no more");
		check(this.pixel(StatusBars.SIDE_OFFSET - 1, 4) == StatusBars.SATURATION, "and the right side");
	}

	/** More than 20 food, from another mod or from the one that raises it with maximum health. */
	private void testMoreFood() {
		if (METABOLISM_BOOST) {
			this.command("attribute @p minecraft:max_health base set 40");
			// The maximum follows on the next tick.
			this.context.waitTicks(5);
			this.set(40, 30, 10);
			this.shoot("2b-30-of-40-food");
			this.checkFood(0.27, StatusBars.FOOD, "30 of 40 food fills 75% from the right");
			this.checkFood(0.23, StatusBars.FOOD_EMPTY, "and the rest is empty");
			this.checkSaturation(0.77, true, "10 saturation covers 25% from the right");
			this.checkSaturation(0.72, false, "and no more");
			this.command("attribute @p minecraft:max_health base set 20");
			this.context.waitTicks(5);
		} else {
			this.set(20, 30, 15);
			this.shoot("2b-30-food");
			this.checkFood(0.02, StatusBars.FOOD, "30 food without a known maximum is a full bar");
			this.checkSaturation(0.52, true, "15 saturation covers half of it, so the maximum is 30 and not 20");
			this.checkSaturation(0.48, false, "and no more");
		}
	}

	private void testSaturationSync() {
		this.onPlayer(player -> player.getFoodData().setSaturation(2));
		this.context.waitTicks(5);
		float saturation = this.context.computeOnClient(client -> client.player.getFoodData().getSaturationLevel());
		check(saturation == 2, "the client hears about saturation when nothing else changes, got " + saturation);

		// A broken value from another mod: a packet every tick would replace what the client is given here.
		this.onPlayer(player -> player.getFoodData().setSaturation(Float.NaN));
		this.context.waitTicks(5);
		this.context.runOnClient(client -> client.player.getFoodData().setSaturation(7));
		this.context.waitTicks(5);
		saturation = this.context.computeOnClient(client -> client.player.getFoodData().getSaturationLevel());
		check(saturation == 7, "NaN saturation is not sent every tick, got " + saturation);
	}

	private void testEffects() {
		this.set(14, 15, 6);
		this.effect("poison", StatusBars.POISONED, "3-poison");
		this.effect("wither", StatusBars.WITHERED, "4-wither");
		this.checkHealth(0.95, StatusBars.WITHERED_EMPTY, "the empty part is lighter while withered");
		this.onPlayer(player -> player.setTicksFrozen(1000));
		this.shoot("5-frozen");
		this.checkHealth(0.1, StatusBars.FROZEN, "freezing changes the health color");
		this.onPlayer(player -> player.setTicksFrozen(0));
		this.command("effect give @a hunger 100 0 true");
		this.shoot("6-hunger");
		this.checkFood(0.9, StatusBars.FOOD_HUNGER, "the hunger effect changes the food color");
		this.command("effect clear @a");
	}

	private void effect(final String effect, final int color, final String picture) {
		this.command("effect give @a " + effect + " 100 0 true");
		this.shoot(picture);
		this.checkHealth(0.1, color, effect + " changes the health color");
		this.command("effect clear @a");
	}

	private void testAbsorption() {
		this.command("effect give @a absorption 100 0 true");
		this.set(14, 20, 5);
		this.shoot("7-absorption");
		this.checkHealth(0.55, StatusBars.HEALTH, "health comes first");
		this.checkHealth(0.7, StatusBars.ABSORPTION, "absorption follows health");
		this.checkHealth(0.8, StatusBars.HEALTH_EMPTY, "missing health is at the end");
		this.command("effect clear @a");
	}

	private void testManyHearts() {
		this.command("item replace entity @p armor.chest with iron_chestplate");
		this.set(20, 20, 5);
		this.shoot("8a-armor");
		int armor = this.armorPixel();
		this.command("attribute @p minecraft:max_health base set 100");
		this.set(80, 20, 5);
		this.shoot("8b-100-max-health");
		check(this.armorPixel() == armor, "extra health does not move the armor");
		this.checkHealth(0.78, StatusBars.HEALTH, "80 of 100 health fills 80%");
		this.checkHealth(0.83, StatusBars.HEALTH_EMPTY, "and the rest is empty");
		this.command("attribute @p minecraft:max_health base set 1000");
		this.command("effect give @a absorption 100 24 true");
		this.set(1000, 20, 5);
		this.shoot("9-1000-max-health");
		check(this.armorPixel() == armor, "nor does a lot of extra health");
		this.checkHealth(0.88, StatusBars.HEALTH, "1000 of 1000 health and 100 absorption are 91% health");
		this.checkHealth(0.95, StatusBars.ABSORPTION, "and 9% absorption");
		this.command("effect clear @a");
		this.command("attribute @p minecraft:max_health base set 20");
	}

	private void testHit() {
		this.command("item replace entity @p armor.chest with air");
		this.set(20, 20, 5);
		this.context.waitTicks(40);
		this.command("damage @p 6 minecraft:generic");
		this.context.waitFor(client -> client.player.getHealth() < 20);
		// The border blinks white and black, three ticks each.
		boolean white = false;
		boolean black = false;
		for (int i = 0; i < 8; i++) {
			this.shoot("10-hit-" + i, 1);
			int border = this.pixel(-StatusBars.SIDE_OFFSET + 40, 0);
			white |= border == StatusBars.BORDER_BLINK;
			black |= border == StatusBars.HEALTH_BORDER;
			if (i == 0) {
				this.checkHealth(0.75, StatusBars.LOST_HEALTH, "lost health is pale for a moment");
			}
		}

		check(white && black, "the border blinks after a hit");
		this.context.waitTicks(40);
		this.shoot("11-after-hit");
		this.checkHealth(0.75, StatusBars.HEALTH_EMPTY, "lost health is empty afterwards");
	}

	private void testEmpty() {
		this.set(0.3F, 0, 0);
		this.shoot("12-nearly-dead");
		this.checkHealth(0.006, StatusBars.HEALTH, "a sliver of health is visible");
		this.checkHealth(0.1, StatusBars.HEALTH_EMPTY, "but no more");
		this.checkFood(0.98, StatusBars.FOOD_EMPTY, "no food is an empty bar");
		this.checkSaturation(0.98, false, "no saturation is no gold");
	}

	private void testArmorAndAir() {
		this.command("item replace entity @p armor.chest with iron_chestplate");
		this.set(20, 20, 5);
		this.onPlayer(player -> player.setAirSupply(150));
		this.shoot("13-armor-and-air", 2);
		this.checkSprite("armor_full", -StatusBars.SIDE_OFFSET, -StatusBars.ROW_HEIGHT, "armor keeps its icons right above the health bar");
		this.checkSprite("air", StatusBars.SIDE_OFFSET - 9, -StatusBars.ROW_HEIGHT, "air keeps its icons right above the food bar");
	}

	private void testMount() {
		this.command("execute at @p run summon horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"mount\"],Health:18f,attributes:[{id:\"minecraft:max_health\",base:30}]}");
		this.command("ride @p mount @e[tag=mount,limit=1]");
		this.onPlayer(player -> player.setAirSupply(150));
		this.shoot("14-mount", 5);
		this.checkFood(0.45, StatusBars.MOUNT, "18 of 30 mount health fills 60% from the right");
		this.checkFood(0.35, StatusBars.MOUNT_EMPTY, "and the rest is empty");
		this.checkHealth(0.1, StatusBars.HEALTH, "health stays while riding");
		this.checkSprite("heart/vehicle_full", StatusBars.SIDE_OFFSET - StatusBars.WIDTH, 0, "the mount's heart is at the left end of its bar");
		this.checkSprite("air", StatusBars.SIDE_OFFSET - 9, -StatusBars.ROW_HEIGHT, "air is right above the mount's bar, though it has 15 hearts");
		this.command("damage @e[tag=mount,limit=1] 9 minecraft:generic");
		this.shoot("15-mount-hurt", 5);
		this.checkFood(0.75, StatusBars.MOUNT, "9 of 30 is left after the mount is hurt");
		this.checkFood(0.65, StatusBars.MOUNT_EMPTY, "and the rest is empty");
		this.command("gamemode creative @a");
		this.shoot("16-mount-creative", 10);
		this.checkFood(0.75, StatusBars.MOUNT, "the mount's health shows in creative mode, as in the game");
		this.command("gamemode survival @a");
		this.command("ride @p dismount");
		this.shoot("17-dismounted", 5);
		this.checkFood(0.1, StatusBars.FOOD, "food is back after getting off");
	}

	/** The game shows no heart for less than 1.5 maximum health, and leaves the food where it is. */
	private void testMountWithoutHearts() {
		this.command("execute at @p run summon chicken ~ ~ ~ {NoAI:1b,Tags:[\"tiny\"],Health:1f,attributes:[{id:\"minecraft:max_health\",base:1}]}");
		this.command("ride @p mount @e[tag=tiny,limit=1]");
		this.shoot("17b-mount-without-hearts", 10);
		check(this.context.computeOnClient(client -> client.player.getVehicle() != null), "the player rides the chicken");
		this.checkFood(0.1, StatusBars.FOOD, "food stays on a mount without hearts");
		// Between the experience bar and the hotbar, where the mount's bar would show.
		check(this.pixel(StatusBars.SIDE_OFFSET - 5, 15) != StatusBars.MOUNT, "and the mount has no bar");
		this.command("ride @p dismount");
		this.command("kill @e[tag=tiny]");
	}

	/** Real damage from the effects and from powder snow, watched for a few hits. */
	private void testDamageOverTime() {
		this.command("item replace entity @p armor.chest with air");
		this.command("effect give @a poison 100 0 true");
		this.watchDamage("poison", StatusBars.POISONED);
		this.command("effect clear @a");
		this.command("effect give @a wither 100 0 true");
		this.watchDamage("wither", StatusBars.WITHERED);
		this.command("effect clear @a");

		this.command("execute at @p run fill ~ ~ ~ ~ ~1 ~ powder_snow");
		this.context.waitTicks(60);
		this.set(20, 20, 5);
		this.shoot("19-snow-before-frozen", 30);
		this.checkHealth(0.05, StatusBars.HEALTH, "health is still red before the player is fully frozen");
		check(this.clientHealth() == 20, "and the cold does no damage yet");
		this.context.waitFor(client -> client.player.isFullyFrozen());
		this.watchDamage("snow", StatusBars.FROZEN);
		this.command("execute at @p run fill ~ ~ ~ ~ ~1 ~ air");
		this.onPlayer(player -> player.setTicksFrozen(0));
		this.shoot("19-snow-after", 40);
		this.checkHealth(0.05, StatusBars.HEALTH, "health is red again after warming up");
	}

	private void watchDamage(final String cause, final int color) {
		this.set(20, 20, 5);
		this.context.waitTicks(5);
		int start = this.clientHealth();
		boolean blinked = false;
		boolean lostShown = false;
		for (int i = 0; i < 50; i++) {
			this.shoot("19-" + cause + "-" + i, 2);
			this.checkHealth(0.05, color, cause + " keeps its color");
			blinked |= this.pixel(-StatusBars.SIDE_OFFSET + 40, 0) == StatusBars.BORDER_BLINK;
			int x = -StatusBars.SIDE_OFFSET + StatusBars.TRACK_START + (int)((this.clientHealth() + 0.5) / 20 * StatusBars.TRACK_WIDTH);
			lostShown |= this.clientHealth() < 20 && this.pixel(x, 1) == ARGB.scaleRGB(StatusBars.LOST_HEALTH, StatusBars.FILL_SHADES[0]);
		}

		int end = this.clientHealth();
		check(end <= start - 2, cause + " hurts more than once, from " + start + " to " + end);
		check(blinked, cause + " damage makes the border blink");
		check(lostShown, cause + " damage shows the lost health");
	}

	private int clientHealth() {
		return this.context.computeOnClient(client -> (int)Math.ceil(client.player.getHealth()));
	}

	private void testCreative() {
		this.command("gamemode creative @a");
		this.shoot("18-creative", 10);
		check(this.pixel(-StatusBars.SIDE_OFFSET + 40, 0) != StatusBars.HEALTH_BORDER, "no health bar in creative mode");
		int foodBorder = this.pixel(StatusBars.SIDE_OFFSET - 40, 0);
		check(foodBorder != StatusBars.FOOD_BORDER && foodBorder != StatusBars.SATURATION, "no food bar in creative mode");
	}

	private void testHardcore() {
		this.set(14, 20, 5);
		this.shoot("20-hardcore");
		this.checkSprite("heart/hardcore_full", -StatusBars.SIDE_OFFSET, 0, "the heart is a hardcore one");
		this.checkHealth(0.68, StatusBars.HEALTH, "and the bar works as usual");
	}

	private void set(final float health, final int food, final float saturation) {
		this.onPlayer(player -> {
			player.setHealth(health);
			player.getFoodData().setFoodLevel(food);
			player.getFoodData().setSaturation(saturation);
		});
	}

	private void onPlayer(final Consumer<ServerPlayer> action) {
		this.server.runOnServer(s -> action.accept(s.getPlayerList().getPlayers().getFirst()));
	}

	private void command(final String command) {
		this.server.runCommand(command);
	}

	private void shoot(final String name) {
		// Long enough for the pale part and the blinking to end.
		this.shoot(name, 30);
	}

	private void shoot(final String name, final int ticks) {
		this.context.waitTicks(ticks);
		this.context.runOnClient(client -> {
			this.scale = client.getWindow().getGuiScale();
			this.guiWidth = client.getWindow().getGuiScaledWidth();
			this.guiHeight = client.getWindow().getGuiScaledHeight();
		});
		try {
			this.picture = ImageIO.read(this.context.takeScreenshot(name).toFile());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void checkHealth(final double part, final int color, final String what) {
		this.checkTrack(-StatusBars.SIDE_OFFSET, part, color, what);
	}

	/** Also for the mount's health, which is at the same place. */
	private void checkFood(final double part, final int color, final String what) {
		this.checkTrack(StatusBars.SIDE_OFFSET - StatusBars.WIDTH, part, color, what);
	}

	/** Looks at the top row of the track, which the numbers never touch. */
	private void checkTrack(final int x, final double part, final int color, final String what) {
		boolean empty = color == StatusBars.HEALTH_EMPTY || color == StatusBars.WITHERED_EMPTY
			|| color == StatusBars.FOOD_EMPTY || color == StatusBars.MOUNT_EMPTY;
		int expected = ARGB.scaleRGB(color, (empty ? StatusBars.EMPTY_SHADES : StatusBars.FILL_SHADES)[0]);
		int actual = this.pixel(x + StatusBars.TRACK_START + (int)(part * StatusBars.TRACK_WIDTH), 1);
		check(actual == expected, what + ", expected " + Integer.toHexString(expected) + " and got " + Integer.toHexString(actual));
	}

	/** Looks at the top and bottom of the frame. */
	private void checkSaturation(final double part, final boolean present, final String what) {
		int x = StatusBars.SIDE_OFFSET - StatusBars.WIDTH + StatusBars.TRACK_START + (int)(part * StatusBars.TRACK_WIDTH);
		check((this.pixel(x, 0) == StatusBars.SATURATION) == present, what + " at the top");
		check((this.pixel(x, StatusBars.HEIGHT - 1) == StatusBars.SATURATION) == present, what + " at the bottom");
	}

	/** Compares every solid pixel of one of the game's icons; x and y are its corner, counted like in pixel(). */
	private void checkSprite(final String sprite, final int x, final int y, final String what) {
		BufferedImage expected = this.context.computeOnClient(client -> {
			Identifier file = Identifier.withDefaultNamespace("textures/gui/sprites/hud/" + sprite + ".png");
			try (InputStream in = client.getResourceManager().open(file)) {
				return ImageIO.read(in);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
		int solid = 0;
		int wrong = 0;
		for (int i = 0; i < expected.getWidth(); i++) {
			for (int j = 0; j < expected.getHeight(); j++) {
				int color = expected.getRGB(i, j);
				if (color >>> 24 == 255) {
					solid++;
					wrong += this.pixel(x + i, y + j) == color ? 0 : 1;
				}
			}
		}

		check(solid > 0 && wrong == 0, what + ", " + wrong + " of " + solid + " pixels differ");
	}

	/** The middle of the first armor icon. */
	private int armorPixel() {
		return this.pixel(-StatusBars.SIDE_OFFSET + 4, -StatusBars.ROW_HEIGHT + 4);
	}

	/** x from the middle of the screen, y from the top of the bars. */
	private int pixel(final int x, final int y) {
		int px = (this.guiWidth / 2 + x) * this.scale + this.scale / 2;
		int py = (this.guiHeight - BOTTOM_OFFSET + y) * this.scale + this.scale / 2;
		return this.picture.getRGB(px, py) | 0xFF000000;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("FAILED: " + what);
		}

		System.out.println("[status-bars-test] ok: " + what);
	}
}
