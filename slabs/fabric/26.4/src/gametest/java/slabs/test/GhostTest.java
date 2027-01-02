package slabs.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import slabs.Ghost;
import slabs.Slabs;

/** 미리 보인 자리와 실제로 놓인 자리가 언제나 같은지, 조준을 고루 바꿔 가며 견준다. */
public class GhostTest {
	private static final BlockPos CENTER = new BlockPos(3, 3, 3);
	private static final double[] AIMS = {0.1, 0.5, 0.9};

	/** 온전한 블록의 여섯 면. */
	@GameTest
	public void onFullBlock(final GameTestHelper test) {
		Bench bench = new Bench(test);
		int placed = 0;
		for (Block item : items()) {
			for (Direction face : Direction.values()) {
				for (double a : AIMS) {
					for (double b : AIMS) {
						for (boolean sneak : new boolean[] {false, true}) {
							clear(test);
							test.setBlock(CENTER, Blocks.STONE);
							placed += compare(bench, item, face, face.getStepX() == 0 ? a : edge(face), face.getStepY() == 0 ? b : edge(face), face.getStepZ() == 0 ? face.getStepX() == 0 ? b : a : edge(face), sneak) ? 1 : 0;
						}
					}
				}
			}
		}

		bench.same(placed, 3 * 6 * 9 * 2, "놓인 횟수");
		test.succeed();
	}

	/** 이미 놓인 조각을 이어 누를 때. 합쳐지거나 막히는 경우가 섞여 있다. */
	@GameTest
	public void onPieces(final GameTestHelper test) {
		Bench bench = new Bench(test);
		int placed = 0;
		int refused = 0;
		for (Block item : items()) {
			for (Direction first : Direction.values()) {
				for (double aim : AIMS) {
					for (Direction face : Direction.values()) {
						for (double second : AIMS) {
							clear(test);
							BlockPos support = CENTER.relative(first.getOpposite());
							test.setBlock(support, Blocks.STONE);
							bench.use(item, support, first, first.getStepX() == 0 ? aim : edge(first), first.getStepY() == 0 ? aim : edge(first), first.getStepZ() == 0 ? aim : edge(first), Direction.NORTH, false);
							var box = bench.state(CENTER).getShape(bench.level, test.absolutePos(CENTER)).bounds();
							double x = at(box.minX, box.maxX, face.getStepX(), second);
							double y = at(box.minY, box.maxY, face.getStepY(), second);
							double z = at(box.minZ, box.maxZ, face.getStepZ(), second);
							if (compare(bench, item, face, x, y, z, false)) {
								placed++;
							} else {
								refused++;
							}
						}
					}
				}
			}
		}

		bench.check(placed > 500 && refused > 20, "놓임 " + placed + ", 막힘 " + refused);
		test.succeed();
	}

	private static List<Block> items() {
		Slabs.Family oak = Slabs.FAMILIES.get(Blocks.OAK_SLAB);
		return List.of(Blocks.OAK_SLAB, oak.vertical(), oak.mini());
	}

	private static double edge(final Direction face) {
		return face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
	}

	private static double at(final double min, final double max, final int step, final double aim) {
		return step > 0 ? max : step < 0 ? min : min + (max - min) * aim;
	}

	private static void clear(final GameTestHelper test) {
		for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) {
			test.setBlock(pos, Blocks.AIR);
		}
	}

	/** 놓였으면 true. */
	private static boolean compare(final Bench bench, final Block item, final Direction face, final double x, final double y, final double z, final boolean sneak) {
		ServerLevel level = bench.level;
		BlockPos clicked = bench.test.absolutePos(CENTER);
		String name = "%s %s %.2f %.2f %.2f".formatted(item, face, x, y, z);
		ItemStack stack = new ItemStack(item);
		Ghost ghost = Ghost.of(Bench.ready(level, stack, Direction.NORTH, sneak), InteractionHand.MAIN_HAND, Bench.hit(clicked, face, x, y, z));
		BlockPos pos = ghost == null ? clicked : ghost.pos();
		VoxelShape before = shape(level, pos);
		boolean placed = Bench.use(level, stack, clicked, face, x, y, z, Direction.NORTH, sneak);
		bench.same(ghost != null, placed, name + " 보임");
		if (ghost != null) {
			VoxelShape added = Shapes.join(shape(level, pos), before, BooleanOp.ONLY_FIRST);
			bench.check(!Shapes.joinIsNotEmpty(added, ghost.shape(), BooleanOp.NOT_SAME), name + " 자리: " + ghost.shape() + " / " + added);
		}

		return placed;
	}

	private static VoxelShape shape(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getShape(level, pos, CollisionContext.empty());
	}
}
