package bountifulcrops.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 겨울이나 맞지 않는 기후를 견디지 못했거나, 덜 자랐을 때 논의 물이 빠져 시든 작물. 아무것도 나오지 않고, 그 위에 바로 새 씨앗을 심을 수 있다. */
public class WitheredCropBlock extends BushBlock {
	public WitheredCropBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<? extends BushBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(Blocks.FARMLAND) || state.is(ShallowWater.SOIL);
	}
}
