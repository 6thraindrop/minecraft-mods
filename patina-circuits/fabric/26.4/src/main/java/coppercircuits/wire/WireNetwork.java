package coppercircuits.wire;

import coppercircuits.Content;
import coppercircuits.device.GateLink;
import coppercircuits.device.WireDevice;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * 이어진 전선의 신호를 계산한다. 바뀐 전선에서 시작해 신호가 달라지는 곳까지만 살핀다.
 * 계산 도중에 이웃 블록이 다시 전선을 바꾸면 줄을 세워 차례로 처리한다.
 */
public final class WireNetwork {
	private static final Map<ServerLevel, WireNetwork> NETWORKS = new HashMap<>();
	/** 면마다 전선이 뻗을 수 있는 네 방향. */
	private static final List<List<Direction>> SIDES = Arrays.stream(Direction.values())
		.map(face -> Arrays.stream(Direction.values()).filter(direction -> direction.getAxis() != face.getAxis()).toList())
		.toList();
	private final ServerLevel level;
	private Set<Node> waiting = new LinkedHashSet<>();
	/** 방금 불러온 전선. 청크가 다 준비된 틱 끝에 계산한다. */
	private final Set<BlockPos> loaded = new HashSet<>();
	/** 이어진 쪽의 청크가 아직 없는 전선. 그쪽을 불러오면 다시 계산한다. */
	private final Set<Node> frontier = new HashSet<>();
	private boolean running;

	/** 어느 칸의 어느 면에 있는 전선. */
	public record Node(BlockPos pos, Direction face) {
		public Node {
			pos = pos.immutable();
		}
	}

	/** 전선이 이어지는 세 가지 길. */
	private enum Way {
		/** 같은 칸에서 안쪽 모서리를 타고 옆면으로. */
		INSIDE,
		/** 같은 면을 따라 옆 칸으로. */
		STRAIGHT,
		/** 받침 블록의 바깥 모서리를 돌아서. */
		AROUND;

		Node target(final BlockPos pos, final Direction face, final Direction direction) {
			return switch (this) {
				case INSIDE -> new Node(pos, direction);
				case STRAIGHT -> new Node(pos.relative(direction), face);
				case AROUND -> new Node(pos.relative(direction).relative(face), direction.getOpposite());
			};
		}

		/** 이 길로 건너간 전선에서 되돌아오는 길을 숫자로 나타낸 값. */
		int codeBack(final Direction face, final Direction direction) {
			Direction back = switch (this) {
				case INSIDE -> face;
				case STRAIGHT -> direction.getOpposite();
				case AROUND -> face.getOpposite();
			};
			return this.code(back);
		}

		/** 그 방향으로 이 길을 가면 신호를 준 전선이 나온다는 뜻의 숫자. */
		int code(final Direction direction) {
			return 1 + this.ordinal() * 6 + direction.get3DDataValue();
		}
	}

	private static final Way[] WAYS = Way.values();

	/** {@link Strand#from}의 방향을 돌린다. */
	static int turnCode(final int from, final UnaryOperator<Direction> turn) {
		return from == 0 ? 0 : WAYS[(from - 1) / 6].code(turn.apply(Direction.from3DDataValue((from - 1) % 6)));
	}

	private record Joint(Node node, Way way, CopperWireBlockEntity wire, Strand strand) {
	}

	/** 계산하는 동안 살펴본 전선. */
	private final class Entry {
		final Node node;
		final CopperWireBlockEntity wire;
		final Strand strand;
		final int sourceBefore;
		final int chargeBefore;
		final int fromBefore;
		private final @Nullable Joint[] joints = new Joint[6];
		private int looked;

		Entry(final Node node, final CopperWireBlockEntity wire, final Strand strand) {
			this.node = node;
			this.wire = wire;
			this.strand = strand;
			this.sourceBefore = strand.source;
			this.chargeBefore = strand.charge;
			this.fromBefore = strand.from;
		}

		@Nullable Joint joint(final Direction direction) {
			int index = direction.get3DDataValue();
			if (!Strand.has(this.looked, direction)) {
				this.looked |= Strand.bit(direction);
				this.joints[index] = WireNetwork.joint(WireNetwork.this.level, this.wire, this.node.face(), this.strand.coat, direction);
			}

			return this.joints[index];
		}

