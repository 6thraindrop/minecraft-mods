package bountifulcrops.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 부서지면 안에 든 것이 떨어지는 블록. 1.21.5부터는 게임이 스스로 떨어뜨리고 이 함수를 부르지 않는다. */
abstract class SpillingBlock extends BaseEntityBlock {
	SpillingBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState newState, final boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof Container container) {
			Containers.dropContents(level, pos, container);
			level.updateNeighbourForOutputSignal(pos, this);
		}
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HandToolBlockEntity tool) {
			tool.dropAll(pos);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
