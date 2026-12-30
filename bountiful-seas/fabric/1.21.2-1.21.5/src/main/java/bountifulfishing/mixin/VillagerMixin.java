package bountifulfishing.mixin;

import bountifulfishing.FishTrades;
import java.lang.reflect.RecordComponent;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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

	@Inject(method = "updateTrades", at = @At("RETURN"))
	private void bountifulFishing$addFishTrades(final CallbackInfo info) {
		VillagerData data = this.getVillagerData();
		int level = bountifulFishing$fisherman(data);
		if (level > 0) {
			FishTrades.addOffers(this.getOffers(), level, this.random);
		}
	}

	/** 어부의 레벨. 어부가 아니면 0이다. 1.21.5에서 읽는 함수의 이름이 바뀌어서 형식을 보고 부른다. */
	@Unique
	private static int bountifulFishing$fisherman(final VillagerData data) {
		if (!VillagerData.class.isRecord()) {
			return data.getProfession() == VillagerProfession.FISHERMAN ? data.getLevel() : 0;
		}
		try {
			// 고향, 직업, 레벨 순서다
			RecordComponent[] parts = VillagerData.class.getRecordComponents();
			Holder<?> job = (Holder<?>)parts[1].getAccessor().invoke(data);
			return job.is(ResourceLocation.withDefaultNamespace("fisherman")) ? (int)parts[2].getAccessor().invoke(data) : 0;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
