package bountifulcrops.core;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** 심지는 않는 수확물과 나무 열매. 제철을 설명에 보여준다. */
class ProduceItem extends Item {
	private final CropDefinition crop;

	ProduceItem(final CropDefinition crop, final Item.Properties properties) {
		super(properties);
		this.crop = crop;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final Item.TooltipContext context, final TooltipDisplay display, final Consumer<Component> builder, final TooltipFlag flag
	) {
		SeedItem.addSeasons(this.crop, "season", builder);
	}
}
