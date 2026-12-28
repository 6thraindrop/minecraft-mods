package heartyappetite.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/** Eats for real above 20 food and takes pictures of the food on the screen. */
public class AppetiteClientTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("gamerule minecraft:spawn_mobs false");
			server.runCommand("gamerule minecraft:show_advancement_messages false");
			server.runCommand("gamerule minecraft:send_command_feedback false");
			this.shoot(context, server, "1-health-20-food-20", 20, 20);
			this.shoot(context, server, "2-health-40-food-20", 40, 20);
			this.shoot(context, server, "3-health-40-food-30", 40, 30);
			this.shoot(context, server, "4-health-40-food-40", 40, 40);
			this.shoot(context, server, "5-health-100-food-55", 100, 55);

			this.shoot(context, server, "6-before-eating", 40, 20);
			server.runCommand("item replace entity @p weapon.mainhand with minecraft:cooked_beef 5");
			context.waitTicks(10);
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
			context.waitTicks(10);
			int food = context.computeOnClient(client -> client.player.getFoodData().getFoodLevel());
			if (food != 28) {
				throw new AssertionError("FAILED: a steak at 20 of 40 food should make 28, got " + food);
			}

			context.takeScreenshot("7-after-eating");
			System.out.println("[hearty-appetite-test] ok: a steak at 20 of 40 food makes 28");
		}
	}

	private void shoot(final ClientGameTestContext context, final TestServerContext server, final String name, final int maxHealth, final int food) {
		server.runCommand("attribute @p minecraft:max_health base set " + maxHealth);
		context.waitTicks(3);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.setHealth(maxHealth);
			player.getFoodData().setFoodLevel(food);
			player.getFoodData().setSaturation(5);
		});
		context.waitTicks(40);
		context.takeScreenshot(name);
	}
}
