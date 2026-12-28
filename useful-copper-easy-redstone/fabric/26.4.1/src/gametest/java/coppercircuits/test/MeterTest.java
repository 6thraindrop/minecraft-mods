package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.device.GateKind;
import coppercircuits.meter.CircuitMeterItem;
import coppercircuits.meter.CircuitReport;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 회로 측정기가 찾는 범위와 보여 주는 내용. */
public class MeterTest {
	private static final String LONG = "useful_copper_easy_redstone_test:long";

	static @Nullable CircuitReport measure(final Bench bench, final BlockPos pos) {
		BlockPos target = bench.test.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(target).relative(Direction.DOWN, 0.45);
		BlockHitResult result = new BlockHitResult(hit, Direction.UP, target, false);
		return CircuitMeterItem.measure(bench.test.getLevel(), new UseOnContext(bench.player, InteractionHand.MAIN_HAND, result));
	}

	/** 번역 이름과 값을 "이름[값, 값]"으로 적는다. */
	private static String plain(final Component text) {
		StringBuilder all = new StringBuilder();
		if (text.getContents() instanceof TranslatableContents translated) {
			all.append(translated.getKey().substring(translated.getKey().lastIndexOf("redstone.") + 9));
			if (translated.getArgs().length > 0) {
				all.append(Arrays.stream(translated.getArgs()).map(value -> value instanceof Component part ? plain(part) : String.valueOf(value)).toList());
			}
		} else {
			all.append(text.getContents() instanceof PlainTextContents words ? words.text() : "");
		}

		text.getSiblings().forEach(part -> all.append(plain(part)));
		return all.toString();
	}

	static List<String> lines(final CircuitReport.Entry entry) {
		return Stream.concat(entry.lines().stream(), entry.details().stream()).map(MeterTest::plain).toList();
	}

	/** 가운데를 누르면 양쪽으로 8칸씩만 나온다. */
	@GameTest(structure = LONG)
	public void showsEightBlocksAlongTheWire(final GameTestHelper test) {
		Bench bench = new Bench(test);
		for (int x = 1; x <= 30; x++) {
			bench.wire(new BlockPos(x, 2, 1));
		}

		test.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
		CircuitReport middle = measure(bench, new BlockPos(15, 2, 1));
		bench.same(middle.entries().size(), 1, "항목 수");
		bench.same(middle.partial(), true, "가운데에서 잰 회로가 더 이어짐");
		bench.same(plain(middle.entries().getFirst().title()), "wire_title_more[copper_wire, 17]", "가운데에서 잰 전선");
		bench.same(middle.entries().getFirst().spots().size(), 17, "빛날 칸 수");
		bench.same(lines(middle.entries().getFirst()), List.of("strength_range[14, 10]", "rust[rust.unaffected[17]]", "linked_devices[0]"), "전선의 정보");
		bench.same(middle.entries().getFirst().lines().size(), 1, "늘 보이는 줄 수");
		bench.same(lines(middle.clicked()), List.of("strength[12]"), "우클릭한 칸");
		CircuitReport end = measure(bench, new BlockPos(1, 2, 1));
		bench.same(plain(end.entries().getFirst().title()), "wire_title_more[copper_wire, 9]", "끝에서 잰 전선");
		// 딱 8칸에서 끝나면 더 이어지지 않는다
		test.setBlock(new BlockPos(10, 2, 1), Blocks.AIR);
		CircuitReport shorter = measure(bench, new BlockPos(1, 2, 1));
		bench.same(plain(shorter.entries().getFirst().title()), "wire_title[copper_wire, 9]", "딱 9칸인 전선");
		bench.same(shorter.partial(), false, "딱 9칸인 전선이 더 이어짐");
		test.succeed();
	}

	/** 기기도 한 칸으로 세고, 기기 너머의 전선까지 따라간다. */
	@GameTest(structure = LONG)
	public void countsDevicesAsOneBlock(final GameTestHelper test) {
		Bench bench = new Bench(test);
		// 전선 1~3, 중계기 4, 전선 5~7, 중계기 8, 전선 9~11, 중계기 12
		for (int x = 1; x <= 11; x++) {
			if (x % 4 != 0) {
				bench.wire(new BlockPos(x, 2, 1));
			}
		}

		for (int x = 4; x <= 12; x += 4) {
			BlockPos repeater = new BlockPos(x, 2, 1);
			bench.device(Content.REPEATER, repeater, Direction.EAST);
			bench.link(repeater.west(), repeater);
			if (x < 12) {
				bench.link(repeater.east(), repeater);
			}
		}

		CircuitReport report = measure(bench, new BlockPos(1, 2, 1));
		bench.same(
			report.entries().stream().map(entry -> plain(entry.title()).replaceAll("place\\[(\\w+),.*", "$1")).toList(),
			List.of("wire_title[copper_wire, 3]", "wire_title[copper_wire, 3]", "wire_title_more[copper_wire, 1]", "copper_repeater", "copper_repeater"),
			"8칸 이내의 전선과 기기"
		);
		bench.same(report.entries().stream().map(CircuitReport.Entry::distance).toList(), List.of(0, 4, 8, 3, 7), "우클릭한 곳에서의 거리");
		bench.same(plain(report.entries().getLast().lines().getFirst()), "input_and_output[input_wire[0], output[0]]", "한 줄로 줄인 입력과 출력");
		bench.same(report.partial(), true, "더 이어짐");
		CircuitReport device = measure(bench, new BlockPos(8, 2, 1));
		bench.same(plain(device.clicked().title()).startsWith("place[copper_repeater"), true, "맨 위의 기기");
		bench.same(device.entries().stream().filter(entry -> entry.icon().is(Content.REPEATER.asItem())).count(), 2L, "우클릭한 기기를 뺀 목록의 중계기");
		bench.same(device.partial(), false, "모두 나온 회로");
		test.succeed();
	}

