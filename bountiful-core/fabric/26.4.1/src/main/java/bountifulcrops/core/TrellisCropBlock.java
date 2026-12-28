package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 지지대에 심는 덩굴 작물. 위에 지지대가 하나 더 있어야 {@link #MAX_AGE_ALONE}을 넘어 2칸으로 자란다. */
public class TrellisCropBlock extends FieldCropBlock {
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final int MAX_AGE_ALONE = 3;
	private static final VoxelShape SHAPE = Block.column(14.0, 0.0, 16.0);

	public TrellisCropBlock(final GrowingNeeds needs, final float slowness, final BlockBehaviour.Properties properties) {
		super(needs, true, slowness, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
	}

	/** 지지대가 있는 자리에만 심을 수 있다. */
	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		return context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof TrellisBlock ? this.defaultBlockState() : null;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return isUpper(state) ? isHalf(level.getBlockState(pos.below()), DoubleBlockHalf.LOWER) : super.canSurvive(state, level, pos);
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
		if (!state.canSurvive(level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		boolean lostUpperHalf = !isUpper(state) && directionToNeighbour == Direction.UP && !isHalf(neighbourState, DoubleBlockHalf.UPPER);
		return lostUpperHalf && this.getAge(state) > MAX_AGE_ALONE ? state.setValue(AGE, MAX_AGE_ALONE) : state;
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return !isUpper(state) && super.isRandomlyTicking(state);
	}

	/** 덩굴만 시들고 지지대는 남는다. */
	@Override
	protected void wither(final ServerLevel level, final BlockPos pos) {
		BlockState trellis = BountifulCore.TRELLIS.defaultBlockState();
		if (isHalf(level.getBlockState(pos.above()), DoubleBlockHalf.UPPER)) {
			level.setBlock(pos.above(), trellis, 2 | 16);
		}
		level.setBlock(pos, trellis, 2 | 16);
	}

	@Override
	protected void growTo(final Level level, final BlockPos pos, final BlockState state, final int age) {
		BlockPos lower = isUpper(state) ? pos.below() : pos;
		BlockState above = level.getBlockState(lower.above());
		boolean canClimb = above.getBlock() instanceof TrellisBlock || isHalf(above, DoubleBlockHalf.UPPER);
		this.setBothHalves(level, lower, canClimb ? age : Math.min(age, MAX_AGE_ALONE));
	}

	private void setBothHalves(final Level level, final BlockPos lower, final int age) {
		BlockState state = this.getStateForAge(age);
		if (age > MAX_AGE_ALONE) {
			// 아래 칸이 위 칸을 잃었다고 보지 않도록 위 칸을 먼저 놓는다
			level.setBlock(lower.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 2 | 16);
		}
		level.setBlock(lower, state, 2 | 16);
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
		boolean needsTrellis = this.getAge(state) == MAX_AGE_ALONE && !(level.getBlockState(pos.above()).getBlock() instanceof TrellisBlock);
		return !needsTrellis && super.isValidBonemealTarget(level, pos, state, source);
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult
	) {
		InteractionResult result = super.useWithoutItem(state, level, pos, player, hitResult);
		if (this.isMaxAge(state) && !level.isClientSide()) {
			this.setBothHalves(level, isUpper(state) ? pos.below() : pos, AGE_AFTER_HARVEST);
		}
		return result;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HALF);
	}

	private boolean isHalf(final BlockState state, final DoubleBlockHalf half) {
		return state.is(this) && state.getValue(HALF) == half;
	}

	private static boolean isUpper(final BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.UPPER;
	}
}
