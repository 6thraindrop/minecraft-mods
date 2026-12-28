package cointrade.test;

import static cointrade.test.CoinRulesTest.count;
import static cointrade.test.CoinRulesTest.craft;
import static cointrade.test.CoinRulesTest.expect;
import static cointrade.test.CoinRulesTest.player;

import cointrade.Coin;
import cointrade.CoinVillageTrade;
import cointrade.Purse;
import cointrade.balance.Balance;
import cointrade.together.CoinMoney;
import grindset.auto.AutoTraderBlockEntity;
import grindset.auto.AutoTraderContent;
import grindset.auto.AutoTraderMenu;
import grindset.auto.Status;
import grindset.money.Money;
import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryContent;
import grindset.registry.RegistryTrade;
import grindset.registry.RegistryTradePayload;
import grindset.registry.Seller;
import grindset.registry.TradeRow;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** Grindset Villager의 등록소와 자동 거래기가 동전을 쓰는지 확인한다. {@code gradlew runGameTest -Ptogether}로만 돈다. */
public class TogetherTest {
	private static final BlockPos REGISTRY = new BlockPos(4, 2, 4);
	private static final BlockPos TRADER = new BlockPos(5, 2, 4);

	@GameTest
	public void coinsReplaceEmeraldsInRecipes(final GameTestHelper test) {
		expect(test, Money.get() instanceof CoinMoney, "동전을 돈으로 써야 한다: " + Money.get());
		var gold = Coin.GOLD.item();
		expect(test, craft(test, Items.PAPER, Coin.SILVER.item()).is(RegistryContent.CARD), "은화로 등록증을 만들어야 한다");
		expect(test, craft(test, Items.PAPER, Items.EMERALD).isEmpty(), "에메랄드로는 만들 수 없어야 한다");
		ItemStack trader = craft(test, gold, Items.EMERALD, gold, Items.HOPPER, Items.CHEST, Items.HOPPER, gold, Items.AIR, gold);
		expect(test, trader.is(AutoTraderContent.BLOCK.asItem()), "금화로 자동 거래기를 만들어야 한다: " + trader);
		test.succeed();
	}

