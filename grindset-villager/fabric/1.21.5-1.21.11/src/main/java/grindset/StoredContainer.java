package grindset;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** 물건을 담고 값을 저장하는 블록. 저장하는 함수의 모양이 1.21.6에서 바뀌어서 둘 다 둔다. 1.21.5의 것은 게임 안의 이름이다. */
public abstract class StoredContainer extends BaseContainerBlockEntity {
	private static final @Nullable MethodHandle OLD_LOAD = old("method_11014");
	private static final @Nullable MethodHandle OLD_SAVE = old("method_11007");

	protected StoredContainer(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
		super(type, pos, state);
	}

	private static @Nullable MethodHandle old(final String name) {
		try {
			return MethodHandles.lookup().findSpecial(BaseContainerBlockEntity.class, name, MethodType.methodType(void.class, CompoundTag.class, HolderLookup.Provider.class), StoredContainer.class);
		} catch (NoSuchMethodException newer) {
			return null;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	protected abstract void read(Fields input);

	protected abstract void write(Fields output);

	/** 부서질 때 칸에 있는 것 말고도 떨어뜨릴 것. */
	protected void spillMore(final ServerLevel level, final BlockPos pos) {
	}

	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level instanceof ServerLevel server) {
			this.spillMore(server, pos);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.read(new Fields.Values(input, null));
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		this.write(new Fields.Values(null, output));
	}

	protected void method_11014(final CompoundTag tag, final HolderLookup.Provider registries) {
		this.old(OLD_LOAD, tag, registries);
		this.read(new Fields.Tags(tag, registries));
	}

	protected void method_11007(final CompoundTag tag, final HolderLookup.Provider registries) {
		this.old(OLD_SAVE, tag, registries);
		this.write(new Fields.Tags(tag, registries));
	}

	private void old(final MethodHandle method, final CompoundTag tag, final HolderLookup.Provider registries) {
		try {
			method.invoke(this, tag, registries);
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}
}
