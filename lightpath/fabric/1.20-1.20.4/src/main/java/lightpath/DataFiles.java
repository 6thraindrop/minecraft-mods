package lightpath;

import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

/** Since 1.20.2 the game takes how to read and create a data file as one object. The class of it is not there when this is compiled. */
final class DataFiles {
	private DataFiles() {
	}

	static <T extends SavedData> T get(final DimensionDataStorage storage, final String name, final Function<CompoundTag, T> load, final Supplier<T> create) {
		try {
			Class<?> factory = Class.forName(FabricLoader.getInstance().getMappingResolver().mapClassName("intermediary", "net.minecraft.class_18$class_8645"));
			// No data fixer: Fabric API allows null here for modded data.
			Object both = factory.getConstructors()[0].newInstance(create, load, null);
			@SuppressWarnings("unchecked") T data = (T)DimensionDataStorage.class.getMethod("method_17924", factory, String.class).invoke(storage, both, name);
			return data;
		} catch (ClassNotFoundException older) {
			return storage.computeIfAbsent(load, create, name);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
