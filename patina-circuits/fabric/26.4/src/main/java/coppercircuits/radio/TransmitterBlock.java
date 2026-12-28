package coppercircuits.radio;

import coppercircuits.Content;
import coppercircuits.device.Gate;
import coppercircuits.device.WireDevice;
import coppercircuits.wire.WireNetwork;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 이은 전선 중 가장 센 신호를 채널이 같은 수신기로 보낸다. 위에 안테나를 쌓으면 더 멀리 간다. */
public class TransmitterBlock extends RadioBlock {
	private static final int BASE_RANGE = 32;

	public TransmitterBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 안테나까지 더한 거리. */
	static int range(final LevelReader level, final BlockPos pos) {
		int range = BASE_RANGE;
		for (int i = 1; i <= antennas(level, pos); i++) {
			range += ((AntennaBlock)level.getBlockState(pos.above(i)).getBlock()).gain();
		}

		return range;
	}

	private static int antennas(final LevelReader level, final BlockPos pos) {
		int count = 0;
		while (count < AntennaBlock.MAX_STACK && level.getBlockState(pos.above(count + 1)).getBlock() instanceof AntennaBlock) {
			count++;
		}

		return count;
	}

	@Override
	public int signalToWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		return 0;
	}

	@Override
	public void wireChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (level.getBlockEntity(pos) instanceof TransmitterBlockEntity transmitter) {
			transmitter.evaluate(level);
		}
	}

	@Override
	public List<Component> describe(final ServerLevel level, final BlockPos pos, final BlockState state) {
		var links = WireNetwork.linksInto(level, pos);
		int strength = links.values().stream().mapToInt(Integer::intValue).max().orElse(0);
		return List.of(
			WireDevice.inputsText(links, (link, value) -> WireDevice.meterText("input_side", Gate.sideName(state, link.side()), value)),
			WireDevice.meterText("output_channel", state.getValue(CHANNEL), strength),
			WireDevice.meterText("radio_range", range(level, pos), antennas(level, pos))
		);
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Airwaves.of(level).silence(pos);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new TransmitterBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return type == Content.TRANSMITTER_BLOCK_ENTITY && level instanceof ServerLevel server
			? (BlockEntityTicker<T>)(BlockEntityTicker<TransmitterBlockEntity>)(ignored, pos, current, transmitter) -> transmitter.serverTick(server)
			: null;
	}
}
