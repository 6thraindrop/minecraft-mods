package bountifulcrops.core;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.world.level.block.Block;

public class BountifulCoreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockColorRegistry.register(List.of(BlockTintSources.foliage()), CropPack.FRUIT_LEAVES.toArray(Block[]::new));
		ClientPlayNetworking.registerGlobalReceiver(VanillaRulesPayload.TYPE, (payload, context) -> VanillaCrops.enabledOnServer = payload.enabled());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> VanillaCrops.enabledOnServer = false);
	}
}
