package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import grindset.village.FastVillager;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.PoiCompetitorScan;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;

/** 작업대가 있는 주민이 매 틱 하는 경쟁자 확인을 빠르게 한다. */
@Mixin(PoiCompetitorScan.class)
abstract class PoiCompetitorScanMixin {
	@WrapMethod(method = "create")
	private static BehaviorControl<Villager> grindset$compareSitesFirst(final Operation<BehaviorControl<Villager>> original) {
		if (!FastVillager.enabled) {
			return original.call();
		}

		return BehaviorBuilder.create(
			i -> i.group(i.present(MemoryModuleType.JOB_SITE), i.present(MemoryModuleType.NEAREST_LIVING_ENTITIES))
				.apply(i, (site, nearby) -> (level, body, timestamp) -> {
					FastVillager.settleJobSite(level, body, i.get(site), i.get(nearby));
					return true;
				})
		);
	}
}
