package cointrade.test;

import static cointrade.test.CoinRulesTest.count;
import static cointrade.test.CoinRulesTest.expect;
import static cointrade.test.CoinRulesTest.player;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import cointrade.BulkTrade;
import cointrade.Purse;
import cointrade.balance.CoinOffer;
import cointrade.balance.TradeRules;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** 모드를 넣기 전에 저장된 주민의 거래가 고친 값으로 바뀌고, 게임 규칙을 끄면 되돌아오는지 확인한다. */
public class ExistingVillagerTest {
	static final String VANILLA_OFFERS = """
		{Offers:{Recipes:[
		{buy:{id:"minecraft:stick",count:32},sell:{id:"minecraft:emerald",count:1},maxUses:16,uses:2,demand:3,xp:2,rewardExp:0b,priceMultiplier:0.05f},
		{buy:{id:"minecraft:emerald",count:1},sell:{id:"minecraft:redstone",count:2},maxUses:12,uses:5,xp:1,priceMultiplier:0.05f},
		{buy:{id:"minecraft:emerald",count:16},sell:{id:"minecraft:diamond_chestplate",count:1},maxUses:3,xp:30,priceMultiplier:0.2f},
		{buy:{id:"minecraft:emerald",count:3},sell:{id:"minecraft:experience_bottle",count:1},maxUses:12,xp:30,priceMultiplier:0.2f},
		{buy:{id:"minecraft:emerald",count:7},sell:{id:"minecraft:cake",count:1},maxUses:12,xp:30,priceMultiplier:0.05f},
		{buy:{id:"minecraft:wheat",count:20},sell:{id:"minecraft:emerald",count:1},maxUses:16,xp:2,priceMultiplier:0.05f}
		]}}""";
	private static final List<String> VANILLA = List.of("32 stick -> 10", "10 -> 2 redstone", "160 -> 1 diamond_chestplate", "30 -> 1 experience_bottle", "70 -> 1 cake", "20 wheat -> 10");
	private static final List<String> BALANCED = List.of("32 stick -> 3", "10 -> 6 redstone", "800 -> 1 diamond_chestplate", "100 -> 1 experience_bottle", "5 -> 1 cake", "12 wheat -> 5");

	@GameTest
	public void savedVillagersUseNewPrices(final GameTestHelper test) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		CoinRulesTest.profession(test, villager, VillagerProfession.FLETCHER);
		load(test, villager, VANILLA_OFFERS);
		expectOffers(test, villager, BALANCED, "불러온 주민");
		MerchantOffer stick = villager.getOffers().getFirst();
		expect(test, stick.getUses() == 2 && stick.getMaxUses() == 16 && stick.getDemand() == 3 && !stick.shouldRewardExp(), "재고, 수요, 경험치 설정은 그대로여야 한다");
		stick.setSpecialPriceDiff(-20);
		expect(test, stick.getCostA().getCount() >= 32, "막대는 할인되지 않아야 한다");
		stick.setSpecialPriceDiff(0);
		villager.getOffers().getFirst().increaseUses();
		expect(test, villager.getOffers().getFirst() == stick, "거래를 꺼낼 때마다 새로 만들지 않아야 한다");

		// 실제로 거래해 본다
		ServerPlayer player = player(test);
		Purse.give(player.getInventory(), 1000);
		villager.setTradingPlayer(player);
		MerchantMenu menu = new MerchantMenu(1, player.getInventory(), villager);
		int bought = BulkTrade.run(player, menu, 1, 1);
		menu.removed(player);
		expect(test, bought == 1 && count(player.getInventory(), Items.REDSTONE) == 6 && Purse.total(player.getInventory()) == 990, "은화 1개에 레드스톤 6개를 사야 한다");

