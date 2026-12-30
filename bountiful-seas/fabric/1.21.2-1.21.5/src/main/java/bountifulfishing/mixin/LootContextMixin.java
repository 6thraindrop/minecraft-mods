package bountifulfishing.mixin;

import bountifulfishing.LocalCatch;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootContext.class)
abstract class LootContextMixin {
	/** 전리품 표의 우리 항목에서 그 지형에 사는 것이 나오게 한다. */
	@Inject(method = "addDynamicDrops", at = @At("HEAD"))
	private void bountifulFishing$giveLocals(final ResourceLocation entry, final Consumer<ItemStack> output, final CallbackInfo info) {
		LocalCatch.give(entry, (LootContext)(Object)this, output);
	}
}
