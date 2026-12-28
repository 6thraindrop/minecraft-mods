package coppercircuits.radio;

import coppercircuits.Content;
import coppercircuits.device.WireDevice;
import coppercircuits.wire.WireNetwork;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 채널이 같은 송신기 중 가장 센 신호를 받아, 0.1초 뒤 이은 전선 모두로 내보낸다. */
public class ReceiverBlock extends RadioBlock {
	public ReceiverBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public int signalToWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		return level.getBlockEntity(pos) instanceof ReceiverBlockEntity receiver ? receiver.output() : 0;
	}

	/** 받는 신호는 이은 전선과 상관없다. */
	@Override
	public void wireChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
	}

	@Override
	void channelChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (level.getBlockEntity(pos) instanceof ReceiverBlockEntity receiver) {
			Airwaves.of(level).listen(receiver);
		}
	}

	@Override
	public List<Component> describe(final ServerLevel level, final BlockPos pos, final BlockState state) {
		int channel = state.getValue(CHANNEL);
		Airwaves.Station station = Airwaves.of(level).strongest(channel, pos);
		return List.of(
			WireDevice.meterText("input_channel", channel, station == null ? 0 : station.strengthAt(pos)),
			WireDevice.outputText(level.getBlockEntity(pos) instanceof ReceiverBlockEntity receiver ? receiver.output() : 0, !WireNetwork.linksInto(level, pos).isEmpty()),
			station == null
				? WireDevice.meterText("no_station")
				: WireDevice.meterText(
					"received_from", Math.round(station.distanceTo(pos)), station.pos().getX(), station.pos().getY(), station.pos().getZ(), station.range()
				)
		);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new ReceiverBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return type == Content.RECEIVER_BLOCK_ENTITY && level instanceof ServerLevel server
			? (BlockEntityTicker<T>)(BlockEntityTicker<ReceiverBlockEntity>)(ignored, pos, current, receiver) -> receiver.serverTick(server)
			: null;
	}
}
