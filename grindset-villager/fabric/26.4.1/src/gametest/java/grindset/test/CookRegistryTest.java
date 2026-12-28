package grindset.test;

import static grindset.test.TestKit.worth;
import static grindset.test.TestKit.money;
import static grindset.test.TestKit.cash;
import static grindset.test.TestKit.count;
import static grindset.test.TestKit.expect;
import static grindset.test.TestKit.player;
import static grindset.test.TestKit.profession;
import static grindset.test.RegistryTest.book;
import static grindset.test.RegistryTest.place;

import grindset.GrindsetVillager;
import grindset.auto.AutoTraderBlockEntity;
import grindset.auto.AutoTraderContent;
import grindset.auto.Status;
import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryTrade;
import grindset.registry.RegistryTradePayload;
import grindset.registry.RegistryViewPayload;
import grindset.registry.Seller;
import grindset.registry.TradeRow;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.LoggerFactory;

/**
 * 요리 모드의 요리사도 등록소와 자동 거래기를 쓸 수 있는지 확인한다.
 * 요리 모드를 함께 켜야 한다: {@code gradlew runGameTest -PcookingMod=<모드 파일 경로>}. 없으면 요리사 등록소가 숨는지만 본다.
 */
public class CookRegistryTest {
	private static final BlockPos REGISTRY = new BlockPos(4, 2, 4);
	private static final BlockPos TRADER = new BlockPos(5, 2, 4);
	private static final BlockPos SPOT = new BlockPos(2, 2, 2);
	private static final int LEVELS = 5;
	/** 레벨이 오를 때마다 사는 요리의 수. 그 다음에 재료를 파는 거래 하나가 온다. */
	private static final int DISHES = 8;
	/** 게임이 서버에서 보내는 꾸러미 하나의 한계. */
	private static final int PACKET_LIMIT = 1024 * 1024;

