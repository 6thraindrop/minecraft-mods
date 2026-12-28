package beaconteleport.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BeaconBlockEntity.class)
public interface BeaconBlockEntityAccessor {
	/** Counts the complete pyramid layers under a beacon. */
	@Invoker("updateBase")
	static int beaconteleport$updateBase(final Level level, final int x, final int y, final int z) {
		throw new AssertionError();
	}
}
