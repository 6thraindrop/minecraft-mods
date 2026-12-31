package grindset.client;

import com.mojang.blaze3d.platform.InputConstants;
import grindset.auto.AutoTraderContent;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderViewPayload;
import grindset.registry.RegistryContent;
import grindset.registry.RegistryViewPayload;
import grindset.registry.SellerView;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;

public class GrindsetVillagerClient implements ClientModInitializer {
	/** 등록소 화면에서만 듣는 키라서 점프와 같은 Space여도 서로 방해하지 않는다. 26.3부터 키의 번호가 달라서 이름으로 찾는다. */
	public static final KeyMapping TRADE_ALL = new KeyMapping(
		"key.grindset_villager.trade_all", InputConstants.getKey("key.keyboard.space").getValue(), KeyMapping.Category.INVENTORY
	);

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(TRADE_ALL);
		MenuScreens.register(RegistryContent.MENU, RegistryScreen::new);
		MenuScreens.register(AutoTraderContent.MENU, AutoTraderScreen::new);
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
