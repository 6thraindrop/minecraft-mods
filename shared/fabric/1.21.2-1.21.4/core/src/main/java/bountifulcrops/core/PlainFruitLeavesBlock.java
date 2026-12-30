package bountifulcrops.core;

import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 과일나무의 나뭇잎. 이 버전에는 잎이 떨어지는 효과가 없다. */
class PlainFruitLeavesBlock extends LeavesBlock {
	PlainFruitLeavesBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}
}
