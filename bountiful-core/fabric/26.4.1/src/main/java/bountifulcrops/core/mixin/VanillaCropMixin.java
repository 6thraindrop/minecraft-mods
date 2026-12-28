package bountifulcrops.core.mixin;

import bountifulcrops.core.VanillaCrops;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 기후나 제철이 맞지 않는 바닐라 작물의 성장과 뼛가루를 막고, 살 수 없는 곳에서는 시들게 한다. */
@Mixin({CropBlock.class, StemBlock.class, SweetBerryBushBlock.class, CocoaBlock.class})
abstract class VanillaCropMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void bountiful$stopWhenUnsuited(
		final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random, final CallbackInfo info
	) {
		if (VanillaCrops.isBlocked(level, pos, state)) {
			VanillaCrops.witherIfUnsuited(level, pos, state, random);
			info.cancel();
		}
	}

	@Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
	private void bountiful$refuseBoneMeal(
		final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source, final CallbackInfoReturnable<Boolean> info
	) {
		if (VanillaCrops.isBlocked(level, pos, state)) {
			info.setReturnValue(false);
		}
	}
}