		/** 다음 칸에 넘겨주는 신호. */
		int passes() {
			return this.strand.charge - this.strand.cost();
		}

		void set(final int charge, final int from) {
			this.strand.charge = charge;
			this.strand.from = from;
		}
	}

	private WireNetwork(final ServerLevel level) {
		this.level = level;
	}

	private static WireNetwork of(final ServerLevel level) {
		return NETWORKS.computeIfAbsent(level, WireNetwork::new);
	}

	// ---- 이어진 모양 ----

	public static @Nullable Strand strandAt(final BlockGetter level, final BlockPos pos, final Direction face) {
		CopperWireBlockEntity wire = wireAt(level, pos, face);
		return wire == null ? null : wire.strand(face);
	}

	/** 그 면에 전선이 있으면 그 칸의 전선들을 돌려준다. */
	private static @Nullable CopperWireBlockEntity wireAt(final BlockGetter level, final BlockPos pos, final Direction face) {
		return CopperWireBlock.hasFace(level.getBlockState(pos), face) && level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire && wire.strand(face) != null
			? wire
			: null;
	}

	/** 그 면에서 전선이 뻗을 수 있는 네 방향. */
	static List<Direction> sides(final Direction face) {
		return SIDES.get(face.ordinal());
	}

	private static @Nullable Joint joint(final Level level, final BlockPos pos, final Direction face, final @Nullable DyeColor coat, final Direction direction) {
		return level.getBlockEntity(pos) instanceof CopperWireBlockEntity own ? joint(level, own, face, coat, direction) : null;
	}

	/** @param own 전선이 있는 칸 */
	private static @Nullable Joint joint(final Level level, final CopperWireBlockEntity own, final Direction face, final @Nullable DyeColor coat, final Direction direction) {
		BlockPos pos = own.getBlockPos();
		for (Way way : WAYS) {
			Node target = way.target(pos, face, direction);
			if (way != Way.INSIDE && !level.isLoaded(target.pos())) {
				return null;
			}

			CopperWireBlockEntity wire = way == Way.INSIDE ? own.strand(direction) == null ? null : own : wireAt(level, target.pos(), target.face());
			if (wire != null) {
				// 모서리 검사는 무거우므로 그 너머에 전선이 있을 때만 한다
				Strand strand = wire.strand(target.face());
				boolean blocked = !Strand.fits(coat, strand.coat) || way == Way.AROUND && cornerBlocked(level, pos, direction, target);
				return blocked ? null : new Joint(target, way, wire, strand);
			}
		}

		return null;
	}

	/** 두 전선 사이의 모서리 칸이 비어 있어야 돌아갈 수 있다. 어느 쪽에서 보아도 답이 같다. */
	private static boolean cornerBlocked(final Level level, final BlockPos pos, final Direction direction, final Node target) {
		BlockPos corner = pos.relative(direction);
		return !level.isLoaded(corner)
			|| CopperWireBlock.canHold(level, pos, direction)
			|| CopperWireBlock.canHold(level, target.pos(), towards(target.pos(), corner));
	}

	private static Direction towards(final BlockPos from, final BlockPos to) {
		return Direction.getNearest(to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ(), Direction.UP);
	}

	/** 색과 막힘을 따지지 않고, 이 전선과 닿을 수 있는 모든 자리. */
	private static List<Node> around(final BlockPos pos, final Direction face) {
		List<Node> nodes = new ArrayList<>();
		for (Direction direction : sides(face)) {
			for (Way way : Way.values()) {
				nodes.add(way.target(pos, face, direction));
			}
		}

		return nodes;
	}

	/** 전선에 이은 기기가 그 방향에 아직 있으면 돌려준다. */
	static @Nullable WireDevice device(final BlockGetter level, final BlockPos pos, final Direction face, final Direction direction) {
		BlockState state = level.getBlockState(pos.relative(direction));
		return state.getBlock() instanceof WireDevice device && device.acceptsWire(state, direction.getOpposite(), face) ? device : null;
	}

