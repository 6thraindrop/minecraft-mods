package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** 오버월드의 날짜로 정한 계절. 열대의 우기와 건기는 다른 계절의 두 배 길이다. 첫날은 봄 1일이고, 시간을 바꾸면 계절도 따라 바뀐다. */
public record SeasonClock(Season season, int day, int length) {
	/** 한 해의 사계절. */
	static final List<Season> YEAR = List.of(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER);
	private static final int DAY = 24000;

	public static SeasonClock of(final ServerLevel level) {
		int length = level.getGameRules().get(BountifulSeasons.DAYS_PER_SEASON);
		long today = Math.floorDiv(level.getOverworldClockTime(), (long)DAY);
		int season = (int)Math.floorMod(Math.floorDiv(today, (long)length), (long)YEAR.size());
		return new SeasonClock(YEAR.get(season), (int)Math.floorMod(today, (long)length) + 1, length);
	}

	/** 그 자리의 바이옴에 맞는 계절. */
	public static SeasonClock at(final ServerLevel level, final BlockPos pos) {
		SeasonClock year = of(level);
		if (!BountifulSeasons.isTropical(level, pos)) {
			return year;
		}
		// 우기는 여름에, 건기는 겨울에 시작해 다음 계절까지 이어진다
		boolean secondHalf = year.season == Season.AUTUMN || year.season == Season.SPRING;
		return new SeasonClock(year.season.inTropics(), year.day + (secondHalf ? year.length : 0), 2 * year.length);
	}
}
