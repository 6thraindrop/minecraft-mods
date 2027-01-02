package slabs.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import slabs.MiniBlock;
import slabs.PartBlock;
import slabs.Slabs;
import slabs.VerticalSlabBlock;
import slabs.VerticalSlabBlock.Place;

/** 조준한 곳에 맞게 놓이고 합쳐지는지 본다. */
public class PlaceTest {
	private static final BlockPos WALL = new BlockPos(3, 2, 2);
	/** 벽의 남쪽 면에 붙는 칸. */
	private static final BlockPos FRONT = WALL.south();

	private static Slabs.Family oak() {
		return Slabs.FAMILIES.get(Blocks.OAK_SLAB);
	}

	private static Slabs.Family stone() {
		return Slabs.FAMILIES.get(Blocks.STONE_SLAB);
	}

	private static Bench bench(final GameTestHelper test) {
		test.setBlock(WALL, Blocks.STONE);
		return new Bench(test);
	}

	@GameTest
	public void horizontalThirds(final GameTestHelper test) {
		Bench bench = bench(test);
		for (double y : new double[] {0.1, 0.32, 0.35, 0.5, 0.65, 0.68, 0.9}) {
			test.setBlock(FRONT, Blocks.AIR);
			bench.check(bench.use(Blocks.OAK_SLAB, WALL, Direction.SOUTH, 0.5, y, 1, Direction.NORTH, false), "놓이지 않음");
			bench.same(bench.box(FRONT), y < 0.33 ? "0 0 0 - 16 8 16" : y < 0.66 ? "0 4 0 - 16 12 16" : "0 8 0 - 16 16 16", "높이 " + y);
		}

		test.succeed();
	}

	@GameTest
	public void horizontalTopAndBottomFaces(final GameTestHelper test) {
		Bench bench = bench(test);
		bench.use(Blocks.OAK_SLAB, WALL, Direction.UP, 0.5, 1, 0.5, Direction.NORTH, false);
		bench.has(WALL.above(), SlabBlock.TYPE, SlabType.BOTTOM, "윗면");
		bench.use(Blocks.OAK_SLAB, WALL, Direction.DOWN, 0.5, 0, 0.5, Direction.NORTH, false);
		bench.has(WALL.below(), SlabBlock.TYPE, SlabType.TOP, "아랫면");
		bench.use(Blocks.OAK_SLAB, WALL.above(), Direction.UP, 0.5, 0.5, 0.5, Direction.NORTH, false);
		bench.has(WALL.above(), SlabBlock.TYPE, SlabType.DOUBLE, "두 겹");
		test.succeed();
	}

	/** 중앙 반블록의 옆면은 어디를 눌러도 중앙으로 이어지고, 재료가 달라도 된다. */
	@GameTest
	public void middleContinues(final GameTestHelper test) {
		Bench bench = bench(test);
		bench.use(Blocks.OAK_SLAB, WALL, Direction.SOUTH, 0.5, 0.5, 1, Direction.NORTH, false);
		bench.use(Blocks.STONE_SLAB, FRONT, Direction.EAST, 1, 0.27, 0.5, Direction.WEST, false);
		bench.check(bench.state(FRONT.east()).is(stone().middle()), "이어진 중앙 반블록 " + bench.state(FRONT.east()));
		bench.check(!bench.use(Blocks.OAK_SLAB, FRONT, Direction.NORTH, 0.5, 0.5, 0, Direction.SOUTH, false), "벽에 막힌 곳에 놓임");
		bench.check(bench.use(Blocks.OAK_SLAB, FRONT, Direction.UP, 0.5, 0.75, 0.5, Direction.NORTH, false), "윗면에 놓이지 않음");
		bench.check(bench.state(FRONT).is(oak().middle()), "중앙 반블록이 바뀜");
		bench.has(FRONT.above(), SlabBlock.TYPE, SlabType.BOTTOM, "중앙 반블록 위");
		test.succeed();
	}

