package grindset.registry;

import grindset.GrindsetVillager;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** 월드와 함께 저장하는 {@link RegistryBook}. */
final class BookFile extends SavedData {
	// 모드 데이터에는 변환기가 없어도 된다
	private static final SavedData.Factory<BookFile> TYPE = new SavedData.Factory<>(() -> new BookFile(new RegistryBook()), BookFile::load, null);
	private static final String REGISTRIES = "registries";
	private final RegistryBook book;

	private BookFile(final RegistryBook book) {
		this.book = book;
		book.onChange(this::setDirty);
	}

	static RegistryBook open(final ServerLevel overworld) {
		return overworld.getDataStorage().computeIfAbsent(TYPE, GrindsetVillager.ID + "_villager_registries").book;
	}

	private static BookFile load(final CompoundTag tag, final HolderLookup.Provider registries) {
		return new BookFile(RegistryBook.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(REGISTRIES)).result().orElseGet(RegistryBook::new));
	}

	@Override
	public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider registries) {
		tag.put(REGISTRIES, RegistryBook.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.book).getOrThrow());
		return tag;
	}
}
