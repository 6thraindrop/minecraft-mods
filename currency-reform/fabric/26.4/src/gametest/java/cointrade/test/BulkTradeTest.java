package cointrade.test;

import static cointrade.test.CoinRulesTest.buyBread;
import static cointrade.test.CoinRulesTest.count;
import static cointrade.test.CoinRulesTest.expect;
import static cointrade.test.CoinRulesTest.fill;
import static cointrade.test.CoinRulesTest.player;
import static cointrade.test.CoinRulesTest.select;
import static cointrade.test.CoinRulesTest.trade;

import cointrade.BulkTrade;
import cointrade.BulkTradePayload;
import cointrade.Coin;
import cointrade.CoinVillageTrade;
import cointrade.Exchange;
import cointrade.Purse;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** 대량 거래가 재료, 재고, 빈칸에서 정확히 멈추고 손으로 한 거래와 같은 결과를 내는지 확인한다. */
public class BulkTradeTest {
	private static final int ALL = Integer.MAX_VALUE;

	@GameTest
	public void stopsWhenMaterialsRunOut(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		inventory.add(new ItemStack(Items.WHEAT, 210));
		MerchantOffer offer = sell(Items.WHEAT, 20, 16);
		MerchantMenu menu = trade(test, player, offer);
		int traded = BulkTrade.run(player, menu, 0, ALL);
		expect(test, traded == 10 && offer.getUses() == 10, "밀 210개로 10번 팔아야 한다: " + traded);
		expect(test, Purse.walletBalance(inventory) == 100 && count(inventory, Items.WHEAT) == 10, "은화 10개를 받고 밀 10개가 남아야 한다");
		expect(test, menu.getSlot(0).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(), "거래 칸이 비어야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void stopsWhenSoldOut(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 100_000);
		MerchantOffer offer = buyBread(20);
		MerchantMenu menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 16 && offer.isOutOfStock(), "재고 16개를 모두 사야 한다: " + offer.getUses());
		expect(test, count(inventory, Items.BREAD) == 16 && Purse.walletBalance(inventory) == 100_000 - 16 * 200, "값을 정확히 내야 한다");
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 0, "품절이면 거래하지 않아야 한다");
		finish(test, menu, player);
		expect(test, Purse.walletBalance(inventory) == 100_000 - 16 * 200, "품절된 거래를 눌러도 돈이 그대로여야 한다");
		test.succeed();
	}

	@GameTest
	public void stopsWhenInventoryIsFull(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 10_000);
		inventory.add(new ItemStack(Items.BREAD, 61));
		fill(inventory, Items.DIRT);
		MerchantOffer offer = buyBread(1);
		MerchantMenu menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 3, "빵 3개 자리만 있으면 3번만 사야 한다: " + offer.getUses());
		expect(test, Purse.walletBalance(inventory) == 10_000 - 30, "사지 않은 만큼은 돌려받아야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void leftoverMaterialKeepsItsPlace(final GameTestHelper test) {
		// 지갑 없이 꽉 찬 인벤토리에서 밀 64개를 판다. 은화가 밀의 자리를 차지하면 남은 밀 4개가 갈 곳이 없다
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(Items.WHEAT, 64));
		fill(inventory, Items.DIRT);
		MerchantOffer offer = sell(Items.WHEAT, 20, 16);
		MerchantMenu menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 0, "남은 밀을 돌려받을 자리가 없으면 거래하지 않아야 한다");
		finish(test, menu, player);
		expect(test, count(inventory, Items.WHEAT) == 64 && Purse.total(inventory) == 0, "밀이 그대로 있어야 한다");

		inventory.setItem(5, ItemStack.EMPTY);
		menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 3 && count(inventory, Items.WHEAT) == 4, "빈칸이 하나 있으면 3번 팔고 4개가 남아야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void onceTradesOnlyOnce(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(Coin.SILVER.stack(20));
		MerchantOffer offer = buyBread(3);
		MerchantMenu menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, 1) == 1 && offer.getUses() == 1, "한 번만 거래해야 한다");
		expect(test, count(inventory, Items.BREAD) == 1 && count(inventory, Coin.SILVER.item()) == 17, "빵 1개를 받고 은화 17개가 남아야 한다");
		expect(test, menu.getSlot(0).getItem().isEmpty(), "거래 칸이 비어야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void breaksBigCoinsAsNeeded(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(Coin.GOLD.stack(3));
		inventory.add(Coin.COPPER.stack(25));
		MerchantMenu menu = trade(test, player, buyBread(4));
		int traded = BulkTrade.run(player, menu, 0, ALL);
		expect(test, traded == 8 && Purse.total(inventory) == 5, "325로 40짜리를 8번 사고 5가 남아야 한다: " + traded + ", " + Purse.total(inventory));
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void changeIsNeverDropped(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(Coin.GOLD.stack(10));
		inventory.add(new ItemStack(Items.BREAD, 1));
		inventory.add(new ItemStack(Items.EMERALD, 5));
		fill(inventory, Items.DIRT);
		MerchantMenu menu = trade(test, player, buyBread(3));
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 0, "거스름돈을 받을 자리가 없으면 사지 않아야 한다");
		expect(test, !Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, false), "거스름돈 자리가 없으면 에메랄드도 사지 않아야 한다");
		expect(test, !Exchange.run(inventory, Exchange.Action.SELL_EMERALDS, false), "동전을 받을 자리가 없으면 에메랄드를 팔지 않아야 한다");
		expect(test, Purse.total(inventory) == 1000 && count(inventory, Items.EMERALD) == 5 && count(inventory, Items.BREAD) == 1, "아무것도 바뀌지 않아야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	@GameTest
	public void onlyTheChosenOfferIsTraded(final GameTestHelper test) {
		// 첫 거래는 은화 5개라 살 수 없다. 은화 3개로 살 수 있는 둘째 거래가 대신 되면 안 된다
		ServerPlayer player = player(test);
		player.getInventory().add(Coin.SILVER.stack(4));
		MerchantOffer second = new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(Items.CAKE), 16, 1, 0.05F);
		MerchantMenu menu = trade(test, player, buyBread(5), second);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 0 && second.getUses() == 0, "고르지 않은 거래를 하면 안 된다");
		expect(test, BulkTrade.run(player, menu, 1, ALL) == 1 && count(player.getInventory(), Items.CAKE) == 1, "둘째 거래를 고르면 사야 한다");
		expect(test, BulkTrade.run(player, menu, 2, ALL) == 0 && BulkTrade.run(player, menu, -1, ALL) == 0, "없는 거래는 무시해야 한다");
		finish(test, menu, player);
		expect(test, Purse.total(player.getInventory()) == 10, "은화 1개가 남아야 한다");
		test.succeed();
	}

	@GameTest
	public void twoMaterialsAreRefilled(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 1000);
		inventory.add(new ItemStack(Items.COD, 90));
		MerchantOffer offer = new MerchantOffer(
			new ItemCost(Items.COD, 6), Optional.of(new ItemCost(Items.EMERALD)), new ItemStack(Items.COOKED_COD, 6), 16, 1, 0.05F
		);
		MerchantMenu menu = trade(test, player, offer);
		expect(test, BulkTrade.run(player, menu, 0, ALL) == 15, "대구 90개로 15번 거래해야 한다: " + offer.getUses());
		expect(test, count(inventory, Items.COOKED_COD) == 90 && count(inventory, Items.COD) == 0 && Purse.total(inventory) == 850, "은화 15개를 내야 한다");
		finish(test, menu, player);
		test.succeed();
	}

	/** 같은 거래를 손으로 한 번씩 한 것과 비교한다. */
	@GameTest
	public void countsLikeTradingByHand(final GameTestHelper test) {
		int[][] results = new int[2][];
		for (int way = 0; way < 2; way++) {
			ServerPlayer player = player(test);
			player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
			player.getInventory().add(new ItemStack(Items.WHEAT, 160));
			MerchantOffer offer = new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 2, 0.05F);
			MerchantMenu menu = trade(test, player, offer);
			Villager villager = villager(player, menu);
			if (way == 0) {
				for (int i = 0; i < 8; i++) {
					select(menu, 0);
					menu.clicked(2, 0, ContainerInput.PICKUP, player);
					Purse.deposit(player.getInventory(), menu.getCarried());
				}
			} else {
				BulkTrade.run(player, menu, 0, ALL);
			}

			offer.updateDemand();
			results[way] = new int[]{
				offer.getUses(), villager.getVillagerXp(), villager.getVillagerData().level(), offer.getDemand(),
				player.getStats().getValue(Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER)), (int)Purse.total(player.getInventory()),
				menu.getOffers().size() > 1 ? 1 : 0
			};
			finish(test, menu, player);
			villager.discard();
		}

		String both = java.util.Arrays.toString(results[0]) + " / " + java.util.Arrays.toString(results[1]);
		System.out.println("[coin-test] 손으로 / 한 번에 (횟수, 주민 경험치, 레벨, 수요, 통계, 돈, 새 거래): " + both);
		expect(test, java.util.Arrays.equals(results[0], results[1]), "손으로 거래한 것과 달라졌다: " + both);
		// 26.2까지는 거래 화면을 닫은 뒤에야 레벨이 오른다
		boolean later = results[1][2] == 1 && results[1][6] == 0;
		expect(test, results[1][0] == 8 && (later || results[1][2] == 2 && results[1][6] == 1), "거래 도중 레벨이 올라도 이어져야 한다: " + both);
		test.succeed();
	}

	@GameTest
	public void wrongRequestsAreIgnored(final GameTestHelper test) {
		ServerPlayer player = player(test);
		player.getInventory().add(Coin.SILVER.stack(64));
		MerchantOffer offer = buyBread(1);
		MerchantMenu menu = trade(test, player, offer);
		BulkTrade.handle(player, new BulkTradePayload(menu.containerId + 1, 0, true));
		expect(test, offer.getUses() == 0, "다른 화면의 번호로 온 요청은 무시해야 한다");
		BulkTrade.handle(player, new BulkTradePayload(menu.containerId, 99, true));
		expect(test, offer.getUses() == 0, "없는 거래 번호는 무시해야 한다");
		BulkTrade.handle(player, new BulkTradePayload(menu.containerId, 0, false));
		expect(test, offer.getUses() == 1, "올바른 요청은 한 번 거래해야 한다");
		Villager villager = villager(player, menu);
		villager.setPos(villager.position().add(100, 0, 0));
		BulkTrade.handle(player, new BulkTradePayload(menu.containerId, 0, true));
		expect(test, offer.getUses() == 1, "멀어진 주민과는 거래할 수 없어야 한다");
		villager.discard();
		test.succeed();
	}

	// ---- 도우미 ----

	private static MerchantOffer sell(final Item item, final int count, final int stock) {
		return new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD), stock, 0, 0.05F);
	}

	private static Villager villager(final ServerPlayer player, final MerchantMenu menu) {
		return player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(4), v -> v.getTradingPlayer() == player && v.getOffers() == menu.getOffers())
			.getFirst();
	}

	/** 화면을 닫아도 바닥에 떨어지는 것이 없어야 한다. */
	private static void finish(final GameTestHelper test, final MerchantMenu menu, final ServerPlayer player) {
		menu.removed(player);
		int dropped = player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3)).size();
		expect(test, dropped == 0, "바닥에 떨어진 아이템이 있다: " + dropped);
	}
}
