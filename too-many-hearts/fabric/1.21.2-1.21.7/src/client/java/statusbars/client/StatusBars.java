package statusbars.client;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import statusbars.client.mixin.GuiAccessor;

/** Draws the bars where the hearts and the food icons were: an icon at the left end, then the bar with its number. */
public final class StatusBars {
	/** The same size as a row of ten icons. */
	public static final int WIDTH = 81;
	public static final int HEIGHT = 9;
	public static final int ROW_HEIGHT = 10;
	/** From the bottom of the screen to the top of a bar, as in the game. */
	public static final int BOTTOM_OFFSET = 39;
	/** From the middle of the screen to the outer end of a bar, as in the game. */
	public static final int SIDE_OFFSET = 91;
	private static final int ICON_SIZE = 9;
	/** The frame starts under the icon, and the part that fills up starts right after it. */
	private static final int FRAME_START = 4;
	public static final int TRACK_START = ICON_SIZE;
	public static final int TRACK_WIDTH = WIDTH - TRACK_START - 1;
	private static final int TRACK_HEIGHT = HEIGHT - 2;

	/** Brightness of each row of pixels, from the top, which makes the bars look round. */
	public static final float[] FILL_SHADES = {1.45F, 1.15F, 1, 1, 1, 0.85F, 0.68F};
	public static final float[] EMPTY_SHADES = {0.6F, 0.85F, 1, 1, 1, 1, 1.25F};
	private static final float EDGE_SHADE = 1.6F;

	public static final int BORDER_BLINK = 0xFFFFFFFF;
	public static final int HEALTH_BORDER = 0xFF260808;
	public static final int HEALTH_EMPTY = 0xFF3A1719;
	public static final int HEALTH = 0xFFC82828;
	public static final int POISONED = 0xFF7F7A16;
	/** As black as the game's withered hearts, so the empty part is lighter than usual to tell them apart. */
	public static final int WITHERED = 0xFF2B2B2B;
	public static final int WITHERED_EMPTY = 0xFF6E3A3C;
	private static final int WITHERED_EDGE = 0xFF9A9A9A;
	public static final int FROZEN = 0xFF3C93C8;
	public static final int LOST_HEALTH = 0xFFB06464;
	public static final int ABSORPTION = 0xFFB88A0C;
	public static final int FOOD_BORDER = 0xFF241608;
	public static final int FOOD_EMPTY = 0xFF352517;
	public static final int FOOD = 0xFFB26A2A;
	public static final int FOOD_HUNGER = 0xFF66752B;
	public static final int SATURATION = 0xFFFFD64A;
	public static final int MOUNT_BORDER = 0xFF2C1206;
	public static final int MOUNT_EMPTY = 0xFF3B2216;
	public static final int MOUNT = 0xFFCE5C24;

