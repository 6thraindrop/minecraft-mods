package bountifulcrops.core.mixin;

import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.CarrotBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PotatoBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 다 자란 바닐라 작물도 겨울에 시들 수 있게 틱을 받게 한다. 다른 모드의 작물은 건드리지 않는다. */
@Mixin(CropBlock.class)
abstract class MatureCropMixin {
	@Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
	private void bountiful$keepTicking(final BlockState state, final CallbackInfoReturnable<Boolean> info) {
		Class<?> type = this.getClass();
		if (type == CropBlock.class || type == CarrotBlock.class || type == PotatoBlock.class || type == BeetrootBlock.class) {
			info.setReturnValue(true);
		}
	}
}
