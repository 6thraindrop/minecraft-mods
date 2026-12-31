package grindset;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 내용물이 있는 블록. 부서지면 안에 든 것이 떨어진다. 이 버전에서는 게임이 떨어뜨린다. */
public abstract class EntityHomeBlock extends BaseEntityBlock {
	protected EntityHomeBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 다른 블록으로 바뀌었다. */
	protected void onGone(final ServerLevel level, final BlockPos pos) {
	}

	/** 비교기가 읽는 신호. */
	protected abstract int signal(Level level, BlockPos pos);

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return MapCodec.unit(this);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		return this.signal(level, pos);
	}

	/** 1.21.8까지의 모양. */
	protected int method_9572(final BlockState state, final Level level, final BlockPos pos) {
		return this.signal(level, pos);
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		this.onGone(level, pos);
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}
}
