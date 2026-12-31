package grindset;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

/** 블록이 저장하는 값. */
public final class Fields {
	private final CompoundTag tag;
	private final HolderLookup.Provider registries;

	Fields(final CompoundTag tag, final HolderLookup.Provider registries) {
		this.tag = tag;
		this.registries = registries;
	}

	public int getInt(final String name, final int usual) {
		return this.tag.contains(name, Tag.TAG_ANY_NUMERIC) ? this.tag.getInt(name) : usual;
	}

	public long getLong(final String name, final long usual) {
		return this.tag.contains(name, Tag.TAG_ANY_NUMERIC) ? this.tag.getLong(name) : usual;
	}

	public <T> Optional<T> read(final String name, final Codec<T> codec) {
		return this.tag.contains(name) ? codec.parse(this.registries.createSerializationContext(NbtOps.INSTANCE), this.tag.get(name)).result() : Optional.empty();
	}

	public void putInt(final String name, final int value) {
		this.tag.putInt(name, value);
	}

	public void putLong(final String name, final long value) {
		this.tag.putLong(name, value);
	}

	/** 값이 없으면 쓰지 않는다. */
	public <T> void store(final String name, final Codec<T> codec, final @Nullable T value) {
		if (value != null) {
			codec.encodeStart(this.registries.createSerializationContext(NbtOps.INSTANCE), value).result().ifPresent(tag -> this.tag.put(name, tag));
		}
	}

	public void readItems(final NonNullList<ItemStack> items) {
		ContainerHelper.loadAllItems(this.tag, items, this.registries);
	}

	public void writeItems(final NonNullList<ItemStack> items) {
		ContainerHelper.saveAllItems(this.tag, items, this.registries);
	}

	public @Nullable MerchantOffer readOffer(final String name) {
		return this.read(name, MerchantOffer.CODEC).orElse(null);
	}

	public void storeOffer(final String name, final @Nullable MerchantOffer offer) {
		this.store(name, MerchantOffer.CODEC, offer);
	}
}
