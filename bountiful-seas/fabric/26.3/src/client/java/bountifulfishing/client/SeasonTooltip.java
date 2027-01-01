package bountifulfishing.client;

import bountifulfishing.Seasons;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

/** 계절 모드가 함께 있으면 해초의 이름 아래에 제철을 넣는다. 글은 계절 모드 안에 있는 것을 쓴다. */
final class SeasonTooltip {
	private SeasonTooltip() {
	}

	static void init() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			List<String> seasons = Seasons.of(stack.getItem());
			if (!seasons.isEmpty() && !lines.isEmpty()) {
				Component list = ComponentUtils.formatList(seasons, season -> Component.translatable("season.shared_soil." + season));
				lines.add(1, Component.translatable("tooltip.shared_soil.season", list).withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
