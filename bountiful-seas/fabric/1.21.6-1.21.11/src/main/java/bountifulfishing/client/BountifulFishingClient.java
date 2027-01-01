package bountifulfishing.client;

import bountifulfishing.BountifulFishing;
import bountifulfishing.NetContent;
import bountifulfishing.TrapContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public class BountifulFishingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SeasonTooltip.init();
		MenuScreens.register(TrapContent.MENU, TrapScreen::new);
		// 펼친 그물은 두 칸 크기로 보인다
		EntityRendererRegistry.register(NetContent.THROWN_NET, context -> new ThrownItemRenderer<>(context, 4.0F, false));
		GameClient.init(BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(BountifulFishing.ID)).toArray(Block[]::new));
	}
}
