package slabs;

import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 미니 조각들이 칸의 어느 자리에 있는지. */
public class MiniBlockEntity extends BlockEntity implements RenderDataBlockEntity {
	private static final String KEY = "pieces";
	private int pieces;

	public MiniBlockEntity(final BlockPos pos, final BlockState state) {
		super(Slabs.MINI_BLOCK_ENTITY, pos, state);
	}

	/** 저장된 자리가 블록 상태의 개수와 다르면(명령어로 놓은 경우) 개수에 맞는 기본 모습을 쓴다. */
	int pieces() {
		int count = this.getBlockState().getValue(MiniBlock.COUNT);
		return Integer.bitCount(this.pieces) == count ? this.pieces : Pieces.standard(count);
	}

	void setPieces(final int pieces) {
		this.pieces = pieces;
		this.setChanged();
		if (this.level instanceof ServerLevel server) {
			server.getChunkSource().blockChanged(this.worldPosition);
		} else {
			this.redraw();
		}
	}

	public void turn(final UnaryOperator<Direction> turn) {
		this.setPieces(Pieces.turn(this.pieces, turn));
	}

	private void redraw() {
		if (this.level != null && this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public Object getRenderData() {
		return this.pieces();
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(KEY, this.pieces);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.pieces = input.getIntOr(KEY, 0);
		this.redraw();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}
}
