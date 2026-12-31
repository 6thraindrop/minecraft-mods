package cointrade.test;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import cointrade.Coin;
import cointrade.CoinVillageTrade;
import cointrade.Exchange;
import cointrade.ExchangePayload;
import cointrade.Purse;
import cointrade.WalletMenu;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** 동전, 지갑, 가격 바꾸기, 환전 규칙을 실제 서버에서 확인한다. */
public class CoinRulesTest {
	/** 26.2에서 이것이 있는 클래스가 바뀌어서 이름으로 찾는다. */
	static final EntityType<Villager> VILLAGER = entity("villager");
	static final EntityType<WanderingTrader> WANDERING_TRADER = entity("wandering_trader");
	private static final BlockPos SPOT = new BlockPos(2, 2, 2);

	// ---- 가격 바꾸기 ----

	@GameTest
	public void everyVanillaTradeUsesCoins(final GameTestHelper test) {
		Villager villager = test.spawnWithNoFreeWill(VILLAGER, SPOT);
		LootContext context = new LootContext.Builder(
			new LootParams.Builder(test.getLevel())
				.withParameter(LootContextParams.ORIGIN, villager.position())
				.withParameter(LootContextParams.THIS_ENTITY, villager)
				.withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
				.create(LootContextParamSets.VILLAGER_TRADE)
		).create(Optional.empty());
		List<VillagerTrade> trades = test.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).stream().toList();
		Set<VillagerTrade> made = new HashSet<>();
		// 마을 종류에 따라서만 나오는 거래가 있어 모든 종류로 만들어 본다
		for (var type : BuiltInRegistries.VILLAGER_TYPE.listElements().toList()) {
			villager.setVillagerData(villager.getVillagerData().withType(type));
			for (VillagerTrade trade : trades) {
				MerchantOffer offer = trade.getOffer(context);
				if (offer != null) {
					made.add(trade);
					List<ItemStack> stacks = List.of(offer.getCostA(), offer.getCostB(), offer.getResult());
					expect(test, stacks.stream().noneMatch(stack -> stack.is(Items.EMERALD)), "에메랄드가 남은 거래가 있다: " + stacks);
					expect(test, stacks.stream().anyMatch(stack -> Coin.of(stack) != null), "동전을 쓰지 않는 거래가 있다: " + stacks);
				}
			}
		}

