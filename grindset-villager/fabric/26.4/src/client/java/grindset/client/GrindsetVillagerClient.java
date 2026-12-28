package grindset.client;

import com.mojang.blaze3d.platform.InputConstants;
import grindset.GrindsetVillager;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderViewPayload;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryViewPayload;
import grindset.registry.SellerView;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class GrindsetVillagerClient implements ClientModInitializer {
	/** 등록소 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. */
	public static final KeyMapping TRADE_ALL = new KeyMapping(
		"key.grindset_villager.trade_all", InputConstants.KEY_SPACE, KeyMapping.Category.INVENTORY
	);

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(TRADE_ALL, KeyMappingContext.forScreen(RegistryScreen.class));
		MenuScreens.ScreenConstructor<RegistryMenu, RegistryScreen> registry = RegistryScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, GrindsetVillager.id("registry")), registry);
		MenuScreens.ScreenConstructor<AutoTraderMenu, AutoTraderScreen> autoTrader = AutoTraderScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, GrindsetVillager.id("auto_trader")), autoTrader);
		ClientPlayNetworking.registerGlobalReceiver(AutoTraderViewPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof AutoTraderMenu menu && menu.containerId == payload.containerId()) {
				menu.setView(payload);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(RegistryViewPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof SellerView menu && context.player().containerMenu.containerId == payload.containerId()) {
				menu.setSellers(payload.sellers());
			}
		});
	}
}
