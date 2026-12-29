package cointrade;

import cointrade.mixin.MerchantMenuAccessor;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 직업이 있는 주민이 해 주는 환전. 재고와 주민 경험치에는 영향을 주지 않는다. */
public final class Exchange {
	/** 에메랄드 1개의 값. 살 때와 팔 때가 같다. */
	public static final int EMERALD_VALUE = 30;
	private static final int STACK = 64;

	public enum Action {
		SELL_EMERALDS,
		BUY_EMERALDS,
		TIDY_COINS
	}

	private Exchange() {
	}

	public static void handle(final ServerPlayer player, final ExchangePayload payload) {
		if (player.containerMenu instanceof MerchantMenu menu
			&& menu.containerId == payload.containerId()
			&& payload.action() >= 0
			&& payload.action() < Action.values().length
			&& !player.isSpectator()
			&& menu.stillValid(player)
			&& ((MerchantMenuAccessor)menu).coinTrade$trader() instanceof Villager villager
			&& hasJob(villager)
			&& run(player.getInventory(), Action.values()[payload.action()], payload.many())) {
			villager.level().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
			menu.broadcastChanges();
		}
	}

	private static boolean hasJob(final Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		return !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT);
	}

	/** 실제로 바꾼 것이 있으면 참. */
	public static boolean run(final Inventory inventory, final Action action, final boolean many) {
		return switch (action) {
			case SELL_EMERALDS -> sellEmeralds(inventory, many ? Integer.MAX_VALUE : 1);
			case BUY_EMERALDS -> buyEmeralds(inventory, many ? STACK : 1);
			case TIDY_COINS -> Purse.tidy(inventory);
		};
	}

	private static boolean sellEmeralds(final Inventory inventory, final int limit) {
		List<ItemStack> before = Purse.snapshot(inventory);
		int sold = removeEmeralds(inventory, limit);
		long price = (long)sold * EMERALD_VALUE;
		if (sold > 0 && !Purse.hasRoomFor(inventory, price)) {
			Purse.restore(inventory, before);
			return false;
		}

		Purse.give(inventory, price);
		return sold > 0;
	}

	private static int removeEmeralds(final Inventory inventory, final int limit) {
		int removed = 0;
		for (int slot = 0; slot < inventory.getContainerSize() && removed < limit; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (isPlainEmerald(stack)) {
				int used = Math.min(stack.getCount(), limit - removed);
				inventory.removeItem(slot, used);
				Purse.changed(inventory, slot);
				removed += used;
			}
		}

		return removed;
	}

	private static boolean buyEmeralds(final Inventory inventory, final int limit) {
		int affordable = (int)Math.min(limit, Purse.total(inventory) / EMERALD_VALUE);
		int count = Math.min(affordable, roomForEmeralds(inventory));
		if (count == 0) {
			return false;
		}

		// 거스름돈이 빈칸을 차지하기 전에 에메랄드부터 넣는다
		inventory.add(-1, new ItemStack(Items.EMERALD, count));
		if (!Purse.take(inventory, (long)count * EMERALD_VALUE)) {
			removeEmeralds(inventory, count);
			return false;
		}

		return true;
	}

	private static int roomForEmeralds(final Inventory inventory) {
		int room = 0;
		for (ItemStack stack : inventory.getNonEquipmentItems()) {
			if (stack.isEmpty()) {
				room += STACK;
			} else if (isPlainEmerald(stack)) {
				room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
			}
		}

		return room;
	}

	public static boolean isPlainEmerald(final ItemStack stack) {
		return stack.is(Items.EMERALD) && stack.getComponentsPatch().isEmpty();
	}
}
