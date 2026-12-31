package bountifulcrops.cooking.mixin;

import bountifulcrops.cooking.Cook;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 요리사가 레벨이 오를 때마다 요리를 사고 재료를 파는 거래를 얻는다. */
@Mixin(Villager.class)
abstract class VillagerMixin extends AbstractVillager {
	private VillagerMixin(final EntityType<? extends AbstractVillager> type, final Level level) {
		super(type, level);
	}

	@Shadow
	public abstract VillagerData getVillagerData();

	@Inject(
		method = "updateTrades",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;addOffersFromTradeSet(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/trading/MerchantOffers;Lnet/minecraft/resources/ResourceKey;)V",
			shift = At.Shift.AFTER
		)
	)
	private void bountiful$addCookTrades(final ServerLevel level, final CallbackInfo info) {
		VillagerData data = this.getVillagerData();
		if (data.profession().is(Cook.PROFESSION)) {
			Cook.addOffers(this.getOffers(), data.level(), this.random);
		}
	}
}
