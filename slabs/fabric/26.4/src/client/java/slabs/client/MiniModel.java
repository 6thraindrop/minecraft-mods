package slabs.client;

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
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import slabs.MiniBlock;
import slabs.Pieces;

/** 놓인 자리마다 미니 조각을 그리는 모델. 그림은 아이템 모델의 것을 온전한 블록과 이어지도록 잘라 쓴다. */
final class MiniModel implements BlockStateModel {
	private static final int WHITE = 0xFFFFFFFF;
	private final Map<Direction, Material.Baked> skins;
	private final Material.Baked particle;

	private MiniModel(final Map<Direction, Material.Baked> skins, final Material.Baked particle) {
		this.skins = skins;
		this.particle = particle;
	}

	static final class Unbaked implements BlockStateModel.Unbaked {
		private final Identifier source;

		Unbaked(final MiniBlock block) {
			this.source = BuiltInRegistries.BLOCK.getKey(block).withPrefix("block/");
		}

		@Override
		public BlockStateModel bake(final ModelBaker baker) {
			ResolvedModel model = baker.getModel(this.source);
			var slots = model.getTopTextureSlots();
			Map<Direction, Material.Baked> skins = new EnumMap<>(Direction.class);
			for (Direction side : Direction.values()) {
				String slot = side == Direction.UP ? "top" : side == Direction.DOWN ? "bottom" : "side";
				skins.put(side, baker.materials().resolveSlot(slots, slot, model));
			}

			return new MiniModel(skins, model.resolveParticleMaterial(slots, baker));
		}

		@Override
		public void resolveDependencies(final ResolvableModel.Resolver resolver) {
			resolver.markDependency(this.source);
		}
	}

	@Override
	public void collectParts(final RandomSource random, final List<BlockStateModelPart> output) {
	}

	@Override
	public Material.Baked particleMaterial() {
		return this.particle;
	}

	@Override
	public int materialFlags() {
		return 0;
	}

	@Override
	public void emitQuads(
		final QuadEmitter emitter, final BlockAndTintGetter level, final BlockPos pos, final BlockState state, final RandomSource random, final Predicate<@Nullable Direction> cullTest
	) {
		int pieces = level.getBlockEntityRenderData(pos) instanceof Integer known ? known : Pieces.standard(state.getValue(MiniBlock.COUNT));
		for (int spot = 0; spot < Pieces.SPOTS; spot++) {
			if (!Pieces.has(pieces, spot)) {
				continue;
			}

			for (Direction side : Direction.values()) {
				if (!Pieces.covered(pieces, spot, side)) {
					this.face(emitter, spot, side);
				}
			}
		}
	}

	private void face(final QuadEmitter emitter, final int spot, final Direction side) {
		float west = Pieces.along(spot, Axis.X) / 4F;
		float down = Pieces.along(spot, Axis.Y) / 4F;
		float north = Pieces.along(spot, Axis.Z) / 4F;
		FaceInfo corners = FaceInfo.fromFacing(side);
		emitter.clear();
		for (int i = 0; i < 4; i++) {
			var corner = corners.getVertexInfo(i);
			float x = corner.xFace().select(west, down, north, west + 0.5F, down + 0.5F, north + 0.5F);
			float y = corner.yFace().select(west, down, north, west + 0.5F, down + 0.5F, north + 0.5F);
			float z = corner.zFace().select(west, down, north, west + 0.5F, down + 0.5F, north + 0.5F);
			emitter.pos(i, x, y, z);
			emitter.uv(i, u(side, x, z), v(side, y, z));
		}

		boolean atEdge = Pieces.along(spot, side.getAxis()) == (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 2 : 0);
		emitter.nominalFace(side).cullFace(atEdge ? side : null).color(WHITE, WHITE, WHITE, WHITE);
		emitter.materialBake(this.skins.get(side), QuadEmitter.BAKE_NORMALIZED).emit();
	}

	/** 온전한 블록의 그 면에서 같은 곳에 보이는 그림의 가로 위치. */
	private static float u(final Direction side, final float x, final float z) {
		return switch (side) {
			case NORTH -> 1 - x;
			case EAST -> 1 - z;
			case WEST -> z;
			default -> x;
		};
	}

	private static float v(final Direction side, final float y, final float z) {
		return switch (side) {
			case UP -> z;
			case DOWN -> 1 - z;
			default -> 1 - y;
		};
	}
}
