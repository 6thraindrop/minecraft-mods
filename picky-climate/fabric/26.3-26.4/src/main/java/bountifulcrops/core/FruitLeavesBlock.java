package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 열매가 열리는 나뭇잎. 꽃(1), 풋과일(2), 익은 과일(3) 순서로 변한다. */
public class FruitLeavesBlock extends TintedParticleLeavesBlock {
	public static final int RIPE = 3;
	public static final IntegerProperty FRUIT = IntegerProperty.create("fruit", 0, RIPE);
	private static final int GROWTH_CHANCE = 5;
	/** 아래가 빈 나뭇잎 가운데 이만큼에 하나꼴로 열매가 열린다. */
	private static final int BEARING_LEAVES = 3;
	private final GrowingNeeds needs;

	public FruitLeavesBlock(final GrowingNeeds needs, final BlockBehaviour.Properties properties) {
		super(0.01F, properties);
		this.needs = needs;
		this.registerDefaultState(this.defaultBlockState().setValue(FRUIT, 0));
	}

	/** 사람이 직접 놓은 나뭇잎에는 열매가 열리지 않는다. */
	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return super.isRandomlyTicking(state) || !state.getValue(PERSISTENT) && state.getValue(FRUIT) < RIPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (this.decaying(state)) {
			super.randomTick(state, level, pos, random);
		} else if (state.getValue(FRUIT) < RIPE && bearsFruit(level, pos) && Growing.canGrow(level, pos, this.needs) && random.nextInt(GROWTH_CHANCE) == 0) {
			level.setBlock(pos, state.cycle(FRUIT), 2);
		}
	}

	public static boolean bearsFruit(final Level level, final BlockPos pos) {
		return level.getBlockState(pos.below()).isAir() && Math.floorMod(Mth.getSeed(pos), BEARING_LEAVES) == 0;
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult
	) {
		if (state.getValue(FRUIT) != RIPE) {
			return super.useWithoutItem(state, level, pos, player, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			Growing.harvest(serverLevel, pos, state, state.setValue(FRUIT, 0), player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FRUIT);
	}
}
