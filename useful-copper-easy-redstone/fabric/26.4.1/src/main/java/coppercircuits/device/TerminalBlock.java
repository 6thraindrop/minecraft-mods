package coppercircuits.device;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

/**
 * 레드스톤 가루와 구리 전선을 잇는다. 앞쪽에 전선, 뒤쪽에 가루가 온다.
 * 입력이면 가루의 세기를 전선으로, 출력이면 전선의 세기를 가루로 그대로 넘긴다.
 */
public class TerminalBlock extends PlateBlock {
	public static final BooleanProperty INPUT = BooleanProperty.create("input");

	public TerminalBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any().setValue(SUPPORT, Direction.DOWN).setValue(FRONT, Direction.NORTH).setValue(POWERED, false).setValue(INPUT, true)
		);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(INPUT);
	}

	@Override
	public boolean acceptsWire(final BlockState state, final Direction side, final Direction face) {
		return face == state.getValue(SUPPORT) && side == state.getValue(FRONT);
	}

	@Override
	public int signalToWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		return state.getValue(INPUT) && side == state.getValue(FRONT) ? dustStrength(level, pos, state) : 0;
	}

	@Override
	public List<Component> describe(final ServerLevel level, final BlockPos pos, final BlockState state) {
		Direction front = state.getValue(FRONT);
		boolean linked = hasWire(level, pos, front);
		if (state.getValue(INPUT)) {
			int strength = dustStrength(level, pos, state);
			return List.of(WireDevice.meterText("input_dust", strength), WireDevice.outputText(strength, linked));
		}

		int strength = wireStrength(level, pos, state, front);
		return List.of(linked ? WireDevice.meterText("input_wire", strength) : WireDevice.meterText("no_input"), WireDevice.meterText("output_dust", strength));
	}

	private static int dustStrength(final ServerLevel level, final BlockPos pos, final BlockState state) {
		Direction side = state.getValue(FRONT).getOpposite();
		BlockPos dust = pos.relative(side);
		BlockState dustState = level.getBlockState(dust);
		// 전선 계산 중에는 가루의 신호가 꺼져 있으므로 세기를 바로 읽는다
		return dustState.is(Blocks.REDSTONE_WIRE) ? dustState.getValue(RedstoneWireBlock.POWER) : level.getSignal(dust, side);
	}

	@Override
	public void wireChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		boolean input = state.getValue(INPUT);
		boolean powered = (input ? dustStrength(level, pos, state) : wireStrength(level, pos, state, state.getValue(FRONT))) > 0;
		if (state.getValue(POWERED) != powered) {
			level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
		}

		if (input) {
			updateWire(level, pos, state, state.getValue(FRONT));
		} else {
			level.neighborChanged(pos.relative(state.getValue(FRONT).getOpposite()), this, null);
		}
	}

	@Override
	void configure(final ServerLevel level, final BlockPos pos, final BlockState state, final Player player) {
		boolean input = !state.getValue(INPUT);
		BlockState next = state.setValue(INPUT, input);
		level.setBlock(pos, next, Block.UPDATE_ALL);
		// 어느 쪽으로 바꾸든 그동안 내보내던 쪽도 다시 계산해야 한다
		updateWire(level, pos, next, next.getValue(FRONT));
		level.neighborChanged(pos.relative(next.getValue(FRONT).getOpposite()), this, null);
		this.wireChanged(level, pos, level.getBlockState(pos));
		level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, input ? 0.55F : 0.5F);
		player.sendOverlayMessage(Component.translatable("message.useful_copper_easy_redstone." + (input ? "input" : "output")));
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (!oldState.is(this) && level instanceof ServerLevel server) {
			this.wireChanged(server, pos, state);
		}
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return !state.getValue(INPUT);
	}

	@Override
	protected boolean shouldRedstoneWireConnectTo(final BlockState state, final BlockGetter level, final BlockPos pos, final @Nullable Direction direction) {
		return direction == state.getValue(FRONT);
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		return !state.getValue(INPUT) && direction == state.getValue(FRONT) ? wireStrength(level, pos, state, direction) : 0;
	}
}
