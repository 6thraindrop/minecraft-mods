package bountifulcrops.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 겨울이나 맞지 않는 기후를 견디지 못했거나, 덜 자랐을 때 논의 물이 빠져 시든 작물. 아무것도 나오지 않고, 그 위에 바로 새 씨앗을 심을 수 있다. */
public class WitheredCropBlock extends VegetationBlock {
	public WitheredCropBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends VegetationBlock> codec() {
		return MapCodec.unit(this);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(BlockTags.SUPPORTS_CROPS) || state.is(ShallowWater.SOIL);
	}
}
