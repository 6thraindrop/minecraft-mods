package bountifulcrops.core.mixin;

import bountifulcrops.core.CropTrades;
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

/** 농부가 레벨이 오를 때마다 바닐라 거래에 더해 작물 거래를 얻는다. */
@Mixin(Villager.class)
abstract class VillagerMixin extends AbstractVillager {
	private VillagerMixin(final EntityType<? extends AbstractVillager> type, final Level level) {
		super(type, level);
	}

	@Shadow
	public abstract VillagerData getVillagerData();

	@Inject(method = "updateTrades", at = @At("RETURN"))
	private void bountiful$addCropTrades(final CallbackInfo info) {
		VillagerData data = this.getVillagerData();
		if (data.profession().is(VillagerProfession.FARMER)) {
			CropTrades.addOffers(this.getOffers(), CropTrades.farmer(data.type().unwrapKey().orElseThrow().identifier(), data.level()), this.random);
		}
	}
}