	@GameTest
	public void recipeNeedsTheCookingMod(final GameTestHelper test) {
		String name = TestKit.COINS ? "cook_registry_with_coins" : "cook_registry";
		boolean found = test.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, GrindsetVillager.id(name))).isPresent();
		boolean unlock = test.getLevel().getServer().getAdvancements().get(GrindsetVillager.id("recipes/misc/" + name)) != null;
		expect(test, found == Job.COOK.isAvailable() && unlock == found, "요리 모드가 있을 때만 조합법이 있어야 한다: " + found + ", " + unlock);
		for (Job job : Job.values()) {
			expect(test, job == Job.COOK || job.isAvailable(), job + "은(는) 바닐라 직업이라 늘 쓸 수 있어야 한다");
		}

		test.succeed();
	}

	@GameTest
	public void onlyCooksJoinAndTrade(final GameTestHelper test) {
		if (!Job.COOK.isAvailable()) {
			test.succeed();
			return;
		}

		GlobalPos registry = place(test, REGISTRY, Job.COOK);
		Villager cook = cook(test, 1);
		Villager farmer = RegistryTest.farmer(test);
		expect(test, CardItem.toggle(test.getLevel(), registry, farmer) == CardItem.Result.WRONG_JOB, "농부는 등록되지 않아야 한다");
		expect(test, CardItem.toggle(test.getLevel(), registry, cook) == CardItem.Result.ADDED, "요리사는 등록되어야 한다");

		ServerPlayer player = player(test);
		MerchantOffers offers = RegistryTrade.view(test.getLevel(), registry, player).getFirst().offers();
		expect(test, offers.size() == DISHES + 1, "요리 8개와 재료 1개의 거래가 보여야 한다: " + offers.size());
		for (int i = 0; i < DISHES; i++) {
			ItemStack dish = offers.get(i).getCostA();
			player.getInventory().clearContent();
			player.getInventory().add(dish.copyWithCount(dish.getCount() * 3 + 1));
			int traded = trade(test, registry, player, cook, i);
			expect(test, dish.getCount() == 8 && traded == 3 && money(player.getInventory()) == worth(3), "간단한 요리는 8개에 에메랄드나 은화 1개여야 한다: " + dish + ", " + money(player.getInventory()));
			expect(test, count(player.getInventory(), dish.getItem()) == 1, "모자란 요리는 남아야 한다");
		}

		ItemStack material = offers.get(DISHES).getResult();
		player.getInventory().clearContent();
		player.getInventory().add(cash(2));
		expect(test, trade(test, registry, player, cook, DISHES) == 2 && count(player.getInventory(), material.getItem()) == 8 && money(player.getInventory()) == 0,
			"재료는 에메랄드나 은화 1개에 4개여야 한다: " + player.getInventory().countItem(material.getItem()));
		clean(test, cook, farmer);
	}

	/** 다 키운 요리사는 거래가 45개라 바닐라 주민보다 훨씬 많다. 16명을 채워도 화면에 보낼 수 있어야 한다. */
	@GameTest
	public void fullRegistryOfGrownCooksFitsInOnePacket(final GameTestHelper test) {
		if (!Job.COOK.isAvailable()) {
			test.succeed();
			return;
		}

		GlobalPos registry = place(test, REGISTRY, Job.COOK);
		List<Villager> cooks = new ArrayList<>();
		for (int i = 0; i < RegistryBook.LIMIT; i++) {
			MerchantOffers all = new MerchantOffers();
			for (int level = 1; level <= LEVELS; level++) {
				Villager grown = cook(test, level);
				all.addAll(grown.getOffers());
				grown.discard();
			}

			Villager cook = cook(test, LEVELS);
			cook.setOffers(all);
			cooks.add(cook);
			expect(test, CardItem.toggle(test.getLevel(), registry, cook) == CardItem.Result.ADDED, i + "번째 요리사가 등록되어야 한다");
		}

		List<Seller> sellers = RegistryTrade.view(test.getLevel(), registry, player(test));
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
		RegistryViewPayload.CODEC.encode(buffer, new RegistryViewPayload(1, sellers));
		int size = buffer.readableBytes();
		long start = System.nanoTime();
		List<TradeRow> rows = TradeRow.merge(RegistryViewPayload.CODEC.decode(buffer).sellers());
		long millis = (System.nanoTime() - start) / 1_000_000;
		int parts = rows.stream().mapToInt(row -> row.parts().size()).sum();
		LoggerFactory.getLogger("CookRegistryTest").info("요리사 16명: 거래 {}개를 {}줄로 합침, {}바이트, {}ms", parts, rows.size(), size, millis);
		expect(test, parts == RegistryBook.LIMIT * LEVELS * (DISHES + 1), "거래가 모두 가야 한다: " + parts);
		expect(test, size < PACKET_LIMIT / 2, "한 번에 보내기에 너무 크다: " + size);
		clean(test, cooks.toArray(Villager[]::new));
	}

	@GameTest(maxTicks = 100)
	public void autoTraderSellsDishes(final GameTestHelper test) {
		if (!Job.COOK.isAvailable()) {
			test.succeed();
			return;
		}

		GlobalPos registry = place(test, REGISTRY, Job.COOK);
		Villager cook = cook(test, LEVELS);
		CardItem.toggle(test.getLevel(), registry, cook);
		test.setBlock(TRADER, AutoTraderContent.BLOCK);
		AutoTraderBlockEntity trader = (AutoTraderBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER));
		MerchantOffer premium = cook.getOffers().getFirst();
		trader.select(premium.copy());
		trader.setItem(0, premium.getCostA().copyWithCount(3));
		test.runAtTickTime(60, () -> {
			expect(test, premium.getUses() == 3 && trader.balance() == worth(3 * 2), "고급 요리 3개를 에메랄드나 은화 2개씩에 팔아야 한다: " + premium.getUses() + ", " + trader.balance());
			expect(test, trader.status() == Status.NO_MATERIAL, "요리가 떨어지면 멈춰야 한다: " + trader.status());
			test.setBlock(TRADER, Blocks.AIR);
			clean(test, cook);
		});
	}

	private static Villager cook(final GameTestHelper test, final int level) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT);
		profession(test, villager, Job.COOK.profession);
		villager.setVillagerData(villager.getVillagerData().withLevel(level));
		return villager;
	}

	private static int trade(final GameTestHelper test, final GlobalPos registry, final ServerPlayer player, final Villager cook, final int offer) {
		return RegistryTrade.trade(test.getLevel(), registry, player, new RegistryTradePayload(0, cook.getUUID(), offer, true, true, Integer.MAX_VALUE));
	}

	private static void clean(final GameTestHelper test, final Villager... villagers) {
		for (Villager villager : villagers) {
			villager.discard();
		}

		test.setBlock(REGISTRY, Blocks.AIR);
		expect(test, book(test).members(GlobalPos.of(test.getLevel().dimension(), test.absolutePos(REGISTRY))).isEmpty(), "등록소를 부수면 등록이 풀려야 한다");
		test.succeed();
	}
}
