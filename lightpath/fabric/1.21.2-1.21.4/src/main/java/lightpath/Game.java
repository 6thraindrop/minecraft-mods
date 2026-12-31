package lightpath;

import java.util.Arrays;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** What has to be called differently from version to version. */
public final class Game {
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

	static void listenForDamage() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
			if (entity instanceof ServerPlayer player && damage > 0.0F) {
				TeleportService.onDamaged(player);
			}
		});
	}

	static String filterText(final String text) {
		return StringUtil.filterText(text);
	}

	/**
	 * Loads the chunk and those around it in the background and keeps them for two seconds, long enough to arrive before they unload again.
	 * Asking again starts the two seconds over.
	 */
	static void keepLoaded(final ServerLevel level, final ChunkPos chunk) {
		level.getChunkSource().addRegionTicket(TicketType.ENDER_PEARL, chunk, 1, chunk);
	}

	static void teleport(final ServerPlayer player, final ServerLevel level, final Vec3 arrival) {
		player.teleport(new TeleportTransition(level, arrival, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.PLACE_PORTAL_TICKET));
	}

	static void playSound(final ServerLevel level, final double x, final double y, final double z) {
		level.playSound(null, x, y, z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	/** Found by what it takes, because its name inside the game changed in 1.21.4. */
	static void sendParticles(final ServerLevel level, final double x, final double y, final double z) {
		try {
			Class<?>[] wanted = {ParticleOptions.class, double.class, double.class, double.class, int.class, double.class, double.class, double.class, double.class};
			Stream.of(ServerLevel.class.getMethods()).filter(method -> Arrays.equals(method.getParameterTypes(), wanted)).findFirst().orElseThrow()
				.invoke(level, ParticleTypes.PORTAL, x, y, z, 40, 0.3, 0.6, 0.3, 0.2);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
