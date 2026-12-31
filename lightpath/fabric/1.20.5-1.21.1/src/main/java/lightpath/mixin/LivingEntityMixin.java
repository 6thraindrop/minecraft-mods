package lightpath.mixin;

import lightpath.TeleportService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	/** It returns true only when the damage was not blocked. */
	@Inject(method = "hurt", at = @At("RETURN"))
	private void lightpath$startCooldown(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && (Object)this instanceof ServerPlayer player) {
			TeleportService.onDamaged(player);
		}
	}
}
