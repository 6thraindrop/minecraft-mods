package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.client.MeterScreen;
import coppercircuits.client.RadioScreen;
import coppercircuits.radio.RadioBlock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

/** 무선 기기의 생김새와 채널 화면, 그리고 월드를 다시 열었을 때의 신호. */
public class RadioLookTest extends Stage {
	private static final BlockPos TRANSMITTER = at(4, 1, 6);
	/** 수신기에서 140칸 떨어져, 플레이어가 멀어지면 청크가 내려가는 송신기. */
	private static final BlockPos FAR = at(148, 1, 10);

	@Override
	public void runTest(final ClientGameTestContext context) {
		prepare(context);
		var save = this.first(context);
		// 월드를 닫았다 열어도 채널, 안테나, 신호가 그대로다
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				this.level = server.overworld();
				check(this.level.getBlockState(TRANSMITTER).getValue(RadioBlock.CHANNEL) == 137, "다시 연 뒤의 채널");
				check(strength(this.level, 13, 1, 6) == 14, "다시 연 뒤의 수신기 신호 " + strength(this.level, 13, 1, 6));
				check(!this.level.isLoaded(FAR), "먼 송신기의 청크를 불러오지 않음");
				check(strength(this.level, 9, 1, 10) == 2, "다시 연 뒤 불러오지 않은 송신기의 신호 " + strength(this.level, 9, 1, 10));
				this.set(Blocks.AIR, 2, 1, 6);
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> check(strength(server.overworld(), 13, 1, 6) == 0, "다시 연 뒤 송신기를 끈 신호"));
		}
	}

	private TestWorldSave first(final ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runOnServer(s -> {
				this.floor(s.overworld());
				this.build();
			});
			server.runCommand("gamemode survival @a");
			server.runCommand("clear @a");
			// 송신기의 채널을 화면에서 137로 바꾼다
			server.runCommand("tp @a 4.5 %s 8.5 180 30".formatted(FLOOR + 1));
			context.waitTicks(10);
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(client -> client.gui.screen() instanceof RadioScreen);
			context.getInput().releaseKey(options -> options.keyShift);
			context.waitTicks(2);
			context.getInput().typeChars("999");
			context.waitTicks(1);
			context.clickScreenButton("+1");
			context.clickScreenButton("-10");
			context.waitTicks(2);
			context.takeScreenshot("radio_screen");
			context.clickScreenButton("gui.done");
			context.waitTicks(5);
			server.runOnServer(s -> {
				int channel = this.level.getBlockState(TRANSMITTER).getValue(RadioBlock.CHANNEL);
				check(channel == 245, "화면에서 바꾼 채널 " + channel);
				this.tune(TRANSMITTER, 137);
			});
			context.waitTicks(10);
			server.runOnServer(s -> check(strength(this.level, 13, 1, 6) == 14, "8칸 떨어진 수신기 신호 " + strength(this.level, 13, 1, 6)));
			this.look(context, world, "radio_pair", 8.5, 5.5, 11.5, 180, 32);
			this.look(context, world, "radio_near", 4.9, 3, 9, 165, 25);
			this.look(context, world, "radio_receiver", 12.6, 3, 8.6, 165, 30);
			this.look(context, world, "radio_antennas", 22.5, 4, 10, 180, 12);
			server.runCommand("gamemode survival @a");
			server.runCommand("give @a useful_copper_easy_redstone:circuit_meter");
			server.runCommand("tp @a 12.5 %s 8.5 180 30".formatted(FLOOR + 1));
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitFor(client -> client.gui.screen() instanceof MeterScreen);
			context.waitTicks(3);
			context.takeScreenshot("radio_meter");
			context.setScreen(() -> null);
			for (String item : new String[] {"transmitter", "receiver", "antenna", "exposed_antenna", "weathered_antenna", "oxidized_antenna", "waxed_antenna"}) {
				server.runCommand("give @a useful_copper_easy_redstone:" + item);
			}

			context.waitTicks(5);
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(3);
			context.takeScreenshot("radio_items");
			context.setScreen(() -> null);
			this.unloaded(context, world);
			return world.getWorldSave();
		}
	}

	/** 불러오지 않은 청크의 송신기는 멈추기 직전의 신호를 계속 보낸다. */
	private void unloaded(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("forceload add 130 0 165 20");
		context.waitTicks(20);
		server.runOnServer(s -> {
			for (int x = 146; x <= 148; x++) {
				this.set(Blocks.STONE, x, 0, 10);
			}

			this.device(Content.TRANSMITTER, 148, 10, Direction.EAST);
			this.tune(FAR, 77);
			for (int y = 2; y <= 5; y++) {
				this.antenna(148, y, 10, WeatherState.UNAFFECTED);
			}

			this.wire(null, WeatherState.UNAFFECTED, 147, 1, 10, Direction.DOWN);
			this.link(147, 148, 10);
			this.set(Blocks.REDSTONE_BLOCK, 146, 1, 10);
		});
		context.waitTicks(10);
		server.runCommand("forceload remove all");
		for (int i = 0; i < 40 && server.computeOnServer(s -> this.level.isLoaded(FAR)); i++) {
			context.waitTicks(10);
		}

		server.runOnServer(s -> {
			check(!this.level.isLoaded(FAR), "먼 송신기의 청크가 내려감");
			// 청크가 내려간 뒤에 놓은 수신기도 받는다
			this.device(Content.RECEIVER, 8, 10, Direction.EAST);
			this.tune(at(8, 1, 10), 77);
			this.wire(null, WeatherState.UNAFFECTED, 9, 1, 10, Direction.DOWN);
			this.link(9, 8, 10);
		});
		context.waitTicks(10);
		server.runOnServer(s -> check(strength(this.level, 9, 1, 10) == 2, "불러오지 않은 송신기의 신호 " + strength(this.level, 9, 1, 10)));
	}

	private void tune(final BlockPos pos, final int channel) {
		this.level.setBlockAndUpdate(pos, this.level.getBlockState(pos).setValue(RadioBlock.CHANNEL, channel));
	}

	private void build() {
		// 안테나 두 개를 쌓아 켜 둔 송신기와, 8칸 떨어진 수신기
		this.device(Content.TRANSMITTER, 4, 6, Direction.EAST);
		this.antenna(4, 2, 6, WeatherState.UNAFFECTED);
		this.antenna(4, 3, 6, WeatherState.UNAFFECTED);
		this.wire(DyeColor.YELLOW, WeatherState.UNAFFECTED, 3, 1, 6, Direction.DOWN);
		this.link(3, 4, 6);
		this.set(Blocks.REDSTONE_BLOCK, 2, 1, 6);
		this.device(Content.RECEIVER, 12, 6, Direction.EAST);
		this.tune(at(12, 1, 6), 137);
		this.wire(DyeColor.LIGHT_BLUE, WeatherState.UNAFFECTED, 13, 1, 6, Direction.DOWN);
		this.wire(DyeColor.LIGHT_BLUE, WeatherState.UNAFFECTED, 14, 1, 6, Direction.DOWN);
		this.link(13, 12, 6);
		this.set(Blocks.REDSTONE_LAMP, 15, 1, 6);
		// 꺼진 기기와 산화 단계별 안테나
		int x = 18;
		for (WeatherState age : WeatherState.values()) {
			this.device(age.ordinal() % 2 == 0 ? Content.TRANSMITTER : Content.RECEIVER, x, 5, Direction.EAST);
			this.tune(at(x, 1, 5), new int[] {8, 42, 190, 255}[age.ordinal()]);
			this.device(Content.TRANSMITTER, x + 1, 3, Direction.EAST);
			this.antenna(x + 1, 2, 3, age);
			this.antenna(x + 1, 3, 3, age);
			x += 3;
		}
	}

	private void antenna(final int x, final int y, final int z, final WeatherState age) {
		Block block = Content.ANTENNAS.get(age);
		this.level.setBlockAndUpdate(at(x, y, z), block.defaultBlockState());
	}
}
