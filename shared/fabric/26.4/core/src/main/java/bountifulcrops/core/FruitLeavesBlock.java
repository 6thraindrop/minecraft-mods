package bountifulcrops.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 열매를 맺는 나뭇잎. 알맞은 원목과 이어져 있으면 바로 아래 빈칸에 {@link HangingFruitBlock}이 열린다. 사람이 놓은 잎도 같다. */
public class FruitLeavesBlock extends TintedParticleLeavesBlock {
	/** 원목에서 잎을 따라 이만큼까지 떨어져 있어도 열매가 열린다. */
	public static final int LOG_DISTANCE = 5;
	static final float FALLING_LEAVES = 0.01F;
	private final HangingFruitBlock fruit;
	private final TagKey<Block> logs;

	public FruitLeavesBlock(final HangingFruitBlock fruit, final TagKey<Block> logs, final BlockBehaviour.Properties properties) {
		super(FALLING_LEAVES, properties);
		this.fruit = fruit;
		this.logs = logs;
	}

	public HangingFruitBlock fruit() {
		return this.fruit;
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (this.decaying(state)) {
			super.randomTick(state, level, pos, random);
		} else if (level.getBlockState(pos.below()).isAir() && this.fruit.growsNow(level, pos, random)) {
			level.setBlockAndUpdate(pos.below(), this.fruit.defaultBlockState());
		}
	}

	/** 나뭇잎을 따라가며 알맞은 원목이 가까이 있는지 찾는다. */
	public boolean isConnectedToLog(final LevelReader level, final BlockPos leaf) {
		Set<BlockPos> seen = new HashSet<>(Set.of(leaf));
		List<BlockPos> edge = List.of(leaf);
		for (int distance = 1; distance <= LOG_DISTANCE; distance++) {
			Set<BlockPos> next = new HashSet<>();
			for (BlockPos from : edge) {
				for (Direction side : Direction.values()) {
					BlockPos pos = from.relative(side);
					if (!seen.add(pos)) {
						continue;
					}
					BlockState state = level.getBlockState(pos);
					if (state.is(this.logs)) {
						return true;
					}
					if (state.is(BlockTags.LEAVES)) {
						next.add(pos);
					}
				}
			}
			edge = List.copyOf(next);
		}
		return false;
	}
}
