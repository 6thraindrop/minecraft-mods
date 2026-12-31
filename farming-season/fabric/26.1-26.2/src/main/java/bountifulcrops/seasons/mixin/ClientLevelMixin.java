package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 비와 눈을 계절에 맞춰 그린다. 26.2의 것이고, 26.1에서는 {@link WeatherEffectRendererMixin}이 한다. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@WrapOperation(
		method = "getPrecipitationAt",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
		),
		require = 0
	)
	private Biome.Precipitation bountiful$seasonalWeather(
		final Biome biome, final BlockPos pos, final int seaLevel, final Operation<Biome.Precipitation> original
	) {
		return SeasonWeather.precipitation((Level)(Object)this, pos, original.call(biome, pos, seaLevel));
	}
}
