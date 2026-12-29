package bountifulcrops.irrigation.mixin;

import bountifulcrops.irrigation.Sprinklers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 스프링클러의 물이 닿는 밭은 물가의 밭처럼 마르지 않는다. */
@Mixin(FarmBlock.class)
abstract class FarmBlockMixin {
	@Inject(method = "isNearWater", at = @At("RETURN"), cancellable = true)
	private static void aquaworks$sprinklers(final LevelReader level, final BlockPos pos, final CallbackInfoReturnable<Boolean> info) {
		if (!info.getReturnValue() && level instanceof ServerLevel serverLevel && Sprinklers.isWatered(serverLevel, pos)) {
			info.setReturnValue(true);
		}
	}
}
