package bountifulcrops.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 기후가 맞고 겨울이 아닐 때만 자라는 과일나무 묘목. 1.20.3에서 바닐라 묘목을 만드는 방법이 바뀌어서, 두 쪽에서 다 되도록 묘목이 하는 일을 직접 한다. */
public class ClimateSaplingBlock extends BushBlock implements BonemealableBlock {
	private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 12.0, 14.0);
	private static final int GROWTH_CHANCE = 7;
	private static final float BONE_MEAL_CHANCE = 0.45F;
	private final GrowingNeeds needs;
	private final ResourceKey<ConfiguredFeature<?, ?>> tree;

	public ClimateSaplingBlock(final GrowingNeeds needs, final ResourceKey<ConfiguredFeature<?, ?>> tree, final BlockBehaviour.Properties properties) {
		super(properties);
		this.needs = needs;
		this.tree = tree;
		this.registerDefaultState(this.stateDefinition.any().setValue(BlockStateProperties.STAGE, 0));
	}

	/** 1.20.3부터 모든 블록에 있어야 하는 codec(). 1.20.1에는 없어서 게임 안의 이름으로 적는다. */
	protected MapCodec<ClimateSaplingBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return super.mayPlaceOn(state, level, pos) || this.needs.climates().stream().anyMatch(climate -> climate.growsOnSand(state));
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (Growing.canGrow(level, pos, this.needs) && level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(GROWTH_CHANCE) == 0) {
			this.performBonemeal(level, random, pos, state);
		}
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final boolean onClient) {
		return this.method_9651(level, pos, state);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_9651(final LevelReader level, final BlockPos pos, final BlockState state) {
		return Growing.canGrow(level, pos, this.needs);
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state) {
		return random.nextFloat() < BONE_MEAL_CHANCE;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state) {
		if (state.getValue(BlockStateProperties.STAGE) == 0) {
			level.setBlock(pos, state.cycle(BlockStateProperties.STAGE), 4);
			return;
		}
		ConfiguredFeature<?, ?> grown = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(this.tree);
		BlockState empty = level.getFluidState(pos).createLegacyBlock();
		level.setBlock(pos, empty, 4);
		if (!grown.place(level, level.getChunkSource().getGenerator(), random, pos)) {
			level.setBlock(pos, state, 4);
		} else if (level.getBlockState(pos) == empty) {
			level.sendBlockUpdated(pos, state, empty, 2);
		}
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.STAGE);
	}
}
