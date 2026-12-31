package lightpath.test;

import lightpath.BeaconRegistry;
import lightpath.Cooldown;
import lightpath.TeleportService;
import lightpath.TeleportSettings;
import lightpath.TeleportSettings.CostType;
import lightpath.TeleportSettings.Visibility;
import lightpath.client.BeaconTabs;
import lightpath.network.BeaconListPayload;
import lightpath.network.RequestListPayload;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BeaconTeleportClientTest implements FabricClientGameTest {
	private static final BlockPos HOME = new BlockPos(0, -50, 0);
	private static final BlockPos MINE = new BlockPos(300, -50, 0);
	private static final BlockPos FAR = new BlockPos(0, -50, 3000);
	private static final BlockPos NETHER = new BlockPos(50, 100, 50);
	private ClientGameTestContext context;
	private TestServerContext server;

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
		// Reading everything again while the game is still starting can crash it.
		context.waitFor(client -> TestGame.overlay(client) == null);
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> TestGame.overlay(client) == null);

		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.server = world.getServer();
			save = world.getWorldSave();
			this.buildBeacons();
			this.testVisitedList();
			this.testRename();
			this.testBackgroundLoading();
			this.testOneTeleportAtATime();
			this.testFailedLoading();
			this.testDeathWhileLoading();
			this.testListRequests();
			this.testUnusualNames();
			this.testCooldown();
			this.testSpectator();
			this.testSettingsTab();
			this.testXpCost();
			this.testItemCost();
			this.testOwnerList();
			this.testCrossDimension();
			this.testNoSpace();
			this.testLongListAndMissingBeacon();
			this.testBrokenBeacon();
			this.testPermissions();
			TeleportSettings.set(TeleportSettings.DEFAULT.withXpLevels(7));
		}

		try (TestSingleplayerContext world = save.open()) {
			this.server = world.getServer();
			this.testSavedWithWorld();
		}
	}

	private void buildBeacons() {
		this.command("gamemode survival @a");
		this.command("gamerule minecraft:spawn_mobs false");
		this.command("time set day");
		for (BlockPos pos : List.of(HOME, MINE, FAR)) {
			this.command("forceload add " + pos.getX() + " " + pos.getZ());
			this.command("fill %d %d %d %d %d %d iron_block".formatted(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 1, pos.getY() - 1, pos.getZ() + 1));
		}

		this.command("execute in the_nether run forceload add 50 50");
		this.command("execute in the_nether run fill 46 99 46 54 126 54 air");
		this.command("execute in the_nether run fill 49 99 49 51 99 51 iron_block");
		this.command("setblock 0 -50 0 beacon{CustomName:\"집\"}");
		this.command("setblock 0 -50 3000 beacon");
		this.command("execute in the_nether run setblock 50 100 50 beacon{CustomName:\"네더 기지\"}");

		// The mine is placed by hand, from an item renamed on an anvil.
		this.movePlayer(Level.OVERWORLD, MINE);
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			ItemStack stack = new ItemStack(Items.BEACON);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("광산"));
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			BlockPos base = MINE.below();
			player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(base).add(0, 0.5, 0), Direction.UP, base, false));
		});
		check(this.entry(Level.OVERWORLD, MINE).owner().isPresent(), "placing a beacon records its owner");
		this.waitForServer(s -> List.of(at(Level.OVERWORLD, HOME), at(Level.OVERWORLD, MINE), at(Level.OVERWORLD, FAR), at(Level.NETHER, NETHER))
			.stream().allMatch(pos -> BeaconRegistry.get(s).get(pos) != null && BeaconRegistry.get(s).get(pos).active()), 600);
	}

	private void testVisitedList() {
		this.openByHand(HOME);
		this.context.takeScreenshot("1-effects-tab");
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.data().beacons().isEmpty(), "beacons that were never opened are not listed");
		this.context.takeScreenshot("2-teleport-empty");
		this.close();

		this.openByHand(MINE);
		this.close();
		this.openByHand(FAR);
		this.close();
		this.visitNether();

		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().equals(List.of(MINE, FAR)), "opened beacons of this dimension are listed by distance, got " + this.listed());
		this.context.takeScreenshot("3-teleport-list");
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
		this.context.waitFor(client -> TestGame.screen(client) == null);
		this.context.takeScreenshot("4-arrived");
	}

	private void testRename() {
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.click(60, 14);
		this.replaceText("우리 집 E1");
		check(this.context.computeOnClient(client -> TestGame.screen(client) instanceof BeaconScreen), "typing the inventory key does not close the screen");
		this.context.takeScreenshot("4b-typing-name");
		this.context.getInput().pressKey(TestGame.input("key.keyboard.enter"));
		this.context.waitTicks(5);
		check(this.name(HOME).equals("우리 집 E1"), "Enter saves the name, got " + this.name(HOME));
		this.click(60, 14);
		this.replaceText("집으로");
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
		check(this.name(HOME).equals("집으로"), "clicking elsewhere saves the name, got " + this.name(HOME));

		// A beacon without a name, left while still typing.
		this.openByHand(FAR);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.context.takeScreenshot("4c-no-name");
		this.click(60, 14);
		this.replaceText("등대");
		this.context.getInput().pressKey(TestGame.input("key.keyboard.escape"));
		this.context.waitTicks(5);
		check(this.context.computeOnClient(client -> TestGame.screen(client) == null), "Escape closes the screen");
		check(this.name(FAR).equals("등대"), "and keeps the name, got " + this.name(FAR));
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.data().beacons().get(1).name().orElseThrow().getString().equals("등대"), "the new name is listed at other beacons");
		this.context.takeScreenshot("4d-renamed-list");
		this.close();

		this.openByHand(FAR);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.click(60, 14);
		this.replaceText("");
		this.context.getInput().pressKey(TestGame.input("key.keyboard.enter"));
		this.context.waitTicks(5);
		check(this.name(FAR).isEmpty(), "an empty box removes the name, got " + this.name(FAR));
		this.close();
	}

	private void testBackgroundLoading() {
		this.movePlayer(Level.OVERWORLD, HOME);
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.XP, 1, 0, false));
		this.command("experience set @a 5 levels");
		this.unloadFar();
		this.openByHand(HOME);
		check(this.tab() == BeaconTabs.Tab.TELEPORT, "the tab used last opens first");
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			// A double click.
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			check(player.position().distanceTo(Vec3.atCenterOf(HOME)) < 3, "the server does not wait for the destination to load");
		});
		this.assertArrived(Level.OVERWORLD, FAR);
		check(this.levels() == 4, "a double click pays only once, left " + this.levels());
		TeleportSettings.set(TeleportSettings.DEFAULT);

		this.openByHand(HOME);
		this.unloadFar();
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			player.closeContainer();
		});
		this.context.waitTicks(60);
		check(this.server.computeOnServer(s -> player(s).position().distanceTo(Vec3.atCenterOf(HOME)) < 3), "closing the screen while it loads cancels the teleport");
	}

	/** What a modified client could do: ask for every beacon at once. */
	private void testOneTeleportAtATime() {
		GlobalPos other = at(Level.OVERWORLD, new BlockPos(3000, -50, 3000));
		this.server.runOnServer(s -> {
			BeaconRegistry.get(s).onOpened(other, Optional.empty(), player(s).getUUID());
			BeaconRegistry.get(s).setActive(other, Optional.empty(), true);
		});
		this.unloadFar();
		this.openByHand(HOME);
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			TeleportService.teleport(player, player.containerMenu.containerId, other);
			check(s.overworld().getChunkSource().hasChunk(0, 3000 >> 4), "the first destination is loading");
			check(!s.overworld().getChunkSource().hasChunk(3000 >> 4, 3000 >> 4), "a second one is not loaded meanwhile");
		});
		this.assertArrived(Level.OVERWORLD, FAR);
		this.server.runOnServer(s -> BeaconRegistry.get(s).remove(other));

		this.openByHand(HOME);
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
	}

	private void testFailedLoading() {
		this.unloadFar();
		this.openByHand(HOME);
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			// Without its ticket the chunk is given up, which is reported as a result and not as an exception.
			s.overworld().getChunkSource().removeTicketWithRadius(TicketType.ENDER_PEARL, ChunkPos.containing(FAR), 1);
		});
		this.context.waitTicks(20);
		check(this.isAtHome(), "nobody is taken to a place that could not be loaded");
		check(this.refusal().equals("unavailable"), "and the player is told, got " + this.refusal());
		check(this.entry(Level.OVERWORLD, FAR).active(), "the beacon stays listed");
		this.close();
	}

	private void testDeathWhileLoading() {
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.XP, 1, 0, false));
		this.command("gamerule minecraft:keep_inventory true");
		this.command("experience set @a 5 levels");
		this.unloadFar();
		this.openByHand(HOME);
		this.server.runOnServer(s -> {
			ServerPlayer player = player(s);
			TeleportService.teleport(player, player.containerMenu.containerId, at(Level.OVERWORLD, FAR));
			player.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), Float.MAX_VALUE);
			check(player.isDeadOrDying(), "the player died while the destination was loading");
		});
		this.context.waitTicks(15);
		check(this.isAtHome(), "the dead are not teleported");
		check(this.levels() == 5, "and pay nothing, left " + this.levels());
		this.context.waitTicks(20);
		this.context.runOnClient(client -> client.player.respawn());
		this.waitForServer(s -> player(s).isAlive(), 200);
		this.context.waitFor(client -> client.player != null && client.player.isAlive() && TestGame.screen(client) == null, 200);
		this.command("gamerule minecraft:keep_inventory false");
		TeleportSettings.set(TeleportSettings.DEFAULT);
	}

	private void testListRequests() {
		this.openByHand(HOME);
		this.context.waitTicks(20);
		Set<BeaconListPayload> answers = Collections.newSetFromMap(new IdentityHashMap<>());
		int before = this.server.computeOnServer(s -> s.getTickCount());
		for (int i = 0; i < 40; i++) {
			this.context.runOnClient(client -> ClientPlayNetworking.send(new RequestListPayload(client.player.containerMenu.containerId)));
			this.context.waitTick();
			answers.add(this.data());
		}

		// The limit counts server ticks, and a busy client is slower than the server.
		int ticks = this.server.computeOnServer(s -> s.getTickCount()) - before;
		check(answers.size() >= 4 && answers.size() <= ticks / 5 + 2, "40 requests in " + ticks + " ticks get only a few answers, got " + answers.size());
		this.server.runOnServer(s -> player(s).hurtServer(s.overworld(), s.overworld().damageSources().generic(), 1.0F));
		this.context.waitTicks(10);
		check(this.data().cooldown() > Cooldown.TICKS - 20, "the last change still arrives, got " + this.data().cooldown());
		this.close();
		this.server.runOnServer(s -> player(s).setHealth(20.0F));
	}

	/** Names a player cannot type here, but that commands and other mods can give. */
	private void testUnusualNames() {
		for (String name : List.of("아주 긴 이름 ".repeat(8) + "끝", " 집 ")) {
			this.giveName(HOME, name);
			this.openByHand(HOME);
			this.close();
			check(this.name(HOME).equals(name), "looking at a beacon does not change its name, got '" + this.name(HOME) + "'");
		}

		this.giveName(HOME, "집으로");
	}

	private void giveName(final BlockPos pos, final String name) {
		this.server.runOnServer(s -> {
			((BeaconBlockEntity)s.overworld().getBlockEntity(pos)).setCustomName(Component.literal(name));
			BeaconRegistry.get(s).rename(at(Level.OVERWORLD, pos), Optional.of(Component.literal(name)));
		});
	}

	private boolean isAtHome() {
		return this.server.computeOnServer(s -> player(s).position().distanceTo(Vec3.atCenterOf(HOME)) < 3);
	}

	private void testCooldown() {
		this.openByHand(HOME);
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
		int left = this.cooldown();
		check(left > Cooldown.TICKS - 40 && left <= Cooldown.TICKS, "a teleport starts the wait of 10 seconds, left " + left);
		this.server.runOnServer(s -> player(s).openMenu((BeaconBlockEntity)s.overworld().getBlockEntity(MINE)));
		this.context.waitForScreen(BeaconScreen.class);
		this.context.waitFor(client -> this.dataOn(TestGame.screen(client)) != null);
		this.clickRow(0);
		check(this.refusal().equals("cooldown"), "no teleport while waiting, got " + this.refusal());
		this.context.takeScreenshot("4e-cooldown");
		this.context.waitTicks(100);
		check(this.cooldown() < Cooldown.TICKS / 2, "the wait goes on");
		this.server.runOnServer(s -> player(s).hurtServer(s.overworld(), s.overworld().damageSources().generic(), 1.0F));
		this.context.waitTicks(3);
		check(this.cooldown() > Cooldown.TICKS - 20, "damage starts the wait over, left " + this.cooldown());
		check(this.data().cooldown() > Cooldown.TICKS - 20, "and the open screen is told");
		this.waitForServer(s -> Cooldown.remaining(player(s)) == 0, Cooldown.TICKS + 20);
		this.context.waitTicks(5);
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, HOME);

		this.server.runOnServer(s -> {
			Cooldown.clear();
			player(s).hurtServer(s.overworld(), s.overworld().damageSources().generic(), 1.0F);
			check(Cooldown.remaining(player(s)) == Cooldown.TICKS, "damage starts a wait even when there was none");
			player(s).setHealth(20.0F);
		});
	}

	private void testSpectator() {
		BlockPos unowned = HOME.offset(3, 5, 0);
		this.command("gamemode spectator @a");
		this.command("setblock %d %d %d beacon".formatted(unowned.getX(), unowned.getY(), unowned.getZ()));
		this.movePlayer(Level.OVERWORLD, HOME);
		this.server.runOnServer(s -> player(s).openMenu((BeaconBlockEntity)s.overworld().getBlockEntity(unowned)));
		this.context.waitForScreen(BeaconScreen.class);
		this.context.waitTicks(5);
		check(this.entry(Level.OVERWORLD, unowned) == null, "a spectator does not become the owner of a beacon");
		check(this.context.computeOnClient(client -> TestGame.screen(client).children().stream().noneMatch(child -> child instanceof lightpath.client.TabButton)), "spectators get no tabs");
		this.close();
		this.command("setblock %d %d %d air".formatted(unowned.getX(), unowned.getY(), unowned.getZ()));
		this.command("gamemode survival @a");
	}

	/** Takes away the only thing that keeps the far beacon loaded. */
	private void unloadFar() {
		this.command("forceload remove 0 3000");
		this.waitForServer(s -> !s.overworld().getChunkSource().hasChunk(0, 3000 >> 4), 600);
		// It is let go of, but leaves the memory only after it was saved.
		this.server.runOnServer(s -> s.saveEverything(true, true, true));
		this.context.waitTicks(60);
	}

	private int cooldown() {
		return this.server.computeOnServer(s -> Cooldown.remaining(player(s)));
	}

	private BeaconTabs.Tab tab() {
		return this.context.computeOnClient(client -> this.tabOn(TestGame.screen(client)));
	}

	private void testSettingsTab() {
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.SETTINGS);
		this.context.takeScreenshot("5-settings");
		this.clickSetting(0, 100);
		check(TeleportSettings.get().visibility() == Visibility.ALL, "first row changes the visibility");
		this.clickSetting(1, 100);
		check(TeleportSettings.get().cost() == CostType.XP, "second row changes the cost");
		this.clickSetting(2, 200);
		this.clickSetting(2, 200);
		this.clickSetting(2, 5);
		check(TeleportSettings.get().xpLevels() == 2, "third row changes the base price, got " + TeleportSettings.get());
		this.clickSetting(3, 5);
		check(TeleportSettings.get().xpBlocksPerExtraLevel() == 500, "fourth row changes the distance price");
		this.clickSetting(4, 100);
		check(TeleportSettings.get().crossDimension(), "fifth row allows other dimensions");
		this.context.takeScreenshot("6-settings-changed");
		TeleportSettings changed = TeleportSettings.get();
		this.server.runOnServer(s -> {
			TeleportSettings.load(s);
			check(TeleportSettings.get().equals(changed), "settings are stored in the world folder");
			String text = defaultsFile();
			check(text.contains("\"visited\"") && text.contains("\"free\""), "what other worlds start with stays the same");
		});
		this.close();
	}

	private static String defaultsFile() {
		try {
			return Files.readString(FabricLoader.getInstance().getConfigDir().resolve("lightpath.json"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void testXpCost() {
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.XP, 2, 1000, false));
		this.command("experience set @a 4 levels");
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.data().beacons().get(1).xpCost() == 5, "3000 blocks cost 2 + 3 levels");
		this.clickRow(1);
		check(this.refusal().equals("not_enough_levels"), "too few levels are refused");
		check(this.levels() == 4, "a refused teleport costs nothing");
		this.context.takeScreenshot("7-not-enough-levels");
		this.command("experience set @a 7 levels");
		this.unloadFar();
		check(this.entry(Level.OVERWORLD, FAR).active(), "a beacon in an unloaded chunk stays available");
		this.clickRow(1);
		this.assertArrived(Level.OVERWORLD, FAR);
		check(this.levels() == 2, "5 of 7 levels are used, left " + this.levels());
	}

	private void testItemCost() {
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.ITEM, 0, 0, false));
		this.command("clear @a");
		this.command("give @a emerald 1");
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.clickRow(0);
		check(this.refusal().equals("no_payment_item"), "an empty payment slot is refused");
		this.insertPayment();
		this.context.takeScreenshot("8-item-cost");
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
		check(this.emeralds() == 0, "the item is used up");

		// With free teleports an item left in the slot must not be lost.
		TeleportSettings.set(TeleportSettings.DEFAULT);
		this.command("give @a emerald 1");
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.insertPayment();
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
		check(this.emeralds() == 1, "an unused item comes back");
	}

	private void testOwnerList() {
		// The first player to open an unowned beacon owns it, so hand the far one to somebody else.
		this.server.runOnServer(s -> {
			BeaconRegistry registry = BeaconRegistry.get(s);
			registry.onPlaced(at(Level.OVERWORLD, FAR), Optional.empty(), new java.util.UUID(1, 2));
			registry.setActive(at(Level.OVERWORLD, FAR), Optional.empty(), true);
		});
		TeleportSettings.set(TeleportSettings.DEFAULT.withVisibility(Visibility.OWNER));
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().equals(List.of(MINE)), "only own beacons are listed, got " + this.listed());
		this.close();
		TeleportSettings.set(TeleportSettings.DEFAULT.withVisibility(Visibility.ALL));
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().equals(List.of(MINE, FAR)), "beacons of others are listed too, got " + this.listed());
		this.close();
	}

	private void testCrossDimension() {
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.FREE, 1, 1000, true));
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().equals(List.of(MINE, NETHER)), "other dimensions come last, got " + this.listed());
		this.context.takeScreenshot("9-cross-dimension");
		this.clickRow(1);
		this.assertArrived(Level.NETHER, NETHER);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER && TestGame.screen(client) == null, 400);
		this.context.waitTicks(20);
		this.context.takeScreenshot("10-arrived-nether");
	}

	private void testNoSpace() {
		TeleportSettings.set(new TeleportSettings(Visibility.VISITED, CostType.XP, 1, 0, false));
		this.command("experience set @a 5 levels");
		// Glass lets the beam through but leaves no room to stand.
		this.command("fill 296 -53 -4 304 -44 4 glass keep");
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.clickRow(0);
		check(this.refusal().equals("no_space"), "a buried beacon is refused, got " + this.refusal());
		check(this.levels() == 5, "no levels are used");
		this.close();
		this.command("fill 296 -53 -4 304 -44 4 air replace glass");
	}

	private void testLongListAndMissingBeacon() {
		TeleportSettings.set(TeleportSettings.DEFAULT.withVisibility(Visibility.ALL));
		this.server.runOnServer(s -> {
			for (int i = 0; i < 12; i++) {
				BeaconRegistry.get(s).setActive(at(Level.OVERWORLD, new BlockPos(20 + i, 0, 0)), Optional.of(Component.literal("사라진 신호기 " + i)), true);
			}
		});
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().size() == 14, "all beacons are listed, got " + this.listed().size());
		this.context.takeScreenshot("11-long-list");
		this.clickRow(0);
		check(this.refusal().equals("unavailable"), "a beacon that is gone is refused");
		check(this.listed().size() == 13, "and leaves the list");
		this.moveCursor(60, 60);
		this.context.getInput().scroll(-20);
		this.context.waitTicks(2);
		this.context.takeScreenshot("12-scrolled");
		// After scrolling to the end the lowest visible row is the last beacon.
		this.click(60, 94);
		this.assertArrived(Level.OVERWORLD, FAR);
		this.server.runOnServer(s -> {
			for (int i = 0; i < 12; i++) {
				BeaconRegistry.get(s).remove(at(Level.OVERWORLD, new BlockPos(20 + i, 0, 0)));
			}
		});
	}

	private void testBrokenBeacon() {
		TeleportSettings.set(TeleportSettings.DEFAULT);
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		this.command("setblock 1 -51 1 air");
		this.clickRow(0);
		check(this.refusal().equals("source_inactive"), "a beacon without its pyramid takes nobody anywhere, got " + this.refusal());
		this.close();
		this.command("setblock 1 -51 1 iron_block");
		this.movePlayer(Level.OVERWORLD, FAR);
		this.command("setblock 301 -51 1 air");
		this.waitForServer(s -> !BeaconRegistry.get(s).get(at(Level.OVERWORLD, MINE)).active(), 400);
		this.command("setblock 301 -51 1 iron_block");
		this.waitForServer(s -> BeaconRegistry.get(s).get(at(Level.OVERWORLD, MINE)).active(), 400);
		this.command("setblock 0 -50 3000 air");
		check(this.entry(Level.OVERWORLD, FAR) == null, "a beacon removed by a command is forgotten");
		this.command("setblock 0 -50 3000 beacon");
		this.waitForServer(s -> BeaconRegistry.get(s).get(at(Level.OVERWORLD, FAR)) != null, 400);
		this.server.runOnServer(s -> player(s).gameMode.destroyBlock(FAR));
		check(this.entry(Level.OVERWORLD, FAR) == null, "a mined beacon is forgotten");
	}

	/** The world owner may always change the settings, so this needs another player. */
	private void testPermissions() {
		TeleportSettings.set(TeleportSettings.DEFAULT);
		TeleportSettings changed = TeleportSettings.DEFAULT.withCost(CostType.XP);
		this.server.runOnServer(s -> {
			FakePlayer guest = FakePlayer.get(s.overworld());
			guest.setPos(Vec3.atBottomCenterOf(HOME.west()));
			guest.containerMenu = ((BeaconBlockEntity)s.overworld().getBlockEntity(HOME)).createMenu(7, guest.getInventory(), guest);
			TeleportService.updateSettings(guest, 7, changed);
			check(TeleportSettings.get().equals(TeleportSettings.DEFAULT), "ordinary players cannot change the settings");
			TeleportService.rename(guest, 7, "낙서");
			check(nameOn(s, HOME).equals("집으로"), "ordinary players cannot rename beacons of others");
			s.getPlayerList().op(guest.nameAndId());
			TeleportService.updateSettings(guest, 7, changed);
			check(TeleportSettings.get().equals(changed), "operators can");
			TeleportService.rename(guest, 7, "관리자");
			check(nameOn(s, HOME).equals("관리자"), "operators can rename them");
			TeleportService.rename(guest, 7, "집으로");
			s.getPlayerList().deop(guest.nameAndId());
		});
	}

	private void testSavedWithWorld() {
		BeaconRegistry.Entry mine = this.entry(Level.OVERWORLD, MINE);
		check(mine != null && mine.active() && mine.owner().isPresent() && mine.visitors().size() == 1, "beacons survive a restart, got " + mine);
		check(mine.name().orElseThrow().getString().equals("광산"), "names survive a restart");
		check(this.name(HOME).equals("집으로"), "names given on the teleport tab survive too, got " + this.name(HOME));
		check(TeleportSettings.get().xpLevels() == 7, "the settings of a world survive a restart, got " + TeleportSettings.get());
		TeleportSettings.set(TeleportSettings.DEFAULT);
		this.openByHand(HOME);
		this.clickTab(BeaconTabs.Tab.TELEPORT);
		check(this.listed().equals(List.of(MINE)), "the list is the same after a restart, got " + this.listed());
		this.clickRow(0);
		this.assertArrived(Level.OVERWORLD, MINE);
	}

	// Helpers

	private void visitNether() {
		this.movePlayer(Level.NETHER, NETHER);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER, 400);
		this.server.runOnServer(s -> player(s).openMenu((BeaconBlockEntity)s.getLevel(Level.NETHER).getBlockEntity(NETHER)));
		this.context.waitForScreen(BeaconScreen.class);
		this.close();
	}

	/** Stands next to the beacon and right-clicks it. */
	private void openByHand(final BlockPos beacon) {
		this.server.runOnServer(s -> Cooldown.clear());
		this.movePlayer(Level.OVERWORLD, beacon);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Level.OVERWORLD && TestGame.screen(client) == null
			&& client.level.getBlockState(beacon).is(Blocks.BEACON), 400);
		this.context.waitTicks(5);
		// The test API can do this itself only from 26.2 on.
		this.server.runOnServer(s -> player(s).lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(beacon)));
		this.context.waitTicks(3);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitForScreen(BeaconScreen.class);
		this.context.waitFor(client -> this.dataOn(TestGame.screen(client)) != null);
		this.context.waitTicks(2);
	}

	private void movePlayer(final ResourceKey<Level> dimension, final BlockPos beacon) {
		this.command("execute in %s run tp @a %s %d %s".formatted(dimension.identifier(), beacon.getX() - 0.5, beacon.getY(), beacon.getZ() + 0.5));
		this.context.waitTicks(3);
	}

	private void replaceText(final String text) {
		// Where the click before put the cursor depends on how wide the version draws the letters.
		this.context.getInput().pressKey(TestGame.input("key.keyboard.end"));
		for (int i = 0; i < 12; i++) {
			this.context.getInput().pressKey(TestGame.input("key.keyboard.backspace"));
		}

		// Real typing sends the key as well as the character.
		this.context.getInput().pressKey(options -> options.keyInventory);
		this.context.getInput().typeChars(text);
		this.context.waitTicks(2);
	}

	/** The name as the block and the list know it; they must agree. */
	private String name(final BlockPos pos) {
		return this.server.computeOnServer(s -> nameOn(s, pos));
	}

	private static String nameOn(final MinecraftServer server, final BlockPos pos) {
		Component block = ((BeaconBlockEntity)server.overworld().getBlockEntity(pos)).getCustomName();
		Component listed = BeaconRegistry.get(server).get(at(Level.OVERWORLD, pos)).name().orElse(null);
		check(java.util.Objects.equals(block, listed), "block and list agree on the name " + block);
		return block == null ? "" : block.getString();
	}

	private void close() {
		this.context.runOnClient(client -> TestGame.screen(client).onClose());
		this.context.waitTicks(3);
	}

	private void clickTab(final BeaconTabs.Tab tab) {
		this.click(-12, tab.ordinal() * 28 + 14);
		check(this.tab() == tab, "clicking the tab " + tab + " opens it");
	}

	private void clickRow(final int row) {
		this.click(60, 22 + row * 15 + 7);
	}

	private void clickSetting(final int row, final int x) {
		this.click(12 + x, 10 + row * 17 + 8);
	}

	/** Shift-clicks nothing: moves the only emerald into the payment slot with two ordinary clicks. */
	private void insertPayment() {
		int slot = this.context.computeOnClient(client -> client.player.containerMenu.slots.stream().filter(s -> s.getItem().is(Items.EMERALD)).findFirst().orElseThrow().index);
		int[] at = this.context.computeOnClient(client -> new int[]{client.player.containerMenu.getSlot(slot).x + 8, client.player.containerMenu.getSlot(slot).y + 8});
		this.click(at[0], at[1]);
		this.click(144, 118);
		check(this.server.computeOnServer(s -> player(s).containerMenu.getSlot(0).hasItem()), "the emerald is in the payment slot");
	}

	/** Position relative to the beacon window, in GUI pixels. */
	private void moveCursor(final int x, final int y) {
		double[] at = this.context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			int left = (TestGame.screen(client).width - 230) / 2;
			int top = (TestGame.screen(client).height - 219) / 2;
			return new double[]{(left + x) * scale, (top + y) * scale};
		});
		this.context.getInput().setCursorPos(at[0], at[1]);
		this.context.waitTick();
	}

	private void click(final int x, final int y) {
		this.moveCursor(x, y);
		this.context.getInput().pressMouse(TestGame.input("key.mouse.left"));
		this.context.waitTicks(5);
	}

	private BeaconListPayload data() {
		return this.context.computeOnClient(client -> this.dataOn(TestGame.screen(client)));
	}

	private BeaconListPayload dataOn(final Object screen) {
		return this.read(screen, BeaconListPayload.class);
	}

	/** The tab that is selected: of the two fields of this type the one that belongs to the screen. */
	private BeaconTabs.Tab tabOn(final Object screen) {
		return this.read(screen, BeaconTabs.Tab.class);
	}

	/** Reads what the mixin added to the beacon screen: the only instance field of this type. */
	private <T> T read(final Object screen, final Class<T> type) {
		try {
			for (Field field : BeaconScreen.class.getDeclaredFields()) {
				if (field.getType() == type && screen instanceof BeaconScreen && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
					field.setAccessible(true);
					return type.cast(field.get(screen));
				}
			}

			return null;
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private List<BlockPos> listed() {
		return this.data().beacons().stream().map(entry -> entry.pos().pos()).toList();
	}

	private String refusal() {
		return this.data().notice()
			.map(notice -> ((net.minecraft.network.chat.contents.TranslatableContents)notice.getContents()).getKey().replace("lightpath.refused.", ""))
			.orElse("none");
	}

	/** The test API has this itself only from 26.2 on. */
	private void waitForServer(final java.util.function.Predicate<net.minecraft.server.MinecraftServer> ready, final int ticks) {
		for (int tick = 0; !this.server.computeOnServer(ready::test); tick++) {
			if (tick >= ticks) {
				throw new AssertionError("the server took too long");
			}

			this.context.waitTick();
		}
	}

	private void assertArrived(final ResourceKey<Level> dimension, final BlockPos beacon) {
		this.waitForServer(s -> player(s).level().dimension() == dimension && player(s).position().distanceTo(Vec3.atBottomCenterOf(beacon)) < 2.5, 200);
		this.context.waitTicks(5);
		String where = this.server.computeOnServer(s -> player(s).level().dimension().identifier() + " " + player(s).position());
		check(this.server.computeOnServer(s -> player(s).level().dimension() == dimension && player(s).position().distanceTo(Vec3.atBottomCenterOf(beacon)) < 2.5
			&& !(player(s).containerMenu instanceof net.minecraft.world.inventory.BeaconMenu)), "arrived at " + beacon + ", was at " + where);
	}

	private BeaconRegistry.Entry entry(final ResourceKey<Level> dimension, final BlockPos pos) {
		return this.server.computeOnServer(s -> BeaconRegistry.get(s).get(at(dimension, pos)));
	}

	private int levels() {
		return this.server.computeOnServer(s -> player(s).experienceLevel);
	}

	private int emeralds() {
		return this.server.computeOnServer(s -> player(s).getInventory().countItem(Items.EMERALD));
	}

	private void command(final String command) {
		this.server.runCommand(command);
	}

	private static GlobalPos at(final ResourceKey<Level> dimension, final BlockPos pos) {
		return GlobalPos.of(dimension, pos);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("FAILED: " + what);
		}

		System.out.println("[lightpath-test] ok: " + what);
	}
}
