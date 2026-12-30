package bountifulcrops.core;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;

public class BountifulCoreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ColorProviderRegistry.BLOCK.register(
			(state, level, pos, index) -> level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(),
			CropPack.TREE_LEAVES.toArray(Block[]::new)
		);
		CropPack.CUTOUT.addAll(List.of(BountifulCore.TRELLIS, BountifulCore.WITHERED_CROP));
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), CropPack.CUTOUT.toArray(Block[]::new));
		ClientPlayNetworking.registerGlobalReceiver(VanillaRulesPayload.TYPE, (payload, context) -> VanillaCrops.enabledOnServer = payload.enabled());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> VanillaCrops.enabledOnServer = false);
	}
}
