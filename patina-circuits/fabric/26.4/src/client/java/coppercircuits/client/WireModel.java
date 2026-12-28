package coppercircuits.client;

import coppercircuits.CopperCircuits;
import coppercircuits.wire.WireView;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 전선의 색, 녹, 세기, 뻗은 방향에 맞춰 그때그때 그리는 모델. 길이는 1/16칸 단위다. */
final class WireModel implements BlockStateModel {
	private static final int WHITE = 0xFFFFFFFF;
	private static final float MIDDLE = 8;
	private static final float HALF_WIDTH = 3;
	/** 모서리에서 두 전선이 겹칠 때 앞선 쪽이 모서리를 채운다. */
	private static final List<Axis> CORNER_ORDER = List.of(Axis.Y, Axis.X, Axis.Z);
	private final Map<WeatherState, Material.Baked> metals;
	private final Material.Baked coat;
	private final Material.Baked line;
	private final Material.Baked contact;

	private WireModel(final Map<WeatherState, Material.Baked> metals, final Material.Baked coat, final Material.Baked line, final Material.Baked contact) {
		this.metals = metals;
		this.coat = coat;
		this.line = line;
		this.contact = contact;
	}

	static final class Unbaked implements BlockStateModel.Unbaked {
		@Override
		public BlockStateModel bake(final ModelBaker baker) {
			Map<WeatherState, Material.Baked> metals = new EnumMap<>(WeatherState.class);
			for (WeatherState age : WeatherState.values()) {
				metals.put(age, material(baker, "wire_metal_" + age.getSerializedName()));
			}

			return new WireModel(metals, material(baker, "wire_coat"), material(baker, "wire_line"), material(baker, "wire_contact"));
		}

		private static Material.Baked material(final ModelBaker baker, final String name) {
			return baker.materials().get(new Material(CopperCircuits.id("block/" + name)), () -> "copper wire");
		}

		@Override
		public void resolveDependencies(final ResolvableModel.Resolver resolver) {
		}
	}

	@Override
	public void collectParts(final RandomSource random, final List<BlockStateModelPart> output) {
	}

	@Override
	public Material.Baked particleMaterial() {
		return this.metals.get(WeatherState.UNAFFECTED);
	}

	@Override
	public int materialFlags() {
		return 0;
	}

	@Override
	public void emitQuads(
		final QuadEmitter emitter, final BlockAndTintGetter level, final BlockPos pos, final BlockState state, final RandomSource random, final Predicate<@Nullable Direction> cullTest
	) {
		if (level.getBlockEntityRenderData(pos) instanceof WireView view) {
			view.parts().forEach(part -> this.strand(emitter, view, part));
		}
	}

	private void strand(final QuadEmitter emitter, final WireView view, final WireView.Part part) {
		boolean coated = part.coat() != null;
		Material.Baked skin = coated ? this.coat : this.metals.get(part.age());
		int color = coated ? DyeTint.of(part.coat()) : WHITE;
		float height = height(part);
		int lineColor = lineColor(part.strength());
		boolean lit = part.strength() > 0;
		box(emitter, part, null, 0, 0, 0, height, HALF_WIDTH, skin, color, false);
		box(emitter, part, null, 0, 0, height, height + 0.4F, 1, this.line, lineColor, lit);
		if (part.isLinked(part.face())) {
			// 꽉 찬 기기의 겉면에 이은 전선은 가운데 둘레에 접점이 보인다
			box(emitter, part, null, 0, 0, 0, height - 0.4F, HALF_WIDTH + 2, this.contact, WHITE, false);
		}

		for (Direction direction : Direction.values()) {
			if (!part.reaches(direction)) {
				continue;
			}

			float end = end(view, part, direction);
			box(emitter, part, direction, HALF_WIDTH, end, 0, height, HALF_WIDTH, skin, color, false);
			boolean linked = part.isLinked(direction);
			box(emitter, part, direction, 1, linked ? 6 : end, height, height + 0.4F, 1, this.line, lineColor, lit);
			if (linked) {
				box(emitter, part, direction, 6, 8, 0, height + 1, HALF_WIDTH + 1, this.contact, WHITE, false);
			}
		}
	}

