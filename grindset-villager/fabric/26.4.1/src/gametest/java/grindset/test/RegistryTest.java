package grindset.test;

import static grindset.test.TestKit.worth;
import static grindset.test.TestKit.money;
import static grindset.test.TestKit.silver;
import static grindset.test.TestKit.gold;
import static grindset.test.TestKit.cash;
import static grindset.test.TestKit.count;
import static grindset.test.TestKit.craft;
import static grindset.test.TestKit.expect;
import static grindset.test.TestKit.fill;
import static grindset.test.TestKit.player;
import static grindset.test.TestKit.profession;

import com.mojang.serialization.JsonOps;
import grindset.GrindsetVillager;
import grindset.money.Money;
import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryBlock;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryContent;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryTrade;
import grindset.registry.RegistryTradePayload;
import grindset.registry.RegistryViewPayload;
import grindset.registry.Seller;
import grindset.registry.TradeRow;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 등록소 제작, 등록증, 명단, 모아 거래하기의 규칙을 확인한다. */
public class RegistryTest {
	private static final BlockPos REGISTRY = new BlockPos(4, 2, 4);
	private static final BlockPos SPOT = new BlockPos(2, 2, 2);
	private static final Map<Job, Item> WORK_BLOCKS = new EnumMap<>(Map.ofEntries(
		Map.entry(Job.ARMORER, Items.BLAST_FURNACE), Map.entry(Job.BUTCHER, Items.SMOKER), Map.entry(Job.CARTOGRAPHER, Items.CARTOGRAPHY_TABLE),
		Map.entry(Job.CLERIC, Items.BREWING_STAND), Map.entry(Job.FARMER, Items.COMPOSTER), Map.entry(Job.FISHERMAN, Items.BARREL),
		Map.entry(Job.FLETCHER, Items.FLETCHING_TABLE), Map.entry(Job.LEATHERWORKER, Items.CAULDRON), Map.entry(Job.LIBRARIAN, Items.LECTERN),
		Map.entry(Job.MASON, Items.STONECUTTER), Map.entry(Job.SHEPHERD, Items.LOOM), Map.entry(Job.TOOLSMITH, Items.SMITHING_TABLE),
		Map.entry(Job.WEAPONSMITH, Items.GRINDSTONE)
	));

	// ---- 제작 ----

