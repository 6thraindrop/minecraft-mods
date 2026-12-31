package grindset;

import com.mojang.serialization.Codec;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** 블록이 저장하는 값. 1.21.5까지와 1.21.6부터 읽고 쓰는 방법이 다르다. */
public abstract class Fields {
	public abstract int getInt(String name, int usual);

	public abstract long getLong(String name, long usual);

	public abstract <T> Optional<T> read(String name, Codec<T> codec);

	public abstract void putInt(String name, int value);

	public abstract void putLong(String name, long value);

	/** 값이 없으면 쓰지 않는다. */
	public abstract <T> void store(String name, Codec<T> codec, @Nullable T value);

	public abstract void readItems(NonNullList<ItemStack> items);

	public abstract void writeItems(NonNullList<ItemStack> items);

	public final @Nullable MerchantOffer readOffer(final String name) {
		return this.read(name, MerchantOffer.CODEC).orElse(null);
	}

	public final void storeOffer(final String name, final @Nullable MerchantOffer offer) {
		this.store(name, MerchantOffer.CODEC, offer);
	}

	/** 1.21.6부터의 모양. 읽을 때는 {@code output}이, 쓸 때는 {@code input}이 없다. */
	static final class Values extends Fields {
		private final ValueInput input;
		private final ValueOutput output;

		Values(final ValueInput input, final ValueOutput output) {
			this.input = input;
			this.output = output;
		}

		@Override
		public int getInt(final String name, final int usual) {
			return this.input.getIntOr(name, usual);
		}

		@Override
		public long getLong(final String name, final long usual) {
			return this.input.getLongOr(name, usual);
		}

		@Override
		public <T> Optional<T> read(final String name, final Codec<T> codec) {
			return this.input.read(name, codec);
		}

		@Override
		public void putInt(final String name, final int value) {
			this.output.putInt(name, value);
		}

		@Override
		public void putLong(final String name, final long value) {
			this.output.putLong(name, value);
		}

		@Override
		public <T> void store(final String name, final Codec<T> codec, final @Nullable T value) {
			this.output.storeNullable(name, codec, value);
		}

		@Override
		public void readItems(final NonNullList<ItemStack> items) {
			ContainerHelper.loadAllItems(this.input, items);
		}

		@Override
		public void writeItems(final NonNullList<ItemStack> items) {
			ContainerHelper.saveAllItems(this.output, items);
		}
	}

	/** 1.21.5의 모양. */
	static final class Tags extends Fields {
		private final CompoundTag tag;
		private final HolderLookup.Provider registries;

		Tags(final CompoundTag tag, final HolderLookup.Provider registries) {
			this.tag = tag;
			this.registries = registries;
		}

		@Override
		public int getInt(final String name, final int usual) {
			return this.tag.getIntOr(name, usual);
		}

		@Override
		public long getLong(final String name, final long usual) {
			return this.tag.getLongOr(name, usual);
		}

		@Override
		public <T> Optional<T> read(final String name, final Codec<T> codec) {
			return this.tag.contains(name) ? codec.parse(this.registries.createSerializationContext(NbtOps.INSTANCE), this.tag.get(name)).result() : Optional.empty();
		}

		@Override
		public void putInt(final String name, final int value) {
			this.tag.putInt(name, value);
		}

		@Override
		public void putLong(final String name, final long value) {
			this.tag.putLong(name, value);
		}

		@Override
		public <T> void store(final String name, final Codec<T> codec, final @Nullable T value) {
			if (value != null) {
				this.tag.put(name, codec.encodeStart(this.registries.createSerializationContext(NbtOps.INSTANCE), value).getOrThrow());
			}
		}

		@Override
		public void readItems(final NonNullList<ItemStack> items) {
			this.items("method_5429", items);
		}

		@Override
		public void writeItems(final NonNullList<ItemStack> items) {
			this.items("method_5426", items);
		}

		private void items(final String name, final NonNullList<ItemStack> items) {
			try {
				Method method = Stream.of(ContainerHelper.class.getMethods()).filter(one -> one.getName().equals(name)).findFirst().orElseThrow();
				method.invoke(null, this.tag, items, this.registries);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
