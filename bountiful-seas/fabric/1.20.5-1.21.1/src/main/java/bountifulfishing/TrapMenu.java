package bountifulfishing;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 통발 화면의 칸: 미끼 1칸, 잡은 것 6칸, 플레이어 소지품. */
public class TrapMenu extends AbstractContainerMenu {
	private final Container trap;

	public TrapMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(TrapBlockEntity.SIZE));
	}

	TrapMenu(final int containerId, final Inventory inventory, final Container trap) {
		super(TrapContent.MENU, containerId);
		this.trap = trap;
		this.addSlot(new Slot(trap, TrapBlockEntity.BAIT, 35, 29) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return Bait.of(stack) != null;
			}
		});
		for (int i = 0; i < TrapBlockEntity.CATCHES; i++) {
			this.addSlot(new Slot(trap, 1 + i, 89 + i % 3 * 18, 20 + i / 3 * 18) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return false;
				}
			});
		}
		for (int i = 0; i < 27; i++) {
			this.addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 84 + i / 9 * 18));
		}
		for (int i = 0; i < 9; i++) {
			this.addSlot(new Slot(inventory, i, 8 + i * 18, 142));
		}
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.trap.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		Slot slot = this.slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean fromTrap = index < TrapBlockEntity.SIZE;
		boolean moved = fromTrap
			? this.moveItemStackTo(stack, TrapBlockEntity.SIZE, this.slots.size(), true)
			: this.moveItemStackTo(stack, TrapBlockEntity.BAIT, TrapBlockEntity.BAIT + 1, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.set(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}
}
