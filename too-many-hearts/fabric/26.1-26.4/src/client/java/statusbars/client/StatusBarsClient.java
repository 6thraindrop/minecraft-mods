package statusbars.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public class StatusBarsClient implements ClientModInitializer {
	private static final Identifier EMPTY_ROW = Identifier.fromNamespaceAndPath("too_many_hearts", "empty_row");

	@Override
	public void onInitializeClient() {
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, hearts -> new Bar(StatusBars::health));
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, food -> new Bar(StatusBars::food));
		HudElementRegistry.replaceElement(VanillaHudElements.MOUNT_HEALTH, hearts -> new Bar(StatusBars::mount));

		// Extra health makes more rows of hearts but not more bars, so armor stays right above the bar.
		// Adding a height for one of the game's own bars replaces it.
		HudStatusBarHeightRegistry.addLeft(VanillaHudElements.HEALTH_BAR, player -> StatusBars.ROW_HEIGHT);
		HudStatusBarHeightRegistry.addRight(VanillaHudElements.MOUNT_HEALTH, StatusBars::mountHeight);
		// The same height, but Fabric moves elements with their original height by itself, on top of the height the bar asks for.
		HudStatusBarHeightRegistry.addRight(VanillaHudElements.FOOD_BAR, player -> StatusBars.ROW_HEIGHT - StatusBars.mountHeight(player));
		// Fabric ignores replaced heights unless some mod also adds a row, so add one that takes no space.
		HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, EMPTY_ROW, new Bar(graphics -> { }));
		HudStatusBarHeightRegistry.addLeft(EMPTY_ROW, player -> 0);
	}
}
