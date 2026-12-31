package grindset;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 물건을 담고 값을 저장하는 블록. */
public abstract class StoredContainer extends RandomizableContainerBlockEntity {
	protected StoredContainer(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
		super(type, pos, state);
	}

	protected abstract void read(Fields input);

	protected abstract void write(Fields output);

	/** 부서질 때 칸에 있는 것 말고도 떨어뜨릴 것. */
	protected void spillMore(final ServerLevel level, final BlockPos pos) {
	}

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
