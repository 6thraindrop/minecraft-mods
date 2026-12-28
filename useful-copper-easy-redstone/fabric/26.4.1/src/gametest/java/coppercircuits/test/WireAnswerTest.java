package coppercircuits.test;

import coppercircuits.device.WireDevice;
import coppercircuits.wire.CopperWireBlock;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import coppercircuits.wire.WireNetwork.Node;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 바뀐 곳만 계산한 답이, 전선 전체를 처음부터 계산한 답과 언제나 같은지. */
public class WireAnswerTest {
	private static final String LONG = "useful_copper_easy_redstone_test:long";
	private static final int UNIT = 12;

	// ---- 처음부터 계산한 답 ----

	private static int cost(final Strand strand) {
		return switch (strand.age()) {
			case UNAFFECTED -> 3;
			case EXPOSED -> 4;
			case WEATHERED -> 6;
			case OXIDIZED -> 12;
		};
	}

	private static int source(final ServerLevel level, final Node node) {
		boolean before = CopperWireBlock.setMuted(true);
		try {
			int best = 0;
			for (Direction direction : Direction.values()) {
				BlockPos beside = node.pos().relative(direction);
				if (direction != node.face().getOpposite() && !(level.getBlockState(beside).getBlock() instanceof WireDevice)) {
					best = Math.max(best, level.getSignal(beside, direction));
				}
			}

			return best;
		} finally {
			CopperWireBlock.setMuted(before);
		}
	}

	private static void check(final ServerLevel level, final List<Node> nodes, final String when) {
		Map<Node, Integer> best = new HashMap<>();
		PriorityQueue<Map.Entry<Node, Integer>> queue = new PriorityQueue<>(Comparator.comparingInt(entry -> -entry.getValue()));
		for (Node node : nodes) {
			int charge = source(level, node) * UNIT;
			best.put(node, charge);
			queue.add(Map.entry(node, charge));
		}

		while (!queue.isEmpty()) {
			var entry = queue.poll();
			int left = entry.getValue() - cost(WireNetwork.strandAt(level, entry.getKey().pos(), entry.getKey().face()));
			if (best.get(entry.getKey()) > entry.getValue() || left <= 0) {
				continue;
			}

			for (Node other : WireNetwork.joinedTo(level, entry.getKey())) {
				if (best.getOrDefault(other, 0) < left) {
					best.put(other, left);
					queue.add(Map.entry(other, left));
				}
			}
		}

		for (Node node : nodes) {
			Strand strand = WireNetwork.strandAt(level, node.pos(), node.face());
			int expected = (best.get(node) + UNIT - 1) / UNIT;
			if (strand.strength() != expected) {
				throw new IllegalStateException("%s %s의 세기: %d여야 하는데 %d".formatted(when, node, expected, strand.strength()));
			}

			long joined = Direction.stream().filter(strand::isJoined).count();
			if (joined != WireNetwork.joinedTo(level, node).size()) {
				throw new IllegalStateException("%s %s의 이어진 방향이 맞지 않는다".formatted(when, node));
			}
		}
	}

	// ---- 무작위로 바꾸기 ----

	private static final class Scramble {
		final Bench bench;
		final GameTestHelper test;
		final RandomSource random;
		final int length;

		Scramble(final GameTestHelper test, final long seed, final int length) {
			this.test = test;
			this.bench = new Bench(test);
			this.random = RandomSource.create(seed);
			this.length = length;
		}

		BlockPos somewhere() {
			return new BlockPos(1 + this.random.nextInt(this.length), 1 + this.random.nextInt(3), 1 + this.random.nextInt(3));
		}

		Direction side() {
			return Direction.values()[this.random.nextInt(6)];
		}

		List<Node> strands() {
			List<Node> nodes = new ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(this.length + 2, 4, 4))) {
				BlockPos absolute = this.test.absolutePos(pos);
				for (Direction face : Direction.values()) {
					if (WireNetwork.strandAt(this.test.getLevel(), absolute, face) != null) {
						nodes.add(new Node(absolute, face));
					}
				}
			}

