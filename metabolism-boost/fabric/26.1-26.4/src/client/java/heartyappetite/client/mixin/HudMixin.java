package heartyappetite.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import heartyappetite.Appetite;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Before 26.2 the food was drawn by Gui, and now that class has nothing to change, so each game version uses one of the two. */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Hud", "net.minecraft.client.gui.Gui"})
public class HudMixin {
	/** The ten icons show how full the player is, whatever the maximum is. */
	@ModifyExpressionValue(method = "extractFood", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;getFoodLevel()I"), require = 0)
	private int showPartOfMaxFood(final int food, @Local(argsOnly = true) final Player player) {
		int maxFood = ((Appetite)player.getFoodData()).heartyAppetite$getMaxFood();
		return Mth.ceil((float)food * Appetite.VANILLA_MAX_FOOD / maxFood);
	}
}
