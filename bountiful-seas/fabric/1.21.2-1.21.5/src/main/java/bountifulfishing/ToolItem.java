package bountifulfishing;

import net.minecraft.world.item.Item;

/** 닳는 도구. 이 버전에서는 {@link Game#tool}이 고치는 재료를 정한다. */
abstract class ToolItem extends Item {
	ToolItem(final Item repairedWith, final Item.Properties properties) {
		super(properties);
	}
}
