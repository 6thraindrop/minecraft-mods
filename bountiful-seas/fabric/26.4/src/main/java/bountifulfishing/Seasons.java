package bountifulfishing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;

/** 계절 모드(Farming Season)가 함께 있으면 지금 계절을 읽는다. 없어도 이 모드는 그대로 켜져야 하므로 이름으로 찾아 부른다. */
public final class Seasons {
	private static final List<String> YEAR = List.of("spring", "summer", "autumn", "winter");
	private static final @Nullable Method AT = find("at", LevelReader.class, BlockPos.class);
	private static final @Nullable Method IS_TRACKED = find("isTracked");
	private static @Nullable Map<Item, List<String>> seaweeds;

	private Seasons() {
	}

	private static @Nullable Method find(final String name, final Class<?>... types) {
		if (!FabricLoader.getInstance().isModLoaded("farming_season")) {
			return null;
		}
		try {
			Method method = Class.forName("bountifulcrops.core.Season").getDeclaredMethod(name, types);
			method.setAccessible(true);
			return method;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("계절 모드에서 지금 계절을 읽을 수 없다", e);
		}
	}

	/** 지금 계절의 이름. 계절 모드가 없거나, 사계절이 없는 열대와 다른 차원이면 null이다. */
	public static @Nullable String at(final Level level, final BlockPos pos) {
		if (AT == null) {
			return null;
		}
		try {
			Object season = AT.invoke(null, level, pos);
			String name = season instanceof Enum<?> value ? value.name().toLowerCase(Locale.ROOT) : null;
			return name != null && YEAR.contains(name) ? name : null;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("계절 모드에서 지금 계절을 읽을 수 없다", e);
		}
	}

	/** 해초의 제철. 해초가 아니거나, 지금 들어와 있는 월드에 계절이 없으면 비어 있다. */
	public static List<String> of(final Item item) {
		if (IS_TRACKED == null) {
			return List.of();
		}
		try {
			return (boolean)IS_TRACKED.invoke(null) ? seaweeds().getOrDefault(item, List.of()) : List.of();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("계절 모드에서 계절이 흐르는지 읽을 수 없다", e);
		}
	}

	/** 바닐라의 다시마도 들어 있다. */
	private static Map<Item, List<String>> seaweeds() {
		if (seaweeds == null) {
			Map<Item, List<String>> all = new HashMap<>();
			for (JsonElement element : BountifulFishing.readList("seaweed")) {
				JsonObject seaweed = element.getAsJsonObject();
				Set<String> seasons = Habitat.of(seaweed).seasons();
				all.put(BuiltInRegistries.ITEM.getValue(Identifier.parse(seaweed.get("id").getAsString())), YEAR.stream().filter(seasons::contains).toList());
			}
			seaweeds = all;
		}
		return seaweeds;
	}
}