	@GameTest
	public void craftingFixesTheJob(final GameTestHelper test) {
		Item gold = gold();
		for (Job job : Job.values()) {
			RegistryBlock block = RegistryContent.BLOCKS.get(job);
			if (job.isAvailable()) {
				// 다른 모드의 블록은 이 클래스를 읽을 때 아직 없을 수 있어 여기서 찾는다
				Item work = job == Job.COOK ? BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("bountiful_cooking", "oven")) : WORK_BLOCKS.get(job);
				ItemStack made = craft(test, work, gold, work, Items.OAK_PLANKS, Items.BOOK, Items.BIRCH_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.AIR);
				expect(test, made.is(block.asItem()) && made.getCount() == 1, job + " 등록소를 만들어야 한다: " + made);
				// 재료로 넣은 블록이 정말 그 직업의 작업대인지 바닐라에 물어본다
				var site = net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(Block.byItem(work).defaultBlockState()).orElseThrow();
				var profession = test.getLevel().registryAccess().getOrThrow(job.profession).value();
				expect(test, profession.heldJobSite().test(site), job + "의 작업대가 아니다: " + work);
			}

			List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), test.getLevel(), test.absolutePos(REGISTRY), null, null, ItemStack.EMPTY);
			expect(test, drops.size() == 1 && drops.getFirst().is(block.asItem()), job + " 등록소를 부수면 하나가 나와야 한다: " + drops);
			expect(test, block.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "도끼로 빨리 부서져야 한다");
		}

		expect(test, craft(test, Items.LECTERN, gold, Items.LOOM, Items.OAK_PLANKS, Items.BOOK, Items.OAK_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.AIR).isEmpty(),
			"다른 종류의 작업 블록을 섞으면 만들 수 없어야 한다");
		expect(test, craft(test, Items.PAPER, silver()).is(RegistryContent.CARD), "종이와 에메랄드나 은화로 등록증을 만들어야 한다");
		test.succeed();
	}

	// ---- 등록증 ----

	@GameTest
	public void cardRegistersAndRemoves(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		ServerPlayer player = player(test);
		Villager villager = farmer(test);
		RegistryBook book = book(test);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		expect(test, useOn(player, villager) == InteractionResult.PASS, "등록증이 아니면 바닐라처럼 거래 화면이 열려야 한다");

		ItemStack card = new ItemStack(RegistryContent.CARD);
		player.setItemInHand(InteractionHand.MAIN_HAND, card);
		expect(test, useOn(player, villager) == InteractionResult.SUCCESS && book.homeOf(villager.getUUID()) == null, "연결하지 않은 등록증으로는 등록되지 않아야 한다");
		expect(test, !villager.isTrading(), "등록증을 쓰면 거래 화면이 열리지 않아야 한다");

		link(test, player, card, REGISTRY);
		expect(test, registry.equals(card.get(RegistryContent.LINK)), "등록소를 우클릭하면 연결되어야 한다");
		useOn(player, villager);
		expect(test, registry.equals(book.homeOf(villager.getUUID())) && book.members(registry).size() == 1, "주민이 등록되어야 한다");
		useOn(player, villager);
		expect(test, book.homeOf(villager.getUUID()) == null && book.members(registry).isEmpty(), "다시 쓰면 등록이 풀려야 한다");
		expect(test, card.getCount() == 1, "등록증은 없어지지 않아야 한다");
		clean(test, villager);
	}

	@GameTest
	public void cardExplainsRefusals(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager villager = farmer(test);
		expectResult(test, CardItem.Result.NOT_LINKED, null, villager);

		profession(test, villager, VillagerProfession.LIBRARIAN);
		expectResult(test, CardItem.Result.WRONG_JOB, registry, villager);
		profession(test, villager, VillagerProfession.FARMER);
		villager.setAge(-1000);
		expectResult(test, CardItem.Result.WRONG_JOB, registry, villager);
		villager.setAge(0);

		Vec3 center = Vec3.atCenterOf(registry.pos());
		villager.setPos(center.add(16.1, 0, 0));
		expectResult(test, CardItem.Result.TOO_FAR, registry, villager);
		villager.setPos(center.add(15.9, 0, 0));
		expectResult(test, CardItem.Result.ADDED, registry, villager);
		// 멀리 있어도 푸는 것은 된다
		villager.setPos(center.add(30, 0, 0));
		expectResult(test, CardItem.Result.REMOVED, registry, villager);
		villager.setPos(center);

		GlobalPos nothing = GlobalPos.of(registry.dimension(), registry.pos().above(2));
		expectResult(test, CardItem.Result.REGISTRY_MISSING, nothing, villager);
		clean(test, villager);
	}

	@GameTest
	public void sixteenPerRegistry(final GameTestHelper test) {
		GlobalPos first = place(test, REGISTRY, Job.FARMER);
		GlobalPos second = place(test, REGISTRY.above(2), Job.FARMER);
		List<Villager> villagers = new ArrayList<>();
		for (int i = 0; i < 17; i++) {
			villagers.add(farmer(test));
			expectResult(test, i < 16 ? CardItem.Result.ADDED : CardItem.Result.FULL, first, villagers.get(i));
		}

		Villager last = villagers.get(16);
		expectResult(test, CardItem.Result.ADDED, second, last);
		expectResult(test, CardItem.Result.FULL, first, last);
		expect(test, second.equals(book(test).homeOf(last.getUUID())), "옮겨 가지 못하면 원래 등록소에 남아야 한다");
		// 다른 등록소에 연결한 등록증을 쓰면 옮겨 간다
		expectResult(test, CardItem.Result.ADDED, second, villagers.getFirst());
		expect(test, book(test).members(first).size() == 15 && book(test).members(second).size() == 2, "옮겨 간 만큼 자리가 비어야 한다");
		clean(test, villagers.toArray(Villager[]::new));
	}

	// ---- 명단 ----

	@GameTest
	public void breakingFreesEveryone(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager one = farmer(test);
		Villager two = farmer(test);
		CardItem.toggle(test.getLevel(), registry, one);
		CardItem.toggle(test.getLevel(), registry, two);
		test.getLevel().destroyBlock(registry.pos(), false);
		expect(test, book(test).members(registry).isEmpty() && book(test).homeOf(one.getUUID()) == null, "부수면 모두 풀려야 한다");
		place(test, REGISTRY, Job.FARMER);
		expect(test, book(test).members(registry).isEmpty(), "다시 놓아도 비어 있어야 한다");
		clean(test, one, two);
	}

	@GameTest
	public void deathAndInfectionRemove(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager infected = farmer(test);
		Villager killed = farmer(test);
		Villager unloaded = farmer(test);
		List.of(infected, killed, unloaded).forEach(villager -> CardItem.toggle(test.getLevel(), registry, villager));
		Zombie zombie = test.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT);
		expect(test, zombie.convertVillagerToZombieVillager(test.getLevel(), infected), "좀비 주민이 되어야 한다");
		expect(test, book(test).homeOf(infected.getUUID()) == null, "좀비가 되면 등록이 풀려야 한다");
		killed.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
		expect(test, book(test).homeOf(killed.getUUID()) == null, "죽으면 등록이 풀려야 한다");
		unloaded.remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
		expect(test, registry.equals(book(test).homeOf(unloaded.getUUID())), "불러오기가 끝난 것뿐이면 등록이 남아야 한다");
		Seller seller = RegistryTrade.view(test.getLevel(), registry, player(test)).getFirst();
		expect(test, seller.state() == Seller.State.ABSENT && seller.offers().isEmpty(), "명단에는 남고 거래는 빠져야 한다");
		book(test).removeAll(registry);
		test.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.ZombieVillager.class, zombie.getBoundingBox().inflate(4)).forEach(net.minecraft.world.entity.Entity::discard);
		zombie.discard();
		test.succeed();
	}

	@GameTest
	public void listSurvivesSaving(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager villager = farmer(test);
		villager.setCustomName(net.minecraft.network.chat.Component.literal("철수"));
		CardItem.toggle(test.getLevel(), registry, villager);
		var ops = RegistryOps.create(JsonOps.INSTANCE, test.getLevel().registryAccess());
		var codec = RegistryBook.TYPE.codec();
		RegistryBook read = codec.parse(ops, codec.encodeStart(ops, book(test)).getOrThrow()).getOrThrow();
		expect(test, registry.equals(read.homeOf(villager.getUUID())), "저장하고 읽어도 등록이 남아야 한다");
		expect(test, read.members(registry).getFirst().name().getString().equals("철수"), "이름도 남아야 한다");
		clean(test, villager);
	}

	/** 동전 모드에 함께 있던 때의 블록, 아이템, 연결 정보를 새 이름으로 읽는다. */
	@GameTest
	public void oldNamesStillWork(final GameTestHelper test) {
		for (String name : List.of("farmer_registry", "cook_registry", "auto_trader", "guard_post", "granary", "family_home", "shelter")) {
			Block block = BuiltInRegistries.BLOCK.getValue(GrindsetVillager.oldId(name));
			expect(test, BuiltInRegistries.BLOCK.getKey(block).equals(GrindsetVillager.id(name)), "옛 블록 이름을 알아야 한다: " + name + " -> " + block);
			expect(test, BuiltInRegistries.ITEM.getValue(GrindsetVillager.oldId(name)) == block.asItem(), "옛 아이템 이름을 알아야 한다: " + name);
		}

		for (String name : List.of("auto_trader", "guard_post", "granary", "family_home")) {
			expect(test, BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(GrindsetVillager.oldId(name)) != null, "내용물도 읽어야 한다: " + name);
		}

		expect(test, BuiltInRegistries.ITEM.getValue(GrindsetVillager.oldId("registration_card")) == RegistryContent.CARD, "옛 등록증을 알아야 한다");
		expect(test, BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(GrindsetVillager.oldId("registry_link")) == RegistryContent.LINK, "등록증의 연결도 알아야 한다");
		test.succeed();
	}

	/** 나누기 전에 저장한 명단 파일을 새 이름으로 옮겨 온다. */
	@GameTest
	public void oldListIsMovedOver(final GameTestHelper test) throws java.io.IOException {
		GlobalPos registry = GlobalPos.of(test.getLevel().dimension(), test.absolutePos(REGISTRY));
		Villager villager = farmer(test);
		var registries = test.getLevel().registryAccess();
		var fixer = net.minecraft.util.datafix.DataFixers.getDataFixer();
		var oldType = new SavedDataType<>(GrindsetVillager.oldId("villager_registries"), RegistryBook.TYPE.constructor(), RegistryBook.TYPE.codec(), null);
		java.nio.file.Path folder = java.nio.file.Files.createTempDirectory("villager-registries");
		try (var storage = new SavedDataStorage(folder, fixer, registries)) {
			RegistryBook old = storage.computeIfAbsent(oldType);
			old.add(registry, villager, 16);
			storage.saveAndJoin();
		}

		for (String when : List.of("처음", "옮긴 뒤 다시")) {
			try (var storage = new SavedDataStorage(folder, fixer, registries)) {
				RegistryBook moved = RegistryBook.open(storage);
				expect(test, registry.equals(moved.homeOf(villager.getUUID())), when + " 열어도 명단이 있어야 한다");
				if (when.equals("처음")) {
					storage.saveAndJoin();
				} else {
					expect(test, storage.get(RegistryBook.TYPE) == moved, "새 이름으로 저장되어 있어야 한다");
				}
			}
		}

		try (var files = java.nio.file.Files.walk(folder)) {
			files.sorted(java.util.Comparator.reverseOrder()).forEach(file -> file.toFile().delete());
		}

		villager.discard();
		test.succeed();
	}

	// ---- 모아 거래하기 ----

	@GameTest
	public void sameTradesMergeCheapestFirst(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager expensive = farmer(test, bread(5, 4), sell(Items.WHEAT, 20, 3));
		Villager cheap = farmer(test, sell(Items.CARROT, 22, 5), bread(3, 2));
		Villager soldOut = farmer(test, bread(1, 0));
		List.of(expensive, cheap, soldOut).forEach(villager -> CardItem.toggle(test.getLevel(), registry, villager));
		ServerPlayer player = player(test);
		List<Seller> sellers = RegistryTrade.view(test.getLevel(), registry, player);
		List<TradeRow> rows = TradeRow.merge(sellers);
		expect(test, rows.size() == 3, "빵, 밀, 당근 세 줄이어야 한다: " + rows.size());
		TradeRow bread = rows.getFirst();
		expect(test, bread.parts().size() == 3 && bread.stock() == 6, "재고를 더해야 한다: " + bread.stock());
		expect(test, bread.best().villager().equals(cheap.getUUID()), "품절되지 않은 가장 싼 주민이 먼저여야 한다");
		expect(test, TradeRow.of(sellers.get(2)).size() == 1 && TradeRow.of(sellers.getFirst()).size() == 2, "주민별 보기는 각자의 거래만 보여야 한다");

		Inventory inventory = player.getInventory();
		inventory.add(cash(64));
		int traded = trade(test, registry, player, cheap, 1, true, true, 3);
		// 싼 주민에게 3씩 2번, 품절되면 비싼 주민에게 5씩 4번
		expect(test, traded == 6 && count(inventory, Items.BREAD) == 6, "모든 재고를 사야 한다: " + traded);
		expect(test, money(inventory) == worth(64 - (3 * 2 + 5 * 4)), "주민마다 자기 값을 받아야 한다: " + money(inventory));
		expect(test, cheap.getOffers().get(1).isOutOfStock() && expensive.getOffers().getFirst().isOutOfStock(), "둘 다 품절이어야 한다");
		expect(test, !cheap.isTrading() && !expensive.isTrading(), "거래가 끝나면 주민을 놓아주어야 한다");
		rows = TradeRow.merge(RegistryTrade.view(test.getLevel(), registry, player));
		expect(test, rows.getLast().best().offer().getResult().is(Items.BREAD), "품절된 거래는 맨 아래여야 한다");
		clean(test, expensive, cheap, soldOut);
	}

	@GameTest
	public void tradingStopsWithoutMoneyOrRoom(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager cheap = farmer(test, bread(3, 10));
		Villager expensive = farmer(test, bread(5, 10));
		List.of(cheap, expensive).forEach(villager -> CardItem.toggle(test.getLevel(), registry, villager));
		ServerPlayer player = player(test);
		Inventory inventory = player.getInventory();
		inventory.add(cash(10));
		expect(test, trade(test, registry, player, cheap, 0, true, false, 3) == 1, "한 번이면 한 번만 거래해야 한다");
		expect(test, trade(test, registry, player, cheap, 0, true, true, 3) == 2, "돈이 떨어지면 멈춰야 한다");
		expect(test, money(inventory) == worth(1) && expensive.getOffers().getFirst().getUses() == 0, "돈이 모자라면 비싼 주민에게 넘어가지 않아야 한다");

		inventory.clearContent();
		inventory.add(cash(64));
		inventory.add(cash(64));
		inventory.add(new ItemStack(Items.BREAD, 62));
		fill(inventory, Items.DIRT);
		expect(test, trade(test, registry, player, cheap, 0, true, true, 3) == 2, "자리가 없으면 멈춰야 한다");
		expect(test, money(inventory) == worth(128 - 6), "산 만큼만 내야 한다: " + money(inventory));
		int dropped = test.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4)).size();
		expect(test, dropped == 0, "바닥에 떨어진 것이 없어야 한다: " + dropped);

		// 주민별 보기에서는 고른 주민하고만 거래한다
		inventory.clearContent();
		inventory.add(cash(64));
		expect(test, trade(test, registry, player, expensive, 0, false, true, 5) == 10 && cheap.getOffers().getFirst().getUses() == 5, "고른 주민하고만 거래해야 한다");
		clean(test, cheap, expensive);
	}

	@GameTest
	public void pricesMatchThePlayer(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager villager = farmer(test, bread(20, 10));
		CardItem.toggle(test.getLevel(), registry, villager);
		ServerPlayer hero = player(test);
		hero.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1000, 0));
		hero.getInventory().add(cash(64));
		int price = RegistryTrade.view(test.getLevel(), registry, hero).getFirst().offers().getFirst().getCostA().getCount();
		int normal = RegistryTrade.view(test.getLevel(), registry, player(test)).getFirst().offers().getFirst().getCostA().getCount();
		expect(test, price == 14 && normal == 20, "마을의 영웅만 싸게 보여야 한다: " + price + ", " + normal);
		expect(test, trade(test, registry, hero, villager, 0, true, false, price) == 1 && count(hero.getInventory(), silver()) == 50, "보인 값만큼 내야 한다");
		expect(test, villager.getOffers().getFirst().getSpecialPriceDiff() == 0, "할인이 주민에게 남지 않아야 한다");
		expect(test, trade(test, registry, hero, villager, 0, true, true, price - 1) == 0, "본 값보다 비싸졌으면 거래하지 않아야 한다");

		villager.setTradingPlayer(player(test));
		expect(test, RegistryTrade.view(test.getLevel(), registry, hero).getFirst().state() == Seller.State.BUSY, "다른 사람이 거래 중이면 알려야 한다");
		expect(test, trade(test, registry, hero, villager, 0, true, true, 64) == 0 && villager.isTrading(), "다른 사람의 거래를 끊지 않아야 한다");
		villager.setTradingPlayer(null);
		// 옆으로 옮기면 불러오지 않은 청크로 넘어갈 수 있다
		villager.setPos(Vec3.atCenterOf(registry.pos()).add(0, 17, 0));
		expect(test, RegistryTrade.view(test.getLevel(), registry, hero).getFirst().state() == Seller.State.FAR, "멀면 범위 밖이어야 한다");
		expect(test, trade(test, registry, hero, villager, 0, true, true, 64) == 0, "멀면 거래할 수 없어야 한다");
		clean(test, villager);
	}

	@GameTest
	public void menuShowsAndRemoves(final GameTestHelper test) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		Villager villager = farmer(test, bread(3, 10), sell(Items.WHEAT, 20, 3));
		CardItem.toggle(test.getLevel(), registry, villager);
		ServerPlayer player = player(test);
		player.getInventory().add(cash(9));
		RegistryMenu menu = new RegistryMenu(3, player.getInventory(), test.getLevel(), registry.pos(), Job.FARMER);
		player.containerMenu = menu;
		menu.broadcastChanges();
		expect(test, menu.sellers().size() == 1 && menu.sellers().getFirst().offers().size() == 2, "열면 명단과 거래가 있어야 한다");

		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
		RegistryViewPayload.CODEC.encode(buffer, new RegistryViewPayload(3, menu.sellers()));
		Seller sent = RegistryViewPayload.CODEC.decode(buffer).sellers().getFirst();
		expect(test, sent.id().equals(villager.getUUID()) && sent.offers().getFirst().getCostA().getCount() == 3 && buffer.readableBytes() == 0,
			"클라이언트로 보내도 같아야 한다");

		RegistryTradePayload once = new RegistryTradePayload(3, villager.getUUID(), 0, true, false, (int)worth(3));
		expect(test, menu.trade(once) == 1, "화면에서 거래할 수 있어야 한다");
		menu.broadcastChanges();
		expect(test, menu.sellers().getFirst().offers().getFirst().getUses() == 1, "거래한 뒤 바로 다시 보여야 한다");

		player.setPos(player.position().add(30, 0, 0));
		expect(test, !menu.stillValid(player) && menu.trade(once) == 0, "등록소에서 멀어지면 거래할 수 없어야 한다");
		player.setPos(player.position().add(-30, 0, 0));
		menu.removeMember(villager.getUUID());
		expect(test, book(test).members(registry).isEmpty(), "명단에서 뺄 수 있어야 한다");
		place(test, REGISTRY, Job.MASON);
		expect(test, !menu.stillValid(player), "다른 등록소로 바뀌면 화면이 닫혀야 한다");
		clean(test, villager);
	}

	// ---- 도우미 ----

	static RegistryBook book(final GameTestHelper test) {
		return RegistryBook.get(test.getLevel().getServer());
	}

	static GlobalPos place(final GameTestHelper test, final BlockPos pos, final Job job) {
		test.setBlock(pos, RegistryContent.BLOCKS.get(job));
		return GlobalPos.of(test.getLevel().dimension(), test.absolutePos(pos));
	}

	static Villager farmer(final GameTestHelper test, final MerchantOffer... offers) {
		Villager villager = test.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT);
		profession(test, villager, VillagerProfession.FARMER);
		if (offers.length > 0) {
			villager.getOffers().clear();
			villager.getOffers().addAll(Arrays.asList(offers));
		}

		return villager;
	}

	/** 주민 경험치를 주지 않아 레벨이 오르지 않는 거래. */
	static MerchantOffer bread(final int emeralds, final int stock) {
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(Items.BREAD), stock, 0, 0.05F);
	}

	static MerchantOffer sell(final Item item, final int count, final int stock) {
		return new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD), stock, 0, 0.05F);
	}

	private static int trade(
		final GameTestHelper test, final GlobalPos registry, final ServerPlayer player, final Villager villager, final int offer,
		final boolean merged, final boolean many, final int shownPrice
	) {
		// 시험에서는 에메랄드 개수로 적고, 보낼 때는 화면처럼 금액으로 바꾼다
		boolean money = Money.get().isMoney(villager.getOffers().get(offer).getCostA());
		int price = money ? (int)worth(shownPrice) : shownPrice;
		return RegistryTrade.trade(test.getLevel(), registry, player, new RegistryTradePayload(0, villager.getUUID(), offer, merged, many, price));
	}

	private static InteractionResult useOn(final ServerPlayer player, final Villager villager) {
		return UseEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, villager, null);
	}

	private static void link(final GameTestHelper test, final ServerPlayer player, final ItemStack card, final BlockPos registry) {
		BlockPos pos = test.absolutePos(registry);
		BlockState state = test.getLevel().getBlockState(pos);
		state.useItemOn(card, test.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static void expectResult(final GameTestHelper test, final CardItem.Result wanted, final GlobalPos link, final Villager villager) {
		CardItem.Result result = CardItem.toggle(test.getLevel(), link, villager);
		expect(test, result == wanted, wanted + "이어야 하는데 " + result);
	}

	private static void clean(final GameTestHelper test, final Villager... villagers) {
		Arrays.asList(villagers).forEach(Villager::discard);
		test.setBlock(REGISTRY, Blocks.AIR);
		test.setBlock(REGISTRY.above(2), Blocks.AIR);
		test.succeed();
	}
}
