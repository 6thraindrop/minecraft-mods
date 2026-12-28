package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 바이옴에서 저절로 자라는 야생 작물. 캐면 씨앗이 나온다. */
public class WildCropBlock extends VegetationBlock {
	private final Climate climate;

	public WildCropBlock(final Climate climate, final BlockBehaviour.Properties properties) {
		super(properties);
		this.climate = climate;
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return super.mayPlaceOn(state, level, pos) || this.climate.growsOnSand(state);
	}
}