	/** 주변을 다시 살펴 이어진 방향과 뻗은 모양을 고친다. */
	private boolean refreshShape(final Node node) {
		if (!(this.level.getBlockEntity(node.pos()) instanceof CopperWireBlockEntity wire)) {
			return false;
		}

		Strand strand = wire.strand(node.face());
		if (strand == null) {
			return false;
		}

		int joined = 0;
		int wrapped = 0;
		int links = 0;
		int touching = 0;
		int closed = 0;
		for (Direction direction : sides(node.face())) {
			int bit = Strand.bit(direction);
			Joint joint = joint(this.level, wire, node.face(), strand.coat, direction);
			BlockPos beside = node.pos().relative(direction);
			if (joint != null) {
				joined |= bit;
				wrapped |= joint.way() == Way.AROUND ? bit : 0;
			} else if (!this.level.isLoaded(beside) || Strand.has(strand.wrapped, direction) && !this.level.isLoaded(beside.relative(node.face()))) {
				// 옆이 아직 없으면 있던 모양을 지킨다
				joined |= strand.joined & bit;
				wrapped |= strand.wrapped & bit;
				links |= strand.links & bit;
			} else if (strand.isLinked(direction) && device(this.level, node.pos(), node.face(), direction) != null) {
				links |= bit;
			} else {
				BlockState state = this.level.getBlockState(beside);
				if (state.getBlock() instanceof WireDevice || state.is(Blocks.REDSTONE_WIRE) || strandAt(this.level, beside, node.face()) != null) {
					closed |= bit;
				} else if (state.shouldRedstoneWireConnectTo(this.level, beside, direction)) {
					touching |= bit;
				}
			}
		}

		// 꽉 찬 기기의 겉면에 붙은 전선은 받침 쪽으로 잇는다
		if (strand.isLinked(node.face()) && (!this.level.isLoaded(node.pos().relative(node.face())) || device(this.level, node.pos(), node.face(), node.face()) != null)) {
			links |= Strand.bit(node.face());
		}

		int connected = joined | touching | links & ~Strand.bit(node.face());
		int arms = connected;
		if (Integer.bitCount(connected) < 2) {
			// 바닐라 가루처럼, 끝은 곧게 뻗고 홀로 있으면 네 방향으로 뻗는다
			for (Direction direction : sides(node.face())) {
				if ((connected == 0 || Strand.has(connected, direction.getOpposite())) && !Strand.has(closed, direction)) {
					arms |= Strand.bit(direction);
				}
			}
		}

		if (joined == strand.joined && wrapped == strand.wrapped && links == strand.links && arms == strand.arms) {
			return false;
		}

		int reach = strand.arms | arms;
		strand.joined = joined;
		strand.wrapped = wrapped;
		strand.links = links;
		strand.arms = arms;
		wire.changed();
		if (strand.strength() > 0) {
			this.tellNeighbours(List.of(new Reach(node, reach)));
		}

		return true;
	}

	// ---- 바깥에서 부르는 곳 ----

	/** 전선이 생기거나 없어지거나 성질이 바뀐 뒤에 부른다. */
	static void changed(final ServerLevel level, final BlockPos pos, final Collection<Direction> faces) {
		WireNetwork network = of(level);
		Set<Node> nodes = new LinkedHashSet<>();
		for (Direction face : faces) {
			nodes.add(new Node(pos, face));
			nodes.addAll(around(pos, face));
		}

		nodes.removeIf(node -> !level.isLoaded(node.pos()) || strandAt(level, node.pos(), node.face()) == null);
		nodes.forEach(network::refreshShape);
		network.settle(nodes);
	}

	/** 이웃 블록이 바뀌었을 때 부른다. 전선에 영향이 있을 때만 다시 계산한다. */
	static void neighbourChanged(final ServerLevel level, final BlockPos pos) {
		WireNetwork network = of(level);
		List<Node> affected = new ArrayList<>();
		for (Direction face : Direction.values()) {
			Strand strand = strandAt(level, pos, face);
			if (strand != null) {
				Node node = new Node(pos, face);
				if (network.refreshShape(node) | network.readSource(node, strand) != strand.source) {
					affected.add(node);
				}
			}
		}

		network.settle(affected);
	}

	/** 기기가 전선으로 내보내는 신호가 바뀌었을 때 부른다. */
	public static void deviceChanged(final ServerLevel level, final BlockPos device, final Direction side, final Direction face) {
		BlockPos pos = device.relative(side);
		Strand strand = level.isLoaded(pos) ? strandAt(level, pos, face) : null;
		if (strand != null && strand.isLinked(side.getOpposite())) {
			of(level).settle(List.of(new Node(pos, face)));
		}
	}

