package cointrade.test;

import static cointrade.test.CoinRulesTest.count;
import static cointrade.test.CoinRulesTest.expect;
import static cointrade.test.CoinRulesTest.player;

import com.mojang.serialization.JsonOps;
import cointrade.BulkTrade;
import cointrade.Coin;
import cointrade.CoinVillageTrade;
import cointrade.Exchange;
import cointrade.Purse;
import cointrade.balance.Balance;
import cointrade.balance.CoinOffer;
import cointrade.balance.TradeRules;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** 고친 거래 값, 금화로 받는 값, 게임 규칙을 확인하고, 되팔아 돈을 불릴 수 있는지 모든 거래와 조합법으로 검사한다. */
public class BalanceTest {
	/** 좀비 주민을 여러 번 치료하고 거래도 많이 했을 때의 평판과, 가장 높은 단계의 마을의 영웅. */
	private static final int BEST_REPUTATION = 150;
	private static final double BEST_HERO = 0.3 + 0.0625 * 4;

	// ---- 되팔기 ----

	private record Step(Item item, int count, double money, List<List<Item>> needs, String how) {
	}

	@GameTest
	public void nothingCanBeResoldForProfit(final GameTestHelper test) {
		Map<String, MerchantOffer> offers = offers(test, true);
		List<String> loops = loops(test, offers);
		expect(test, loops.isEmpty(), "되팔아 이득이 나는 거래: " + loops);
		// 검사가 제대로 도는지: 바닐라 값에서는 알려진 허점을 찾아야 한다
		String vanilla = loops(test, offers(test, false)).toString();
		expect(test, vanilla.contains("glass_pane") && vanilla.contains("_boat") && vanilla.contains("stick"), "바닐라의 허점을 찾아야 한다: " + vanilla);
		test.succeed();
	}

