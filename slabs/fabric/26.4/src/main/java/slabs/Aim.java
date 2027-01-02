package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/** 조준한 곳을 한 칸 안의 세 자리(0 앞쪽 끝, 1 중앙, 2 뒤쪽 끝)로 바꾼다. */
public final class Aim {
	public static final int LOW = 0;
	public static final int MIDDLE = 1;
	public static final int HIGH = 2;

	private Aim() {
	}

	/** 놓을 칸 안에서 조준한 곳. 0부터 1까지다. */
	public static double within(final BlockPlaceContext context, final Axis axis) {
		BlockPos pos = context.getClickedPos();
		return context.getClickLocation().get(axis) - pos.get(axis);
	}

	public static int third(final BlockPlaceContext context, final Axis axis) {
		return Math.clamp((int) Math.floor(within(context, axis) * 3), LOW, HIGH);
	}

	/** 누른 면에 바로 붙는 자리. */
	public static int against(final Direction face) {
		return face.getAxisDirection() == AxisDirection.POSITIVE ? LOW : HIGH;
	}

	/** 새 블록이 맞닿을, 플레이어가 누른 블록. */
	public static BlockState clicked(final BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		return context.getLevel().getBlockState(context.replacingClickedOnBlock() ? pos : pos.relative(context.getClickedFace().getOpposite()));
	}
}
