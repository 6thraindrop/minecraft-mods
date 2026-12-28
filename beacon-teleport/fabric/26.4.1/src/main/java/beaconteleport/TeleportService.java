package beaconteleport;

import beaconteleport.mixin.BeaconBlockEntityAccessor;
import beaconteleport.mixin.BeaconMenuAccessor;
import beaconteleport.network.BeaconListPayload;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server side of the teleport tab. The client only names a target; everything it claims is checked again here. */
public final class TeleportService {
	private static final int MAX_LISTED = 512;
	private static final int PAYMENT_SLOT = 0;
	private static final int[] ARRIVAL_HEIGHTS = {0, 1, -1, 2, -2};
	private static final int ARRIVAL_RADIUS = 3;
	/** Players whose destination is being loaded. Only one at a time, or a client could have every beacon loaded at once. */
	private static final Set<UUID> LOADING = new HashSet<>();

	private TeleportService() {
	}

	/** What was left over from the last server run. */
	public static void clear() {
		LOADING.clear();
		ListUpdates.clear();
	}

	public static void requestList(final ServerPlayer player, final int containerId) {
		ListUpdates.request(player, containerId, null);
	}

	public static void updateSettings(final ServerPlayer player, final int containerId, final TeleportSettings settings) {
		OpenBeacon open = openBeacon(player, containerId);
		if (open != null) {
			if (canEditSettings(player)) {
				TeleportSettings.set(settings);
				// At once: the next click on a settings button builds on this answer.
				sendList(player, open, null);
			} else {
				requestList(player, containerId);
			}
		}
	}

	public static void rename(final ServerPlayer player, final int containerId, final String text) {
		OpenBeacon open = openBeacon(player, containerId);
		if (open != null) {
			if (canRename(player, open) && player.level().getBlockEntity(open.pos.pos()) instanceof BeaconBlockEntity beacon) {
				String name = StringUtil.filterText(text).strip();
				beacon.setCustomName(name.isEmpty() ? null : Component.literal(name));
				beacon.setChanged();
				BeaconRegistry.get(player.level().getServer()).rename(open.pos, Optional.ofNullable(beacon.getCustomName()));
			}

			requestList(player, containerId);
		}
	}

	public static void onDamaged(final ServerPlayer player) {
		Cooldown.start(player);
		// An open screen shows the time left.
		requestList(player, player.containerMenu.containerId);
	}

	/** Teleports as soon as the destination was loaded in the background, which is at once if it already is. */
	public static void teleport(final ServerPlayer player, final int containerId, final GlobalPos target) {
		OpenBeacon open = openBeacon(player, containerId);
		if (open == null || LOADING.contains(player.getUUID())) {
			return;
		}

		String refusal = check(player, open, target);
		if (refusal != null) {
			refuse(player, open, refusal);
			return;
		}

		MinecraftServer server = player.level().getServer();
		// No shortcut with hasChunk: that also says yes to a chunk that is still loading, and touching it would stop the server until it is there.
		// The ender pearl ticket keeps the chunks for two seconds, long enough to arrive before they unload again. A radius of 1 is enough for
		// the whole pyramid and every place findArrival looks at, wherever in its chunk the beacon is.
		ServerChunkCache chunks = server.getLevel(target.dimension()).getChunkSource();
		CompletableFuture<?> loading = chunks.addTicketAndLoadWithRadius(TicketType.ENDER_PEARL, ChunkPos.containing(target.pos()), 1);
		LOADING.add(player.getUUID());
		loading.whenCompleteAsync((result, error) -> {
			LOADING.remove(player.getUUID());
			// Giving up on a chunk is no exception but a result.
			boolean loaded = error == null && result instanceof ChunkResult<?> chunkResult && chunkResult.isSuccess();
			if (!loaded) {
				BeaconTeleport.LOGGER.error("Could not load the beacon at {}: {}", target, result instanceof ChunkResult<?> failed ? failed.getError() : result, error);
			}

			// Meanwhile anything may have changed: the screen was closed, the levels were spent, the player was hurt.
			OpenBeacon stillOpen = openBeacon(player, containerId);
			if (stillOpen != null) {
				String lateRefusal = loaded ? check(player, stillOpen, target) : "unavailable";
				if (lateRefusal != null) {
					refuse(player, stillOpen, lateRefusal);
				} else {
					arrive(player, stillOpen, target);
				}
			}
			// Always queued. The server as the executor would run this at once when the future completes on its thread, which can be in the
			// middle of its work on the chunks; touching chunks there crashes it.
		}, task -> server.schedule(server.wrapRunnable(task)));
	}

