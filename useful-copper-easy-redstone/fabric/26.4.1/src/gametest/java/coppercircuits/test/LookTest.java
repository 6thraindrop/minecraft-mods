package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.wire.CopperWireBlockEntity;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

/** 실제 게임 화면에서 전선의 생김새를 찍고, 다시 불러온 세계에서도 신호가 맞는지 본다. */
public class LookTest extends Stage {
	@Override
	public void runTest(final ClientGameTestContext context) {
		prepare(context);
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("gamerule minecraft:send_command_feedback false");
			world.getServer().runOnServer(server -> this.build(server.overworld()));
			this.playByHand(context, world);
			this.items(context, world);
			this.look(context, world, "wires_overview", 7.5, 8, 11, 180, 50);
			this.look(context, world, "wires_close", 3.5, 3.4, 4.8, 180, 50);
			this.look(context, world, "coats_close", 11.5, 3.4, 5.6, 180, 50);
			this.look(context, world, "corners", 5, 4.6, 14, 150, 25);
			this.look(context, world, "outside_corner", 9.6, 3.8, 12.8, 150, 45);
			this.look(context, world, "devices", 13.5, 3.9, 11.6, 180, 58);
			this.look(context, world, "all_coats", 27, 8, 6.5, 180, 55);
			save = world.getWorldSave();
		}

