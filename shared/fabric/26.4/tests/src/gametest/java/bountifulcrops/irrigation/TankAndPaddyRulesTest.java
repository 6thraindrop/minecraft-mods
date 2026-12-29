package bountifulcrops.irrigation;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 물탱크와 논 급수구의 규칙을 확인한다. */
public class TankAndPaddyRulesTest {
	private static final BlockPos TANK = new BlockPos(3, 1, 3);
	/** 물 한 칸이 든 뿌리. 물이 흘러나오지 않고, 다시 차오르지도 않는다. */
	private static final BlockState WATER_BLOCK = Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
	/** 안쪽이 4x4칸인 논의 동쪽 둑에 끼운 급수구. */
	private static final BlockPos INLET = new BlockPos(5, 1, 2);
	private static final Identifier WITHERED = Identifier.fromNamespaceAndPath("shared_soil", "withered_crop");

	// ---- 물탱크 ----

	@GameTest
	public void touchingTanksShareWater(final GameTestHelper test) {
		int capacity = WaterTankBlockEntity.CAPACITY;
		WaterTankBlockEntity low = tank(test, TANK);
		WaterTankBlockEntity beside = tank(test, TANK.east());
		WaterTankBlockEntity high = tank(test, TANK.above());
		expect(test, high.add(test.getLevel(), 2 * capacity + 10) == 2 * capacity + 10, "세 대에 나누어 담아야 한다");
		expectWater(test, low, capacity);
		expectWater(test, beside, capacity);
		expectWater(test, high, 10);
		low.add(test.getLevel(), -110);
		expectWater(test, high, 0);
		expect(test, low.water() + beside.water() == 140 && low.water() == beside.water(), "같은 높이의 탱크는 물 높이가 같아야 한다");
		expect(test, low.add(test.getLevel(), 1000) == 3 * capacity - 140, "가득 차면 더 담지 않아야 한다");
		// 부수면 남은 탱크가 받을 수 있는 만큼 받는다
		low.add(test.getLevel(), -2 * capacity);
		test.setBlock(TANK, Blocks.AIR);
		expectWater(test, high, 60);
		expectWater(test, beside, 60);
		test.succeed();
	}

	/** 4x4x4대에 한 대를 더 붙여도 한 번에 64대까지만 합친다. */
	@GameTest
	public void sixtyFourTanksMerge(final GameTestHelper test) {
		BlockPos.betweenClosedStream(1, 1, 1, 4, 4, 4).forEach(pos -> test.setBlock(pos, BountifulIrrigation.TANK));
		WaterTankBlockEntity last = tank(test, new BlockPos(5, 1, 1));
		int most = 64 * WaterTankBlockEntity.CAPACITY;
		int added = last.add(test.getLevel(), 2 * most);
		expect(test, added == most, "64대만큼만 담아야 하는데 " + added + "칸");
		test.succeed();
	}

