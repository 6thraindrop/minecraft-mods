package beaconteleport;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Collects the reasons to send somebody the list and sends it at the end of the tick, at most every {@link #INTERVAL} ticks. Going through all
 * beacons takes time, so a client that asks without end must not decide how often that happens. Nothing gets lost: the list is made when it is sent.
 */
final class ListUpdates {
	private static final int INTERVAL = 5;
	private static final Map<UUID, Request> WAITING = new HashMap<>();
	private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();

	private ListUpdates() {
	}

	/** @param notice why a teleport was refused; a later request without one does not take it away */
	static void request(final ServerPlayer player, final int containerId, final @Nullable Component notice) {
		WAITING.merge(player.getUUID(), new Request(player, containerId, notice), (old, latest) ->
			latest.notice == null && old.containerId == containerId ? new Request(player, containerId, old.notice) : latest);
	}

	static void tick(final MinecraftServer server) {
		int now = server.getTickCount();
		LAST_SENT.values().removeIf(sent -> now - sent >= INTERVAL);
		Iterator<Request> waiting = WAITING.values().iterator();
		while (waiting.hasNext()) {
			Request request = waiting.next();
			if (!LAST_SENT.containsKey(request.player.getUUID())) {
				waiting.remove();
				if (TeleportService.sendList(request.player, request.containerId, request.notice)) {
					LAST_SENT.put(request.player.getUUID(), now);
				}
			}
		}
	}

	static void clear() {
		WAITING.clear();
		LAST_SENT.clear();
	}

	private record Request(ServerPlayer player, int containerId, @Nullable Component notice) {
	}
}
