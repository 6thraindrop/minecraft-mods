package grindset.registry;

import grindset.GrindsetVillager;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

/** 월드와 함께 저장하는 {@link RegistryBook}. */
final class BookFile extends SavedData {
	private static final String REGISTRIES = "registries";
	private final RegistryBook book;

	private BookFile(final RegistryBook book) {
		this.book = book;
		book.onChange(this::setDirty);
	}

	static RegistryBook open(final ServerLevel overworld) {
		return get(overworld.getDataStorage(), GrindsetVillager.ID + "_villager_registries", BookFile::load, () -> new BookFile(new RegistryBook())).book;
	}

	private static BookFile load(final CompoundTag tag) {
		return new BookFile(RegistryBook.CODEC.parse(NbtOps.INSTANCE, tag.get(REGISTRIES)).result().orElseGet(RegistryBook::new));
	}

	@Override
	public CompoundTag save(final CompoundTag tag) {
		RegistryBook.CODEC.encodeStart(NbtOps.INSTANCE, this.book).result().ifPresent(book -> tag.put(REGISTRIES, book));
		return tag;
	}

	/** 1.20.2부터는 읽는 방법과 만드는 방법을 객체 하나로 받는다. 컴파일할 때는 없는 클래스라서 이름으로 찾는다. */
	private static BookFile get(final DimensionDataStorage storage, final String name, final Function<CompoundTag, BookFile> load, final Supplier<BookFile> create) {
		try {
			Class<?> factory = Class.forName(FabricLoader.getInstance().getMappingResolver().mapClassName("intermediary", "net.minecraft.class_18$class_8645"));
			// 모드 데이터에는 변환기가 없어도 된다
			Object both = factory.getConstructors()[0].newInstance(create, load, null);
			return (BookFile)DimensionDataStorage.class.getMethod("method_17924", factory, String.class).invoke(storage, both, name);
		} catch (ClassNotFoundException older) {
			return storage.computeIfAbsent(load, create, name);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
