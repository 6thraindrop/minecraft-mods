package coppercircuits.client;

import coppercircuits.meter.CircuitReport;
import coppercircuits.wire.CopperWireBlock;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 정보 창에서 누른 전선이나 기기의 테두리를 10초 동안 벽 너머로도 보이게 한다. */
public final class Highlight {
	private static final int DURATION = 200;
	private static final float WIDTH = 5;
	private static final int DEVICE = 0xFFFFE14A;
	/** 신호 세기 15와 1의 색. 그 사이는 고르게 섞는다. */
	private static final int STRONG = 0xFFFFF58C;
	private static final int WEAK = 0xFFA85400;
	/** 신호가 약해져 닿지 않는 칸과, 그냥 꺼진 칸의 색. */
	private static final int UNREACHED = 0xFFFF2A20;
	private static final int OFF = 0xFF8C8C8C;
	private static CircuitReport.@Nullable Entry shown;
	private static @Nullable ClientLevel shownIn;
	private static int remaining;

	private Highlight() {
	}

	static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (shown == null) {
				return;
			}

			if (client.level != shownIn || remaining <= 0) {
				shown = null;
				shownIn = null;
				return;
			}

			if (!client.isPaused()) {
				remaining--;
			}

			for (CircuitReport.Spot spot : shown.spots()) {
				if (spot.face().isPresent()) {
					wire(client.level, spot.pos(), spot.face().get(), shown.broken());
				} else {
					outline(client.level.getBlockState(spot.pos()).getShape(client.level, spot.pos()), spot.pos(), null, DEVICE);
				}
			}
		});
	}

	/** 앞서 누른 것은 지우고 이것만 보인다. */
	static void show(final ClientLevel level, final CircuitReport.Entry entry) {
		shown = entry;
		shownIn = level;
		remaining = DURATION;
	}

	private static void wire(final ClientLevel level, final BlockPos pos, final Direction face, final boolean broken) {
		Strand strand = WireNetwork.strandAt(level, pos, face);
		if (strand != null) {
			outline(CopperWireBlock.outline(strand, face), pos, strand, color(strand.strength(), broken));
		}
	}

	/** 신호가 셀수록 밝은 색. */
	static int color(final int strength, final boolean broken) {
		if (strength == 0) {
			return broken ? UNREACHED : OFF;
		}

		return ARGB.srgbLerp((strength - 1) / 14.0F, WEAK, STRONG);
	}

	/** @param strand 전선이면 옆 칸과 이어진 자리에는 선을 긋지 않아, 한 줄의 테두리로 보인다. */
	private static void outline(final VoxelShape shape, final BlockPos pos, final @Nullable Strand strand, final int color) {
		shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
			Vec3 from = new Vec3(x1, y1, z1);
			Vec3 to = new Vec3(x2, y2, z2);
			if (strand == null || !isSeam(strand, from, to)) {
				Vec3 corner = Vec3.atLowerCornerOf(pos);
				Gizmos.line(corner.add(from), corner.add(to), color, WIDTH).setAlwaysOnTop();
			}
		});
	}

	private static boolean isSeam(final Strand strand, final Vec3 from, final Vec3 to) {
		for (Direction direction : Direction.values()) {
			Axis axis = direction.getAxis();
			double end = direction.getAxisDirection() == AxisDirection.POSITIVE ? 1 : 0;
			if (strand.isJoined(direction) && from.get(axis) == end && to.get(axis) == end) {
				return true;
			}
		}

		return false;
	}

	/** 지금 빛나는 자리의 수. */
	public static int count() {
		return shown == null ? 0 : shown.spots().size();
	}
}
