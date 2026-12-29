package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** 얕은 물에 심는 작물. 수확하거나 부숴도 물은 그대로 남는다. 논의 물을 빼면 다 자란 것은 수확할 때까지 남고, 덜 자란 것은 시든다. */
public class WaterCropBlock extends FieldCropBlock implements LiquidBlockContainer {
	/** 논에는 젖은 밭 보너스가 없으므로, 젖은 밭에 빽빽하게 심은 밀과 같은 속도로 고정한다. */
	private static final float GROWTH_SPEED = 5.0F;
	/** 논에 물이 있는지. */
	private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	/** 그 물이 근원이 아니라 급수구가 채운 얕은 논물인지. */
	private static final BooleanProperty SHALLOW = BooleanProperty.create("shallow");

	public WaterCropBlock(final GrowingNeeds needs, final boolean regrows, final float slowness, final BlockBehaviour.Properties properties) {
		super(needs, regrows, slowness, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, true).setValue(SHALLOW, false));
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(SHALLOW, isPaddyWater(context.getLevel(), context.getClickedPos()));
	}

	/** 논물이거나, 방금 작물을 뽑아 아직 논물로 돌아오지 않은 자리. */
	private static boolean isPaddyWater(final LevelReader level, final BlockPos pos) {
		if (level.getBlockState(pos).is(ShallowWater.PADDY_WATER)) {
			return true;
		}
		return level.getBlockState(pos).is(Blocks.WATER) && !level.getFluidState(pos).isSource() && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> {
			BlockState beside = level.getBlockState(pos.relative(side));
			return beside.is(ShallowWater.PADDY_WATER) || beside.getBlock() instanceof WaterCropBlock && beside.getValue(WATERLOGGED) && beside.getValue(SHALLOW);
		});
	}

	@Override
	protected void wither(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getValue(WATERLOGGED)) {
			level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
		} else {
			super.wither(level, pos);
		}
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (!state.getValue(WATERLOGGED)) {
			if (!this.isMaxAge(state)) {
				this.wither(serverLevel, pos);
			}
		} else if (state.getValue(SHALLOW)) {
			// 그 자리에 있던 흐르는 물의 예약이 남아 있으면 심은 작물까지 쓸려 없어진다
			serverLevel.getFluidTicks().clearArea(new BoundingBox(pos));
		}
	}

	/** 농부는 물속에 다시 심지 못하므로 맡기지 않는다. */
	@Override
	public boolean harvestByFarmer(final ServerLevel level, final BlockPos pos, final BlockState state, final Entity farmer) {
		return false;
	}

	@Override
	protected float growthSpeed(final Level level, final BlockPos pos) {
		return GROWTH_SPEED;
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(ShallowWater.SOIL);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		boolean watered = !state.getValue(WATERLOGGED)
			|| (state.getValue(SHALLOW) ? level.getFluidState(pos.above()).isEmpty() : ShallowWater.isAt(level, pos));
		return watered && super.canSurvive(state, level, pos);
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		if (!state.getValue(WATERLOGGED)) {
			return Fluids.EMPTY.defaultFluidState();
		}
		return state.getValue(SHALLOW)
			? Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, FluidState.AMOUNT_FULL - ShallowWater.PADDY_DEPTH).getFluidState()
			: Fluids.WATER.defaultFluidState();
	}

	@Override
	public boolean canPlaceLiquid(
		final @Nullable LivingEntity user, final BlockGetter level, final BlockPos pos, final BlockState state, final FluidState fluidState
	) {
		return !state.getValue(WATERLOGGED) && fluidState.isSourceOfType(Fluids.WATER);
	}

	/** 26.3까지는 게임이 이쪽을 부른다. */
	public boolean canPlaceLiquid(
		final @Nullable LivingEntity user, final BlockGetter level, final BlockPos pos, final BlockState state, final Fluid fluid
	) {
		return !state.getValue(WATERLOGGED) && fluid == Fluids.WATER;
	}

	/** 급수구는 논물을 바로 넣는다. 저절로 흘러온 물은 {@link #canPlaceLiquid}에서 막혀 여기까지 오지 않는다. */
	@Override
	public boolean placeLiquid(final LevelAccessor level, final BlockPos pos, final BlockState state, final FluidState fluidState) {
		if (!state.getValue(WATERLOGGED) && fluidState.is(FluidTags.WATER) && !fluidState.isSource() && fluidState.getAmount() == ShallowWater.PADDY_DEPTH) {
			level.setBlock(pos, state.setValue(WATERLOGGED, true).setValue(SHALLOW, true), 3);
			return true;
		}
		if (!this.canPlaceLiquid(null, level, pos, state, fluidState)) {
			return false;
		}
		level.setBlock(pos, state.setValue(WATERLOGGED, true).setValue(SHALLOW, false), 3);
		level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		return true;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WATERLOGGED, SHALLOW);
	}
}
