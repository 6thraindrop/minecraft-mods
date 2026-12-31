package grindset.test;

import static grindset.test.TestKit.worth;
import static grindset.test.TestKit.money;
import static grindset.test.TestKit.silver;
import static grindset.test.TestKit.gold;
import static grindset.test.TestKit.cash;
import static grindset.test.TestKit.count;
import static grindset.test.TestKit.craft;
import static grindset.test.TestKit.expect;
import static grindset.test.TestKit.player;
import static grindset.test.RegistryTest.book;
import static grindset.test.RegistryTest.bread;
import static grindset.test.RegistryTest.farmer;
import static grindset.test.RegistryTest.place;
import static grindset.test.RegistryTest.sell;

import grindset.auto.AutoTraderBlock;
import grindset.auto.AutoTraderBlockEntity;
import grindset.auto.AutoTraderContent;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderSelectPayload;
import grindset.auto.AutoTraderViewPayload;
import grindset.auto.Status;
import grindset.money.Money;
import grindset.registry.CardItem;
import grindset.registry.Job;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 자동 거래기의 거래, 깔때기, 멈춤 이유, 돈과 경험치를 확인한다. */
public class AutoTraderTest {
	private static final BlockPos REGISTRY = new BlockPos(4, 2, 4);
	private static final BlockPos TRADER = new BlockPos(5, 2, 4);

	@GameTest
	public void crafting(final GameTestHelper test) {
		Item gold = gold();
		ItemStack made = craft(test, gold, Items.AIR, gold, Items.HOPPER, Items.EMERALD, Items.HOPPER, gold, Items.CHEST, gold);
		expect(test, made.is(AutoTraderContent.BLOCK.asItem()) && made.getCount() == 1, "자동 거래기를 만들어야 한다: " + made);
		List<ItemStack> drops = Block.getDrops(AutoTraderContent.BLOCK.defaultBlockState(), test.getLevel(), test.absolutePos(TRADER), null, null, ItemStack.EMPTY);
		expect(test, drops.size() == 1 && drops.getFirst().is(made.getItem()), "부수면 하나가 나와야 한다: " + drops);
		expect(test, AutoTraderContent.BLOCK.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "도끼로 빨리 부서져야 한다");
		test.succeed();
	}

	// ---- 거래와 깔때기 ----

	@GameTest(maxTicks = 260)
	public void buysCheapestThroughHoppers(final GameTestHelper test) {
		Villager expensive = farmer(test, bread(3, 16));
		Villager cheap = farmer(test, sell(Items.CARROT, 22, 5), bread(2, 2));
		AutoTraderBlockEntity trader = setUp(test, expensive, cheap);
		trader.select(bread(3, 16));
		Container above = hopper(test, TRADER.above());
		Container below = hopper(test, TRADER.below());
		above.setItem(0, new ItemStack(Items.DIRT, 5));
		above.setItem(1, cash(20));
		// 깔때기는 8틱에 하나씩 옮긴다
		test.runAtTickTime(220, () -> {
			// 에메랄드 20개로 2개짜리 2번, 3개짜리 5번을 사면 1개가 남는다
			expect(test, cheap.getOffers().get(1).getUses() == 2 && expensive.getOffers().getFirst().getUses() == 5,
				"싼 주민부터 사야 한다: " + cheap.getOffers().get(1).getUses() + ", " + expensive.getOffers().getFirst().getUses());
			expect(test, countIn(below, Items.BREAD) == 7, "산 빵이 아래 깔때기로 나와야 한다: " + countIn(below, Items.BREAD));
			expect(test, trader.balance() == worth(1) && coinsIn(below) == 0, "사는 거래의 잔액은 깔때기로 나오지 않아야 한다: " + trader.balance());
			expect(test, countIn(above, Items.DIRT) == 5 && coinsIn(above) == 0, "필요한 것만 들어가야 한다");
			expect(test, trader.status() == Status.NO_MONEY, "돈이 모자라 멈춰야 한다: " + trader.status());
			clean(test, expensive, cheap);
		});
	}