	@GameTest
	public void verticalAgainstWalls(final GameTestHelper test) {
		Bench bench = bench(test);
		String[] boxes = {"0 0 8 - 16 16 16", "0 0 0 - 16 16 8", "8 0 0 - 16 16 16", "0 0 0 - 8 16 16"};
		Direction[] faces = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
		for (int i = 0; i < 4; i++) {
			Direction face = faces[i];
			bench.use(oak().vertical(), WALL, face, 0.5 + face.getStepX() * 0.5, 0.9, 0.5 + face.getStepZ() * 0.5, face.getOpposite(), false);
			bench.same(bench.box(WALL.relative(face)), boxes[i], face + " 벽");
		}

		test.succeed();
	}

	/** 웅크리면 벽에서 튀어나오게 놓이고, 좌우 조준으로 자리를 고른다. */
	@GameTest
	public void verticalSneaking(final GameTestHelper test) {
		Bench bench = bench(test);
		for (double x : new double[] {0.1, 0.5, 0.9}) {
			test.setBlock(FRONT, Blocks.AIR);
			bench.use(oak().vertical(), WALL, Direction.SOUTH, x, 0.5, 1, Direction.NORTH, true);
			bench.same(bench.box(FRONT), x < 0.3 ? "0 0 0 - 8 16 16" : x < 0.6 ? "4 0 0 - 12 16 16" : "8 0 0 - 16 16 16", "조준 " + x);
		}

		test.succeed();
	}

	@GameTest
	public void verticalOnFloor(final GameTestHelper test) {
		Bench bench = bench(test);
		for (Direction look : Direction.Plane.HORIZONTAL) {
			for (double aim : new double[] {0.1, 0.5, 0.9}) {
				test.setBlock(WALL.above(), Blocks.AIR);
				bench.use(oak().vertical(), WALL, Direction.UP, look.getAxis() == Axis.X ? aim : 0.5, 1, look.getAxis() == Axis.Z ? aim : 0.5, look, false);
				bench.has(WALL.above(), VerticalSlabBlock.AXIS, look.getAxis(), look + " 축");
				bench.has(WALL.above(), VerticalSlabBlock.PLACE, aim < 0.3 ? Place.LOW : aim < 0.6 ? Place.MIDDLE : Place.HIGH, look + " 자리 " + aim);
			}
		}

		test.succeed();
	}

	@GameTest
	public void verticalContinuesAndMerges(final GameTestHelper test) {
		Bench bench = bench(test);
		bench.use(oak().vertical(), WALL, Direction.UP, 0.5, 1, 0.5, Direction.NORTH, false);
		BlockPos first = WALL.above();
		bench.use(oak().vertical(), first, Direction.EAST, 1, 0.5, 0.3, Direction.WEST, false);
		bench.same(bench.state(first.east()), bench.state(first), "옆으로 이은 벽");
		bench.use(oak().vertical(), first, Direction.UP, 0.5, 1, 0.3, Direction.EAST, false);
		bench.same(bench.state(first.above()), bench.state(first), "위로 이은 벽");
		bench.use(oak().vertical(), WALL, Direction.SOUTH, 0.5, 0.5, 1, Direction.NORTH, false);
		bench.use(stone().vertical(), FRONT, Direction.SOUTH, 0.5, 0.5, 0.5, Direction.NORTH, false);
		bench.has(FRONT, VerticalSlabBlock.PLACE, Place.LOW, "다른 재료와는 합쳐지지 않음");
		bench.use(oak().vertical(), FRONT, Direction.SOUTH, 0.5, 0.5, 0.5, Direction.NORTH, false);
		bench.has(FRONT, VerticalSlabBlock.PLACE, Place.DOUBLE, "합친 벽");
		test.succeed();
	}

