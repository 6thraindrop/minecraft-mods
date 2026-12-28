package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.device.Gate;
import coppercircuits.device.GateBlockEntity;
import coppercircuits.device.GateKind;
import coppercircuits.device.GateLink;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 소자 일곱 가지의 판과 블록. */
public class GateTest {
	/** 가운데 소자는 동쪽이 앞이다. 뒤(서), 왼쪽(북), 오른쪽(남)에 입력 전선이 온다. */
	private static final BlockPos GATE = new BlockPos(4, 2, 4);
	private static final BlockPos OUT = GATE.east();
	private static final BlockPos BACK = GATE.west();
	private static final BlockPos LEFT = GATE.north();
	private static final BlockPos RIGHT = GATE.south();

	/** 소자와 전선을 놓는다. 각 입력의 신호는 전선 바깥쪽에 레드스톤 블록을 놓아 켠다. */
	private static Bench board(final GameTestHelper test, final Block block, final BlockPos... inputs) {
		Bench bench = new Bench(test);
		bench.device(block, GATE, Direction.EAST);
		bench.wire(OUT);
		bench.link(OUT, GATE);
		for (BlockPos input : inputs) {
			bench.wire(input);
			bench.link(input, GATE);
		}

		return bench;
	}

	private static void power(final Bench bench, final BlockPos input, final boolean on) {
		Direction out = Direction.getNearest(input.subtract(GATE), Direction.UP);
		bench.test.setBlock(input.relative(out), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	private static GateBlockEntity entity(final Bench bench) {
		return Gate.entity(bench.test.getLevel(), bench.test.absolutePos(GATE));
	}

	/** 네 가지 입력을 차례로 넣어 본다. expected는 (뒤, 왼쪽)이 00, 01, 10, 11일 때의 세기다. */
	private static void truth(final GameTestHelper test, final Block block, final int... expected) {
		Bench bench = board(test, block, BACK, LEFT);
		for (int i = 0; i < 4; i++) {
			int step = i;
			test.runAfterDelay(1 + i * 5L, () -> {
				power(bench, BACK, (step & 2) != 0);
				power(bench, LEFT, (step & 1) != 0);
			});
			test.runAfterDelay(5 + i * 5L, () -> bench.same(bench.strength(OUT), expected[step], "입력 " + step + "의 출력"));
		}

		test.runAfterDelay(22, test::succeed);
	}

	@GameTest(maxTicks = 60)
	public void andPlate(final GameTestHelper test) {
		truth(test, Content.GATE_PLATES.get(GateKind.AND), 0, 0, 0, 15);
	}

	@GameTest(maxTicks = 60)
	public void orPlate(final GameTestHelper test) {
		truth(test, Content.GATE_PLATES.get(GateKind.OR), 0, 15, 15, 15);
	}

	@GameTest(maxTicks = 60)
	public void xorPlate(final GameTestHelper test) {
		truth(test, Content.GATE_PLATES.get(GateKind.XOR), 0, 15, 15, 0);
	}

	@GameTest(maxTicks = 60)
	public void andBlock(final GameTestHelper test) {
		truth(test, Content.GATE_CUBES.get(GateKind.AND), 0, 0, 0, 15);
	}

	@GameTest(maxTicks = 60)
	public void orBlock(final GameTestHelper test) {
		truth(test, Content.GATE_CUBES.get(GateKind.OR), 0, 15, 15, 15);
	}

	@GameTest(maxTicks = 60)
	public void xorBlock(final GameTestHelper test) {
		truth(test, Content.GATE_CUBES.get(GateKind.XOR), 0, 15, 15, 0);
	}

	@GameTest(maxTicks = 60)
	public void notInvertsAndTakesOneInput(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.NOT), BACK);
		bench.wire(LEFT);
		bench.link(LEFT, GATE);
		bench.same(bench.strand(LEFT, Direction.DOWN).isLinked(Direction.SOUTH), false, "NOT의 두 번째 입력");
		test.runAfterDelay(4, () -> {
			bench.same(bench.strength(OUT), 15, "입력이 꺼진 NOT");
			power(bench, BACK, true);
		});
		test.runAfterDelay(5, () -> bench.same(bench.strength(OUT), 15, "0.05초 뒤"));
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(OUT), 0, "입력이 켜진 NOT");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void xorTakesTwoInputs(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.XOR), BACK, LEFT, RIGHT);
		bench.same(bench.strand(LEFT, Direction.DOWN).isLinked(Direction.SOUTH), true, "XOR의 두 번째 입력");
		bench.same(bench.strand(RIGHT, Direction.DOWN).isLinked(Direction.NORTH), false, "XOR의 세 번째 입력");
		// 하나를 끊으면 다시 이을 수 있다
		bench.link(BACK, GATE);
		bench.link(RIGHT, GATE);
		bench.same(bench.strand(RIGHT, Direction.DOWN).isLinked(Direction.NORTH), true, "하나를 끊고 이은 입력");
		test.succeed();
	}

	/** 가장 센 입력을 내보내고, 이은 전선 가운데 하나가 없어지면 나머지로 다시 계산한다. */
	@GameTest(maxTicks = 60)
	public void strongestInputAndBrokenWires(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.AND), LEFT, RIGHT);
		// 산화된 전선을 세 칸 지나 세기 12로 들어온다
		BlockPos[] path = {new BlockPos(3, 2, 6), new BlockPos(2, 2, 6), new BlockPos(1, 2, 6)};
		bench.wire(new BlockPos(4, 2, 6));
		for (BlockPos pos : path) {
			bench.put(Bench.wire(null, WeatherState.OXIDIZED), pos, Direction.DOWN);
		}

		test.setBlock(new BlockPos(0, 2, 6), Blocks.REDSTONE_BLOCK);
		bench.same(bench.strength(RIGHT), 12, "멀리서 온 입력");
		test.runAfterDelay(4, () -> {
			bench.same(bench.strength(OUT), 0, "하나만 켜진 AND");
			test.setBlock(LEFT, Blocks.AIR);
		});
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(OUT), 12, "꺼진 전선을 없앤 AND");
			bench.wire(LEFT);
			bench.link(LEFT, GATE);
			power(bench, LEFT, true);
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(OUT), 15, "가장 센 입력");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void touchingWiresAreNotCounted(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.AND), BACK);
		bench.wire(LEFT);
		power(bench, BACK, true);
		test.runAfterDelay(4, () -> {
			bench.same(bench.strength(OUT), 15, "잇지 않은 전선을 뺀 AND");
			bench.link(LEFT, GATE);
		});
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(OUT), 0, "꺼진 전선을 이은 AND");
			test.succeed();
		});
	}

	private static void latch(final GameTestHelper test, final Block block) {
		Bench bench = board(test, block, BACK, LEFT);
		GateBlockEntity gate = entity(bench);
		bench.same(gate.isSecond(new GateLink(Direction.WEST, Direction.DOWN)), false, "첫 전선은 켜기");
		bench.same(gate.isSecond(new GateLink(Direction.NORTH, Direction.DOWN)), true, "둘째 전선은 끄기");
		power(bench, BACK, true);
		test.runAfterDelay(4, () -> power(bench, BACK, false));
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(OUT), 15, "켜기 신호를 기억한 래치");
			var level = test.getLevel();
			var tag = gate.saveWithFullMetadata(level.registryAccess());
			GateBlockEntity copy = (GateBlockEntity)BlockEntity.loadStatic(gate.getBlockPos(), gate.getBlockState(), tag, level.registryAccess());
			bench.same(copy.output(), 15, "저장했다가 읽은 래치의 출력");
			bench.same(copy.isSecond(new GateLink(Direction.NORTH, Direction.DOWN)), true, "저장했다가 읽은 역할");
			power(bench, LEFT, true);
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(OUT), 0, "끈 래치");
			power(bench, BACK, true);
		});
		test.runAfterDelay(16, () -> {
			bench.same(bench.strength(OUT), 0, "켜기와 끄기가 함께 들어온 래치");
			power(bench, BACK, false);
			power(bench, LEFT, false);
		});
		test.runAfterDelay(20, () -> {
			bench.same(bench.strength(OUT), 0, "둘 다 끈 래치");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void latchPlate(final GameTestHelper test) {
		latch(test, Content.GATE_PLATES.get(GateKind.LATCH));
	}

	@GameTest(maxTicks = 60)
	public void latchBlock(final GameTestHelper test) {
		latch(test, Content.GATE_CUBES.get(GateKind.LATCH));
	}

	private static void eachTick(final GameTestHelper test, final int from, final int to, final IntConsumer action) {
		for (int tick = from; tick < to; tick++) {
			int now = tick;
			test.runAfterDelay(tick, () -> action.accept(now));
		}
	}

	/** 간격과 켜지는 길이를 틱마다 재고, 입력이 들어오는 동안 멈추는지 본다. 뒤에 이은 OR도 같은 길이로 켜져야 한다. */
	@GameTest(maxTicks = 200)
	public void timerPulsesAndPauses(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.TIMER), LEFT);
		BlockPos or = OUT.east();
		bench.device(Content.GATE_PLATES.get(GateKind.OR), or, Direction.EAST);
		bench.link(OUT, or);
		entity(bench).configure(test.getLevel(), 1, Set.of());
		bench.same(entity(bench).setting(), 4, "가장 짧은 간격(0.2초)");
		entity(bench).configure(test.getLevel(), 5000, Set.of());
		bench.same(entity(bench).setting(), 1200, "가장 긴 간격(60초)");
		entity(bench).configure(test.getLevel(), 10, Set.of());
		boolean[] timer = new boolean[120];
		boolean[] after = new boolean[120];
		eachTick(test, 1, 120, tick -> {
			timer[tick] = bench.strength(OUT) == 15;
			after[tick] = bench.state(or).getValue(BlockStateProperties.POWERED);
		});
		test.runAfterDelay(60, () -> power(bench, LEFT, true));
		test.runAfterDelay(90, () -> power(bench, LEFT, false));
		test.runAfterDelay(121, () -> {
			int first = 1;
			while (!timer[first]) {
				first++;
			}

			for (int tick = first; tick < 60; tick++) {
				bench.same(timer[tick], (tick - first) % 10 < 2, tick + "틱의 타이머");
				if (tick >= first + 2) {
					bench.same(after[tick], timer[tick - 2], tick + "틱의 OR");
				}
			}

			for (int tick = 64; tick < 90; tick++) {
				bench.same(timer[tick], false, "멈춘 동안 " + tick + "틱의 타이머");
			}

			int pulses = 0;
			for (int tick = 91; tick < 120; tick++) {
				pulses += timer[tick] && !timer[tick - 1] ? 1 : 0;
			}

			bench.same(pulses >= 2, true, "다시 도는 타이머");
			test.succeed();
		});
	}

	private static void counter(final GameTestHelper test, final Block block) {
		Bench bench = board(test, block, BACK, LEFT);
		GateBlockEntity gate = entity(bench);
		gate.configure(test.getLevel(), 3, Set.of(new GateLink(Direction.NORTH, Direction.DOWN)));
		boolean[] on = new boolean[60];
		eachTick(test, 1, 60, tick -> on[tick] = bench.strength(OUT) > 0);
		// 두 번 세고 되돌린 다음, 세 번 센다
		int[] counts = {2, 6, 18, 22, 26};
		for (int tick : counts) {
			test.runAfterDelay(tick, () -> power(bench, BACK, true));
			test.runAfterDelay(tick + 2, () -> power(bench, BACK, false));
		}

		test.runAfterDelay(9, () -> bench.same(gate.count(), 2, "두 번 센 카운터"));
		test.runAfterDelay(10, () -> power(bench, LEFT, true));
		test.runAfterDelay(12, () -> {
			bench.same(gate.count(), 0, "되돌린 카운터");
			power(bench, LEFT, false);
		});
		test.runAfterDelay(24, () -> {
			bench.same(gate.count(), 2, "다시 두 번 센 카운터");
			var level = test.getLevel();
			var tag = gate.saveWithFullMetadata(level.registryAccess());
			GateBlockEntity copy = (GateBlockEntity)BlockEntity.loadStatic(gate.getBlockPos(), gate.getBlockState(), tag, level.registryAccess());
			bench.same(copy.count(), 2, "저장했다가 읽은 횟수");
			bench.same(copy.setting(), 3, "저장했다가 읽은 설정");
		});
		test.runAfterDelay(55, () -> {
			int length = 0;
			for (int tick = 1; tick < 55; tick++) {
				length += on[tick] ? 1 : 0;
				bench.same(on[tick] && tick < 28, false, "다 세기 전 " + tick + "틱의 출력");
			}

			bench.same(length, 2, "신호가 켜진 틱 수");
			bench.same(gate.count(), 0, "다 센 뒤의 횟수");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void counterPlate(final GameTestHelper test) {
		counter(test, Content.GATE_PLATES.get(GateKind.COUNTER));
	}

	@GameTest(maxTicks = 100)
	public void counterBlock(final GameTestHelper test) {
		counter(test, Content.GATE_CUBES.get(GateKind.COUNTER));
	}

	/** 이미 켜진 전선을 이어도 한 번으로 세지 않는다. */
	@GameTest(maxTicks = 60)
	public void linkingLitWireIsNotACount(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.COUNTER));
		bench.wire(BACK);
		power(bench, BACK, true);
		bench.link(BACK, GATE);
		bench.same(entity(bench).count(), 0, "켜진 전선을 이은 카운터");
		power(bench, BACK, false);
		power(bench, BACK, true);
		bench.same(entity(bench).count(), 1, "껐다 켠 카운터");
		test.succeed();
	}

	/** 블록은 다섯 면에서 받고, 겉면에 붙은 전선도 이을 수 있다. 잇지 않은 신호는 블록을 지나가지 않는다. */
	@GameTest(maxTicks = 60)
	public void cubeTakesFiveSidesAndLeaksNothing(final GameTestHelper test) {
		Block cube = Content.GATE_CUBES.get(GateKind.AND);
		Bench bench = board(test, cube, BACK, LEFT, RIGHT);
		bench.same(bench.state(GATE).getValue(BlockStateProperties.FACING), Direction.EAST, "블록의 앞");
		// 윗면에 붙은 전선과, 아래쪽 칸의 벽에 붙은 전선
		bench.wire(GATE.above());
		test.setBlock(GATE.below(), Blocks.AIR);
		bench.wire(GATE.below(), Direction.NORTH);
		test.setBlock(GATE.above().north(), Blocks.REDSTONE_BLOCK);
		test.setBlock(GATE.above().south(), Blocks.REDSTONE_LAMP);
		test.setBlock(new BlockPos(3, 3, 4), Blocks.REDSTONE_LAMP);
		bench.same(bench.strength(GATE.above()), 15, "겉면에 붙은 전선");
		for (BlockPos input : new BlockPos[] {BACK, LEFT, RIGHT}) {
			bench.same(bench.strength(input), 0, "블록 건너의 전선");
		}

		bench.link(GATE.above(), Direction.DOWN, GATE);
		bench.link(GATE.below(), Direction.NORTH, GATE);
		bench.same(entity(bench).inputs(test.getLevel()).size(), 5, "이은 입력 수");
		for (BlockPos input : new BlockPos[] {BACK, LEFT, RIGHT}) {
			power(bench, input, true);
		}

		test.runAfterDelay(4, () -> {
			bench.same(bench.strength(OUT), 0, "아래쪽 입력이 꺼진 AND");
			bench.stone(new BlockPos(5, 1, 4));
			test.setBlock(GATE.below(2), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(GATE.below(), Direction.NORTH), 15, "아래쪽 입력");
			bench.same(bench.strength(OUT), 15, "다섯 입력이 모두 켜진 AND");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void cubeCanFaceUp(final GameTestHelper test) {
		Bench bench = new Bench(test);
		test.setBlock(GATE, Content.GATE_CUBES.get(GateKind.OR).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
		bench.wire(GATE.above());
		bench.link(GATE.above(), GATE);
		bench.wire(BACK);
		bench.link(BACK, GATE);
		test.setBlock(GATE.above().north(), Blocks.REDSTONE_LAMP);
		power(bench, BACK, true);
		test.runAfterDelay(4, () -> {
			bench.same(bench.strength(GATE.above()), 15, "위로 나온 출력");
			test.assertBlockProperty(GATE.above().north(), RedstoneLampBlock.LIT, true);
			test.succeed();
		});
	}

	/** 출력을 입력으로 되돌린 NOT은 멈추지 않고 0.1초마다 깜빡인다. */
	@GameTest(maxTicks = 60)
	public void feedbackBlinks(final GameTestHelper test) {
		Bench bench = board(test, Content.GATE_PLATES.get(GateKind.NOT), LEFT);
		bench.wire(new BlockPos(5, 2, 3));
		boolean[] on = new boolean[30];
		eachTick(test, 1, 30, tick -> on[tick] = bench.strength(LEFT) > 0);
		test.runAfterDelay(31, () -> {
			for (int tick = 10; tick < 30; tick++) {
				bench.same(on[tick], !on[tick - 2], tick + "틱의 깜빡임");
			}

			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void gateRecipes(final GameTestHelper test) {
		Bench bench = new Bench(test);
		ItemStack dust = new ItemStack(Items.REDSTONE);
		ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
		ItemStack none = ItemStack.EMPTY;
		for (GateKind kind : GateKind.values()) {
			Item extra = switch (kind) {
				case AND, NOT, LATCH -> Items.REDSTONE_TORCH;
				case OR -> Items.REPEATER;
				case XOR -> Items.COMPARATOR;
				case TIMER -> Items.CLOCK;
				case COUNTER -> Items.COPPER_BULB.weathering().unaffected();
			};
			int count = switch (kind) {
				case AND -> 3;
				case NOT, TIMER -> 1;
				default -> 2;
			};
			ItemStack part = new ItemStack(extra);
			Item plate = Content.GATE_PLATES.get(kind).asItem();
			Item cube = Content.GATE_CUBES.get(kind).asItem();
			CareTest.expect(bench, CareTest.craft(test, 3, 2, List.of(count > 1 ? part : none, count == 2 ? none : part, count > 1 ? part : none, dust, ingot, dust)), plate, 1);
			CareTest.expect(bench, CareTest.craft(test, 3, 3, Stream.concat(Collections.nCopies(8, new ItemStack(plate)).stream(), Stream.of(none)).toList()), cube, 1);
			CareTest.expect(bench, CareTest.craft(test, 1, 1, List.of(new ItemStack(cube))), plate, 8);
		}

		test.succeed();
	}
}
