package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.WinterCover;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 겨울에 생긴 눈과 얼음을 누가 없애거나 바꾸면 그 자리를 잊는다. */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void bountiful$forgetCover(final CallbackInfoReturnable<BlockState> info, @Local(argsOnly = true) final BlockPos pos) {
		BlockState before = info.getReturnValue();
		if (before != null && (before.is(Blocks.SNOW) || before.is(Blocks.ICE))) {
			WinterCover.forget((LevelChunk)(Object)this, pos);
		}
	}
}
