package bountifulcrops.test;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.WaterCropBlock;
import bountifulcrops.irrigation.BountifulIrrigation;
import bountifulcrops.irrigation.SprinklerBlock;
import bountifulcrops.irrigation.ValveBlock;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** 급수 장치의 모양과 물 뿌리는 모습을 찍고, 작물이 얼마나 빨라지는지 잰다. */
final class IrrigationScreens {
	private static final int GROUND = -61;
	private static final int FIELDS = 4;
	private final ClientGameTestContext context;
	private final TestServerContext server;

	IrrigationScreens(final ClientGameTestContext context, final TestServerContext server) {
		this.context = context;
		this.server = server;
	}

	void run() {
		this.parts();
		this.network();
		this.wallAndCeiling();
		this.items();
		this.pumpLight();
		this.tanksAndPaddy();
		// irrigation-look이면 모양만 찍는다
		if (!String.valueOf(System.getenv("CROP_SCREENS")).contains("irrigation-look")) {
			this.floorField();
			this.growth();
		}
	}

	private void shoot(final String name, final double x, final double y, final double z, final int yaw, final int pitch) {
		this.server.runCommand("tp @a " + x + " " + y + " " + z + " " + yaw + " " + pitch);
		// 멀리 있던 장치는 다가간 뒤에야 움직인다. 물이 나와 땅에 떨어질 때까지 기다린다
		this.context.waitTicks(70);
		this.context.takeScreenshot(TestScreenshotOptions.of("9-irrigation-" + name).withSize(1280, 720).disableCounterPrefix());
	}

	private static BlockState sprinkler(final Block block, final Direction facing) {
		return block.defaultBlockState().setValue(SprinklerBlock.FACING, facing);
	}

