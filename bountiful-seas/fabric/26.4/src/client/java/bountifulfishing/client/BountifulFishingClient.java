package bountifulfishing.client;

import bountifulfishing.BountifulFishing;
import bountifulfishing.ThrownNet;
import bountifulfishing.TrapContent;
import bountifulfishing.TrapMenu;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class BountifulFishingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SeasonTooltip.init();
		MenuScreens.ScreenConstructor<TrapMenu, TrapScreen> trap = TrapScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, BountifulFishing.id("fish_trap")), trap);
		// 펼친 그물은 두 칸 크기로 보인다
		EntityRendererProvider<ThrownNet> net = context -> new ThrownItemRenderer<>(context, 4.0F, false);
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ResourceKey.create(ClientRegistries.ENTITY_RENDERER, BountifulFishing.id("thrown_net")), net);
	}
}
