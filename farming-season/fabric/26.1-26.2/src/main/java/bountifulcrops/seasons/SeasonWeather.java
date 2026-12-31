package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** 날씨가 궂을 때 그 자리에 무엇이 내리는지 계절에 맞춘다. 날씨가 언제 궂어지는지는 바꾸지 않는다. */
public final class SeasonWeather {
	private SeasonWeather() {
	}

	/** 겨울에는 비가 눈으로 바뀐다. 열대는 우기에 비가 오고 건기에는 오지 않는다. */
	public static Biome.Precipitation precipitation(final Level level, final BlockPos pos, final Biome.Precipitation usual) {
		Season season = Season.at(level, pos);
		if (season == Season.RAINY && usual == Biome.Precipitation.NONE) {
			return Biome.Precipitation.RAIN;
		}
		if (season == Season.DRY && usual == Biome.Precipitation.RAIN) {
			return Biome.Precipitation.NONE;
		}
		return usual == Biome.Precipitation.RAIN && WinterCover.isSnowSeason(level, pos) ? Biome.Precipitation.SNOW : usual;
	}
}