		var registry = test.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE);
		List<String> missing = trades.stream().filter(trade -> !made.contains(trade)).map(trade -> registry.getKey(trade).toString()).toList();
		System.out.println("[coin-test] 만들지 못한 거래: " + missing);
		System.out.println("[coin-test] 거래 " + trades.size() + "개 가운데 " + made.size() + "개를 만들어 확인함");
		// 구조물 지도는 시험용 평지에 그 구조물이 없어서 바닐라도 만들지 않는다
		expect(test, trades.size() >= 393 && missing.stream().allMatch(name -> name.startsWith("minecraft:cartographer/") && name.endsWith("_map")),
			"확인하지 못한 거래가 있다: " + missing);
		test.succeed();
	}

	@GameTest
	public void savedAndSentOffersUseCoins(final GameTestHelper test) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, test.getLevel().registryAccess());
		// 모드를 넣기 전에 저장된 주민의 거래
		var saved = JsonParser.parseString("""
			{"buy":{"id":"minecraft:emerald","count":7},"buyB":{"id":"minecraft:book"},"sell":{"id":"minecraft:bookshelf","count":1},
			"uses":3,"maxUses":12,"demand":2,"priceMultiplier":0.05,"xp":5}""");
		MerchantOffer offer = MerchantOffer.CODEC.parse(ops, saved).getOrThrow();
		expect(test, is(offer.getBaseCostA(), Coin.SILVER.item(), 7), "저장된 가격이 은화 7개로 바뀌지 않았다: " + offer.getBaseCostA());
		expect(test, offer.getCostB().is(Items.BOOK) && offer.getUses() == 3 && offer.getDemand() == 2, "저장된 다른 값이 바뀌었다");

		MerchantOffer again = MerchantOffer.CODEC.parse(ops, MerchantOffer.CODEC.encodeStart(ops, offer).getOrThrow()).getOrThrow();
		expect(test, is(again.getBaseCostA(), Coin.SILVER.item(), 7), "다시 저장하고 읽으면 달라진다");

		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
		MerchantOffer.STREAM_CODEC.encode(buffer, offer);
		expect(test, is(MerchantOffer.STREAM_CODEC.decode(buffer).getBaseCostA(), Coin.SILVER.item(), 7), "클라이언트로 보내면 달라진다");
		test.succeed();
	}

	@GameTest
	public void discountsAndDemandStayVanilla(final GameTestHelper test) {
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 20), Optional.empty(), new ItemStack(Items.BREAD), 0, 12, 1, 0.05F, 4);
		expect(test, offer.getCostA().getCount() == 24, "수요 4, 배수 0.05면 20개가 24개여야 한다: " + offer.getCostA());
		offer.addToSpecialPriceDiff(-10);
		expect(test, offer.getCostA().getCount() == 14, "할인 10이면 14개여야 한다: " + offer.getCostA());
		offer.addToSpecialPriceDiff(-50);
		expect(test, offer.getCostA().getCount() == 1, "아무리 깎아도 1개는 내야 한다");
		test.succeed();
	}

	// ---- 돈 계산 ----

	@GameTest
	public void takingMoneyGivesChange(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.add(Coin.GOLD.stack(1));
		inventory.add(Coin.COPPER.stack(5));
		expect(test, !Purse.take(inventory, 106) && Purse.total(inventory) == 105, "모자라면 아무것도 빼지 않아야 한다");
		expect(test, Purse.take(inventory, 30) && Purse.total(inventory) == 75, "30을 내면 75가 남아야 한다: " + Purse.total(inventory));
		expect(test, count(inventory, Coin.SILVER.item()) == 7 && count(inventory, Coin.COPPER.item()) == 5, "거스름돈은 은화 7개, 동화 5개여야 한다");
		expect(test, Purse.take(inventory, 75) && Purse.total(inventory) == 0, "남김없이 낼 수 있어야 한다");

		// 여러 금액을 무작위로 내고 받아도 돈이 늘거나 줄지 않는다
		var random = test.getLevel().getRandom();
		for (int round = 0; round < 500; round++) {
			if (round == 250) {
				inventory.add(-1, new ItemStack(CoinVillageTrade.WALLET));
			}

			long before = Purse.total(inventory);
			int amount = random.nextInt(400);
			if (random.nextBoolean()) {
				Purse.give(inventory, amount);
				expect(test, Purse.total(inventory) == before + amount, "받은 돈이 다르다");
			} else {
				boolean paid = Purse.take(inventory, amount);
				expect(test, paid == before >= amount && Purse.total(inventory) == (paid ? before - amount : before), "낸 돈이 다르다");
			}
		}

		test.succeed();
	}

	@GameTest
	public void namedCoinsAreKept(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		ItemStack lucky = Coin.GOLD.stack(1);
		lucky.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("행운의 금화"));
		inventory.add(lucky);
		expect(test, count(inventory, Coin.GOLD.item()) == 1 && Purse.total(inventory) == 0, "이름 붙인 동전은 돈으로 쓰이지 않아야 한다");
		test.succeed();
	}

	// ---- 지갑 ----

	@GameTest
	public void pickedUpCoinsGoIntoWallet(final GameTestHelper test) {
		ServerPlayer player = player(test);
		pickUp(test, player, Coin.SILVER.stack(12));
		expect(test, count(player.getInventory(), Coin.SILVER.item()) == 12, "지갑이 없으면 인벤토리에 들어와야 한다");
		player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
		pickUp(test, player, Coin.SILVER.stack(5));
		expect(test, Purse.walletBalance(player.getInventory()) == 50, "주운 은화 5개가 지갑에 들어가야 한다");
		expect(test, count(player.getInventory(), Coin.SILVER.item()) == 12, "원래 있던 낱개는 그대로여야 한다");
		pickUp(test, player, new ItemStack(Items.STONE, 3));
		expect(test, count(player.getInventory(), Items.STONE) == 3, "다른 아이템은 평소처럼 들어와야 한다");
		test.succeed();
	}

	@GameTest
	public void walletGivesCoinsBack(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 1234);
		WalletMenu menu = new WalletMenu(1, inventory);
		menu.clickMenuButton(player, WalletMenu.withdrawButton(Coin.GOLD, false));
		expect(test, count(inventory, Coin.GOLD.item()) == 1 && Purse.walletBalance(inventory) == 1134, "금화 1개를 꺼내야 한다");
		menu.clickMenuButton(player, WalletMenu.withdrawButton(Coin.SILVER, true));
		expect(test, count(inventory, Coin.SILVER.item()) == 64 && Purse.walletBalance(inventory) == 494, "은화 64개를 꺼내야 한다");
		menu.clickMenuButton(player, WalletMenu.withdrawButton(Coin.GOLD, true));
		expect(test, count(inventory, Coin.GOLD.item()) == 5 && Purse.walletBalance(inventory) == 94, "있는 만큼인 금화 4개만 더 꺼내야 한다");
		expect(test, !menu.clickMenuButton(player, 6) && !menu.clickMenuButton(player, -1), "없는 버튼은 무시해야 한다");
		menu.clickMenuButton(player, WalletMenu.DEPOSIT_ALL);
		expect(test, Purse.looseCoins(inventory) == 0 && Purse.walletBalance(inventory) == 1234, "모두 넣으면 1234로 돌아와야 한다");

		fill(inventory, Items.DIRT);
		menu.clickMenuButton(player, WalletMenu.withdrawButton(Coin.COPPER, true));
		expect(test, Purse.walletBalance(inventory) == 1234 && Purse.looseCoins(inventory) == 0, "빈칸이 없으면 돈이 지갑에 남아야 한다");
		test.succeed();
	}

	@GameTest
	public void walletKeepsBalanceWhenSaved(final GameTestHelper test) {
		ItemStack wallet = new ItemStack(CoinVillageTrade.WALLET);
		ItemStack coins = Coin.GOLD.stack(3);
		expect(test, Purse.depositInto(wallet, coins) && coins.isEmpty() && Purse.balance(wallet) == 300, "금화 3개가 들어가야 한다");
		expect(test, !Purse.depositInto(wallet, new ItemStack(Items.EMERALD)), "에메랄드는 지갑에 들어가지 않아야 한다");
		var ops = RegistryOps.create(JsonOps.INSTANCE, test.getLevel().registryAccess());
		ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, wallet).getOrThrow()).getOrThrow();
		expect(test, Purse.balance(loaded) == 300, "저장하고 읽어도 300이어야 한다");
		test.succeed();
	}

	// ---- 거래 ----

	@GameTest
	public void buyingUsesWallet(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 305);
		MerchantMenu menu = trade(test, player, buyBread(3));
		select(menu, 0);
		expect(test, is(menu.getSlot(0).getItem(), Coin.SILVER.item(), 30), "지갑에서 은화 30개가 올라와야 한다: " + menu.getSlot(0).getItem());
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, count(inventory, Items.BREAD) == 10, "은화 30개로 빵을 10번 사야 한다: " + count(inventory, Items.BREAD));
		expect(test, Purse.total(inventory) == 5, "동화 5개가 남아야 한다: " + Purse.total(inventory));
		menu.removed(player);
		test.succeed();
	}

	@GameTest
	public void closingReturnsMoneyToWallet(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 1000);
		MerchantMenu menu = trade(test, player, buyBread(3), buyBread(5));
		select(menu, 0);
		expect(test, Purse.walletBalance(inventory) == 360, "은화 64개가 거래 칸에 있어야 한다");
		select(menu, 1);
		expect(test, Purse.walletBalance(inventory) == 360 && menu.getSlot(0).getItem().getCount() == 64, "다른 거래를 골라도 돈이 새지 않아야 한다");
		menu.removed(player);
		expect(test, Purse.walletBalance(inventory) == 1000 && Purse.looseCoins(inventory) == 0, "닫으면 모두 지갑으로 돌아와야 한다");
		test.succeed();
	}

	@GameTest
	public void otherCoinsAreChangedToPay(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(Coin.GOLD.stack(1));
		inventory.add(Coin.SILVER.stack(2));
		MerchantMenu menu = trade(test, player, buyBread(5));
		select(menu, 0);
		expect(test, is(menu.getSlot(0).getItem(), Coin.SILVER.item(), 5), "금화를 깨서 은화 5개를 채워야 한다: " + menu.getSlot(0).getItem());
		expect(test, count(inventory, Coin.SILVER.item()) == 7 && count(inventory, Coin.GOLD.item()) == 0, "거스름돈은 은화 7개여야 한다");
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, count(inventory, Items.BREAD) == 1 && Purse.total(inventory) == 70, "빵 1개를 사고 70이 남아야 한다");
		menu.removed(player);

		inventory.clearContent();
		inventory.add(Coin.COPPER.stack(29));
		menu = trade(test, player, buyBread(3));
		select(menu, 0);
		expect(test, menu.getSlot(2).getItem().isEmpty() && count(inventory, Coin.COPPER.item()) == 29, "29로는 30짜리를 살 수 없고 돈도 그대로여야 한다");
		menu.removed(player);
		inventory.add(Coin.COPPER.stack(1));
		menu = trade(test, player, buyBread(3));
		select(menu, 0);
		expect(test, menu.getSlot(2).getItem().is(Items.BREAD) && Purse.total(inventory) == 0, "동화 30개로 은화 3개짜리를 살 수 있어야 한다");
		menu.removed(player);
		test.succeed();
	}

	@GameTest
	public void discountedPriceIsPaid(final GameTestHelper test) {
		ServerPlayer player = player(test);
		player.getInventory().add(Coin.GOLD.stack(1));
		MerchantOffer offer = buyBread(20);
		offer.addToSpecialPriceDiff(-12);
		MerchantMenu menu = trade(test, player, offer);
		select(menu, 0);
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, count(player.getInventory(), Items.BREAD) == 1, "정가 20은 못 내도 할인된 8은 낼 수 있어야 한다");
		menu.removed(player);
		expect(test, Purse.total(player.getInventory()) == 20, "20이 남아야 한다: " + Purse.total(player.getInventory()));
		test.succeed();
	}

	@GameTest
	public void secondPriceCanBeCoins(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 10);
		inventory.add(new ItemStack(Items.COD, 6));
		MerchantOffer offer = new MerchantOffer(
			new ItemCost(Items.COD, 6), Optional.of(new ItemCost(Items.EMERALD)), new ItemStack(Items.COOKED_COD, 6), 16, 1, 0.05F
		);
		MerchantMenu menu = trade(test, player, offer);
		select(menu, 0);
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, count(inventory, Items.COOKED_COD) == 6 && Purse.total(inventory) == 0, "대구 6개와 은화 1개로 사야 한다");
		menu.removed(player);
		test.succeed();
	}

	@GameTest
	public void sellingFillsWallet(final GameTestHelper test) {
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		inventory.add(new ItemStack(Items.WHEAT, 60));
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 2, 0.05F);
		MerchantMenu menu = trade(test, player, offer);
		select(menu, 0);
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, Purse.walletBalance(inventory) == 30 && Purse.looseCoins(inventory) == 0, "밀 60개를 팔면 지갑에 은화 3개가 들어가야 한다");
		expect(test, count(inventory, Items.WHEAT) == 0 && offer.getUses() == 3, "세 번 거래한 것으로 세야 한다: " + offer.getUses());
		menu.removed(player);
		test.succeed();
	}

	@GameTest
	public void offhandWalletWorks(final GameTestHelper test) {
		ServerPlayer player = player(test);
		player.getInventory().setItem(40, new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(player.getInventory(), 30);
		MerchantMenu menu = trade(test, player, buyBread(3));
		select(menu, 0);
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, count(player.getInventory(), Items.BREAD) == 1 && Purse.total(player.getInventory()) == 0, "왼손의 지갑으로도 사야 한다");
		menu.removed(player);
		test.succeed();
	}

	// ---- 환전 ----

	@GameTest
	public void emeraldsAreWorthThirty(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.add(new ItemStack(Items.EMERALD, 10));
		expect(test, Exchange.run(inventory, Exchange.Action.SELL_EMERALDS, false), "팔 수 있어야 한다");
		expect(test, count(inventory, Items.EMERALD) == 9 && count(inventory, Coin.SILVER.item()) == 3, "1개를 팔면 은화 3개여야 한다");
		Exchange.run(inventory, Exchange.Action.SELL_EMERALDS, true);
		expect(test, count(inventory, Items.EMERALD) == 0 && Purse.total(inventory) == 300, "모두 팔면 300이어야 한다");
		expect(test, !Exchange.run(inventory, Exchange.Action.SELL_EMERALDS, true), "없으면 팔 수 없어야 한다");
		Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, false);
		expect(test, count(inventory, Items.EMERALD) == 1 && Purse.total(inventory) == 270, "1개를 사면 270이 남아야 한다");
		Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, true);
		expect(test, count(inventory, Items.EMERALD) == 10 && Purse.total(inventory) == 0, "사고팔아도 손해나 이득이 없어야 한다");
		expect(test, !Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, false), "돈이 없으면 살 수 없어야 한다");
		test.succeed();
	}

	@GameTest
	public void buyingEmeraldsNeedsRoom(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(inventory, 30_000);
		inventory.add(new ItemStack(Items.EMERALD, 60));
		fill(inventory, Items.DIRT);
		Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, true);
		expect(test, count(inventory, Items.EMERALD) == 64 && Purse.total(inventory) == 30_000 - 4 * 30, "들어갈 4개만 사야 한다: " + Purse.total(inventory));
		expect(test, !Exchange.run(inventory, Exchange.Action.BUY_EMERALDS, true), "자리가 없으면 돈을 받지 않아야 한다");
		test.succeed();
	}

	/** 받을 동전의 자리가 없으면 왼손의 에메랄드도 그대로 있어야 한다. */
	@GameTest
	public void sellingWithoutRoomKeepsOffhandEmeralds(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.setItem(40, new ItemStack(Items.EMERALD, 5));
		fill(inventory, Items.DIRT);
		expect(test, !Exchange.run(inventory, Exchange.Action.SELL_EMERALDS, true), "자리가 없으면 팔 수 없어야 한다");
		expect(test, inventory.getItem(40).is(Items.EMERALD) && inventory.getItem(40).getCount() == 5, "왼손의 에메랄드가 남아야 한다: " + inventory.getItem(40));
		test.succeed();
	}

	/** 동화 64개는 은화 6개와 동화 4개가 되어 두 칸이 든다. */
	@GameTest
	public void tidyingWithoutRoomKeepsCoins(final GameTestHelper test) {
		Inventory inventory = player(test).getInventory();
		inventory.setItem(0, Coin.COPPER.stack(64));
		fill(inventory, Items.DIRT);
		expect(test, !Exchange.run(inventory, Exchange.Action.TIDY_COINS, false), "자리가 없으면 바꾸지 않아야 한다");
		expect(test, count(inventory, Coin.COPPER.item()) == 64, "동화가 그대로 있어야 한다");
		inventory.setItem(1, ItemStack.EMPTY);
		expect(test, Exchange.run(inventory, Exchange.Action.TIDY_COINS, false), "자리가 있으면 바꾸어야 한다");
		expect(test, count(inventory, Coin.SILVER.item()) == 6 && count(inventory, Coin.COPPER.item()) == 4, "은화 6개와 동화 4개가 되어야 한다");
		test.succeed();
	}

	@GameTest
	public void spectatorsDoNotExchange(final GameTestHelper test) {
		ServerPlayer player = player(test, GameType.SPECTATOR);
		player.getInventory().add(new ItemStack(Items.EMERALD, 5));
		Villager villager = test.spawnWithNoFreeWill(VILLAGER, SPOT);
		profession(test, villager, VillagerProfession.FARMER);
		expect(test, exchangeWith(player, villager, 0) == 5, "관전 모드에서는 환전하지 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void onlyVillagersWithJobsExchange(final GameTestHelper test) {
		ServerPlayer player = player(test);
		player.getInventory().add(new ItemStack(Items.EMERALD, 5));
		Villager villager = test.spawnWithNoFreeWill(VILLAGER, SPOT);
		expect(test, exchangeWith(player, villager, 0) == 5, "직업이 없는 주민은 환전하지 않아야 한다");
		profession(test, villager, VillagerProfession.NITWIT);
		expect(test, exchangeWith(player, villager, 0) == 5, "멍청이 주민은 환전하지 않아야 한다");
		profession(test, villager, VillagerProfession.FARMER);
		int xp = villager.getVillagerXp();
		expect(test, exchangeWith(player, villager, 0) == 4, "농부는 환전해야 한다");
		expect(test, villager.getVillagerXp() == xp, "환전으로 주민 경험치가 오르지 않아야 한다");
		expect(test, exchangeWith(player, villager, 1) == 4, "다른 화면의 번호로 온 요청은 무시해야 한다");
		expect(test, exchangeWith(player, test.spawnWithNoFreeWill(WANDERING_TRADER, SPOT), 0) == 4, "떠돌이 상인은 환전하지 않아야 한다");

		villager.setTradingPlayer(player);
		player.containerMenu = new MerchantMenu(7, player.getInventory(), villager);
		villager.setPos(villager.position().add(100, 0, 0));
		Exchange.handle(player, new ExchangePayload(7, 0, false));
		expect(test, count(player.getInventory(), Items.EMERALD) == 4, "멀리 떨어진 주민과는 환전할 수 없어야 한다");
		villager.discard();
		test.succeed();
	}

	// ---- 얻는 방법 ----

	@GameTest
	public void coinsAndWalletAreCrafted(final GameTestHelper test) {
		expect(test, is(craft(test, Items.COPPER_INGOT, Items.COPPER_INGOT), Coin.COPPER.item(), 1), "구리 주괴 2개로 동화 1개를 만들어야 한다");
		expect(test, is(craft(test, Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.GOLD_BLOCK), Coin.GOLD.item(), 1), "금 블록 3개로 금화 1개를 만들어야 한다");
		expect(test, craft(test, Items.LEATHER, Items.LEATHER, Items.STRING, Items.LEATHER, Items.LEATHER).is(CoinVillageTrade.WALLET), "지갑을 만들어야 한다");
		expect(test, craft(test, Items.COPPER_INGOT, Items.IRON_INGOT).isEmpty(), "철을 섞으면 동전을 만들 수 없어야 한다");
		test.succeed();
	}

	@GameTest
	public void chestsSometimesHaveCoins(final GameTestHelper test) {
		for (ResourceKey<LootTable> chest : List.of(BuiltInLootTables.VILLAGE_PLAINS_HOUSE, BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.ABANDONED_MINESHAFT)) {
			LootParams params = new LootParams.Builder(test.getLevel())
				.withParameter(LootContextParams.ORIGIN, test.absoluteVec(Vec3.atCenterOf(SPOT)))
				.create(LootContextParamSets.CHEST);
			LootTable table = test.getLevel().getServer().reloadableRegistries().getLootTable(chest);
			int withCopper = 0;
			int withSilver = 0;
			for (long seed = 1; seed <= 1000; seed++) {
				List<ItemStack> loot = table.getRandomItems(params, seed);
				withCopper += loot.stream().anyMatch(stack -> stack.is(Coin.COPPER.item())) ? 1 : 0;
				withSilver += loot.stream().anyMatch(stack -> stack.is(Coin.SILVER.item())) ? 1 : 0;
			}

			System.out.println("[coin-test] " + chest.identifier() + " 1000개: 동화 " + withCopper + ", 은화 " + withSilver);
			expect(test, withCopper > 250 && withCopper < 420 && withSilver > 30 && withSilver < 110, "동전이 나오는 비율이 다르다: " + withCopper + ", " + withSilver);
		}

		test.succeed();
	}

	// ---- 도우미 ----

	@SuppressWarnings("unchecked")
	private static <T extends Entity> EntityType<T> entity(final String name) {
		return (EntityType<T>)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
	}

	static ServerPlayer player(final GameTestHelper test) {
		return player(test, GameType.SURVIVAL);
	}

	static ServerPlayer player(final GameTestHelper test, final GameType mode) {
		var server = test.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, test.getLevel(), new GameProfile(UUID.randomUUID(), "test-player"), ClientInformation.createDefault());
		// 보내는 패킷을 받아 두기만 하는 연결
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(player.getGameProfile(), false);
		player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player, cookie);
		player.setGameMode(mode);
		player.setPos(test.absoluteVec(Vec3.atCenterOf(SPOT)));
		return player;
	}

	static MerchantOffer buyBread(final int emeralds) {
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(Items.BREAD), 16, 1, 0.05F);
	}

	static MerchantMenu trade(final GameTestHelper test, final ServerPlayer player, final MerchantOffer... trades) {
		Villager villager = test.spawnWithNoFreeWill(VILLAGER, SPOT);
		profession(test, villager, VillagerProfession.FARMER);
		MerchantOffers offers = villager.getOffers();
		offers.clear();
		offers.addAll(Arrays.asList(trades));
		villager.setTradingPlayer(player);
		MerchantMenu menu = new MerchantMenu(1, player.getInventory(), villager);
		player.containerMenu = menu;
		return menu;
	}

	/** 서버가 거래 선택 패킷을 받았을 때 하는 일. */
	static void select(final MerchantMenu menu, final int index) {
		menu.setSelectionHint(index);
		menu.tryMoveItems(index);
	}

	static int exchangeWith(final ServerPlayer player, final AbstractVillager trader, final int wrongId) {
		trader.setTradingPlayer(player);
		player.containerMenu = new MerchantMenu(5, player.getInventory(), trader);
		Exchange.handle(player, new ExchangePayload(5 + wrongId, Exchange.Action.SELL_EMERALDS.ordinal(), false));
		return count(player.getInventory(), Items.EMERALD);
	}

	static void profession(final GameTestHelper test, final Villager villager, final ResourceKey<VillagerProfession> profession) {
		villager.setVillagerData(villager.getVillagerData().withProfession(test.getLevel().registryAccess(), profession));
	}

	static void pickUp(final GameTestHelper test, final ServerPlayer player, final ItemStack stack) {
		ItemEntity entity = new ItemEntity(test.getLevel(), player.getX(), player.getY(), player.getZ(), stack);
		entity.setNoPickUpDelay();
		entity.playerTouch(player);
		expect(test, entity.isRemoved(), "떨어진 아이템을 주워야 한다");
	}

	static ItemStack craft(final GameTestHelper test, final ItemLike... items) {
		List<ItemStack> grid = new java.util.ArrayList<>(Arrays.stream(items).map(ItemStack::new).toList());
		while (grid.size() < 9) {
			grid.add(ItemStack.EMPTY);
		}

		CraftingInput input = CraftingInput.of(3, 3, grid);
		return test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel())
			.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	static void fill(final Inventory inventory, final Item item) {
		for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
			if (inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, new ItemStack(item, 64));
			}
		}
	}

	static int count(final Inventory inventory, final Item item) {
		return inventory.countItem(item);
	}

	static boolean is(final ItemStack stack, final Item item, final int count) {
		return stack.is(item) && stack.getCount() == count;
	}

	static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