		try (TestSingleplayerContext world = save.open()) {
			this.look(context, world, "after_reload", 7.5, 8, 11, 180, 50);
			world.getServer().runOnServer(server -> {
				ServerLevel overworld = server.overworld();
				check(strength(overworld, 5, 1, 1) == 14, "다시 불러온 전선의 세기");
				overworld.setBlockAndUpdate(at(0, 1, 1), Blocks.AIR.defaultBlockState());
				check(strength(overworld, 5, 1, 1) == 0, "다시 불러온 뒤 끈 전선");
				overworld.setBlockAndUpdate(at(0, 1, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				check(client.level.getBlockEntity(at(5, 1, 1)) instanceof CopperWireBlockEntity wire && wire.strand(Direction.DOWN).strength() == 14, "화면 쪽 전선의 세기");
			});
		}

	}

	/** 사람이 하듯 직접 놓고, 두 면 중 하나만 부순다. 화면 쪽에도 같은 모습이 남아야 한다. */
	private void playByHand(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");
		server.runCommand("give @a useful_copper_easy_redstone:cyan_copper_wire 5");
		server.runOnServer(s -> this.set(Blocks.STONE, 4, 1, 14));
		server.runCommand("tp @a 4.5 %s 17.2 180 48".formatted(FLOOR + 1));
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(6);
		server.runCommand("tp @a 4.5 %s 17.2 180 23".formatted(FLOOR + 1));
		context.waitTicks(6);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(6);
		BlockPos spot = at(4, 1, 15);
		server.runOnServer(s -> {
			check(WireNetwork.strandAt(this.level, spot, Direction.DOWN) != null, "손으로 놓은 바닥 전선");
			check(WireNetwork.strandAt(this.level, spot, Direction.NORTH) != null, "손으로 놓은 벽 전선");
			check(s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == 3, "쓴 전선 수");
		});
		context.takeScreenshot("placed_by_hand");
		context.getInput().pressKey(options -> options.keyAttack);
		context.waitTicks(10);
		server.runOnServer(s -> check(WireNetwork.strandAt(this.level, spot, Direction.NORTH) == null, "손으로 부순 벽 전선"));
		context.runOnClient(client -> {
			Strand floor = WireNetwork.strandAt(client.level, spot, Direction.DOWN);
			check(floor != null && floor.coat() == DyeColor.CYAN, "화면에 남은 바닥 전선");
			check(WireNetwork.strandAt(client.level, spot, Direction.NORTH) == null, "화면에서 사라진 벽 전선");
		});
	}

	private void items(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("clear @a");
		String id = "useful_copper_easy_redstone:";
		for (String age : new String[] {"", "[" + id + "oxidation=exposed]", "[" + id + "oxidation=weathered]", "[" + id + "oxidation=oxidized]"}) {
			server.runCommand("give @a " + id + "copper_wire" + age + " 12");
		}

		server.runCommand("give @a " + id + "terminal");
		server.runCommand("give @a " + id + "copper_repeater");
		for (DyeColor color : DyeColor.values()) {
			server.runCommand("give @a " + id + color.getName() + "_copper_wire 8");
		}

		server.runCommand("give @a " + id + "red_copper_wire[" + id + "oxidation=oxidized," + id + "waxed=true]");
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(3);
		context.takeScreenshot("items");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			ItemStack stack = client.player.getInventory().getItem(1);
			check(stack.getHoverName().getString().equals("약간 녹슨 구리 전선"), "녹슨 전선의 이름 " + stack.getHoverName().getString());
		});
	}

	private void build(final ServerLevel overworld) {
		this.floor(overworld);
		// 녹슨 단계마다 한 줄씩. 켜진 줄과 꺼진 줄이 번갈아 온다.
		for (WeatherState age : WeatherState.values()) {
			int z = 1 + age.ordinal();
			this.set(age.ordinal() % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.COPPER_BLOCK.weathering().unaffected(), 0, 1, z * 2 - 1);
			for (int x = 1; x <= 6; x++) {
				this.wire(null, age, x, 1, z * 2 - 1, Direction.DOWN);
			}
		}

		this.wire(null, WeatherState.UNAFFECTED, 3, 1, 2, Direction.DOWN);
		this.wire(null, WeatherState.WEATHERED, 4, 1, 6, Direction.DOWN);
		// 피복 전선 네 줄
		DyeColor[] coats = {DyeColor.RED, DyeColor.YELLOW, DyeColor.LIGHT_BLUE, DyeColor.WHITE};
		for (int row = 0; row < coats.length; row++) {
			int z = row + 1;
			this.set(row % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.STONE, 8, 1, z);
			for (int x = 9; x <= 13; x++) {
				this.wire(coats[row], WeatherState.UNAFFECTED, x, 1, z, Direction.DOWN);
			}
		}

		this.set(Blocks.REDSTONE_LAMP, 14, 1, 1);
		this.set(Blocks.REDSTONE_LAMP, 14, 1, 2);
		// 벽과 천장을 타는 전선
		for (int y = 1; y <= 4; y++) {
			for (int x = 0; x <= 5; x++) {
				this.set(Blocks.STONE_BRICKS, x, y, 9);
			}
		}

		this.set(Blocks.REDSTONE_BLOCK, 1, 1, 12);
		for (DyeColor coat : new DyeColor[] {null, DyeColor.ORANGE}) {
			int x = coat == null ? 1 : 3;
			this.wire(coat, WeatherState.UNAFFECTED, x, 1, 11, Direction.DOWN);
			this.wire(coat, WeatherState.UNAFFECTED, x, 1, 10, Direction.DOWN);
			this.wire(coat, WeatherState.UNAFFECTED, x, 1, 10, Direction.NORTH);
			this.wire(coat, WeatherState.UNAFFECTED, x, 2, 10, Direction.NORTH);
			this.wire(coat, WeatherState.UNAFFECTED, x, 3, 10, Direction.NORTH);
			this.wire(coat, WeatherState.UNAFFECTED, x, 4, 10, Direction.NORTH);
			this.wire(coat, WeatherState.UNAFFECTED, x, 5, 9, Direction.DOWN);
		}

		// 블록의 바깥 모서리를 도는 전선
		for (int x = 7; x <= 8; x++) {
			this.set(Blocks.STONE_BRICKS, x, 1, 10);
			this.set(Blocks.STONE_BRICKS, x, 1, 9);
		}

		this.set(Blocks.REDSTONE_BLOCK, 7, 1, 12);
		for (DyeColor coat : new DyeColor[] {null, DyeColor.GREEN}) {
			int x = coat == null ? 7 : 8;
			this.wire(coat, WeatherState.UNAFFECTED, x, 1, 11, Direction.DOWN);
			this.wire(coat, WeatherState.UNAFFECTED, x, 1, 11, Direction.NORTH);
			this.wire(coat, WeatherState.UNAFFECTED, x, 2, 10, Direction.DOWN);
			this.wire(coat, WeatherState.UNAFFECTED, x, 2, 9, Direction.DOWN);
		}

		// 가루, 입력 단자, 전선, 구리 중계기, 전선, 출력 단자, 가루
		for (int z = 9; z <= 11; z += 2) {
			DyeColor coat = z == 9 ? null : DyeColor.LIME;
			this.set(z == 9 ? Blocks.REDSTONE_BLOCK : Blocks.STONE, 9, 1, z);
			this.set(Blocks.REDSTONE_WIRE, 10, 1, z);
			this.device(Content.TERMINAL, 11, z, Direction.EAST);
			this.wire(coat, WeatherState.UNAFFECTED, 12, 1, z, Direction.DOWN);
			this.device(Content.REPEATER, 13, z, Direction.EAST);
			this.wire(coat, WeatherState.UNAFFECTED, 14, 1, z, Direction.DOWN);
			this.device(Content.TERMINAL, 15, z, Direction.WEST);
			this.set(Blocks.REDSTONE_WIRE, 16, 1, z);
			this.use(at(15, 1, z), true);
			this.link(12, 11, z);
			this.link(12, 13, z);
			this.link(14, 13, z);
			this.link(14, 15, z);
		}

		// 열여섯 색, 아래쪽 여덟 색은 켜짐
		for (DyeColor coat : DyeColor.values()) {
			int x = 19 + coat.getId() % 8 * 2 - 3;
			int z = coat.getId() < 8 ? -2 : 1;
			this.wire(coat, WeatherState.UNAFFECTED, x + 3, 1, z, Direction.DOWN);
			this.wire(coat, WeatherState.UNAFFECTED, x + 3, 1, z + 1, Direction.DOWN);
			if (z == 1) {
				this.set(Blocks.REDSTONE_BLOCK, x + 3, 1, 3);
			}
		}
	}
}
