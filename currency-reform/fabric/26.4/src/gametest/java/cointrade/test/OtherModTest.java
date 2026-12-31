package cointrade.test;

import static cointrade.test.CoinRulesTest.expect;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import cointrade.CoinVillageTrade;
import cointrade.Purse;
import cointrade.balance.Balance;
import cointrade.balance.CoinOffer;
import cointrade.balance.ItemValues;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 다른 모드가 더한 거래와 아이템도 가치로 값을 계산하는지 확인한다. 시험용 모드의 {@code other_mod.json}이 다른 모드의 가치표 노릇을 한다. */
public class OtherModTest {
	/** 26.1보다 뒤에 생긴 물건. */
	private static final List<String> NEW_ITEMS = List.of("minecraft:icicle", "minecraft:ice_crystal", "minecraft:shelf_mushroom", "minecraft:sulfur_spike");

	@GameTest
	public void pricesComeFromItemValues(final GameTestHelper test) {
		// 아는 물건: 바닐라에 없는 개수와 값이어도 가치대로 계산한다
		expectTrade(test, sell(Items.WHEAT, 64, 3), "60 wheat -> 25");
		expectTrade(test, sell(Items.WHEAT, 5, 1), "12 wheat -> 5");
		expectTrade(test, buy(1, item("white_wool"), 5), "20 -> 4 white_wool");
		expectTrade(test, buy(9, item("white_wool"), 4), "20 -> 4 white_wool");
		expectTrade(test, buy(2, Items.CHAINMAIL_HELMET, 1), "25 -> 1 chainmail_helmet");
		expectTrade(test, sell(Items.DIAMOND, 64, 1), "64 diamond -> 3200");
		// 한쪽 값만 아는 물건: 주민은 사 가는 값의 두 배로 판다
		expectTrade(test, buy(1, Items.IRON_INGOT, 4), "8 -> 4 iron_ingot");
		expectTrade(test, buy(1, Items.DIAMOND, 1), "100 -> 1 diamond");
		expectTrade(test, sell(Items.BREAD, 6, 1), "6 bread -> 5");
		expectTrade(test, sell(item("white_carpet"), 1, 1), "4 white_carpet -> 1");
		// 가치를 모르는 물건: 적힌 에메랄드 수를 쓰고, 많이 사 가는 것만 절반으로 본다
		expectTrade(test, sell(Items.PRISMARINE_SHARD, 20, 2), "20 prismarine_shard -> 10");
		expectTrade(test, sell(Items.PRISMARINE_SHARD, 3, 1), "3 prismarine_shard -> 10");
		expectTrade(test, buy(7, Items.PRISMARINE_SHARD, 3), "70 -> 3 prismarine_shard");
		// 다른 모드가 데이터로 알려 준 가치
		expectTrade(test, sell(Items.ECHO_SHARD, 1, 1), "1 echo_shard -> 30");
		expectTrade(test, buy(20, Items.ECHO_SHARD, 2), "160 -> 2 echo_shard");
		expectTrade(test, sell(Items.ANGLER_POTTERY_SHERD, 4, 1), "4 angler_pottery_sherd -> 30");
		expectTrade(test, buy(3, Items.HEART_OF_THE_SEA, 1), "120 -> 1 heart_of_the_sea");

		// 재료와 돈을 함께 내는 거래는 가공하는 값만 바꾼다
		MerchantOffer cook = new MerchantOffer(new ItemCost(Items.COD, 12), Optional.of(new ItemCost(Items.EMERALD, 2)), new ItemStack(Items.COOKED_COD, 12), 9, 1, 0.05F);
		expect(test, Purse.value(Balance.adjust(cook).getCostB()) == 6, "대구 12마리는 동화 6개에 구워야 한다: " + cook.getCostB());
		MerchantOffer extra = new MerchantOffer(new ItemCost(Items.EMERALD, 5), Optional.of(new ItemCost(Items.STICK, 2)), new ItemStack(Items.IRON_CHESTPLATE), 9, 1, 0.05F);
		expectTrade(test, Balance.adjust(extra), "50 -> 1 iron_chestplate");
		test.succeed();
	}

