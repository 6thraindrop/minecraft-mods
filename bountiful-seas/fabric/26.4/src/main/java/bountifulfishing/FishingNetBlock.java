package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 물속에 담처럼 쳐 두는 그물. 미끼 없이 떼로 다니는 것이 걸린다. 옆과 아래로 이어 칠 수 있고 맨 윗줄에만 부표가 있다. */
class FishingNetBlock extends GatheringBlock {
	static final BooleanProperty TOP = BooleanProperty.create("top");
	private static final float CHANCE = 1 / 3.0F;
	private static final int LEAST = 2;
	private static final int MOST = 4;
	private static final VoxelShape ACROSS_X = Block.box(0, 0, 6.5, 16, 16, 9.5);
	private static final VoxelShape ACROSS_Z = Block.box(6.5, 0, 0, 9.5, 16, 16);

	FishingNetBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(TOP, true));
	}

	@Override
	protected boolean canFloat(final LevelReader level, final BlockPos pos) {
		return true;
	}

	@Override
	protected VoxelShape shape(final BlockState state) {
		return state.getValue(AXIS) == Direction.Axis.X ? ACROSS_X : ACROSS_Z;
	}

	@Override
	protected float chance(final ServerLevel level, final BlockPos pos) {
		return Shoal.livesAt(level, pos) ? CHANCE : 0;
	}

	@Override
	protected ItemStack gather(final ServerLevel level, final BlockPos pos, final RandomSource random) {
		return Shoal.haul(level, pos, LEAST, MOST);
	}

	/** 이미 친 그물을 눌러 이으면 바라보는 쪽과 상관없이 같은 방향으로 친다. */
	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		if (state == null) {
			return null;
		}
		BlockPos pos = context.getClickedPos();
		BlockState clicked = context.getLevel().getBlockState(pos.relative(context.getClickedFace().getOpposite()));
		return (clicked.is(this) ? state.setValue(AXIS, clicked.getValue(AXIS)) : state).setValue(TOP, !context.getLevel().getBlockState(pos.above()).is(this));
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
		BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
		return directionToNeighbour == Direction.UP ? updated.setValue(TOP, !neighbourState.is(this)) : updated;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TOP);
	}
}
