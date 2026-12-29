package statusbars.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import statusbars.client.StatusBars;

/** Draws the bars in place of the icons. Armor and air stay the game's own. */
@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
	private void drawHealthBar(final CallbackInfo info, @Local(argsOnly = true) final GuiGraphics graphics) {
		StatusBars.health(graphics);
		info.cancel();
	}

	/**
	 * The game draws the food right here, in the same method, when the mount shows no hearts. Any hearts make it skip that,
	 * and ten or fewer leave air right above the bar, whichever of the two bars it is.
	 */
	@ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;getVehicleMaxHearts(Lnet/minecraft/world/entity/LivingEntity;)I"))
	private int drawFoodBar(final int mountHearts, @Local(argsOnly = true) final GuiGraphics graphics) {
		if (mountHearts == 0) {
			StatusBars.food(graphics);
		}
		return 1;
	}

	@Inject(method = "renderVehicleHealth", at = @At("HEAD"), cancellable = true)
	private void drawMountBar(final CallbackInfo info, @Local(argsOnly = true) final GuiGraphics graphics) {
		StatusBars.mount(graphics);
		info.cancel();
	}

	/** Extra health makes more rows of hearts but not more bars, so armor stays right above the bar. The first two are health and absorption. */
	@ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I", ordinal = 2))
	private int keepArmorLow(final int heartRows) {
		return 1;
	}
}