	/** {@code bad_values.json}의 잘못된 항목은 통째로 쓰지 않고, 같은 파일의 나머지는 쓴다. */
	@GameTest
	public void badValuesAreSkippedOneByOne(final GameTestHelper test) {
		// 개수 150, 값 9000, 배수 5천만: 가치를 모르는 물건으로 본다
		expectTrade(test, buy(5, Items.SHULKER_SHELL, 2), "50 -> 2 shulker_shell");
		expectTrade(test, sell(Items.SHULKER_SHELL, 1, 1), "1 shulker_shell -> 10");
		expectTrade(test, buy(5, Items.NETHER_STAR, 1), "50 -> 1 nether_star");
		expectTrade(test, buy(5, Items.TRIDENT, 1), "50 -> 1 trident");
		// 겹치지 않는 물건 3개: 그 묶음만 쓰지 않는다
		expectTrade(test, buy(5, Items.ELYTRA, 1), "50 -> 1 elytra");
		// 잘못된 항목 뒤에 있는 맞는 항목. 6400은 적을 수 있는 가장 큰 값이다
		expectTrade(test, buy(5, Items.DRAGON_EGG, 1), "6400 -> 1 dragon_egg");

		MerchantOffers offers = new MerchantOffers();
		for (Item item : List.of(Items.SHULKER_SHELL, Items.NETHER_STAR, Items.TRIDENT, Items.ELYTRA, Items.DRAGON_EGG)) {
			offers.add(buy(1, item, 1));
			offers.add(sell(item, 1, 1));
		}

		var ops = test.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		expect(test, MerchantOffers.CODEC.encodeStart(ops, offers).isSuccess(), "거래 목록을 저장할 수 있어야 한다");
		test.succeed();
	}

