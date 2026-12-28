package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** 얕은 물에서 저절로 자라는 야생 작물. */
public class WildWaterCropBlock extends WildCropBlock implements LiquidBlockContainer {
	public WildWaterCropBlock(final BlockBehaviour.Properties properties) {
		super(Climate.WET, properties);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(ShallowWater.SOIL);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return ShallowWater.isAt(level, pos) && super.canSurvive(state, level, pos);
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return Fluids.WATER.defaultFluidState();
	}

	@Override
	public boolean canPlaceLiquid(
		final @Nullable LivingEntity user, final BlockGetter level, final BlockPos pos, final BlockState state, final FluidState fluidState
	) {
		return false;
	}

	/** 26.3까지는 게임이 이쪽을 부른다. */
	public boolean canPlaceLiquid(
		final @Nullable LivingEntity user, final BlockGetter level, final BlockPos pos, final BlockState state, final Fluid fluid
	) {
		return false;
	}

	@Override
	public boolean placeLiquid(final LevelAccessor level, final BlockPos pos, final BlockState state, final FluidState fluidState) {
		return false;
	}
}
