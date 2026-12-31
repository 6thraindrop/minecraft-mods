package grindset;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** 값을 저장하는 블록. */
public abstract class StoredBlockEntity extends BlockEntity {
	protected StoredBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
		super(type, pos, state);
	}

	protected abstract void read(Fields input);

	protected abstract void write(Fields output);

	@Override
	public void load(final CompoundTag tag) {
		super.load(tag);
		this.read(new Fields(tag));
	}

	@Override
	protected void saveAdditional(final CompoundTag tag) {
		super.saveAdditional(tag);
		this.write(new Fields(tag));
	}
}
