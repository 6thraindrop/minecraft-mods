package bountifulcrops.cooking.mixin;

import bountifulcrops.cooking.BambooShootBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 다 자란 대나무 둘레에 죽순이 나게 한다. */
@Mixin(BambooStalkBlock.class)
abstract class BambooStalkBlockMixin {
	@Inject(method = "randomTick", at = @At("HEAD"))
	private void bountiful_cooking$sprout(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random, final CallbackInfo info) {
		BambooShootBlock.sproutBeside(level, pos, random);
	}
}
