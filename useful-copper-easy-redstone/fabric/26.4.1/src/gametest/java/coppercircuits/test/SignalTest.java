package coppercircuits.test;

import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 전선의 연결과 신호 세기. */
public class SignalTest {
	private static final String LONG = "useful_copper_easy_redstone_test:long";
	private static final int[] COSTS = {3, 4, 6, 12};
	private static final int[] REACH = {60, 45, 30, 15};

	private void reach(final GameTestHelper test, final WeatherState age) {
		Bench bench = new Bench(test);
		int reach = REACH[age.ordinal()];
		for (int i = 0; i <= reach; i++) {
			bench.put(Bench.wire(null, age), new BlockPos(i + 1, 2, 1), Direction.DOWN);
		}

		bench.floorLever(new BlockPos(0, 2, 1));
		test.pullLever(new BlockPos(0, 2, 1));
		for (int i = 0; i <= reach; i++) {
			bench.same(bench.strength(new BlockPos(i + 1, 2, 1)), 15 - i * COSTS[age.ordinal()] / 12, age + " " + (i + 1) + "번째 칸의 세기");
		}

		bench.same(bench.strength(new BlockPos(reach, 2, 1)), 1, "닿는 마지막 칸");
		bench.same(bench.strength(new BlockPos(reach + 1, 2, 1)), 0, "그다음 칸");
		test.pullLever(new BlockPos(0, 2, 1));
		for (int i = 0; i <= reach; i++) {
			bench.same(bench.strength(new BlockPos(i + 1, 2, 1)), 0, "끈 뒤의 세기");
		}

		test.succeed();
	}

	@GameTest(structure = LONG)
	public void newWireReaches60(final GameTestHelper test) {
		this.reach(test, WeatherState.UNAFFECTED);
	}

	@GameTest(structure = LONG)
	public void exposedWireReaches45(final GameTestHelper test) {
		this.reach(test, WeatherState.EXPOSED);
	}

	@GameTest(structure = LONG)
	public void weatheredWireReaches30(final GameTestHelper test) {
		this.reach(test, WeatherState.WEATHERED);
	}

	@GameTest(structure = LONG)
	public void oxidizedWireReaches15(final GameTestHelper test) {
		this.reach(test, WeatherState.OXIDIZED);
	}

	@GameTest(structure = LONG)
	public void mixedRustAddsUpCellByCell(final GameTestHelper test) {
		Bench bench = new Bench(test);
		Random random = new Random(7);
		int[] ages = new int[40];
		for (int i = 0; i < ages.length; i++) {
			ages[i] = random.nextInt(4);
			bench.put(Bench.wire(null, WeatherState.values()[ages[i]]), new BlockPos(i + 1, 2, 1), Direction.DOWN);
		}

		bench.floorLever(new BlockPos(0, 2, 1));
		test.pullLever(new BlockPos(0, 2, 1));
		int cost = 0;
		for (int i = 0; i < ages.length; i++) {
			bench.same(bench.strength(new BlockPos(i + 1, 2, 1)), Math.max(0, 15 - cost / 12), (i + 1) + "번째 칸의 세기");
			cost += COSTS[ages[i]];
		}

		test.succeed();
	}

	@GameTest
	public void climbsWallsAndCeilingsAroundCorners(final GameTestHelper test) {
		Bench bench = new Bench(test);
		// 바닥에서 벽을 타고 올라 천장으로 간다
		bench.floorLever(new BlockPos(1, 2, 2));
		bench.wire(new BlockPos(2, 2, 2));
		bench.wire(new BlockPos(3, 2, 2));
		bench.wire(new BlockPos(3, 2, 2), Direction.EAST);
		bench.wire(new BlockPos(3, 3, 2), Direction.EAST);
		bench.wire(new BlockPos(3, 3, 2), Direction.UP);
		bench.wire(new BlockPos(2, 3, 2), Direction.UP);
		test.pullLever(new BlockPos(1, 2, 2));
		bench.same(bench.strength(new BlockPos(2, 3, 2), Direction.UP), 14, "천장 전선(여섯 번째 칸)");
		// 블록의 바깥 모서리를 돌아 옆면으로 내려간다
		bench.wire(new BlockPos(2, 2, 3));
		bench.wire(new BlockPos(2, 2, 4));
		bench.wire(new BlockPos(2, 1, 5), Direction.NORTH);
		bench.same(bench.strength(new BlockPos(2, 1, 5), Direction.NORTH), 15, "모서리를 돈 네 번째 칸");
		bench.stone(new BlockPos(2, 2, 5));
		bench.same(bench.strength(new BlockPos(2, 1, 5), Direction.NORTH), 0, "모서리가 막힌 뒤");
		test.setBlock(new BlockPos(2, 2, 5), Blocks.AIR);
		bench.same(bench.strength(new BlockPos(2, 1, 5), Direction.NORTH), 15, "모서리를 다시 연 뒤");
		test.succeed();
	}