	/** 전선과 그 방향의 기기를 잇거나 끊는다. @return 이었으면 참 */
	public static boolean toggleLink(final ServerLevel level, final Node node, final Direction direction) {
		Strand strand = strandAt(level, node.pos(), node.face());
		strand.links ^= Strand.bit(direction);
		((CopperWireBlockEntity)level.getBlockEntity(node.pos())).changed();
		changed(level, node.pos(), List.of(node.face()));
		return strand.isLinked(direction);
	}

	/** 기기의 그쪽에 이은 모든 전선에 신호가 바뀌었다고 알린다. */
	public static void deviceChanged(final ServerLevel level, final BlockPos device, final Direction side) {
		for (Direction face : Direction.values()) {
			deviceChanged(level, device, side, face);
		}
	}

	/** 기기에 이은 모든 전선과 그 세기. */
	public static Map<GateLink, Integer> linksInto(final Level level, final BlockPos device) {
		Map<GateLink, Integer> links = new LinkedHashMap<>();
		for (Direction side : Direction.values()) {
			BlockPos pos = device.relative(side);
			if (!level.isLoaded(pos) || !CopperWireBlock.hasAnyFace(level.getBlockState(pos))) {
				continue;
			}

			for (Direction face : Direction.values()) {
				Strand strand = strandAt(level, pos, face);
				if (strand != null && strand.isLinked(side.getOpposite())) {
					links.put(new GateLink(side, face), strand.strength());
				}
			}
		}

		return links;
	}

	/** 기기에 이어진 전선의 세기. 이은 전선이 없으면 0이다. */
	public static int strengthInto(final BlockGetter level, final BlockPos device, final Direction side, final Direction face) {
		Strand strand = strandAt(level, device.relative(side), face);
		return strand != null && strand.isLinked(side.getOpposite()) ? strand.strength() : 0;
	}

	static void forget(final ServerLevel level) {
		NETWORKS.remove(level);
	}

	static void loaded(final ServerLevel level, final BlockPos pos) {
		of(level).loaded.add(pos.immutable());
	}

	static void unloaded(final ServerLevel level, final BlockPos pos) {
		of(level).loaded.remove(pos);
	}

	/** 청크를 불러오는 동안 끊겨 있던 전선을 다시 잇는다. */
	static void endTick(final ServerLevel level) {
		WireNetwork network = of(level);
		Set<Node> nodes = new LinkedHashSet<>();
		if (!network.frontier.isEmpty()) {
			for (Node node : List.copyOf(network.frontier)) {
				if (!level.isLoaded(node.pos()) || strandAt(level, node.pos(), node.face()) == null) {
					network.frontier.remove(node);
				} else if (!network.awaitsChunk(node)) {
					network.frontier.remove(node);
					nodes.add(node);
				}
			}
		}

		if (!network.loaded.isEmpty()) {
			List<BlockPos> ready = network.loaded.stream().filter(level::isLoaded).toList();
			ready.forEach(network.loaded::remove);
			for (BlockPos pos : ready) {
				for (Direction face : Direction.values()) {
					if (strandAt(level, pos, face) != null) {
						nodes.add(new Node(pos, face));
						// 먼저 불러와 있던 옆 청크의 전선도 이제 이쪽과 이어진다
						around(pos, face).stream()
							.filter(node -> !SectionPos.of(node.pos()).chunk().equals(SectionPos.of(pos).chunk()) && level.isLoaded(node.pos()))
							.filter(node -> strandAt(level, node.pos(), node.face()) != null)
							.forEach(nodes::add);
					}
				}
			}
		}

		if (!nodes.isEmpty()) {
			nodes.forEach(network::refreshShape);
			network.settle(nodes);
		}
	}

	/** 이어진 쪽이나 그 사이의 모서리 칸을 아직 불러오지 않았는지. */
	private boolean awaitsChunk(final Node node) {
		Strand strand = strandAt(this.level, node.pos(), node.face());
		for (Direction direction : sides(node.face())) {
			if (strand.isJoined(direction)) {
				BlockPos beside = node.pos().relative(direction);
				if (!this.level.isLoaded(beside) || Strand.has(strand.wrapped, direction) && !this.level.isLoaded(beside.relative(node.face()))) {
					return true;
				}
			}
		}

		return false;
	}