	@GameTest(maxTicks = 200)
	public void sellsAndExportsOnlyEarnedMoney(final GameTestHelper test) {
		Villager villager = farmer(test, sell(Items.WHEAT, 20, 16));
		AutoTraderBlockEntity trader = setUp(test, villager);
		trader.select(sell(Items.WHEAT, 20, 16));
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(2));
		trader.setItem(0, new ItemStack(Items.WHEAT, 50));
		Container above = hopper(test, TRADER.above());
		Container below = hopper(test, TRADER.below());
		above.setItem(0, cash(3));
		above.setItem(1, new ItemStack(Items.WHEAT, 3));
		test.runAtTickTime(120, () -> {
			expect(test, villager.getOffers().getFirst().getUses() == 2, "밀 53개로 두 번 팔아야 한다: " + villager.getOffers().getFirst().getUses());
			expect(test, countIn(below, silver()) == 2 && coinsIn(below) == worth(2), "번 돈 2개가 나와야 한다: " + coinsIn(below));
			expect(test, trader.balance() == worth(2), "넣어 둔 돈은 남아야 한다: " + trader.balance());
			expect(test, countIn(above, silver()) == 3 && countIn(above, Items.WHEAT) == 0, "파는 거래에는 돈이 들어가지 않아야 한다");
			expect(test, trader.getItem(0).getCount() == 13 && trader.status() == Status.NO_MATERIAL, "밀 13개가 남고 멈춰야 한다: " + trader.status());

			// 번 돈이 남은 채로 사는 거래로 바꿔도 새지 않아야 한다
			test.setBlock(TRADER.below(), Blocks.AIR);
			trader.setItem(0, new ItemStack(Items.WHEAT, 40));
		});
		test.runAtTickTime(150, () -> {
			expect(test, trader.balance() == worth(4) && !trader.getItem(AutoTraderBlockEntity.MONEY_OUT).isEmpty(), "번 돈이 깔때기를 기다려야 한다: " + trader.balance());
			trader.select(bread(9, 1));
			expect(test, trader.balance() == worth(4) && trader.getItem(AutoTraderBlockEntity.MONEY_OUT).isEmpty(), "거래를 바꿔도 잔액은 같고 깔때기 칸은 비어야 한다");
			clean(test, villager);
		});
	}

	@GameTest(maxTicks = 100)
	public void tradesEveryEightTicks(final GameTestHelper test) {
		Villager villager = farmer(test, bread(1, 64));
		AutoTraderBlockEntity trader = setUp(test, villager);
		trader.select(bread(1, 64));
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(64));
		int[] before = {0};
		test.runAtTickTime(20, () -> before[0] = villager.getOffers().getFirst().getUses());
		test.runAtTickTime(60, () -> {
			int done = villager.getOffers().getFirst().getUses() - before[0];
			expect(test, done == 5, "40틱에 5번 거래해야 한다: " + done);
			clean(test, villager);
		});
	}

	@GameTest(maxTicks = 60)
	public void paysFullPriceWithoutLimit(final GameTestHelper test) {
		// 수요 4로 20이 24가 됐고, 앞사람이 받은 할인이 남아 있다
		MerchantOffer raised = new MerchantOffer(new ItemCost(Items.EMERALD, 20), Optional.empty(), new ItemStack(Items.BREAD), 0, 1, 0, 0.05F, 4);
		raised.setSpecialPriceDiff(-15);
		Villager villager = farmer(test, raised);
		AutoTraderBlockEntity trader = setUp(test, villager);
		trader.select(bread(20, 1));
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(64));
		test.runAtTickTime(30, () -> {
			expect(test, trader.balance() == worth(64 - 24), "할인 없이 오른 값을 내야 한다: " + trader.balance());
			expect(test, trader.trade().getCostA().getCount() == 24, "화면의 값도 지금 값이어야 한다");
			clean(test, villager);
		});
	}

	// ---- 멈춤 ----

	@GameTest(maxTicks = 300)
	public void tellsWhyItStopped(final GameTestHelper test) {
		Villager villager = farmer(test, bread(1, 1000));
		BlockPos comparator = TRADER.east();
		test.setBlock(comparator.below(), Blocks.STONE);
		test.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, Direction.WEST));
		AutoTraderBlockEntity trader = setUp(test, villager);
		test.runAtTickTime(20, () -> {
			expectStatus(test, trader, Status.NOT_READY);
			trader.select(bread(1, 1));
		});
		test.runAtTickTime(40, () -> {
			expectStatus(test, trader, Status.NO_MONEY);
			trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(64));
		});
		test.runAtTickTime(60, () -> {
			expectStatus(test, trader, Status.TRADING);
			test.setBlock(TRADER.above(), Blocks.REDSTONE_BLOCK);
		});
		int[] uses = {0};
		test.runAtTickTime(80, () -> {
			expectStatus(test, trader, Status.POWERED);
			uses[0] = villager.getOffers().getFirst().getUses();
		});
		test.runAtTickTime(100, () -> {
			expect(test, villager.getOffers().getFirst().getUses() == uses[0], "신호를 받는 동안 거래하지 않아야 한다");
			test.setBlock(TRADER.above(), Blocks.AIR);
			for (int slot = 3; slot < 6; slot++) {
				trader.setItem(slot, new ItemStack(Items.DIRT, 64));
			}
		});
		long[] money = {0};
		test.runAtTickTime(120, () -> {
			expectStatus(test, trader, Status.NO_ROOM);
			money[0] = trader.balance();
			villager.getOffers().getFirst().setToOutOfStock();
		});
		test.runAtTickTime(140, () -> {
			expectStatus(test, trader, Status.SOLD_OUT);
			expect(test, trader.balance() == money[0], "멈춘 동안 돈이 줄지 않아야 한다");
			villager.getOffers().getFirst().resetUses();
			trader.setItem(3, ItemStack.EMPTY);
		});
		test.runAtTickTime(160, () -> {
			expectStatus(test, trader, Status.TRADING);
			villager.setPos(Vec3.atCenterOf(test.absolutePos(REGISTRY)).add(20, 0, 0));
		});
		test.runAtTickTime(180, () -> {
			expectStatus(test, trader, Status.NOT_READY);
			test.setBlock(comparator, Blocks.AIR);
			clean(test, villager);
		});
	}

	/** 거래하던 중에 저장된 거래기를 다시 불러왔는데 등록소가 없는 경우. */
	@GameTest(maxTicks = 60)
	public void lightIsRightAfterLoading(final GameTestHelper test) {
		BlockPos comparator = TRADER.east();
		test.setBlock(comparator.below(), Blocks.STONE);
		test.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, Direction.WEST));
		test.setBlock(TRADER, AutoTraderContent.BLOCK.defaultBlockState().setValue(AutoTraderBlock.TRADING, true));
		AutoTraderBlockEntity trader = (AutoTraderBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER));
		// 저장된 비교기 신호는 거래하던 때의 0이다
		var output = (net.minecraft.world.level.block.entity.ComparatorBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(comparator));
		output.setOutputSignal(0);
		test.runAtTickTime(20, () -> {
			expectStatus(test, trader, Status.NOT_READY);
			test.setBlock(comparator, Blocks.AIR);
			clean(test);
		});
	}

	// ---- 경험치와 철거 ----

	@GameTest(maxTicks = 200)
	public void halfExperienceIsKept(final GameTestHelper test) {
		// 주민 경험치 2를 주는 거래 10번이면 20이라 도중에 2레벨이 된다
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.BREAD), 10, 2, 0.05F);
		Villager villager = farmer(test, offer);
		AutoTraderBlockEntity trader = setUp(test, villager);
		trader.select(offer);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(12));
		test.runAtTickTime(120, () -> {
			expect(test, offer.getUses() == 10 && villager.getVillagerXp() == 20 && villager.getVillagerData().level() == 2, "주민 경험치와 레벨은 올라야 한다");
			expect(test, orbs(test) == 0, "거래하는 동안 구슬이 나오지 않아야 한다");
			// 바닐라는 한 번에 3~6이고 레벨이 오르면 5를 더 준다. 26.2까지는 거래가 끝나야 레벨이 올라서, 그때까지 거래마다 5를 더 준다
			int stored = trader.xp();
			expect(test, stored >= 35 / 2 && stored <= 90 / 2, "절반이 모여야 한다: " + stored);

			ServerPlayer player = player(test);
			AutoTraderMenu menu = open(player, trader);
			menu.clicked(3, 0, ContainerInput.QUICK_MOVE, player);
			expect(test, count(player.getInventory(), Items.BREAD) == 10, "빵을 꺼내야 한다");
			expect(test, orbs(test) == stored && trader.xp() == 0, "꺼내면 모인 경험치를 받아야 한다: " + orbs(test) + ", " + stored);
			menu.clickMenuButton(player, AutoTraderMenu.WITHDRAW_ALL);
			expect(test, orbs(test) == stored && money(player.getInventory()) == worth(2), "두 번 받지 않아야 한다");
			clean(test, villager);
		});
	}

	@GameTest(maxTicks = 100)
	public void breakingDropsEverything(final GameTestHelper test) {
		Villager villager = farmer(test, sell(Items.WHEAT, 20, 16));
		AutoTraderBlockEntity trader = setUp(test, villager);
		trader.select(sell(Items.WHEAT, 20, 16));
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(3));
		trader.setItem(0, new ItemStack(Items.WHEAT, 50));
		test.runAtTickTime(40, () -> {
			int xp = trader.xp();
			expect(test, trader.balance() == worth(5) && xp >= 3, "두 번 팔아 5개가 있어야 한다: " + trader.balance());
			test.getLevel().destroyBlock(test.absolutePos(TRADER), false);
			List<ItemStack> drops = drops(test);
			long money = drops.stream().mapToLong(Money.get()::value).sum();
			int wheat = drops.stream().filter(stack -> stack.is(Items.WHEAT)).mapToInt(ItemStack::getCount).sum();
			expect(test, money == worth(5) && wheat == 10, "돈과 재료가 그대로 나와야 한다: " + money + ", " + wheat);
			expect(test, orbs(test) == xp, "모인 경험치도 나와야 한다: " + orbs(test) + ", " + xp);
			clean(test, villager);
		});
	}

	@GameTest
	public void clearingLeavesNothing(final GameTestHelper test) {
		AutoTraderBlockEntity trader = setUp(test);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(50));
		trader.withdraw(player(test), Money.get().payout(), 0);
		expect(test, trader.balance() == worth(50), "잔액이 있어야 한다");
		// clone move 명령은 내용물을 비운 다음 블록을 없앤다
		trader.clearContent();
		test.getLevel().destroyBlock(test.absolutePos(TRADER), false);
		expect(test, drops(test).isEmpty(), "비운 뒤에는 아무것도 나오지 않아야 한다: " + drops(test));
		clean(test);
	}

	/** 크리에이티브에서 게임은 가방에 들어가지 않은 것을 없앤다. */
	@GameTest
	public void fullCreativeBagKeepsMoney(final GameTestHelper test) {
		AutoTraderBlockEntity trader = setUp(test);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(50));
		ServerPlayer player = player(test);
		player.getAbilities().instabuild = true;
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
		}

		trader.withdraw(player, Money.get().payout(), 50);
		expect(test, trader.balance() == worth(50), "자리가 없으면 잔액이 그대로여야 한다: " + trader.balance());
		player.getInventory().setItem(5, ItemStack.EMPTY);
		trader.withdraw(player, Money.get().payout(), 50);
		expect(test, trader.balance() == 0 && count(player.getInventory(), silver()) == 50, "자리가 있으면 받아야 한다: " + trader.balance());
		clean(test);
	}

	@GameTest
	public void survivesSaving(final GameTestHelper test) {
		AutoTraderBlockEntity trader = setUp(test);
		trader.select(bread(3, 16));
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(50));
		trader.setItem(4, new ItemStack(Items.BREAD, 7));
		var registries = test.getLevel().registryAccess();
		var tag = trader.saveWithFullMetadata(registries);
		AutoTraderBlockEntity read = new AutoTraderBlockEntity(trader.getBlockPos(), trader.getBlockState());
		read.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
		expect(test, read.balance() == worth(50) && read.getItem(4).getCount() == 7, "돈과 물건이 남아야 한다: " + read.balance());
		// 다른 화폐로 저장한 것과, 화폐를 적지 않던 동전 모드 때의 것
		tag.putInt("PerEmerald", 30);
		tag.putLong("Money", 1500);
		tag.putLong("Earned", 60);
		tag.remove("Items");
		read.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
		expect(test, read.balance() == worth(52), "화폐가 바뀌면 에메랄드 값으로 바꾸어야 한다: " + read.balance());
		tag.remove("PerEmerald");
		tag.putLong("Money", 500);
		tag.putLong("Earned", 0);
		read.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
		expect(test, read.balance() == worth(50), "예전 동전 500은 에메랄드 50개여야 한다: " + read.balance());
		expect(test, read.trade() != null && read.trade().getCostA().getCount() == 3 && read.trade().getResult().is(Items.BREAD), "고른 거래가 남아야 한다");
		clean(test);
	}

	// ---- 화면 ----

	@GameTest
	public void menuSelectsAndMovesMoney(final GameTestHelper test) {
		Villager villager = farmer(test, bread(3, 10), sell(Items.WHEAT, 20, 3));
		AutoTraderBlockEntity trader = setUp(test, villager);
		GlobalPos second = place(test, TRADER.above(), Job.FARMER);
		ServerPlayer player = player(test);
		player.getInventory().add(new ItemStack(Items.WHEAT, 30));
		player.getInventory().add(cash(30));
		AutoTraderMenu menu = open(player, trader);
		menu.broadcastChanges();
		if (menu.sellers().isEmpty()) {
			menu.clickMenuButton(player, AutoTraderMenu.NEXT_REGISTRY);
			menu.broadcastChanges();
		}

		expect(test, menu.sellers().size() == 1 && menu.view().registries() == 2, "닿은 등록소 둘 가운데 주민이 있는 쪽을 볼 수 있어야 한다");
		GlobalPos first = trader.registry();
		menu.clickMenuButton(player, AutoTraderMenu.NEXT_REGISTRY);
		expect(test, second.equals(trader.registry()), "다음 등록소로 바뀌어야 한다");
		menu.clickMenuButton(player, AutoTraderMenu.NEXT_REGISTRY);
		expect(test, first.equals(trader.registry()), "다시 돌아와야 한다");

		int wheat = slotOf(menu, Items.WHEAT);
		menu.clicked(wheat, 0, ContainerInput.QUICK_MOVE, player);
		expect(test, trader.getItem(0).isEmpty(), "거래를 고르기 전에는 재료가 들어가지 않아야 한다");
		menu.select(player, new AutoTraderSelectPayload(menu.containerId, villager.getUUID(), 99));
		expect(test, trader.trade() == null, "없는 거래는 고를 수 없어야 한다");
		menu.select(player, new AutoTraderSelectPayload(menu.containerId, villager.getUUID(), 1));
		menu.clicked(slotOf(menu, Items.WHEAT), 0, ContainerInput.QUICK_MOVE, player);
		expect(test, trader.getItem(0).is(Items.WHEAT) && trader.getItem(0).getCount() == 30, "고른 거래의 재료는 들어가야 한다");

		menu.clicked(slotOf(menu, silver()), 0, ContainerInput.QUICK_MOVE, player);
		expect(test, trader.balance() == worth(30), "돈을 넣으면 잔액이 되어야 한다: " + trader.balance());
		int unit = Money.get().units().indexOf(Money.get().payout());
		menu.clickMenuButton(player, AutoTraderMenu.withdrawButton(unit, false));
		expect(test, count(player.getInventory(), silver()) == 1 && trader.balance() == worth(29), "하나만 꺼낼 수 있어야 한다: " + trader.balance());
		menu.clickMenuButton(player, AutoTraderMenu.withdrawButton(unit, true));
		expect(test, count(player.getInventory(), silver()) == 30 && trader.balance() == 0, "묶음으로 꺼낼 수 있어야 한다: " + trader.balance());

		menu.broadcastChanges();
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
		AutoTraderViewPayload.CODEC.encode(buffer, menu.view());
		AutoTraderViewPayload sent = AutoTraderViewPayload.CODEC.decode(buffer);
		expect(test, sent.trade().orElseThrow().getCostA().getCount() == 20 && buffer.readableBytes() == 0, "클라이언트로 보내도 같아야 한다");
		menu.clickMenuButton(player, AutoTraderMenu.CLEAR_TRADE);
		expect(test, trader.trade() == null, "고른 거래를 취소할 수 있어야 한다");
		clean(test, villager);
	}

	@GameTest
	public void fullInventoryKeepsMoneyInside(final GameTestHelper test) {
		AutoTraderBlockEntity trader = setUp(test);
		trader.setItem(AutoTraderBlockEntity.MONEY_IN, cash(50));
		ServerPlayer player = player(test);
		TestKit.fill(player.getInventory(), Items.DIRT);
		AutoTraderMenu menu = open(player, trader);
		menu.clickMenuButton(player, AutoTraderMenu.WITHDRAW_ALL);
		expect(test, trader.balance() == worth(50) && drops(test).isEmpty(), "자리가 없으면 돈이 그대로 남아야 한다: " + trader.balance());
		clean(test);
	}

	// ---- 도우미 ----

	private static AutoTraderBlockEntity setUp(final GameTestHelper test, final Villager... villagers) {
		GlobalPos registry = place(test, REGISTRY, Job.FARMER);
		for (Villager villager : villagers) {
			CardItem.Result result = CardItem.toggle(test.getLevel(), registry, villager);
			expect(test, result == CardItem.Result.ADDED, "등록되어야 한다: " + result);
		}

		test.setBlock(TRADER, AutoTraderContent.BLOCK);
		return (AutoTraderBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER));
	}

	private static Container hopper(final GameTestHelper test, final BlockPos pos) {
		test.setBlock(pos.below(), test.getBlockState(pos.below()).isAir() ? Blocks.STONE.defaultBlockState() : test.getBlockState(pos.below()));
		test.setBlock(pos, Blocks.HOPPER);
		return (Container)test.getLevel().getBlockEntity(test.absolutePos(pos));
	}

	private static AutoTraderMenu open(final ServerPlayer player, final AutoTraderBlockEntity trader) {
		AutoTraderMenu menu = (AutoTraderMenu)trader.createMenu(4, player.getInventory(), player);
		player.containerMenu = menu;
		return menu;
	}

	private static int slotOf(final AutoTraderMenu menu, final Item item) {
		for (int slot = 7; slot < menu.slots.size(); slot++) {
			if (menu.getSlot(slot).getItem().is(item)) {
				return slot;
			}
		}

		throw new IllegalStateException(item + " 없음");
	}

	private static int countIn(final Container container, final Item item) {
		int sum = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			sum += container.getItem(slot).is(item) ? container.getItem(slot).getCount() : 0;
		}

		return sum;
	}

	private static long coinsIn(final Container container) {
		long sum = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			sum += Money.get().value(container.getItem(slot));
		}

		return sum;
	}

	private static AABB area(final GameTestHelper test) {
		return new AABB(test.absolutePos(TRADER)).inflate(4);
	}

	/** 바닐라는 값이 같은 구슬을 하나로 합치고 개수만 늘린다. */
	private static int orbs(final GameTestHelper test) {
		return test.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(test)).stream().mapToInt(orb -> {
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, test.getLevel().registryAccess());
			orb.saveWithoutId(output);
			return orb.getValue() * output.buildResult().getIntOr("Count", 1);
		}).sum();
	}

	private static List<ItemStack> drops(final GameTestHelper test) {
		return test.getLevel().getEntitiesOfClass(ItemEntity.class, area(test)).stream().map(ItemEntity::getItem).toList();
	}

	private static void expectStatus(final GameTestHelper test, final AutoTraderBlockEntity trader, final Status wanted) {
		expect(test, trader.status() == wanted, wanted + "이어야 하는데 " + trader.status());
		boolean lit = test.getBlockState(TRADER).getValue(AutoTraderBlock.TRADING);
		expect(test, lit == (wanted == Status.TRADING), wanted + "일 때 불빛이 다르다");
		var comparator = (net.minecraft.world.level.block.entity.ComparatorBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER.east()));
		expect(test, comparator.getOutputSignal() == wanted.signal, wanted + "의 비교기 신호는 " + wanted.signal + "이어야 하는데 " + comparator.getOutputSignal());
	}

	private static void clean(final GameTestHelper test, final Villager... villagers) {
		for (Villager villager : villagers) {
			villager.discard();
		}

		book(test).removeAll(GlobalPos.of(test.getLevel().dimension(), test.absolutePos(REGISTRY)));
		for (BlockPos pos : List.of(TRADER.above(), TRADER.below(), TRADER, REGISTRY)) {
			if (test.getLevel().getBlockEntity(test.absolutePos(pos)) instanceof Container container) {
				container.clearContent();
			}

			test.setBlock(pos, Blocks.AIR);
		}

		test.getLevel().getEntitiesOfClass(ItemEntity.class, area(test)).forEach(ItemEntity::discard);
		test.getLevel().getEntitiesOfClass(ExperienceOrb.class, area(test)).forEach(ExperienceOrb::discard);
		test.succeed();
	}
}