	@GameTest
	public void differentColoursStayApart(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.floorLever(new BlockPos(1, 2, 2));
		bench.put(Bench.wire(DyeColor.RED, WeatherState.UNAFFECTED), new BlockPos(2, 2, 2), Direction.DOWN);
		bench.put(Bench.wire(DyeColor.RED, WeatherState.UNAFFECTED), new BlockPos(3, 2, 2), Direction.DOWN);
		bench.put(Bench.wire(DyeColor.BLUE, WeatherState.UNAFFECTED), new BlockPos(3, 2, 3), Direction.DOWN);
		bench.put(Bench.wire(DyeColor.BLUE, WeatherState.UNAFFECTED), new BlockPos(4, 2, 2), Direction.DOWN);
		bench.wire(new BlockPos(2, 2, 1));
		test.pullLever(new BlockPos(1, 2, 2));
		bench.same(bench.strength(new BlockPos(3, 2, 2)), 15, "같은 색");
		bench.same(bench.strength(new BlockPos(3, 2, 3)), 0, "옆의 다른 색");
		bench.same(bench.strength(new BlockPos(4, 2, 2)), 0, "앞의 다른 색");
		bench.same(bench.strength(new BlockPos(2, 2, 1)), 15, "피복이 없는 전선");
		test.succeed();
	}

	@GameTest
	public void worksWithLeverButtonLampAndPiston(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.floorLever(new BlockPos(1, 2, 2));
		bench.wire(new BlockPos(2, 2, 2));
		bench.wire(new BlockPos(3, 2, 2));
		bench.wire(new BlockPos(2, 2, 3));
		test.setBlock(new BlockPos(4, 2, 2), Blocks.REDSTONE_LAMP);
		test.setBlock(new BlockPos(2, 2, 4), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
		// 전선이 놓인 블록 아래의 램프도 켜진다
		test.setBlock(new BlockPos(2, 0, 2), Blocks.REDSTONE_LAMP);
		test.pullLever(new BlockPos(1, 2, 2));
		test.assertBlockProperty(new BlockPos(4, 2, 2), RedstoneLampBlock.LIT, true);
		test.assertBlockProperty(new BlockPos(2, 0, 2), RedstoneLampBlock.LIT, true);
		test.runAfterDelay(5, () -> {
			test.assertBlockProperty(new BlockPos(2, 2, 4), PistonBaseBlock.EXTENDED, true);
			test.pullLever(new BlockPos(1, 2, 2));
		});
		test.runAfterDelay(15, () -> {
			test.assertBlockProperty(new BlockPos(4, 2, 2), RedstoneLampBlock.LIT, false);
			test.assertBlockProperty(new BlockPos(2, 0, 2), RedstoneLampBlock.LIT, false);
			test.assertBlockProperty(new BlockPos(2, 2, 4), PistonBaseBlock.EXTENDED, false);
			bench.same(bench.strength(new BlockPos(3, 2, 2)), 0, "끈 뒤의 전선");
			test.succeed();
		});
	}

	@GameTest
	public void breakingTheWireTurnsThingsOff(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.wire(new BlockPos(2, 2, 2));
		bench.wire(new BlockPos(3, 2, 2));
		test.setBlock(new BlockPos(4, 2, 2), Blocks.REDSTONE_LAMP);
		test.setBlock(new BlockPos(3, 0, 2), Blocks.REDSTONE_LAMP);
		test.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
		test.assertBlockProperty(new BlockPos(4, 2, 2), RedstoneLampBlock.LIT, true);
		test.assertBlockProperty(new BlockPos(3, 0, 2), RedstoneLampBlock.LIT, true);
		test.setBlock(new BlockPos(3, 2, 2), Blocks.AIR);
		test.runAfterDelay(8, () -> {
			test.assertBlockProperty(new BlockPos(4, 2, 2), RedstoneLampBlock.LIT, false);
			test.assertBlockProperty(new BlockPos(3, 0, 2), RedstoneLampBlock.LIT, false);
			bench.wire(new BlockPos(3, 2, 2));
			test.assertBlockProperty(new BlockPos(4, 2, 2), RedstoneLampBlock.LIT, true);
			test.succeed();
		});
	}

	@GameTest
	public void dustAndWireIgnoreEachOther(final GameTestHelper test) {
		Bench bench = new Bench(test);
		// 전선 옆과, 전선이 놓인 블록 옆의 가루
		test.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
		bench.wire(new BlockPos(2, 2, 2));
		bench.stone(new BlockPos(3, 1, 2));
		test.setBlock(new BlockPos(3, 2, 2), Blocks.REDSTONE_WIRE);
		bench.stone(new BlockPos(2, 0, 3));
		test.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_WIRE);
		bench.same(bench.strength(new BlockPos(2, 2, 2)), 15, "켜진 전선");
		test.assertBlockProperty(new BlockPos(3, 2, 2), RedstoneWireBlock.POWER, 0);
		test.assertBlockProperty(new BlockPos(2, 1, 3), RedstoneWireBlock.POWER, 0);
		// 켜진 가루 옆과, 켜진 가루가 놓인 블록 위의 전선
		test.setBlock(new BlockPos(5, 2, 4), Blocks.REDSTONE_BLOCK);
		bench.stone(new BlockPos(5, 1, 5));
		test.setBlock(new BlockPos(5, 2, 5), Blocks.REDSTONE_WIRE);
		bench.wire(new BlockPos(4, 2, 5));
		bench.wire(new BlockPos(5, 0, 5), Direction.UP);
		test.assertBlockProperty(new BlockPos(5, 2, 5), RedstoneWireBlock.POWER, 15);
		bench.same(bench.strength(new BlockPos(4, 2, 5)), 0, "켜진 가루 옆의 전선");
		bench.same(bench.strength(new BlockPos(5, 0, 5), Direction.UP), 0, "켜진 가루 아래 블록의 전선");
		test.succeed();
	}

