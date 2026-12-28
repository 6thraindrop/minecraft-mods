package coppercircuits.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 바닥, 벽, 천장에 붙는 판 모양 소자. */
public class GatePlateBlock extends PlateBlock implements Gate {
	private final GateKind kind;

	public GatePlateBlock(final GateKind kind, final BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
		this.registerDefaultState(this.stateDefinition.any().setValue(SUPPORT, Direction.DOWN).setValue(FRONT, Direction.NORTH).setValue(POWERED, false));
	}

	@Override
	public GateKind kind() {
		return this.kind;
	}

	@Override
	public Direction front(final BlockState state) {
		return state.getValue(FRONT);
	}

	@Override
	public Direction top(final BlockState state) {
		return state.getValue(SUPPORT).getOpposite();
	}

	@Override
	public boolean acceptsWire(final BlockState state, final Direction side, final Direction face) {
		return face == state.getValue(SUPPORT) && side.getAxis() != face.getAxis();
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (!oldState.is(this) && level instanceof ServerLevel server) {
			this.wireChanged(server, pos, state);
		}
	}

	@Override
	void configure(final ServerLevel level, final BlockPos pos, final BlockState state, final Player player) {
		this.openSettings(level, pos, player);
	}
}
