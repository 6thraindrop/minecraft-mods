package coppercircuits.meter;

import coppercircuits.device.GateLink;
import coppercircuits.device.WireDevice;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireItem;
import coppercircuits.wire.WireNetwork;
import coppercircuits.wire.WireNetwork.Node;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 한 곳에서 시작해, 전선을 따라 정한 거리 안에 있는 전선과 기기를 찾는다. */
final class CircuitScanner {
	/** 우클릭한 곳에서 전선이나 기기를 한 칸 지날 때마다 1씩 센다. */
	private static final int RANGE = 8;
	/** 신호가 어디서 끊겼는지 볼 때 따라갈 전선의 칸 수. 산화되지 않은 전선이 닿는 60칸보다 넉넉하다. */
	private static final int TRACE = 256;
	private final ServerLevel level;
	/** 가까운 순서로 찾은 전선과 기기, 그리고 거리. */
	private final Map<Node, Integer> strands = new LinkedHashMap<>();
	private final Map<BlockPos, Integer> devices = new LinkedHashMap<>();
	private final ArrayDeque<Runnable> next = new ArrayDeque<>();
	private final List<CircuitReport.Entry> broken = new ArrayList<>();
	private final List<CircuitReport.Entry> working = new ArrayList<>();
	private boolean partial;

	private CircuitScanner(final ServerLevel level) {
		this.level = level;
	}

	static CircuitReport fromWire(final ServerLevel level, final Node node) {
		CircuitScanner scanner = new CircuitScanner(level);
		scanner.reach(node, 0);
		return scanner.report(cell(level, node), null);
	}

	static CircuitReport fromDevice(final ServerLevel level, final BlockPos pos) {
		CircuitScanner scanner = new CircuitScanner(level);
		scanner.reach(pos, 0);
		return scanner.report(clickedDevice(level, pos), pos);
	}

	/** @param clickedDevice 우클릭한 기기. 창 맨 위에 나오므로 목록에서는 뺀다. */
	private CircuitReport report(final CircuitReport.Entry clicked, final @Nullable BlockPos clickedDevice) {
		while (!this.next.isEmpty()) {
			this.next.poll().run();
		}

		Set<Node> grouped = new HashSet<>();
		for (Node start : this.strands.keySet()) {
			if (!grouped.contains(start)) {
				List<Node> line = this.walk(start, this.strands.size(), this.strands::containsKey);
				grouped.addAll(line);
				this.wire(line);
			}
		}

		this.devices.forEach((pos, distance) -> {
			if (!pos.equals(clickedDevice)) {
				this.working.add(listedDevice(this.level, pos, distance));
			}
		});
		List<CircuitReport.Entry> entries = new ArrayList<>(this.broken);
		entries.addAll(this.working);
		return new CircuitReport(clicked, entries, this.partial);
	}

	private void reach(final Node node, final int distance) {
		if (this.strands.containsKey(node)) {
			return;
		}

		if (distance > RANGE) {
			this.partial = true;
			return;
		}

		this.strands.put(node, distance);
		this.next.add(() -> {
			WireNetwork.joinedTo(this.level, node).forEach(other -> this.reach(other, distance + 1));
			linkedDevices(this.level, node).forEach(pos -> this.reach(pos, distance + 1));
		});
	}

	private void reach(final BlockPos pos, final int distance) {
		if (this.devices.containsKey(pos)) {
			return;
		}

		if (distance > RANGE) {
			this.partial = true;
			return;
		}

		this.devices.put(pos, distance);
		this.next.add(() -> {
			for (GateLink link : WireNetwork.linksInto(this.level, pos).keySet()) {
				this.reach(new Node(pos.relative(link.side()), link.face()), distance + 1);
			}
		});
	}

	private static List<BlockPos> linkedDevices(final ServerLevel level, final Node node) {
		Strand strand = WireNetwork.strandAt(level, node.pos(), node.face());
		return Direction.stream().filter(strand::isLinked).map(direction -> node.pos().relative(direction))
			.filter(pos -> level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof WireDevice)
			.toList();
	}

	/** 조건에 맞는 전선만 따라 이어진 한 줄을 모은다. */
	private List<Node> walk(final Node start, final int limit, final Predicate<Node> allowed) {
		Set<Node> found = new LinkedHashSet<>(List.of(start));
		ArrayDeque<Node> queue = new ArrayDeque<>(found);
		while (!queue.isEmpty()) {
			for (Node other : WireNetwork.joinedTo(this.level, queue.poll())) {
				if (found.size() < limit && allowed.test(other) && found.add(other)) {
					queue.add(other);
				}
			}
		}

		return List.copyOf(found);
	}

	private int strength(final Node node) {
		return WireNetwork.strandAt(this.level, node.pos(), node.face()).strength();
	}

