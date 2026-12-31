package lightpath;

import java.util.Comparator;
import net.minecraft.SharedConstants;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** What has to be called differently from version to version. */
public final class Game {
	public static final TicketType<ChunkPos> TICKET = TicketType.create(BeaconTeleport.MOD_ID, Comparator.comparingLong(ChunkPos::toLong), 40);

	private Game() {
	}

	public static ServerLevel level(final ServerPlayer player) {
		return player.serverLevel();
	}

	public static MinecraftServer server(final ServerPlayer player) {
		return player.server;
	}

	static boolean isOwnerOrOperator(final ServerPlayer player) {
		return player.server.isSingleplayerOwner(player.getGameProfile()) || player.hasPermissions(2);
	}

	/** Fabric API has an event for this only since 1.21.1; see LivingEntityMixin. */
	static void listenForDamage() {
	}

	static String filterText(final String text) {
		return SharedConstants.filterText(text);
	}

	/**
	 * Loads the chunk and those around it in the background and keeps them for two seconds, long enough to arrive before they unload again.
	 * Asking again starts the two seconds over.
	 */
	static void keepLoaded(final ServerLevel level, final ChunkPos chunk) {
		level.getChunkSource().addRegionTicket(TICKET, chunk, 1, chunk);
	}

	static void teleport(final ServerPlayer player, final ServerLevel level, final Vec3 arrival) {
		player.teleportTo(level, arrival.x, arrival.y, arrival.z, player.getYRot(), player.getXRot());
	}

	static void playSound(final ServerLevel level, final double x, final double y, final double z) {
		level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	static void sendParticles(final ServerLevel level, final double x, final double y, final double z) {
		level.sendParticles(ParticleTypes.PORTAL, x, y, z, 40, 0.3, 0.6, 0.3, 0.2);
	}
}
