package bountifulcrops.core;

import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;

/** 계절. 대부분의 바이옴에는 사계절이, 열대 바이옴에는 우기와 건기가 온다. 계절 모드가 {@link #setCalendar}로 달력을 넣어야 쓰이고, 달력이 없으면 작물은 제철을 따지지 않는다. */
public enum Season {
	SPRING, SUMMER, AUTUMN, WINTER, RAINY, DRY;

	/** 그 자리의 지금 계절을 알려준다. 계절이 없는 차원이면 null이다. */
	@FunctionalInterface
	public interface Calendar {
		@Nullable Season seasonAt(Level level, BlockPos pos);

		/** 지금 들어와 있는 월드에서 계절이 흐르는지 알려준다. */
		default boolean isRunning() {
			return true;
		}
	}

	private static final Calendar NONE = (level, pos) -> null;
	private static Calendar calendar = NONE;

	public static void setCalendar(final Calendar newCalendar) {
		calendar = newCalendar;
	}

	/** 계절 모드가 있어서 제철이 뜻이 있는지 알려준다. */
	static boolean isTracked() {
		return calendar != NONE && calendar.isRunning();
	}

	public static @Nullable Season at(final LevelReader level, final BlockPos pos) {
		return level instanceof Level realLevel ? calendar.seasonAt(realLevel, pos) : null;
	}

	static boolean suits(final LevelReader level, final BlockPos pos, final Set<Season> seasons) {
		Season now = at(level, pos);
		return now == null || now.suits(seasons);
	}

	/** 이 철에 자라는지 본다. 기후 모드가 없으면 열대 작물을 사계절이 있는 곳에, 그 밖의 작물을 열대에 심을 수 있으므로, 제철을 그곳의 철로 바꿔서 본다. */
	boolean suits(final Set<Season> seasons) {
		if (seasons.stream().anyMatch(season -> season.isTropical() == this.isTropical())) {
			return seasons.contains(this);
		}
		return seasons.stream().anyMatch(season -> season.inTropics() == this.inTropics());
	}

	/** 다른 곳이 이 계절일 때 열대에 오는 계절. 여름과 가을이 우기, 겨울과 봄이 건기다. */
	public Season inTropics() {
		return switch (this) {
			case SUMMER, AUTUMN, RAINY -> RAINY;
			case WINTER, SPRING, DRY -> DRY;
		};
	}

	boolean isTropical() {
		return this == RAINY || this == DRY;
	}

	public static Season byName(final String name) {
		return valueOf(name.toUpperCase(Locale.ROOT));
	}

	public Component displayName() {
		return Component.translatable("season." + BountifulCore.ID + "." + this.name().toLowerCase(Locale.ROOT));
	}
}
