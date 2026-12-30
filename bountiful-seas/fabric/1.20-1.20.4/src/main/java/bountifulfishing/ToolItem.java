package bountifulfishing;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 닳는 도구. 마법을 붙일 수 있고 {@code repairedWith}로 고친다. */
abstract class ToolItem extends Item {
	private final Item repairedWith;

	ToolItem(final Item repairedWith, final Item.Properties properties) {
		super(properties);
		this.repairedWith = repairedWith;
	}

	@Override
	public boolean isValidRepairItem(final ItemStack tool, final ItemStack material) {
		return material.is(this.repairedWith);
	}

	@Override
	public int getEnchantmentValue() {
		return 1;
	}
}
