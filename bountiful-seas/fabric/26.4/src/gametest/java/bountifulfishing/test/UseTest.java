package bountifulfishing.test;

import bountifulfishing.BountifulFishing;
import bountifulfishing.Fish;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;

/** 굽기와 어부 거래. */
public class UseTest {
	private static final Map<Fish.Rarity, Integer> PRICES = Map.of(Fish.Rarity.COMMON, 15, Fish.Rarity.USUAL, 8, Fish.Rarity.RARE, 2);
	private static final Map<Integer, Fish.Rarity> LEVELS = Map.of(
		1, Fish.Rarity.COMMON, 2, Fish.Rarity.COMMON, 3, Fish.Rarity.USUAL, 4, Fish.Rarity.USUAL, 5, Fish.Rarity.RARE
	);

	/** 굽지 않고 말리는 것. */
	private static final Set<String> DRIED = Set.of("anchovy", "sand_lance", "sardinella", "krill", "paste_shrimp");

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	private static List<Fish> ours() {
		return Fish.ALL.stream().filter(fish -> BuiltInRegistries.ITEM.getKey(fish.item()).getNamespace().equals(BountifulFishing.ID)).toList();
	}

	static <T extends AbstractCookingRecipe> Item cook(final GameTestHelper test, final RecipeType<T> type, final int time, final Item raw) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(raw));
		T recipe = test.getLevel().recipeAccess().getRecipeFor(type, input, test.getLevel()).orElseThrow(() -> new IllegalStateException(raw + "을 구울 수 없다")).value();
		test.assertTrue(recipe.cookingTime() == time, raw + "을 굽는 시간이 " + recipe.cookingTime());
		return recipe.assemble(input).getItem();
	}

	private static int nutrition(final Item item) {
		FoodProperties food = new ItemStack(item).get(DataComponents.FOOD);
		return food == null ? 0 : food.nutrition();
	}

	@GameTest
	public void everyCatchCooksIntoItsOwnFood(final GameTestHelper test) {
		Set<Item> made = new HashSet<>();
		Map<Integer, Integer> filling = new HashMap<>();
		for (Fish fish : ours()) {
			test.assertTrue(nutrition(fish.item()) == 2, fish + "을 날로 먹을 수 있어야 한다");
			Item cooked = cook(test, RecipeType.SMELTING, 200, fish.item());
			test.assertTrue(cooked == item((DRIED.contains(BuiltInRegistries.ITEM.getKey(fish.item()).getPath()) ? "dried_" : "cooked_") + BuiltInRegistries.ITEM.getKey(fish.item()).getPath()) && cooked == fish.cooked(), fish + "이 " + cooked + "이 된다");
			test.assertTrue(cooked == cook(test, RecipeType.SMOKING, 200, fish.item()) && cooked == cook(test, RecipeType.CAMPFIRE_COOKING, 600, fish.item()), fish + "의 익힌 것이 도구마다 다르다");
			made.add(cooked);
			filling.merge(nutrition(cooked), 1, Integer::sum);
		}
		test.assertTrue(made.size() == 78, "익힌 것이 78가지여야 한다: " + made.size());
		// 작은 13에 새로 3, 중간 16, 큰 14, 해산물 27, 말린 것 5
		test.assertTrue(filling.equals(Map.of(4, 16, 6, 16, 8, 14, 5, 27, 3, 5)), "배고픔마다 몇 가지인지: " + filling);
		test.assertTrue(cook(test, RecipeType.SMELTING, 200, Items.COD) == Items.COOKED_COD, "대구는 바닐라 그대로다");
		test.succeed();
	}

	/** 바닐라 아이템처럼 이름 말고는 설명이 없다. */
	@GameTest
	public void itemsHaveNoDescription(final GameTestHelper test) {
		for (Item item : BuiltInRegistries.ITEM) {
			if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(BountifulFishing.ID)) {
				List<Component> lines = new ItemStack(item).getTooltipLines(Item.TooltipContext.of(test.getLevel()), null, TooltipFlag.NORMAL);
				test.assertTrue(lines.size() == 1, item + "의 설명: " + lines);
			}
		}
		test.succeed();
	}

	private static List<MerchantOffer> offers(final GameTestHelper test, final ResourceKey<VillagerProfession> job, final int level) {
		Villager villager = test.spawn(EntityTypes.VILLAGER, new BlockPos(3, 2, 3));
		villager.setVillagerData(villager.getVillagerData().withProfession(test.getLevel().registryAccess(), job).withLevel(level));
		List<MerchantOffer> offers = List.copyOf(villager.getOffers());
		villager.discard();
		return offers;
	}

	/** 해산물 29종은 먹지 않는다. */
	@GameTest
	public void animalsEatFish(final GameTestHelper test) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Cat cat = test.spawn(EntityTypes.CAT, pos);
		Ocelot ocelot = test.spawn(EntityTypes.OCELOT, pos);
		Wolf wolf = test.spawn(EntityTypes.WOLF, pos);
		int eaten = 0;
		for (Fish fish : ours()) {
			ItemStack raw = new ItemStack(fish.item());
			ItemStack cooked = new ItemStack(fish.cooked());
			boolean isFish = !raw.is(TagKey.create(Registries.ITEM, BountifulFishing.id("seafood")));
			test.assertTrue(cat.isFood(raw) == isFish && ocelot.isFood(raw) == isFish && wolf.isFood(raw) == isFish && wolf.isFood(cooked) == isFish, fish + "을 먹는 동물이 다르다");
			test.assertTrue(!cat.isFood(cooked) && !ocelot.isFood(cooked), "고양이와 오실롯은 익힌 생선을 먹지 않는다: " + fish);
			eaten += isFish ? 1 : 0;
		}
		test.assertTrue(eaten == 49 && cat.isFood(new ItemStack(Items.COD)) && wolf.isFood(new ItemStack(Items.BEEF)), "49종과 바닐라 먹이를 모두 먹어야 한다: " + eaten);
		// 멸치로 길들인다. 한 번에 1/3로 성공한다
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		ItemStack anchovies = new ItemStack(item("anchovy"), 64);
		player.setItemInHand(InteractionHand.MAIN_HAND, anchovies);
		while (!cat.isTame() && !anchovies.isEmpty()) {
			cat.mobInteract(player, InteractionHand.MAIN_HAND);
		}
		test.assertTrue(cat.isTame() && anchovies.getCount() < 64, "멸치로 고양이를 길들일 수 있어야 한다");
		test.succeed();
	}

	@GameTest
	public void fishermenBuyFish(final GameTestHelper test) {
		Map<Item, Fish> ours = ours().stream().collect(Collectors.toMap(Fish::item, fish -> fish));
		Set<Item> bought = new HashSet<>();
		boolean coins = FabricLoader.getInstance().isModLoaded("currency_reform");
		for (int level = 1; level <= 5; level++) {
			Set<Item> atLevel = new HashSet<>();
			for (int i = 0; i < 150; i++) {
				List<MerchantOffer> offers = offers(test, VillagerProfession.FISHERMAN, level);
				List<MerchantOffer> fishOffers = offers.stream().filter(offer -> ours.containsKey(offer.getCostA().getItem())).toList();
				// 바닐라 어부는 4레벨의 거래가 열대어 하나뿐이다
				int vanilla = level == 4 ? 1 : 2;
				test.assertTrue(offers.size() == vanilla + 2 && fishOffers.size() == 2, level + "레벨 어부의 거래는 바닐라 " + vanilla + "개와 물고기 2개여야 한다: " + offers.size() + ", " + fishOffers.size());
				for (MerchantOffer offer : fishOffers) {
					Fish fish = ours.get(offer.getCostA().getItem());
					test.assertTrue(fish.rarity() == LEVELS.get(level), level + "레벨 어부가 " + fish + "을 산다");
					test.assertTrue(offer.getCostA().getCount() == PRICES.get(fish.rarity()) * (fish.method() == Fish.Method.NET ? 2 : 1), fish + "의 값이 " + offer.getCostA().getCount() + "개다");
					// 동전 모드가 있으면 에메랄드 1개 대신 은화 1개를, 10개 이상 사 가는 거래에서는 동화 5개를 준다
					String pay = !coins ? "1 minecraft:emerald" : offer.getCostA().getCount() >= 10 ? "5 currency_reform:copper_coin" : "1 currency_reform:silver_coin";
					test.assertTrue((offer.getResult().getCount() + " " + BuiltInRegistries.ITEM.getKey(offer.getResult().getItem())).equals(pay) && offer.getCostB().isEmpty(), pay + "를 받아야 한다: " + offer.getResult());
					atLevel.add(fish.item());
				}
			}
			test.assertTrue(atLevel.stream().noneMatch(bought::contains), level + "레벨에서 앞 레벨과 같은 물고기를 산다");
			bought.addAll(atLevel);
		}
		test.assertTrue(bought.size() == 78, "78종을 모두 사야 한다: " + bought.size());
		test.assertTrue(offers(test, VillagerProfession.FARMER, 1).stream().noneMatch(offer -> ours.containsKey(offer.getCostA().getItem())), "농부는 물고기를 사지 않는다");
		test.succeed();
	}
}