	private static float height(final WireView.Part part) {
		return part.coat() == null ? 1 : 2;
	}

	/** 칸 가운데에서 전선 끝까지의 길이. 모서리에서는 두 전선이 겹치지도 벌어지지도 않게 맞춘다. */
	private static float end(final WireView view, final WireView.Part part, final Direction direction) {
		boolean first = CORNER_ORDER.indexOf(part.face().getAxis()) < CORNER_ORDER.indexOf(direction.getAxis());
		if (part.wraps(direction)) {
			return first ? 8 + height(part) : 8;
		}

		for (WireView.Part other : view.parts()) {
			if (!first && other.face() == direction && other.reaches(part.face())) {
				return 8 - height(other);
			}
		}

		return 8;
	}

	/** 꺼지면 어둡고, 셀수록 밝다. */
	private static int lineColor(final int strength) {
		if (strength == 0) {
			return 0xFF3A1512;
		}

		float share = (strength - 1) / 14F;
		int red = Math.round(150 + 105 * share);
		int green = Math.round(12 + 78 * share * share);
		int blue = Math.round(8 + 42 * share * share);
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	/**
	 * 벽에서 low만큼 떠서 high까지 솟은 상자. 뻗는 방향으로는 from부터 to까지다.
	 *
	 * @param arm 뻗는 방향. 없으면 가운데 조각이다.
	 */
	private static void box(
		final QuadEmitter emitter, final WireView.Part part, final @Nullable Direction arm, final float from, final float to,
		final float low, final float high, final float half, final Material.Baked material, final int color, final boolean lit
	) {
		float[] min = {MIDDLE - half, MIDDLE - half, MIDDLE - half};
		float[] max = {MIDDLE + half, MIDDLE + half, MIDDLE + half};
		Direction face = part.face();
		span(min, max, face, MIDDLE - high, MIDDLE - low);
		if (arm != null) {
			if (from >= to) {
				return;
			}

			span(min, max, arm, from, to);
		}

		for (Direction side : Direction.values()) {
			boolean hidden = arm == null ? half <= HALF_WIDTH && part.reaches(side) : side == arm.getOpposite();
			if (!hidden && !(side == face && low > 0)) {
				quad(emitter, side, min, max, side == face ? face : null, material, color, lit);
			}
		}
	}

	private static void span(final float[] min, final float[] max, final Direction direction, final float from, final float to) {
		int axis = direction.getAxis().ordinal();
		boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		min[axis] = positive ? MIDDLE + from : MIDDLE - to;
		max[axis] = positive ? MIDDLE + to : MIDDLE - from;
	}

	private static void quad(
		final QuadEmitter emitter, final Direction side, final float[] min, final float[] max, final @Nullable Direction cull,
		final Material.Baked material, final int color, final boolean lit
	) {
		var corners = FaceInfo.fromFacing(side);
		emitter.clear();
		for (int i = 0; i < 4; i++) {
			var corner = corners.getVertexInfo(i);
			float x = corner.xFace().select(min[0], min[1], min[2], max[0], max[1], max[2]);
			float y = corner.yFace().select(min[0], min[1], min[2], max[0], max[1], max[2]);
			float z = corner.zFace().select(min[0], min[1], min[2], max[0], max[1], max[2]);
			emitter.pos(i, x / 16, y / 16, z / 16);
			float u = side.getAxis() == Axis.X ? z : x;
			float v = side.getAxis() == Axis.Y ? z : 16 - y;
			emitter.uv(i, Math.clamp(u / 16, 0, 1), Math.clamp(v / 16, 0, 1));
		}

		emitter.nominalFace(side).cullFace(cull).color(color, color, color, color);
		emitter.materialBake(material, QuadEmitter.BAKE_NORMALIZED).emissive(lit).emit();
	}
}
