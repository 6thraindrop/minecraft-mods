package coppercircuits.wire;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 전선을 조준하는 범위. 눈에 보이는 전선보다 조금 넓어 겨누기 쉽다. */
final class WireShapes {
	private static final double LOW = 5;
	private static final double HIGH = 11;
	private static final double HEIGHT = 2;
	private static final @Nullable VoxelShape[][] CACHE = new VoxelShape[6][64];

	private WireShapes() {
	}

	static VoxelShape of(final Direction face, final int arms) {
		VoxelShape cached = CACHE[face.get3DDataValue()][arms];
		if (cached == null) {
			cached = piece(face, null);
			for (Direction direction : Direction.values()) {
				if (Strand.has(arms, direction)) {
					cached = Shapes.or(cached, piece(face, direction));
				}
			}

			CACHE[face.get3DDataValue()][arms] = cached;
		}

		return cached;
	}

	private static VoxelShape piece(final Direction face, final @Nullable Direction arm) {
		double[] min = new double[3];
		double[] max = new double[3];
		for (Axis axis : Axis.values()) {
			int i = axis.ordinal();
			if (axis == face.getAxis()) {
				boolean far = face.getAxisDirection() == AxisDirection.POSITIVE;
				min[i] = far ? 16 - HEIGHT : 0;
				max[i] = far ? 16 : HEIGHT;
			} else {
				min[i] = arm != null && axis == arm.getAxis() && arm.getAxisDirection() == AxisDirection.NEGATIVE ? 0 : LOW;
				max[i] = arm != null && axis == arm.getAxis() && arm.getAxisDirection() == AxisDirection.POSITIVE ? 16 : HIGH;
			}
		}

		return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
	}

	/** 칸 안의 한 점이 그 면의 전선 위인지. */
	static boolean touches(final Direction face, final int arms, final Vec3 local) {
		return of(face, arms).toAabbs().stream().anyMatch(box -> box.inflate(0.01).contains(local));
	}

	/** 그 면의 벽에서 떨어진 거리. */
	static double depth(final Direction face, final Vec3 local) {
		double along = local.get(face.getAxis());
		return face.getAxisDirection() == AxisDirection.POSITIVE ? 1 - along : along;
	}
}
