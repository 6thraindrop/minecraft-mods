package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.client.Highlight;
import coppercircuits.client.MeterScreen;
import com.mojang.blaze3d.platform.InputConstants;
import coppercircuits.device.GateKind;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

/** 회로 측정기의 정보 창과, 벽 너머로 빛나는 표시. */
public class MeterLookTest extends Stage {
	@Override
	public void runTest(final ClientGameTestContext context) {
		prepare(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runOnServer(s -> {
				this.floor(s.overworld());
				this.build();
			});
			server.runCommand("gamemode survival @a");
			server.runCommand("clear @a");
			server.runCommand("give @a useful_copper_easy_redstone:circuit_meter");
			// AND 소자를 재고, 목록에서 끊긴 전선을 누른다
			this.measure(context, world, 8.5, 9.6, "meter_gate");
			context.getInput().setCursorPos(427, 160);
			context.waitTicks(3);
			context.takeScreenshot("meter_details");
			this.click(context, 427, 160);
			context.waitTicks(3);
			context.runOnClient(client -> check(Highlight.count() > 0, "빛나는 칸"));
			this.look(context, world, "meter_glow_broken", 6.5, 4, 10, 180, 50);
			// 벽 뒤에서도 보이는지 본다
			this.look(context, world, "meter_glow_through_wall", 8.5, 2, 1.5, 0, 0);
			context.waitTicks(200);
			context.runOnClient(client -> check(Highlight.count() == 0, "10초 뒤 사라진 표시"));
			server.runCommand("gamemode survival @a");
			this.measure(context, world, 11.5, 9.6, "meter_wire");
			context.setScreen(() -> null);
			// 신호가 나오는 쪽을 누르면 센 곳부터 약한 곳까지 색이 달라진다
			this.measure(context, world, 3.5, 9.6, "meter_strong");
			this.click(context, 427, 160);
			this.look(context, world, "meter_glow_strength", 4.5, 5, 11, 180, 50);
			server.runCommand("gamemode survival @a");
			this.measure(context, world, 11.5, 9.6, "meter_device");
			this.click(context, 427, 310);
			this.look(context, world, "meter_glow_device", 11.5, 3, 10, 180, 45);
			context.setScreen(() -> null);
		}
	}

	private void measure(final ClientGameTestContext context, final TestSingleplayerContext world, final double x, final double z, final String name) {
		world.getServer().runCommand("tp @a %s %s %s 180 38".formatted(x, FLOOR + 1, z));
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.gui.screen() instanceof MeterScreen);
		context.waitTicks(3);
		context.takeScreenshot(name);
	}

	private void click(final ClientGameTestContext context, final double x, final double y) {
		context.getInput().setCursorPos(x, y);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitFor(client -> client.gui.screen() == null);
	}

	/** 산화된 빨간 줄은 신호가 끊긴 채 AND에 닿고, 노란 줄은 켜져 있다. 앞에는 벽이 있다. */
	private void build() {
		this.device(Content.GATE_PLATES.get(GateKind.AND), 8, 7, Direction.EAST);
		this.set(Blocks.REDSTONE_BLOCK, 0, 1, 5);
		for (int x = 1; x <= 7; x++) {
			this.wire(null, WeatherState.OXIDIZED, x, 1, 5, Direction.DOWN);
		}

		for (int z = 6; z <= 7; z++) {
			this.wire(null, WeatherState.OXIDIZED, 7, 1, z, Direction.DOWN);
		}

		// 돌아가는 길을 더해 AND 가까이에서 신호가 0이 되게 한다
		this.set(Blocks.AIR, 4, 1, 5);
		for (int z = 6; z <= 9; z++) {
			this.wire(null, WeatherState.OXIDIZED, 3, 1, z, Direction.DOWN);
			this.wire(null, WeatherState.OXIDIZED, 5, 1, z, Direction.DOWN);
		}

		this.wire(null, WeatherState.OXIDIZED, 4, 1, 9, Direction.DOWN);
		this.link(7, 8, 7);
		this.wire(DyeColor.YELLOW, WeatherState.UNAFFECTED, 8, 1, 8, Direction.DOWN);
		this.set(Blocks.REDSTONE_BLOCK, 8, 0, 8);
		this.use(at(8, 1, 8), false);
		this.use(at(8, 1, 7), false);
		for (int x = 9; x <= 12; x++) {
			this.wire(DyeColor.LIGHT_BLUE, WeatherState.UNAFFECTED, x, 1, 7, Direction.DOWN);
		}

		this.link(9, 8, 7);
		this.device(Content.GATE_PLATES.get(GateKind.COUNTER), 13, 7, Direction.EAST);
		this.link(12, 13, 7);
		for (int x = 4; x <= 13; x++) {
			for (int y = 1; y <= 3; y++) {
				this.set(Blocks.STONE_BRICKS, x, y, 4);
			}
		}
	}
}
