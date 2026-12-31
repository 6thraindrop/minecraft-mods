package grindset;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 없어질 때 할 일이 있는 블록. */
public abstract class HomeBlock extends Block {
	protected HomeBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 다른 블록으로 바뀌었다. */
	protected abstract void onGone(ServerLevel level, BlockPos pos);

	@Override
	protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState newState, final boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
			this.onGone(server, pos);
		}

		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
