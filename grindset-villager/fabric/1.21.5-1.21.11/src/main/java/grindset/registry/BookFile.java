package grindset.registry;

import com.mojang.serialization.Codec;
import grindset.GrindsetVillager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** 월드와 함께 저장하는 {@link RegistryBook}. */
final class BookFile extends SavedData {
	/** 더 옛 버전은 목록만 따로 저장하지 못해서 여기서도 이름을 붙인다. 그래야 월드의 버전을 올려도 명단이 남는다. */
	private static final Codec<BookFile> CODEC = RegistryBook.CODEC.xmap(BookFile::new, file -> file.book).fieldOf("registries").codec();
	// 모드 데이터에는 변환기가 없어도 된다
	private static final SavedDataType<BookFile> TYPE = new SavedDataType<>(GrindsetVillager.ID + "_villager_registries", () -> new BookFile(new RegistryBook()), CODEC, null);
	private final RegistryBook book;

	private BookFile(final RegistryBook book) {
		this.book = book;
		book.onChange(this::setDirty);
	}

	static RegistryBook open(final ServerLevel overworld) {
		return overworld.getDataStorage().computeIfAbsent(TYPE).book;
	}
}
