package bountifulfishing;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 바다 바닥에서 자라는 해초. 바닐라의 켈프처럼 물속에만 심을 수 있고, 두 번 자라면 다 자란다. */
public class SeaweedBlock extends BushBlock implements BonemealableBlock, LiquidBlockContainer {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
	public static final int GROWN = 2;
	private static final VoxelShape[] SHAPES = {Block.box(2.0, 0.0, 2.0, 14.0, 5.0, 14.0), Block.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0), Block.box(2.0, 0.0, 2.0, 14.0, 15.0, 14.0)};

	private final Habitat habitat;

	SeaweedBlock(final Habitat habitat, final BlockBehaviour.Properties properties) {
		super(properties);
		this.habitat = habitat;
		this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
	}

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<SeaweedBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES[state.getValue(AGE)];
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
		return fluid.is(FluidTags.WATER) && fluid.getAmount() == 8 ? super.getStateForPlacement(context) : null;
	}

	@Override
	public BlockState updateShape(
		final BlockState state, final Direction directionToNeighbour, final BlockState neighbourState, final LevelAccessor level, final BlockPos pos, final BlockPos neighbourPos
	) {
		BlockState result = super.updateShape(state, directionToNeighbour, neighbourState, level, pos, neighbourPos);
		if (!result.isAir()) {
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return result;
	}

	@Override
	public FluidState getFluidState(final BlockState state) {
		return Fluids.WATER.getSource(false);
	}

	@Override
	public boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < GROWN;
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextFloat() < this.habitat.growthChance(level, pos)) {
			grow(state, level, pos);
		}
	}

	private static void grow(final BlockState state, final ServerLevel level, final BlockPos pos) {
		level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final boolean onClient) {
		return this.method_9651(level, pos, state);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_9651(final LevelReader level, final BlockPos pos, final BlockState state) {
		return state.getValue(AGE) < GROWN;
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state) {
		grow(state, level, pos);
	}

	@Override
	public boolean canPlaceLiquid(final BlockGetter level, final BlockPos pos, final BlockState state, final Fluid fluid) {
		return this.method_10310(null, level, pos, state, fluid);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_10310(final @Nullable Player user, final BlockGetter level, final BlockPos pos, final BlockState state, final Fluid fluid) {
		return false;
	}

	@Override
	public boolean placeLiquid(final LevelAccessor level, final BlockPos pos, final BlockState state, final FluidState fluid) {
		return false;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}
}
