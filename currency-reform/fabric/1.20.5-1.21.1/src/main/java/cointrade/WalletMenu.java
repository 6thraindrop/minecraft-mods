package cointrade;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 지갑 화면. 버튼으로 동전을 꺼내거나 낱개 동전을 모두 넣는다. */
public class WalletMenu extends AbstractContainerMenu {
	public static final int DEPOSIT_ALL = 100;
	public static final int STACK = 64;
	private static final int INVENTORY_TOP = 85;
	private static final int MAIN_SLOTS = 27;

	public WalletMenu(final int containerId, final Inventory inventory) {
		super(CoinVillageTrade.WALLET_MENU, containerId);
		for (int slot = 0; slot < MAIN_SLOTS; slot++) {
			this.addSlot(new Slot(inventory, 9 + slot, 8 + slot % 9 * 18, INVENTORY_TOP + slot / 9 * 18));
		}

		for (int slot = 0; slot < 9; slot++) {
			this.addSlot(new Slot(inventory, slot, 8 + slot * 18, INVENTORY_TOP + 58));
		}
	}

	public static int withdrawButton(final Coin coin, final boolean wholeStack) {
		return coin.ordinal() * 2 + (wholeStack ? 1 : 0);
	}

	@Override
	public boolean clickMenuButton(final Player player, final int buttonId) {
		if (buttonId == DEPOSIT_ALL) {
			Purse.tidy(player.getInventory());
			return true;
		}

		if (buttonId < 0 || buttonId >= Coin.values().length * 2) {
			return false;
		}

		Purse.withdraw(player.getInventory(), Coin.values()[buttonId / 2], buttonId % 2 == 1 ? STACK : 1);
		return true;
	}

	/** 동전은 지갑에 넣고, 나머지는 인벤토리와 단축 칸 사이를 오간다. */
	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		var slot = this.slots.get(slotIndex);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}

		ItemStack before = stack.copy();
		boolean moved = Purse.deposit(player.getInventory(), stack)
			|| (slotIndex < MAIN_SLOTS ? this.moveItemStackTo(stack, MAIN_SLOTS, this.slots.size(), false) : this.moveItemStackTo(stack, 0, MAIN_SLOTS, false));
		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return before;
	}

	@Override
	public boolean stillValid(final Player player) {
		return Purse.hasWallet(player.getInventory()) || this.getCarried().is(CoinVillageTrade.WALLET);
	}
}
