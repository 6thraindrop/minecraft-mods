package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import bountifulcrops.seasons.WinterCover;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 겨울에 생긴 눈과 얼음을 적어 두고, 겨울이 끝나면 녹인다. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@WrapOperation(
		method = "tickPrecipitation",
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

	@WrapOperation(
		method = "tickPrecipitation",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"
		)
	)
	private boolean bountiful$rememberCover(final ServerLevel level, final BlockPos pos, final BlockState state, final Operation<Boolean> original) {
		BlockState before = level.getBlockState(pos);
		boolean wasCovered = WinterCover.isCovered(level, pos);
		boolean changed = original.call(level, pos, state);
		if (changed) {
			WinterCover.placed(level, pos, before, wasCovered);
		}
		return changed;
	}

	@Inject(method = "tickPrecipitation", at = @At("HEAD"))
	private void bountiful$melt(final BlockPos pos, final CallbackInfo info) {
		WinterCover.meltOne((ServerLevel)(Object)this, pos);
	}
}
