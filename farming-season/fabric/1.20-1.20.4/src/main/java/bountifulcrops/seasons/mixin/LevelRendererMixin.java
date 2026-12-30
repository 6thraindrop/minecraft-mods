package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 비와 눈을 계절에 맞춰 그린다. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@WrapOperation(
		method = {"renderSnowAndRain", "tickRain"},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
		)
	)
	private Biome.Precipitation bountiful$seasonalWeather(final Biome biome, final BlockPos pos, final Operation<Biome.Precipitation> original) {
		return SeasonWeather.precipitation(Minecraft.getInstance().level, pos, original.call(biome, pos));
	}
}
