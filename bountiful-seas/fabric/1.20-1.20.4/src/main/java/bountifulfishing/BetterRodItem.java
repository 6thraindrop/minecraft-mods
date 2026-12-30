package bountifulfishing;

import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 희귀한 물고기를 더 잘 낚는 낚싯대. */
public class BetterRodItem extends FishingRodItem {
	private final int rareBonus;
	private final Item repairedWith;

	BetterRodItem(final int rareBonus, final Item repairedWith, final Item.Properties properties) {
		super(properties);
		this.rareBonus = rareBonus;
		this.repairedWith = repairedWith;
	}

	@Override
	public boolean isValidRepairItem(final ItemStack rod, final ItemStack material) {
		return material.is(this.repairedWith);
	}

	static int rareBonus(final @Nullable ItemStack rod) {
		return rod != null && rod.getItem() instanceof BetterRodItem better ? better.rareBonus : 1;
	}
}
