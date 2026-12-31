package cointrade;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Method;
import java.util.stream.Stream;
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

/** 26.1부터 26.3까지 부르는 방법이 다른 것. 26.3에서 바뀌었다. */
final class Game {
	private static final Method OLD_DROP = Stream.of(Player.class.getMethods())
		.filter(method -> method.getName().equals("drop") && method.getParameterCount() == 2 && method.getParameterTypes()[1] == boolean.class).findFirst().orElse(null);
	/** 상자에 동전이 들어 있을 확률. */
	private static final float CHEST_CHANCE = 0.4F;
	/** 26.2까지의 전리품 형식. 아래의 코드와 뜻이 같다. */
	private static final String OLD_COINS = """
		{"rolls":1,"conditions":[{"condition":"minecraft:random_chance","chance":0.4}],"entries":[
		{"type":"minecraft:item","name":"currency_reform:copper_coin","weight":5,"functions":[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":3,"max":12}}]},
		{"type":"minecraft:item","name":"currency_reform:silver_coin","functions":[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":1,"max":3}}]}
		]}""";

	private Game() {
	}

	/** 상자에 동전을 더한다. 동화가 대부분이고 은화가 드물게 나온다. */
	static void addCoins(final LootTable.Builder table, final HolderLookup.Provider registries) {
		if (OLD_DROP != null) {
			table.pool(LootPool.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(OLD_COINS)).getOrThrow());
			return;
		}

		table.withPool(LootPool.lootPool()
			.when(LootItemRandomChanceCondition.randomChance(CHEST_CHANCE))
			.add(LootItem.lootTableItem(Coin.COPPER.item()).setWeight(5).apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 12))))
			.add(LootItem.lootTableItem(Coin.SILVER.item()).setWeight(1).apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 3)))));
	}

	/** 가방에 들어가지 않은 것을 발밑에 떨어뜨린다. */
	static void drop(final Player player, final ItemStack stack) {
		if (OLD_DROP == null) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
			return;
		}

		try {
			OLD_DROP.invoke(player, stack, false);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
