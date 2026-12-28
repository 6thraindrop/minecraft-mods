package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import grindset.village.FastVillager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SecondaryPoiSensor;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;

/** 보조 작업 블록이 없는 직업은 주변 405칸을 뒤지지 않는다. 바닐라에서는 농부만 경작지를 쓴다. */
@Mixin(SecondaryPoiSensor.class)
abstract class SecondaryPoiSensorMixin {
	@WrapMethod(method = "doTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;)V")
	private void grindset$skipWithoutBlocks(final ServerLevel level, final Villager body, final Operation<Void> original) {
		if (FastVillager.enabled && body.getVillagerData().profession().value().secondaryPoi().isEmpty()) {
			body.getBrain().eraseMemory(MemoryModuleType.SECONDARY_JOB_SITE);
		} else {
			original.call(level, body);
		}
	}
}
