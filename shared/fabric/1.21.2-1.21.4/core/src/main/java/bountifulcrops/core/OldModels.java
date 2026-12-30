package bountifulcrops.core;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

/** 1.21.5는 22.5도의 배수로만 기울인 모델을 읽는다. 그 버전에서만 각도를 맞춘 모델로 바꾼다. */
public final class OldModels {
	private OldModels() {
	}

	public static void enableIn1215(final String modId) {
		if (FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString().equals("1.21.5")) {
			ResourceManagerHelper.registerBuiltinResourcePack(
				ResourceLocation.fromNamespaceAndPath(modId, "old_models"), FabricLoader.getInstance().getModContainer(modId).orElseThrow(), ResourcePackActivationType.ALWAYS_ENABLED
			);
		}
	}
}
