package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 해초가 붙은 밧줄이나 발. 다 자라면 우클릭으로 거둔다. */
public class SeaweedCropBlock extends SeaweedFarmBlock implements BonemealableBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
	public static final int GROWN = 2;
	private static final VoxelShape ON_NET = Block.box(0, 6, 0, 16, 16, 16);
	private static final VoxelShape ON_ROPE = Block.box(0, 0, 0, 16, 16, 16);
	private static final VoxelShape YOUNG_ON_ROPE_X = Block.box(0, 5, 3, 16, 16, 13);
	private static final VoxelShape YOUNG_ON_ROPE_Z = Block.box(3, 5, 0, 13, 16, 16);

	private final Item seaweed;
	private final Habitat habitat;

	SeaweedCropBlock(final SeaweedFarm farm, final Item seaweed, final Habitat habitat, final BlockBehaviour.Properties properties) {
		super(farm, properties);
		this.seaweed = seaweed;
		this.habitat = habitat;
		this.registerDefaultState(this.defaultBlockState().setValue(AGE, 0));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		if (this.farm == SeaweedFarm.NET) {
			return ON_NET;
		}
		return state.getValue(AGE) > 0 ? ON_ROPE : state.getValue(AXIS) == Direction.Axis.X ? YOUNG_ON_ROPE_X : YOUNG_ON_ROPE_Z;
	}

	@Override
	protected ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state, final boolean includeData) {
		return new ItemStack(this.seaweed);
	}

	/** 수면에 떠 있어야 자란다. 밧줄은 아래로 늘어질 물도 있어야 한다. */
	private boolean canGrow(final LevelReader level, final BlockPos pos, final BlockState state) {
		return state.getValue(AGE) < GROWN && isSurface(level, pos) && (this.farm == SeaweedFarm.NET || level.getFluidState(pos.below()).is(FluidTags.WATER));
	}

	private static void grow(final BlockState state, final ServerLevel level, final BlockPos pos) {
		level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < GROWN;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (this.canGrow(level, pos, state) && random.nextFloat() < this.habitat.growthChance(level, pos)) {
			grow(state, level, pos);
		}
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack itemStack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		// 이미 해초가 붙어 있으므로 새로 붙이지 않고, 다 자랐으면 거둔다
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (state.getValue(AGE) < GROWN) {
			return super.useWithoutItem(state, level, pos, player, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			ResourceKey<LootTable> harvest = ResourceKey.create(Registries.LOOT_TABLE, BuiltInRegistries.BLOCK.getKey(this).withPrefix("harvest/"));
			Block.dropFromBlockInteractLootTable(serverLevel, harvest, pos, state, null, null, player, (l, stack) -> Block.popResource(l, pos, stack));
			BlockState left = this.farm.regrows ? state.setValue(AGE, 0) : this.farm.block.defaultBlockState().setValue(AXIS, state.getValue(AXIS));
			serverLevel.setBlockAndUpdate(pos, left);
			serverLevel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
			serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, left));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
		return this.canGrow(level, pos, state);
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
		grow(state, level, pos);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AGE);
	}
}
