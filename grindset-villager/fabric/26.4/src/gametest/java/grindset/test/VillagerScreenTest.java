package grindset.test;

import grindset.auto.AutoTraderBlockEntity;
import grindset.auto.AutoTraderContent;
import grindset.auto.AutoTraderMenu;
import grindset.auto.Status;
import grindset.client.AutoTraderScreen;
import grindset.client.RegistryScreen;
import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.AABB;

/** 실제 게임을 켜서 마우스로 등록소와 자동 거래기, 일터 블록을 써 보고 서버와 클라이언트의 돈이 같은지 확인한다. */
public class VillagerScreenTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestServerContext server;
	private final java.util.List<String> failures = new java.util.ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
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
			// 이미 나와 있던 슬라임이 플레이어를 죽이지 않게 한다
			this.command("difficulty peaceful");
			this.command("time set day");
			this.command("tp @a 0 -60 0");
			// 모드를 넣기 전에 저장된 주민처럼 에메랄드 거래를 가진 농부
			this.command("summon villager 0 -60 2 {NoAI:1b,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:farmer\",level:2},Offers:{Recipes:["
				+ "{buy:{id:\"minecraft:wheat\",count:40},sell:{id:\"minecraft:emerald\",count:2},maxUses:16,xp:0,priceMultiplier:0.05f},"
				+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:bread\",count:6},maxUses:16,xp:0,priceMultiplier:0.05f},"
				+ "{buy:{id:\"minecraft:emerald\",count:20},specialPrice:0,sell:{id:\"minecraft:cake\",count:1},maxUses:12,xp:0,priceMultiplier:0.05f}]}}");
			if (TestKit.COINS) {
				// 화면을 시험하는 값이 가치표에 따라 달라지지 않게 원래 값으로 둔다
				this.command("gamerule currency_reform:balanced_trades false");
			}

			this.section("등록소", this::testRegistryScreen);
			this.section("자동 거래기", this::testAutoTraderScreen);
			this.section("영어 화면", this::showEnglishScreens);
			this.section("까다로운 거래", this::showHardTrades);
			this.section("블록과 아이템", this::showBlocksAndItems);
			this.section("블록 디자인", this::showDesigns);
			this.section("일터 블록", this::testStations);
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
			System.out.println("[grindset-screen-test] FAILED " + name + ": " + failure);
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
		this.giveCash(64);
		BlockPos registry = new BlockPos(2, -60, 0);
		this.placeRegistry(registry, true);
		this.openBlock(registry);
		this.context.waitForScreen(RegistryScreen.class);
		this.context.waitTicks(10);
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 27, false);
		this.context.takeScreenshot("8c-en-registry");
		this.close();
		this.openBlock(registry.above());
		this.context.waitForScreen(AutoTraderScreen.class);
		this.context.waitTicks(10);
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 27, false);
		this.context.waitTicks(30);
		this.context.takeScreenshot("8d-en-auto-trader");
		this.close();
		this.placeRegistry(registry, false);
		this.language("ko_kr");
	}

	/** 재료 두 가지, 긴 이름, 목록보다 많은 거래, 등록소 두 곳, 파는 거래. */
	private void showHardTrades() {
		this.command("clear @a");
		this.command("give @a grindset_villager:registration_card");
		this.command("give @a wheat 50");
		this.giveCash(50);
		StringBuilder offers = new StringBuilder("{buy:{id:\"minecraft:wheat\",count:2},sell:{id:\"minecraft:emerald\",count:1},maxUses:99,uses:0,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:64},buyB:{id:\"minecraft:book\",count:1},sell:{id:\"minecraft:enchanted_book\",count:1,"
			+ "components:{\"minecraft:stored_enchantments\":{\"minecraft:projectile_protection\":4}}},maxUses:12,uses:0,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:emerald\",count:7},buyB:{id:\"minecraft:gravel\",count:10},sell:{id:\"minecraft:waxed_weathered_cut_copper_stairs\",count:64},maxUses:12,uses:0,xp:0,priceMultiplier:0.05f}");
		for (String item : java.util.List.of("bread", "cake", "apple", "cookie", "pumpkin_pie", "golden_carrot", "glistering_melon_slice")) {
			offers.append(",{buy:{id:\"minecraft:emerald\",count:5},sell:{id:\"minecraft:").append(item).append("\",count:3},maxUses:12,uses:0,xp:0,priceMultiplier:0.05f}");
		}

		this.command("execute as @e[type=villager] run data merge entity @s {Offers:{Recipes:[" + offers + "]}}");
		BlockPos registry = new BlockPos(2, -60, 0);
		this.placeRegistry(registry, true);
		this.command("setblock 2 -58 0 grindset_villager:mason_registry");
		this.openBlock(registry);
		this.context.waitForScreen(RegistryScreen.class);
		this.context.waitTicks(10);
		this.hover(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 64);
		this.context.takeScreenshot("8h-hard-registry");
		this.press("합쳐 보기", false);
		this.hover(REGISTRY_WIDTH, REGISTRY_HEIGHT, 60, 100);
		this.context.getInput().scroll(-3);
		this.context.waitTicks(5);
		this.context.takeScreenshot("8i-hard-villagers");
		this.press("주민별 보기", false);
		this.close();
		this.openBlock(registry.above());
		this.context.waitForScreen(AutoTraderScreen.class);
		this.context.waitTicks(10);
		if (this.context.computeOnClient(client -> ((AutoTraderMenu)client.player.containerMenu).sellers().isEmpty())) {
			this.context.takeScreenshot("8j-other-registry");
			this.press("다음", false);
			this.context.waitTicks(10);
		}

		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 27, false);
		int[] wheat = this.slotOf(stack -> stack.is(Items.WHEAT));
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, wheat[0], wheat[1], true);
		// 거래는 8틱마다 한 번 한다
		this.context.waitTicks(12);
		this.context.takeScreenshot("8k-selling");
		boolean trading = this.context.computeOnClient(client -> ((AutoTraderMenu)client.player.containerMenu).view().status() == Status.TRADING);
		check(trading, "화면에 거래하는 중이라고 나온다");
		this.close();
		this.command("tp @a 2.5 -59 3.5 180 0");
		this.context.waitTicks(3);
		this.context.takeScreenshot("8l-lights");
		this.command("tp @a 0 -60 0 0 0");
		this.command("setblock 2 -58 0 air");
		this.placeRegistry(registry, false);
	}

	private void hover(final int width, final int height, final int x, final int y) {
		int[] corner = this.context.computeOnClient(client -> new int[]{(TestGame.screen(client).width - width) / 2, (TestGame.screen(client).height - height) / 2});
		double scale = this.context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		this.context.getInput().setCursorPos((corner[0] + x) * scale, (corner[1] + y) * scale);
		this.context.waitTicks(5);
	}

	private void showBlocksAndItems() {
		this.command("clear @a");
		this.command("give @a grindset_villager:registration_card");
		this.command("give @a grindset_villager:auto_trader");
		int x = -7;
		for (Job job : Job.values()) {
			if (!job.isAvailable()) {
				continue;
			}

			this.command("give @a grindset_villager:" + job.blockName());
			this.command("setblock " + x++ + " -60 -5 grindset_villager:" + job.blockName() + "[facing=south]");
		}

		this.command("setblock -2 -59 -5 grindset_villager:auto_trader[facing=south,trading=false]");
		this.command("setblock 1 -59 -5 grindset_villager:auto_trader[facing=south]");
		this.command("tp @a -0.5 -59 0.5 180 10");
		this.context.waitTicks(20);
		this.context.takeScreenshot("8e-blocks");
		this.command("tp @a 1.5 -59 -2.5 180 25");
		this.context.waitTicks(10);
		this.context.takeScreenshot("8f-blocks-near");
		this.context.runOnClient(client -> TestGame.setScreen(client, new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		this.context.waitTicks(5);
		this.context.takeScreenshot("8g-items");
		this.close();
		this.command("fill -7 -60 -5 7 -59 -5 air");
		this.command("tp @a 0 -60 0 0 0");
	}

	/** 블록을 다섯 개씩 늘어놓고 앞과 뒤에서 가까이 본다. */
	private void showDesigns() {
		java.util.List<String> names = new java.util.ArrayList<>();
		for (Job job : Job.values()) {
			names.add(job.blockName());
		}

		names.addAll(java.util.List.of("guard_post", "granary", "family_home", "shelter", "auto_trader"));
		this.command("clear @a");
		for (int first = 0; first < names.size(); first += 5) {
			java.util.List<String> shown = names.subList(first, Math.min(first + 5, names.size()));
			for (int i = 0; i < shown.size(); i++) {
				this.command("setblock " + (i * 2 - 4) + " -60 -5 grindset_villager:" + shown.get(i) + "[facing=south]");
				this.command("give @a grindset_villager:" + shown.get(i));
			}

			this.command("tp @a 0.5 -59.2 -0.6 180 22");
			this.context.waitTicks(15);
			this.context.takeScreenshot("8w-design-" + (first / 5 + 1));
			this.command("tp @a 0.5 -59.2 -8.4 0 22");
			this.context.waitTicks(10);
			this.context.takeScreenshot("8w-design-" + (first / 5 + 1) + "-back");
			this.command("fill -4 -60 -5 4 -60 -5 air");
		}

		this.context.runOnClient(client -> TestGame.setScreen(client, new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		this.context.waitTicks(5);
		this.context.takeScreenshot("8w-design-items");
		this.close();
		this.command("clear @a");
		this.command("tp @a 0 -60 0 0 0");
	}

	/** 네 블록에 주민을 등록하고 화면과 골렘, 아기, 상태 글자를 본다. */
	private void testStations() {
		String[] blocks = {"guard_post", "granary", "family_home", "shelter"};
		BlockPos[] places = new BlockPos[blocks.length];
		for (int i = 0; i < blocks.length; i++) {
			places[i] = new BlockPos(20 + i * 6, -60, 14);
			this.command("setblock " + places[i].getX() + " -60 14 grindset_villager:" + blocks[i] + "[facing=north]");
		}

		this.command("setblock 35 -60 17 red_bed[part=foot,facing=south]");
		this.command("setblock 35 -60 18 red_bed[part=head,facing=south]");
		this.command("tp @a 29 -59 7 0 12");
		this.context.waitTicks(10);
		this.server.runOnServer(s -> {
			var level = player(s).level();
			int[] members = {3, 0, 2, 2};
			for (int i = 0; i < places.length; i++) {
				for (int n = 0; n < members[i]; n++) {
					Villager villager = TestKit.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
					villager.snapTo(Vec3.atBottomCenterOf(places[i].offset(n * 2 - 2, 0, 2)));
					level.addFreshEntity(villager);
					var result = CardItem.toggle(level, GlobalPos.of(level.dimension(), places[i]), villager);
					check(result == CardItem.Result.ADDED, stationName(i) + " 등록: " + result);
				}
			}
		});
		this.command("item replace block 32 -60 14 container.0 with bread 5");
		this.command("item replace block 32 -60 14 container.1 with carrot 8");
		this.openBlock(places[2]);
		this.context.waitTicks(10);
		this.context.takeScreenshot("8x-family-home");
		this.close();
		this.openBlock(places[1]);
		this.context.waitTicks(10);
		this.context.takeScreenshot("8x-granary");
		this.close();
		this.openBlock(places[0]);
		this.context.waitTicks(5);
		this.context.takeScreenshot("8x-guard-summoning");
		this.context.waitTicks(640);
		this.openBlock(places[0]);
		this.context.waitTicks(5);
		this.context.takeScreenshot("8x-guard-golem");
		this.server.runOnServer(s -> {
			var level = player(s).level();
			AABB all = new AABB(places[1]).inflate(40);
			int golems = level.getEntitiesOfClass(net.minecraft.world.entity.animal.golem.IronGolem.class, all).size();
			long babies = level.getEntitiesOfClass(Villager.class, all).stream().filter(Villager::isBaby).count();
			level.getEntitiesOfClass(net.minecraft.world.entity.animal.golem.IronGolem.class, all).forEach(net.minecraft.world.entity.Entity::discard);
			level.getEntitiesOfClass(Villager.class, new AABB(places[1]).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
			level.getEntitiesOfClass(Villager.class, new AABB(places[3]).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
			check(golems == 1, "골렘 하나가 왔다: " + golems);
			check(babies == 1, "아기가 태어났다: " + babies);
		});
		this.command("fill 20 -60 14 38 -60 18 air");
		this.command("tp @a 0 -60 0 0 0");
		this.context.waitTicks(10);
	}

	private static String stationName(final int index) {
		return new String[]{"경계소", "식량창고", "보금자리", "쉼터"}[index];
	}

	/** 등록소 위에 자동 거래기를 얹고 가까이 있는 주민을 등록하거나, 둘을 치운다. */
	private void placeRegistry(final BlockPos registry, final boolean place) {
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			var air = Blocks.AIR.defaultBlockState();
			player.level().setBlockAndUpdate(registry.above(), place ? AutoTraderContent.BLOCK.defaultBlockState().setValue(grindset.auto.AutoTraderBlock.FACING, Direction.SOUTH) : air);
			player.level().setBlockAndUpdate(registry, place ? RegistryContent.BLOCKS.get(Job.FARMER).defaultBlockState() : air);
			if (place) {
				Villager villager = player.level().getEntitiesOfClass(Villager.class, new AABB(player.blockPosition()).inflate(5)).getFirst();
				CardItem.toggle(player.level(), GlobalPos.of(player.level().dimension(), registry), villager);
			}
		});
	}

	private void openBlock(final BlockPos pos) {
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			// 1.20.4까지는 손에 든 등록증이 먼저 쓰인다
			ItemStack held = player.getMainHandItem();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			player.setItemInHand(InteractionHand.MAIN_HAND, held);
		});
	}

	private void testRegistryScreen() {
		this.command("clear @a");
		this.giveCash(64);
		this.command("execute as @e[type=villager] run data merge entity @s {Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:bread\",count:1},maxUses:16,uses:0,xp:0,priceMultiplier:0.05f},"
			+ "{buy:{id:\"minecraft:wheat\",count:20},sell:{id:\"minecraft:emerald\",count:1},maxUses:16,uses:0,xp:0,priceMultiplier:0.05f}]}}");
		BlockPos pos = new BlockPos(2, -60, 0);
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.level().setBlockAndUpdate(pos, RegistryContent.BLOCKS.get(Job.FARMER).defaultBlockState());
			Villager villager = player.level().getEntitiesOfClass(Villager.class, new AABB(player.blockPosition()).inflate(5)).getFirst();
			CardItem.toggle(player.level(), GlobalPos.of(player.level().dimension(), pos), villager);
			var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
			player.level().getBlockState(pos).useWithoutItem(player.level(), player, hit);
		});
		this.context.waitForScreen(RegistryScreen.class);
		this.context.waitTicks(10);
		this.context.takeScreenshot("5c-registry-merged");
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 46, false);
		this.press("한 번", false);
		check(this.count(Items.BREAD) == 1, "고른 거래를 한 번 했다: " + this.count(Items.BREAD));
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 46, true);
		check(this.count(Items.BREAD) == 16, "Shift+클릭으로 품절될 때까지 샀다: " + this.count(Items.BREAD));
		this.context.waitTicks(25);
		this.context.takeScreenshot("5d-registry-sold-out");
		this.press("합쳐 보기", false);
		this.context.takeScreenshot("5e-registry-villagers");
		this.close();
		this.server.runOnServer(s -> player(s).level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
	}

	private void testAutoTraderScreen() {
		this.command("clear @a");
		this.giveCash(20);
		this.command("execute as @e[type=villager] run data merge entity @s {Offers:{Recipes:["
			+ "{buy:{id:\"minecraft:emerald\",count:3},sell:{id:\"minecraft:bread\",count:1},maxUses:16,uses:0,xp:0,priceMultiplier:0.05f}]}}");
		BlockPos registry = new BlockPos(2, -60, 0);
		BlockPos pos = registry.above();
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.level().setBlockAndUpdate(registry, RegistryContent.BLOCKS.get(Job.FARMER).defaultBlockState());
			player.level().setBlockAndUpdate(pos, AutoTraderContent.BLOCK.defaultBlockState());
			Villager villager = player.level().getEntitiesOfClass(Villager.class, new AABB(player.blockPosition()).inflate(5)).getFirst();
			CardItem.toggle(player.level(), GlobalPos.of(player.level().dimension(), registry), villager);
			player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		});
		this.context.waitForScreen(AutoTraderScreen.class);
		this.context.waitTicks(10);
		this.context.takeScreenshot("5f-auto-trader");
		int[] coins = this.slotOf(stack -> stack.is(TestKit.silver()));
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, coins[0], coins[1], true);
		this.click(REGISTRY_WIDTH, REGISTRY_HEIGHT, 100, 27, false);
		this.context.waitTicks(80);
		this.context.takeScreenshot("5g-auto-trader-bought");
		boolean stopped = this.context.computeOnClient(client -> ((AutoTraderMenu)client.player.containerMenu).view().status() == Status.NO_MONEY);
		check(stopped, "화면에 돈이 모자라다고 나온다");
		this.press("모두 꺼내기", false);
		this.expectMoney(2, "남은 돈을 꺼냈다");
		if (TestKit.COINS) {
			this.testRuleChange(pos);
		}

		this.close();
		this.server.runOnServer(s -> {
			player(s).level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			player(s).level().setBlockAndUpdate(registry, Blocks.AIR.defaultBlockState());
		});
	}

	/** 화면을 연 채 가격 규칙을 바꾸면 고른 거래의 값도 바로 바뀌어 보인다. */
	private void testRuleChange(final BlockPos pos) {
		String before = this.shownPrice();
		this.command("gamerule currency_reform:balanced_trades true");
		this.context.waitTicks(60);
		String after = this.server.computeOnServer(s -> price(((AutoTraderBlockEntity)player(s).level().getBlockEntity(pos)).trade()));
		this.context.takeScreenshot("5h-auto-trader-new-price");
		check(!before.equals(after), "규칙을 바꾸면 값이 달라진다: " + before + " -> " + after);
		check(this.shownPrice().equals(after), "화면의 값도 바뀐다: " + this.shownPrice());
		this.command("gamerule currency_reform:balanced_trades false");
		this.context.waitTicks(60);
		check(this.shownPrice().equals(before), "규칙을 되돌리면 화면의 값도 돌아온다: " + this.shownPrice());
	}

	private String shownPrice() {
		return this.context.computeOnClient(client -> price(((AutoTraderMenu)client.player.containerMenu).view().trade().orElseThrow()));
	}

	private static String price(final MerchantOffer offer) {
		return offer.getCostA() + " = " + offer.getResult();
	}

	// ---- 도우미 ----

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

	/** 에메랄드 {@code count}개나 같은 값의 은화. */
	private void giveCash(final int count) {
		this.command("give @a " + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(TestKit.silver()) + " " + count);
	}

	private void expectMoney(final long count, final String what) {
		long now = this.onServer(TestKit::money);
		check(now == TestKit.worth(count), what + ": " + now);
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

	private static final int REGISTRY_WIDTH = 228;
	private static final int REGISTRY_HEIGHT = 232;

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("FAILED: " + what);
		}

		System.out.println("[grindset-screen-test] ok: " + what);
	}
}