	/** 이어진 전선을 이미 찾은 쪽은 불러와 있으므로, 못 찾은 쪽이 있을 때만 자세히 본다. */
	private boolean awaitsChunk(final Entry entry) {
		for (Direction direction : sides(entry.node.face())) {
			if (entry.strand.isJoined(direction) && entry.joint(direction) == null) {
				return this.awaitsChunk(entry.node);
			}
		}

		return false;
	}

	/** 처음 자리에서 가까운 순서로, 이어져 있고 피복이 없는 전선을 찾는다. */
	static List<Node> bareStrands(final Level level, final Node start, final int limit) {
		Set<Node> found = new LinkedHashSet<>();
		ArrayDeque<Node> queue = new ArrayDeque<>(List.of(start));
		while (!queue.isEmpty() && found.size() < limit) {
			Node node = queue.poll();
			Strand strand = strandAt(level, node.pos(), node.face());
			if (strand == null || strand.coat != null || !found.add(node)) {
				continue;
			}

			for (Direction direction : sides(node.face())) {
				Joint joint = joint(level, node.pos(), node.face(), null, direction);
				if (joint != null) {
					queue.add(joint.node());
				}
			}
		}

		return List.copyOf(found);
	}

	/** 이 전선과 바로 이어진 전선들. */
	public static List<Node> joinedTo(final Level level, final Node node) {
		Strand strand = strandAt(level, node.pos(), node.face());
		return sides(node.face()).stream()
			.map(direction -> joint(level, node.pos(), node.face(), strand.coat, direction))
			.filter(joint -> joint != null)
			.map(Joint::node)
			.toList();
	}

	/** 불러오지 않은 곳의 전선이나 기기와 이어져 있는지. */
	public static boolean reachesUnloaded(final Level level, final Node node) {
		Strand strand = strandAt(level, node.pos(), node.face());
		return sides(node.face()).stream().anyMatch(direction -> strand.isJoined(direction) && joint(level, node.pos(), node.face(), strand.coat, direction) == null)
			// 전선이 붙어 있는 쪽의 기기와도 이어진다
			|| Direction.stream().anyMatch(direction -> strand.isLinked(direction) && !level.isLoaded(node.pos().relative(direction)));
	}

	// ---- 신호 계산 ----

	private void settle(final Collection<Node> starts) {
		this.waiting.addAll(starts);
		if (this.running) {
			return;
		}

		this.running = true;
		try {
			while (!this.waiting.isEmpty()) {
				// 한번 커진 목록은 비우는 데도 오래 걸리므로 새것으로 바꾼다
				Set<Node> batch = this.waiting;
				this.waiting = new LinkedHashSet<>();
				this.tellNeighbours(this.solve(batch));
			}
		} finally {
			this.running = false;
			if (!this.waiting.isEmpty()) {
				this.waiting = new LinkedHashSet<>();
			}
		}
	}

	/**
	 * 바뀐 전선에서 시작해, 근거를 잃은 신호를 지운 다음 남은 신호를 센 곳부터 다시 퍼뜨린다.
	 * 전선마다 신호가 들어온 길을 기억하므로, 지울 것은 그 길을 거꾸로 따라가면 모두 나온다.
	 */
	private List<Reach> solve(final Collection<Node> starts) {
		Map<Node, Entry> entries = new LinkedHashMap<>();
		Set<Entry> roots = new LinkedHashSet<>();
		for (Node start : starts) {
			Entry entry = this.level.isLoaded(start.pos()) ? this.entry(entries, start) : null;
			if (entry != null) {
				roots.add(entry);
			}
		}

		// 전선의 성질이나 이어진 길이 바뀌면 옆 전선이 받던 신호도 근거를 잃을 수 있다
		for (Entry root : List.copyOf(roots)) {
			for (Direction direction : sides(root.node.face())) {
				Joint joint = root.joint(direction);
				if (joint != null) {
					roots.add(this.entry(entries, joint));
				}
			}
		}

		roots.forEach(root -> root.strand.source = this.readSource(root.node, root.strand));
		Set<Entry> unsettled = new LinkedHashSet<>(roots);
		ArrayDeque<Entry> lost = new ArrayDeque<>();
		for (Entry root : roots) {
			if (!this.isBacked(entries, root)) {
				root.set(0, 0);
				lost.add(root);
			}
		}

		while (!lost.isEmpty()) {
			Entry entry = lost.poll();
			for (Direction direction : sides(entry.node.face())) {
				Joint joint = entry.joint(direction);
				if (joint == null) {
					continue;
				}

				Entry other = this.entry(entries, joint);
				if (other.strand.charge > 0 && other.strand.from == joint.way().codeBack(entry.node.face(), direction)) {
					other.set(0, 0);
					other.strand.source = this.readSource(other.node, other.strand);
					unsettled.add(other);
					lost.add(other);
				}
			}
		}

		this.spread(entries, unsettled);
		return this.finish(entries.values(), roots);
	}

