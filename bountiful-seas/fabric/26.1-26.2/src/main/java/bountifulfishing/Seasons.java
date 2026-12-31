package bountifulfishing;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;

/** 계절 모드(Farming Season)가 함께 있으면 지금 계절을 읽는다. 없어도 이 모드는 그대로 켜져야 하므로 이름으로 찾아 부른다. */
public final class Seasons {
	private static final Set<String> YEAR = Set.of("spring", "summer", "autumn", "winter");
	private static final @Nullable Method AT = find();

	private Seasons() {
	}

	private static @Nullable Method find() {
		if (!FabricLoader.getInstance().isModLoaded("farming_season")) {
			return null;
		}
		try {
			return Class.forName("bountifulcrops.core.Season").getMethod("at", LevelReader.class, BlockPos.class);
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
}
