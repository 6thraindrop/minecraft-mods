package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import bountifulcrops.seasons.WinterCover;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 겨울에는 온대 바이옴에도 물이 얼고 눈이 쌓이게 한다. 새 땅을 만들 때는 Level이 아니므로 바뀌지 않는다. */
@Mixin(Biome.class)
abstract class BiomeMixin {
	/** 1.21.8까지는 눈이 쌓이는지도 이 함수로 본다. */
	@WrapOperation(
		method = {"shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", "shouldSnow"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;warmEnoughToRain(Lnet/minecraft/core/BlockPos;I)Z")
	)
	private boolean bountiful$freezeInWinter(
		final Biome biome, final BlockPos pos, final int seaLevel, final Operation<Boolean> original, final LevelReader level
	) {
		return original.call(biome, pos, seaLevel) && !(level instanceof Level realLevel && WinterCover.isSnowSeason(realLevel, pos));
	}

	@WrapOperation(
		method = "shouldSnow",
		require = 0,
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
		)
	)
	private Biome.Precipitation bountiful$seasonalWeather(
		final Biome biome, final BlockPos pos, final int seaLevel, final Operation<Biome.Precipitation> original, final LevelReader level
	) {
		Biome.Precipitation usual = original.call(biome, pos, seaLevel);
		return level instanceof Level realLevel ? SeasonWeather.precipitation(realLevel, pos, usual) : usual;
	}
}
