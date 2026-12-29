package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.device.GateBlockEntity;
import coppercircuits.device.GateKind;
import coppercircuits.device.GateLink;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** 구조물 블록으로 저장한 회로를 돌리거나 뒤집어 놓아도 색, 녹슨 정도, 이은 기기, 소자의 역할이 함께 따라가는지 본다. */
public class StructureTest {
	private static final BlockPos CORNER = new BlockPos(1, 1, 1);
	private static final Vec3i SIZE = new Vec3i(7, 3, 7);
	private static final BlockPos GATE = new BlockPos(4, 2, 4);
	private static final BlockPos SET = GATE.north();
	private static final BlockPos RESET = GATE.west();
	private static final BlockPos OUT = GATE.east();
	private static final BlockPos CORNER_WIRE = OUT.east();

	@GameTest(maxTicks = 60)
	public void unturned(final GameTestHelper test) {
		check(test, Mirror.NONE, Rotation.NONE);
	}

	@GameTest(maxTicks = 60)
	public void clockwise(final GameTestHelper test) {
		check(test, Mirror.NONE, Rotation.CLOCKWISE_90);
	}

	@GameTest(maxTicks = 60)
	public void halfTurn(final GameTestHelper test) {
		check(test, Mirror.NONE, Rotation.CLOCKWISE_180);
	}

	@GameTest(maxTicks = 60)
	public void mirrored(final GameTestHelper test) {
		check(test, Mirror.LEFT_RIGHT, Rotation.NONE);
	}

	@GameTest(maxTicks = 60)
	public void mirroredAndTurned(final GameTestHelper test) {
		check(test, Mirror.FRONT_BACK, Rotation.COUNTERCLOCKWISE_90);
	}

	/** 켜진 래치와 벽을 타고 오르는 산화된 빨간 전선을 저장한 뒤, 지우고 돌려서 놓는다. */
	private static void check(final GameTestHelper test, final Mirror mirror, final Rotation rotation) {
		Bench bench = new Bench(test);
		bench.device(Content.GATE_PLATES.get(GateKind.LATCH), GATE, Direction.EAST);
		bench.wire(OUT);
		bench.put(Bench.wire(DyeColor.RED, WeatherState.OXIDIZED), CORNER_WIRE, Direction.DOWN);
		bench.put(Bench.wire(DyeColor.RED, WeatherState.OXIDIZED), CORNER_WIRE, Direction.EAST);
		for (BlockPos wire : List.of(OUT, SET, RESET)) {
			bench.wire(wire);
			bench.link(wire, GATE);
		}

		test.setBlock(SET.north(), Blocks.REDSTONE_BLOCK);
		Turned turned = new Turned(mirror, rotation);
		AtomicReference<StructureTemplate> saved = new AtomicReference<>();
		test.runAfterDelay(8, () -> {
			bench.same(bench.strength(CORNER_WIRE, Direction.EAST), 14, "저장하기 전 벽의 세기");
			saved.set(StructureTemplate.createFromWorld(test.getLevel(), test.absolutePos(CORNER), SIZE, "test", false, List.of(Blocks.AIR)));
			for (BlockPos pos : BlockPos.betweenClosed(CORNER, CORNER.offset(SIZE).offset(-1, -1, -1))) {
				test.getLevel().setBlock(test.absolutePos(pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
			}
		});
		test.runAfterDelay(12, () -> {
			StructurePlaceSettings settings = new StructurePlaceSettings().setMirror(mirror).setRotation(rotation);
			BlockPos start = test.absolutePos(turned.start());
			saved.get().placeInWorld(test.getLevel(), start, start, settings, test.getLevel().getRandom(), Block.UPDATE_CLIENTS);
		});
		test.runAfterDelay(20, () -> {
			Direction wall = turned.of(Direction.EAST);
			BlockPos corner = turned.of(CORNER_WIRE);
			for (Direction face : List.of(Direction.DOWN, wall)) {
				bench.same(bench.strand(corner, face).coat(), DyeColor.RED, face + " 전선의 색");
				bench.same(bench.strand(corner, face).age(), WeatherState.OXIDIZED, face + " 전선의 녹슨 정도");
			}

			bench.same(bench.strength(corner, wall), 14, "벽의 세기");
			for (Direction side : List.of(Direction.EAST, Direction.NORTH, Direction.WEST)) {
				BlockPos wire = turned.of(GATE.relative(side));
				bench.same(bench.strand(wire, Direction.DOWN).isLinked(turned.of(side.getOpposite())), true, "처음에 " + side + "에 있던 전선이 소자에 이어진 것");
			}

			GateBlockEntity gate = test.getBlockEntity(turned.of(GATE), GateBlockEntity.class);
			bench.same(gate.isSecond(new GateLink(turned.of(Direction.WEST), Direction.DOWN)), true, "끄기 역할");
			bench.same(gate.isSecond(new GateLink(turned.of(Direction.NORTH), Direction.DOWN)), false, "켜기 역할");
			test.setBlock(turned.of(SET.north()), Blocks.AIR);
		});
		test.runAfterDelay(26, () -> {
			bench.same(bench.strength(turned.of(OUT)), 15, "켜기를 끊은 뒤에도 기억한 세기");
			test.setBlock(turned.of(RESET.west()), Blocks.REDSTONE_BLOCK);
		});
		test.runAfterDelay(32, () -> {
			bench.same(bench.strength(turned.of(OUT)), 0, "끄기를 켠 뒤");
			test.succeed();
		});
	}

	private record Turned(Mirror mirror, Rotation rotation) {
		Direction of(final Direction direction) {
			return this.rotation.rotate(this.mirror.mirror(direction));
		}

		BlockPos of(final BlockPos pos) {
			return StructureTemplate.transform(pos.subtract(CORNER), this.mirror, this.rotation, BlockPos.ZERO).offset(this.start());
		}

		/** 돌리거나 뒤집어도 저장한 자리를 벗어나지 않게 놓기 시작하는 곳. 벗어나면 옆 시험과 섞인다. */
		BlockPos start() {
			return StructureTemplate.getZeroPositionWithTransform(CORNER, this.mirror, this.rotation, SIZE.getX(), SIZE.getZ());
		}
	}
}
