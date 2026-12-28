package coppercircuits.mixin;

import coppercircuits.wire.DustSwitch;
import coppercircuits.wire.CopperWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedstoneWireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 레드스톤 가루와 구리 전선은 단자를 거쳐야만 이어지므로, 서로의 신호를 읽지 못하게 한다. */
@Mixin(RedstoneWireBlock.class)
abstract class RedstoneWireBlockMixin implements DustSwitch {
	@Shadow
	private boolean shouldSignal;

	@Override
	public boolean coppercircuits$setSignalling(final boolean signalling) {
		boolean before = this.shouldSignal;
		this.shouldSignal = signalling;
		return before;
	}

	@Inject(method = "getBlockSignal", at = @At("HEAD"))
	private void coppercircuits$muteCopperWires(final Level level, final BlockPos pos, final CallbackInfoReturnable<Integer> callback) {
		CopperWireBlock.setMuted(true);
	}

	@Inject(method = "getBlockSignal", at = @At("RETURN"))
	private void coppercircuits$unmuteCopperWires(final Level level, final BlockPos pos, final CallbackInfoReturnable<Integer> callback) {
		CopperWireBlock.setMuted(false);
	}
}
