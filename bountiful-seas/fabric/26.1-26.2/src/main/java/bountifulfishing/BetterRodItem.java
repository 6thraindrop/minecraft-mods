package bountifulfishing;

import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 희귀한 물고기를 더 잘 낚는 낚싯대. */
public class BetterRodItem extends FishingRodItem {
	private final int rareBonus;

	BetterRodItem(final int rareBonus, final Item.Properties properties) {
		super(properties);
		this.rareBonus = rareBonus;
	}

	static int rareBonus(final @Nullable ItemInstance rod) {
		return rod instanceof ItemStack stack && stack.getItem() instanceof BetterRodItem better ? better.rareBonus : 1;
	}
}
