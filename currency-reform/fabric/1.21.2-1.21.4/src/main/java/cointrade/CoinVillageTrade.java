package cointrade;

import cointrade.balance.ItemValues;
import cointrade.balance.TradeRules;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

public class CoinVillageTrade implements ModInitializer {
	public static final String ID = "currency_reform";
	private static final Set<ResourceKey<LootTable>> COIN_CHESTS = Set.of(
		BuiltInLootTables.SIMPLE_DUNGEON,
		BuiltInLootTables.ABANDONED_MINESHAFT,
		BuiltInLootTables.VILLAGE_DESERT_HOUSE,
		BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
		BuiltInLootTables.VILLAGE_TAIGA_HOUSE,
		BuiltInLootTables.VILLAGE_SNOWY_HOUSE,
		BuiltInLootTables.VILLAGE_SAVANNA_HOUSE
	);

	public static final Map<Coin, Item> COINS = registerCoins();
	public static final Item WALLET = registerItem("wallet", WalletItem::new, new Item.Properties().stacksTo(1));
	public static final MenuType<WalletMenu> WALLET_MENU = Registry.register(
		BuiltInRegistries.MENU, id("wallet"), new MenuType<>(WalletMenu::new, FeatureFlags.VANILLA_SET)
	);

	public static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		TradeRules.init();
		ItemValues.init();
		Stacks.init();
		Network.init();

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(output -> COINS.values().forEach(output::accept));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(WALLET));

		Game.onLoot((key, table) -> {
			// 바닐라의 거래 재조정 실험처럼 상자 내용을 바꾸는 데이터팩을 켜도 동전은 나와야 한다
			if (COIN_CHESTS.contains(key)) {
				Game.addCoins(table);
			}
		});
	}

	private static Map<Coin, Item> registerCoins() {
		Map<Coin, Item> coins = new EnumMap<>(Coin.class);
		for (Coin coin : Coin.values()) {
			coins.put(coin, registerItem(coin.id, Item::new, new Item.Properties()));
		}

		return coins;
	}

	private static Item registerItem(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(Game.named(properties, key)));
	}
}