	private void wire(final List<Node> line) {
		Set<BlockPos> linked = new HashSet<>();
		Set<Optional<DyeColor>> coats = new HashSet<>();
		Map<WeatherState, Integer> ages = new EnumMap<>(WeatherState.class);
		int strongest = 0;
		int weakest = 15;
		int dead = 0;
		int safe = 0;
		boolean continues = false;
		boolean unloaded = false;
		for (Node node : line) {
			Strand strand = WireNetwork.strandAt(this.level, node.pos(), node.face());
			int strength = strand.strength();
			strongest = Math.max(strongest, strength);
			weakest = Math.min(weakest, strength);
			dead += strength == 0 ? 1 : 0;
			safe += strand.coat() != null || strand.waxed() ? 1 : 0;
			ages.merge(strand.age(), 1, Integer::sum);
			coats.add(Optional.ofNullable(strand.coat()));
			linked.addAll(linkedDevices(this.level, node));
			continues |= !this.strands.keySet().containsAll(WireNetwork.joinedTo(this.level, node));
			unloaded |= WireNetwork.reachesUnloaded(this.level, node);
		}

		int size = line.size();
		// 범위 안이 모두 꺼져 있어도, 같은 줄의 먼 곳이 켜져 있으면 신호가 약해져 끊긴 것이다
		boolean cutOff = dead > 0 && (strongest > 0 || this.walk(line.getFirst(), TRACE, node -> true).stream().anyMatch(node -> this.strength(node) > 0));
		Component range = text("strength_range", strongest, weakest);
		Component state = cutOff ? text("cut_off", size, dead) : strongest == 0 ? text("off") : range;
		List<Component> details = new ArrayList<>();
		if (cutOff) {
			details.add(range);
		}

		details.add(rust(ages, safe));
		details.add(unloaded ? text("linked_devices_unloaded", linked.size()) : text("linked_devices", linked.size()));
		boolean mixed = coats.size() > 1;
		ItemStack icon = WireItem.of(mixed ? null : coats.iterator().next().orElse(null));
		Component title = text(continues ? "wire_title_more" : "wire_title", mixed ? text("mixed_wire") : icon.getHoverName(), size);
		List<CircuitReport.Spot> spots = line.stream().map(node -> new CircuitReport.Spot(node.pos(), Optional.of(node.face()))).toList();
		(cutOff ? this.broken : this.working).add(new CircuitReport.Entry(icon, title, List.of(state), details, this.strands.get(line.getFirst()), cutOff, spots));
	}

	private static Component rust(final Map<WeatherState, Integer> ages, final int safe) {
		MutableComponent stages = Component.empty();
		ages.forEach((age, count) -> {
			if (!stages.getSiblings().isEmpty()) {
				stages.append(", ");
			}

			stages.append(text("rust." + age.getSerializedName(), count));
		});
		return safe == 0 ? text("rust", stages) : text("rust_safe", stages, safe);
	}

	/** 우클릭한 전선 한 칸. */
	private static CircuitReport.Entry cell(final ServerLevel level, final Node node) {
		Strand strand = WireNetwork.strandAt(level, node.pos(), node.face());
		ItemStack icon = WireItem.stackOf(strand);
		List<Component> lines = List.of(strand.strength() == 0 ? text("off") : text("strength", strand.strength()));
		return new CircuitReport.Entry(icon, at(icon.getHoverName(), node.pos()), lines, List.of(), 0, false, List.of(new CircuitReport.Spot(node.pos(), Optional.of(node.face()))));
	}

	/** 우클릭한 기기. 모든 정보를 보인다. */
	private static CircuitReport.Entry clickedDevice(final ServerLevel level, final BlockPos pos) {
		return device(level, pos, describe(level, pos), List.of(), 0);
	}

	/** 목록의 기기. 입력과 출력은 한 줄로 줄이고, 설정은 마우스를 올리면 보인다. */
	private static CircuitReport.Entry listedDevice(final ServerLevel level, final BlockPos pos, final int distance) {
		List<Component> all = describe(level, pos);
		return all.size() < 2
			? device(level, pos, all, List.of(), distance)
			: device(level, pos, List.of(text("input_and_output", all.get(0), all.get(1))), all.subList(2, all.size()), distance);
	}

	private static List<Component> describe(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return ((WireDevice)state.getBlock()).describe(level, pos, state);
	}

	private static CircuitReport.Entry device(
		final ServerLevel level, final BlockPos pos, final List<Component> lines, final List<Component> details, final int distance
	) {
		BlockState state = level.getBlockState(pos);
		return new CircuitReport.Entry(
			new ItemStack(state.getBlock()), at(state.getBlock().getName(), pos), lines, details, distance, false, List.of(new CircuitReport.Spot(pos, Optional.empty()))
		);
	}

	private static Component at(final Component name, final BlockPos pos) {
		return text("place", name, pos.getX(), pos.getY(), pos.getZ());
	}

	private static MutableComponent text(final String key, final Object... values) {
		return Component.translatable("meter.patina_circuits." + key, values);
	}
}
