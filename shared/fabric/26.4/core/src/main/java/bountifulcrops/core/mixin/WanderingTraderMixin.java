package bountifulcrops.core.mixin;

import bountifulcrops.core.CropTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 떠돌이 상인이 바닐라 거래에 더해 씨앗과 묘목도 판다. */
@Mixin(WanderingTrader.class)
abstract class WanderingTraderMixin extends AbstractVillager {
	private WanderingTraderMixin(final EntityType<? extends AbstractVillager> type, final Level level) {
		super(type, level);
	}

	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void bountiful$addCropTrades(final ServerLevel level, final CallbackInfo info) {
		this.addOffersFromTradeSet(level, this.getOffers(), CropTrades.WANDERING_TRADER);
	}
}
