package grindset.client.mixin;

import grindset.client.GrindsetVillagerClient;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 등록소 화면에서만 듣는 키라서, 점프와 같은 Space여도 조작 설정에 겹친다고 표시하지 않는다. */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {
	@Inject(method = "same", at = @At("HEAD"), cancellable = true)
	private void grindset$onlyInRegistries(final KeyMapping other, final CallbackInfoReturnable<Boolean> info) {
		if (other == GrindsetVillagerClient.TRADE_ALL || (Object)this == GrindsetVillagerClient.TRADE_ALL) {
			info.setReturnValue(false);
		}
	}
}
