package bountifulcrops.core;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** 심지는 않는 수확물과 나무 열매. 제철을 설명에 보여준다. */
class ProduceItem extends Item {
	private final CropDefinition crop;

	ProduceItem(final CropDefinition crop, final Item.Properties properties) {
		super(properties);
		this.crop = crop;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final @Nullable Level level, final List<Component> lines, final TooltipFlag flag
	) {
		Consumer<Component> builder = lines::add;
		SeedItem.addSeasons(this.crop, "season", builder);
	}
}
