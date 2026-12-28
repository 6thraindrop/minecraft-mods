package coppercircuits.client.mixin;

import coppercircuits.wire.CopperWireBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 여러 면 중 하나만 부술 때, 서버의 답을 기다리는 동안 나머지 전선까지 사라져 보이지 않게 한다. */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(
		method = "destroyBlock",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"
		),
		cancellable = true
	)
	private void coppercircuits$breakOneFace(final BlockPos pos, final CallbackInfoReturnable<Boolean> callback) {
		var level = this.minecraft.level;
		if (CopperWireBlock.breakOneFace(level, this.minecraft.player, pos, level.getBlockState(pos))) {
			callback.setReturnValue(true);
		}
	}
}