			return nodes;
		}

		ItemStack wire() {
			DyeColor coat = switch (this.random.nextInt(6)) {
				case 0 -> DyeColor.RED;
				case 1 -> DyeColor.BLUE;
				default -> null;
			};
			return Bench.wire(coat, WeatherState.values()[this.random.nextInt(4)]);
		}

		String step() {
			BlockPos pos = this.somewhere();
			switch (this.random.nextInt(12)) {
				case 0, 1, 2, 3 -> {
					Direction face = this.side();
					if (!this.test.getBlockState(pos.relative(face)).isAir()) {
						this.bench.put(this.wire(), pos, face);
					}

					return "전선 놓기 " + pos + face;
				}
				case 4 -> {
					this.test.setBlock(pos, Blocks.AIR);
					return "비우기 " + pos;
				}
				case 5, 6 -> {
					this.test.setBlock(pos, Blocks.STONE);
					return "돌 놓기 " + pos;
				}
				case 7 -> {
					this.test.setBlock(pos, Blocks.REDSTONE_BLOCK);
					return "레드스톤 블록 놓기 " + pos;
				}
				case 8 -> {
					if (this.test.getBlockState(pos.below()).is(Blocks.STONE)) {
						this.test.setBlock(pos, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWER, this.random.nextInt(16)));
						// 바닐라 압력판처럼, 눌릴 때 받침 블록의 이웃에게도 알린다
						this.test.getLevel().updateNeighborsAt(this.test.absolutePos(pos.below()), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE);
					}

					return "약한 신호 놓기 " + pos;
				}
				default -> {
					// 있는 전선을 골라 녹을 긁거나 피복을 씌우거나 벗긴다
					List<Node> nodes = this.strands();
					if (nodes.isEmpty()) {
						return "없음";
					}

					Node node = nodes.get(this.random.nextInt(nodes.size()));
					ItemStack tool = new ItemStack(List.of(Items.IRON_AXE, Items.SHEARS, Items.HONEYCOMB, Items.CARPET.pick(DyeColor.RED)).get(this.random.nextInt(4)));
					this.bench.use(tool, this.test.relativePos(node.pos()), node.face());
					this.bench.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					return tool.getItem() + " 쓰기 " + node;
				}
			}
		}

		void run(final int steps) {
			// 바닥에 한 줄을 깔고 시작해 먼 곳까지 이어지게 한다
			for (int x = 1; x <= this.length; x++) {
				this.test.setBlock(new BlockPos(x, 0, 2), Blocks.STONE);
				this.bench.put(this.wire(), new BlockPos(x, 1, 2), Direction.DOWN);
			}

			long lit = 0;
			for (int i = 0; i < steps; i++) {
				String what = this.step();
				List<Node> nodes = this.strands();
				check(this.test.getLevel(), nodes, i + "번째, " + what + " 뒤");
				lit += nodes.stream().filter(node -> WireNetwork.strandAt(this.test.getLevel(), node.pos(), node.face()).strength() > 0).count();
			}

			this.test.assertTrue(lit > steps * 2L, "켜진 전선이 너무 적어 시험이 되지 않는다: " + lit);
			this.test.succeed();
		}
	}

	@GameTest(structure = LONG)
	public void randomChangesInSmallSpace(final GameTestHelper test) {
		new Scramble(test, 1, 6).run(1500);
	}

	@GameTest(structure = LONG)
	public void randomChangesInSmallSpaceAgain(final GameTestHelper test) {
		new Scramble(test, 2, 9).run(1500);
	}

	@GameTest(structure = LONG)
	public void randomChangesAlongLongLine(final GameTestHelper test) {
		new Scramble(test, 3, 60).run(800);
	}

	@GameTest(structure = LONG)
	public void randomChangesAlongLongLineAgain(final GameTestHelper test) {
		new Scramble(test, 4, 40).run(800);
	}

	// ---- 청크가 내려간 경계 ----

	private static void force(final ServerLevel level, final int chunkX, final int chunkZ, final boolean on) {
		level.setChunkForced(chunkX, chunkZ, on);
		if (on) {
			level.getChunk(chunkX, chunkZ);
		}
	}

	private static int strength(final ServerLevel level, final BlockPos pos, final Direction face) {
		Strand strand = WireNetwork.strandAt(level, pos, face);
		return strand == null ? -1 : strand.strength();
	}

	/** 조건이 맞을 때마다 다음 일로 넘어간다. */
	private static void steps(final GameTestHelper test, final List<BooleanSupplier> ready, final List<Runnable> actions) {
		int[] at = new int[2];
		test.onEachTick(() -> {
			if (at[0] < actions.size() && ++at[1] > 5 && ready.get(at[0]).getAsBoolean()) {
				at[1] = 0;
				actions.get(at[0]++).run();
			}
		});
	}

	/** 청크 두 곳에 걸친 전선. 한쪽이 내려간 동안 끈 신호는, 그쪽을 불러오면 꺼진다. */
	@GameTest(maxTicks = 2000)
	public void wiresAcrossUnloadedChunks(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		Bench bench = new Bench(test);
		// 강제로 불러온 청크에서 두 칸까지 함께 불러오므로, 경계는 세 번째 청크다
		int chunkX = 1300;
		int chunkZ = 1300;
		for (int x = 0; x <= 5; x++) {
			force(level, chunkX + x, chunkZ, true);
		}

		BlockPos start = new BlockPos((chunkX + 2) * 16, 100, chunkZ * 16 + 8);
		for (int x = -1; x < 32; x++) {
			level.setBlockAndUpdate(start.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
			if (x >= 0) {
				Bench.attach(bench.player, Bench.wire(null, WeatherState.UNAFFECTED), start.offset(x, 0, 0), Direction.DOWN);
			}
		}

		BlockPos source = start.west();
		BlockPos near = start.east(15);
		BlockPos far = start.east(16);
		level.setBlockAndUpdate(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
		steps(test,
			List.of(() -> true, () -> !level.isLoaded(far) && level.isLoaded(near), () -> level.isLoaded(far), () -> !level.isLoaded(near) && level.isLoaded(far), () -> level.isLoaded(near)),
			List.of(
				() -> {
					bench.same(strength(level, near, Direction.DOWN), 12, "경계 앞");
					bench.same(strength(level, far, Direction.DOWN), 11, "경계 뒤");
					// 0번만 남기면 2번까지 불러와 있고 3번부터 내려간다
					for (int x = 1; x <= 5; x++) {
						force(level, chunkX + x, chunkZ, false);
					}
				},
				() -> {
					level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
					bench.same(strength(level, near, Direction.DOWN), 0, "먼 쪽이 내려간 동안 끈 전선");
					force(level, chunkX + 5, chunkZ, true);
				},
				() -> {
					bench.same(strength(level, far, Direction.DOWN), 0, "다시 불러온 전선");
					bench.same(strength(level, start.east(31), Direction.DOWN), 0, "다시 불러온 전선의 끝");
					level.setBlockAndUpdate(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
					bench.same(strength(level, far, Direction.DOWN), 11, "다시 켠 전선");
					// 5번만 남기면 신호가 나오는 쪽이 내려간다
					force(level, chunkX, chunkZ, false);
				},
				() -> {
					// 남은 쪽을 건드려도 내려간 쪽에서 오던 신호는 그대로다
					level.setBlockAndUpdate(far.above(), Blocks.STONE.defaultBlockState());
					Bench.attach(bench.player, Bench.wire(null, WeatherState.UNAFFECTED), far.east().south(), Direction.DOWN);
					level.setBlockAndUpdate(far.east().south().below(), Blocks.STONE.defaultBlockState());
					Bench.attach(bench.player, Bench.wire(null, WeatherState.UNAFFECTED), far.east().south(), Direction.DOWN);
					bench.same(strength(level, far, Direction.DOWN), 11, "신호가 나오는 쪽이 내려간 전선");
					bench.same(strength(level, far.east().south(), Direction.DOWN), 11, "그 전선에 새로 이은 전선");
					force(level, chunkX, chunkZ, true);
				},
				() -> {
					bench.same(strength(level, far, Direction.DOWN), 11, "신호가 나오는 쪽을 다시 불러온 전선");
					level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
					bench.same(strength(level, far.east().south(), Direction.DOWN), 0, "다시 끈 전선");
					force(level, chunkX, chunkZ, false);
					force(level, chunkX + 5, chunkZ, false);
					test.succeed();
				}
			)
		);
	}

	/** 모서리를 돌아가는 전선에서, 가운데의 빈 칸이 있는 청크만 내려간 때. */
	@GameTest(maxTicks = 2000)
	public void wrappedWiresAcrossMissingCorner(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		Bench bench = new Bench(test);
		int chunkX = 1400;
		int chunkZ = 1400;
		for (int x = -2; x <= 3; x++) {
			for (int z = -2; z <= 3; z++) {
				force(level, chunkX + x, chunkZ + z, true);
			}
		}

		// 받침 블록의 서쪽 면에서 남쪽 면으로 돌아간다
		BlockPos support = new BlockPos(chunkX * 16 + 16, 100, chunkZ * 16 + 15);
		BlockPos first = support.west();
		BlockPos second = support.south();
		BlockPos corner = support.west().south();
		level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
		Bench.attach(bench.player, Bench.wire(null, WeatherState.UNAFFECTED), first, Direction.EAST);
		Bench.attach(bench.player, Bench.wire(null, WeatherState.UNAFFECTED), second, Direction.NORTH);
		level.setBlockAndUpdate(first.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		steps(test,
			List.of(() -> true, () -> !level.isLoaded(corner) && level.isLoaded(first) && level.isLoaded(second), () -> level.isLoaded(corner)),
			List.of(
				() -> {
					bench.same(strength(level, second, Direction.NORTH), 15, "모서리를 돌아온 신호");
					for (int x = -2; x <= 3; x++) {
						for (int z = -2; z <= 3; z++) {
							if (!(x == -2 && z == -2 || x == 3 && z == 3)) {
								force(level, chunkX + x, chunkZ + z, false);
							}
						}
					}
				},
				() -> {
					level.setBlockAndUpdate(first.above(), Blocks.AIR.defaultBlockState());
					bench.same(strength(level, first, Direction.EAST), 0, "끈 전선");
					force(level, chunkX, chunkZ + 1, true);
				},
				() -> {
					bench.same(strength(level, second, Direction.NORTH), 0, "모서리를 불러온 뒤의 전선");
					force(level, chunkX, chunkZ + 1, false);
					force(level, chunkX - 2, chunkZ - 2, false);
					force(level, chunkX + 3, chunkZ + 3, false);
					test.succeed();
				}
			)
		);
	}
}
