package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 눈이 오는 겨울과 열대의 건기에는 비를 맞지 않게 하고, 우기에는 사바나에서도 맞게 한다. */
@Mixin(Level.class)
abstract class LevelMixin {
	@WrapOperation(
		// 1.21.5에는 precipitationAt이 없고 isRainingAt이 바로 본다
		method = {"precipitationAt", "isRainingAt"},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
		)
	)
	private Biome.Precipitation bountiful$seasonalWeather(
		final Biome biome, final BlockPos pos, final int seaLevel, final Operation<Biome.Precipitation> original
	) {
		return SeasonWeather.precipitation((Level)(Object)this, pos, original.call(biome, pos, seaLevel));
	}
}