	@GameTest
	public void registryPaysFromWallet(final GameTestHelper test) {
		Villager villager = BalanceTest.armorer(test, new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(Items.BREAD), 6, 0, 0.05F));
		GlobalPos registry = register(test, Job.ARMORER, villager);
		ServerPlayer player = player(test);
		player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(player.getInventory(), 1000);
		int traded = RegistryTrade.trade(test.getLevel(), registry, player, new RegistryTradePayload(0, villager.getUUID(), 0, true, true, 30));
		expect(test, traded == 6 && count(player.getInventory(), Items.BREAD) == 6, "지갑의 돈으로 품절될 때까지 사야 한다: " + traded);
		expect(test, Purse.walletBalance(player.getInventory()) == 1000 - 180 && Purse.looseCoins(player.getInventory()) == 0,
			"거스름돈은 지갑에 있어야 한다: " + Purse.walletBalance(player.getInventory()));
		clean(test, registry, villager);
	}

	@GameTest
	public void registryComparesGoldAndSilver(final GameTestHelper test) {
		// 은화 55개가 금화 8개보다 싸다
		Villager gold = BalanceTest.armorer(test, BalanceTest.strong(16, 0.2F));
		Villager silver = BalanceTest.armorer(test, BalanceTest.strong(11, 0.2F));
		GlobalPos registry = register(test, Job.ARMORER, gold, silver);
		ServerPlayer player = player(test);
		Purse.give(player.getInventory(), 10000);
		List<Seller> sellers = RegistryTrade.view(test.getLevel(), registry, player);
		List<TradeRow> rows = TradeRow.merge(sellers);
		expect(test, rows.size() == 1 && rows.getFirst().parts().size() == 2, "같은 물건은 동전이 달라도 한 줄이어야 한다: " + rows.size());
		expect(test, rows.getFirst().best().villager().equals(silver.getUUID()), "금액이 적은 쪽이 먼저여야 한다");
		RegistryTradePayload all = new RegistryTradePayload(0, silver.getUUID(), 0, true, true, 550);
		RegistryTradePayload stale = new RegistryTradePayload(0, silver.getUUID(), 0, true, true, 549);
		expect(test, RegistryTrade.trade(test.getLevel(), registry, player, stale) == 0, "보던 값보다 비싸면 사지 않아야 한다");
		expect(test, RegistryTrade.trade(test.getLevel(), registry, player, all) == 6, "두 주민에게서 세 번씩 사야 한다");
		expect(test, Purse.total(player.getInventory()) == 10000 - 3 * 550 - 3 * 800, "낸 돈이 맞아야 한다: " + Purse.total(player.getInventory()));
		clean(test, registry, gold, silver);
	}

	/** 값이 금화여도 잔액으로 내고, 은화로 받는 주민과 견주어 싼 쪽부터 산다. */
	@GameTest(maxTicks = 100)
	public void autoTraderPaysGoldPrices(final GameTestHelper test) {
		MerchantOffer gold = Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, 16), new ItemStack(Items.DIAMOND_SWORD), 1, 0, 0.2F));
		MerchantOffer silver = Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, 11), new ItemStack(Items.DIAMOND_SWORD), 1, 0, 0.2F));
		Villager expensive = BalanceTest.armorer(test, gold);
		Villager cheap = BalanceTest.armorer(test, silver);
		GlobalPos registry = register(test, Job.ARMORER, expensive, cheap);
		AutoTraderBlockEntity trader = trader(test);
		trader.select(gold);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, Coin.GOLD.stack(13));
		test.runAtTickTime(60, () -> {
			expect(test, silver.getUses() == 1 && gold.getUses() == 0, "은화 55개짜리를 먼저 사야 한다: " + silver.getUses() + ", " + gold.getUses());
			expect(test, trader.balance() == 750 && trader.status() == Status.NO_MONEY, "금화 8개에 1개가 모자라 멈춰야 한다: " + trader.balance() + " " + trader.status());
			trader.setItem(AutoTraderBlockEntity.MONEY_IN, Coin.GOLD.stack(1));
		});
		test.runAtTickTime(90, () -> {
			expect(test, gold.getUses() == 1 && trader.balance() == 50, "금화 8개로 사야 한다: " + gold.getUses() + ", " + trader.balance());
			clean(test, registry, expensive, cheap);
		});
	}

	@GameTest
	public void autoTraderGivesEveryCoin(final GameTestHelper test) {
		AutoTraderBlockEntity trader = trader(test);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, Coin.GOLD.stack(3));
		ServerPlayer player = player(test);
		AutoTraderMenu menu = (AutoTraderMenu)trader.createMenu(4, player.getInventory(), player);
		player.containerMenu = menu;
		menu.clickMenuButton(player, AutoTraderMenu.withdrawButton(2, false));
		menu.clickMenuButton(player, AutoTraderMenu.withdrawButton(1, true));
		expect(test, count(player.getInventory(), Coin.COPPER.item()) == 1 && count(player.getInventory(), Coin.SILVER.item()) == 29 && trader.balance() == 9,
			"고른 동전으로 꺼내야 한다: " + trader.balance());
		player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
		menu.clickMenuButton(player, AutoTraderMenu.WITHDRAW_ALL);
		expect(test, trader.balance() == 0 && Purse.walletBalance(player.getInventory()) == 9, "지갑이 있으면 지갑으로 꺼내야 한다");
		test.setBlock(TRADER, Blocks.AIR);
		test.succeed();
	}

	/** 고친 값이 나오기 전에 고른 거래를 저장해 둔 자동 거래기. */
	@GameTest(maxTicks = 100)
	public void savedAutoTraderKeepsWorking(final GameTestHelper test) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		CoinRulesTest.profession(test, villager, VillagerProfession.FLETCHER);
		ExistingVillagerTest.load(test, villager, ExistingVillagerTest.VANILLA_OFFERS);
		GlobalPos registry = register(test, Job.FLETCHER, villager);
		AutoTraderBlockEntity trader = trader(test);
		trader.select(new MerchantOffer(new ItemCost(Items.STICK, 32), new ItemStack(Items.EMERALD), 16, 0, 0.05F));
		CompoundTag saved = trader.saveWithoutMetadata(test.getLevel().registryAccess());
		trader.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, test.getLevel().registryAccess(), saved));
		trader.setItem(0, new ItemStack(Items.STICK, 64));
		trader.setItem(1, new ItemStack(Items.STICK, 64));
		test.runAtTickTime(60, () -> {
			int uses = villager.getOffers().getFirst().getUses();
			expect(test, trader.getItem(0).isEmpty() && uses > 2, "불러온 자동 거래기가 계속 팔아야 한다: " + trader.status() + ", " + uses);
			expect(test, Purse.value(trader.trade().getResult()) == 3, "거래기에 저장된 거래도 새 값이어야 한다: " + trader.trade().getResult());
			trader.clearContent();
			clean(test, registry, villager);
		});
	}

	/** 동전 모드 없이 쓰던 자동 거래기에 에메랄드가 남아 있던 경우. */
	@GameTest
	public void emeraldBalanceBecomesCoins(final GameTestHelper test) {
		AutoTraderBlockEntity trader = trader(test);
		var registries = test.getLevel().registryAccess();
		CompoundTag saved = trader.saveWithoutMetadata(registries);
		saved.putLong("Money", 7);
		saved.putInt("PerEmerald", 1);
		trader.setItem(AutoTraderBlockEntity.MONEY_OUT, new ItemStack(Items.EMERALD, 4));
		saved.put("Items", trader.saveWithoutMetadata(registries).get("Items"));
		trader.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
		expect(test, trader.balance() == 110, "에메랄드 11개는 은화 11개가 되어야 한다: " + trader.balance());
		trader.clearContent();
		test.setBlock(TRADER, Blocks.AIR);
		test.succeed();
	}

	// ---- 도우미 ----

	private static GlobalPos register(final GameTestHelper test, final Job job, final Villager... villagers) {
		test.setBlock(REGISTRY, RegistryContent.BLOCKS.get(job));
		GlobalPos registry = GlobalPos.of(test.getLevel().dimension(), test.absolutePos(REGISTRY));
		for (Villager villager : villagers) {
			CardItem.Result result = CardItem.toggle(test.getLevel(), registry, villager);
			expect(test, result == CardItem.Result.ADDED, "등록되어야 한다: " + result);
		}

		return registry;
	}

	private static AutoTraderBlockEntity trader(final GameTestHelper test) {
		test.setBlock(TRADER, AutoTraderContent.BLOCK);
		return (AutoTraderBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER));
	}

	private static void clean(final GameTestHelper test, final GlobalPos registry, final Villager... villagers) {
		RegistryBook.get(test.getLevel().getServer()).removeAll(registry);
		for (Villager villager : villagers) {
			villager.discard();
		}

		test.setBlock(TRADER, Blocks.AIR);
		test.setBlock(REGISTRY, Blocks.AIR);
		test.succeed();
	}
}
