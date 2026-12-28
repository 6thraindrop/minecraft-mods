package beaconteleport.mixin;

import beaconteleport.BeaconRegistry;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
	/** Runs however the block was removed (mined, exploded, commands), but not when the chunk merely unloads. */
	@Inject(method = "removeBlockEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;setRemoved()V"))
	private void beaconteleport$forgetBeacon(final BlockPos pos, final CallbackInfo ci, @Local final BlockEntity removed) {
		if (removed instanceof BeaconBlockEntity && removed.getLevel() instanceof ServerLevel level) {
			BeaconRegistry.get(level.getServer()).remove(GlobalPos.of(level.dimension(), pos.immutable()));
		}
	}
}
