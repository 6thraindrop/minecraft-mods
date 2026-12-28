package beaconteleport.mixin;

import beaconteleport.BeaconRegistry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BeaconBlockEntity.class)
abstract class BeaconBlockEntityMixin {
	/** A beacon in a freshly loaded chunk looks inactive until its beam was scanned, so one inactive check proves nothing. */
	@Unique
	private static final int INACTIVE_CHECKS_NEEDED = 2;
	@Unique
	private int beaconteleport$inactiveChecks;

	@Inject(method = "tick", at = @At("TAIL"))
	private static void beaconteleport$recordState(
		final Level level, final BlockPos pos, final BlockState state, final BeaconBlockEntity beacon, final CallbackInfo ci
	) {
		// Same rhythm as the vanilla pyramid check.
		if (level instanceof ServerLevel serverLevel && level.getGameTime() % 80L == 0L) {
			BeaconBlockEntityMixin self = (BeaconBlockEntityMixin)(Object)beacon;
			boolean active = !beacon.getBeamSections().isEmpty();
			self.beaconteleport$inactiveChecks = active ? 0 : self.beaconteleport$inactiveChecks + 1;
			if (active || self.beaconteleport$inactiveChecks >= INACTIVE_CHECKS_NEEDED) {
				BeaconRegistry.get(serverLevel.getServer())
					.setActive(GlobalPos.of(level.dimension(), pos.immutable()), Optional.ofNullable(beacon.getCustomName()), active);
			}
		}
	}

	@Inject(method = "createMenu", at = @At("RETURN"))
	private void beaconteleport$recordVisit(
		final int containerId, final Inventory inventory, final Player player, final CallbackInfoReturnable<AbstractContainerMenu> cir
	) {
		// The return value is null when the beacon is locked for this player.
		if (cir.getReturnValue() != null && player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
			BeaconBlockEntity beacon = (BeaconBlockEntity)(Object)this;
			BeaconRegistry.get(serverPlayer.level().getServer())
				.onOpened(
					GlobalPos.of(beacon.getLevel().dimension(), beacon.getBlockPos().immutable()),
					Optional.ofNullable(beacon.getCustomName()),
					player.getUUID()
				);
		}
	}
}