	/** 살 수 있는 모든 것을 가공해 얻는 가장 싼 값을 구하고, 사 주는 값과 견준다. 농사나 채굴로 얻는 것은 돈이 들지 않으므로 세지 않는다. */
	private static List<String> loops(final GameTestHelper test, final Map<String, MerchantOffer> offers) {
		List<Step> steps = new ArrayList<>();
		List<Step> sales = new ArrayList<>();
		offers.forEach((name, offer) -> {
			if (!name.startsWith("wandering_trader")) {
				int hero = Math.max(1, (int)Math.floor(BEST_HERO * ((CoinOffer)offer).coinTrade$vanillaCostA().getCount()));
				offer.setSpecialPriceDiff(-Mth.floor(BEST_REPUTATION * offer.getPriceMultiplier()) - hero);
			}

			ItemStack cost = offer.getCostA();
			ItemStack result = offer.getResult();
			List<List<Item>> needs = new ArrayList<>();
			addNeeds(needs, cost);
			addNeeds(needs, offer.getCostB());
			double money = Purse.value(cost) + Purse.value(offer.getCostB());
			if (Purse.value(result) > 0) {
				sales.add(new Step(null, 1, Purse.value(result) - money, needs, name));
			} else {
				steps.add(new Step(result.getItem(), result.getCount(), money, needs, name));
			}
		});
		steps.add(new Step(Items.EMERALD, 1, Exchange.EMERALD_VALUE, List.of(), "환전"));
		steps.add(new Step(Items.BOOK, 3, 0, List.of(List.of(Items.BOOKSHELF)), "책장 부수기"));
		steps.add(new Step(Items.CLAY_BALL, 4, 0, List.of(List.of(Items.CLAY)), "점토 부수기"));
		steps.add(new Step(Items.MELON_SLICE, 7, 0, List.of(List.of(Items.MELON)), "수박 부수기"));
		steps.add(new Step(Items.GLOWSTONE_DUST, 4, 0, List.of(List.of(Items.GLOWSTONE)), "발광석 부수기"));
		// 양동이는 비우고 다시 담아 팔 수 있다. 물병은 떠돌이 상인이 두 번만 사 가서 그대로 두기로 했다
		steps.add(new Step(Items.BUCKET, 1, 0, List.of(List.of(Items.COD_BUCKET, Items.TROPICAL_FISH_BUCKET, Items.PUFFERFISH_BUCKET)), "양동이 비우기"));
		for (Item filled : List.of(Items.WATER_BUCKET, Items.MILK_BUCKET, Items.LAVA_BUCKET)) {
			steps.add(new Step(filled, 1, 0, List.of(List.of(Items.BUCKET)), "양동이 채우기"));
		}

		sales.add(new Step(null, 1, Exchange.EMERALD_VALUE, List.of(List.of(Items.EMERALD)), "환전"));
		var context = SlotDisplayContext.fromLevel(test.getLevel());
		for (var holder : test.getLevel().getServer().getRecipeManager().getRecipes()) {
			PlacementInfo info = holder.value().placementInfo();
			if (info.isImpossibleToPlace()) {
				continue;
			}

			List<List<Item>> needs = new ArrayList<>();
			info.slotsToIngredientIndex().forEach((int index) -> {
				if (index != PlacementInfo.EMPTY_SLOT) {
					Ingredient ingredient = info.ingredients().get(index);
					needs.add(ingredient.items().map(Holder::value).toList());
				}
			});
			holder.value().display().stream().map(display -> display.result().resolveForFirstStack(context)).filter(stack -> !stack.isEmpty()).findFirst().ifPresent(made -> {
				if (Purse.value(made) > 0) {
					sales.add(new Step(null, 1, Purse.value(made), needs, holder.id().toString()));
				} else {
					steps.add(new Step(made.getItem(), made.getCount(), 0, needs, holder.id().toString()));
				}
			});
		}

		Map<Item, Double> cheapest = new HashMap<>();
		boolean changed = true;
		while (changed) {
			changed = false;
			for (Step step : steps) {
				double each = (step.money + cost(cheapest, step.needs)) / step.count;
				if (each < cheapest.getOrDefault(step.item, Double.POSITIVE_INFINITY) - 1.0E-6) {
					cheapest.put(step.item, each);
					changed = true;
				}
			}
		}

		return sales.stream().filter(sale -> cost(cheapest, sale.needs) < sale.money - 1.0E-6)
			.map(sale -> "%s %.1f->%.0f".formatted(sale.how, cost(cheapest, sale.needs), sale.money)).toList();
	}

	private static void addNeeds(final List<List<Item>> needs, final ItemStack cost) {
		if (!cost.isEmpty() && Purse.value(cost) == 0) {
			for (int i = 0; i < cost.getCount(); i++) {
				needs.add(List.of(cost.getItem()));
			}
		}
	}

	private static double cost(final Map<Item, Double> cheapest, final List<List<Item>> needs) {
		return needs.stream().mapToDouble(any -> any.stream().mapToDouble(item -> cheapest.getOrDefault(item, Double.POSITIVE_INFINITY)).min().orElse(Double.POSITIVE_INFINITY)).sum();
	}

