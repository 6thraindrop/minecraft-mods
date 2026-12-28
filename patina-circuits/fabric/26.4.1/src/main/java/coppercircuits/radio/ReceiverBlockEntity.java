package coppercircuits.radio;

import coppercircuits.Content;
import coppercircuits.device.DelayedOutput;
import coppercircuits.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** 수신기가 내보내는 세기. */
public class ReceiverBlockEntity extends BlockEntity {
	private final DelayedOutput output = new DelayedOutput();
	/** 막 놓았거나 불러와서, 다음 틱에 다시 계산해야 하는지. */
	private boolean stale = true;

	public ReceiverBlockEntity(final BlockPos pos, final BlockState state) {
		super(Content.RECEIVER_BLOCK_ENTITY, pos, state);
	}

	public int output() {
		return this.output.strength();
	}

	int channel() {
		return this.getBlockState().getValue(RadioBlock.CHANNEL);
	}

	/** @param station 가장 세게 받는 송신기 */
	void receive(final ServerLevel level, final Airwaves.@Nullable Station station) {
		if (this.output.plan(level.getGameTime(), station == null ? 0 : station.strengthAt(this.worldPosition))) {
			this.setChanged();
		}
	}

	void serverTick(final ServerLevel level) {
		if (this.stale) {
			this.stale = false;
			Airwaves.of(level).listen(this);
		}

		if (this.output.advance(level.getGameTime())) {
			this.setChanged();
			RadioBlock.setPowered(level, this.worldPosition, this.output() > 0);
			for (Direction side : Direction.values()) {
				WireNetwork.deviceChanged(level, this.worldPosition, side);
			}
		}
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		this.output.save(output);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.output.load(input);
	}
}
