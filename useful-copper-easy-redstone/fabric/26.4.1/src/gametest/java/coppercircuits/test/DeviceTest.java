package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.device.TerminalBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;

/** 단자와 구리 중계기, 직접 잇기. */
public class DeviceTest {
	private static final String LONG = "useful_copper_easy_redstone_test:long";

	private static void dust(final Bench bench, final BlockPos pos) {
		if (bench.state(pos.below()).isAir()) {
			bench.stone(pos.below());
		}

		bench.test.setBlock(pos, Blocks.REDSTONE_WIRE);
	}

	private static void toggleTerminal(final Bench bench, final BlockPos pos) {
		bench.player.setShiftKeyDown(true);
		bench.use(ItemStack.EMPTY, pos, Direction.DOWN);
		bench.player.setShiftKeyDown(false);
	}

	/** 세기 5인 가루를 입력 단자로 받으면 새 전선 20칸까지 간다. */
	@GameTest(structure = LONG)
	public void terminalPassesStrengthUnchanged(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.floorLever(new BlockPos(0, 2, 1));
		for (int i = 1; i <= 11; i++) {
			dust(bench, new BlockPos(i, 2, 1));
		}

		BlockPos terminal = new BlockPos(12, 2, 1);
		bench.device(Content.TERMINAL, terminal, Direction.EAST);
		for (int i = 13; i <= 33; i++) {
			bench.wire(new BlockPos(i, 2, 1));
		}

		test.pullLever(new BlockPos(0, 2, 1));
		test.assertBlockProperty(new BlockPos(11, 2, 1), RedstoneWireBlock.POWER, 5);
		bench.same(bench.strength(new BlockPos(13, 2, 1)), 0, "잇기 전의 전선");
		bench.link(new BlockPos(13, 2, 1), terminal);
		bench.same(bench.strength(new BlockPos(13, 2, 1)), 5, "단자를 거친 세기");
		bench.same(bench.strength(new BlockPos(32, 2, 1)), 1, "스무 번째 칸");
		bench.same(bench.strength(new BlockPos(33, 2, 1)), 0, "스물한 번째 칸");
		test.pullLever(new BlockPos(0, 2, 1));
		bench.same(bench.strength(new BlockPos(13, 2, 1)), 0, "끈 뒤의 전선");
		test.pullLever(new BlockPos(0, 2, 1));
		bench.same(bench.strength(new BlockPos(13, 2, 1)), 5, "다시 켠 전선");
		bench.link(new BlockPos(13, 2, 1), terminal);
		bench.same(bench.strength(new BlockPos(13, 2, 1)), 0, "끊은 뒤의 전선");
		test.succeed();
	}

	@GameTest
	public void outputTerminalFeedsDust(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.floorLever(new BlockPos(1, 2, 2));
		for (int i = 2; i <= 3; i++) {
			bench.put(Bench.wire(null, WeatherState.OXIDIZED), new BlockPos(i, 2, 2), Direction.DOWN);
		}

		BlockPos terminal = new BlockPos(4, 2, 2);
		bench.device(Content.TERMINAL, terminal, Direction.WEST);
		dust(bench, new BlockPos(5, 2, 2));
		dust(bench, new BlockPos(6, 2, 2));
		bench.link(new BlockPos(3, 2, 2), terminal);
		test.pullLever(new BlockPos(1, 2, 2));
		test.assertBlockProperty(new BlockPos(5, 2, 2), RedstoneWireBlock.POWER, 0);
		toggleTerminal(bench, terminal);
		test.assertBlockProperty(terminal, TerminalBlock.INPUT, false);
		test.assertBlockProperty(new BlockPos(5, 2, 2), RedstoneWireBlock.POWER, 14);
		test.assertBlockProperty(new BlockPos(6, 2, 2), RedstoneWireBlock.POWER, 13);
		test.pullLever(new BlockPos(1, 2, 2));
		test.assertBlockProperty(new BlockPos(5, 2, 2), RedstoneWireBlock.POWER, 0);
		bench.same(bench.strength(new BlockPos(3, 2, 2)), 0, "끈 뒤의 전선");
		test.pullLever(new BlockPos(1, 2, 2));
		test.assertBlockProperty(new BlockPos(5, 2, 2), RedstoneWireBlock.POWER, 14);
		test.setBlock(terminal, Blocks.AIR);
		test.assertBlockProperty(new BlockPos(5, 2, 2), RedstoneWireBlock.POWER, 0);
		test.succeed();
	}

