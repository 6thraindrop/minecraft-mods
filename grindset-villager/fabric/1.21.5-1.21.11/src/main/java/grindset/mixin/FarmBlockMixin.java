package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import grindset.registry.SimpleLiving;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 등록한 주민은 퇴비통 옆 같은 곳에서 뛰어내려도 자기가 돌보는 밭을 망치지 않는다. */
@Mixin(FarmBlock.class)
abstract class FarmBlockMixin {
	@WrapOperation(
		method = "fallOn",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/FarmBlock;turnToDirt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"
		)
	)
	private void grindset$keepField(final Entity entity, final BlockState state, final Level level, final BlockPos pos, final Operation<Void> original) {
		if (!(entity instanceof SimpleLiving living) || !living.grindset$life().isResting()) {
			original.call(entity, state, level, pos);
		}
	}
}
