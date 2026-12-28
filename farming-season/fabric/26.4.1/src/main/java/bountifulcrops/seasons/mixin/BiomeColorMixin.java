package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonColors;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 풀, 나뭇잎, 낙엽의 색을 계절에 맞춘다. */
@Mixin(Biome.class)
abstract class BiomeColorMixin {
	@ModifyReturnValue(method = "getGrassColor", at = @At("RETURN"))
	private int bountiful$seasonalGrass(final int color) {
		return SeasonColors.grass(color, (Biome)(Object)this);
	}

	@ModifyReturnValue(method = {"getFoliageColor", "getDryFoliageColor"}, at = @At("RETURN"))
	private int bountiful$seasonalFoliage(final int color) {
		return SeasonColors.foliage(color, (Biome)(Object)this);
	}
}