	/** 게임에 있는 모든 거래. 지도는 구조물을 찾느라 오래 걸려서 뺀다. */
	private static Map<String, MerchantOffer> offers(final GameTestHelper test, final boolean balanced) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		Map<String, MerchantOffer> offers = new TreeMap<>();
		with(test, TradeRules.BALANCED_TRADES, balanced, () -> {
			for (var type : BuiltInRegistries.VILLAGER_TYPE.listElements().toList()) {
				villager.setVillagerData(villager.getVillagerData().withType(type));
				LootContext context = new LootContext.Builder(new LootParams.Builder(test.getLevel())
					.withParameter(LootContextParams.ORIGIN, villager.position())
					.withParameter(LootContextParams.THIS_ENTITY, villager)
					.withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
					.create(LootContextParamSets.VILLAGER_TRADE)).create(Optional.empty());
				for (Holder.Reference<VillagerTrade> trade : test.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).listElements().toList()) {
					String name = trade.key().identifier().getPath();
					if ((!name.endsWith("_map") || name.equals("cartographer/1/emerald_map")) && !offers.containsKey(name)) {
						MerchantOffer offer = trade.value().getOffer(context);
						if (offer != null) {
							offers.put(name, offer);
						}
					}
				}
			}

			return null;
		});
		villager.discard();
		return offers;
	}

	// ---- 고친 값 ----

	/** 사용자가 직업별로 정한 값. 돈은 동화로 적었다. */
	private static final String DECIDED = """
		farmer/1/emerald_bread: 10 -> 6 bread
		farmer/2/emerald_apple: 10 -> 8 apple
		farmer/2/emerald_pumpkin_pie: 10 -> 4 pumpkin_pie
		farmer/3/emerald_cookie: 30 -> 18 cookie
		farmer/4/emerald_cake: 5 -> 1 cake
		farmer/5/emerald_golden_carrot: 60 -> 3 golden_carrot
		fisherman/1/emerald_cod_bucket: 10 -> 1 cod_bucket
		fisherman/2/emerald_campfire: 10 -> 1 campfire
		shepherd/1/emerald_shears: 10 -> 1 shears
		shepherd/2/emerald_white_wool: 10 -> 2 white_wool
		shepherd/2/emerald_white_carpet: 10 -> 16 white_carpet
		shepherd/3/emerald_white_bed: 20 -> 1 white_bed
		shepherd/4/emerald_white_banner: 20 -> 1 white_banner
		shepherd/5/emerald_painting: 10 -> 1 painting
		fletcher/1/emerald_arrow: 10 -> 8 arrow
		fletcher/2/emerald_bow: 20 -> 1 bow
		fletcher/3/emerald_crossbow: 30 -> 1 crossbow
		librarian/1/emerald_bookshelf: 270 -> 1 bookshelf
		librarian/2/emerald_lantern: 10 -> 4 lantern
		librarian/3/emerald_glass: 10 -> 4 glass
		librarian/4/emerald_clock: 10 -> 1 clock
		librarian/4/emerald_compass: 10 -> 1 compass
		librarian/5/emerald_red_candle: 10 -> 4 red_candle
		cartographer/1/emerald_map: 20 -> 1 map
		cartographer/4/emerald_item_frame: 10 -> 1 item_frame
		cartographer/4/emerald_white_banner: 20 -> 1 white_banner
		cleric/1/emerald_redstone: 10 -> 6 redstone
		cleric/2/emerald_lapis_lazuli: 10 -> 4 lapis_lazuli
		cleric/3/emerald_glowstone: 40 -> 4 glowstone
		cleric/4/emerald_ender_pearl: 50 -> 1 ender_pearl
		cleric/5/emerald_experience_bottle: 100 -> 1 experience_bottle
		armorer/1/emerald_iron_chestplate: 90 -> 1 iron_chestplate
		armorer/3/emerald_chainmail_helmet: 25 -> 1 chainmail_helmet
		armorer/3/emerald_chainmail_chestplate: 45 -> 1 chainmail_chestplate
		armorer/2/emerald_chainmail_leggings: 35 -> 1 chainmail_leggings
		armorer/2/emerald_chainmail_boots: 20 -> 1 chainmail_boots
		armorer/3/emerald_shield: 50 -> 1 shield
		smith/2/emerald_bell: 150 -> 1 bell
		weaponsmith/1/emerald_iron_axe: 30 -> 1 iron_axe
		toolsmith/1/emerald_stone_axe: 3 -> 1 stone_axe
		toolsmith/1/emerald_stone_hoe: 3 -> 1 stone_hoe
		toolsmith/3/emerald_diamond_hoe: 100 -> 1 diamond_hoe
		butcher/1/emerald_rabbit_stew: 5 -> 1 rabbit_stew
		butcher/2/emerald_cooked_porkchop: 10 -> 5 cooked_porkchop
		butcher/2/emerald_cooked_chicken: 10 -> 8 cooked_chicken
		leatherworker/5/emerald_saddle: 60 -> 1 saddle
		mason/1/emerald_brick: 10 -> 16 brick
		mason/3/emerald_polished_andesite: 10 -> 16 polished_andesite
		mason/4/emerald_white_terracotta: 10 -> 8 white_terracotta
		mason/4/emerald_white_glazed_terracotta: 10 -> 8 white_glazed_terracotta
		mason/5/emerald_quartz_block: 10 -> 2 quartz_block
		mason/5/emerald_quartz_pillar: 10 -> 2 quartz_pillar
		wandering_trader/emerald_poppy: 10 -> 6 poppy
		wandering_trader/emerald_sugar_cane: 10 -> 6 sugar_cane
		wandering_trader/emerald_moss_block: 10 -> 6 moss_block
		wandering_trader/emerald_brown_mushroom: 10 -> 6 brown_mushroom
		wandering_trader/emerald_gunpowder: 10 -> 6 gunpowder
		wandering_trader/emerald_lily_pad: 10 -> 6 lily_pad
		wandering_trader/emerald_kelp: 30 -> 6 kelp
		wandering_trader/emerald_oak_sapling: 50 -> 3 oak_sapling
		wandering_trader/emerald_oak_log: 20 -> 8 oak_log
		wandering_trader/emerald_name_tag: 30 -> 1 name_tag""";
	/** 주민에게 파는 물건과 받는 동화. 같은 물건을 사는 주민이 여럿이면 모두 이 값이어야 한다. */
	private static final String PAYS = """
		16 sweet_berries: 5, 10 pumpkin: 5, 5 melon: 5, 28 carrot: 5, 26 potato: 5, 11 beetroot: 5, 12 wheat: 5, 12 nether_wart: 5,
		14 chicken: 5, 10 beef: 5, 7 porkchop: 5, 7 mutton: 5, 4 rabbit: 5, 6 leather: 5, 24 feather: 5, 5 ink_sac: 5,
		15 cod: 7, 13 salmon: 7, 6 tropical_fish: 10, 4 pufferfish: 10, 4 turtle_scute: 20, 10 dried_kelp_block: 5, 18 white_wool: 5, 32 rotten_flesh: 3,
		20 coal: 5, 5 iron_ingot: 5, 1 diamond: 50, 3 gold_ingot: 10, 20 quartz: 5, 16 flint: 5, 10 clay_ball: 5, 20 stone: 5, 16 andesite: 5, 16 diorite: 5, 16 granite: 5,
		32 stick: 3, 24 paper: 5, 16 glass_pane: 5, 9 glass_bottle: 5, 12 white_dye: 5, 12 purple_dye: 5, 1 oak_boat: 3, 4 book: 10, 1 writable_book: 10, 1 compass: 10,
		8 tripwire_hook: 10, 2 rabbit_foot: 10, 9 rabbit_hide: 10, 1 lava_bucket: 5, 1 water_bucket: 5, 1 milk_bucket: 5, 1 fermented_spider_eye: 30, 4 baked_potato: 10""";

	@GameTest
	public void pricesAreChangedAsPlanned(final GameTestHelper test) {
		Map<String, MerchantOffer> before = offers(test, false);
		Map<String, MerchantOffer> after = offers(test, true);
		for (var entry : before.entrySet()) {
			CoinOffer old = (CoinOffer)entry.getValue();
			expect(test, old.coinTrade$price() == 0 && !old.coinTrade$noDiscount() && old.coinTrade$vanilla() == null, "규칙을 끄면 바닐라 값이어야 한다: " + entry.getKey());
		}

		List<String> wrong = new ArrayList<>();
		for (String line : DECIDED.split("\n")) {
			String[] parts = line.split(": ");
			MerchantOffer offer = after.get(parts[0]);
			String now = offer == null ? "없음" : show(offer);
			if (!now.equals(parts[1])) {
				wrong.add(line + " 인데 " + now);
			}
		}

		Map<String, Integer> pays = new HashMap<>();
		for (String line : PAYS.replace("\n", " ").split(", +")) {
			String[] parts = line.trim().split(": ");
			pays.put(parts[0].split(" ")[1], Integer.parseInt(parts[1]));
			boolean found = after.values().stream().anyMatch(offer -> show(offer).equals(parts[0] + " -> " + parts[1]));
			if (!found) {
				wrong.add("파는 거래가 없음: " + line);
			}
		}

		Map<String, Integer> factors = Map.of("bow", 3, "crossbow", 3, "iron_sword", 2, "iron_axe", 2, "iron_shovel", 2, "iron_pickaxe", 2, "enchanted_book", 5);
		for (var entry : after.entrySet()) {
			MerchantOffer offer = entry.getValue();
			ItemStack result = offer.getResult();
			String item = path(offer.getCostA());
			if (Purse.value(result) > 0 && pays.containsKey(item) && pays.get(item) != Purse.value(result)) {
				wrong.add("주민마다 다르게 산다: " + entry.getKey() + " " + show(offer));
			}

			// 값이 마법에 따라 달라지는 물건은 배수로 확인한다
			boolean diamond = path(result).startsWith("diamond_") && !path(result).equals("diamond_hoe");
			if (diamond || result.isEnchanted() || result.is(Items.ENCHANTED_BOOK)) {
				boolean once = offer.getMaxUses() == 1;
				int factor = diamond ? 5 : once ? 1 : factors.getOrDefault(path(result), 1);
				int vanilla = ((CoinOffer)offer).coinTrade$vanillaCostA().getCount() * 10;
				int wanted = factor == 1 ? 0 : vanilla * factor;
				if (((CoinOffer)offer).coinTrade$price() != wanted) {
					wrong.add("배수가 다름: " + entry.getKey() + " " + show(offer));
				}
			}

			// 재료와 돈을 함께 내는 거래
			if (List.of("cooked_cod", "cooked_salmon", "flint").contains(path(result)) && Purse.value(offer.getCostB()) != 3) {
				wrong.add("바꾸어 주는 값: " + entry.getKey() + " " + offer.getCostB());
			}
		}

		Map<String, Integer> leather = Map.of("leather_helmet", 10, "leather_chestplate", 30, "leather_leggings", 20, "leather_boots", 10, "leather_horse_armor", 30);
		after.forEach((name, offer) -> {
			Integer price = leather.get(path(offer.getResult()));
			if (price != null && price != Purse.value(offer.getCostA())) {
				wrong.add(name + " " + show(offer));
			}
		});
		expect(test, wrong.isEmpty(), "정한 값과 다르다:\n" + String.join("\n", wrong));
		test.succeed();
	}

	private static String show(final MerchantOffer offer) {
		long money = Purse.value(offer.getCostA());
		long earned = Purse.value(offer.getResult());
		return (money > 0 ? money : offer.getCostA().getCount() + " " + path(offer.getCostA())) + " -> " + (earned > 0 ? earned : offer.getResult().getCount() + " " + path(offer.getResult()));
	}

	static String path(final ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
	}

	@GameTest
	public void strongItemsCostFiveTimesInCoins(final GameTestHelper test) {
		MerchantOffer offer = strong(16, 0.2F);
		expectCost(test, offer, Coin.GOLD, 8);
		offer.setSpecialPriceDiff(-5);
		expectCost(test, offer, Coin.SILVER, 55);
		expect(test, offer.getBaseCostA().is(Coin.SILVER.item()) && offer.getBaseCostA().getCount() == 80, "원래 값도 같은 동전으로 보여야 한다: " + offer.getBaseCostA());
		offer.setSpecialPriceDiff(-100);
		expectCost(test, offer, Coin.SILVER, 5);
		offer.setSpecialPriceDiff(-3);
		// 65에서 금화로 못 세는 5는 깎아 준다
		expectCost(test, offer, Coin.GOLD, 6);
		offer.setSpecialPriceDiff(1000);
		expectCost(test, offer, Coin.GOLD, 64);

		MerchantOffer resold = Balance.adjust(new MerchantOffer(new ItemCost(Items.STICK, 32), new ItemStack(Items.EMERALD), 16, 2, 0.05F));
		resold.setSpecialPriceDiff(-20);
		expect(test, resold.getCostA().getCount() == 32 && !resold.satisfiedBy(new ItemStack(Items.STICK, 31), ItemStack.EMPTY), "막대는 할인되지 않아야 한다");
		resold.setSpecialPriceDiff(5);
		expect(test, resold.getCostA().getCount() == 37, "평판이 나쁘면 더 받아야 한다");
		test.succeed();
	}

	@GameTest
	public void cheapPricesUseCopper(final GameTestHelper test) {
		MerchantOffer stew = Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.CAKE), 12, 0, 0.05F));
		expectCost(test, stew, Coin.COPPER, 5);
		// 바닐라에서 더 내려갈 수 없는 값은 할인해도 그대로고, 오를 때는 비례해서 오른다
		stew.setSpecialPriceDiff(-20);
		expectCost(test, stew, Coin.COPPER, 5);
		stew.setSpecialPriceDiff(3);
		expectCost(test, stew, Coin.SILVER, 2);
		stew.setSpecialPriceDiff(1000);
		expectCost(test, stew, Coin.SILVER, 32);
		MerchantOffer chain = Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(Items.CHAINMAIL_CHESTPLATE), 12, 0, 0.2F));
		expectCost(test, chain, Coin.COPPER, 45);
		chain.setSpecialPriceDiff(-2);
		expectCost(test, chain, Coin.COPPER, 22);
		chain.setSpecialPriceDiff(4);
		expectCost(test, chain, Coin.SILVER, 9);
		chain.setSpecialPriceDiff(3);
		// 78은 동화 한 칸을 넘어서 은화 7개로 깎아 준다
		expectCost(test, chain, Coin.SILVER, 7);

		// 재료와 돈을 함께 내는 거래
		MerchantOffer cook = Balance.adjust(new MerchantOffer(new ItemCost(Items.COD, 6), Optional.of(new ItemCost(Items.EMERALD)), new ItemStack(Items.COOKED_COD, 6), 16, 0, 0.05F));
		expect(test, cook.getCostA().getCount() == 6 && cook.getCostB().is(Coin.COPPER.item()) && cook.getCostB().getCount() == 3, "대구 6마리와 동화 3개여야 한다: " + cook.getCostB());
		Villager villager = armorer(test, stew, cook);
		stew.setSpecialPriceDiff(0);
		ServerPlayer player = player(test);
		player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(player.getInventory(), 100);
		player.getInventory().add(new ItemStack(Items.COD, 13));
		MerchantMenu menu = new MerchantMenu(1, player.getInventory(), villager);
		villager.setTradingPlayer(player);
		int cooked = BulkTrade.run(player, menu, 1, Integer.MAX_VALUE);
		int cakes = BulkTrade.run(player, menu, 0, 2);
		menu.removed(player);
		expect(test, cooked == 2 && count(player.getInventory(), Items.COOKED_COD) == 12, "대구 12마리를 구워야 한다: " + cooked);
		expect(test, cakes == 2 && Purse.total(player.getInventory()) == 100 - 2 * 3 - 2 * 5, "지갑의 금화를 동화로 바꾸어 내야 한다: " + Purse.total(player.getInventory()));
		Balance.apply(cook, false);
		expect(test, cook.getCostB().is(Coin.SILVER.item()) && cook.getCostB().getCount() == 1, "규칙을 끄면 은화 1개로 돌아가야 한다");
		villager.discard();
		test.succeed();
	}

	private static void expectCost(final GameTestHelper test, final MerchantOffer offer, final Coin coin, final int count) {
		ItemStack cost = offer.getCostA();
		expect(test, cost.is(coin.item()) && cost.getCount() == count, coin + " " + count + "개여야 하는데 " + cost);
		expect(test, offer.satisfiedBy(coin.stack(count), ItemStack.EMPTY), "그 값으로 살 수 있어야 한다");
		expect(test, count == 1 || !offer.satisfiedBy(coin.stack(count - 1), ItemStack.EMPTY), "모자라면 살 수 없어야 한다");
	}

	static MerchantOffer strong(final int emeralds, final float multiplier) {
		return Balance.adjust(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(Items.DIAMOND_CHESTPLATE), 3, 0, multiplier));
	}

	@GameTest
	public void termsSurviveCopySaveAndSend(final GameTestHelper test) {
		var registries = test.getLevel().registryAccess();
		var ops = registries.createSerializationContext(JsonOps.INSTANCE);
		for (MerchantOffer offer : List.of(strong(16, 0.2F), strong(3, 0.2F), Balance.adjust(new MerchantOffer(new ItemCost(Items.BOOK, 4), new ItemStack(Items.EMERALD), 12, 1, 0.05F)))) {
			offer.setSpecialPriceDiff(-1);
			var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
			MerchantOffer.STREAM_CODEC.encode(buffer, offer);
			MerchantOffer sent = MerchantOffer.STREAM_CODEC.decode(buffer);
			expect(test, buffer.readableBytes() == 0, "남는 정보가 없어야 한다");
			MerchantOffer saved = MerchantOffer.CODEC.parse(ops, MerchantOffer.CODEC.encodeStart(ops, offer).getOrThrow()).getOrThrow();
			for (MerchantOffer other : List.of(sent, saved, offer.copy())) {
				expect(test, ItemStack.matches(other.getCostA(), offer.getCostA()) && ItemStack.matches(other.getBaseCostA(), offer.getBaseCostA()), "값이 같아야 한다: " + other.getCostA());
				other.setSpecialPriceDiff(-2);
				offer.setSpecialPriceDiff(-2);
				expect(test, ItemStack.matches(other.getCostA(), offer.getCostA()), "할인해도 같아야 한다: " + other.getCostA() + ", " + offer.getCostA());
				offer.setSpecialPriceDiff(-1);
			}
		}

		// 모드의 이번 판 전에 저장된 거래
		var old = com.google.gson.JsonParser.parseString("{\"buy\":{\"id\":\"coin_village_trade:silver_coin\",\"count\":16},\"sell\":{\"id\":\"minecraft:diamond_chestplate\"}}");
		expect(test, MerchantOffer.CODEC.parse(ops, old).getOrThrow().getCostA().getCount() == 16, "이미 있는 거래는 그대로여야 한다");
		test.succeed();
	}

	// ---- 금화로 거래하기 ----

	@GameTest
	public void payingGoldPrices(final GameTestHelper test) {
		Villager villager = armorer(test, strong(16, 0.2F));
		ServerPlayer player = player(test);
		player.getInventory().add(new ItemStack(CoinVillageTrade.WALLET));
		Purse.give(player.getInventory(), 2005);
		expect(test, trade(player, villager) == 2, "지갑의 20금화 5동화로 8금화짜리를 두 번 사야 한다");
		expect(test, Purse.total(player.getInventory()) == 405 && count(player.getInventory(), Items.DIAMOND_CHESTPLATE) == 2, "거스름돈이 맞아야 한다: " + Purse.total(player.getInventory()));

		// 지갑 없이 은화만 있을 때
		villager.getOffers().getFirst().resetUses();
		ServerPlayer other = player(test);
		other.getInventory().add(Coin.SILVER.stack(64));
		other.getInventory().add(Coin.SILVER.stack(33));
		expect(test, trade(other, villager) == 1 && Purse.total(other.getInventory()) == 170, "은화 97개로 한 번 사고 17개가 남아야 한다: " + Purse.total(other.getInventory()));
		villager.discard();
		test.succeed();
	}

	private static int trade(final ServerPlayer player, final Villager villager) {
		MerchantMenu menu = new MerchantMenu(1, player.getInventory(), villager);
		villager.setTradingPlayer(player);
		int traded = BulkTrade.run(player, menu, 0, Integer.MAX_VALUE);
		menu.removed(player);
		return traded;
	}

	/** 거래 화면을 열고 닫을 때 바닐라가 부르는 숨은 함수. */
	private static void special(final Villager villager, final String name, final ServerPlayer... players) {
		try {
			var method = Villager.class.getDeclaredMethod(name, players.length == 0 ? new Class<?>[0] : new Class<?>[]{net.minecraft.world.entity.player.Player.class});
			method.setAccessible(true);
			method.invoke(villager, (Object[])players);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(exception);
		}
	}

	static Villager armorer(final GameTestHelper test, final MerchantOffer... offers) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		CoinRulesTest.profession(test, villager, net.minecraft.world.entity.npc.villager.VillagerProfession.ARMORER);
		villager.getOffers().clear();
		villager.getOffers().addAll(Arrays.asList(offers));
		return villager;
	}

	// ---- 게임 규칙 ----

	@GameTest
	public void heroDiscountIsTheSameShare(final GameTestHelper test) {
		Villager villager = armorer(test, strong(16, 0.0F));
		ServerPlayer player = player(test);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE, 200, 0));
		special(villager, "updateSpecialPrices", player);
		// 16의 30%는 4이므로 12의 다섯 배
		expectCost(test, villager.getOffers().getFirst(), Coin.GOLD, 6);
		villager.discard();
		test.succeed();
	}

	@GameTest
	public void demandCanBeTurnedOff(final GameTestHelper test) {
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 20), Optional.empty(), new ItemStack(Items.BREAD), 0, 4, 0, 0.05F, 10);
		Villager villager = armorer(test, offer);
		special(villager, "resetSpecialPrices");
		expect(test, offer.getCostA().getCount() == 30, "기본은 바닐라처럼 값이 올라야 한다: " + offer.getCostA().getCount());
		with(test, TradeRules.DEMAND_PRICING, false, () -> {
			special(villager, "resetSpecialPrices");
			expect(test, offer.getCostA().getCount() == 20, "끄면 원래 값이어야 한다: " + offer.getCostA().getCount());
			offer.setToOutOfStock();
			villager.restock();
			expect(test, offer.getDemand() == 0 && offer.getCostA().getCount() == 20, "많이 사도 오르지 않아야 한다: " + offer.getDemand());
			return null;
		});
		villager.discard();
		test.succeed();
	}

	@GameTest(maxTicks = 1500)
	public void restocksPerDay(final GameTestHelper test) {
		Villager villager = armorer(test, strong(1, 0.0F));
		MerchantOffer offer = villager.getOffers().getFirst();
		// 새 주민이 처음 한 번 겪는 초기화를 미리 지나간다
		villager.shouldRestock(test.getLevel());
		int[] restocks = {0, 0};
		test.onEachTick(() -> {
			offer.setToOutOfStock();
			// 규칙은 월드 전체에 걸리므로 이 틱 안에서만 바꾼다. 20번이면 240틱마다 한 번이다
			with(test, TradeRules.RESTOCKS_PER_DAY, 20, () -> {
				if (villager.shouldRestock(test.getLevel())) {
					villager.restock();
					restocks[0]++;
				}

				return null;
			});
			restocks[1] += villager.shouldRestock(test.getLevel()) ? 1 : 0;
		});
		test.runAtTickTime(1200, () -> {
			expect(test, restocks[0] == 5, "1200틱 동안 다섯 번 재입고해야 한다: " + restocks[0]);
			expect(test, restocks[1] == 0, "바닐라 규칙으로는 2400틱이 지나기 전에 더 재입고하지 않아야 한다: " + restocks[1]);
			villager.discard();
			test.succeed();
		});
	}

	static <R, T> T with(final GameTestHelper test, final GameRule<R> rule, final R value, final Supplier<T> action) {
		var rules = test.getLevel().getGameRules();
		R before = rules.get(rule);
		rules.set(rule, value, test.getLevel().getServer());
		try {
			return action.get();
		} finally {
			rules.set(rule, before, test.getLevel().getServer());
		}
	}
}