	@GameTest
	public void bucketsFillAndEmptyTank(final GameTestHelper test) {
		WaterTankBlockEntity tank = tank(test, TANK);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, Items.WATER_BUCKET, TANK);
		expectWater(test, tank, 1);
		expect(test, player.getMainHandItem().is(Items.BUCKET), "빈 양동이가 남아야 한다");
		use(test, player, Items.BUCKET, TANK);
		expectWater(test, tank, 0);
		expect(test, player.getMainHandItem().is(Items.WATER_BUCKET), "물 양동이를 돌려받아야 한다");
		use(test, player, Items.BUCKET, TANK);
		expect(test, player.getMainHandItem().is(Items.BUCKET), "빈 탱크에서는 물을 풀 수 없어야 한다");
		tank.add(test.getLevel(), WaterTankBlockEntity.CAPACITY);
		use(test, player, Items.WATER_BUCKET, TANK);
		expect(test, player.getMainHandItem().is(Items.WATER_BUCKET), "가득 찬 탱크에는 물을 부을 수 없어야 한다");
		test.succeed();
	}

	/** 물 한 칸에 닿은 펌프가 탱크를 채우고, 그 물이 마르면 탱크에 붙은 펌프가 모아 둔 물로 이어서 보낸다. */
	@GameTest(maxTicks = 600)
	public void storedWaterTakesOver(final GameTestHelper test) {
		BlockPos first = new BlockPos(0, 1, 3);
		BlockPos second = new BlockPos(2, 1, 3);
		test.setBlock(first.below(), WATER_BLOCK);
		test.setBlock(first, BountifulIrrigation.PUMP);
		test.setBlock(first.east(), BountifulIrrigation.PIPE);
		test.setBlock(second, BountifulIrrigation.PUMP);
		test.setBlock(second.east(), BountifulIrrigation.PIPE);
		BlockPos sprinkler = second.east().above();
		test.setBlock(sprinkler, BountifulIrrigation.COPPER_SPRINKLER);
		WaterTankBlockEntity tank = tank(test, second.south());
		tank.add(test.getLevel(), 50);
		int[] most = new int[1];
		test.onEachTick(() -> most[0] = Math.max(most[0], tank.water()));
		test.runAfterDelay(100, () -> {
			expect(test, !hasWater(test, first.below()) && most[0] == 51, "퍼 온 물 한 칸만큼 탱크가 차야 하는데 " + most[0] + "칸");
			expectSpraying(test, sprinkler, true);
		});
		test.runAfterDelay(100 + 2 * PumpBlockEntity.WATER_LASTS, () -> {
			expectSpraying(test, sprinkler, true);
			expect(test, tank.water() == 49 || tank.water() == 48, "10초에 한 칸씩 써야 하는데 " + tank.water() + "칸");
			tank.add(test.getLevel(), -tank.water());
		});
		test.runAfterDelay(180 + 2 * PumpBlockEntity.WATER_LASTS, () -> {
			expectSpraying(test, sprinkler, false);
			test.succeed();
		});
	}

	/** 다른 펌프가 물을 보내 주는 동안에는 탱크의 물을 아낀다. */
	@GameTest(maxTicks = 400)
	public void storedWaterIsSaved(final GameTestHelper test) {
		BlockPos first = new BlockPos(0, 1, 3);
		BlockPos second = new BlockPos(1, 1, 3);
		for (Direction side : List.of(Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH)) {
			test.setBlock(first.relative(side), WATER_BLOCK);
		}
		test.setBlock(first, BountifulIrrigation.PUMP);
		test.setBlock(second, BountifulIrrigation.PUMP);
		test.setBlock(second.east(), BountifulIrrigation.PIPE);
		test.setBlock(second.east().above(), BountifulIrrigation.COPPER_SPRINKLER);
		WaterTankBlockEntity tank = tank(test, second.south());
		tank.add(test.getLevel(), WaterTankBlockEntity.CAPACITY);
		test.runAfterDelay(300, () -> {
			expectSpraying(test, second.east().above(), true);
			expectWater(test, tank, WaterTankBlockEntity.CAPACITY);
			test.succeed();
		});
	}

	// ---- 논 급수구 ----

	@GameTest(maxTicks = 400)
	public void inletFloodsAndDrainsPaddy(final GameTestHelper test) {
		paddy(test);
		BlockPos ripe = new BlockPos(2, 1, 2);
		BlockPos harvested = new BlockPos(1, 1, 4);
		BlockPos young = new BlockPos(3, 1, 3);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.runAfterDelay(120, () -> {
			cells().forEach(cell -> expect(test, hasPaddyWater(test, cell), "논에 레벨 4의 물이 차야 한다: " + cell.toShortString()));
			test.setBlock(ripe, rice(7));
			test.setBlock(harvested, rice(7));
			test.setBlock(young, rice(3));
			use(test, player, Items.AIR, INLET);
		});
		test.runAfterDelay(160, () -> {
			cells().forEach(cell -> expect(test, test.getBlockState(cell).getFluidState().isEmpty(), "논의 물이 빠져야 한다: " + cell.toShortString()));
			expect(test, test.getBlockState(ripe).is(rice(7).getBlock()), "다 자란 벼는 남아야 한다");
			expect(test, test.getBlockState(young).is(BuiltInRegistries.BLOCK.getValue(WITHERED)), "덜 자란 벼는 시들어야 한다");
			use(test, player, Items.AIR, harvested);
			test.assertBlockPresent(Blocks.AIR, harvested);
			test.assertItemEntityPresent(riceItem(), harvested, 2.0);
			// 신호가 들어오면 다시 채운다
			test.setBlock(INLET.above(), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(280, () -> {
			cells().forEach(cell -> expect(test, hasPaddyWater(test, cell), "논에 레벨 4의 물이 다시 차야 한다: " + cell.toShortString()));
			expect(test, test.getBlockState(ripe).is(rice(7).getBlock()), "물이 다시 차도 벼는 남아야 한다");
			test.assertBlockPresent(BountifulIrrigation.PADDY_WATER, young);
			test.succeed();
		});
	}

	/** 논물은 양동이로 풀 수 없고, 벼를 심고 뽑아도 레벨 4로 남는다. 둑이 뚫리면 흘러나간다. */
	@GameTest(maxTicks = 400)
	public void paddyWaterIsShallow(final GameTestHelper test) {
		paddy(test);
		BlockPos cell = new BlockPos(2, 1, 2);
		BlockPos beside = cell.south();
		BlockPos edge = new BlockPos(2, 1, 4);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.runAfterDelay(120, () -> {
			BlockPos at = test.absolutePos(cell);
			BlockState water = test.getBlockState(cell);
			expect(test, ((BucketPickup)water.getBlock()).pickupBlock(player, test.getLevel(), at, water).isEmpty(), "논물은 양동이로 풀 수 없어야 한다");
			plant(test, player, cell);
			plant(test, player, beside);
			for (BlockPos planted : List.of(cell, beside)) {
				expect(test, test.getBlockState(planted).is(rice(0).getBlock()), "논물에 벼를 심을 수 있어야 한다");
				expect(test, hasPaddyWater(test, planted), "벼를 심어도 물 높이가 같아야 한다");
			}
			test.getLevel().destroyBlock(at, false);
		});
		test.runAfterDelay(160, () -> {
			test.assertBlockPresent(BountifulIrrigation.PADDY_WATER, cell);
			expect(test, test.getBlockState(beside).is(rice(0).getBlock()), "옆의 벼는 남아 있어야 한다");
			test.setBlock(edge.south(), Blocks.AIR);
		});
		test.runAfterDelay(200, () -> {
			expect(test, test.getBlockState(edge).is(Blocks.WATER), "뚫린 둑 옆의 논물은 흘러나가야 한다");
			expect(test, !test.getBlockState(edge.south()).getFluidState().isEmpty(), "뚫린 곳으로 물이 흘러야 한다");
			test.setBlock(edge.south(), Blocks.STONE);
		});
		test.runAfterDelay(240, () -> {
			test.assertBlockPresent(BountifulIrrigation.PADDY_WATER, edge);
			test.succeed();
		});
	}

	/** 논 두 칸을 채우는 데 물 한 칸을 쓰고, 빼면 그대로 돌아온다. 되풀이해도 늘거나 줄지 않는다. */
	@GameTest(maxTicks = 700)
	public void drainedWaterReturnsToTank(final GameTestHelper test) {
		WaterTankBlockEntity tank = paddy(test);
		// 한 칸을 막아 홀수 칸으로 만든다. 남는 반 칸은 급수구에 있다가 다음에 쓰인다
		test.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		for (int round = 0; round < 3; round++) {
			test.runAfterDelay(120 + round * 180, () -> {
				expectWater(test, tank, 100 - 8);
				use(test, player, Items.AIR, INLET);
			});
			test.runAfterDelay(170 + round * 180, () -> {
				expectWater(test, tank, 100);
				use(test, player, Items.AIR, INLET);
			});
		}
		test.runAfterDelay(540, test::succeed);
	}

	/** 물이 모자라면 있는 만큼만 채운다. 물 한 칸으로는 두 칸이 찬다. */
	@GameTest(maxTicks = 200)
	public void oneBlockFillsTwoCells(final GameTestHelper test) {
		WaterTankBlockEntity tank = paddy(test);
		tank.add(test.getLevel(), -99);
		test.runAfterDelay(120, () -> {
			long filled = cells().stream().filter(cell -> hasPaddyWater(test, cell)).count();
			expect(test, filled == 2, "물 한 칸으로 두 칸이 차야 하는데 " + filled + "칸");
			expectWater(test, tank, 0);
			test.succeed();
		});
	}

	/** 다시 차오르는 2x2칸 웅덩이에 한 면만 닿은 펌프는 1초에 한 칸씩 퍼서 논을 두 칸씩 채운다. */
	@GameTest(maxTicks = 300)
	public void smallPoolFillsSlowly(final GameTestHelper test) {
		paddy(test);
		test.setBlock(INLET.east().south(), Blocks.STONE);
		BlockPos pool = INLET.east().below();
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 2; z++) {
				test.setBlock(pool.offset(x, -1, z), Blocks.STONE);
				test.setBlock(pool.offset(x, 0, z), x >= 0 && z >= 0 && z <= 1 ? Blocks.WATER : Blocks.STONE);
			}
			test.setBlock(pool.offset(x, 1, 1), Blocks.STONE);
		}
		test.runAfterDelay(100, () -> {
			long filled = cells().stream().filter(cell -> hasPaddyWater(test, cell)).count();
			expect(test, filled >= 8 && filled <= 12, "5초 동안 10칸쯤 차야 하는데 " + filled + "칸");
		});
		test.runAfterDelay(220, () -> {
			cells().forEach(cell -> expect(test, hasPaddyWater(test, cell), "논이 모두 차야 한다: " + cell.toShortString()));
			test.succeed();
		});
	}

	/** 펌프 하나로 논 두 곳을 되풀이해 채우고 빼도 물이 늘지 않는다. 채운 급수구를 부수면 그 논에 쓴 물은 돌아오지 않는다. */
	@GameTest(maxTicks = 700)
	public void sharedPumpDoesNotMultiplyWater(final GameTestHelper test) {
		for (int x = 0; x <= 6; x++) {
			for (int z = 0; z <= 7; z++) {
				test.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
				test.setBlock(new BlockPos(x, 1, z), (x == 1 || x == 5) && z >= 1 && z <= 6 ? Blocks.AIR : Blocks.STONE);
			}
		}
		BlockPos pump = new BlockPos(3, 1, 3);
		BlockState west = BountifulIrrigation.INLET.defaultBlockState().setValue(PaddyInletBlock.FACING, Direction.WEST);
		BlockState east = west.setValue(PaddyInletBlock.FACING, Direction.EAST);
		BlockState closed = east.setValue(PaddyInletBlock.OPEN, false);
		BlockPos drainer = new BlockPos(4, 1, 4);
		test.setBlock(pump.west(), west);
		test.setBlock(pump.east(), east);
		WaterTankBlockEntity tank = tank(test, pump.south());
		tank.add(test.getLevel(), 50);
		test.setBlock(pump, BountifulIrrigation.PUMP);
		for (int round = 0; round < 5; round++) {
			test.runAfterDelay(70 + round * 110, () -> {
				for (int z = 1; z <= 6; z++) {
					expect(test, hasPaddyWater(test, new BlockPos(1, 1, z)) && hasPaddyWater(test, new BlockPos(5, 1, z)), "두 논에 모두 물이 차야 한다");
				}
				expectWater(test, tank, 44);
				test.setBlock(pump.west(), west.setValue(PaddyInletBlock.OPEN, false));
				// 동쪽 논은 채운 급수구를 부수고 탱크에 붙은 다른 급수구로 뺀다
				test.setBlock(pump.east(), Blocks.STONE);
				test.setBlock(drainer, closed);
			});
			test.runAfterDelay(110 + round * 110, () -> {
				expectWater(test, tank, 47);
				tank.add(test.getLevel(), 3);
				test.setBlock(drainer, Blocks.STONE);
				test.setBlock(pump.west(), west);
				test.setBlock(pump.east(), east);
			});
		}
		test.runAfterDelay(560, test::succeed);
	}

	/** 채운 급수구가 아닌 다른 급수구로 빼도 그 논에 채운 물이 모두 돌아온다. */
	@GameTest(maxTicks = 300)
	public void otherInletReturnsWater(final GameTestHelper test) {
		WaterTankBlockEntity tank = paddy(test);
		BlockPos other = INLET.south();
		test.runAfterDelay(120, () -> {
			expectWater(test, tank, 92);
			// 펌프를 떼어 채우지 못하게 한 뒤, 탱크에 붙은 새 급수구로 뺀다
			test.setBlock(INLET.east(), Blocks.STONE);
			test.setBlock(other, BountifulIrrigation.INLET.defaultBlockState().setValue(PaddyInletBlock.FACING, Direction.WEST).setValue(PaddyInletBlock.OPEN, false));
		});
		test.runAfterDelay(160, () -> {
			cells().forEach(cell -> expect(test, test.getBlockState(cell).isAir(), "논이 비어야 한다: " + cell.toShortString()));
			expectWater(test, tank, 100);
			test.succeed();
		});
	}

	/** 수확하거나 뽑은 자리에 바로 다시 심을 수 있고, 심은 것이 물에 쓸려 없어지지 않는다. */
	@GameTest(maxTicks = 300)
	public void harvestedCellCanBeReplantedAtOnce(final GameTestHelper test) {
		paddy(test);
		BlockPos harvested = new BlockPos(2, 1, 2);
		BlockPos uprooted = new BlockPos(3, 1, 3);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.runAfterDelay(120, () -> {
			for (BlockPos cell : List.of(harvested, uprooted)) {
				plant(test, player, cell);
				test.setBlock(cell, test.getBlockState(cell).setValue(CropBlock.AGE, 7));
			}
			use(test, player, Items.AIR, harvested);
			test.getLevel().destroyBlock(test.absolutePos(uprooted), false);
			plant(test, player, harvested);
		});
		test.runAfterDelay(121, () -> plant(test, player, uprooted));
		test.runAfterDelay(170, () -> {
			for (BlockPos cell : List.of(harvested, uprooted)) {
				expect(test, test.getBlockState(cell).is(rice(0).getBlock()), "바로 다시 심은 벼가 남아야 한다: " + cell.toShortString());
				expect(test, hasPaddyWater(test, cell), "다시 심은 자리도 물 높이가 같아야 한다");
			}
			test.succeed();
		});
	}

	/** 가장 넓은 16x16칸 논을 채우고 뺀다. 반 칸씩 채우므로 물 128칸을 쓰고, 그만큼 돌려받는다. */
	@GameTest(maxTicks = 2400)
	public void largestPaddyFillsAndDrains(final GameTestHelper test) {
		// 시험장보다 넓어서 멀리 떨어진 곳에 만든다
		ServerLevel level = test.getLevel();
		BlockPos corner = test.absolutePos(BlockPos.ZERO).offset(0, 0, 4000);
		BlockPos.betweenClosedStream(corner.offset(-1, 0, -1), corner.offset(20, 0, 16)).map(ChunkPos::containing).distinct().toList()
			.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true));
		for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-1, 0, -1), corner.offset(16, 1, 16))) {
			boolean inside = pos.getY() > corner.getY() && pos.getX() >= corner.getX() && pos.getX() < corner.getX() + 16 && pos.getZ() >= corner.getZ() && pos.getZ() < corner.getZ() + 16;
			level.setBlockAndUpdate(pos, (inside ? Blocks.AIR : Blocks.STONE).defaultBlockState());
		}
		List<BlockPos> cells = BlockPos.betweenClosedStream(corner.above(), corner.offset(15, 1, 15)).map(BlockPos::immutable).toList();
		BlockPos inlet = corner.offset(16, 1, 8);
		BlockState open = BountifulIrrigation.INLET.defaultBlockState().setValue(PaddyInletBlock.FACING, Direction.WEST);
		level.setBlockAndUpdate(inlet, open);
		// 한 대에는 120칸만 들어가므로 두 대를 쌓는다
		level.setBlockAndUpdate(inlet.east().east(), BountifulIrrigation.TANK.defaultBlockState());
		level.setBlockAndUpdate(inlet.east().east().above(), BountifulIrrigation.TANK.defaultBlockState());
		level.setBlockAndUpdate(inlet.east(), BountifulIrrigation.PUMP.defaultBlockState());
		WaterTankBlockEntity tank = (WaterTankBlockEntity)level.getBlockEntity(inlet.east().east());
		tank.add(level, 200);
		// 채우는 데는 늘 1260틱이 걸리지만, 멀리 있는 청크가 켜지는 때가 컴퓨터가 바쁘면 수백 틱까지 늦어진다
		test.startSequence().thenWaitUntil(() -> {
			long filled = cells.stream().filter(cell -> level.getBlockState(cell).is(BountifulIrrigation.PADDY_WATER)).count();
			expect(test, filled == Paddy.LARGEST, "256칸이 모두 차야 하는데 " + filled + "칸");
		}).thenExecute(() -> {
			expect(test, tank.add(level, -1000) == -(200 - 128), "256칸을 채우는 데 물 128칸을 써야 한다");
			level.setBlockAndUpdate(inlet, open.setValue(PaddyInletBlock.OPEN, false));
		}).thenExecuteAfter(40, () -> {
			expect(test, cells.stream().allMatch(level::isEmptyBlock), "256칸이 모두 비어야 한다");
			expect(test, tank.add(level, -1000) == -128, "물 128칸이 돌아와야 한다");
		}).thenSucceed();
	}

	@GameTest
	public void paddyWaterDoesNotFreeze(final GameTestHelper test) {
		test.setBlock(TANK.below(), Blocks.STONE);
		Biome snowy = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS).value();
		test.setBlock(TANK, Blocks.WATER);
		expect(test, snowy.shouldFreeze(test.getLevel(), test.absolutePos(TANK), false), "고인 물은 얼어야 한다");
		test.setBlock(TANK, BountifulIrrigation.PADDY_WATER);
		expect(test, !snowy.shouldFreeze(test.getLevel(), test.absolutePos(TANK), false), "논물은 얼지 않아야 한다");
		test.succeed();
	}

	@GameTest(maxTicks = 400)
	public void brokenBankIsNotFlooded(final GameTestHelper test) {
		WaterTankBlockEntity tank = paddy(test);
		test.setBlock(new BlockPos(2, 1, 5), Blocks.AIR);
		test.runAfterDelay(PumpBlockEntity.WATER_LASTS + 60, () -> {
			cells().forEach(cell -> expect(test, test.getBlockState(cell).getFluidState().isEmpty(), "둑이 뚫리면 채우지 않아야 한다"));
			expectWater(test, tank, 100);
			test.succeed();
		});
	}

	@GameTest
	public void paddyHasLargestSize(final GameTestHelper test) {
		paddy(test);
		BlockPos start = test.absolutePos(INLET.west());
		List<BlockPos> found = Paddy.find(test.getLevel(), start, 16);
		expect(test, found != null && found.size() == 16, "16칸 논을 찾아야 한다");
		expect(test, Paddy.find(test.getLevel(), start, 15) == null, "정한 넓이를 넘으면 채우지 않아야 한다");
		// 바닥이 뚫리거나 물이 깊으면 논이 아니다
		test.setBlock(new BlockPos(2, 0, 2), Blocks.AIR);
		expect(test, Paddy.find(test.getLevel(), start, 16) == null, "바닥이 뚫리면 논이 아니어야 한다");
		test.setBlock(new BlockPos(2, 0, 2), Blocks.DIRT);
		test.setBlock(new BlockPos(2, 2, 2), Blocks.WATER);
		expect(test, Paddy.find(test.getLevel(), start, 16) == null, "물이 깊으면 논이 아니어야 한다");
		test.succeed();
	}

	@GameTest
	public void inletFacesAwayFromPipe(final GameTestHelper test) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.setBlock(TANK, BountifulIrrigation.PIPE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BountifulIrrigation.INLET));
		BlockPos pipe = test.absolutePos(TANK);
		test.useBlock(TANK, player, new BlockHitResult(Vec3.atCenterOf(pipe).relative(Direction.WEST, 0.5), Direction.WEST, pipe, false));
		expect(test, test.getBlockState(TANK.west()).getValue(PaddyInletBlock.FACING) == Direction.WEST, "급수구는 파이프 반대쪽을 봐야 한다");
		expect(test, test.getBlockState(TANK).getValue(BlockStateProperties.WEST), "파이프는 급수구 뒤에 이어져야 한다");
		test.succeed();
	}

	/** 논물에 밀려난 머리는 바닐라의 물에서처럼 누구의 머리인지 남는다. */
	@GameTest
	public void washedHeadKeepsItsOwner(final GameTestHelper test) {
		BlockPos pos = test.absolutePos(new BlockPos(1, 2, 1));
		test.getLevel().getServer().getCommands().performPrefixedCommand(
			test.getLevel().getServer().createCommandSourceStack(),
			"setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " minecraft:player_head" + "{profile:{id:[I;1,2,3,4],name:\"Digger\"}}"
		);
		expect(test, test.getLevel().getBlockState(pos).is(Blocks.PLAYER_HEAD), "머리가 놓여야 한다");
		Paddy.flood(test.getLevel(), pos);
		List<ItemEntity> drops = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
		expect(test, drops.size() == 1 && drops.stream().allMatch(drop -> drop.getItem().has(DataComponents.PROFILE)), "주인이 적힌 머리가 하나 나와야 하는데 " + drops);
		test.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		test.succeed();
	}

	@GameTest
	public void tankAndInletCanBeCrafted(final GameTestHelper test) {
		Item copper = Items.COPPER_INGOT;
		Item glass = Items.GLASS;
		Item pipe = BountifulIrrigation.PIPE.asItem();
		Item air = Items.AIR;
		IrrigationRulesTest.expectCrafted(test, BountifulIrrigation.TANK, 1, copper, glass, copper, copper, pipe, copper, copper, copper, copper);
		IrrigationRulesTest.expectCrafted(test, BountifulIrrigation.INLET, 1, copper, copper, copper, air, BountifulIrrigation.VALVE.asItem(), air, air, pipe, air);
		test.succeed();
	}

	// ---- 도우미 ----

	/** 흙바닥에 돌둑을 두른 논과, 동쪽 둑의 급수구에 바로 붙인 펌프. 펌프는 물이 100칸 든 탱크의 물을 쓴다. */
	private static WaterTankBlockEntity paddy(final GameTestHelper test) {
		// 벼가 기후 때문에 시들지 않게 한다
		FillBiomeCommand.fill(
			test.getLevel(), test.absolutePos(BlockPos.ZERO).offset(-12, -8, -12), test.absolutePos(BlockPos.ZERO).offset(16, 16, 16),
			test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SWAMP)
		);
		for (int x = 0; x <= 5; x++) {
			for (int z = 0; z <= 5; z++) {
				test.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
				test.setBlock(new BlockPos(x, 1, z), x == 0 || x == 5 || z == 0 || z == 5 ? Blocks.STONE : Blocks.AIR);
			}
		}
		test.setBlock(INLET, BountifulIrrigation.INLET.defaultBlockState().setValue(PaddyInletBlock.FACING, Direction.WEST));
		WaterTankBlockEntity tank = tank(test, INLET.east().south());
		tank.add(test.getLevel(), 100);
		test.setBlock(INLET.east(), BountifulIrrigation.PUMP);
		return tank;
	}

	private static List<BlockPos> cells() {
		return BlockPos.betweenClosedStream(1, 1, 1, 4, 1, 4).map(BlockPos::immutable).toList();
	}

	/** 바닥의 윗면을 눌러 벼를 심는다. */
	private static void plant(final GameTestHelper test, final Player player, final BlockPos cell) {
		BlockPos soil = test.absolutePos(cell.below());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(rice(0).getBlock()));
		test.useBlock(cell.below(), player, new BlockHitResult(Vec3.atCenterOf(soil).relative(Direction.UP, 0.5), Direction.UP, soil, false));
	}

	private static BlockState rice(final int age) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("gain_grains", "rice_crop")).defaultBlockState().setValue(CropBlock.AGE, age);
	}

	private static Item riceItem() {
		return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("gain_grains", "rice"));
	}

	private static WaterTankBlockEntity tank(final GameTestHelper test, final BlockPos pos) {
		test.setBlock(pos, BountifulIrrigation.TANK);
		return test.getBlockEntity(pos, WaterTankBlockEntity.class);
	}

	private static void use(final GameTestHelper test, final Player player, final Item item, final BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		test.useBlock(pos, player);
	}

	private static boolean hasWater(final GameTestHelper test, final BlockPos pos) {
		return test.getBlockState(pos).getFluidState().isSourceOfType(Fluids.WATER);
	}

	/** 급수구가 채운 레벨 4의 흐르는 물. 작물이 있는 칸도 같다. */
	private static boolean hasPaddyWater(final GameTestHelper test, final BlockPos pos) {
		FluidState fluid = test.getBlockState(pos).getFluidState();
		return fluid.is(FluidTags.WATER) && !fluid.isSource() && fluid.getAmount() == PaddyWaterBlock.DEPTH;
	}

	private static void expectWater(final GameTestHelper test, final WaterTankBlockEntity tank, final int expected) {
		expect(test, tank.water() == expected, "탱크에 물이 " + expected + "칸 있어야 하는데 " + tank.water() + "칸");
	}

	private static void expectSpraying(final GameTestHelper test, final BlockPos sprinkler, final boolean expected) {
		expect(test, test.getBlockState(sprinkler).getValue(SprinklerBlock.SPRAYING) == expected, "스프링클러에서 물이 " + (expected ? "나와야" : "나오지 않아야") + " 한다");
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
