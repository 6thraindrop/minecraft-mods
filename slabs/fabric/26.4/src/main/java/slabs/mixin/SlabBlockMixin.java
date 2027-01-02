package slabs.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slabs.Aim;
import slabs.MiddleSlabBlock;
import slabs.Slabs;

@Mixin(SlabBlock.class)
abstract class SlabBlockMixin {
	/** 옆면의 가운데 1/3이나 중앙 반블록의 옆면을 누르면 중앙에 놓는다. */
	@ModifyReturnValue(method = "getStateForPlacement", at = @At("RETURN"))
	private @Nullable BlockState slabs$placeInMiddle(final @Nullable BlockState original, final BlockPlaceContext context) {
		if (original == null || original.getValue(SlabBlock.TYPE) == SlabType.DOUBLE || context.getClickedFace().getAxis() == Axis.Y) {
			return original;
		}

		MiddleSlabBlock middle = Slabs.middle((Block) (Object) this);
		if (middle == null || Aim.third(context, Axis.Y) != Aim.MIDDLE && !(Aim.clicked(context).getBlock() instanceof MiddleSlabBlock)) {
			return original;
		}

		return middle.defaultBlockState().setValue(MiddleSlabBlock.WATERLOGGED, original.getValue(SlabBlock.WATERLOGGED));
	}
}
