package coppercircuits.device;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 뒤에 이은 전선이 켜지면 0.1초 뒤 앞의 전선으로 세기 15를 내보낸다. */
public class RepeaterBlock extends PlateBlock {
	private static final int DELAY = 2;

	public RepeaterBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(SUPPORT, Direction.DOWN).setValue(FRONT, Direction.NORTH).setValue(POWERED, false));
	}

	@Override
	public boolean acceptsWire(final BlockState state, final Direction side, final Direction face) {
		return face == state.getValue(SUPPORT) && side.getAxis() == state.getValue(FRONT).getAxis();
	}

	@Override
	public int signalToWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		return state.getValue(POWERED) && side == state.getValue(FRONT) ? 15 : 0;
	}

	@Override
	public List<Component> describe(final ServerLevel level, final BlockPos pos, final BlockState state) {
		Direction front = state.getValue(FRONT);
		return List.of(
			hasWire(level, pos, front.getOpposite())
				? WireDevice.meterText("input_wire", wireStrength(level, pos, state, front.getOpposite()))
				: WireDevice.meterText("no_input"),
			WireDevice.outputText(this.signalToWire(level, pos, state, front), hasWire(level, pos, front))
		);
	}

	private static boolean shouldTurnOn(final ServerLevel level, final BlockPos pos, final BlockState state) {
		return wireStrength(level, pos, state, state.getValue(FRONT).getOpposite()) > 0;
	}

	@Override
	public void wireChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (state.getValue(POWERED) != shouldTurnOn(level, pos, state) && !level.getBlockTicks().willTickThisTick(pos, this)) {
			level.scheduleTick(pos, this, DELAY);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		boolean on = state.getValue(POWERED);
		boolean shouldTurnOn = shouldTurnOn(level, pos, state);
		if (on && shouldTurnOn) {
			return;
		}

		// 짧은 신호도 놓치지 않도록, 이미 꺼졌어도 한 번은 켰다가 끈다
		BlockState next = state.setValue(POWERED, !on);
		level.setBlock(pos, next, Block.UPDATE_CLIENTS);
		updateWire(level, pos, next, state.getValue(FRONT));
		if (!on && !shouldTurnOn) {
			level.scheduleTick(pos, this, DELAY);
		}
	}
}
