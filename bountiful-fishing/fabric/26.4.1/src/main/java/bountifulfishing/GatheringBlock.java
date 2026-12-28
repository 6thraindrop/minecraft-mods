package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 물에 두면 시간이 지나며 무엇인가 모이고, 우클릭하면 모인 것만 거두는 것. */
public abstract class GatheringBlock extends FloatingBlock {
	public static final int FULL = 3;
	public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, FULL);

	GatheringBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(FILL, 0));
	}

	/** 무작위 틱마다 한 단계 모일 확률. */
	protected abstract float chance(final ServerLevel level, final BlockPos pos);

	/** 한 단계마다 나오는 것. */
	protected abstract ItemStack gather(final ServerLevel level, final BlockPos pos, final RandomSource random);

	protected abstract VoxelShape shape(final BlockState state);

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.shape(state);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(FILL) < FULL;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextFloat() < this.chance(level, pos)) {
			level.setBlock(pos, state.setValue(FILL, state.getValue(FILL) + 1), Block.UPDATE_CLIENTS);
		}
	}

	private void drop(final BlockState state, final ServerLevel level, final BlockPos pos) {
		for (int i = 0; i < state.getValue(FILL); i++) {
			Block.popResource(level, pos, this.gather(level, pos, level.getRandom()));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (state.getValue(FILL) == 0) {
			return super.useWithoutItem(state, level, pos, player, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			this.drop(state, serverLevel, pos);
			BlockState emptied = state.setValue(FILL, 0);
			serverLevel.setBlockAndUpdate(pos, emptied);
			serverLevel.playSound(null, pos, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.BLOCKS, 1.0F, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
			serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, emptied));
		}
		return InteractionResult.SUCCESS;
	}

	/** 부수면 모여 있던 것도 함께 나온다. */
	@Override
	protected void spawnAfterBreak(final BlockState state, final ServerLevel level, final BlockPos pos, final ItemStack tool, final boolean dropExperience, final @Nullable Entity breaker) {
		super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
		this.drop(state, level, pos);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FILL);
	}
}
