package bountifulcrops.irrigation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import org.jetbrains.annotations.Nullable;

/**
 * 급수구가 논에 채우는 레벨 4의 흐르는 물. 근원이 아니라서 양동이로 풀 수 없고, 저절로 늘거나 얼지도 않는다.
 * 바닐라의 흐르는 물과 달리 줄어들지 않고 머무르다가, 둑이나 바닥이 뚫리면 바닐라의 물로 바뀌어 흘러나간다.
 */
public class PaddyWaterBlock extends LiquidBlock {
	static final int DEPTH = 4;

	PaddyWaterBlock(final BlockBehaviour.Properties properties) {
		super(Fluids.WATER, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(LEVEL, DEPTH));
	}

	/** 바닐라의 물은 놓이거나 옆이 바뀔 때마다 흐름을 다시 셈한다. 논물은 셈하지 않는다. */
	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
	}

	@Override
	protected BlockState updateShape(
		final BlockState state,
		final LevelReader level,
		final ScheduledTickAccess ticks,
		final BlockPos pos,
		final Direction directionToNeighbour,
		final BlockPos neighbourPos,
		final BlockState neighbourState,
		final RandomSource random
	) {
		if (directionToNeighbour != Direction.UP && isGap(neighbourState)) {
			ticks.scheduleTick(pos, this, 1);
		}
		return state;
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		for (Direction side : Direction.values()) {
			if (side != Direction.UP && isGap(level.getBlockState(pos.relative(side)))) {
				level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
				return;
			}
		}
	}

	private static boolean isGap(final BlockState state) {
		return state.getFluidState().isEmpty() && Paddy.isOpen(state);
	}
}
