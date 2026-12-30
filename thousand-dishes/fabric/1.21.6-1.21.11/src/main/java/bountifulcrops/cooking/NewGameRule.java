package bountifulcrops.cooking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;

/** 1.21.11의 게임 규칙. 앞 버전에서는 불러오지 않는다. */
final class NewGameRule {
	private NewGameRule() {
	}

	static boolean dropsLoot(final ServerLevel level) {
		return level.getGameRules().get(GameRules.MOB_DROPS);
	}
}