	private static BlockState valve(final Direction.Axis axis, final boolean open) {
		return BountifulIrrigation.VALVE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis).setValue(ValveBlock.OPEN, open);
	}

	/** 플레이어가 놓을 때처럼 둘레와 이어진 파이프를 놓는다. */
	private static void pipe(final ServerLevel level, final BlockPos pos) {
		level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(BountifulIrrigation.PIPE.defaultBlockState(), level, pos));
	}

	/** 퍼 써도 다시 차오르는 2x2칸 웅덩이. */
	private static void pool(final ServerLevel level, final BlockPos corner) {
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(1, 0, 1))) {
			level.setBlockAndUpdate(pos.immutable(), Blocks.WATER.defaultBlockState());
		}
	}

	/** 물 한 칸이 든 뿌리. 물이 흘러나오지 않는다. */
	private static void tank(final ServerLevel level, final BlockPos pos) {
		level.setBlockAndUpdate(pos, Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
	}

	/** 물 없이 장치만 늘어놓는다. 왼쪽부터 여섯 방향 스프링클러, 밸브, 펌프와 재료별 스프링클러. */
	private void parts() {
		int z = 3000;
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos hub = new BlockPos(4, GROUND + 3, z);
			level.setBlockAndUpdate(hub, BountifulIrrigation.PIPE.defaultBlockState());
			for (Direction side : Direction.values()) {
				level.setBlockAndUpdate(hub.relative(side), sprinkler(BountifulIrrigation.COPPER_SPRINKLER, side));
			}
			// 밸브: 아래는 열림, 위는 막힘
			for (int row = 0; row < 2; row++) {
				for (Direction.Axis axis : Direction.Axis.values()) {
					BlockPos pos = new BlockPos(-axis.ordinal() * 4 + 0, GROUND + 2 + row * 3, z);
					level.setBlockAndUpdate(pos, valve(axis, row == 0));
					pipe(level, pos.relative(axis, 1));
					pipe(level, pos.relative(axis, -1));
				}
			}
			List<Block> tiers = List.of(BountifulIrrigation.COPPER_SPRINKLER, BountifulIrrigation.IRON_SPRINKLER, BountifulIrrigation.GOLDEN_SPRINKLER,
				BountifulIrrigation.DIAMOND_SPRINKLER, BountifulIrrigation.NETHERITE_SPRINKLER);
			level.setBlockAndUpdate(new BlockPos(3, GROUND + 1, z - 40), BountifulIrrigation.PUMP.defaultBlockState());
			for (int i = 0; i < tiers.size(); i++) {
				pipe(level, new BlockPos(2 - i, GROUND + 1, z - 40));
				level.setBlockAndUpdate(new BlockPos(2 - i, GROUND + 2, z - 40), sprinkler(tiers.get(i), Direction.UP));
			}
		});
		this.shoot("1-parts", -2, GROUND + 5, z - 13, 0, 10);
		this.shoot("2-parts-side", 9, GROUND + 6, z - 8, 45, 20);
		this.shoot("3-tiers", 0.5, GROUND + 3, z - 44.6, 0, 22);
	}

	/** 꺾이고 갈라지는 파이프, 열린 밸브와 막힌 밸브를 가까이에서 찍는다. */
	private void network() {
		int z = 3500;
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			int y = GROUND + 1;
			tank(level, new BlockPos(4, GROUND, z));
			level.setBlockAndUpdate(new BlockPos(4, y, z), BountifulIrrigation.PUMP.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(2, y, z), valve(Direction.Axis.X, true));
			level.setBlockAndUpdate(new BlockPos(-2, y + 1, z), valve(Direction.Axis.Y, false));
			for (BlockPos pos : List.of(new BlockPos(3, y, z), new BlockPos(1, y, z), new BlockPos(0, y, z), new BlockPos(-1, y, z), new BlockPos(-2, y, z),
				new BlockPos(0, y, z - 1), new BlockPos(0, y, z - 2), new BlockPos(1, y, z - 2), new BlockPos(-2, y + 2, z), new BlockPos(-3, y + 2, z))) {
				pipe(level, pos);
			}
			level.setBlockAndUpdate(new BlockPos(1, y + 1, z - 2), sprinkler(BountifulIrrigation.GOLDEN_SPRINKLER, Direction.UP));
			level.setBlockAndUpdate(new BlockPos(0, y + 1, z), sprinkler(BountifulIrrigation.COPPER_SPRINKLER, Direction.UP));
			level.setBlockAndUpdate(new BlockPos(-3, y + 1, z), sprinkler(BountifulIrrigation.IRON_SPRINKLER, Direction.DOWN));
		});
		this.shoot("network", 0.8, GROUND + 3.6, z - 7.5, 0, 20);
		this.shoot("network-side", 6.5, GROUND + 3.4, z - 4.5, 50, 22);
	}

	/** 연못의 펌프에서 땅속 파이프로 물을 보내, 가운데 바닥형 스프링클러가 마른 밭 9x9를 적신다. */
	private void floorField() {
		int z = 3100;
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -6; x <= 6; x++) {
				for (int k = -6; k <= 6; k++) {
					level.setBlock(new BlockPos(x, GROUND, z + k), Blocks.FARMLAND.defaultBlockState(), 2);
					if (Math.abs(x) + Math.abs(k) > 1 && k > -3) {
						level.setBlock(new BlockPos(x, GROUND + 1, z + k), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3), 2);
					}
				}
			}
		});
		this.shoot("4-field-dry", 0.5, GROUND + 9, z - 13, 0, 35);
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(new BlockPos(9, GROUND - 1, z), BountifulIrrigation.PUMP.defaultBlockState());
			pool(level, new BlockPos(9, GROUND, z));
			for (int x = 8; x >= 0; x--) {
				pipe(level, new BlockPos(x, GROUND - 1, z));
			}
			pipe(level, new BlockPos(0, GROUND, z));
			level.setBlockAndUpdate(new BlockPos(0, GROUND + 1, z), sprinkler(BountifulIrrigation.DIAMOND_SPRINKLER, Direction.UP));
		});
		this.shoot("5-field-wet", 0.5, GROUND + 9, z - 13, 0, 35);
		this.shoot("pool", 9.5, GROUND + 4, z - 4, 0, 40);
		this.shoot("6-field-close", 0.5, GROUND + 2.5, z - 6, 0, 10);
		int[] wet = this.server.computeOnServer(server -> {
			int[] count = new int[2];
			for (BlockPos pos : BlockPos.betweenClosed(-6, GROUND, z - 6, 6, GROUND, z + 6)) {
				BlockState state = server.overworld().getBlockState(pos);
				if (state.is(Blocks.FARMLAND) && state.getValue(FarmlandBlock.MOISTURE) == 7) {
					count[Math.abs(pos.getX()) <= 4 && Math.abs(pos.getZ() - z) <= 4 ? 0 : 1]++;
				}
			}
			return count;
		});
		boolean full = this.server.computeOnServer(server -> server.overworld().getFluidState(new BlockPos(9, GROUND, z)).isSource());
		System.out.println("IRRIGATION pool full after about 14 seconds: " + full);
		System.out.println("IRRIGATION wet inside " + wet[0] + " of 80, outside " + wet[1]);
	}

	/** 온실 천장에 매단 스프링클러와, 벽에서 앞으로 뿌리는 스프링클러. */
	private void wallAndCeiling() {
		int z = 3200;
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -3; x <= 3; x++) {
				for (int k = -3; k <= 3; k++) {
					level.setBlock(new BlockPos(x, GROUND, z + k), Blocks.FARMLAND.defaultBlockState(), 2);
					level.setBlock(new BlockPos(x, GROUND + 6, z + k), (x == 3 && k == 3 ? BountifulCore.GREENHOUSE : Blocks.GLASS).defaultBlockState(), 2);
				}
			}
			for (int x = 0; x <= 5; x++) {
				pipe(level, new BlockPos(x, GROUND + 5, z));
			}
			for (int y = 1; y <= 4; y++) {
				pipe(level, new BlockPos(5, GROUND + y, z));
			}
			level.setBlockAndUpdate(new BlockPos(5, GROUND, z), BountifulIrrigation.PUMP.defaultBlockState());
			pool(level, new BlockPos(6, GROUND, z));
			level.setBlockAndUpdate(new BlockPos(0, GROUND + 4, z), sprinkler(BountifulIrrigation.IRON_SPRINKLER, Direction.DOWN));
			// 벽형: 돌벽에서 남쪽으로
			for (int x = -20; x <= -12; x++) {
				for (int k = 0; k <= 7; k++) {
					level.setBlock(new BlockPos(x, GROUND, z + k), Blocks.FARMLAND.defaultBlockState(), 2);
				}
			}
			level.setBlockAndUpdate(new BlockPos(-16, GROUND + 1, z - 1), BountifulIrrigation.PUMP.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(-16, GROUND, z - 1), Blocks.WATER.defaultBlockState());
			pipe(level, new BlockPos(-16, GROUND + 2, z - 1));
			level.setBlockAndUpdate(new BlockPos(-16, GROUND + 2, z), sprinkler(BountifulIrrigation.IRON_SPRINKLER, Direction.SOUTH));
		});
		this.shoot("7-ceiling", -4, GROUND + 3.5, z - 9, -25, 8);
		this.shoot("8-wall", -11, GROUND + 4, z + 9, 145, 22);
	}

	/** 아이템 그림과 설명. */
	private void items() {
		this.server.runCommand("gamemode creative @a");
		List<Block> all = List.of(BountifulIrrigation.PUMP, BountifulIrrigation.PIPE, BountifulIrrigation.VALVE, BountifulIrrigation.COPPER_SPRINKLER,
			BountifulIrrigation.IRON_SPRINKLER, BountifulIrrigation.GOLDEN_SPRINKLER, BountifulIrrigation.DIAMOND_SPRINKLER, BountifulIrrigation.NETHERITE_SPRINKLER,
			BountifulIrrigation.TANK, BountifulIrrigation.INLET);
		this.server.runOnServer(server -> {
			SimpleContainer chest = new SimpleContainer(27);
			for (int i = 0; i < all.size(); i++) {
				chest.setItem(i, new ItemStack(all.get(i)));
			}
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inventory, player) -> ChestMenu.threeRows(id, inventory, chest), Component.literal("급수")));
		});
		this.context.waitTicks(5);
		this.context.getInput().setCursorPos(10, 10);
		this.context.waitTicks(3);
		this.context.takeScreenshot(TestScreenshotOptions.of("9-irrigation-icons").withSize(1280, 720).disableCounterPrefix());
		// 펌프, 밸브, 네더라이트 스프링클러 칸에 마우스를 올린다
		for (int slot : new int[] {0, 2, 7, 8}) {
			this.context.getInput().setCursorPos(282 + slot * 36, 124);
			this.context.waitTicks(3);
			this.context.takeScreenshot("9-irrigation-9-item-" + slot);
		}
		this.context.setScreen(() -> null);
		this.server.runCommand("gamemode spectator @a");
	}

	/** 왼쪽은 물에 닿은 펌프, 가운데는 물을 이어 받은 펌프, 오른쪽은 물이 없는 펌프. 낮과 밤에 찍는다. */
	private void pumpLight() {
		int z = 3400;
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockState pump = BountifulIrrigation.PUMP.defaultBlockState();
			tank(level, new BlockPos(3, GROUND, z));
			level.setBlockAndUpdate(new BlockPos(3, GROUND + 1, z), pump);
			level.setBlockAndUpdate(new BlockPos(0, GROUND + 1, z), pump);
			pipe(level, new BlockPos(2, GROUND + 1, z));
			pipe(level, new BlockPos(1, GROUND + 1, z));
			level.setBlockAndUpdate(new BlockPos(-3, GROUND + 1, z), pump);
		});
		this.shoot("pump-day", 0.5, GROUND + 3.2, z - 6, 0, 22);
		this.server.runCommand("time set 18000");
		this.shoot("pump-night", 0.5, GROUND + 3.2, z - 6, 0, 22);
		this.server.runCommand("time set 5000");
	}

	/** 탱크에 모은 물로 논을 채우고, 다 자란 물 작물과 덜 자란 물 작물을 심은 뒤 물을 뺀다. 빗물이 모이는 빠르기도 잰다. */
	private void tanksAndPaddy() {
		int z = 3600;
		BlockPos inlet = new BlockPos(0, GROUND, z + 3);
		BlockPos rainTank = new BlockPos(-6, GROUND + 1, z + 4);
		this.server.runCommand("tp @a 0.5 " + (GROUND + 6) + " " + (z - 7) + " 0 35");
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(-3, GROUND, z - 2, 3, GROUND, z + 2)) {
				level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
			}
			level.setBlockAndUpdate(inlet, BountifulIrrigation.INLET.defaultBlockState());
			level.setBlockAndUpdate(inlet.south(), BountifulIrrigation.PUMP.defaultBlockState());
			for (BlockPos pos : BlockPos.betweenClosed(0, GROUND + 1, z + 4, 1, GROUND + 2, z + 4)) {
				level.setBlockAndUpdate(pos.immutable(), BountifulIrrigation.TANK.defaultBlockState());
			}
			for (int i = 0; i < 300; i++) {
				BountifulIrrigation.TANK.defaultBlockState().useItemOn(new ItemStack(Items.WATER_BUCKET), level, server.getPlayerList().getPlayers().getFirst(),
					InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(inlet.south().above()), Direction.UP, inlet.south().above(), false));
			}
			server.getPlayerList().getPlayers().getFirst().getInventory().clearContent();
			level.setBlockAndUpdate(rainTank, BountifulIrrigation.TANK.defaultBlockState());
		});
		this.shoot("paddy-filling", 0.5, GROUND + 5, z - 6, 0, 35);
		this.context.waitTicks(160);
		this.server.runOnServer(server -> {
			int x = -3;
			for (Block block : BuiltInRegistries.BLOCK) {
				if (block instanceof WaterCropBlock crop) {
					BooleanProperty shallow = (BooleanProperty)crop.getStateDefinition().getProperty("shallow");
					for (int k = -2; k <= 2; k++) {
						server.overworld().setBlockAndUpdate(new BlockPos(x, GROUND, z + k), crop.getStateForAge(k < 0 ? 7 : 3).setValue(shallow, true));
					}
					x++;
				}
			}
		});
		this.shoot("paddy-planted", 0.5, GROUND + 5, z - 6, 0, 35);
		this.server.runOnServer(server -> server.overworld().setBlockAndUpdate(inlet, server.overworld().getBlockState(inlet).setValue(BlockStateProperties.OPEN, false)));
		this.shoot("paddy-drained", 0.5, GROUND + 5, z - 6, 0, 35);
		this.shoot("paddy-close", -0.5, GROUND + 2, z - 5, 0, 25);
		if (String.valueOf(System.getenv("CROP_SCREENS")).contains("irrigation-look")) {
			return;
		}
		this.server.runCommand("weather rain");
		this.context.waitTicks(1100);
		int signal = this.server.computeOnServer(server -> server.overworld().getBlockState(rainTank).getAnalogOutputSignal(server.overworld(), rainTank, Direction.NORTH));
		System.out.println("IRRIGATION rain tank signal after 55 seconds: " + signal + " (10 of 120 blocks is 2)");
		this.shoot("rain", -5.5, GROUND + 3, z - 1, 0, 20);
		this.server.runCommand("weather clear");
	}

	/** 물길 밭과 두 가지 스프링클러 밭을 같은 모양으로 두고, 같은 시간 동안 자란 단계의 합을 견준다. */
	private void growth() {
		int z = 3300;
		this.server.runCommand("tp @a 0 -50 " + (z + 14) + " 0 30");
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int field = 0; field < 3 * FIELDS; field++) {
				BlockPos center = center(field, z);
				plant(level, center);
				if (field % 3 == 0) {
					level.setBlockAndUpdate(center, Blocks.WATER.defaultBlockState());
				} else {
					level.setBlockAndUpdate(center, BountifulIrrigation.PIPE.defaultBlockState());
					// 밭보다 낮은 물은 밭을 적시지 않으므로 스프링클러의 물만 닿는다
					level.setBlockAndUpdate(center.below(), BountifulIrrigation.PUMP.defaultBlockState());
					for (Direction side : Direction.Plane.HORIZONTAL) {
						tank(level, center.below().relative(side));
					}
					level.setBlockAndUpdate(center.above(), sprinkler(field % 3 == 1 ? BountifulIrrigation.DIAMOND_SPRINKLER : BountifulIrrigation.NETHERITE_SPRINKLER, Direction.UP));
				}
			}
		});
		this.context.waitTicks(60);
		this.server.runOnServer(server -> {
			for (int field = 0; field < 3 * FIELDS; field++) {
				plant(server.overworld(), center(field, z));
			}
		});
		this.server.runCommand("gamerule minecraft:random_tick_speed 300");
		this.context.waitTicks(240);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
		int[] grown = this.server.computeOnServer(server -> {
			int[] sum = new int[3];
			for (int field = 0; field < 3 * FIELDS; field++) {
				BlockPos center = center(field, z);
				for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, 1, -4), center.offset(4, 1, 4))) {
					BlockState state = server.overworld().getBlockState(pos);
					sum[field % 3] += state.is(Blocks.WHEAT) ? state.getValue(CropBlock.AGE) : 0;
				}
			}
			return sum;
		});
		System.out.println("IRRIGATION growth: water " + grown[0] + ", diamond " + (float)grown[1] / grown[0] + ", netherite " + (float)grown[2] / grown[0] + ", crops each " + FIELDS * 80);
	}

	private static BlockPos center(final int field, final int z) {
		return new BlockPos((field % 4) * 14 - 21, GROUND, z + (field / 4) * 14);
	}

	private static void plant(final ServerLevel level, final BlockPos center) {
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, 0, -4), center.offset(4, 0, 4))) {
			if (!pos.equals(center)) {
				level.setBlock(pos.immutable(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
				level.setBlock(pos.above(), Blocks.WHEAT.defaultBlockState(), 2);
			}
		}
	}
}
