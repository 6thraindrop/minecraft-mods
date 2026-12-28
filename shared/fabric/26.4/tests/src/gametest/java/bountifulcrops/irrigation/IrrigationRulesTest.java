package bountifulcrops.irrigation;

import bountifulcrops.test.OurMods;
import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.Growing;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 펌프, 파이프, 밸브, 스프링클러의 규칙을 확인한다. */
public class IrrigationRulesTest {
	/** 펌프가 물을 보내거나 스프링클러가 멈출 때까지 넉넉한 시간. */
	private static final int SETTLE = 35;
	private static final BlockPos PUMP = new BlockPos(0, 1, 3);
	/** 물 한 칸이 든 뿌리. 꽉 찬 블록이라 물이 흘러나오지 않고, 다시 차오르지도 않는다. */
	private static final BlockState WATER_TANK = Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);

	// ---- 물 보내기 ----

	@GameTest(maxTicks = 200)
	public void waterKeepsFarmlandWetUntilPumpIsGone(final GameTestHelper test) {
		BlockPos sprinkler = line(test, BountifulIrrigation.PIPE.defaultBlockState());
		BlockPos crop = new BlockPos(5, 2, 5);
		test.setBlock(crop.below(), Blocks.FARMLAND);
		test.setBlock(crop, Blocks.WHEAT);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, sprinkler, true);
			expect(test, moisture(test, crop.below()) == 7, "물이 나오면 밭이 바로 젖어야 한다");
			dry(test, crop.below());
			expect(test, moisture(test, crop.below()) == 7, "물이 나오는 동안에는 밭이 마르지 않아야 한다");
			test.setBlock(PUMP, Blocks.AIR);
		});
		test.runAfterDelay(2 * SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			dry(test, crop.below());
			expect(test, moisture(test, crop.below()) == 0, "펌프를 없애면 밭이 말라야 한다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void pumpNeedsStillWater(final GameTestHelper test) {
		BlockPos sprinkler = line(test, BountifulIrrigation.PIPE.defaultBlockState());
		test.setBlock(PUMP.below(), Blocks.STONE);
		// 펌프에 스민 물은 닿은 물이 아니고, 언 물은 물이 아니다
		test.setBlock(PUMP, BountifulIrrigation.PUMP.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		test.setBlock(PUMP.above(), Blocks.ICE);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			expectPumping(test, PUMP, false);
			// 흐르는 물은 고인 물이 아니다
			test.setBlock(PUMP.above(), Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 7), 2);
		});
		// 흐르는 물이 마르기 전에 펌프가 한 번은 살피도록 물을 붙들어 둔다
		test.onEachTick(() -> {
			if (test.getTick() > SETTLE && test.getTick() < 2 * SETTLE) {
				test.setBlock(PUMP.above(), Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 7), 2);
			}
		});
		test.runAfterDelay(2 * SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			expectPumping(test, PUMP, false);
			test.setBlock(PUMP.above(), Blocks.AIR);
			test.setBlock(PUMP.below(), WATER_TANK);
		});
		test.runAfterDelay(3 * SETTLE, () -> {
			expectSpraying(test, sprinkler, true);
			expectPumping(test, PUMP, true);
			test.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void pumpUsesUpWater(final GameTestHelper test) {
		BlockPos sprinkler = line(test, BountifulIrrigation.PIPE.defaultBlockState());
		test.runAfterDelay(PumpBlockEntity.WATER_LASTS - PumpBlockEntity.INTERVAL, () -> {
			expect(test, hasWater(test, PUMP.below()), "물 한 칸은 정한 시간 동안 남아 있어야 한다");
			expectSpraying(test, sprinkler, true);
		});
		test.runAfterDelay(PumpBlockEntity.WATER_LASTS + 2 * SETTLE, () -> {
			expect(test, !hasWater(test, PUMP.below()), "다 쓴 물은 없어져야 한다");
			expectSpraying(test, sprinkler, false);
			expectPumping(test, PUMP, false);
			test.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void closedValveSavesWater(final GameTestHelper test) {
		line(test, BountifulIrrigation.VALVE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X).setValue(ValveBlock.OPEN, false));
		test.runAfterDelay(PumpBlockEntity.WATER_LASTS + 2 * SETTLE, () -> {
			expect(test, hasWater(test, PUMP.below()), "물이 나오는 스프링클러가 없으면 물을 쓰지 않아야 한다");
			expectPumping(test, PUMP, true);
			test.succeed();
		});
	}

	/** 2x2칸 웅덩이는 물을 퍼 써도 다시 차올라, 스프링클러가 한 번도 멈추지 않는다. */
	@GameTest(maxTicks = 800)
	public void poolRefillsWhilePumping(final GameTestHelper test) {
		BlockPos pump = new BlockPos(3, 1, 3);
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 2, 3, 1, 5)) {
			test.setBlock(pos.immutable(), Blocks.STONE);
		}
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 3, 2, 1, 4)) {
			test.setBlock(pos.immutable(), Blocks.WATER);
		}
		test.setBlock(pump, BountifulIrrigation.PUMP);
		test.setBlock(pump.east(), BountifulIrrigation.PIPE);
		BlockPos sprinkler = pump.east().above();
		test.setBlock(sprinkler, BountifulIrrigation.COPPER_SPRINKLER);
		int[] drawn = new int[1];
		boolean[] full = {true};
		test.onEachTick(() -> {
			boolean water = hasWater(test, pump.west());
			drawn[0] += full[0] && !water ? 1 : 0;
			full[0] = water;
			if (test.getTick() > SETTLE) {
				expectSpraying(test, sprinkler, true);
			}
		});
		test.runAfterDelay(3 * PumpBlockEntity.WATER_LASTS + SETTLE, () -> {
			expect(test, drawn[0] == 3, "물을 세 번 퍼 써야 하는데 " + drawn[0] + "번");
			expect(test, hasWater(test, pump.west()), "퍼 쓴 자리에 물이 다시 차올라야 한다");
			test.succeed();
		});
	}

	/** 물 작물처럼 물에서 자라는 것은 퍼내면 없어지므로 그 칸의 물은 쓰지 않는다. */
	@GameTest(maxTicks = 100)
	public void pumpLeavesWaterPlantsAlone(final GameTestHelper test) {
		line(test, BountifulIrrigation.PIPE.defaultBlockState());
		test.setBlock(PUMP.below(), Blocks.KELP_PLANT);
		test.runAfterDelay(PumpBlockEntity.INTERVAL + 5, () -> {
			expect(test, hasWater(test, PUMP.below()), "해초의 물이 남아 있어야 한다");
			expectPumping(test, PUMP, false);
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void pumpReachesThirtyTwoPipes(final GameTestHelper test) {
		snake(test, PumpBlockEntity.REACH);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, snakePath().get(PumpBlockEntity.REACH + 1), true);
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void waterStopsAfterThirtyTwoPipes(final GameTestHelper test) {
		snake(test, PumpBlockEntity.REACH + 1);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, snakePath().get(PumpBlockEntity.REACH + 2), false);
			test.succeed();
		});
	}

	/** 펌프, 파이프 32칸, 물 없는 펌프, 파이프 32칸, 스프링클러. */
	@GameTest(maxTicks = 200)
	public void pumpAlongPipesSendsWaterFarther(final GameTestHelper test) {
		int relay = PumpBlockEntity.REACH + 1;
		int end = 2 * PumpBlockEntity.REACH + 1;
		snake(test, end);
		test.setBlock(snakePath().get(relay), BountifulIrrigation.PUMP);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, snakePath().get(end + 1), true);
			expectPumping(test, snakePath().get(relay), true);
			test.setBlock(snakePath().getFirst(), Blocks.AIR);
		});
		test.runAfterDelay(2 * SETTLE, () -> {
			expectSpraying(test, snakePath().get(end + 1), false);
			expectPumping(test, snakePath().get(relay), false);
			test.succeed();
		});
	}

	// ---- 밸브 ----

	@GameTest(maxTicks = 300)
	public void valveStopsWater(final GameTestHelper test) {
		BlockState along = BountifulIrrigation.VALVE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		BlockPos sprinkler = line(test, along);
		BlockPos valve = PUMP.east(2);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.runAfterDelay(SETTLE, () -> {
			expectSpraying(test, sprinkler, true);
			use(test, player, Items.AIR, valve, Direction.UP);
		});
		test.runAfterDelay(2 * SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			test.setBlock(valve.above(), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(3 * SETTLE, () -> {
			expectSpraying(test, sprinkler, true);
			test.setBlock(valve.above(), Blocks.AIR);
		});
		test.runAfterDelay(4 * SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			// 옆으로 놓인 밸브는 열려 있어도 이어지지 않는다
			test.setBlock(valve, along.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		});
		test.runAfterDelay(5 * SETTLE, () -> {
			expectSpraying(test, sprinkler, false);
			test.succeed();
		});
	}

	// ---- 범위 ----

	@GameTest
	public void materialSetsRange(final GameTestHelper test) {
		Map<Block, Integer> ranges = Map.of(
			BountifulIrrigation.COPPER_SPRINKLER, 1, BountifulIrrigation.IRON_SPRINKLER, 2, BountifulIrrigation.GOLDEN_SPRINKLER, 3,
			BountifulIrrigation.DIAMOND_SPRINKLER, 4, BountifulIrrigation.NETHERITE_SPRINKLER, 7
		);
		BlockPos corner = new BlockPos(0, 2, 0);
		ranges.forEach((sprinkler, range) -> {
			spraying(test, corner, sprinkler, Direction.UP);
			for (int i = 1; i <= 7; i++) {
				expectWatered(test, new BlockPos(i, 1, i), i <= range);
				expectWatered(test, new BlockPos(i, 1, 0), i <= range);
			}
		});
		test.succeed();
	}

	@GameTest
	public void placeSetsShape(final GameTestHelper test) {
		// 바닥형: 둘레, 2칸 아래까지
		BlockPos center = new BlockPos(3, 4, 3);
		spraying(test, center, BountifulIrrigation.IRON_SPRINKLER, Direction.UP);
		expectWatered(test, center.offset(-2, -2, 2), true);
		expectWatered(test, center.offset(-2, -3, 2), false);
		expectWatered(test, center.offset(1, 1, 0), false);
		// 벽형: 앞쪽 5칸, 좌우 2칸, 4칸 아래까지
		BlockPos wall = new BlockPos(1, 5, 3);
		test.setBlock(center, Blocks.AIR);
		spraying(test, wall, BountifulIrrigation.IRON_SPRINKLER, Direction.EAST);
		expectWatered(test, wall.offset(5, -4, 2), true);
		expectWatered(test, wall.offset(5, -4, -2), true);
		expectWatered(test, wall.offset(5, -5, 0), false);
		expectWatered(test, wall.offset(6, -4, 0), false);
		expectWatered(test, wall.offset(3, -4, 3), false);
		expectWatered(test, wall.offset(-1, -4, 0), false);
		// 천장형: 바로 아래, 꽉 찬 블록에 막힌다
		BlockPos ceiling = new BlockPos(3, 7, 3);
		test.setBlock(wall, Blocks.AIR);
		spraying(test, ceiling, BountifulIrrigation.IRON_SPRINKLER, Direction.DOWN);
		expectWatered(test, new BlockPos(5, 0, 1), true);
		expectWatered(test, new BlockPos(6, 0, 1), false);
		test.setBlock(new BlockPos(5, 3, 1), Blocks.GLASS);
		expectWatered(test, new BlockPos(5, 0, 1), false);
		expectWatered(test, new BlockPos(4, 0, 1), true);
		test.succeed();
	}

	// ---- 작물 ----

	@GameTest
	public void overlappingSprinklersGrowCropOnce(final GameTestHelper test) {
		BlockPos crop = new BlockPos(3, 2, 3);
		BlockPos left = new BlockPos(2, 2, 3);
		SprinklerBlockEntity slow = spraying(test, left, BountifulIrrigation.COPPER_SPRINKLER, Direction.UP);
		SprinklerBlockEntity right = spraying(test, new BlockPos(4, 2, 3), BountifulIrrigation.IRON_SPRINKLER, Direction.UP);
		expect(test, Sprinklers.fastest(test.getLevel(), test.absolutePos(crop)) == right, "겹치면 더 빠른 스프링클러를 골라야 한다");
		test.setBlock(left, Blocks.AIR);
		SprinklerBlockEntity same = spraying(test, left, BountifulIrrigation.IRON_SPRINKLER, Direction.UP);
		SprinklerBlockEntity first = Sprinklers.fastest(test.getLevel(), test.absolutePos(crop));
		expect(test, slow != same && (first == same || first == right), "작물에 닿는 스프링클러를 찾아야 한다");
		SprinklerBlockEntity other = first == same ? right : same;
		test.setBlock(crop.above(2), Blocks.GLOWSTONE);
		test.setBlock(crop.below(), Blocks.FARMLAND);
		test.setBlock(crop, Blocks.WHEAT);
		// 빛이 퍼질 때까지 기다린다
		test.runAfterDelay(5, () -> {
			test.setBlock(crop, Blocks.WHEAT);
			for (int i = 0; i < 1000; i++) {
				other.water(test.getLevel(), 1.0F);
			}
			expect(test, test.getBlockState(crop).getValue(CropBlock.AGE) == 0, "겹친 스프링클러는 작물을 또 키우지 않아야 한다");
			for (int i = 0; i < 1000; i++) {
				first.water(test.getLevel(), 1.0F);
			}
			expect(test, test.getBlockState(crop).getValue(CropBlock.AGE) == 7, "스프링클러가 작물을 키워야 한다");
			test.succeed();
		});
	}

	@GameTest
	public void cropModCropsAreWatered(final GameTestHelper test) {
		TagKey<Block> watered = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulIrrigation.ID, "watered_crops"));
		for (Block block : BuiltInRegistries.BLOCK) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (OurMods.has(id.getNamespace()) && id.getPath().endsWith("_crop") && !id.getPath().equals("withered_crop")) {
				boolean mushroom = id.getNamespace().equals("fungi_folk");
				expect(test, block.defaultBlockState().is(watered) != mushroom, "물을 맞는 작물 목록이 틀렸다: " + id);
			}
		}
		test.succeed();
	}

	@GameTest
	public void greenhouseMayHoldPipesAndSprinklers(final GameTestHelper test) {
		BlockPos crop = new BlockPos(3, 1, 3);
		test.setBlock(crop.above(5), Blocks.GLASS);
		test.setBlock(crop.above(5).east(), BountifulCore.GREENHOUSE);
		test.setBlock(crop.above(4), BountifulIrrigation.PIPE);
		test.setBlock(crop.above(3), BountifulIrrigation.COPPER_SPRINKLER.defaultBlockState().setValue(SprinklerBlock.FACING, Direction.DOWN));
		expect(test, Growing.isInGreenhouse(test.getLevel(), test.absolutePos(crop)), "급수 장치가 온실 지붕을 가리지 않아야 한다");
		test.succeed();
	}

	// ---- 놓기와 만들기 ----

	@GameTest
	public void partsJoinWhenPlaced(final GameTestHelper test) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		BlockPos stone = new BlockPos(3, 5, 3);
		test.setBlock(stone, Blocks.STONE);
		use(test, player, BountifulIrrigation.PIPE.asItem(), stone, Direction.DOWN);
		BlockPos pipe = stone.below();
		use(test, player, BountifulIrrigation.COPPER_SPRINKLER.asItem(), pipe, Direction.DOWN);
		use(test, player, BountifulIrrigation.IRON_SPRINKLER.asItem(), pipe, Direction.EAST);
		use(test, player, BountifulIrrigation.VALVE.asItem(), pipe, Direction.WEST);
		// 밸브를 돌리지 않고 그 옆에 놓는다
		use(test, player, BountifulIrrigation.PIPE.asItem(), pipe.west(), Direction.WEST);
		expect(test, test.getBlockState(pipe.below()).getValue(SprinklerBlock.FACING) == Direction.DOWN, "아랫면에 놓으면 천장형이어야 한다");
		expect(test, test.getBlockState(pipe.east()).getValue(SprinklerBlock.FACING) == Direction.EAST, "옆면에 놓으면 벽형이어야 한다");
		test.assertBlockPresent(BountifulIrrigation.PIPE, pipe.west(2));
		expect(test, test.getBlockState(pipe.west()).getValue(ValveBlock.OPEN), "처음 놓은 밸브는 열려 있어야 한다");
		BlockState joined = test.getBlockState(pipe);
		for (Direction side : Direction.values()) {
			boolean expected = side == Direction.DOWN || side == Direction.EAST || side == Direction.WEST;
			expect(test, joined.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)) == expected, "파이프가 이어진 모양이 틀렸다: " + side);
		}
		test.succeed();
	}

	@GameTest
	public void everythingCanBeCrafted(final GameTestHelper test) {
		Item copper = Items.COPPER_INGOT;
		Item pipe = BountifulIrrigation.PIPE.asItem();
		Item air = Items.AIR;
		expectCrafted(test, BountifulIrrigation.PIPE, 6, copper, copper, copper, air, air, air, copper, copper, copper);
		expectCrafted(test, BountifulIrrigation.PUMP, 1, copper, Items.PISTON, copper, copper, Items.BUCKET, copper, copper, copper, copper);
		expectCrafted(test, BountifulIrrigation.VALVE, 1, air, Items.LEVER, air, pipe, Items.IRON_INGOT, pipe, air, air, air);
		expectSprinkler(test, BountifulIrrigation.COPPER_SPRINKLER, copper, pipe);
		expectSprinkler(test, BountifulIrrigation.IRON_SPRINKLER, Items.IRON_INGOT, BountifulIrrigation.COPPER_SPRINKLER.asItem());
		expectSprinkler(test, BountifulIrrigation.GOLDEN_SPRINKLER, Items.GOLD_INGOT, BountifulIrrigation.IRON_SPRINKLER.asItem());
		expectSprinkler(test, BountifulIrrigation.DIAMOND_SPRINKLER, Items.DIAMOND, BountifulIrrigation.GOLDEN_SPRINKLER.asItem());
		expectCrafted(test, BountifulIrrigation.NETHERITE_SPRINKLER, 1, Items.NETHERITE_INGOT, air, air, BountifulIrrigation.DIAMOND_SPRINKLER.asItem(), air, air, air, air, air);
		test.succeed();
	}

	// ---- 도우미 ----

	/** 물 한 칸에 닿은 펌프, 파이프 셋, 바닥형 스프링클러. 가운데 파이프 자리에는 middle을 놓는다. 밭보다 낮은 물은 밭을 적시지 않는다. */
	private static BlockPos line(final GameTestHelper test, final BlockState middle) {
		test.setBlock(PUMP.below(), WATER_TANK);
		test.setBlock(PUMP, BountifulIrrigation.PUMP);
		test.setBlock(PUMP.east(1), BountifulIrrigation.PIPE);
		test.setBlock(PUMP.east(2), middle);
		test.setBlock(PUMP.east(3), BountifulIrrigation.PIPE);
		BlockPos sprinkler = PUMP.east(3).above();
		test.setBlock(sprinkler, BountifulIrrigation.IRON_SPRINKLER);
		return sprinkler;
	}

	/** 파이프를 pipes개 이은 끝에 스프링클러를 단다. */
	private static void snake(final GameTestHelper test, final int pipes) {
		List<BlockPos> path = snakePath();
		test.setBlock(path.getFirst().below(), WATER_TANK);
		test.setBlock(path.getFirst(), BountifulIrrigation.PUMP);
		for (int i = 1; i <= pipes; i++) {
			test.setBlock(path.get(i), BountifulIrrigation.PIPE);
		}
		BlockPos last = path.get(pipes);
		BlockPos end = path.get(pipes + 1);
		Direction facing = Stream.of(Direction.values()).filter(side -> last.relative(side).equals(end)).findFirst().orElseThrow();
		test.setBlock(end, BountifulIrrigation.COPPER_SPRINKLER.defaultBlockState().setValue(SprinklerBlock.FACING, facing));
	}

	/** 8x8칸 두 층을 스스로 닿지 않게 지나는 길. */
	private static List<BlockPos> snakePath() {
		List<BlockPos> layer = new ArrayList<>();
		for (int row = 0; row < 4; row++) {
			for (int i = 0; i < 8; i++) {
				layer.add(new BlockPos(row % 2 == 0 ? i : 7 - i, 1, 2 * row));
			}
			if (row < 3) {
				layer.add(new BlockPos(row % 2 == 0 ? 7 : 0, 1, 2 * row + 1));
			}
		}
		List<BlockPos> path = new ArrayList<>(layer);
		path.add(layer.getLast().above());
		layer.reversed().forEach(pos -> path.add(pos.above(2)));
		return path;
	}

	/** 물이 이미 나오고 있는 스프링클러. 펌프가 없으므로 곧 멈춘다. */
	private static SprinklerBlockEntity spraying(final GameTestHelper test, final BlockPos pos, final Block sprinkler, final Direction facing) {
		test.setBlock(pos, sprinkler.defaultBlockState().setValue(SprinklerBlock.FACING, facing).setValue(SprinklerBlock.SPRAYING, true));
		return test.getBlockEntity(pos, SprinklerBlockEntity.class);
	}

	/** 마른 밭을 놓고 무작위 틱을 한 번 주어, 물가의 밭처럼 젖는지 본다. */
	private static void expectWatered(final GameTestHelper test, final BlockPos pos, final boolean expected) {
		ServerLevel level = test.getLevel();
		BlockPos absolute = test.absolutePos(pos);
		BlockState before = level.getBlockState(absolute);
		level.setBlock(absolute, Blocks.FARMLAND.defaultBlockState(), 2);
		level.getBlockState(absolute).randomTick(level, absolute, level.getRandom());
		boolean wet = moisture(test, pos) == 7;
		level.setBlock(absolute, before, 2);
		expect(test, wet == expected, pos.toShortString() + "의 밭이 " + (expected ? "젖어야" : "젖지 않아야") + " 한다");
	}

	/** 물이 없으면 다 마를 만큼 무작위 틱을 준다. */
	private static void dry(final GameTestHelper test, final BlockPos pos) {
		ServerLevel level = test.getLevel();
		BlockPos absolute = test.absolutePos(pos);
		for (int i = 0; i < 10; i++) {
			level.getBlockState(absolute).randomTick(level, absolute, level.getRandom());
		}
	}

	private static boolean hasWater(final GameTestHelper test, final BlockPos pos) {
		return test.getBlockState(pos).getFluidState().isSourceOfType(Fluids.WATER);
	}

	private static int moisture(final GameTestHelper test, final BlockPos pos) {
		BlockState state = test.getBlockState(pos);
		return state.is(Blocks.FARMLAND) ? state.getValue(FarmlandBlock.MOISTURE) : -1;
	}

	private static void use(final GameTestHelper test, final Player player, final Item item, final BlockPos pos, final Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		BlockPos absolute = test.absolutePos(pos);
		test.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(face, 0.5), face, absolute, false));
	}

	private static void expectSprinkler(final GameTestHelper test, final Block sprinkler, final Item material, final Item base) {
		expectCrafted(test, sprinkler, 1, material, material, material, Items.AIR, base, Items.AIR, Items.AIR, Items.AIR, Items.AIR);
	}

	static void expectCrafted(final GameTestHelper test, final Block block, final int count, final Item... grid) {
		CraftingInput input = CraftingInput.of(3, 3, Stream.of(grid).map(ItemStack::new).toList());
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		expect(test, made.is(block.asItem()) && made.getCount() == count, block + " " + count + "개가 나와야 하는데 " + made);
	}

	private static void expectSpraying(final GameTestHelper test, final BlockPos sprinkler, final boolean expected) {
		expect(test, test.getBlockState(sprinkler).getValue(SprinklerBlock.SPRAYING) == expected, "스프링클러에서 물이 " + (expected ? "나와야" : "나오지 않아야") + " 한다");
	}

	private static void expectPumping(final GameTestHelper test, final BlockPos pump, final boolean expected) {
		expect(test, test.getBlockState(pump).getValue(PumpBlock.PUMPING) == expected, "펌프의 불이 " + (expected ? "켜져야" : "꺼져야") + " 한다");
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
