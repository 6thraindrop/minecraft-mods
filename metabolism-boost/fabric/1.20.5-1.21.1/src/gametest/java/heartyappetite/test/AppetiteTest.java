package heartyappetite.test;

import com.mojang.authlib.GameProfile;
import heartyappetite.Appetite;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public class AppetiteTest {
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void maxFoodFollowsMaxHealth(final GameTestHelper test) {
		int[][] cases = {{20, 20}, {10, 20}, {24, 24}, {40, 40}, {45, 45}, {100, 100}, {1024, 1024}};
		for (int[] c : cases) {
			ServerPlayer player = player(test, c[0]);
			FoodData food = player.getFoodData();
			equal(test, c[1], ((Appetite)food).heartyAppetite$getMaxFood(), "max food at " + c[0] + " max health");
			food.setFoodLevel(c[1] - 1);
			expect(test, player.canEat(false), "can eat just below the maximum at " + c[0]);
			food.eat(8, 1.0F);
			equal(test, c[1], food.getFoodLevel(), "eating fills up to the maximum at " + c[0]);
			expect(test, !player.canEat(false), "cannot eat when full at " + c[0]);
		}

		test.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void hungerSpeedFollowsMaxHealth(final GameTestHelper test) {
		equal(test, 9, foodUsed(test, 20), "food used at 20 max health, as in the game");
		equal(test, 19, foodUsed(test, 40), "food used at 40 max health");
		equal(test, 49, foodUsed(test, 100), "food used at 100 max health");
		equal(test, 99, foodUsed(test, 200), "food used at 200 max health");
		int most = foodUsed(test, 1024);
		expect(test, most == 511 || most == 512, "food used at 1024 max health, got " + most);
		test.succeed();
	}

	/** Every point of health costs 1.5 food whatever the maximum is. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void healingCostStaysAtManyHearts(final GameTestHelper test) {
		for (int maxHealth : new int[] {40, 100, 200, 400, 1024}) {
			ServerPlayer player = player(test, maxHealth);
			FoodData food = set(player, 1, maxHealth, maxHealth);
			for (int i = 0; i < 2000; i++) {
				food.tick(player);
			}

			equal(test, maxHealth, player.getHealth(), "fully healed at " + maxHealth);
			float cost = (2 * maxHealth - food.getFoodLevel() - food.getSaturationLevel()) / (maxHealth - 1);
			expect(test, cost > 1.4F && cost < 1.6F, "a point of health costs 1.5 food at " + maxHealth + ", got " + cost);
		}

		test.succeed();
	}

	/** The same 40 exhaustion, of which 4 always stays below the limit. */
	private static int foodUsed(final GameTestHelper test, final int maxHealth) {
		ServerPlayer player = player(test, maxHealth);
		FoodData food = set(player, maxHealth, maxHealth, 0);
		for (int i = 0; i < 40; i++) {
			player.causeFoodExhaustion(1);
			food.tick(player);
		}

		// Little time, because the food has to go as fast as the player gets hungry.
		for (int i = 0; i < 5; i++) {
			food.tick(player);
		}

		return maxHealth - food.getFoodLevel();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void healsFrom20Food(final GameTestHelper test) {
		equal(test, 2, healed(test, 40, 20, 0, 80), "slow healing at 20 of 40 food");
		equal(test, 0, healed(test, 40, 19, 0, 200), "no healing at 19 of 40 food");
		equal(test, 2, healed(test, 40, 30, 6, 10), "fast healing at 30 of 40 food");
		equal(test, 1, healed(test, 40, 30, 3, 10), "fast healing with half the saturation");
		equal(test, 1, healed(test, 20, 20, 6, 10), "fast healing at 20 of 20 food, as in the game");
		equal(test, 5, healed(test, 100, 20, 0, 80), "slow healing at 20 of 100 food");
		equal(test, 0, healed(test, 40, 19, 6, 200), "no fast healing at 19 of 40 food");
		equal(test, 1, healed(test, 20, 20, 0, 80), "slow healing at 20 of 20 food");
		equal(test, 0, healed(test, 20, 19, 0, 200), "no healing at 19 of 20 food, unlike the game");
		test.succeed();
	}

	private static float healed(final GameTestHelper test, final int maxHealth, final int food, final float saturation, final int ticks) {
		ServerPlayer player = player(test, maxHealth);
		FoodData data = set(player, 10, food, saturation);
		for (int i = 0; i < ticks; i++) {
			data.tick(player);
		}

		return player.getHealth() - 10;
	}

	/** One heal is more health than a small wound took, so only the part that was missing costs food. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void smallWoundsCostOnlyWhatHeals(final GameTestHelper test) {
		// Ten points of health x 1.5 food, minus the 4 exhaustion that stays.
		between(test, 14, 15, tenWounds(test, 100, 1, 0, 80), "food for ten slow heals of 1 at 100 max health");
		between(test, 14, 15, tenWounds(test, 100, 1, 100, 10), "food for ten fast heals of 1 at 100 max health");
		between(test, 29, 30, tenWounds(test, 100, 2, 100, 10), "food for ten fast heals of 2 at 100 max health");
		between(test, 44, 45, tenWounds(test, 100, 3, 100, 10), "food for ten fast heals of 3 at 100 max health");
		between(test, 74, 75, tenWounds(test, 100, 5, 100, 10), "food for ten full heals of 5 at 100 max health");
		between(test, 6, 7, tenWounds(test, 20, 0.5F, 20, 10), "food for ten heals of a half at 20 max health");
		test.succeed();
	}

	/** Food and saturation used while the player loses this much health ten times and gets it back each time. */
	private static float tenWounds(final GameTestHelper test, final int maxHealth, final float wound, final float saturation, final int ticks) {
		ServerPlayer player = player(test, maxHealth);
		FoodData food = set(player, maxHealth, maxHealth, saturation);
		for (int i = 0; i < 10; i++) {
			player.setHealth(maxHealth - wound);
			for (int j = 0; j < ticks; j++) {
				food.tick(player);
			}

			equal(test, maxHealth, player.getHealth(), "health after a heal at " + maxHealth + " max health");
		}

		for (int i = 0; i < 20; i++) {
			food.tick(player);
		}

		return maxHealth + saturation - food.getFoodLevel() - food.getSaturationLevel();
	}

	private static void between(final GameTestHelper test, final float least, final float most, final float actual, final String what) {
		expect(test, actual >= least && actual <= most, what + ", expected " + least + " to " + most + " and got " + actual);
	}

	/** Healing makes hungry too, at the same higher speed, but heals as much more. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void healingCostFollowsMaxHealth(final GameTestHelper test) {
		ServerPlayer player = player(test, 40);
		FoodData food = set(player, 10, 40, 0);
		for (int i = 0; i < 80 * 4 + 20; i++) {
			food.tick(player);
		}

		// 4 times x 6 exhaustion x 2 = 48, minus the 4 that stays: 11 food.
		equal(test, 18, player.getHealth(), "health after healing four times");
		equal(test, 40 - 11, food.getFoodLevel(), "food after healing four times at 40 max health");

		// At 20 max health one slow heal takes the food to 19, which stops the healing.
		player = player(test, 20);
		food = set(player, 10, 20, 0);
		for (int i = 0; i < 400; i++) {
			food.tick(player);
		}

		equal(test, 11, player.getHealth(), "health with 20 of 20 food and no saturation");
		equal(test, 19, food.getFoodLevel(), "food with 20 of 20 food and no saturation");
		test.succeed();
	}

	/** Changing armor must not make a player less hungry. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void changingMaxHealthKeepsSmallExhaustion(final GameTestHelper test) {
		ServerPlayer player = player(test, 20);
		FoodData food = set(player, 20, 20, 10);
		player.causeFoodExhaustion(3.9F);
		for (int time = 0; time < 5; time++) {
			player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
			player.doTick();
			player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
			player.doTick();
		}

		equal(test, 10, food.getSaturationLevel(), "saturation before the last bit of exhaustion");
		player.causeFoodExhaustion(0.2F);
		player.doTick();
		equal(test, 9, food.getSaturationLevel(), "saturation after it");
		test.succeed();
	}

	/** What is left of a lot of exhaustion must not empty the small food bar. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void losingMaxHealthLowersExhaustion(final GameTestHelper test) {
		ServerPlayer player = player(test, 200);
		FoodData food = set(player, 200, 200, 200);
		player.causeFoodExhaustion(16);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
		for (int tick = 0; tick < 40; tick++) {
			player.doTick();
		}

		equal(test, 20, food.getFoodLevel(), "food after losing 180 max health while exhausted");
		expect(test, food.getSaturationLevel() >= 16, "most saturation stays too, left " + food.getSaturationLevel());
		test.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void losingMaxHealthTakesFood(final GameTestHelper test) {
		ServerPlayer player = player(test, 40);
		FoodData food = set(player, 40, 38, 30);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
		player.doTick();
		equal(test, 20, food.getFoodLevel(), "food after losing max health");
		expect(test, food.getSaturationLevel() <= 20, "saturation fits too");
		test.succeed();
	}

	/** After joining, the health from armor is counted only during the first tick. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void armorHealthKeepsFoodAfterJoining(final GameTestHelper test) {
		ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
		AttributeModifier health = new AttributeModifier(ResourceLocation.parse("metabolism_boost_test:health"), 20, AttributeModifier.Operation.ADD_VALUE);
		chestplate.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.MAX_HEALTH, health, EquipmentSlotGroup.CHEST).build());
		ServerPlayer player = newPlayer(test);
		player.setItemSlot(EquipmentSlot.CHEST, chestplate);
		player.getFoodData().setFoodLevel(38);
		player.doTick();
		equal(test, 40, player.getMaxHealth(), "max health with the armor");
		equal(test, 38, player.getFoodData().getFoodLevel(), "food after the first tick");
		test.succeed();
	}

	/** The saturation effect feeds the player before the first tick has found the new maximum. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void effectsKeepFoodAfterJoining(final GameTestHelper test) {
		ServerPlayer player = newPlayer(test);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
		player.getFoodData().setFoodLevel(38);
		player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 100));
		player.doTick();
		equal(test, 38, player.getFoodData().getFoodLevel(), "food after the first tick with the saturation effect");
		player.doTick();
		equal(test, 39, player.getFoodData().getFoodLevel(), "food after the second tick with the saturation effect");
		test.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void returningFromTheEndKeepsFood(final GameTestHelper test) {
		ServerPlayer old = player(test, 40);
		set(old, 40, 38, 30);
		ServerPlayer player = newPlayer(test);
		player.restoreFrom(old, true);
		player.doTick();
		equal(test, 38, player.getFoodData().getFoodLevel(), "food after returning from the End");
		equal(test, 30, player.getFoodData().getSaturationLevel(), "saturation after returning from the End");
		test.succeed();
	}

	/** The difficulty is the same for all tests, so it is changed only within this one tick. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void peacefulFillsFoodAndSaturation(final GameTestHelper test) {
		Difficulty difficulty = test.getLevel().getDifficulty();
		test.getLevel().getServer().setDifficulty(Difficulty.PEACEFUL, true);
		try {
			ServerPlayer player = player(test, 40);
			FoodData food = set(player, 40, 30, 15);
			for (int i = 0; i < 600; i++) {
				player.tickCount++;
				player.doTick();
			}

			equal(test, 40, food.getFoodLevel(), "food in peaceful");
			equal(test, 40, food.getSaturationLevel(), "saturation in peaceful");
		} finally {
			test.getLevel().getServer().setDifficulty(difficulty, true);
		}

		test.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void fractionsOfHealthAreDropped(final GameTestHelper test) {
		ServerPlayer player = newPlayer(test);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(25.5);
		player.doTick();
		equal(test, 25, ((Appetite)player.getFoodData()).heartyAppetite$getMaxFood(), "max food at 25.5 max health");
		test.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void respawnStartsWith20Food(final GameTestHelper test) {
		ServerPlayer old = player(test, 40);
		set(old, 40, 5, 0);
		ServerPlayer player = newPlayer(test);
		player.restoreFrom(old, false);
		player.doTick();
		equal(test, 40, ((Appetite)player.getFoodData()).heartyAppetite$getMaxFood(), "max food after respawning");
		equal(test, 20, player.getFoodData().getFoodLevel(), "food after respawning");
		test.succeed();
	}

	private static ServerPlayer player(final GameTestHelper test, final int maxHealth) {
		ServerPlayer player = newPlayer(test);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
		player.setHealth(maxHealth);
		player.doTick();
		return player;
	}

	private static ServerPlayer newPlayer(final GameTestHelper test) {
		ServerPlayer player = new ServerPlayer(
			test.getLevel().getServer(), test.getLevel(), new GameProfile(UUID.randomUUID(), "test-mock-player"), ClientInformation.createDefault()
		);
		// A connection that only keeps the packets.
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(player.getGameProfile(), false);
		player.connection = new ServerGamePacketListenerImpl(test.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(test.absoluteVec(new Vec3(1.5, 2, 1.5)));
		return player;
	}

	private static FoodData set(final ServerPlayer player, final float health, final int food, final float saturation) {
		player.setHealth(health);
		player.getFoodData().setFoodLevel(food);
		player.getFoodData().setSaturation(saturation);
		return player.getFoodData();
	}

	private static void equal(final GameTestHelper test, final float expected, final float actual, final String what) {
		expect(test, Math.abs(expected - actual) < 0.001F, what + ", expected " + expected + " and got " + actual);
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String what) {
		if (!condition) {
			throw new GameTestAssertException("FAILED: " + what);
		}

		System.out.println("[hearty-appetite-test] ok: " + what);
	}
}
