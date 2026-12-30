package bountifulcrops.cooking;

import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 부서지면 안에 든 것이 떨어지는 블록. 이 버전에서는 게임이 떨어뜨린다. */
abstract class SpillingBlock extends BaseEntityBlock {
	SpillingBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}
}