	/** 바닥과 벽만 눌러도 스물일곱 자리 가운데 누른 면에 붙는 자리는 모두 놓을 수 있다. */
	@GameTest
	public void miniSpots(final GameTestHelper test) {
		Bench bench = bench(test);
		double[] aims = {0.1, 0.5, 0.9};
		for (int a = 0; a < 3; a++) {
			for (int b = 0; b < 3; b++) {
				test.setBlock(WALL.above(), Blocks.AIR);
				test.setBlock(FRONT, Blocks.AIR);
				bench.use(oak().mini(), WALL, Direction.UP, aims[a], 1, aims[b], Direction.NORTH, false);
				bench.same(bench.box(WALL.above()), "%d 0 %d - %d 8 %d".formatted(a * 4, b * 4, a * 4 + 8, b * 4 + 8), "바닥");
				bench.use(oak().mini(), WALL, Direction.SOUTH, aims[a], aims[b], 1, Direction.NORTH, false);
				bench.same(bench.box(FRONT), "%d %d 0 - %d %d 8".formatted(a * 4, b * 4, a * 4 + 8, b * 4 + 8), "벽");
			}
		}

		test.succeed();
	}

	@GameTest
	public void miniFillsBlock(final GameTestHelper test) {
		Bench bench = bench(test);
		BlockPos pos = WALL.above();
		Block mini = oak().mini();
		for (double x : new double[] {0.1, 0.9}) {
			for (double z : new double[] {0.1, 0.9}) {
				bench.check(bench.use(mini, WALL, Direction.UP, x, 1, z, Direction.NORTH, false), "아래층");
			}
		}

		bench.has(pos, MiniBlock.COUNT, 4, "아래층 개수");
		bench.same(bench.box(pos), "0 0 0 - 16 8 16", "아래층 모양");
		bench.check(!bench.use(mini, WALL, Direction.UP, 0.5, 1, 0.5, Direction.NORTH, false), "겹치는 자리에 놓임");
		bench.check(!bench.use(stone().mini(), pos, Direction.UP, 0.1, 0.5, 0.1, Direction.NORTH, false) || bench.state(pos).is(mini), "다른 재료가 섞임");
		test.setBlock(pos.above(), Blocks.AIR);
		for (double x : new double[] {0.1, 0.9}) {
			for (double z : new double[] {0.1, 0.9}) {
				bench.check(bench.use(mini, pos, Direction.UP, x, 0.5, z, Direction.NORTH, false), "위층");
			}
		}

		bench.has(pos, MiniBlock.COUNT, 8, "가득 찬 개수");
		BlockPos at = test.absolutePos(pos);
		bench.check(bench.state(pos).isSolidRender() && bench.state(pos).isCollisionShapeFullBlock(bench.level, at), "가득 찬 칸은 온전한 블록이어야 함");
		test.succeed();
	}

	/** 중앙 조각의 바깥쪽에는 자리가 없으므로 옆 칸에 놓인다. */
	@GameTest
	public void miniBesideCentered(final GameTestHelper test) {
		Bench bench = bench(test);
		BlockPos pos = WALL.above();
		bench.use(oak().mini(), WALL, Direction.UP, 0.5, 1, 0.5, Direction.NORTH, false);
		bench.use(oak().mini(), pos, Direction.EAST, 0.75, 0.25, 0.5, Direction.WEST, false);
		bench.has(pos, MiniBlock.COUNT, 1, "중앙 조각");
		bench.same(bench.box(pos.east()), "0 0 4 - 8 8 12", "옆 칸");
		bench.use(oak().mini(), pos, Direction.UP, 0.5, 0.5, 0.5, Direction.WEST, false);
		bench.same(bench.box(pos), "4 0 4 - 12 16 12", "중앙 기둥");
		test.succeed();
	}

	@GameTest
	public void water(final GameTestHelper test) {
		Bench bench = bench(test);
		for (Block block : List.of(Blocks.OAK_SLAB, oak().vertical(), oak().mini())) {
			test.setBlock(FRONT, Blocks.WATER);
			bench.use(block, WALL, Direction.SOUTH, 0.5, 0.5, 1, Direction.NORTH, false);
			bench.has(FRONT, PartBlock.WATERLOGGED, true, block + " 물");
			test.setBlock(FRONT, Blocks.AIR);
		}

		test.succeed();
	}