	private @Nullable Entry entry(final Map<Node, Entry> entries, final Node node) {
		Entry entry = entries.get(node);
		if (entry == null) {
			CopperWireBlockEntity wire = wireAt(this.level, node.pos(), node.face());
			if (wire != null) {
				entry = new Entry(node, wire, wire.strand(node.face()));
				entries.put(node, entry);
			}
		}

		return entry;
	}

	private Entry entry(final Map<Node, Entry> entries, final Joint joint) {
		return entries.computeIfAbsent(joint.node(), node -> new Entry(node, joint.wire(), joint.strand()));
	}

	/** 지금 신호가 바깥이나 신호를 준 전선에서 여전히 나오는지. */
	private boolean isBacked(final Map<Node, Entry> entries, final Entry entry) {
		Strand strand = entry.strand;
		if (strand.charge <= strand.source * Strand.UNIT || this.comesFromUnloaded(entry)) {
			return true;
		}

		if (strand.from == 0) {
			return false;
		}

		Direction direction = Direction.from3DDataValue((strand.from - 1) % 6);
		Joint joint = direction.getAxis() == entry.node.face().getAxis() ? null : entry.joint(direction);
		return joint != null && joint.way().code(direction) == strand.from && this.entry(entries, joint).passes() >= strand.charge;
	}

