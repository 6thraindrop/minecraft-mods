package bountifulcrops.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 도구를 데우는 불. */
final class Fire {
	private static final TagKey<Block> SOURCES = TagKey.create(Registries.BLOCK, BountifulCooking.id("heat_sources"));

	private Fire() {
	}

	/** 도구 바로 아래에 켜진 불이 있는지. */
	static boolean under(final Level level, final BlockPos tool) {
		BlockState state = level.getBlockState(tool.below());
		return state.is(SOURCES) && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT));
	}

	/** 불이 필요한 도구가 지금 요리하는 중인지. 아래의 오븐이 이것을 보고 연료를 태운다. */
	interface User {
		boolean wantsFire();
	}
}
