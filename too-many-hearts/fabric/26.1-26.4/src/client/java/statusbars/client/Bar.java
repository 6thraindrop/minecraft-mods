package statusbars.client;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

record Bar(Consumer<GuiGraphicsExtractor> drawing) implements HudElement {
	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		this.drawing.accept(graphics);
	}

	/** Fabric calls this one before 26.4. */
	public void extractRenderState(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
		this.drawing.accept(graphics);
	}
}