	/** 정해지지 않은 전선이 바깥과 옆 전선에서 받는 신호를 읽고, 센 곳부터 퍼뜨린다. */
	private void spread(final Map<Node, Entry> entries, final Set<Entry> unsettled) {
		@Nullable ArrayDeque<Entry>[] byCharge = newBuckets();
		for (Entry entry : unsettled) {
			int source = entry.strand.source * Strand.UNIT;
			if (source > 0 && source >= entry.strand.charge) {
				entry.set(source, 0);
			}

			for (Direction direction : sides(entry.node.face())) {
				Joint joint = entry.joint(direction);
				if (joint != null) {
					int charge = this.entry(entries, joint).passes();
					if (charge > entry.strand.charge) {
						entry.set(charge, joint.way().code(direction));
					}
				}
			}

			enqueue(byCharge, entry);
		}

		for (int charge = Strand.MAX_CHARGE; charge > 0; charge--) {
			ArrayDeque<Entry> bucket = byCharge[charge];
			while (bucket != null && !bucket.isEmpty()) {
				Entry entry = bucket.poll();
				int left = entry.passes();
				if (entry.strand.charge != charge || left <= 0) {
					continue;
				}

				for (Direction direction : sides(entry.node.face())) {
					Joint joint = entry.joint(direction);
					if (joint != null) {
						Entry other = this.entry(entries, joint);
						if (other.strand.charge < left) {
							other.set(left, joint.way().codeBack(entry.node.face(), direction));
							enqueue(byCharge, other);
						}
					}
				}
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static @Nullable ArrayDeque<Entry>[] newBuckets() {
		return new ArrayDeque[Strand.MAX_CHARGE + 1];
	}

	private static void enqueue(final @Nullable ArrayDeque<Entry>[] byCharge, final Entry entry) {
		int charge = entry.strand.charge;
		if (charge > 0) {
			if (byCharge[charge] == null) {
				byCharge[charge] = new ArrayDeque<>();
			}

			byCharge[charge].add(entry);
		}
	}

	/** 달라진 전선을 저장하고 보이는 모습을 다시 보낸다. @return 세기가 달라진 전선 */
	private List<Reach> finish(final Collection<Entry> entries, final Set<Entry> roots) {
		List<Reach> changed = new ArrayList<>();
		for (Entry entry : entries) {
			Strand strand = entry.strand;
			boolean same = strand.charge == entry.chargeBefore && strand.source == entry.sourceBefore && strand.from == entry.fromBefore;
			if ((!same || roots.contains(entry)) && this.awaitsChunk(entry)) {
				this.frontier.add(entry.node);
			}

			if (same) {
				continue;
			}

			if (strand.strength() == Strand.strength(entry.chargeBefore)) {
				entry.wire.setChanged();
			} else {
				entry.wire.changed();
				changed.add(new Reach(entry.node, strand.arms));
			}
		}

		return changed;
	}

	/** 신호가 아직 불러오지 않은 쪽에서 들어왔으면 그대로 지킨다. 그쪽을 불러오면 다시 계산한다. */
	private boolean comesFromUnloaded(final Entry entry) {
		if (entry.strand.from == 0) {
			return false;
		}

		int code = entry.strand.from - 1;
		Direction direction = Direction.from3DDataValue(code % 6);
		Way way = WAYS[code / 6];
		Node target = way.target(entry.node.pos(), entry.node.face(), direction);
		// 같은 칸에서 온 신호는 옆 칸과 상관없다
		return !this.level.isLoaded(target.pos()) || way == Way.AROUND && !this.level.isLoaded(entry.node.pos().relative(direction));
	}

	/** 레버나 이은 기기처럼 전선 바깥에서 들어오는 신호. 가루와 다른 전선의 신호는 받침 블록을 거쳐도 받지 않는다. */
	private int readSource(final Node node, final Strand strand) {
		DustSwitch dust = (DustSwitch)Blocks.REDSTONE_WIRE;
		boolean dustBefore = dust.coppercircuits$setSignalling(false);
		boolean mutedBefore = CopperWireBlock.setMuted(true);
		try {
			int best = 0;
			for (Direction direction : Direction.values()) {
				if (direction == node.face().getOpposite()) {
					continue;
				}

				BlockPos beside = node.pos().relative(direction);
				if (!this.level.isLoaded(beside)) {
					continue;
				}

				BlockState state = this.level.getBlockState(beside);
				if (state.getBlock() instanceof WireDevice device) {
					best = Math.max(best, strand.isLinked(direction) ? device.signalToWire(this.level, beside, state, direction.getOpposite()) : 0);
				} else {
					best = Math.max(best, this.signalFrom(beside, direction));
				}
			}

			return Math.min(best, 15);
		} finally {
			dust.coppercircuits$setSignalling(dustBefore);
			CopperWireBlock.setMuted(mutedBefore);
		}
	}

	private int signalFrom(final BlockPos pos, final Direction direction) {
		return this.level.isLoaded(pos) ? this.level.getSignal(pos, direction) : 0;
	}

	// ---- 이웃에게 알리기 ----

	/** 세기가 바뀐 전선과, 그 신호가 닿는 방향. */
	private record Reach(Node node, int arms) {
	}

	private void tellNeighbours(final List<Reach> changed) {
		Set<BlockPos> touched = new LinkedHashSet<>();
		Set<BlockPos> conductors = new LinkedHashSet<>();
		for (Reach reach : changed) {
			BlockPos pos = reach.node().pos();
			for (Direction direction : Direction.values()) {
				BlockPos beside = pos.relative(direction);
				if (direction != reach.node().face() && !Strand.has(reach.arms(), direction) || !this.level.isLoaded(beside)) {
					continue;
				}

				BlockState state = this.level.getBlockState(beside);
				if (state.isAir() || state.getBlock() instanceof CopperWireBlock) {
					continue;
				}

				touched.add(beside);
				if (state.isRedstoneConductor(this.level, beside)) {
					conductors.add(beside);
				}
			}
		}

		for (BlockPos pos : touched) {
			BlockState state = this.level.getBlockState(pos);
			if (state.getBlock() instanceof WireDevice device) {
				device.wireChanged(this.level, pos, state);
			} else if (!(state.getBlock() instanceof RedstoneWireBlock)) {
				this.level.neighborChanged(pos, Content.WIRE, null);
			}
		}

		for (BlockPos pos : conductors) {
			this.level.updateNeighborsAt(pos, Content.WIRE, null);
		}
	}
}
