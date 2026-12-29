package statusbars.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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

	/** From 1.20.2 every icon has a picture of its own. */
	private static final boolean OWN_PICTURES = SharedConstants.getCurrentVersion().getDataVersion().getVersion() >= 3578;
	/** Where the icons are in the game's picture of all of them. */
	private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
	private static final int FIRST_ICON = 16;
	private static final int HEART_ROW = 0;
	private static final int HARDCORE_ROW = 45;
	private static final int MOUNT_ROW = 9;
	private static final int FOOD_ROW = 27;
	private static final int HEART = 4;
	private static final int POISONED_HEART = 8;
	private static final int WITHERED_HEART = 12;
	private static final int FROZEN_HEART = 18;

	private static final Style SMALL_FONT = Style.EMPTY.withFont(new ResourceLocation("too_many_hearts", "small"));
	private static final int MAX_FOOD = 20;
	/** Below this the game shows no heart for the mount and keeps the food, so there is no room for the mount's bar. */
	private static final float MIN_MOUNT_HEALTH = 1.5F;
	/** That mod raises the most food a player can have to their maximum health. */
	private static final boolean METABOLISM_BOOST = FabricLoader.getInstance().isModLoaded("metabolism_boost");

	private StatusBars() {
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
		int lost = Mth.clamp(gui.getDisplayHealth() - health, 0, maxHealth - health);
		long blinkTicks = gui.getHealthBlinkTime() - minecraft.gui.getGuiTicks();
		boolean blink = blinkTicks > 0 && blinkTicks / 3 % 2 == 1;

		int x = graphics.guiWidth() / 2 - SIDE_OFFSET;
		int y = graphics.guiHeight() - BOTTOM_OFFSET;
		int color = POISONED;
		int type = POISONED_HEART;
		String kind = "poisoned_";
		if (!player.hasEffect(MobEffects.POISON)) {
			boolean withered = player.hasEffect(MobEffects.WITHER);
			boolean frozen = !withered && player.isFullyFrozen();
			color = withered ? WITHERED : frozen ? FROZEN : HEALTH;
			type = withered ? WITHERED_HEART : frozen ? FROZEN_HEART : HEART;
			kind = withered ? "withered_" : frozen ? "frozen_" : "";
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
		boolean hardcore = player.level().getLevelData().isHardcore();
		int row = hardcore ? HARDCORE_ROW : HEART_ROW;
		icon(graphics, blink ? 1 : 0, row, "heart/container" + (hardcore ? "_hardcore" : "") + (blink ? "_blinking" : ""), x, y);
		icon(graphics, type, row, "heart/" + kind + (hardcore ? "hardcore_" : "") + "full", x, y);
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
		icon(graphics, hunger ? 13 : 0, FOOD_ROW, hunger ? "food_empty_hunger" : "food_empty", x, y);
		icon(graphics, hunger ? 8 : 4, FOOD_ROW, hunger ? "food_full_hunger" : "food_full", x, y);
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
		icon(graphics, 4, MOUNT_ROW, "heart/vehicle_container", x, y);
		icon(graphics, 8, MOUNT_ROW, "heart/vehicle_full", x, y);
	}

	/** Anything above zero shows at least one pixel. */
	private static int pixels(final float value, final float max) {
		return value <= 0 ? 0 : Mth.clamp(Math.round(TRACK_WIDTH * value / max), 1, TRACK_WIDTH);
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
		int red = Mth.clamp((int)((color >> 16 & 255) * brightness), 0, 255);
		int green = Mth.clamp((int)((color >> 8 & 255) * brightness), 0, 255);
		int blue = Mth.clamp((int)((color & 255) * brightness), 0, 255);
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

		graphics.drawString(font, text, x + TRACK_START + (TRACK_WIDTH - font.width(text) + 1) / 2, y, 0xFFFFFFFF);
	}

	/** The game's own pictures, so resource packs change them too. The column counts icons from the first heart. */
	private static void icon(final GuiGraphics graphics, final int column, final int row, final String name, final int x, final int y) {
		// Drawing text turns this off.
		RenderSystem.enableBlend();
		if (OWN_PICTURES) {
			graphics.blit(new ResourceLocation("textures/gui/sprites/hud/" + name + ".png"), x, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
			return;
		}
		graphics.blit(ICONS, x, y, FIRST_ICON + column * ICON_SIZE, row, ICON_SIZE, ICON_SIZE);
	}
}
