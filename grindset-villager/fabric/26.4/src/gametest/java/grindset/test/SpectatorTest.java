package grindset.test;

import static grindset.test.TestKit.expect;
import static grindset.test.TestKit.player;

import grindset.auto.AutoTraderBlockEntity;
import grindset.auto.AutoTraderContent;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderSelectPayload;
import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;

/** 관전 모드인 사람은 보기만 하고 바꾸지 못한다. */
public class SpectatorTest {
	private static final BlockPos REGISTRY = new BlockPos(4, 2, 4);
	private static final BlockPos TRADER = new BlockPos(5, 2, 4);

	@GameTest
	public void spectatorsOnlyLook(final GameTestHelper test) {
		Villager villager = RegistryTest.farmer(test, RegistryTest.bread(5, 10));
		GlobalPos registry = RegistryTest.place(test, REGISTRY, Job.FARMER);
		expect(test, CardItem.toggle(test.getLevel(), registry, villager) == CardItem.Result.ADDED, "등록되어야 한다");
		test.setBlock(TRADER, AutoTraderContent.BLOCK);
		AutoTraderBlockEntity trader = (AutoTraderBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(TRADER));

		AutoTraderSelectPayload first = new AutoTraderSelectPayload(4, villager.getUUID(), 0);
		ServerPlayer watcher = player(test, GameType.SPECTATOR);
		open(watcher, trader).select(watcher, first);
		expect(test, trader.trade() == null, "관전 모드에서는 거래를 고르지 못해야 한다");

		list(test, watcher).removeMember(villager.getUUID());
		RegistryBook book = RegistryBook.get(test.getLevel().getServer());
		expect(test, registry.equals(book.homeOf(villager.getUUID())), "관전 모드에서는 등록을 풀지 못해야 한다");

		ServerPlayer player = player(test);
		open(player, trader).select(player, first);
		expect(test, trader.trade() != null, "서바이벌에서는 고를 수 있어야 한다");
		list(test, player).removeMember(villager.getUUID());
		expect(test, book.homeOf(villager.getUUID()) == null, "서바이벌에서는 등록을 풀 수 있어야 한다");
		villager.discard();
		test.succeed();
	}

	private static AutoTraderMenu open(final ServerPlayer player, final AutoTraderBlockEntity trader) {
		AutoTraderMenu menu = (AutoTraderMenu)trader.createMenu(4, player.getInventory(), player);
		player.containerMenu = menu;
		menu.broadcastChanges();
		return menu;
	}

	private static RegistryMenu list(final GameTestHelper test, final ServerPlayer player) {
		return new RegistryMenu(5, player.getInventory(), test.getLevel(), test.absolutePos(REGISTRY), Job.FARMER);
	}
}
