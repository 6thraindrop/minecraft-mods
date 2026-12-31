package cointrade.test;

import cointrade.balance.TradeRules;
import cointrade.Coin;
import cointrade.Purse;
import cointrade.client.WalletScreen;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** 실제 게임을 켜서 마우스로 거래, 환전, 지갑을 써 보고 서버와 클라이언트의 돈이 같은지 확인한다. */
public class TradeScreenTest implements FabricClientGameTest {
	private static final int TRADE_WIDTH = 276;
	private static final int TRADE_HEIGHT = 166;
	private static final int WALLET_WIDTH = 176;
	private static final int WALLET_HEIGHT = 168;
	private ClientGameTestContext context;
	private TestServerContext server;
	private final java.util.List<String> failures = new java.util.ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
		// 게임이 켜지는 도중에 모두 다시 읽으면 게임이 멈출 수 있다
		context.waitFor(client -> TestGame.overlay(client) == null);
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> TestGame.overlay(client) == null);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.server = world.getServer();
			this.command("gamemode survival @a");
			this.command("gamerule minecraft:spawn_mobs false");
			this.command("time set day");
			this.command("tp @a 0 -60 0");
			// 모드를 넣기 전에 저장된 주민처럼 에메랄드 거래를 가진 농부
			this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:farmer\",level:2},Offers:{Recipes:["
				+ "{buy:{id:\"minecraft:wheat\",count:40},sell:{id:\"minecraft:emerald\",count:2},maxUses:16,xp:0,priceMultiplier:0.05f},"
				+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:bread\",count:6},maxUses:16,xp:0,priceMultiplier:0.05f},"
				+ "{buy:{id:\"minecraft:emerald\",count:20},specialPrice:0,sell:{id:\"minecraft:cake\",count:1},maxUses:12,xp:0,priceMultiplier:0.05f}]}}");
			// 화면을 시험하는 값이 가치표에 따라 달라지지 않게 원래 값으로 둔다
			this.command("gamerule currency_reform:balanced_trades false");
			this.section("환전", this::testWithoutWallet);
			this.section("왼손과 꽉 찬 가방", this::testOffhandAndFullInventory);
			this.section("지갑으로 거래", this::testWithWallet);
			this.section("단축키", this::testShortcuts);
			this.section("지갑", this::testWalletScreen);
			this.section("영어 화면", this::showEnglishScreens);
			this.command("gamerule currency_reform:balanced_trades true");
			this.section("고친 가격", this::testBalancedPrices);
			this.section("기존 주민", this::testExistingVillager);
			this.section("가치로 계산한 값", this::testItemValues);
			this.section("아이템", this::showItems);
			this.section("떠돌이 상인", this::testWanderingTrader);
			this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:farmer\",level:2}}");
			this.context.waitTicks(5);
			this.section("화면 크기", this::testResize);
		}

		if (!this.failures.isEmpty()) {
			throw new AssertionError("FAILED: " + this.failures);
		}
	}

	/** 한 곳이 실패해도 나머지 화면을 마저 본다. */
	private void section(final String name, final Runnable body) {
		try {
			body.run();
		} catch (RuntimeException | AssertionError failure) {
			this.failures.add(name + " - " + failure);
			System.out.println("[coin-screen-test] FAILED " + name + ": " + failure);
			this.context.takeScreenshot("failed-" + this.failures.size());
			this.context.getInput().releaseShift();
			this.context.getInput().releaseControl();
			this.context.runOnClient(client -> {
				if (TestGame.screen(client) != null) {
					TestGame.screen(client).onClose();
				}
			});
			this.context.waitTicks(5);
		}
	}

	private void language(final String code) {
		this.context.runOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			client.options.languageCode = code;
			client.reloadResourcePacks();
		});
		this.context.waitTicks(5);
		this.context.waitFor(client -> TestGame.overlay(client) == null);
	}

	/** 영어는 글자가 길어서 버튼을 넘칠 수 있다. */
	private void showEnglishScreens() {
		this.language("en_us");
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=98765L]");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.context.takeScreenshot("8b-en-trade");
		this.close();
		this.language("ko_kr");
	}

	/** 금화로 받는 값, 오른 값의 줄 긋기, 동화로 주는 값을 본다. */
	private void testBalancedPrices() {
		for (var rule : java.util.List.of(TradeRules.BALANCED_TRADES, TradeRules.DEMAND_PRICING, TradeRules.RESTOCKS_PER_DAY)) {
			String name = this.context.computeOnClient(client -> Component.translatable(rule.getDescriptionId()).getString());
			check(!name.equals(rule.getDescriptionId()), "게임 규칙 이름이 한국어로 나온다: " + name);
		}

		// 앞에서 떨어진 동전을 주우면 돈이 맞지 않는다
		this.command("kill @e[type=item]");
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=2005L]");
		this.command("give @a stick 64");
		this.command("execute as @e[type=villager] run data merge entity @s {Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:emerald\",count:16},sell:{id:\"minecraft:diamond_chestplate\",count:1},maxUses:3,uses:0,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:16},sell:{id:\"minecraft:diamond_leggings\",count:1},maxUses:3,uses:0,xp:0,demand:10,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:experience_bottle\",count:1},maxUses:12,uses:0,xp:0,priceMultiplier:0.2f},"
			+ "{buy:{id:\"minecraft:stick\",count:32},sell:{id:\"currency_reform:copper_coin\",count:3},maxUses:16,uses:0,xp:0,priceMultiplier:0.05f,\"currency_reform:no_discount\":1b}]}}");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.clickTrade(0);
		boolean gold = this.context.computeOnClient(client -> ((MerchantScreen)TestGame.screen(client)).getMenu().getSlot(0).getItem().is(Coin.GOLD.item()));
		check(gold, "지갑에서 금화가 거래 칸에 올라왔다");
		this.context.takeScreenshot("8m-gold-price");
		this.shiftClickResult();
		check(this.count(Items.DIAMOND_CHESTPLATE) == 2, "금화 8개짜리를 두 번 샀다: " + this.count(Items.DIAMOND_CHESTPLATE));
		this.clickTrade(3);
		this.shiftClickResult();
		this.close();
		this.expectMoney(405 + 6, "갑옷 두 벌을 사고 막대 64개를 동화 6개에 팔았다");

		// 게임이 스스로 만든 거래
		for (String job : java.util.List.of("armorer:5", "cleric:5", "fletcher:1", "farmer:1", "mason:4")) {
			String[] parts = job.split(":");
			this.command("kill @e[type=villager]");
			this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:" + parts[0] + "\",level:" + parts[1] + "}}");
			this.context.waitTicks(30);
			this.openTrades(CoinRulesTest.VILLAGER);
			this.context.takeScreenshot("8p-new-" + parts[0]);
			this.close();
		}
	}

	/** 모드를 넣기 전에 저장된 화살 제조인. 규칙을 끄면 바닐라 값으로 돌아가고, 켜면 다시 고친 값이 된다. */
	private void testExistingVillager() {
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=1000L]");
		this.command("kill @e[type=villager]");
		this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:fletcher\",level:2},Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:stick\",count:32},sell:{id:\"minecraft:emerald\",count:1},maxUses:16,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:redstone\",count:2},maxUses:12,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:16},sell:{id:\"minecraft:diamond_chestplate\",count:1},maxUses:3,xp:0,priceMultiplier:0.2f},"
			+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:experience_bottle\",count:1},maxUses:12,xp:0,priceMultiplier:0.2f}]}}");
		this.context.waitTicks(30);
		this.showExisting("3 6 80 10", "8q-existing-new-prices");
		this.command("gamerule currency_reform:balanced_trades false");
		this.showExisting("10 2 16 3", "8r-existing-rule-off");
		this.command("gamerule currency_reform:balanced_trades true");
		this.showExisting("3 6 80 10", "8s-existing-rule-on");
	}

	/** 은화보다 싼 값, 재료와 동화를 함께 내는 거래, 다른 모드가 더한 것 같은 거래를 화면에서 직접 해 본다. */
	private void testItemValues() {
		// 앞에서 떨어진 동전을 주우면 돈이 맞지 않는다
		this.command("kill @e[type=item]");
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=1000L]");
		this.command("give @a cod 6");
		this.command("give @a wheat 64");
		this.command("kill @e[type=villager]");
		this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:fisherman\",level:2},Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:emerald\",count:4},sell:{id:\"minecraft:chainmail_chestplate\",count:1},maxUses:1,xp:0,priceMultiplier:0.2f},"
			+ "{buy:{id:\"minecraft:cod\",count:6},buyB:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:cooked_cod\",count:6},maxUses:16,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:wheat\",count:64},sell:{id:\"minecraft:emerald\",count:3},maxUses:16,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:iron_ingot\",count:4},maxUses:1,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:1},sell:{id:\"minecraft:cake\",count:1},maxUses:1,xp:0,priceMultiplier:0.05f}]}}");
		this.context.waitTicks(30);
		this.openTrades(CoinRulesTest.VILLAGER);
		this.context.takeScreenshot("8t-item-values");
		this.clickTrade(0);
		this.context.takeScreenshot("8u-copper-price");
		this.shiftClickResult();
		check(this.count(Items.CHAINMAIL_CHESTPLATE) == 1, "사슬 흉갑을 동화 45개에 샀다");
		this.clickTrade(1);
		this.context.takeScreenshot("8v-cook-price");
		this.shiftClickResult();
		check(this.count(Items.COOKED_COD) == 6, "대구 6마리를 동화 3개에 구웠다");
		this.clickTrade(2);
		this.shiftClickResult();
		this.clickTrade(3);
		this.shiftClickResult();
		check(this.count(Items.IRON_INGOT) == 4, "철 주괴 4개를 동화 8개에 샀다");
		this.clickTrade(4);
		this.shiftClickResult();
		check(this.count(Items.CAKE) == 1, "케이크를 동화 5개에 샀다");
		this.close();
		// 남은 밀은 창을 닫아야 거래 칸에서 가방으로 돌아온다
		check(this.count(Items.WHEAT) == 4, "밀 60개를 동화 25개에 팔았다: " + this.count(Items.WHEAT));
		this.expectMoney(1000 - 45 - 3 + 25 - 8 - 5, "동화로 셈한 거래 다섯 번");
	}

	/** 화면에 보이는 막대 값(동화), 레드스톤 개수, 흉갑과 경험치 병 값(은화)을 견준다. */
	private void showExisting(final String wanted, final String shot) {
		this.openTrades(CoinRulesTest.VILLAGER);
		String shown = this.context.computeOnClient(client -> {
			var offers = ((MerchantScreen)TestGame.screen(client)).getMenu().getOffers();
			return Purse.value(offers.get(0).getResult()) + " " + offers.get(1).getResult().getCount() + " "
				+ Purse.value(offers.get(2).getCostA()) / 10 + " " + Purse.value(offers.get(3).getCostA()) / 10;
		});
		this.context.takeScreenshot(shot);
		this.close();
		check(shown.equals(wanted), "기존 주민의 거래 값 " + wanted + ": " + shown);
	}

	private void showItems() {
		this.command("clear @a");
		this.command("give @a currency_reform:gold_coin 3");
		this.command("give @a currency_reform:silver_coin 3");
		this.command("give @a currency_reform:copper_coin 3");
		this.command("give @a currency_reform:wallet");
		this.context.runOnClient(client -> TestGame.setScreen(client, new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		this.context.waitTicks(5);
		this.context.takeScreenshot("8g-items");
		this.close();
	}

	private void testWithoutWallet() {
		this.command("give @a emerald 5");
		this.command("give @a wheat 40");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.context.takeScreenshot("1-trade-screen");
		this.press("에메랄드 팔기", false);
		this.expectMoney(30, "에메랄드 1개를 팔면 30");
		this.press("에메랄드 팔기", true);
		this.expectMoney(150, "Shift로 모두 팔면 150");
		check(this.count(Items.EMERALD) == 0, "에메랄드를 모두 팔았다");

		this.clickTrade(0);
		this.shiftClickResult();
		this.expectMoney(170, "밀 40개를 팔면 은화 2개");
		check(this.count(Items.WHEAT) == 0, "밀을 모두 팔았다");
		this.clickTrade(1);
		this.context.takeScreenshot("2-buying-bread");
		this.shiftClickResult();
		// 은화 7개는 두 번 살 돈이고, 금화는 꼭 필요할 때만 깬다
		check(this.count(Items.BREAD) == 12, "은화 7개로 빵을 두 번 샀다: " + this.count(Items.BREAD));
		this.clickTrade(1);
		this.shiftClickResult();
		check(this.count(Items.BREAD) == 18, "금화를 깨서 한 번 더 샀다: " + this.count(Items.BREAD));
		this.close();
		this.expectMoney(80, "빵 세 번에 은화 9개를 썼다");
	}

	/** 왼손은 거래 화면에 보이지 않는 칸이라, 바뀌면 따로 알려 주어야 클라이언트도 안다. */
	private void testOffhandAndFullInventory() {
		this.command("clear @a");
		this.command("kill @e[type=item]");
		this.command("item replace entity @a weapon.offhand with emerald 5");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.press("에메랄드 팔기", false);
		check(this.count(Items.EMERALD) == 4, "왼손의 에메랄드를 1개 팔았다: " + this.count(Items.EMERALD));
		this.expectMoney(30, "왼손의 에메랄드 1개를 팔면 30");
		this.fillInventory(ItemStack.EMPTY);
		this.press("에메랄드 팔기", true);
		check(this.count(Items.EMERALD) == 4, "자리가 없으면 왼손의 에메랄드가 그대로다");
		this.context.takeScreenshot("2b-full-inventory");
		this.fillInventory(cointrade.Coin.COPPER.stack(64));
		this.press("동전 정리", false);
		check(this.count(cointrade.Coin.COPPER.item()) == 64, "자리가 없으면 동화 64개가 그대로다");
		long dropped = this.server.computeOnServer(s -> (long)player(s).level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(player(s).blockPosition()).inflate(8)).size());
		check(dropped == 0, "바닥에 떨어진 것이 없다: " + dropped);
		this.close();
		this.command("clear @a");
	}

	/** 첫 칸에는 {@code first}를, 나머지 칸에는 흙을 채운다. */
	private void fillInventory(final ItemStack first) {
		this.server.runOnServer(s -> {
			Inventory inventory = player(s).getInventory();
			for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
				inventory.setItem(slot, slot == 0 && !first.isEmpty() ? first.copy() : new ItemStack(Items.DIRT, 64));
			}
		});
		this.context.waitTicks(5);
	}

	private void testWithWallet() {
		this.command("clear @a");
		this.command("give @a currency_reform:wallet");
		this.command("give @a currency_reform:gold_coin 12");
		this.command("give @a currency_reform:copper_coin 7");
		this.context.waitTicks(5);
		check(this.onServer(Purse::walletBalance) == 1207, "받은 동전이 지갑에 들어갔다");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.clickTrade(2);
		this.context.takeScreenshot("3-paying-from-wallet");
		this.shiftClickResult();
		check(this.count(Items.CAKE) == 3, "지갑에서 올라온 은화 64개로 케이크 3개를 샀다: " + this.count(Items.CAKE));
		this.press("에메랄드 사기", false);
		this.press("에메랄드 사기", true);
		this.context.takeScreenshot("4-bought-emeralds");
		this.close();
		check(this.onServer(Purse::looseCoins) == 0, "낱개 동전이 남지 않았다");
		check(this.onServer(Purse::total) + this.count(Items.EMERALD) * 30L == 1207 - 600, "쓴 돈과 남은 돈이 맞는다");
		check(this.count(Items.EMERALD) > 1, "에메랄드를 샀다: " + this.count(Items.EMERALD));
	}

	/** 화면 크기가 바뀌어도 버튼이 거래 화면을 따라간다. Vulkan에서는 창 크기를 바꾸면 모드와 상관없이 멈출 수 있어 GUI 크기를 바꾼다. */
	private void testResize() {
		this.openTrades(CoinRulesTest.VILLAGER);
		int before = this.context.computeOnClient(client -> TestGame.screen(client).width);
		this.context.runOnClient(client -> {
			client.options.guiScale().set(1);
			client.resizeGui();
		});
		this.context.waitTicks(5);
		int[] now = this.context.computeOnClient(client -> {
			var screen = TestGame.screen(client);
			Button button = this.button(screen, "에메랄드 팔기");
			return new int[]{screen.width, (screen.height - TRADE_HEIGHT) / 2 - button.getBottom(), (screen.width - TRADE_WIDTH) / 2 - button.getX()};
		});
		check(now[0] > before, "화면이 넓어졌다: " + before + ", " + now[0]);
		check(now[1] == 2 && now[2] == 0, "버튼이 거래 화면 바로 위에 있다: " + now[1] + ", " + now[2]);
		this.context.takeScreenshot("9b-resized");
		this.close();
	}

	private void testShortcuts() {
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=900L]");
		this.command("execute as @e[type=villager] run data merge entity @s {Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:bread\",count:1},maxUses:16,xp:0,priceMultiplier:0.05f}]}}");
		this.openTrades(CoinRulesTest.VILLAGER);
		this.context.getInput().holdControl();
		this.clickTrade(0);
		this.context.getInput().releaseControl();
		check(this.count(Items.BREAD) == 1, "Ctrl+클릭은 한 번만 거래한다: " + this.count(Items.BREAD));
		this.clickTrade(0);
		this.context.getInput().pressKey(TestGame.input("key.keyboard.space"));
		this.context.waitTicks(5);
		check(this.count(Items.BREAD) == 16, "Space는 고른 거래를 품절될 때까지 한다: " + this.count(Items.BREAD));
		this.expectMoney(900 - 480, "빵 16개 값을 냈다");
		boolean soldOut = this.context.computeOnClient(client -> ((MerchantScreen)TestGame.screen(client)).getMenu().getOffers().getFirst().isOutOfStock());
		check(soldOut, "화면에도 품절로 보인다");
		this.context.takeScreenshot("5b-shortcuts");
		this.close();
	}

	private void testWalletScreen() {
		this.command("clear @a");
		this.command("give @a currency_reform:wallet[currency_reform:balance=1234L]");
		this.server.runOnServer(s -> player(s).getInventory().setSelectedSlot(0));
		this.context.waitTicks(5);
		this.server.runOnServer(s -> player(s).gameMode.useItem(player(s), player(s).level(), player(s).getMainHandItem(), InteractionHand.MAIN_HAND));
		this.context.waitForScreen(WalletScreen.class);
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-wallet");
		// 금화 1개, 은화 64개, 동화 1개
		this.click(WALLET_WIDTH, WALLET_HEIGHT, 113, 26, false);
		this.click(WALLET_WIDTH, WALLET_HEIGHT, 148, 44, false);
		this.click(WALLET_WIDTH, WALLET_HEIGHT, 113, 62, false);
		check(this.count(Coin.GOLD.item()) == 1 && this.count(Coin.SILVER.item()) == 64 && this.count(Coin.COPPER.item()) == 1, "세 가지 동전을 꺼냈다");
		check(this.onServer(Purse::walletBalance) == 1234 - 741, "꺼낸 만큼 줄었다");
		this.context.takeScreenshot("7-withdrawn");
		// 은화 묶음을 집어서 지갑에 직접 넣는다
		int[] coins = this.slotOf(stack -> stack.is(Coin.SILVER.item()));
		int[] wallet = this.slotOf(stack -> stack.is(cointrade.CoinVillageTrade.WALLET));
		this.click(WALLET_WIDTH, WALLET_HEIGHT, coins[0], coins[1], false);
		this.click(WALLET_WIDTH, WALLET_HEIGHT, wallet[0], wallet[1], false);
		check(this.count(Coin.SILVER.item()) == 0 && this.onServer(Purse::walletBalance) == 1234 - 101, "은화 묶음을 지갑에 눌러 넣었다");
		this.context.takeScreenshot("8-wallet-tooltip");
		this.click(WALLET_WIDTH, WALLET_HEIGHT, 134, 9, false);
		check(this.onServer(Purse::walletBalance) == 1234 && this.onServer(Purse::looseCoins) == 0, "모두 넣기를 눌렀다");
		this.close();
	}

	private void testWanderingTrader() {
		this.command("kill @e[type=villager]");
		this.command("summon wandering_trader 0 -60 2 {NoAI:1b}");
		this.context.waitTicks(30);
		this.openTrades(CoinRulesTest.WANDERING_TRADER);
		boolean shown = this.context.computeOnClient(client -> TestGame.isVisible(this.button(TestGame.screen(client), "에메랄드 팔기")));
		check(!shown, "떠돌이 상인 화면에는 환전 버튼이 없다");
		boolean emerald = this.context.computeOnClient(client -> ((MerchantScreen)TestGame.screen(client)).getMenu().getOffers().stream()
			.anyMatch(offer -> offer.getCostA().is(Items.EMERALD) || offer.getCostB().is(Items.EMERALD) || offer.getResult().is(Items.EMERALD)));
		check(!emerald, "떠돌이 상인도 동전을 쓴다");
		this.context.takeScreenshot("9-wandering-trader");
		this.close();
	}

	// ---- 도우미 ----

	private void openTrades(final net.minecraft.world.entity.EntityType<? extends AbstractVillager> type) {
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			AbstractVillager trader = player.level().getEntitiesOfClass(AbstractVillager.class, new AABB(player.blockPosition()).inflate(5), e -> e.getType() == type).getFirst();
			trader.interact(player, InteractionHand.MAIN_HAND, trader.position());
		});
		this.context.waitForScreen(MerchantScreen.class);
		this.context.waitTicks(5);
	}

	private void clickTrade(final int row) {
		this.click(TRADE_WIDTH, TRADE_HEIGHT, 45, 28 + row * 20, false);
	}

	private void shiftClickResult() {
		this.click(TRADE_WIDTH, TRADE_HEIGHT, 228, 45, true);
	}

	private void press(final String label, final boolean shift) {
		int[] at = this.context.computeOnClient(client -> {
			Button button = this.button(TestGame.screen(client), label);
			return new int[]{button.getX() + 10, button.getY() + 10};
		});
		this.clickAt(at[0], at[1], shift);
	}

	private Button button(final net.minecraft.client.gui.screens.Screen screen, final String label) {
		return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
			.filter(button -> button.getMessage().equals(Component.literal(label)) || button.getMessage().getString().equals(label)).findFirst().orElseThrow();
	}

	private int[] slotOf(final Predicate<ItemStack> wanted) {
		return this.context.computeOnClient(client -> client.player.containerMenu.slots.stream()
			.filter(slot -> wanted.test(slot.getItem())).findFirst().map(slot -> new int[]{slot.x + 8, slot.y + 8}).orElseThrow());
	}

	private void click(final int width, final int height, final int x, final int y, final boolean shift) {
		int[] corner = this.context.computeOnClient(client -> new int[]{(TestGame.screen(client).width - width) / 2, (TestGame.screen(client).height - height) / 2});
		this.clickAt(corner[0] + x, corner[1] + y, shift);
	}

	private void clickAt(final int x, final int y, final boolean shift) {
		double scale = this.context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		this.context.getInput().setCursorPos(x * scale, y * scale);
		this.context.waitTick();
		if (shift) {
			// 시험 도구의 pressMouse는 Shift를 누르고 있어도 클릭에 알리지 않으므로 직접 넣는다
			this.context.getInput().holdShift();
			var click = new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(TestGame.input("key.mouse.left"), 1));
			this.context.runOnClient(client -> TestGame.screen(client).mouseClicked(click, false));
			this.context.waitTick();
			this.context.runOnClient(client -> TestGame.screen(client).mouseReleased(click));
			this.context.waitTick();
			this.context.getInput().releaseShift();
		} else {
			this.context.getInput().pressMouse(TestGame.input("key.mouse.left"));
			this.context.waitTicks(2);
		}

		this.context.waitTicks(5);
	}

	private void close() {
		this.context.getInput().pressKey(TestGame.input("key.keyboard.escape"));
		this.context.waitTicks(5);
	}

	private void expectMoney(final long money, final String what) {
		long now = this.onServer(Purse::total);
		check(now == money, what + ": " + now);
	}

	private int count(final Item item) {
		return (int)this.onServer(inventory -> inventory.countItem(item));
	}

	private interface Measure {
		long of(Inventory inventory);
	}

	/** 서버의 값. 클라이언트가 다르게 알고 있으면 실패한다. */
	private long onServer(final Measure measure) {
		long there = this.server.computeOnServer(s -> measure.of(player(s).getInventory()));
		long here = this.context.computeOnClient(client -> measure.of(client.player.getInventory()));
		check(there == here, "서버와 클라이언트가 같다: " + there + ", " + here);
		return there;
	}

	private void command(final String command) {
		this.server.runCommand(command);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("FAILED: " + what);
		}

		System.out.println("[coin-screen-test] ok: " + what);
	}
}
