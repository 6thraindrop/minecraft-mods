package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.client.GateScreen;
import coppercircuits.device.Gate;
import coppercircuits.device.GateBlockEntity;
import coppercircuits.device.GateKind;
import coppercircuits.device.GateLink;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 소자의 생김새와 설정 화면. */
public class GateLookTest extends Stage {
	private static final BlockPos COUNTER = at(4, 1, 13);

	@Override
	public void runTest(final ClientGameTestContext context) {
		prepare(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("gamerule minecraft:send_command_feedback false");
			world.getServer().runOnServer(server -> {
				this.floor(server.overworld());
				this.build();
			});
			context.waitTicks(10);
			this.look(context, world, "gates_all", 9, 8, 13, 180, 55);
			this.look(context, world, "gate_plates_left", 4, 3.4, 6.4, 180, 55);
			this.look(context, world, "gate_plates_right", 12, 3.4, 6.4, 180, 55);
			this.look(context, world, "gate_blocks_left", 4, 4.4, 11.4, 180, 42);
			this.look(context, world, "gate_blocks_right", 13, 4.4, 11.4, 180, 42);
			this.look(context, world, "gate_walls", 21.5, 3.4, 6.5, 180, 15);
			this.settings(context, world);
			this.items(context, world);
		}
	}

	private void build() {
		// 앞줄은 꺼진 판, 다음 줄은 켜진 판, 그다음은 블록
		for (GateKind kind : GateKind.values()) {
			int x = 1 + kind.ordinal() * 3;
			this.gate(Content.GATE_PLATES.get(kind), x, 2, false);
			this.gate(Content.GATE_PLATES.get(kind), x, 4, true);
			this.gate(Content.GATE_CUBES.get(kind), x, 8, kind.ordinal() % 2 == 0);
		}

		// 벽과 천장에 붙은 판, 위를 보는 블록과 겉면에 이은 전선
		for (int x = 20; x <= 24; x++) {
			for (int y = 1; y <= 3; y++) {
				this.set(Blocks.STONE_BRICKS, x, y, 2);
			}
		}

		this.set(Blocks.STONE_BRICKS, 20, 4, 3);
		this.player.setYHeadRot(180);
		this.player.setXRot(-80);
		Bench.attach(this.player, new ItemStack(Content.GATE_PLATES.get(GateKind.AND)), at(21, 2, 3), Direction.NORTH);
		Bench.attach(this.player, new ItemStack(Content.GATE_PLATES.get(GateKind.TIMER)), at(20, 3, 3), Direction.UP);
		this.level.setBlockAndUpdate(at(23, 1, 4), Content.GATE_CUBES.get(GateKind.OR).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
		this.set(Blocks.REDSTONE_BLOCK, 23, 2, 3);
		this.wire(DyeColor.YELLOW, WeatherState.UNAFFECTED, 23, 2, 4, Direction.DOWN);
		this.use(at(23, 2, 4), false);
		this.use(at(23, 1, 4), false);

		// 설정 화면을 열어 볼 카운터와 래치
		this.device(Content.GATE_PLATES.get(GateKind.COUNTER), 4, 13, Direction.EAST);
		this.wire(DyeColor.BLUE, WeatherState.UNAFFECTED, 3, 1, 13, Direction.DOWN);
		this.wire(DyeColor.RED, WeatherState.UNAFFECTED, 4, 1, 12, Direction.DOWN);
		this.link(3, 4, 13);
		this.use(at(4, 1, 12), false);
		this.use(COUNTER, false);
	}

	/** 앞이 동쪽인 소자와, 앞에 이은 출력 전선. */
	private void gate(final Block block, final int x, final int z, final boolean on) {
		this.device(block, x, z, Direction.EAST);
		this.wire(null, WeatherState.UNAFFECTED, x + 1, 1, z, Direction.DOWN);
		this.link(x + 1, x, z);
		if (on) {
			this.level.setBlockAndUpdate(at(x, 1, z), this.level.getBlockState(at(x, 1, z)).setValue(BlockStateProperties.POWERED, true));
		}
	}

	private static GateBlockEntity counter(final MinecraftServer server) {
		return Gate.entity(server.overworld(), COUNTER);
	}

	/** 사람이 하듯 웅크리고 우클릭해 열고, 단추를 눌러 바꾼 값이 서버에 남는지 본다. */
	private void settings(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");
		server.runCommand("tp @a 4.5 %s 15.5 180 30".formatted(FLOOR + 1));
		context.waitTicks(10);
		this.open(context, "counter_screen");
		context.clickScreenButton("+10");
		context.clickScreenButton("-1");
		context.clickScreenButton("gui.useful_copper_easy_redstone.role.counter.first");
		context.clickScreenButton("gui.done");
		context.waitTicks(5);
		server.runOnServer(s -> {
			GateBlockEntity gate = counter(s);
			check(gate.setting() == 19, "화면에서 바꾼 횟수 " + gate.setting());
			check(gate.isSecond(new GateLink(Direction.WEST, Direction.DOWN)), "화면에서 바꾼 역할");
		});
		server.runOnServer(s -> {
			this.set(Blocks.AIR, 4, 1, 13);
			this.device(Content.GATE_PLATES.get(GateKind.TIMER), 4, 13, Direction.EAST);
		});
		this.open(context, "timer_screen");
		context.clickScreenButton("+0.1");
		context.clickScreenButton("gui.done");
		context.waitTicks(5);
		server.runOnServer(s -> check(counter(s).setting() == 22, "화면에서 바꾼 간격 " + counter(s).setting()));
		server.runOnServer(s -> {
			this.set(Blocks.AIR, 4, 1, 13);
			this.device(Content.GATE_PLATES.get(GateKind.LATCH), 4, 13, Direction.EAST);
			this.link(3, 4, 13);
			this.use(at(4, 1, 12), false);
			this.use(COUNTER, false);
		});
		this.open(context, "latch_screen");
		context.clickScreenButton("gui.done");
	}

	private void open(final ClientGameTestContext context, final String name) {
		context.waitTicks(5);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.gui.screen() instanceof GateScreen);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(3);
		context.takeScreenshot(name);
	}

	private void items(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (GateKind kind : GateKind.values()) {
			world.getServer().runCommand("give @a useful_copper_easy_redstone:" + kind.id + "_gate");
			world.getServer().runCommand("give @a useful_copper_easy_redstone:" + kind.id + "_gate_block");
		}

		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(3);
		context.takeScreenshot("gate_items");
		context.setScreen(() -> null);
	}
}
