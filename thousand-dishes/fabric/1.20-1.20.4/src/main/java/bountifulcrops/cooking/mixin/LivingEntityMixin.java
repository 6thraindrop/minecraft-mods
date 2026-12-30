package bountifulcrops.cooking.mixin;

import bountifulcrops.cooking.Alcohol;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 술을 마시고 탈이 날 확률을 저장한다. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin implements Alcohol.Drinker {
	@Unique
	private static final String BOUNTIFUL$KEY = "thousand_dishes:sickness_chance";
	@Unique
	private int bountiful$chance = -1;

	@Override
	public int bountiful$chance() {
		return this.bountiful$chance;
	}

	@Override
	public void bountiful$setChance(final int chance) {
		this.bountiful$chance = chance;
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void bountiful$save(final CompoundTag tag, final CallbackInfo info) {
		if (this.bountiful$chance >= 0) {
			tag.putInt(BOUNTIFUL$KEY, this.bountiful$chance);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void bountiful$load(final CompoundTag tag, final CallbackInfo info) {
		this.bountiful$chance = tag.contains(BOUNTIFUL$KEY) ? tag.getInt(BOUNTIFUL$KEY) : -1;
	}
}