	private static final Style SMALL_FONT = Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("too_many_hearts", "small"));
	private static final int MAX_FOOD = 20;
	/** Below this the game shows no heart for the mount and keeps the food, so there is no room for the mount's bar. */
	private static final float MIN_MOUNT_HEALTH = 1.5F;
	/** That mod raises the most food a player can have to their maximum health. */
	private static final boolean METABOLISM_BOOST = FabricLoader.getInstance().isModLoaded("metabolism_boost");

	private static Object spritePipeline;
	/** From 1.21.6 the method that draws an icon takes a pipeline in place of a function. Null before that. */
	private static final Method NEW_SPRITES = findNewSprites();

	private StatusBars() {
	}

	private static Method findNewSprites() {
		for (Method method : GuiGraphics.class.getMethods()) {
			Class<?>[] types = method.getParameterTypes();
			if (types.length == 6 && types[0].getSimpleName().equals("RenderPipeline") && types[1] == ResourceLocation.class) {
				try {
					// RenderPipelines.GUI_TEXTURED, which this version does not have yet. Mods run with these names outside of development.
					spritePipeline = Class.forName("net.minecraft.class_10799").getField("field_56883").get(null);
					return method;
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			}
		}
		return null;
	}

	public static void health(final GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.getCameraEntity() instanceof Player player)) {
			return;
		}

		GuiAccessor gui = (GuiAccessor)minecraft.gui;
		int health = Mth.ceil(player.getHealth());
		int absorption = Mth.ceil(player.getAbsorptionAmount());
		int maxHealth = Math.max(Mth.ceil(player.getMaxHealth()), health);
		int lost = Math.clamp(gui.getDisplayHealth() - health, 0, maxHealth - health);
		long blinkTicks = gui.getHealthBlinkTime() - minecraft.gui.getGuiTicks();
		boolean blink = blinkTicks > 0 && blinkTicks / 3 % 2 == 1;

		int x = graphics.guiWidth() / 2 - SIDE_OFFSET;
		int y = graphics.guiHeight() - BOTTOM_OFFSET;
		int color = POISONED;
		String type = "poisoned_";
		if (!player.hasEffect(MobEffects.POISON)) {
			boolean withered = player.hasEffect(MobEffects.WITHER);
			boolean frozen = !withered && player.isFullyFrozen();
			color = withered ? WITHERED : frozen ? FROZEN : HEALTH;
			type = withered ? "withered_" : frozen ? "frozen_" : "";
		}

		int total = maxHealth + absorption;
		int healthEnd = pixels(health, total);
		int absorptionEnd = pixels(health + absorption, total);
		frame(graphics, x, y, blink ? BORDER_BLINK : HEALTH_BORDER, color == WITHERED ? WITHERED_EMPTY : HEALTH_EMPTY);
		fill(graphics, x, y, health > 0 ? FRAME_START + 1 - TRACK_START : 0, healthEnd, color);
		fill(graphics, x, y, healthEnd, absorptionEnd, ABSORPTION);
		fill(graphics, x, y, absorptionEnd, pixels(health + absorption + lost, total), LOST_HEALTH);
		if (absorption == 0 && healthEnd < TRACK_WIDTH) {
			edge(graphics, x, y, healthEnd - 1, color == WITHERED ? WITHERED_EDGE : shade(color, EDGE_SHADE));
		}

		marks(graphics, x, y);
		label(graphics, minecraft.font, health, absorption, maxHealth, x, y);
		String hardcore = player.level().getLevelData().isHardcore() ? "hardcore_" : "";
		icon(graphics, "heart/container" + (hardcore.isEmpty() ? "" : "_hardcore") + (blink ? "_blinking" : ""), x, y);
		icon(graphics, "heart/" + type + hardcore + "full", x, y);
	}

	public static void food(final GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.getCameraEntity() instanceof Player player)) {
			return;
		}

		int food = player.getFoodData().getFoodLevel();
		// Other mods may allow more food than the bar knows of.
		int maxFood = Math.max(METABOLISM_BOOST ? Math.max(MAX_FOOD, (int)player.getMaxHealth()) : MAX_FOOD, food);
		boolean hunger = player.hasEffect(MobEffects.HUNGER);
		int x = graphics.guiWidth() / 2 + SIDE_OFFSET - WIDTH;
		int y = graphics.guiHeight() - BOTTOM_OFFSET;
		frame(graphics, x, y, FOOD_BORDER, FOOD_EMPTY);
		fillFromRight(graphics, x, y, food, maxFood, hunger ? FOOD_HUNGER : FOOD);
		saturation(graphics, x, y, player.getFoodData().getSaturationLevel(), maxFood);
		marks(graphics, x, y);
		label(graphics, minecraft.font, food, 0, maxFood, x, y);
		String suffix = hunger ? "_hunger" : "";
		icon(graphics, "food_empty" + suffix, x, y);
		icon(graphics, "food_full" + suffix, x, y);
	}

	public static void mount(final GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!(minecraft.getCameraEntity() instanceof Player player)
			|| !(player.getVehicle() instanceof LivingEntity mount) || !mount.showVehicleHealth() || mount.getMaxHealth() < MIN_MOUNT_HEALTH) {
			return;
		}

		int health = Mth.ceil(mount.getHealth());
		int maxHealth = Math.max(Mth.ceil(mount.getMaxHealth()), health);
		int x = graphics.guiWidth() / 2 + SIDE_OFFSET - WIDTH;
		int y = graphics.guiHeight() - BOTTOM_OFFSET;
		frame(graphics, x, y, MOUNT_BORDER, MOUNT_EMPTY);
		fillFromRight(graphics, x, y, health, maxHealth, MOUNT);
		marks(graphics, x, y);
		label(graphics, minecraft.font, health, 0, maxHealth, x, y);
		icon(graphics, "heart/vehicle_container", x, y);
		icon(graphics, "heart/vehicle_full", x, y);
	}

	/** Anything above zero shows at least one pixel. */
	private static int pixels(final float value, final float max) {
		return value <= 0 ? 0 : Math.clamp(Math.round(TRACK_WIDTH * value / max), 1, TRACK_WIDTH);
	}

	/** A box without its corner pixels. */
	private static void frame(final GuiGraphics graphics, final int x, final int y, final int border, final int empty) {
		graphics.fill(x + FRAME_START + 1, y, x + WIDTH - 1, y + HEIGHT, border);
		graphics.fill(x + FRAME_START, y + 1, x + WIDTH, y + HEIGHT - 1, border);
		rows(graphics, x + FRAME_START + 1, x + WIDTH - 1, y, empty, EMPTY_SHADES);
	}

	/** From and to count from the start of the track. */
	private static void fill(final GuiGraphics graphics, final int x, final int y, final int from, final int to, final int color) {
		if (from < to) {
			rows(graphics, x + TRACK_START + from, x + TRACK_START + to, y, color, FILL_SHADES);
		}
	}

	/** Food and mount health empty towards the right, like the icons did. */
	private static void fillFromRight(final GuiGraphics graphics, final int x, final int y, final int value, final int max, final int color) {
		int length = pixels(value, max);
		boolean full = length == TRACK_WIDTH;
		fill(graphics, x, y, full ? FRAME_START + 1 - TRACK_START : TRACK_WIDTH - length, TRACK_WIDTH, color);
		if (length > 0 && !full) {
			edge(graphics, x, y, TRACK_WIDTH - length, shade(color, EDGE_SHADE));
		}
	}

	private static void rows(final GuiGraphics graphics, final int x0, final int x1, final int y, final int color, final float[] shades) {
		for (int row = 0; row < TRACK_HEIGHT; row++) {
			graphics.fill(x0, y + 1 + row, x1, y + 2 + row, shade(color, shades[row]));
		}
	}

	/** The same color, brighter or darker. */
	public static int shade(final int color, final float brightness) {
		int red = Math.clamp((int)((color >> 16 & 255) * brightness), 0, 255);
		int green = Math.clamp((int)((color >> 8 & 255) * brightness), 0, 255);
		int blue = Math.clamp((int)((color & 255) * brightness), 0, 255);
		return color & 0xFF000000 | red << 16 | green << 8 | blue;
	}

	/** A bright line where the filled part ends. */
	private static void edge(final GuiGraphics graphics, final int x, final int y, final int at, final int color) {
		if (at >= 0) {
			graphics.fill(x + TRACK_START + at, y + 1, x + TRACK_START + at + 1, y + HEIGHT - 1, color);
		}
	}

	/** Small marks at every tenth, one for each icon there used to be. */
	private static void marks(final GuiGraphics graphics, final int x, final int y) {
		for (int i = 1; i < 10; i++) {
			int markX = x + TRACK_START + Math.round(TRACK_WIDTH * i / 10.0F);
			graphics.fill(markX, y + HEIGHT - 3, markX + 1, y + HEIGHT - 1, 0x50000000);
		}
	}

	/** Gold on the top, right and bottom of the frame; the top and bottom are as long as that much food. */
	private static void saturation(final GuiGraphics graphics, final int x, final int y, final float saturation, final int maxFood) {
		int length = pixels(saturation, maxFood);
		if (length > 0) {
			int right = x + WIDTH - 1;
			int left = length == TRACK_WIDTH ? x + FRAME_START + 1 : right - length;
			graphics.fill(left, y, right, y + 1, SATURATION);
			graphics.fill(right, y + 1, right + 1, y + HEIGHT - 1, SATURATION);
			graphics.fill(left, y + HEIGHT - 1, right, y + HEIGHT, SATURATION);
		}
	}

	private static void label(
		final GuiGraphics graphics, final Font font, final int value, final int extra, final int max, final int x, final int y
	) {
		String current = extra > 0 ? value + "+" + extra : String.valueOf(value);
		Component text = Component.literal(current + "/" + max).withStyle(SMALL_FONT);
		if (font.width(text) > TRACK_WIDTH) {
			text = Component.literal(current).withStyle(SMALL_FONT);
		}

		// Unlike the other way to draw text, this one is the same in all of these versions. It takes the middle of the text.
		graphics.drawCenteredString(font, text, x + TRACK_START + (TRACK_WIDTH - font.width(text) + 1) / 2 + font.width(text) / 2, y, 0xFFFFFFFF);
	}

	/** The game's own pictures, so resource packs change them too. */
	private static void icon(final GuiGraphics graphics, final String sprite, final int x, final int y) {
		ResourceLocation picture = ResourceLocation.withDefaultNamespace("hud/" + sprite);
		if (NEW_SPRITES == null) {
			graphics.blitSprite(RenderType::guiTextured, picture, x, y, ICON_SIZE, ICON_SIZE);
			return;
		}
		try {
			NEW_SPRITES.invoke(graphics, spritePipeline, picture, x, y, ICON_SIZE, ICON_SIZE);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
