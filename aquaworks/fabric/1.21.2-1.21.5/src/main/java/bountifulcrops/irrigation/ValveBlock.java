package bountifulcrops.irrigation;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** 손이나 레드스톤 신호로 물을 막고 여는 밸브. 신호는 바닐라 다락문처럼 바뀔 때만 따른다. */
public class ValveBlock extends RotatedPillarBlock implements SimpleWaterloggedBlock, WaterPart {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	private static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(
		Direction.Axis.X, Block.box(0.0, 3.0, 3.0, 16.0, 13.0, 13.0), Direction.Axis.Y, Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0),
		Direction.Axis.Z, Block.box(3.0, 3.0, 0.0, 13.0, 13.0, 16.0)
	);

	ValveBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(OPEN, true).setValue(POWERED, false).setValue(WATERLOGGED, false));
	}

	@Override
	public boolean joins(final BlockState state, final Direction side) {
		return side.getAxis() == state.getValue(AXIS);
	}

	@Override
	public boolean passesWater(final BlockState state) {
		return state.getValue(OPEN);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		// 처음에는 신호가 없어도 열려 있다
		return super.getStateForPlacement(context)
			.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()))
			.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (WaterPart.isPlacing(player)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			this.turn(state.cycle(OPEN), level, pos, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
		boolean signal = level.hasNeighborSignal(pos);
		if (level.isClientSide() || signal == state.getValue(POWERED)) {
			return;
		}
		BlockState changed = state.setValue(POWERED, signal);
		if (state.getValue(OPEN) == signal) {
			level.setBlock(pos, changed, 2);
		} else {
			this.turn(changed.setValue(OPEN, signal), level, pos, null);
		}
	}

	private void turn(final BlockState turned, final Level level, final BlockPos pos, final @Nullable Player player) {
		boolean open = turned.getValue(OPEN);
		level.setBlock(pos, turned, 2);
		BountifulIrrigation.playSound(level, pos, SoundEvents.LEVER_CLICK, 0.4F, open ? 0.6F : 0.5F);
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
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
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.defaultFluidState() : super.getFluidState(state);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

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
		super.createBlockStateDefinition(builder);
		builder.add(OPEN, POWERED, WATERLOGGED);
	}
}
