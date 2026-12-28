package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.radio.AntennaBlock;
import coppercircuits.radio.RadioBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 무선 신호의 규칙.
 * 시험은 한 월드에서 나란히 돌아가므로, 서로 섞이지 않게 시험마다 다른 채널을 쓴다.
 */
public class RadioTest {
	private static final String LONG = "useful_copper_easy_redstone_test:long";

	/** 켜진 송신기: 레드스톤 블록, 전선, 송신기를 동쪽으로 나란히 놓는다. */
	private static BlockPos transmitter(final Bench bench, final int x, final int z, final int channel) {
		return transmitter(bench, new BlockPos(x, 2, z), channel);
	}

	private static BlockPos transmitter(final Bench bench, final BlockPos pos, final int channel) {
		bench.device(Content.TRANSMITTER, pos, Direction.EAST);
		tune(bench, pos, channel);
		bench.wire(pos.west());
		bench.link(pos.west(), pos);
		bench.test.setBlock(pos.west(2), Blocks.REDSTONE_BLOCK);
		return pos;
	}

	/** 수신기와, 동쪽에 이은 전선. @return 전선의 자리 */
	private static BlockPos receiver(final Bench bench, final int x, final int z, final int channel) {
		BlockPos pos = new BlockPos(x, 2, z);
		bench.device(Content.RECEIVER, pos, Direction.EAST);
		tune(bench, pos, channel);
		bench.wire(pos.east());
		bench.link(pos.east(), pos);
		return pos.east();
	}

	private static void tune(final Bench bench, final BlockPos pos, final int channel) {
		bench.test.setBlock(pos, bench.state(pos).setValue(RadioBlock.CHANNEL, channel));
	}

	private static void antenna(final Bench bench, final BlockPos transmitter, final int height, final Block block) {
		bench.put(new ItemStack(block), transmitter.above(height), Direction.DOWN);
	}

