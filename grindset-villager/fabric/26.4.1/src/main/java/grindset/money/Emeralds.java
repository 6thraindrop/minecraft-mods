package grindset.money;

import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 화폐 모드가 없을 때의 돈. 에메랄드 1개가 1이다. */
final class Emeralds implements Money {
	private static final Unit EMERALD = new Unit(Items.EMERALD, 1);

	@Override
	public List<Unit> units() {
		return List.of(EMERALD);
	}

	@Override
	public Unit payout() {
		return EMERALD;
	}

	@Override
	public long perEmerald() {
		return 1;
	}

	/** 이름을 바꾼 에메랄드처럼 따로 간직할 만한 것은 돈으로 세지 않는다. */
	@Override
	public long value(final ItemStack stack) {
		return stack.is(Items.EMERALD) && stack.getComponentsPatch().isEmpty() ? stack.getCount() : 0;
	}

	@Override
	public long total(final Inventory inventory) {
		long sum = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			sum += this.value(inventory.getItem(slot));
		}

		return sum;
	}
}
