package statusbars;

import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

/**
 * The game tells the client about saturation only when health or food changes too, so the client's value is often too high.
 * This sends the game's own packet whenever saturation changes. Without the mod on the server the bars still work.
 */
public class SaturationSync implements ModInitializer {
	private final Map<ServerPlayer, Float> lastSent = new WeakHashMap<>();

	@Override
	public void onInitialize() {
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
	}

	private void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			FoodData food = player.getFoodData();
			Float last = this.lastSent.put(player, food.getSaturationLevel());
			// Not !=, which would send a packet every tick if another mod makes it NaN.
			if (last == null || Float.compare(last, food.getSaturationLevel()) != 0) {
				player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), food.getFoodLevel(), food.getSaturationLevel()));
			}
		}
	}
}
