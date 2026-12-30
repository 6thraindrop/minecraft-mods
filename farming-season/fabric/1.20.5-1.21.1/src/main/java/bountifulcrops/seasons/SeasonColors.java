package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import java.util.Set;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** 계절에 따라 풀과 나뭇잎의 색을 섞는다. 색은 임시로 고른 값이다. */
public final class SeasonColors {
	/** 이보다 더운데 열대가 아닌 바이옴(사막, 악지)은 색이 바뀌지 않는다. */
	private static final float HOTTEST = 0.9F;
	/** 우기와 건기가 오는 바이옴. 색을 정할 때는 바이옴의 자리를 모르므로 미리 찾아 둔다. */
	static volatile Set<Biome> tropics = Set.of();
	/** 계절이 없는 바이옴. */
	static volatile Set<Biome> seasonless = Set.of();

	private SeasonColors() {
	}

	public static int grass(final int color, final Biome biome) {
		Season season = seasonFor(biome);
		return season == null ? color : switch (season) {
			case SPRING -> FastColor.ARGB32.lerp(0.2F, color, 0xFF8FD14F);
			case AUTUMN -> FastColor.ARGB32.lerp(0.45F, color, 0xFFB8923C);
			case WINTER -> FastColor.ARGB32.lerp(0.5F, color, 0xFF95907A);
			case RAINY -> FastColor.ARGB32.lerp(0.3F, color, 0xFF55B035);
			case DRY -> FastColor.ARGB32.lerp(0.5F, color, 0xFFCDA84E);
			case SUMMER -> color;
		};
	}

	public static int foliage(final int color, final Biome biome) {
		Season season = seasonFor(biome);
		return season == null ? color : switch (season) {
			case SPRING -> FastColor.ARGB32.lerp(0.2F, color, 0xFF9BD85A);
			case AUTUMN -> FastColor.ARGB32.lerp(0.7F, color, 0xFFC8641E);
			case WINTER -> FastColor.ARGB32.lerp(0.55F, color, 0xFF8A7A5C);
			case RAINY -> FastColor.ARGB32.lerp(0.2F, color, 0xFF3FA02C);
			case DRY -> FastColor.ARGB32.lerp(0.35F, color, 0xFFB79B45);
			case SUMMER -> color;
		};
	}

	private static @Nullable Season seasonFor(final Biome biome) {
		Season season = BountifulSeasons.clientSeason;
		if (season != null && tropics.contains(biome)) {
			return season.inTropics();
		}
		return biome.getBaseTemperature() > HOTTEST || seasonless.contains(biome) ? null : season;
	}
}