	@GameTest
	public void specialItemsKeepTheirOwnPrice(final GameTestHelper test) {
		ItemStack named = new ItemStack(Items.IRON_HELMET);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("전설의 투구"));
		expectTrade(test, Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, 40), named, 3, 1, 0.05F)), "400 -> 1 iron_helmet");
		// 이름을 따지는 거래는 조건을 잃지 않아야 한다
		ItemCost cost = new ItemCost(Items.WHEAT, 20).withComponents(components -> components.expect(DataComponents.CUSTOM_NAME, Component.literal("황금 밀")));
		MerchantOffer offer = Balance.adjust(new MerchantOffer(cost, new ItemStack(Items.EMERALD), 3, 1, 0.05F));
		expectTrade(test, offer, "20 wheat -> 5");
		expect(test, !offer.getItemCostA().test(new ItemStack(Items.WHEAT, 20)) && offer.getItemCostA().components().equals(cost.components()), "보통 밀을 받으면 안 된다");
		test.succeed();
	}

	/** 개수와 값이 함께 바뀐 거래를 저장했다가 불러오고, 규칙을 끄면 원래대로 돌아가야 한다. */
	@GameTest
	public void changedCountAndPriceSurviveSaving(final GameTestHelper test) {
		MerchantOffer offer = buy(1, item("white_wool"), 5);
		var ops = test.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		MerchantOffer loaded = MerchantOffer.CODEC.parse(ops, MerchantOffer.CODEC.encodeStart(ops, offer).getOrThrow()).getOrThrow();
		expectTrade(test, loaded, "20 -> 4 white_wool");
		Balance.apply(loaded, true);
		expectTrade(test, loaded, "20 -> 4 white_wool");
		Balance.apply(loaded, false);
		expectTrade(test, loaded, "10 -> 5 white_wool");
		test.succeed();
	}

	/** 가치표에 있는 물건은 어떤 모드의 주민에게 사서 어떤 모드의 주민에게 되팔아도 이득이 없어야 한다. */
	@GameTest
	public void knownItemsCannotBeResold(final GameTestHelper test) {
		List<String> wrong = new ArrayList<>();
		int known = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			ItemStack stack = new ItemStack(item);
			if (ItemValues.current().sell(stack, 1, 1).isEmpty() && ItemValues.current().buy(stack, 1, 1).isEmpty()) {
				continue;
			}

			known++;
			double cheapest = Double.POSITIVE_INFINITY;
			double best = 0;
			for (int count : new int[]{1, 2, 3, 5, 10, 16, 20, 33, 64}) {
				for (int emeralds : new int[]{1, 2, 7, 64}) {
					if (count <= stack.getMaxStackSize()) {
						MerchantOffer bought = buy(emeralds, item, count);
						cheapest = Math.min(cheapest, (double)Purse.value(bought.getCostA()) / bought.getResult().getCount());
						MerchantOffer sold = sell(item, count, emeralds);
						best = Math.max(best, (double)Purse.value(sold.getResult()) / sold.getCostA().getCount());
					}
				}
			}

			if (best > cheapest + 1.0E-6) {
				wrong.add("%s %.2f -> %.2f".formatted(BuiltInRegistries.ITEM.getKey(item), cheapest, best));
			}
		}

		expect(test, known > 300, "가치표를 읽어야 한다: " + known);
		expect(test, wrong.isEmpty(), "사서 그대로 되팔면 이득: " + wrong);
		test.succeed();
	}

	/** 이름을 잘못 적은 값은 조용히 무시되므로 여기서 찾는다. */
	@GameTest
	public void everyNameInTheTableExists(final GameTestHelper test) throws Exception {
		var file = test.getLevel().getServer().getResourceManager().getResourceOrThrow(CoinVillageTrade.id("currency_reform/item_values/vanilla.json"));
		List<String> missing = new ArrayList<>();
		try (var reader = file.openAsReader()) {
			for (String name : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("values").keySet()) {
				boolean found = name.startsWith("#")
					? BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1)))).iterator().hasNext()
					: BuiltInRegistries.ITEM.containsKey(Identifier.parse(name));
				if (!found) {
					missing.add(name);
				}
			}
		}

		// 뒤 버전에서 생긴 물건은 앞 버전에 없는 것이 맞다
		String version = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
		if (!version.startsWith("26.4")) {
			missing.removeAll(NEW_ITEMS);
		}

		expect(test, missing.isEmpty(), "없는 아이템: " + missing);
		test.succeed();
	}

	/** {@code /reload}로 가치표를 다시 읽으면 이미 있는 주민의 거래도 다시 계산한다. 다른 시험의 거래까지 바뀌지 않게 따로 돌린다. */
	@GameTest(maxTicks = 1200, environment = "currency_reform_test:reload")
	public void reloadUpdatesExistingVillagers(final GameTestHelper test) {
		Villager villager = test.spawnWithNoFreeWill(CoinRulesTest.VILLAGER, new BlockPos(3, 2, 3));
		MerchantOffers offers = new MerchantOffers();
		offers.add(sell(Items.WHEAT, 20, 1));
		villager.setOffers(offers);
		villager.getOffers();
		// 예전 가치표로 계산한 값인 척한다
		MerchantOffer offer = offers.getFirst();
		((CoinOffer)offer).coinTrade$change(new ItemCost(Items.WHEAT, 33), Optional.empty(), offer.getResult());
		expectTrade(test, villager.getOffers().getFirst(), "33 wheat -> 5");
		ItemValues before = ItemValues.current();
		var server = test.getLevel().getServer();
		server.reloadResources(server.getPackRepository().getSelectedIds());
		test.succeedWhen(() -> {
			expect(test, ItemValues.current() != before, "아직 다시 읽는 중");
			expectTrade(test, villager.getOffers().getFirst(), "12 wheat -> 5");
		});
	}

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name));
	}

	private static MerchantOffer sell(final Item item, final int count, final int emeralds) {
		return Balance.adjust(new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD, emeralds), 9, 1, 0.05F));
	}

	private static MerchantOffer buy(final int emeralds, final Item item, final int count) {
		return Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item, count), 9, 1, 0.05F));
	}

	private static void expectTrade(final GameTestHelper test, final MerchantOffer offer, final String wanted) {
		String now = text(offer.getCostA()) + " -> " + text(offer.getResult());
		expect(test, now.equals(wanted), wanted + " 이어야 하는데 " + now);
	}

	private static String text(final ItemStack stack) {
		long money = Purse.value(stack);
		return money > 0 ? "" + money : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
	}
}
