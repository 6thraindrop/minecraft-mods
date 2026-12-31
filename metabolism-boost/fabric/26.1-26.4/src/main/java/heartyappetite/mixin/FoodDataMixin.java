package heartyappetite.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import heartyappetite.Appetite;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
public class FoodDataMixin implements Appetite {
	@Shadow
	private int foodLevel;
	@Shadow
	private float saturationLevel;
	@Shadow
	private float exhaustionLevel;
	@Unique
	private int maxFood = VANILLA_MAX_FOOD;
	/** How much of the last healing the player had room for, from 0 to 1. */
	@Unique
	private float healedPart = 1;

	@Override
	public int heartyAppetite$getMaxFood() {
		return this.maxFood;
	}

	@Override
	public void heartyAppetite$setMaxFood(final int maxFood) {
		// Tiredness grows with the maximum, so what is left must shrink with it. Otherwise it empties the smaller food bar.
		// Up to 4 is not used yet and stays, or changing armor again and again would take hunger away.
		if (maxFood < this.maxFood) {
			this.exhaustionLevel = Math.max(this.exhaustionLevel * maxFood / this.maxFood, Math.min(this.exhaustionLevel, 4));
		}

		this.maxFood = maxFood;
	}

	@Unique
	private float scale() {
		return (float)this.maxFood / VANILLA_MAX_FOOD;
	}

	@ModifyConstant(method = "needsFood", constant = @Constant(intValue = 20))
	private int raiseMaxFood(final int vanilla) {
		return this.maxFood;
	}

	/** Right after joining the maximum is not known yet, so eating must not take away the food that is already there. */
	@ModifyConstant(method = "add", constant = @Constant(intValue = 20))
	private int raiseMaxFoodForEating(final int vanilla) {
		return Math.max(this.maxFood, this.foodLevel);
	}

	/** The game takes at most one food each tick, too slow for a lot of health. This does the rest the same way. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void drainMore(final ServerPlayer player, final CallbackInfo info) {
		boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
		for (float left = this.scale(); left > 1 && this.exhaustionLevel > 4; left--) {
			this.exhaustionLevel -= 4;
			if (this.saturationLevel > 0) {
				this.saturationLevel = Math.max(this.saturationLevel - 1, 0);
			} else if (!peaceful) {
				this.foodLevel = Math.max(this.foodLevel - 1, 0);
			}
		}
	}

	/** Everything that makes a player hungry goes through here, natural healing too. */
	@ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
	private float raiseExhaustion(final float amount) {
		return amount * this.scale();
	}

	@ModifyConstant(method = "addExhaustion", constant = @Constant(floatValue = 40.0F))
	private float raiseMaxExhaustion(final float vanilla) {
		return vanilla * this.scale();
	}

	/** Fast healing already needs 20 food. This makes slow healing need as much instead of 18. */
	@ModifyConstant(method = "tick", constant = @Constant(intValue = 18))
	private int raiseHealLevel(final int vanilla) {
		return VANILLA_MAX_FOOD;
	}

	/** Healing costs more food at once, so it also gives more health: the food for each point of health stays as in the game. */
	@Group(name = "healing", min = 1)
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;healNaturally(F)V"), require = 0)
	private void raiseHealing(final ServerPlayer player, final float amount, final Operation<Void> heal) {
		this.healMore(player, amount, heal);
	}

	/** Before 26.4 the game healed with this method. */
	@Group(name = "healing", min = 1)
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;heal(F)V"), require = 0)
	private void raiseOldHealing(final ServerPlayer player, final float amount, final Operation<Void> heal) {
		this.healMore(player, amount, heal);
	}

	@Unique
	private void healMore(final ServerPlayer player, final float amount, final Operation<Void> heal) {
		float before = player.getHealth();
		float most = amount * this.scale();
		heal.call(player, most);
		this.healedPart = most > 0 ? Math.min(Math.max((player.getHealth() - before) / most, 0), 1) : 1;
	}

	/** The game does this right after healing. A small wound uses only the food for the health that came back. */
	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
	private float payForHealed(final float amount) {
		return amount * this.healedPart;
	}
}
