package bountifulcrops.fruits;

import bountifulcrops.core.CropPack;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModification;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class BountifulFruits implements ModInitializer {
	public static final String ID = "bountiful_fruits";
	private static final List<String> BERRY_BUSHES = List.of("blueberry", "raspberry");

	@Override
	public void onInitialize() {
		CropPack.register(ID);
		BiomeModification berries = BiomeModifications.create(Identifier.fromNamespaceAndPath(ID, "berry_bushes"));
		replaceSweetBerries(berries, "patch_berry_common", "patch_common");
		replaceSweetBerries(berries, "patch_berry_rare", "patch_rare");
	}

	/** 새로 만드는 땅에서 달콤한 열매 덤불이 나던 자리에 같은 빈도로 야생 블루베리와 라즈베리가 나게 한다. */
	private static void replaceSweetBerries(final BiomeModification berries, final String vanilla, final String replacement) {
		ResourceKey<PlacedFeature> sweetBerries = ResourceKey.create(Registries.PLACED_FEATURE, Identifier.withDefaultNamespace(vanilla));
		berries.add(ModificationPhase.REPLACEMENTS, biome -> biome.hasPlacedFeature(sweetBerries), context -> {
			context.getGenerationSettings().removeFeature(sweetBerries);
			for (String bush : BERRY_BUSHES) {
				context.getGenerationSettings().addFeature(
					GenerationStep.Decoration.VEGETAL_DECORATION,
					ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(ID, bush + "_" + replacement))
				);
			}
		});
	}
}
