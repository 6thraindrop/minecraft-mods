package heartyappetite.mixin;

import heartyappetite.Appetite;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
	/** In peaceful the game fills saturation by itself, up to 20. */
	@ModifyConstant(method = "tickRegeneration", constant = @Constant(floatValue = 20.0F))
	private float raisePeacefulSaturation(final float vanilla) {
		return ((Appetite)((ServerPlayer)(Object)this).getFoodData()).heartyAppetite$getMaxFood();
	}
}
