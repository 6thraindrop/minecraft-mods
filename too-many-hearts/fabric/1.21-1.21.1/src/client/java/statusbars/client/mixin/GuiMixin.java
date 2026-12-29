package statusbars.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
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

	/** The game calls this only when the mount shows no hearts. */
	@Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
	private void drawFoodBar(final CallbackInfo info, @Local(argsOnly = true) final GuiGraphics graphics) {
		StatusBars.food(graphics);
		info.cancel();
	}

	@Inject(method = "renderVehicleHealth", at = @At("HEAD"), cancellable = true)
	private void drawMountBar(final CallbackInfo info, @Local(argsOnly = true) final GuiGraphics graphics) {
		StatusBars.mount(graphics);
		info.cancel();
	}

	/** Extra health makes more rows of hearts but not more bars, so armor stays right above the bar. */
	@ModifyArg(
		method = "renderPlayerHealth",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderArmor(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIII)V"),
		index = 3
	)
	private int keepArmorLow(final int heartRows) {
		return 1;
	}

	/** The same for air above the mount's bar. */
	@ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;getVisibleVehicleHeartRows(I)I"))
	private int keepAirLow(final int heartRows) {
		return Math.min(heartRows, 1);
	}
}
