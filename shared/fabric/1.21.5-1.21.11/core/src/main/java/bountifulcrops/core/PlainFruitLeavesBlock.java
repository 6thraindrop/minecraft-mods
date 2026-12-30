package bountifulcrops.core;

import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 과일나무의 나뭇잎. 참나무처럼 잎이 떨어지는 효과가 있다. */
class PlainFruitLeavesBlock extends TintedParticleLeavesBlock {
	private static final float FALLING_LEAVES = 0.01F;

	PlainFruitLeavesBlock(final BlockBehaviour.Properties properties) {
		super(FALLING_LEAVES, properties);
	}
}
