package heartyappetite.test;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.server.level.ServerPlayer;

/** Eats for real above 20 food and takes pictures of the food on the screen. */
public class AppetiteScreens implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		if (Boolean.getBoolean("metabolism_boost.screens")) {
			ScreenTest.run(this::test);
		}
	}

	private void test(final ScreenTest context) {
		context.openWorld(false);
		context.runCommand("gamemode survival @a");
		context.runCommand("gamerule doMobSpawning false");
		context.runCommand("gamerule announceAdvancements false");
		context.runCommand("gamerule sendCommandFeedback false");
		this.shoot(context, "1-health-20-food-20", 20, 20);
		this.shoot(context, "2-health-40-food-20", 40, 20);
		this.shoot(context, "3-health-40-food-30", 40, 30);
		this.shoot(context, "4-health-40-food-40", 40, 40);
		this.shoot(context, "5-health-100-food-55", 100, 55);

		this.shoot(context, "6-before-eating", 40, 20);
		context.runCommand("item replace entity @p weapon.mainhand with minecraft:cooked_beef 5");
		context.waitTicks(10);
		context.runOnClient(client -> client.options.keyUse.setDown(true));
		context.waitTicks(45);
		context.runOnClient(client -> client.options.keyUse.setDown(false));
		context.waitTicks(10);
		int food = context.computeOnClient(client -> client.player.getFoodData().getFoodLevel());
		if (food != 28) {
			throw new AssertionError("FAILED: a steak at 20 of 40 food should make 28, got " + food);
		}

		context.takeScreenshot("7-after-eating");
		System.out.println("[hearty-appetite-test] ok: a steak at 20 of 40 food makes 28");
		context.closeWorld();
	}

	private void shoot(final ScreenTest context, final String name, final int maxHealth, final int food) {
		context.runCommand("attribute @p minecraft:generic.max_health base set " + maxHealth);
		context.waitTicks(3);
		context.runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			player.setHealth(maxHealth);
			player.getFoodData().setFoodLevel(food);
			player.getFoodData().setSaturation(5);
		});
		context.waitTicks(40);
		context.takeScreenshot(name);
	}
}
