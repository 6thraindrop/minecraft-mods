package bountifulcrops.cooking;

import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 다 자란 대나무 둘레에서 저절로 올라오는 죽순. 캐지 않으면 새 대나무가 된다. */
public class BambooShootBlock extends Block {
	/** 다 자란 대나무 한 그루가 죽순을 내는 데 걸리는 랜덤 틱의 평균. 15분쯤이다. */
	public static final int RARITY = 13;
	/** 대나무가 되는 데 걸리는 랜덤 틱의 평균. 10분쯤이다. */
	private static final int GROWS_UP = 9;
	/** 대나무에서 떨어지는 칸 수. */
	private static final int REACH = 2;
	/** 대나무 한 그루 둘레에 한꺼번에 있을 수 있는 죽순. */
	public static final int MOST_SHOOTS = 2;
	/** 둘레에 대나무가 이만큼 우거진 자리에는 나지 않는다. */
	private static final int MOST_STALKS = 12;
	private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 13.0, 12.0);

	BambooShootBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 대나무의 랜덤 틱마다 부른다. 다 자란 대나무의 맨 아래 마디일 때만 가끔 죽순을 낸다. */
	public static void sproutBeside(final ServerLevel level, final BlockPos bamboo, final RandomSource random) {
		if (level.getBlockState(bamboo.below()).is(Blocks.BAMBOO) || random.nextInt(RARITY) != 0 || !isFullGrown(level, bamboo)) {
			return;
		}
		BlockPos beside = bamboo.offset(random.nextIntBetweenInclusive(-REACH, REACH), 0, random.nextIntBetweenInclusive(-REACH, REACH));
		for (int y = 1; y >= -1; y--) {
			BlockPos pos = beside.above(y);
			if (level.isEmptyBlock(pos) && isSoil(level, pos.below())) {
				if (around(bamboo).filter(near -> isShoot(level, near)).count() < MOST_SHOOTS && around(pos).filter(near -> isStalk(level, near)).count() < MOST_STALKS) {
					level.setBlockAndUpdate(pos, BountifulCooking.BAMBOO_SHOOT.defaultBlockState());
				}
				return;
			}
		}
	}

	private static boolean isFullGrown(final BlockGetter level, final BlockPos base) {
		BlockPos.MutableBlockPos top = base.mutable();
		for (int height = 1; height < BambooStalkBlock.MAX_HEIGHT && level.getBlockState(top.above()).is(Blocks.BAMBOO); height++) {
			top.move(Direction.UP);
		}
		return level.getBlockState(top).getValue(BambooStalkBlock.STAGE) == BambooStalkBlock.STAGE_DONE_GROWING;
	}

	private static boolean isShoot(final BlockGetter level, final BlockPos pos) {
		return level.getBlockState(pos).is(BountifulCooking.BAMBOO_SHOOT);
	}

	private static boolean isStalk(final BlockGetter level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.BAMBOO_SAPLING) || state.is(Blocks.BAMBOO) && !level.getBlockState(pos.below()).is(Blocks.BAMBOO);
	}

	/** 둘레 5x5칸. 비탈에서는 위아래 한 칸 다른 곳에도 난다. */
	private static Stream<BlockPos> around(final BlockPos center) {
		return BlockPos.betweenClosedStream(center.offset(-REACH, -1, -REACH), center.offset(REACH, 1, REACH));
	}

	/** 대나무 위에는 나지 않는다. */
	private static boolean isSoil(final LevelReader level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(BlockTags.BAMBOO_PLANTABLE_ON) && !state.is(Blocks.BAMBOO) && !state.is(Blocks.BAMBOO_SAPLING);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		// 그림이 칸 가운데에서 조금 비켜 서므로 상자도 같이 옮긴다
		Vec3 offset = Game.offset(state, level, pos);
		return SHAPE.move(offset.x, offset.y, offset.z);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return isSoil(level, pos.below());
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos, final Direction side, final BlockPos neighbour,
		final BlockState neighbourState, final RandomSource random
	) {
		return state.canSurvive(level, pos) ? super.updateShape(state, level, ticks, pos, side, neighbour, neighbourState, random) : Blocks.AIR.defaultBlockState();
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(GROWS_UP) == 0) {
			level.setBlockAndUpdate(pos, Blocks.BAMBOO_SAPLING.defaultBlockState());
		}
	}

	public ItemStack method_9574(final LevelReader level, final BlockPos pos, final BlockState state) {
		return this.getCloneItemStack(level, pos, state, false);
	}

	@Override
	protected ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state, final boolean includeData) {
		return new ItemStack(BountifulCooking.ingredient("bamboo_shoot"));
	}
}
