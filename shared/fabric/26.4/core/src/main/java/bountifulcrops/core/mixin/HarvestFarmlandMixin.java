package bountifulcrops.core.mixin;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.FieldCropBlock;
import bountifulcrops.core.Growing;
import bountifulcrops.core.TrellisCropBlock;
import bountifulcrops.core.WaterCropBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** 바닐라 농부가 이 모드의 밭작물도 거두고 다시 심게 한다. */
@Mixin(HarvestFarmland.class)
abstract class HarvestFarmlandMixin {
	private static final String TICK = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;J)V";

	@Shadow
	private @Nullable BlockPos aboveFarmlandPos;

	/** 뽑지 않고 우클릭한 것처럼 거둔다. */
	@WrapOperation(method = TICK, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
	private boolean bountiful$harvest(final ServerLevel level, final BlockPos pos, final boolean drop, final Entity farmer, final Operation<Boolean> destroy) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof FieldCropBlock crop) {
			crop.harvestByFarmer(level, pos, state, farmer);
			return true;
		}
		return destroy.call(level, pos, drop, farmer);
	}

	/** 덩굴의 위 칸은 농부의 손이 닿지 않으므로 아래 칸만 거둘 자리로 본다. 물 작물은 물속에 다시 심지 못하므로 맡기지 않는다. */
	@WrapOperation(method = "validPos", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;isMaxAge(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean bountiful$skipOutOfReach(final CropBlock crop, final BlockState state, final Operation<Boolean> isMaxAge) {
		boolean upper = crop instanceof TrellisCropBlock && state.getValue(TrellisCropBlock.HALF) == DoubleBlockHalf.UPPER;
		return !upper && !(crop instanceof WaterCropBlock) && isMaxAge.call(crop, state);
	}

	/** 시든 작물이 있는 밭도 빈 밭으로 본다. */
	@WrapOperation(method = {"validPos", TICK}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
	private boolean bountiful$plantOverWithered(final BlockState state, final Operation<Boolean> isAir) {
		return isAir.call(state) || state.is(BountifulCore.WITHERED_CROP);
	}

	/** 심어도 곧 시들 씨앗은 쓰지 않는다. */
	@WrapOperation(method = TICK, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean bountiful$keepUnsuitedSeeds(
		final ItemStack stack, final TagKey<Item> plantable, final Operation<Boolean> is, @Local(argsOnly = true) final ServerLevel level
	) {
		return is.call(stack, plantable)
			&& (!(stack.getItem() instanceof BlockItem seed) || !Growing.wouldWither(level, this.aboveFarmlandPos, seed.getBlock().defaultBlockState()));
	}
}
