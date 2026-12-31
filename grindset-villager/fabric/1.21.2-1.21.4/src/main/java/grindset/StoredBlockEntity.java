package grindset;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
	protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.read(new Fields(tag, registries));
	}

	@Override
	protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		this.write(new Fields(tag, registries));
	}
}
