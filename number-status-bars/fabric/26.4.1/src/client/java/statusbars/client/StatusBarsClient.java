package statusbars.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public class StatusBarsClient implements ClientModInitializer {
	private static final Identifier EMPTY_ROW = Identifier.fromNamespaceAndPath("number_status_bars", "empty_row");

	@Override
	public void onInitializeClient() {
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, hearts -> StatusBars::health);
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, food -> StatusBars::food);
		HudElementRegistry.replaceElement(VanillaHudElements.MOUNT_HEALTH, hearts -> StatusBars::mount);

		// Extra health makes more rows of hearts but not more bars, so armor stays right above the bar.
		HudStatusBarHeightRegistry.replaceLeft(VanillaHudElements.HEALTH_BAR, hearts -> player -> StatusBars.ROW_HEIGHT);
		HudStatusBarHeightRegistry.replaceRight(VanillaHudElements.MOUNT_HEALTH, hearts -> player -> Math.min(hearts.getStatusBarHeight(player), StatusBars.ROW_HEIGHT));
		// The same height, but Fabric moves elements with their original height by itself, on top of the height the bar asks for.
		HudStatusBarHeightRegistry.replaceRight(VanillaHudElements.FOOD_BAR, food -> food::getStatusBarHeight);
		// Fabric ignores replaced heights unless some mod also adds a row, so add one that takes no space.
		HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, EMPTY_ROW, graphics -> { });
		HudStatusBarHeightRegistry.addLeft(EMPTY_ROW, player -> 0);
	}
}
