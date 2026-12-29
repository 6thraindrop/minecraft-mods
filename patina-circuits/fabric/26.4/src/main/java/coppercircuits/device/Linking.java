package coppercircuits.device;

import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 맨손으로 전선을 고르고 기기를 눌러 잇거나 끊는다. */
public final class Linking {
	/** 플레이어마다 마지막으로 고른 전선. */
	private static final Map<UUID, Picked> PICKED = new HashMap<>();

	private record Picked(ResourceKey<Level> dimension, WireNetwork.Node node) {
	}

	private Linking() {
	}

	public static void pick(final ServerLevel level, final Player player, final WireNetwork.Node node) {
		PICKED.put(player.getUUID(), new Picked(level.dimension(), node));
		Vec3 spot = Vec3.atCenterOf(node.pos()).relative(node.face(), 0.4);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y, spot.z, 6, 0.15, 0.15, 0.15, 0.02);
		player.sendOverlayMessage(message("picked"));
	}

	public static void forget(final Player player) {
		PICKED.remove(player.getUUID());
	}

	/** 기기를 맨손으로 눌렀을 때. 웅크리면 설정하고, 아니면 고른 전선을 잇는다. */
	public static InteractionResult use(final BlockState state, final Level level, final BlockPos pos, final Player player, final Runnable configure) {
		if (!player.mayBuild() || !player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel server) {
			if (player.isSecondaryUseActive()) {
				configure.run();
			} else {
				toggle(server, player, pos, state);
			}
		}

		return InteractionResult.SUCCESS;
	}

	private static void toggle(final ServerLevel level, final Player player, final BlockPos pos, final BlockState state) {
		Picked picked = PICKED.get(player.getUUID());
		if (picked == null || picked.dimension() != level.dimension()) {
			player.sendOverlayMessage(message("pick_first"));
			return;
		}

		WireNetwork.Node node = picked.node();
		// 멀리 두고 온 전선의 청크는 불러오지 않는다
		boolean loaded = level.isLoaded(node.pos());
		Strand strand = loaded ? WireNetwork.strandAt(level, node.pos(), node.face()) : null;
		if (loaded && strand == null) {
			player.sendOverlayMessage(message("pick_first"));
			return;
		}

		Direction direction = Direction.getNearest(pos.subtract(node.pos()), null);
		if (strand == null || direction == null || !node.pos().relative(direction).equals(pos)) {
			player.sendOverlayMessage(message("not_touching"));
			return;
		}

		WireDevice device = (WireDevice)state.getBlock();
		GateLink link = new GateLink(direction.getOpposite(), node.face());
		if (!device.acceptsWire(state, link.side(), link.face()) || strand.isJoined(direction)) {
			player.sendOverlayMessage(message("wrong_side"));
			return;
		}

		Component done = message("linked");
		if (!strand.isLinked(direction)) {
			String refusal = device.refuseLink(level, pos, state, link);
			if (refusal != null) {
				player.sendOverlayMessage(message(refusal));
				return;
			}

			Component detail = device.beforeLink(level, pos, state, link);
			done = detail == null ? done : detail;
		}

		boolean linked = WireNetwork.toggleLink(level, node, direction);
		device.wireChanged(level, pos, state);
		PICKED.remove(player.getUUID());
		level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4F, linked ? 0.9F : 0.6F);
		player.sendOverlayMessage(linked ? done : message("unlinked"));
	}

	private static Component message(final String key) {
		return Component.translatable("message.patina_circuits." + key);
	}
}
