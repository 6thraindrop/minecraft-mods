package bountifulcrops.core;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** 씨앗, 종균, 묘목처럼 심는 아이템. 맞는 기후와 제철을 설명에 보여준다. */
class SeedItem extends BlockItem {
	private final CropDefinition crop;

	SeedItem(final CropDefinition crop, final Block block, final Item.Properties properties) {
		super(block, properties);
		this.crop = crop;
	}

	@Override
	public String getDescriptionId() {
		return this.crop.kind() == CropDefinition.Kind.TREE ? super.getDescriptionId() : this.getOrCreateDescriptionId();
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final @Nullable Level level, final List<Component> lines, final TooltipFlag flag
	) {
		Consumer<Component> builder = lines::add;
		if (Climate.LIMITS_GROWTH) {
			builder.accept(line("climate", this.crop.needs().climates(), Climate::displayName));
		}
		// 나무의 제철은 심는 때가 아니라 열매가 여는 때다
		addSeasons(this.crop, this.crop.kind() == CropDefinition.Kind.TREE ? "fruit_season" : "season", builder);
	}

	/** 계절 모드가 있으면 제철을 적는다. */
	static void addSeasons(final CropDefinition crop, final String label, final Consumer<Component> builder) {
		if (Season.isTracked()) {
			List<Season> usual = seasons(crop, false);
			List<Season> tropical = seasons(crop, true);
			if (!usual.isEmpty()) {
				builder.accept(line(label, usual, Season::displayName));
			}
			if (!tropical.isEmpty()) {
				builder.accept(line(usual.isEmpty() ? label : "tropics", tropical, Season::displayName));
			}
		}
	}

	/** 사계절이 있는 곳이나 열대에서의 제철. 기후 모드가 있으면 그곳에서 자라지 않는 작물에는 없다. */
	private static List<Season> seasons(final CropDefinition crop, final boolean tropical) {
		Set<Season> seasons = crop.seasons();
		return Stream.of(Season.values())
			.filter(season -> season.isTropical() == tropical && (Climate.LIMITS_GROWTH ? seasons.contains(season) : season.suits(seasons)))
			.toList();
	}

	private static <T extends Enum<T>> Component line(final String label, final Collection<T> values, final Function<T, Component> name) {
		Component list = ComponentUtils.formatList(values.stream().sorted().toList(), name);
		return Component.translatable("tooltip." + BountifulCore.ID + "." + label, list).withStyle(ChatFormatting.GRAY);
	}
}