		// 저장하고 다시 불러와도 한 번만 바뀐다
		CompoundTag saved = save(test, villager);
		expectOffers(test, load(test, villager, saved), BALANCED, "다시 불러온 주민");
		villager.discard();
		test.succeed();
	}

	@GameTest
	public void turningTheRuleOffRestoresPrices(final GameTestHelper test) {
		Villager villager = load(test, test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3)), VANILLA_OFFERS);
		expectOffers(test, villager, BALANCED, "켜진 규칙");
		CompoundTag saved = save(test, villager);
		BalanceTest.with(test, TradeRules.BALANCED_TRADES, false, () -> {
			expectOffers(test, villager, VANILLA, "규칙을 끈 뒤");
			for (MerchantOffer offer : villager.getOffers()) {
				CoinOffer terms = (CoinOffer)offer;
				expect(test, terms.coinTrade$price() == 0 && !terms.coinTrade$noDiscount() && terms.coinTrade$vanilla() == null, "고친 흔적이 없어야 한다");
			}

			expect(test, villager.getOffers().getFirst().getUses() == 2 && villager.getOffers().getFirst().getDemand() == 3, "재고와 수요는 그대로여야 한다");
			// 고친 값으로 저장된 주민을 규칙이 꺼진 월드에서 불러와도 되돌아온다
			expectOffers(test, load(test, villager, saved), VANILLA, "규칙을 끄고 불러온 주민");
			return null;
		});
		expectOffers(test, villager, BALANCED, "다시 켠 뒤");
		villager.discard();
		test.succeed();
	}

	/** 값을 다시 정한 새 판을 넣으면, 예전 판이 고쳐서 저장한 거래도 새 값이 된다. */
	@GameTest
	public void offersFromAnOlderVersionAreUpdated(final GameTestHelper test) {
		Villager villager = load(test, test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3)), """
			{Offers:{Recipes:[
			{buy:{id:"minecraft:wheat",count:20},sell:{id:"coin_village_trade:copper_coin",count:5},maxUses:16,"coin_village_trade:vanilla":{buy:{id:"minecraft:wheat",count:20},sell:{id:"coin_village_trade:silver_coin",count:1}}},
			{buy:{id:"coin_village_trade:silver_coin",count:1},sell:{id:"minecraft:quartz_block",count:4},maxUses:12,"coin_village_trade:vanilla":{buy:{id:"coin_village_trade:silver_coin",count:1},sell:{id:"minecraft:quartz_block",count:1}}},
			{buy:{id:"coin_village_trade:silver_coin",count:5},sell:{id:"minecraft:ender_pearl",count:1},maxUses:12,"coin_village_trade:factor":3},
			{buy:{id:"coin_village_trade:silver_coin",count:16},sell:{id:"minecraft:diamond_chestplate",count:1},maxUses:3,"coin_village_trade:factor":5}
			]}}""");
		expectOffers(test, villager, List.of("12 wheat -> 5", "10 -> 2 quartz_block", "50 -> 1 ender_pearl", "800 -> 1 diamond_chestplate"), "예전 판에서 저장한 주민");
		villager.discard();
		test.succeed();
	}

	@GameTest
	public void curedAndWanderingTradersToo(final GameTestHelper test) {
		var trader = load(test, test.spawnWithNoFreeWill(EntityTypes.WANDERING_TRADER, new BlockPos(3, 2, 3)),
			"{Offers:{Recipes:[{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:poppy\",count:1},maxUses:12},{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:oak_log\",count:8},maxUses:4}]}}");
		expectOffers(test, trader, List.of("10 -> 6 poppy", "20 -> 8 oak_log"), "이미 와 있는 떠돌이 상인");
		trader.discard();

		// 좀비 주민을 치료하면 저장해 둔 거래를 통째로 넘겨받는다
		Villager cured = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		cured.getOffers();
		MerchantOffers offers = new MerchantOffers();
		offers.add(new MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.STICK, 32), new ItemStack(Items.EMERALD), 16, 2, 0.05F));
		cured.setOffers(offers);
		expectOffers(test, cured, List.of("32 stick -> 3"), "치료한 주민");
		cured.discard();
		test.succeed();
	}

	// ---- 도우미 ----

	private static void expectOffers(final GameTestHelper test, final AbstractVillager villager, final List<String> wanted, final String what) {
		List<String> now = villager.getOffers().stream().map(offer -> {
			// 수요로 오른 값이 아니라 원래 값을 견준다
			ItemStack cost = offer.getBaseCostA();
			long money = Purse.value(cost);
			long earned = Purse.value(offer.getResult());
			return (money > 0 ? money : cost.getCount() + " " + BalanceTest.path(cost)) + " -> " + (earned > 0 ? earned : offer.getResult().getCount() + " " + BalanceTest.path(offer.getResult()));
		}).toList();
		expect(test, now.equals(wanted), what + ": " + now);
	}

	private static CompoundTag save(final GameTestHelper test, final Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	static <T extends Entity> T load(final GameTestHelper test, final T entity, final CompoundTag tag) {
		entity.load(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), tag));
		return entity;
	}

	static <T extends Entity> T load(final GameTestHelper test, final T entity, final String offers) {
		try {
			return load(test, entity, save(test, entity).merge(TagParser.parseCompoundFully(offers)));
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException(e);
		}
	}
}
