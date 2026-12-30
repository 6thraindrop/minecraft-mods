package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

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
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		if (this.farm == SeaweedFarm.NET) {
			return ON_NET;
		}
		return state.getValue(AGE) > 0 ? ON_ROPE : state.getValue(AXIS) == Direction.Axis.X ? YOUNG_ON_ROPE_X : YOUNG_ON_ROPE_Z;
	}

	@Override
	public ItemStack getCloneItemStack(final BlockGetter level, final BlockPos pos, final BlockState state) {
		return this.method_9574(null, pos, state);
	}

	/** 뒤 버전의 모양. */
	public ItemStack method_9574(final @Nullable LevelReader level, final BlockPos pos, final BlockState state) {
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
	public boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < GROWN;
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (this.canGrow(level, pos, state) && random.nextFloat() < this.habitat.growthChance(level, pos)) {
			grow(state, level, pos);
		}
	}

	/** 이미 해초가 붙어 있으므로 새로 붙이지 않는다. */
	@Override
	protected @Nullable Block cropFrom(final ItemStack stack) {
		return null;
	}

	@Override
	public InteractionResult use(final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hitResult) {
		if (state.getValue(AGE) < GROWN) {
			return super.use(state, level, pos, player, hand, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			LootParams found = new LootParams.Builder(serverLevel)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
				.withParameter(LootContextParams.BLOCK_STATE, state)
				.withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
				.withOptionalParameter(LootContextParams.THIS_ENTITY, player)
				.create(LootContextParamSets.BLOCK);
			Game.lootTable(serverLevel.getServer(), BuiltInRegistries.BLOCK.getKey(this).withPrefix("harvest/")).getRandomItems(found).forEach(stack -> Block.popResource(level, pos, stack));
			BlockState left = this.farm.regrows ? state.setValue(AGE, 0) : this.farm.block.defaultBlockState().setValue(AXIS, state.getValue(AXIS));
			serverLevel.setBlockAndUpdate(pos, left);
			Game.playSound(serverLevel, null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
			serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, left));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final boolean onClient) {
		return this.method_9651(level, pos, state);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_9651(final LevelReader level, final BlockPos pos, final BlockState state) {
		return this.canGrow(level, pos, state);
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state) {
		grow(state, level, pos);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AGE);
	}
}
