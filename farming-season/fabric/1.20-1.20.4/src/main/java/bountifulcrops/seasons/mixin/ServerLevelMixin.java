package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.SeasonWeather;
import bountifulcrops.seasons.WinterCover;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 겨울에 생긴 눈과 얼음을 적어 두고, 겨울이 끝나면 녹인다. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	/** 1.20.2부터 눈과 비를 따로 다루는 함수. 1.20.1에는 없어서 게임 안의 이름으로 적는다. */
	private static final String LATER = "method_52370";

	@WrapOperation(
		method = {"tickChunk", LATER},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
		)
	)
	private Biome.Precipitation bountiful$seasonalWeather(
		final Biome biome, final BlockPos pos, final Operation<Biome.Precipitation> original
	) {
		return SeasonWeather.precipitation((Level)(Object)this, pos, original.call(biome, pos));
	}

	@WrapOperation(
		method = {"tickChunk", LATER},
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

	@WrapOperation(
		method = {"tickChunk", LATER},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z")
	)
	private boolean bountiful$melt(final Biome biome, final LevelReader level, final BlockPos pos, final Operation<Boolean> original) {
		WinterCover.meltOne((ServerLevel)(Object)this, pos);
		return original.call(biome, level, pos);
	}
}