	@GameTest
	public void turnedStructures(final GameTestHelper test) {
		Bench bench = bench(test);
		BlockPos from = WALL.above();
		bench.use(oak().mini(), WALL, Direction.UP, 0.1, 1, 0.5, Direction.NORTH, false);
		bench.same(bench.box(from), "0 0 4 - 8 8 12", "돌리기 전");
		test.setBlock(from.above(), oak().vertical().defaultBlockState().setValue(VerticalSlabBlock.AXIS, Axis.X).setValue(VerticalSlabBlock.PLACE, Place.LOW));
		StructureTemplate saved = StructureTemplate.createFromWorld(test.getLevel(), test.absolutePos(from), new Vec3i(1, 2, 1), "test", false, List.of());
		BlockPos to = new BlockPos(5, 3, 5);
		record Turn(Mirror mirror, Rotation rotation, String mini, String vertical) {
		}

		for (Turn turn : List.of(
			new Turn(Mirror.NONE, Rotation.NONE, "0 0 4 - 8 8 12", "0 0 0 - 8 16 16"),
			new Turn(Mirror.NONE, Rotation.CLOCKWISE_90, "4 0 0 - 12 8 8", "0 0 0 - 16 16 8"),
			new Turn(Mirror.NONE, Rotation.CLOCKWISE_180, "8 0 4 - 16 8 12", "8 0 0 - 16 16 16"),
			new Turn(Mirror.FRONT_BACK, Rotation.NONE, "8 0 4 - 16 8 12", "8 0 0 - 16 16 16"),
			new Turn(Mirror.FRONT_BACK, Rotation.CLOCKWISE_90, "4 0 8 - 12 8 16", "0 0 8 - 16 16 16")
		)) {
			test.setBlock(to, Blocks.AIR);
			test.setBlock(to.above(), Blocks.AIR);
			BlockPos start = test.absolutePos(to);
			saved.placeInWorld(
				test.getLevel(), start, start, new StructurePlaceSettings().setMirror(turn.mirror).setRotation(turn.rotation), test.getLevel().getRandom(), Block.UPDATE_CLIENTS
			);
			bench.same(bench.box(to), turn.mini, turn + " 미니");
			bench.same(bench.box(to.above()), turn.vertical, turn + " 세로");
		}

		test.succeed();
	}

	/** 횃불은 바닐라 규칙대로, 칸 경계에 닿은 넓은 면과 중앙에 선 윗면에만 놓인다. */
	@GameTest
	public void torches(final GameTestHelper test) {
		Bench bench = new Bench(test);
		for (Place place : Place.values()) {
			for (Direction face : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.UP}) {
				for (BlockPos pos : BlockPos.betweenClosed(WALL.offset(-1, -1, -1), WALL.offset(1, 1, 1))) {
					test.setBlock(pos, Blocks.AIR);
				}

				test.setBlock(WALL, oak().vertical().defaultBlockState().setValue(VerticalSlabBlock.AXIS, Axis.Z).setValue(VerticalSlabBlock.PLACE, place));
				var box = bench.state(WALL).getShape(bench.level, test.absolutePos(WALL)).bounds();
				double x = face == Direction.EAST ? 1 : 0.5;
				double y = face == Direction.UP ? 1 : 0.5;
				double z = face == Direction.NORTH ? box.minZ : face == Direction.SOUTH ? box.maxZ : (box.minZ + box.maxZ) / 2;
				boolean placed = bench.use(Blocks.TORCH, WALL, face, x, y, z, face.getAxis().isHorizontal() ? face.getOpposite() : Direction.NORTH, false);
				boolean expected = place == Place.DOUBLE || switch (face) {
					case NORTH -> place == Place.LOW;
					case SOUTH -> place == Place.HIGH;
					case UP -> place == Place.MIDDLE;
					default -> false;
				};
				bench.same(placed, expected, place + " " + face + " 횃불");
			}
		}

		test.succeed();
	}
}
