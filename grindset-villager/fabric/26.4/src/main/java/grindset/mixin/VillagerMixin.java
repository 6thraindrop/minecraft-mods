package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import grindset.registry.SimpleLife;
import grindset.registry.SimpleLiving;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** 등록한 주민은 바닐라 두뇌 대신 간소화된 하루를 보낸다. */
@Mixin(Villager.class)
abstract class VillagerMixin implements SimpleLiving {
	@Unique
	private final SimpleLife grindset$life = new SimpleLife((Villager)(Object)this);
	@Unique
	private boolean grindset$collecting;
	@Unique
	private int grindset$collectedXp;

	@Override
	public SimpleLife grindset$life() {
		return this.grindset$life;
	}

	@Override
	public int grindset$tradeWithMachine(final MerchantOffer offer) {
		this.grindset$collecting = true;
		this.grindset$collectedXp = 0;
		try {
			((Villager)(Object)this).notifyTrade(offer);
		} finally {
			this.grindset$collecting = false;
		}

		return this.grindset$collectedXp;
	}

	@WrapOperation(
		method = "rewardTradeXp",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")
	)
	private boolean grindset$collectXp(final Level level, final Entity entity, final Operation<Boolean> original) {
		if (this.grindset$collecting && entity instanceof ExperienceOrb orb) {
			this.grindset$collectedXp += orb.getValue();
			return true;
		}

		return original.call(level, entity);
	}

	@WrapOperation(
		method = "customServerAiStep",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ai/Brain;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"
		)
	)
	private void grindset$simplify(final Brain<?> brain, final ServerLevel level, final LivingEntity body, final Operation<Void> original) {
		if (!this.grindset$life.tick(level)) {
			original.call(brain, level, body);
		}
	}
}