	/** 멀수록 약해지고, 32칸 끝에서 0이 된다. 채널이 다르면 받지 못한다. */
	@GameTest(structure = LONG, maxTicks = 60)
	public void fadesWithDistance(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos transmitter = transmitter(bench, 3, 1, 11);
		BlockPos near = receiver(bench, 5, 1, 11);
		BlockPos middle = receiver(bench, 19, 1, 11);
		BlockPos last = receiver(bench, 32, 1, 11);
		BlockPos beyond = receiver(bench, 35, 1, 11);
		BlockPos other = receiver(bench, 7, 3, 12);
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(near), 15, "2칸 떨어진 수신기");
			bench.same(bench.strength(middle), 8, "16칸 떨어진 수신기");
			bench.same(bench.strength(last), 2, "29칸 떨어진 수신기");
			bench.same(bench.strength(beyond), 0, "32칸 떨어진 수신기");
			bench.same(bench.strength(other), 0, "채널이 다른 수신기");
			bench.same(bench.state(transmitter).getValue(BlockStateProperties.POWERED), true, "켜진 송신기");
			tune(bench, other.west(), 11);
			test.setBlock(transmitter.west(2), Blocks.AIR);
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(near), 0, "송신기가 꺼진 뒤");
			bench.same(bench.strength(other), 0, "채널을 맞췄지만 송신기가 꺼짐");
			test.setBlock(transmitter.west(2), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(18, () -> {
			bench.same(bench.strength(other), 13, "채널을 맞춘 수신기");
			test.setBlock(transmitter, Blocks.AIR);
		});
		test.runAfterDelay(24, () -> {
			bench.same(bench.strength(near), 0, "송신기를 없앤 뒤");
			test.succeed();
		});
	}

	/** 약한 신호는 그만큼 짧게 간다. */
	@GameTest(structure = LONG, maxTicks = 60)
	public void weakSignalsReachLess(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos transmitter = new BlockPos(30, 2, 1);
		bench.device(Content.TRANSMITTER, transmitter, Direction.EAST);
		tune(bench, transmitter, 13);
		// 산화된 전선 11칸을 지나 세기 5가 들어간다
		for (int x = 19; x <= 29; x++) {
			bench.put(Bench.wire(null, WeatherState.OXIDIZED), new BlockPos(x, 2, 1), Direction.DOWN);
		}

		test.setBlock(new BlockPos(18, 2, 1), Blocks.REDSTONE_BLOCK);
		bench.link(transmitter.west(), transmitter);
		BlockPos near = receiver(bench, 38, 1, 13);
		BlockPos far = receiver(bench, 41, 1, 13);
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(transmitter.west()), 5, "송신기에 들어가는 세기");
			bench.same(bench.strength(near), 2, "8칸 떨어진 수신기");
			bench.same(bench.strength(far), 0, "11칸 떨어진 수신기");
			test.succeed();
		});
	}

	/** 안테나마다 32칸씩 늘고, 녹슬면 덜 늘어난다. */
	@GameTest(structure = LONG, maxTicks = 80)
	public void antennasExtendRange(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos transmitter = transmitter(bench, new BlockPos(3, 1, 1), 14);
		BlockPos far = receiver(bench, 63, 1, 14);
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(far), 0, "안테나가 없을 때 60칸");
			antenna(bench, transmitter, 1, Content.ANTENNAS.get(WeatherState.UNAFFECTED));
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(far), 1, "안테나 1개(64칸)로 60칸");
			antenna(bench, transmitter, 2, Content.ANTENNAS.get(WeatherState.UNAFFECTED));
			antenna(bench, transmitter, 3, Content.WAXED_ANTENNAS.get(WeatherState.UNAFFECTED));
		});
		test.runAfterDelay(18, () -> {
			bench.same(bench.strength(far), 8, "안테나 3개(128칸)로 60칸");
			// 산화된 것 하나로 바꾸면 32+32+32+8 = 104칸
			test.setBlock(transmitter.above(3), Content.ANTENNAS.get(WeatherState.OXIDIZED));
		});
		test.runAfterDelay(24, () -> {
			bench.same(bench.strength(far), 7, "하나가 산화된 안테나 3개(104칸)로 60칸");
			// 아래를 없애면 위의 것도 떨어진다
			test.setBlock(transmitter.above(1), Blocks.AIR);
		});
		test.runAfterDelay(32, () -> {
			test.assertBlockPresent(Blocks.AIR, transmitter.above(3));
			bench.same(bench.strength(far), 0, "안테나를 없앤 뒤");
			test.succeed();
		});
	}

	/** 송신기 위에만, 4개까지만 쌓인다. 벌집으로 밀랍을 바르고 도끼로 긁을 수 있다. */
	@GameTest(maxTicks = 40)
	public void antennaStackingAndCare(final GameTestHelper test) {
		Bench bench = new Bench(test);
		Block fresh = Content.ANTENNAS.get(WeatherState.UNAFFECTED);
		BlockPos transmitter = new BlockPos(1, 1, 1);
		test.setBlock(transmitter, Content.TRANSMITTER);
		for (int i = 1; i <= 5; i++) {
			antenna(bench, transmitter, i, fresh);
		}

		test.assertBlockPresent(fresh, transmitter.above(4));
		test.assertBlockPresent(Blocks.AIR, transmitter.above(5));
		test.setBlock(new BlockPos(4, 1, 1), Content.RECEIVER);
		antenna(bench, new BlockPos(4, 1, 1), 1, fresh);
		test.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 1));
		antenna(bench, new BlockPos(4, 1, 4), 1, fresh);
		test.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 4));

		BlockPos top = transmitter.above(4);
		AntennaBlock weathered = Content.ANTENNAS.get(WeatherState.WEATHERED);
		test.setBlock(top, weathered);
		this.useOn(bench, new ItemStack(Items.HONEYCOMB), top);
		test.assertBlockPresent(Content.WAXED_ANTENNAS.get(WeatherState.WEATHERED), top);
		this.useOn(bench, new ItemStack(Items.IRON_AXE), top);
		test.assertBlockPresent(weathered, top);
		this.useOn(bench, new ItemStack(Items.IRON_AXE), top);
		test.assertBlockPresent(Content.ANTENNAS.get(WeatherState.EXPOSED), top);
		bench.same(weathered.defaultBlockState().isRandomlyTicking(), true, "안테나가 녹스는지");
		bench.same(Content.WAXED_ANTENNAS.get(WeatherState.WEATHERED).defaultBlockState().isRandomlyTicking(), false, "밀랍칠한 안테나가 녹스는지");
		bench.same(Content.ANTENNAS.get(WeatherState.OXIDIZED).defaultBlockState().isRandomlyTicking(), false, "완전히 산화된 안테나가 더 녹스는지");
		test.succeed();
	}

	private void useOn(final Bench bench, final ItemStack stack, final BlockPos pos) {
		bench.use(stack, pos, Direction.SOUTH);
		bench.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	/** 같은 채널에서는 약해진 뒤의 세기로 비교해 가장 센 것을 받는다. */
	@GameTest(structure = LONG, maxTicks = 60)
	public void strongestTransmitterWins(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos far = transmitter(bench, 3, 1, 15);
		BlockPos near = transmitter(bench, 20, 3, 15);
		BlockPos wire = receiver(bench, 24, 3, 15);
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(wire), 14, "가까운 송신기에서 4칸");
			CircuitCheck.receives(bench, wire.west(), 4);
			test.setBlock(near.west(2), Blocks.AIR);
		});
		test.runAfterDelay(12, () -> {
			// 21칸 옆, 2칸 뒤이므로 21.1칸
			bench.same(bench.strength(wire), 6, "먼 송신기만 켜졌을 때");
			CircuitCheck.receives(bench, wire.west(), 21);
			test.setBlock(far.west(2), Blocks.AIR);
		});
		test.runAfterDelay(18, () -> {
			bench.same(bench.strength(wire), 0, "둘 다 꺼졌을 때");
			test.succeed();
		});
	}

	/** 한 틱에 여러 송신기가 함께 바뀌거나 채널이 바뀌어도, 0.1초 뒤 모두 맞는 세기가 된다. */
	@GameTest(structure = LONG, maxTicks = 80)
	public void manyTransmittersChangeTogether(final GameTestHelper test) {
		Bench bench = new Bench(test);
		List<BlockPos> transmitters = List.of(
			transmitter(bench, 3, 1, 21), transmitter(bench, 3, 3, 21), transmitter(bench, 20, 1, 21), transmitter(bench, 20, 3, 22), transmitter(bench, 40, 1, 22)
		);
		List<BlockPos> wires = List.of(receiver(bench, 8, 1, 21), receiver(bench, 24, 1, 21), receiver(bench, 24, 3, 22), receiver(bench, 44, 1, 22));
		test.runAfterDelay(6, () -> {
			// 거리는 차례로 5, 4, 4, 4칸
			bench.same(strengths(bench, wires), List.of(13, 14, 14, 14), "모두 켜졌을 때");
			transmitters.forEach(pos -> test.setBlock(pos.west(2), Blocks.AIR));
			test.setBlock(transmitters.get(1).west(2), Blocks.REDSTONE_BLOCK);
			tune(bench, transmitters.get(1), 22);
		});
		test.runAfterDelay(12, () -> {
			// 남은 송신기는 (3, 3)의 22번뿐이고, (24, 3)까지 21칸이다
			bench.same(strengths(bench, wires), List.of(0, 0, 6, 0), "하나만 남기고 채널을 옮겼을 때");
			tune(bench, wires.get(0).west(), 22);
		});
		test.runAfterDelay(18, () -> {
			bench.same(strengths(bench, wires), List.of(13, 0, 6, 0), "수신기의 채널을 옮겼을 때");
			test.succeed();
		});
	}

	private static List<Integer> strengths(final Bench bench, final List<BlockPos> wires) {
		return wires.stream().map(bench::strength).toList();
	}

	/** 직접 잇지 않은 전선은 무시하고, 새로 놓으면 채널은 0이다. */
	@GameTest(maxTicks = 60)
	public void onlyLinkedWiresCount(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos transmitter = new BlockPos(2, 2, 2);
		bench.device(Content.TRANSMITTER, transmitter, Direction.EAST);
		bench.same(bench.state(transmitter).getValue(RadioBlock.CHANNEL), 0, "새로 놓은 송신기의 채널");
		tune(bench, transmitter, 16);
		bench.wire(transmitter.west());
		test.setBlock(transmitter.west(2), Blocks.REDSTONE_BLOCK);
		BlockPos wire = receiver(bench, 4, 2, 16);
		bench.wire(new BlockPos(4, 2, 1));
		test.runAfterDelay(6, () -> {
			bench.same(bench.strength(wire), 0, "잇지 않은 전선");
			bench.link(transmitter.west(), transmitter);
		});
		test.runAfterDelay(12, () -> {
			bench.same(bench.strength(wire), 15, "이은 전선");
			bench.same(bench.strength(new BlockPos(4, 2, 1)), 0, "수신기 옆을 지나가기만 하는 전선");
			bench.link(transmitter.west(), transmitter);
		});
		test.runAfterDelay(18, () -> {
			bench.same(bench.strength(wire), 0, "끊은 뒤");
			test.succeed();
		});
	}

	/** 수신기의 출력을 같은 채널의 송신기로 되돌려도 멈추지 않고, 0.1초 신호도 그대로 전한다. */
	@GameTest(maxTicks = 80)
	public void feedbackAndShortPulses(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos receiver = new BlockPos(2, 2, 2);
		bench.device(Content.RECEIVER, receiver, Direction.EAST);
		tune(bench, receiver, 17);
		BlockPos wire = receiver.east();
		BlockPos transmitter = wire.east();
		bench.device(Content.TRANSMITTER, transmitter, Direction.EAST);
		tune(bench, transmitter, 17);
		bench.wire(wire);
		bench.link(wire, receiver);
		bench.link(wire, transmitter);
		BlockPos listener = new BlockPos(2, 2, 5);
		bench.device(Content.RECEIVER, listener, Direction.EAST);
		tune(bench, listener, 18);
		bench.wire(listener.east());
		bench.link(listener.east(), listener);
		BlockPos sender = new BlockPos(5, 2, 5);
		bench.device(Content.TRANSMITTER, sender, Direction.EAST);
		tune(bench, sender, 18);
		bench.wire(sender.north());
		bench.link(sender.north(), sender);
		int[] lit = new int[1];
		test.onEachTick(() -> lit[0] += bench.strength(listener.east()) > 0 ? 1 : 0);
		test.runAfterDelay(4, () -> {
			test.setBlock(wire.north(), Blocks.REDSTONE_BLOCK);
			test.setBlock(sender.north(2), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(6, () -> test.setBlock(sender.north(2), Blocks.AIR));
		test.runAfterDelay(20, () -> {
			bench.same(lit[0], 2, "2틱짜리 신호가 켜진 틱 수");
			test.setBlock(wire.north(), Blocks.AIR);
		});
		test.runAfterDelay(30, () -> {
			bench.same(bench.strength(wire), 15, "2칸 안에서 되돌아 유지되는 신호");
			test.setBlock(transmitter, Blocks.AIR);
		});
		test.runAfterDelay(38, () -> {
			bench.same(bench.strength(wire), 0, "송신기를 없앤 뒤");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void meterShowsChannelAndDistance(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos transmitter = new BlockPos(3, 2, 2);
		bench.device(Content.TRANSMITTER, transmitter, Direction.EAST);
		tune(bench, transmitter, 200);
		bench.wire(transmitter.west());
		bench.link(transmitter.west(), transmitter);
		test.setBlock(transmitter.west(2), Blocks.REDSTONE_BLOCK);
		antenna(bench, transmitter, 1, Content.ANTENNAS.get(WeatherState.UNAFFECTED));
		BlockPos wire = receiver(bench, 3, 5, 200);
		test.runAfterDelay(6, () -> {
			bench.same(
				MeterTest.lines(MeterTest.measure(bench, transmitter).clicked()),
				List.of("inputs[input_side[side.west, 15]]", "output_channel[200, 15]", "radio_range[64, 1]"), "송신기의 정보"
			);
			BlockPos at = test.absolutePos(transmitter);
			bench.same(
				MeterTest.lines(MeterTest.measure(bench, wire).entries().getLast()),
				List.of("input_and_output[input_channel[200, 15], output[15]]", "received_from[3, %d, %d, %d, 64]".formatted(at.getX(), at.getY(), at.getZ())),
				"목록의 수신기"
			);
			tune(bench, wire.west(), 201);
		});
		test.runAfterDelay(12, () -> {
			bench.same(
				MeterTest.lines(MeterTest.measure(bench, wire.west()).clicked()), List.of("input_channel[201, 0]", "output[0]", "no_station"), "받지 못하는 수신기의 정보"
			);
			test.succeed();
		});
	}

	@GameTest
	public void radioRecipes(final GameTestHelper test) {
		Bench bench = new Bench(test);
		ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
		ItemStack dust = new ItemStack(Items.REDSTONE);
		ItemStack shard = new ItemStack(Items.AMETHYST_SHARD);
		CareTest.expect(bench, CareTest.craft(test, 2, 2, List.of(shard, ingot, dust, dust)), Content.TRANSMITTER.asItem(), 1);
		CareTest.expect(
			bench, CareTest.craft(test, 3, 2, List.of(new ItemStack(Items.SCULK_SENSOR), shard, ingot, dust, dust, ItemStack.EMPTY)), Content.RECEIVER.asItem(), 1
		);
		CareTest.expect(bench, CareTest.craft(test, 1, 2, List.of(ingot, ingot)), Content.ANTENNAS.get(WeatherState.UNAFFECTED).asItem(), 1);
		test.succeed();
	}

	/** 측정기가 알려 주는 송신기까지의 거리. */
	private static final class CircuitCheck {
		static void receives(final Bench bench, final BlockPos receiver, final int distance) {
			String line = MeterTest.lines(MeterTest.measure(bench, receiver).clicked()).getLast();
			bench.test.assertTrue(line.startsWith("received_from[" + distance + ","), "송신기까지 " + distance + "칸이어야 하는데 " + line);
		}
	}
}
