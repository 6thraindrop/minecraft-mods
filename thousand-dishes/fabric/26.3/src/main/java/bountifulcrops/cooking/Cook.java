package bountifulcrops.cooking;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;

/** 요리사. 오븐에서 일하며 요리를 사고 중간 재료를 판다. */
public final class Cook {
	public static final ResourceKey<VillagerProfession> PROFESSION = ResourceKey.create(Registries.VILLAGER_PROFESSION, BountifulCooking.id("cook"));
	/** 요리사의 일터가 되는 오븐. */
	static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, BountifulCooking.id("cook"));
	/**
	 * 비어 있는 거래 목록. 요리 거래는 깔린 모드와 이미 얻은 거래를 따져야 해서 {@link #addOffers}가 더하고,
	 * 데이터 팩으로 다른 거래를 더할 수 있게 자리만 둔다.
	 */
	private static final ResourceKey<TradeSet> TRADES = ResourceKey.create(Registries.TRADE_SET, BountifulCooking.id("cook"));
	private static final int LEVELS = 5;
	private static final int DISHES = 8;
	private static final int MATERIALS_FOR_EMERALD = 4;
	private static final int USES = 12;
	private static final int PREMIUM_USES = 6;
	private static final float DISCOUNT = 0.05F;
	/** 레벨마다 요리를 사고파는 거래가 주는 경험치. 바닐라 주민과 같다. */
	private static final int[] BUYING_XP = {2, 10, 20, 30, 30};
	private static final int[] SELLING_XP = {1, 5, 10, 15, 30};

	private Cook() {
	}

	static void register() {
		PoiTypes.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, POI, ImmutableSet.copyOf(BountifulCooking.TOOLS.get(Tool.OVEN).getStateDefinition().getPossibleStates()), 1, 1);
		Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, PROFESSION, new VillagerProfession(
			Component.translatable("entity." + BountifulCooking.ID + ".villager.cook"),
			poi -> poi.is(POI),
			poi -> poi.is(POI),
			ImmutableSet.of(),
			ImmutableSet.of(),
			SoundEvents.VILLAGER_WORK_BUTCHER,
			Int2ObjectMap.ofEntries(IntStream.rangeClosed(1, LEVELS).mapToObj(level -> Int2ObjectMap.entry(level, TRADES)).toArray(Int2ObjectMap.Entry[]::new))
		));
	}

	/** 이 레벨이 되어 얻는 거래를 더한다. 이미 있는 요리와 재료는 다시 나오지 않는다. */
	public static void addOffers(final MerchantOffers offers, final int level, final RandomSource random) {
		int left = DISHES;
		// 그 등급의 요리가 모자라면 하나 아래 등급으로 채운다
		for (int grade = gradeFor(level).ordinal(); grade >= 0 && left > 0; grade--) {
			Grade wanted = Grade.values()[grade];
			for (Item dish : pick(offers, food -> food.grade().filter(wanted::equals).isPresent(), left, random)) {
				offers.add(new MerchantOffer(
					new ItemCost(dish, wanted.sold), new ItemStack(Items.EMERALD, wanted.emeralds), wanted == Grade.PREMIUM ? PREMIUM_USES : USES, BUYING_XP[level - 1], DISCOUNT
				));
				left--;
			}
		}
		for (Item material : pick(offers, food -> !food.isDish(), 1, random)) {
			offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(material, MATERIALS_FOR_EMERALD), USES, SELLING_XP[level - 1], DISCOUNT));
		}
	}

	private static Grade gradeFor(final int level) {
		return switch (level) {
			case 1 -> Grade.SIMPLE;
			case 2, 3 -> Grade.COMMON;
			case 4 -> Grade.FINE;
			default -> Grade.PREMIUM;
		};
	}

	private static List<Item> pick(final MerchantOffers offers, final Predicate<Food> kind, final int count, final RandomSource random) {
		List<Item> found = BountifulCooking.FOODS.entrySet().stream()
			.filter(entry -> kind.test(entry.getKey()) && entry.getKey().isAvailable())
			.map(Map.Entry::getValue)
			.filter(item -> offers.stream().noneMatch(offer -> offer.getBaseCostA().is(item) || offer.getResult().is(item)))
			.collect(Collectors.toCollection(ArrayList::new));
		Util.shuffle(found, random);
		return found.subList(0, Math.min(count, found.size()));
	}
}
