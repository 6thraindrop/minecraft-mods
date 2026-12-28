package bountifulcrops.cooking.client;

import bountifulcrops.cooking.BountifulCooking;
import bountifulcrops.cooking.CookbookItem;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.MachineMenu;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;

/** 요리책, 도구 화면과, 도마와 프라이팬에 올린 재료의 그림을 등록한다. */
public class BountifulCookingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CookbookItem.openScreen = () -> Minecraft.getInstance().gui.setScreen(new CookbookScreen());
		// 같은 객체를 두 번 등록하면 게임이 켜지지 않으므로 도구마다 새로 만든다. 람다는 하나를 돌려쓸 수 있어 쓰지 않는다
		BountifulCooking.MENUS.keySet().forEach(tool ->
			Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, BountifulCooking.id(tool.getSerializedName())), new MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>() {
				@Override
				public MachineScreen create(final MachineMenu menu, final Inventory inventory, final Component title) {
					return new MachineScreen(menu, inventory, title);
				}
			}));
		BlockEntityRendererProvider<HandToolBlockEntity, HandToolRenderer.State> renderer = HandToolRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, BountifulCooking.id("hand_tool")), renderer);
	}
}
