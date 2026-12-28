package statusbars.client.mixin;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface HudAccessor {
	/** Health before the latest hit, kept for about a second. */
	@Accessor
	int getDisplayHealth();

	@Accessor
	long getHealthBlinkTime();
}
