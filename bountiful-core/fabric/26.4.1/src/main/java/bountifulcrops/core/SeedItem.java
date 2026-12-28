package bountifulcrops.core;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** 씨앗, 종균, 묘목처럼 심는 아이템. 맞는 기후와 제철을 설명에 보여준다. */
class SeedItem extends BlockItem {
	private final CropDefinition crop;

	SeedItem(final CropDefinition crop, final Block block, final Item.Properties properties) {
		super(block, properties);
		this.crop = crop;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final Item.TooltipContext context, final TooltipDisplay display, final Consumer<Component> builder, final TooltipFlag flag
	) {
		builder.accept(line("climate", this.crop.needs().climates(), Climate::displayName));
		if (Season.isTracked()) {
			// 나무의 제철은 심는 때가 아니라 열매가 여는 때다
			String label = this.crop.kind() == CropDefinition.Kind.TREE ? "fruit_season" : "season";
			List<Season> usual = this.crop.seasons().stream().filter(season -> !season.isTropical()).toList();
			List<Season> tropical = this.crop.seasons().stream().filter(Season::isTropical).toList();
			if (!usual.isEmpty()) {
				builder.accept(line(label, usual, Season::displayName));
			}
			if (!tropical.isEmpty()) {
				builder.accept(line(usual.isEmpty() ? label : "tropics", tropical, Season::displayName));
			}
		}
	}

	private static <T extends Enum<T>> Component line(final String label, final Collection<T> values, final Function<T, Component> name) {
		Component list = ComponentUtils.formatList(values.stream().sorted().toList(), name);
		return Component.translatable("tooltip." + BountifulCore.ID + "." + label, list).withStyle(ChatFormatting.GRAY);
	}
}
