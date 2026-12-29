package heartyappetite.mixin;

import heartyappetite.Appetite;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerMixin {
	/** At the end of the tick, because armor that adds health is counted only during the first tick after joining. */
	@Inject(method = "tick", at = @At("RETURN"))
	private void updateMaxFood(final CallbackInfo info) {
		Player player = (Player)(Object)this;
		FoodData food = player.getFoodData();
		int maxFood = Appetite.maxFood(player.getMaxHealth());
		((Appetite)food).heartyAppetite$setMaxFood(maxFood);
		// The client may hear about food before health, so only the server takes away what no longer fits.
		if (player instanceof ServerPlayer && food.getFoodLevel() > maxFood) {
			food.setFoodLevel(maxFood);
			food.setSaturation(Math.min(food.getSaturationLevel(), maxFood));
		}
	}
}
