package bountifulcrops.farmland.mixin;

import bountifulcrops.farmland.TreadLightly;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FarmlandBlock.class)
abstract class FarmlandBlockMixin {
	/** 떨어진 높이가 이 무작위 값보다 커야 경작지가 망가진다. 떨어진 피해는 그대로 받는다. */
	@WrapOperation(method = "fallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"))
	private float treadLightly$protect(final RandomSource random, final Operation<Float> nextFloat, @Local(argsOnly = true) final Level level) {
		boolean isProtected = level instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(TreadLightly.PROTECT_FARMLAND);
		return isProtected ? Float.MAX_VALUE : nextFloat.call(random);
	}
}