	/** 뒤집은 단자가 자기가 낸 신호로 계속 켜져 있으면 안 된다. */
	@GameTest
	public void togglingNeverLatches(final GameTestHelper test) {
		Bench bench = new Bench(test);
		test.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
		dust(bench, new BlockPos(2, 2, 2));
		BlockPos terminal = new BlockPos(3, 2, 2);
		bench.device(Content.TERMINAL, terminal, Direction.EAST);
		bench.wire(new BlockPos(4, 2, 2));
		bench.link(new BlockPos(4, 2, 2), terminal);
		bench.same(bench.strength(new BlockPos(4, 2, 2)), 15, "입력 단자를 거친 전선");
		toggleTerminal(bench, terminal);
		bench.same(bench.strength(new BlockPos(4, 2, 2)), 0, "출력으로 바꾼 뒤의 전선");
		test.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
		test.assertBlockProperty(new BlockPos(2, 2, 2), RedstoneWireBlock.POWER, 0);
		test.succeed();
	}

	@GameTest
	public void repeaterRestoresStrengthOneWay(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.floorLever(new BlockPos(0, 2, 2));
		for (int i = 1; i <= 3; i++) {
			bench.put(Bench.wire(null, WeatherState.OXIDIZED), new BlockPos(i, 2, 2), Direction.DOWN);
		}

		BlockPos repeater = new BlockPos(4, 2, 2);
		bench.device(Content.REPEATER, repeater, Direction.EAST);
		bench.wire(new BlockPos(5, 2, 2));
		test.setBlock(new BlockPos(6, 2, 2), Blocks.REDSTONE_LAMP);
		bench.wire(new BlockPos(4, 2, 3));
		bench.link(new BlockPos(3, 2, 2), repeater);
		bench.link(new BlockPos(5, 2, 2), repeater);
		bench.link(new BlockPos(4, 2, 3), repeater);
		bench.same(bench.strand(new BlockPos(4, 2, 3), Direction.DOWN).isLinked(Direction.NORTH), false, "옆면은 이을 수 없음");
		test.pullLever(new BlockPos(0, 2, 2));
		bench.same(bench.strength(new BlockPos(3, 2, 2)), 13, "중계기로 들어가는 세기");
		bench.same(bench.strength(new BlockPos(5, 2, 2)), 0, "0.1초가 지나기 전");
		test.runAfterDelay(1, () -> bench.same(bench.strength(new BlockPos(5, 2, 2)), 0, "1틱 뒤"));
		test.runAfterDelay(3, () -> {
			bench.same(bench.strength(new BlockPos(5, 2, 2)), 15, "중계기를 거친 세기");
			test.assertBlockProperty(new BlockPos(6, 2, 2), RedstoneLampBlock.LIT, true);
			test.pullLever(new BlockPos(0, 2, 2));
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(new BlockPos(5, 2, 2)), 0, "끈 뒤");
			test.assertBlockProperty(new BlockPos(6, 2, 2), RedstoneLampBlock.LIT, false);
			// 앞쪽에서 넣은 신호는 뒤로 가지 않는다
			test.setBlock(new BlockPos(5, 2, 3), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(18, () -> {
			bench.same(bench.strength(new BlockPos(5, 2, 2)), 15, "앞쪽 전선");
			bench.same(bench.strength(new BlockPos(3, 2, 2)), 0, "뒤쪽 전선");
			test.succeed();
		});
	}

	@GameTest
	public void touchingWithoutLinkingDoesNothing(final GameTestHelper test) {
		Bench bench = new Bench(test);
		test.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
		bench.wire(new BlockPos(2, 2, 2));
		BlockPos repeater = new BlockPos(3, 2, 2);
		bench.device(Content.REPEATER, repeater, Direction.EAST);
		bench.wire(new BlockPos(4, 2, 2));
		bench.link(new BlockPos(4, 2, 2), repeater);
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(new BlockPos(4, 2, 2)), 0, "잇지 않은 입력");
			bench.link(new BlockPos(2, 2, 2), repeater);
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(new BlockPos(4, 2, 2)), 15, "이은 뒤");
			test.setBlock(repeater, Blocks.AIR);
			bench.same(bench.strength(new BlockPos(4, 2, 2)), 0, "중계기를 없앤 뒤");
			bench.same(bench.strand(new BlockPos(4, 2, 2), Direction.DOWN).isLinked(Direction.WEST), false, "없앤 중계기와의 연결");
			test.succeed();
		});
	}
}
