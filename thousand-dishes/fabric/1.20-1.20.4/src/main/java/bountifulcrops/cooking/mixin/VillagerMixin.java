package bountifulcrops.cooking.mixin;

import bountifulcrops.cooking.Cook;
import java.lang.reflect.RecordComponent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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

	@Inject(method = "updateTrades", at = @At("RETURN"))
	private void bountiful$addCookTrades(final CallbackInfo info) {
		VillagerData data = this.getVillagerData();
		int level = bountiful$cook(data);
		if (level > 0) {
			Cook.addOffers(this.getOffers(), level, this.random);
		}
	}

	/** 요리사의 레벨. 요리사가 아니면 0이다. 1.21.5에서 읽는 함수의 이름이 바뀌어서 형식을 보고 부른다. */
	@Unique
	private static int bountiful$cook(final VillagerData data) {
		if (!VillagerData.class.isRecord()) {
			return Cook.PROFESSION.equals(BuiltInRegistries.VILLAGER_PROFESSION.getResourceKey(data.getProfession()).orElse(null)) ? data.getLevel() : 0;
		}
		try {
			// 고향, 직업, 레벨 순서다
			RecordComponent[] parts = VillagerData.class.getRecordComponents();
			Holder<?> job = (Holder<?>)parts[1].getAccessor().invoke(data);
			return job.is(Cook.PROFESSION.location()) ? (int)parts[2].getAccessor().invoke(data) : 0;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
