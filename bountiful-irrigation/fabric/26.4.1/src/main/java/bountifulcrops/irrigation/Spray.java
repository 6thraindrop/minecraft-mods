package bountifulcrops.irrigation;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** 스프링클러 한 대의 물이 떨어지는 곳. 칸마다 위에서 아래로 떨어지고, 밭이나 꽉 찬 블록에서 멈춘다. */
record Spray(BlockPos sprinkler, Direction facing, int radius) {
	/** 가장 먼 물이 닿는 칸 수. 벽형은 지름만큼 앞으로 나간다. */
	static final int FARTHEST = 15;

	/** 물이 떨어지기 시작하는 높이. 천장형은 옆의 들보에 막히지 않도록 한 칸 아래에서 시작한다. */
	private int top() {
		return this.sprinkler.getY() - (this.facing == Direction.DOWN ? 1 : 0);
	}

	private int bottom() {
		return this.sprinkler.getY() - switch (this.facing) {
			case UP -> 2;
			case DOWN -> 8;
			default -> 4;
		};
	}

	int width() {
		return 2 * this.radius + 1;
	}

	/** 물이 떨어지는 칸 가운데 하나의 맨 위. across와 along은 0부터 {@link #width}보다 작은 수. */
	BlockPos column(final int across, final int along) {
		if (this.facing.getAxis().isVertical()) {
			return this.sprinkler.offset(across - this.radius, this.top() - this.sprinkler.getY(), along - this.radius);
		}
		return this.sprinkler.relative(this.facing, along + 1).relative(this.facing.getClockWise(), across - this.radius);
	}

	private boolean isOver(final BlockPos pos) {
		int x = pos.getX() - this.sprinkler.getX();
		int z = pos.getZ() - this.sprinkler.getZ();
		if (this.facing.getAxis().isVertical()) {
			return Math.abs(x) <= this.radius && Math.abs(z) <= this.radius;
		}
		int forward = x * this.facing.getStepX() + z * this.facing.getStepZ();
		int sideways = x * this.facing.getStepZ() - z * this.facing.getStepX();
		return forward >= 1 && forward <= this.width() && Math.abs(sideways) <= this.radius;
	}

	private static boolean stopsWater(final BlockGetter level, final BlockPos pos, final BlockState state) {
		return state.getBlock() instanceof FarmlandBlock || state.isCollisionShapeFullBlock(level, pos);
	}

	/** 이 칸까지 물이 떨어지는지. */
	boolean reaches(final BlockGetter level, final BlockPos target) {
		if (target.getY() > this.top() || target.getY() < this.bottom() || !this.isOver(target)) {
			return false;
		}
		BlockPos.MutableBlockPos pos = target.mutable().setY(this.top());
		for (; pos.getY() > target.getY(); pos.move(Direction.DOWN)) {
			if (stopsWater(level, pos, level.getBlockState(pos))) {
				return false;
			}
		}
		return true;
	}

	/** 한 칸을 따라 내려가며 물이 닿는 자리를 차례로 알려 준다. 막는 블록도 마지막으로 젖는다. */
	void fall(final BlockGetter level, final BlockPos column, final Consumer<BlockPos.MutableBlockPos> wet) {
		BlockPos.MutableBlockPos pos = column.mutable();
		for (; pos.getY() >= this.bottom(); pos.move(Direction.DOWN)) {
			boolean last = stopsWater(level, pos, level.getBlockState(pos));
			wet.accept(pos);
			if (last) {
				return;
			}
		}
	}
}
