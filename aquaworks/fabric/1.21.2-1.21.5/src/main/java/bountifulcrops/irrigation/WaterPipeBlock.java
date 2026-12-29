package bountifulcrops.irrigation;

import com.mojang.serialization.MapCodec;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;

/** 닿아 있는 급수 부품과 저절로 이어지는 파이프. */
public class WaterPipeBlock extends PipeBlock implements SimpleWaterloggedBlock, WaterPart {
	private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** 1.21.5부터는 굵기를 픽셀로, 그 전에는 가운데에서 잰 칸으로 적는다. */
	private static final float PIPE_SIZE = SharedConstants.getCurrentVersion().getDataVersion().getVersion() >= 4325 ? 6.0F : 3.0F / 16.0F;

	WaterPipeBlock(final BlockBehaviour.Properties properties) {
		super(PIPE_SIZE, properties);
		BlockState state = this.stateDefinition.any().setValue(WATERLOGGED, false);
		for (BooleanProperty side : PROPERTY_BY_DIRECTION.values()) {
			state = state.setValue(side, false);
		}
		this.registerDefaultState(state);
	}

	@Override
	protected MapCodec<WaterPipeBlock> codec() {
		return simpleCodec(WaterPipeBlock::new);
	}

	@Override
	public boolean joins(final BlockState state, final Direction side) {
		return true;
	}

	@Override
	public boolean passesWater(final BlockState state) {
		return true;
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		BlockState state = this.defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
		for (Direction side : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(side), WaterPart.joined(context.getLevel().getBlockState(pos.relative(side)), side));
		}
		return state;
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
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), WaterPart.joined(neighbourState, directionToNeighbour));
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.defaultFluidState() : super.getFluidState(state);
	}

	/** 밭 위로 지나가도 작물에 그늘을 만들지 않는다. */
	@Override
	protected boolean propagatesSkylightDown(final BlockState state) {
		return !state.getValue(WATERLOGGED);
	}

	@Override
	protected boolean isPathfindable(final BlockState state, final PathComputationType type) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, WATERLOGGED);
	}
}
