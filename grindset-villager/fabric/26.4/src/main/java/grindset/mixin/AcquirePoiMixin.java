package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import grindset.village.FastVillager;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.AcquirePoi;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 침대, 작업대, 종이 없는 주민이 1~2초마다 되풀이하는 검색을 빠르게 한다. */
@Mixin(AcquirePoi.class)
abstract class AcquirePoiMixin {
	@WrapOperation(
		method = "lambda$create$3",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/village/poi/PoiManager;findAllClosestFirstWithType(Ljava/util/function/Predicate;Ljava/util/function/Predicate;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/entity/ai/village/poi/PoiManager$Occupancy;)Ljava/util/stream/Stream;")
	)
	private static Stream<Pair<Holder<PoiType>, BlockPos>> grindset$searchNearSections(
		final PoiManager manager, final Predicate<Holder<PoiType>> type, final Predicate<BlockPos> filter, final BlockPos center, final int radius,
		final PoiManager.Occupancy occupancy, final Operation<Stream<Pair<Holder<PoiType>, BlockPos>>> original, @Local(argsOnly = true) final ServerLevel level
	) {
		return FastVillager.enabled
			? FastVillager.findClosestFirst(manager, level, type, filter, center, radius, occupancy)
			: original.call(manager, type, filter, center, radius, occupancy);
	}
}
