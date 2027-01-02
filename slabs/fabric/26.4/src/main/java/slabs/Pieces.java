package slabs;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 한 칸에 놓인 미니 조각들. 축마다 세 자리씩 스물일곱 자리를 비트 하나씩으로 나타낸다. */
public final class Pieces {
	public static final int SPOTS = 27;
	private static final Map<Integer, VoxelShape> SHAPES = new ConcurrentHashMap<>();

	private Pieces() {
	}

	public static int index(final int x, final int y, final int z) {
		return x + 3 * y + 9 * z;
	}

	/** 그 자리가 축의 앞쪽 끝(0), 중앙(1), 뒤쪽 끝(2) 가운데 어디인지. 조각은 여기에 4를 곱한 픽셀에서 시작한다. */
	public static int along(final int spot, final Axis axis) {
		return switch (axis) {
			case X -> spot % 3;
			case Y -> spot / 3 % 3;
			case Z -> spot / 9;
		};
	}

	public static boolean has(final int pieces, final int spot) {
		return (pieces & 1 << spot) != 0;
	}

	/** 그 자리에 놓을 조각이 다른 조각과 조금이라도 겹치지 않는지. */
	public static boolean fits(final int pieces, final int spot) {
		for (int other = 0; other < SPOTS; other++) {
			if (has(pieces, other) && overlaps(other, spot)) {
				return false;
			}
		}

		return true;
	}

	private static boolean overlaps(final int a, final int b) {
		for (Axis axis : Axis.VALUES) {
			if (Math.abs(along(a, axis) - along(b, axis)) >= 2) {
				return false;
			}
		}

		return true;
	}

	/** 그 방향에 꼭 맞게 붙은 조각이 있는지. */
	public static boolean covered(final int pieces, final int spot, final Direction side) {
		int next = along(spot, side.getAxis()) + 2 * side.getAxisDirection().getStep();
		if (next < 0 || next > 2) {
			return false;
		}

		return has(pieces, index(
			side.getAxis() == Axis.X ? next : along(spot, Axis.X), side.getAxis() == Axis.Y ? next : along(spot, Axis.Y), side.getAxis() == Axis.Z ? next : along(spot, Axis.Z)
		));
	}

	/** 명령어로 놓아 자리를 모를 때, 아래쪽 구석부터 채운 모습. */
	public static int standard(final int count) {
		int pieces = 0;
		for (int i = 0; i < count; i++) {
			pieces |= 1 << index(2 * (i & 1), 2 * (i >> 2), 2 * (i >> 1 & 1));
		}

		return pieces;
	}

	static VoxelShape shape(final int pieces) {
		return SHAPES.computeIfAbsent(pieces, key -> {
			VoxelShape all = Shapes.empty();
			for (int spot = 0; spot < SPOTS; spot++) {
				if (has(key, spot)) {
					all = Shapes.or(all, piece(spot));
				}
			}

			return all;
		});
	}

	static VoxelShape piece(final int spot) {
		double x = along(spot, Axis.X) * 4;
		double y = along(spot, Axis.Y) * 4;
		double z = along(spot, Axis.Z) * 4;
		return Block.box(x, y, z, x + 8, y + 8, z + 8);
	}

	static int turn(final int pieces, final UnaryOperator<Direction> turn) {
		int turned = 0;
		for (int spot = 0; spot < SPOTS; spot++) {
			if (has(pieces, spot)) {
				int[] to = {1, 1, 1};
				for (Axis axis : Axis.VALUES) {
					Direction direction = turn.apply(Direction.fromAxisAndDirection(axis, AxisDirection.POSITIVE));
					to[direction.getAxis().ordinal()] = 1 + (along(spot, axis) - 1) * direction.getAxisDirection().getStep();
				}

				turned |= 1 << index(to[0], to[1], to[2]);
			}
		}

		return turned;
	}
}
