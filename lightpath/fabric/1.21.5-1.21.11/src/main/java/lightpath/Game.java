package lightpath;

import java.lang.reflect.Method;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** What has to be called differently from version to version. The folders of older versions have their own copy. */
public final class Game {
	private static final Version VERSION = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion();
	private static final boolean HAS_NAME_AND_ID = since("1.21.9");
	private static final boolean HAS_PERMISSION_SETS = since("1.21.11");

	private Game() {
	}

	public static boolean since(final String version) {
		try {
			return VERSION.compareTo(SemanticVersion.parse(version)) >= 0;
		} catch (VersionParsingException e) {
			throw new IllegalArgumentException(e);
		}
	}

	/** Asked as a ServerPlayer: only that method kept its name inside the game, the one of all entities changed in 1.21.9. */
	public static ServerLevel level(final ServerPlayer player) {
		return player.level();
	}

	public static MinecraftServer server(final ServerPlayer player) {
		return level(player).getServer();
	}

	static boolean isOwnerOrOperator(final ServerPlayer player) {
		return isOwner(player) || (HAS_PERMISSION_SETS
			? player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
			: (boolean)call(Player.class, "method_64475", player, 2));
	}

	private static boolean isOwner(final ServerPlayer player) {
		return HAS_NAME_AND_ID
			? server(player).isSingleplayerOwner(player.nameAndId())
			: (boolean)call(MinecraftServer.class, "method_19466", server(player), player.getGameProfile());
	}

	/** Calls a method by its name inside the game, for those that are gone or take something else in the version this is compiled for. */
	public static Object call(final Class<?> owner, final String name, final Object self, final Object... values) {
		try {
			Method method = Stream.of(owner.getMethods()).filter(one -> one.getName().equals(name)).findFirst().orElseThrow();
			return method.invoke(self, values);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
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
		level.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 1);
	}

	static void teleport(final ServerPlayer player, final ServerLevel level, final Vec3 arrival) {
		player.teleport(new TeleportTransition(level, arrival, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.PLACE_PORTAL_TICKET));
	}

	static void playSound(final ServerLevel level, final double x, final double y, final double z) {
		level.playSound(null, x, y, z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	static void sendParticles(final ServerLevel level, final double x, final double y, final double z) {
		level.sendParticles(ParticleTypes.PORTAL, x, y, z, 40, 0.3, 0.6, 0.3, 0.2);
	}
}
