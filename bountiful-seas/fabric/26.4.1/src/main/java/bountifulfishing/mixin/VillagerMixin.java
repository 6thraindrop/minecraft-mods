package bountifulfishing.mixin;

import bountifulfishing.BountifulFishing;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 어부가 레벨이 오를 때마다 바닐라 거래에 더해 새 물고기를 사는 거래를 얻는다. */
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
	private void bountifulFishing$addFishTrades(final ServerLevel level, final CallbackInfo info) {
		VillagerData data = this.getVillagerData();
		if (data.profession().is(VillagerProfession.FISHERMAN)) {
			this.addOffersFromTradeSet(level, this.getOffers(), ResourceKey.create(Registries.TRADE_SET, BountifulFishing.id("fisherman/" + data.level())));
		}
	}
}
