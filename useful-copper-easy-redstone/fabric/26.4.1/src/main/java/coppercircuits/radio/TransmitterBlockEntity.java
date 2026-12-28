package coppercircuits.radio;

import coppercircuits.Content;
import coppercircuits.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 송신기의 신호를 계산한다. 결과는 {@link Airwaves}가 기억한다. */
public class TransmitterBlockEntity extends BlockEntity {
	/** 다음 틱에 다시 계산해야 하는지. 막 불러왔거나, 옆 청크가 없어 계산을 미뤘을 때다. */
	private boolean stale = true;

	public TransmitterBlockEntity(final BlockPos pos, final BlockState state) {
		super(Content.TRANSMITTER_BLOCK_ENTITY, pos, state);
	}

	void evaluate(final ServerLevel level) {
		// 옆 청크가 아직 없으면 거기 이은 전선을 빼놓고 재게 되므로, 그때까지는 앞서 보내던 신호를 지킨다
		this.stale = !Direction.stream().allMatch(side -> level.isLoaded(this.worldPosition.relative(side)));
		if (this.stale) {
			return;
		}

		int strength = WireNetwork.linksInto(level, this.worldPosition).values().stream().mapToInt(Integer::intValue).max().orElse(0);
		int channel = level.getBlockState(this.worldPosition).getValue(RadioBlock.CHANNEL);
		RadioBlock.setPowered(level, this.worldPosition, strength > 0);
		Airwaves.of(level).send(new Airwaves.Station(this.worldPosition, channel, strength, TransmitterBlock.range(level, this.worldPosition)));
	}

	void serverTick(final ServerLevel level) {
		if (this.stale) {
			this.evaluate(level);
		}
	}
}
