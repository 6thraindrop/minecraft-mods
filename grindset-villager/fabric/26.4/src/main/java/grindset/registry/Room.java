package grindset.registry;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 아이템을 바닥에 떨어뜨리지 않으려고 미리 자리를 확인한다. */
final class Room {
	private Room() {
	}

	/** 모두 함께 넣을 자리가 있는지. 인벤토리는 바꾸지 않는다. */
	static boolean fits(final Inventory inventory, final List<ItemStack> incoming) {
		List<ItemStack> slots = new ArrayList<>(inventory.getNonEquipmentItems().stream().map(ItemStack::copy).toList());
		return incoming.stream().allMatch(stack -> insert(slots, stack));
	}

	private static boolean insert(final List<ItemStack> slots, final ItemStack stack) {
		int left = stack.getCount();
		for (ItemStack slot : slots) {
			if (ItemStack.isSameItemSameComponents(slot, stack)) {
				int moved = Math.min(left, Math.max(0, slot.getMaxStackSize() - slot.getCount()));
				slot.grow(moved);
				left -= moved;
			}
		}

		for (int i = 0; i < slots.size() && left > 0; i++) {
			if (slots.get(i).isEmpty()) {
				int moved = Math.min(left, stack.getMaxStackSize());
				slots.set(i, stack.copyWithCount(moved));
				left -= moved;
			}
		}

		return left <= 0;
	}
}
