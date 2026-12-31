package lightpath.mixin;

import lightpath.BeaconRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlock.class)
abstract class BlockMixin {
	/** At the end, because this is where the beacon gets the name of the item. */
	@Inject(method = "setPlacedBy", at = @At("TAIL"))
	private void lightpath$recordOwner(
		final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack itemStack, final CallbackInfo ci
	) {
		if (by instanceof ServerPlayer player && level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon) {
			BeaconRegistry.get(serverLevel.getServer())
				.onPlaced(GlobalPos.of(level.dimension(), pos.immutable()), Optional.ofNullable(beacon.getCustomName()), player.getUUID());
		}
	}
}
