package bountifulcrops.farmland;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.world.level.GameRules;

/** 경작지가 밟혀도 흙이 되지 않게 한다. 다른 모드 없이 혼자 쓴다. */
public class TreadLightly implements ModInitializer {
	public static final String ID = "tread_lightly";
	/** 이 모드를 넣었다면 쓰려는 것이므로 처음부터 켜 둔다. */
	public static final GameRules.Key<GameRules.BooleanValue> PROTECT_FARMLAND =
		GameRuleRegistry.register(ID + ":protect_farmland", GameRules.Category.MISC, GameRuleFactory.createBooleanRule(true));

	/** 게임 규칙은 이 클래스를 읽을 때 등록된다. */
	@Override
	public void onInitialize() {
	}
}
