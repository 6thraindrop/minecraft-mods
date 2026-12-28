package cointrade;

import cointrade.balance.ItemValues;
import cointrade.balance.TradeRules;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public class CoinVillageTrade implements ModInitializer {
	public static final String ID = "coin_village_trade";
	/** 상자에 동전이 들어 있을 확률. */
	private static final float CHEST_CHANCE = 0.4F;
	private static final Set<ResourceKey<LootTable>> COIN_CHESTS = Set.of(
		BuiltInLootTables.SIMPLE_DUNGEON,
		BuiltInLootTables.ABANDONED_MINESHAFT,
		BuiltInLootTables.VILLAGE_DESERT_HOUSE,
		BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
		BuiltInLootTables.VILLAGE_TAIGA_HOUSE,
		BuiltInLootTables.VILLAGE_SNOWY_HOUSE,
		BuiltInLootTables.VILLAGE_SAVANNA_HOUSE
	);

	/** 지갑에 든 돈. 동화 개수로 센다. */
	public static final DataComponentType<Long> BALANCE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		id("balance"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);
	public static final Map<Coin, Item> COINS = registerCoins();
	public static final Item WALLET = registerItem("wallet", WalletItem::new, new Item.Properties().stacksTo(1));
	public static final MenuType<WalletMenu> WALLET_MENU = Registry.register(
		BuiltInRegistries.MENU, id("wallet"), new MenuType<>(WalletMenu::new, FeatureFlags.VANILLA_SET)
	);

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		TradeRules.init();
		ItemValues.init();
		PayloadTypeRegistry.serverboundPlay().register(ExchangePayload.TYPE, ExchangePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ExchangePayload.TYPE, (payload, context) -> Exchange.handle(context.player(), payload));
		PayloadTypeRegistry.serverboundPlay().register(BulkTradePayload.TYPE, BulkTradePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BulkTradePayload.TYPE, (payload, context) -> BulkTrade.handle(context.player(), payload));

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> COINS.values().forEach(output::accept));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(WALLET));

		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			// 바닐라의 거래 재조정 실험처럼 상자 내용을 바꾸는 데이터팩을 켜도 동전은 나와야 한다
			if (COIN_CHESTS.contains(key)) {
				table.withPool(chestCoins());
			}
		});
	}

	/** 동화가 대부분이고 은화가 드물게 나온다. */
	private static LootPool.Builder chestCoins() {
		return LootPool.lootPool()
			.when(LootItemRandomChanceCondition.randomChance(CHEST_CHANCE))
			.add(LootItem.lootTableItem(Coin.COPPER.item()).setWeight(5).apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 12))))
			.add(LootItem.lootTableItem(Coin.SILVER.item()).setWeight(1).apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 3))));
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
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
