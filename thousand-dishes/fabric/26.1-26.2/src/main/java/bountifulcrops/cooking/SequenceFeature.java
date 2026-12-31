package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** 같은 자리에 여러 지형을 차례로 놓는다. 26.3부터는 게임에 있는 것이다. */
final class SequenceFeature extends Feature<SequenceFeature.Parts> {
	record Parts(List<Holder<PlacedFeature>> features) implements FeatureConfiguration {
		private static final Codec<Parts> CODEC = PlacedFeature.CODEC.listOf().fieldOf("features").xmap(Parts::new, Parts::features).codec();

		@Override
		public Stream<Holder<ConfiguredFeature<?, ?>>> getSubFeatures() {
			return this.features.stream().flatMap(feature -> feature.value().getFeatures());
		}
	}

	SequenceFeature() {
		super(Parts.CODEC);
	}

	@Override
	public boolean place(final FeaturePlaceContext<Parts> context) {
		boolean placed = false;
		for (Holder<PlacedFeature> feature : context.config().features) {
			placed |= feature.value().place(context.level(), context.chunkGenerator(), context.random(), context.origin());
		}
		return placed;
	}
}
