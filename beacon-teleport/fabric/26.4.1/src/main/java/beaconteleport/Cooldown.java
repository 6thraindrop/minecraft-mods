package beaconteleport;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * The wait between two teleports. Taking damage starts it over, also when none was running, so that beacons are no way out of a fight.
 * Kept by player id, so logging out and in again does not shorten it.
 */
public final class Cooldown {
	public static final int TICKS = 10 * 20;
	private static final Map<UUID, Integer> ENDS = new HashMap<>();

	private Cooldown() {
	}

	public static void start(final ServerPlayer player) {
		ENDS.put(player.getUUID(), player.level().getServer().getTickCount() + TICKS);
	}

	/** @return the ticks left to wait; Creative players never have to */
	public static int remaining(final ServerPlayer player) {
		Integer end = ENDS.get(player.getUUID());
		if (end == null || player.hasInfiniteMaterials()) {
			return 0;
		}

		int remaining = end - player.level().getServer().getTickCount();
		if (remaining <= 0) {
			ENDS.remove(player.getUUID());
			return 0;
		}

		return remaining;
	}

	/** The end times count the ticks of one server run, so they mean nothing to the next one. */
	public static void clear() {
		ENDS.clear();
	}
}
