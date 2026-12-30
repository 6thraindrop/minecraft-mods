package bountifulcrops.core;

import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.block.Block;

public class BountifulCoreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ColorProviderRegistry.BLOCK.register(
			(state, level, pos, index) -> level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.FOLIAGE_DEFAULT,
			CropPack.TREE_LEAVES.toArray(Block[]::new)
		);
		CropPack.CUTOUT.addAll(List.of(BountifulCore.TRELLIS, BountifulCore.WITHERED_CROP));
		try {
			BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, CropPack.CUTOUT.toArray(Block[]::new));
		} catch (NoClassDefFoundError old) {
			drawCutoutIn1215();
		}
		ClientPlayNetworking.registerGlobalReceiver(VanillaRulesPayload.TYPE, (payload, context) -> VanillaCrops.enabledOnServer = payload.enabled());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> VanillaCrops.enabledOnServer = false);
	}

	/** 1.21.5에는 투명한 곳이 있는 블록을 알리는 방법이 다르다. */
	private static void drawCutoutIn1215() {
		try {
			Class<?> map = Class.forName("net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap");
			Object cutout = Class.forName("net.minecraft.class_1921").getMethod("method_23581").invoke(null);
			Stream.of(map.getMethods()).filter(method -> method.getName().equals("putBlocks")).findFirst().orElseThrow()
				.invoke(map.getField("INSTANCE").get(null), cutout, CropPack.CUTOUT.toArray(Block[]::new));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
