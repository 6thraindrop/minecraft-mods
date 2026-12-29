package bountifulcrops.farmland;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** 경작지가 밟혀도 흙이 되지 않게 한다. 다른 모드 없이 혼자 쓴다. */
public class TreadLightly implements ModInitializer {
	public static final String ID = "tread_lightly";
	/** 이 모드를 넣었다면 쓰려는 것이므로 처음부터 켜 둔다. */
	public static final GameRule<Boolean> PROTECT_FARMLAND = GameRuleBuilder.forBoolean(true)
		.category(GameRuleCategory.MISC)
		.buildAndRegister(Identifier.fromNamespaceAndPath(ID, "protect_farmland"));

	/** 게임 규칙은 이 클래스를 읽을 때 등록된다. */
	@Override
	public void onInitialize() {
	}
}
