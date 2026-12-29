package statusbars.client.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Gui.class)
public interface GuiAccessor {
	/** Health before the latest hit, kept for about a second. */
	@Accessor
	int getDisplayHealth();

	@Accessor
	long getHealthBlinkTime();
}