	private static void refuse(final ServerPlayer player, final OpenBeacon open, final String reason) {
		ListUpdates.request(player, open.menu.containerId, Component.translatable("beaconteleport.refused." + reason));
	}

	/** Everything that can be checked without loading the destination. @return why the teleport is refused, or null */
	private static @Nullable String check(final ServerPlayer player, final OpenBeacon open, final GlobalPos target) {
		MinecraftServer server = player.level().getServer();
		TeleportSettings settings = TeleportSettings.get();
		BeaconRegistry registry = BeaconRegistry.get(server);
		BeaconRegistry.Entry source = registry.get(open.pos);
		if (source == null || !source.active() || !hasPyramid(player.level(), open.pos.pos())) {
			return "source_inactive";
		}

		BeaconRegistry.Entry entry = registry.get(target);
		if (entry == null || server.getLevel(target.dimension()) == null || !isListed(entry, player, open.pos, settings)) {
			return "unavailable";
		}

		if (Cooldown.remaining(player) > 0) {
			return "cooldown";
		}

		if (!player.hasInfiniteMaterials()) {
			if (settings.cost() == TeleportSettings.CostType.XP && player.experienceLevel < settings.xpCost(distance(server, open.pos, target))) {
				return "not_enough_levels";
			}

			if (settings.cost() == TeleportSettings.CostType.ITEM && !open.menu.getSlot(PAYMENT_SLOT).hasItem()) {
				return "no_payment_item";
			}
		}

		return null;
	}

	/** The rest of a teleport that passed all checks, with the destination loaded: now what is really there can be seen. */
	private static void arrive(final ServerPlayer player, final OpenBeacon open, final GlobalPos target) {
		MinecraftServer server = player.level().getServer();
		TeleportSettings settings = TeleportSettings.get();
		BeaconRegistry registry = BeaconRegistry.get(server);
		ServerLevel level = server.getLevel(target.dimension());
		BlockPos pos = target.pos();
		if (!(level.getBlockEntity(pos) instanceof BeaconBlockEntity)) {
			registry.remove(target);
			refuse(player, open, "unavailable");
			return;
		}

		if (!hasPyramid(level, pos)) {
			registry.setActive(target, registry.get(target).name(), false);
			refuse(player, open, "unavailable");
			return;
		}

		Vec3 arrival = findArrival(level, pos);
		if (arrival == null) {
			refuse(player, open, "no_space");
			return;
		}

		if (!player.hasInfiniteMaterials()) {
			switch (settings.cost()) {
				case XP -> player.giveExperienceLevels(-settings.xpCost(distance(server, open.pos, target)));
				case ITEM -> open.menu.getSlot(PAYMENT_SLOT).remove(1);
				case FREE -> { }
			}
		}

		// An unused payment item goes back to the inventory; the menu would drop it on the ground.
		open.menu.quickMoveStack(player, PAYMENT_SLOT);
		playEffects(player);
		player.resetFallDistance();
		player.teleport(new TeleportTransition(level, arrival, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.PLACE_PORTAL_TICKET));
		// Closed only now, so that whatever does not fit in the inventory drops at the destination.
		player.closeContainer();
		playEffects(player);
		Cooldown.start(player);
	}

	/** The block entity itself is no help here: for up to 80 ticks after its chunk was loaded it reports no levels. */
	private static boolean hasPyramid(final ServerLevel level, final BlockPos beacon) {
		return BeaconBlockEntityAccessor.beaconteleport$updateBase(level, beacon.getX(), beacon.getY(), beacon.getZ()) > 0;
	}

