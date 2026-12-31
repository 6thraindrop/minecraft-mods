package grindset;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 내용물이 있는 블록. 부서지면 안에 든 것이 떨어진다. 1.21.5부터는 게임이 스스로 떨어뜨린다. */
public abstract class EntityHomeBlock extends BaseEntityBlock {
	protected EntityHomeBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 다른 블록으로 바뀌었다. */
	protected void onGone(final ServerLevel level, final BlockPos pos) {
	}

	/** 비교기가 읽는 신호. */
	protected abstract int signal(Level level, BlockPos pos);

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<? extends BaseEntityBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	public RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos) {
		return this.signal(level, pos);
	}

	@Override
	public void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState newState, final boolean movedByPiston) {
		if (!state.is(newState.getBlock())) {
			if (level instanceof ServerLevel server) {
				if (level.getBlockEntity(pos) instanceof StoredContainer container) {
					Containers.dropContents(level, pos, container);
					container.spillMore(server, pos);
				}

				this.onGone(server, pos);
			}

			level.updateNeighbourForOutputSignal(pos, this);
		}

		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