	/** 끊긴 전선이 맨 앞에 온다. 신호가 닿는 곳이 8칸보다 멀어도 끊긴 것으로 안다. */
	@GameTest(structure = LONG)
	public void fadedWiresComeFirst(final GameTestHelper test) {
		Bench bench = new Bench(test);
		for (int x = 1; x <= 40; x++) {
			bench.put(Bench.wire(null, WeatherState.OXIDIZED), new BlockPos(x, 2, 1), Direction.DOWN);
		}

		test.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
		CircuitReport edge = measure(bench, new BlockPos(15, 2, 1));
		bench.same(edge.entries().getFirst().broken(), true, "끊긴 전선");
		bench.same(lines(edge.entries().getFirst()).getFirst(), "cut_off[17, 8]", "끊긴 전선의 정보");
		bench.same(lines(edge.entries().getFirst()).get(1), "strength_range[9, 0]", "마우스를 올리면 보이는 세기");
		CircuitReport far = measure(bench, new BlockPos(35, 2, 1));
		bench.same(lines(far.entries().getFirst()).getFirst(), "cut_off[14, 14]", "신호에서 먼 곳의 정보");
		// 앞에 꺼진 전선, 뒤에 끊긴 전선이 있는 기기를 재면 끊긴 쪽이 먼저다
		BlockPos repeater = new BlockPos(41, 2, 1);
		bench.device(Content.REPEATER, repeater, Direction.WEST);
		bench.put(Bench.wire(DyeColor.RED, WeatherState.UNAFFECTED), repeater.east(), Direction.DOWN);
		bench.link(repeater.east(), repeater);
		bench.link(repeater.west(), repeater);
		CircuitReport both = measure(bench, repeater);
		bench.same(both.entries().stream().map(CircuitReport.Entry::broken).toList(), List.of(true, false), "끊긴 전선이 먼저");
		test.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
		bench.same(lines(measure(bench, new BlockPos(35, 2, 1)).entries().getFirst()).getFirst(), "off", "모두 꺼진 전선");
		test.succeed();
	}

	@GameTest(maxTicks = 60)
	public void describesDevices(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos gate = new BlockPos(4, 2, 4);
		bench.device(Content.GATE_PLATES.get(GateKind.COUNTER), gate, Direction.EAST);
		bench.wire(gate.west());
		bench.put(Bench.wire(DyeColor.RED, WeatherState.UNAFFECTED), gate.north(), Direction.DOWN);
		bench.link(gate.west(), gate);
		bench.link(gate.north(), gate);
		test.setBlock(gate.west(2), Blocks.REDSTONE_BLOCK);
		CircuitReport report = measure(bench, gate);
		bench.same(
			lines(report.clicked()),
			List.of("inputs[input_role[side.left, 0, role.counter.second], input_role[side.back, 15, role.counter.first]]", "output_unlinked[0]", "counted[1, 10]"),
			"카운터의 정보"
		);
		BlockPos terminal = new BlockPos(1, 2, 1);
		bench.device(Content.TERMINAL, terminal, Direction.EAST);
		bench.wire(terminal.east());
		bench.link(terminal.east(), terminal);
		bench.stone(terminal.west().below());
		test.setBlock(terminal.west(), Blocks.REDSTONE_WIRE);
		test.setBlock(terminal.west().north(), Blocks.REDSTONE_BLOCK);
		bench.same(lines(measure(bench, terminal).clicked()), List.of("input_dust[15]", "output[15]"), "입력 단자의 정보");
		bench.device(Content.GATE_PLATES.get(GateKind.TIMER), new BlockPos(6, 2, 1), Direction.EAST);
		CircuitReport timer = measure(bench, new BlockPos(6, 2, 1));
		bench.same(lines(timer.clicked()), List.of("no_input", "output_unlinked[0]", "interval[1]"), "타이머의 정보");
		bench.same(timer.entries().isEmpty(), true, "이어진 것이 없는 타이머");
		CircuitReport.Entry listed = measure(bench, gate.west()).entries().getLast();
		bench.same(listed.lines().size(), 1, "목록의 카운터에 늘 보이는 줄 수");
		bench.same(listed.details().stream().map(MeterTest::plain).toList(), List.of("counted[1, 10]"), "마우스를 올리면 보이는 카운터 설정");
		bench.same(measure(bench, terminal.below()) == null, true, "돌은 재지 않음");
		test.succeed();
	}

	@GameTest
	public void meterRecipe(final GameTestHelper test) {
		ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
		CareTest.expect(
			new Bench(test), CareTest.craft(test, 2, 2, List.of(new ItemStack(Items.COMPARATOR), ingot, ingot, new ItemStack(Items.GLASS_PANE))), Content.CIRCUIT_METER, 1
		);
		test.succeed();
	}
}
