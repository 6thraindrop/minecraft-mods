package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;

/** 벼처럼 깊이 1칸 물에서 자라는 식물의 조건. */
final class ShallowWater {
	static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulCore.ID, "supports_water_crops"));
	/** 급수 모드의 급수구가 채운 논물. 근원은 아니지만 줄어들지 않는다. */
	static final TagKey<Block> PADDY_WATER = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulCore.ID, "paddy_water"));
	/** 논물의 깊이. */
	static final int PADDY_DEPTH = 4;

	private ShallowWater() {
	}

	/** 고인 물 1칸이고 바로 위에는 물이 없다. */
	static boolean isAt(final LevelReader level, final BlockPos pos) {
		return level.isWaterAt(pos) && level.getFluidState(pos).isSource() && level.getFluidState(pos.above()).isEmpty();
	}
}
