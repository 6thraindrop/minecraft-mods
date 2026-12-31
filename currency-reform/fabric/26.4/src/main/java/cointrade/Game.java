package cointrade;

import net.minecraft.core.HolderLookup;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** 마인크래프트 버전마다 부르는 방법이 다른 것. 다른 버전용 파일은 이 클래스를 바꾸어 넣는다. */
final class Game {
	/** 상자에 동전이 들어 있을 확률. */
	private static final float CHEST_CHANCE = 0.4F;

	private Game() {
	}

	/** 상자에 동전을 더한다. 동화가 대부분이고 은화가 드물게 나온다. */
	static void addCoins(final LootTable.Builder table, final HolderLookup.Provider registries) {
		table.withPool(LootPool.lootPool()
			.when(LootItemRandomChanceCondition.randomChance(CHEST_CHANCE))
			.add(LootItem.lootTableItem(Coin.COPPER.item()).setWeight(5).apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 12))))
			.add(LootItem.lootTableItem(Coin.SILVER.item()).setWeight(1).apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 3)))));
	}

	/** 가방에 들어가지 않은 것을 발밑에 떨어뜨린다. */
	static void drop(final Player player, final ItemStack stack) {
		player.drop(stack, false, Prediction.SERVER_ONLY);
	}
}