	private static void playEffects(final ServerPlayer player) {
		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
		level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.3, 0.6, 0.3, 0.2);
	}

	/** The nearest safe standing place around the beacon, preferring the floor next to it. */
	private static @Nullable Vec3 findArrival(final ServerLevel level, final BlockPos beacon) {
		for (int radius = 1; radius <= ARRIVAL_RADIUS; radius++) {
			for (int dy : ARRIVAL_HEIGHTS) {
				for (int dx = -radius; dx <= radius; dx++) {
					for (int dz = -radius; dz <= radius; dz++) {
						// Only the ring at this radius; the inside was checked before.
						if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
							Vec3 spot = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, beacon.offset(dx, dy, dz), true);
							if (spot != null) {
								return spot;
							}
						}
					}
				}
			}
		}

		// Last resort: on top of the beacon itself.
		return DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, beacon.above(), true);
	}

	/** @return whether the beacon was still open */
	static boolean sendList(final ServerPlayer player, final int containerId, final @Nullable Component notice) {
		OpenBeacon open = openBeacon(player, containerId);
		if (open != null) {
			sendList(player, open, notice);
		}

		return open != null;
	}

	private static void sendList(final ServerPlayer player, final OpenBeacon open, final @Nullable Component notice) {
		MinecraftServer server = player.level().getServer();
		TeleportSettings settings = TeleportSettings.get();
		List<BeaconListPayload.Entry> beacons = BeaconRegistry.get(server).entries().stream()
			.filter(entry -> isListed(entry, player, open.pos, settings))
			.filter(entry -> server.getLevel(entry.pos().dimension()) != null)
			.map(entry -> {
				double distance = distance(server, open.pos, entry.pos());
				return new BeaconListPayload.Entry(entry.pos(), entry.name(), (int)distance, settings.xpCost(distance));
			})
			.sorted(Comparator.<BeaconListPayload.Entry, Boolean>comparing(entry -> !entry.pos().dimension().equals(open.pos.dimension()))
				.thenComparingInt(BeaconListPayload.Entry::distance))
			.limit(MAX_LISTED)
			.toList();
		Optional<Component> name = Optional.ofNullable(BeaconRegistry.get(server).get(open.pos)).flatMap(BeaconRegistry.Entry::name);
		ServerPlayNetworking.send(player, new BeaconListPayload(
			open.menu.containerId, settings, canEditSettings(player), name, canRename(player, open), Cooldown.remaining(player), beacons, Optional.ofNullable(notice)
		));
	}

	private static boolean isListed(final BeaconRegistry.Entry entry, final ServerPlayer player, final GlobalPos source, final TeleportSettings settings) {
		if (!entry.active() || entry.pos().equals(source)) {
			return false;
		}

		if (!settings.crossDimension() && !entry.pos().dimension().equals(source.dimension())) {
			return false;
		}

		return switch (settings.visibility()) {
			case VISITED -> entry.visitors().contains(player.getUUID());
			case ALL -> true;
			case OWNER -> entry.owner().filter(player.getUUID()::equals).isPresent();
		};
	}

	/** Between dimensions the source is first converted to the target's coordinates, the way portals do it (Nether 1 : Overworld 8). */
	private static double distance(final MinecraftServer server, final GlobalPos from, final GlobalPos to) {
		double scale = 1.0;
		ServerLevel fromLevel = server.getLevel(from.dimension());
		ServerLevel toLevel = server.getLevel(to.dimension());
		if (fromLevel != null && toLevel != null) {
			scale = DimensionType.getTeleportationScale(fromLevel.dimensionType(), toLevel.dimensionType());
		}

		double dx = from.pos().getX() * scale - to.pos().getX();
		double dy = from.pos().getY() - to.pos().getY();
		double dz = from.pos().getZ() * scale - to.pos().getZ();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static boolean canEditSettings(final ServerPlayer player) {
		return player.level().getServer().isSingleplayerOwner(player.nameAndId()) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	private static boolean canRename(final ServerPlayer player, final OpenBeacon open) {
		BeaconRegistry.Entry entry = BeaconRegistry.get(player.level().getServer()).get(open.pos);
		return canEditSettings(player) || entry != null && entry.owner().filter(player.getUUID()::equals).isPresent();
	}

	private static @Nullable OpenBeacon openBeacon(final ServerPlayer player, final int containerId) {
		// Spectators can look into a beacon but not use it.
		if (player.isAlive() && !player.isSpectator() && player.containerMenu instanceof BeaconMenu menu && menu.containerId == containerId && menu.stillValid(player)) {
			return ((BeaconMenuAccessor)menu).beaconteleport$access()
				.evaluate((level, pos) -> new OpenBeacon(menu, GlobalPos.of(level.dimension(), pos.immutable())))
				.orElse(null);
		}

		return null;
	}

	private record OpenBeacon(BeaconMenu menu, GlobalPos pos) {
	}
}
