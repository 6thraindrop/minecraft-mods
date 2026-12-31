package lightpath;

import lightpath.network.Network;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BeaconTeleport implements ModInitializer {
	public static final String MOD_ID = "lightpath";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			TeleportSettings.load(server);
			Cooldown.clear();
			TeleportService.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			TeleportService.tick(server);
			ListUpdates.tick(server);
		});
		Game.listenForDamage();
		Network.register();
	}
}