	@GameTest
	public void loopsTurnOff(final GameTestHelper test) {
		Bench bench = new Bench(test);
		for (BlockPos pos : BlockPos.betweenClosed(2, 2, 2, 5, 2, 5)) {
			bench.wire(pos.immutable());
		}

		bench.floorLever(new BlockPos(1, 2, 2));
		test.pullLever(new BlockPos(1, 2, 2));
		bench.same(bench.strength(new BlockPos(5, 2, 5)), 14, "여섯 칸 떨어진 전선");
		test.pullLever(new BlockPos(1, 2, 2));
		for (BlockPos pos : BlockPos.betweenClosed(2, 2, 2, 5, 2, 5)) {
			bench.same(bench.strength(pos), 0, "고리의 전선");
		}

		test.succeed();
	}

	/** 비교기는 세기가 바뀔 때마다, 전선에서 바로 읽을 때와 블록을 거쳐 읽을 때 모두 따라 바뀐다. */
	@GameTest(structure = "useful_copper_easy_redstone_test:long", maxTicks = 60)
	public void comparatorFollowsStrength(final GameTestHelper test) {
		Bench bench = new Bench(test);
		for (int z : new int[] {1, 3}) {
			for (int x = 0; x <= 6; x++) {
				test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}

			for (int x = 1; x <= 4; x++) {
				bench.put(Bench.wire(null, WeatherState.OXIDIZED), new BlockPos(x, 1, z), Direction.DOWN);
			}
		}

		var comparator = Blocks.COMPARATOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
		BlockPos direct = new BlockPos(5, 1, 1);
		BlockPos through = new BlockPos(6, 1, 3);
		test.setBlock(direct, comparator);
		test.setBlock(new BlockPos(5, 1, 3), Blocks.STONE);
		test.setBlock(through, comparator);
		int[] strengths = {15, 9, 5, 12, 0};
		for (int i = 0; i < strengths.length; i++) {
			int strength = strengths[i];
			test.runAfterDelay(1 + i * 6, () -> {
				for (int z : new int[] {1, 3}) {
					test.setBlock(new BlockPos(0, 1, z), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
				}
			});
			test.runAfterDelay(6 + i * 6, () -> {
				for (BlockPos pos : List.of(direct, through)) {
					bench.same(test.getBlockEntity(pos, ComparatorBlockEntity.class).getOutputSignal(), Math.max(0, strength - 3), "세기 " + strength + "일 때의 비교기");
				}
			});
		}

		test.runAfterDelay(1 + strengths.length * 6, test::succeed);
	}

	/** 꽉 찬 블록이면 모양을 따지지 않고 전선을 붙일 수 있다고 본다. 모든 블록에서 바닐라의 답과 같아야 한다. */
	@GameTest
	public void fullBlocksAlwaysHoldWires(final GameTestHelper test) {
		int full = 0;
		for (var state : Block.BLOCK_STATE_REGISTRY) {
			if (state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
				full++;
				for (Direction face : Direction.values()) {
					test.assertTrue(MultifaceBlock.canAttachTo(EmptyBlockGetter.INSTANCE, face, BlockPos.ZERO, state), "붙일 수 없는 꽉 찬 블록: " + state);
				}
			}
		}

		test.assertTrue(full > 1000, "살펴본 블록이 너무 적다: " + full);
		test.succeed();
	}
}
