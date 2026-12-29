package bountifulcrops.irrigation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** 둑으로 둘러싸인 깊이 1칸의 논. */
final class Paddy {
	/** 논 하나의 가장 큰 넓이. */
	static final int LARGEST = 256;
	/** 물에 쓸려 나가는 블록. 26.2까지는 게임에 이 태그가 없어서 같은 목록을 모드에도 둔다. */
	private static final TagKey<Block> WASHED_AWAY = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(BountifulIrrigation.ID, "washed_away"));

	private Paddy() {
	}

	/** start에서 같은 높이로 이어진 칸을 가까운 순서로 모은다. 둑이나 바닥이 뚫렸거나 largest칸보다 넓으면 null. */
	static @Nullable List<BlockPos> find(final ServerLevel level, final BlockPos start, final int largest) {
		List<BlockPos> cells = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		if (!isCell(level, start)) {
			return null;
		}
		cells.add(start);
		seen.add(start);
		for (int i = 0; i < cells.size(); i++) {
			BlockPos cell = cells.get(i);
			if (cells.size() > largest || leaks(level, cell)) {
				return null;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos next = cell.relative(side);
				if (seen.add(next)) {
					if (!level.isLoaded(next)) {
						return null;
					}
					if (isCell(level, next)) {
						cells.add(next);
					}
				}
			}
		}
		return cells;
	}

	/** 물이 없는 칸을 가까운 곳부터 count칸까지 찾는다. */
	static List<BlockPos> empty(final ServerLevel level, final List<BlockPos> cells, final int count) {
		return cells.stream().filter(cell -> level.getFluidState(cell).isEmpty()).limit(count).toList();
	}

	/** 작물을 뽑은 자리에 남은 물처럼 흐르는 물을 논물로 바꾼다. 이미 있던 물이라 펌프의 물을 쓰지 않는다. */
	static void settle(final ServerLevel level, final List<BlockPos> cells) {
		for (BlockPos cell : cells) {
			BlockState state = level.getBlockState(cell);
			if (state.is(Blocks.WATER) && !state.getFluidState().isSource()) {
				flood(level, cell);
			}
		}
	}

	/** 물이 없거나 흐르는 물이 있는 칸을 논물로 채운다. */
	static void flood(final ServerLevel level, final BlockPos cell) {
		BlockState state = level.getBlockState(cell);
		BlockState water = BountifulIrrigation.PADDY_WATER.defaultBlockState();
		if (isPlant(state)) {
			LiquidBlockContainer plant = (LiquidBlockContainer)state.getBlock();
			if (!plant.placeLiquid(level, cell, state, water.getFluidState())) {
				plant.placeLiquid(level, cell, state, Fluids.WATER.defaultFluidState());
			}
		} else {
			// 잠깐이라도 빈칸이 되면 옆의 논물이 둑이 뚫린 줄 안다. 부수지 않고 바로 바꾼다
			Block.dropResources(state, level, cell, level.getBlockEntity(cell));
			level.setBlockAndUpdate(cell, water);
			// 있던 물이 예약해 둔 흐름이 논물을 줄이지 않게 한다
			level.getFluidTicks().clearArea(new BoundingBox(cell));
		}
	}

	/** 물을 모두 뺀다. 조금씩 빼면 남은 물에서 다시 차오르므로 한 번에 뺀다. 물 작물은 스스로 남거나 시든다. 물을 뺀 칸 수를 돌려준다. */
	static int drain(final ServerLevel level, final List<BlockPos> cells) {
		int drained = 0;
		for (BlockPos cell : cells) {
			BlockState state = level.getBlockState(cell);
			if (state.getFluidState().isEmpty()) {
				continue;
			}
			drained++;
			if (isPlant(state)) {
				level.setBlockAndUpdate(cell, state.setValue(BlockStateProperties.WATERLOGGED, false));
			} else if (state.getFluidState().isSource() && state.getBlock() instanceof BucketPickup) {
				takeWater(level, cell, state);
			} else {
				// 논물과 흐르는 물, 물에서만 사는 해초와 야생 작물
				Block.dropResources(state, level, cell, level.getBlockEntity(cell));
				level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
			}
		}
		return drained;
	}

	/** 양동이로 푼 것처럼 물을 없앤다. 게임의 함수는 버전마다 인자가 달라서 같은 일을 직접 한다. */
	static void takeWater(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (!state.hasProperty(BlockStateProperties.WATERLOGGED)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
			return;
		}
		level.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED, false), 3);
		if (!state.canSurvive(level, pos)) {
			level.destroyBlock(pos, true);
		}
	}

	private static boolean isCell(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return isOpen(state) || isPlant(state) || state.getFluidState().isSourceOfType(Fluids.WATER);
	}

	/** 물이 들어가 밀어낼 수 있는 칸. */
	static boolean isOpen(final BlockState state) {
		return state.is(WASHED_AWAY) || state.canBeReplaced();
	}

	/** 물이 있을 때와 없을 때가 다른 물 작물. 계단이나 파이프처럼 양동이로 물을 풀 수 있는 블록은 둑으로 친다. */
	private static boolean isPlant(final BlockState state) {
		return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getBlock() instanceof LiquidBlockContainer && !(state.getBlock() instanceof BucketPickup);
	}

	/** 바닥이 뚫렸거나, 물이 1칸보다 깊거나, 용암이 있다. */
	private static boolean leaks(final ServerLevel level, final BlockPos cell) {
		FluidState fluid = level.getFluidState(cell);
		return isOpen(level.getBlockState(cell.below())) || !level.getFluidState(cell.above()).isEmpty() || !fluid.isEmpty() && !fluid.is(FluidTags.WATER);
	}
}
