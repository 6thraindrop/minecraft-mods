package bountifulcrops.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 바닷물을 밝은 곳에서 말려 소금을 얻는 염전. 옆에 물이 있으면 저절로 다시 찬다. */
public class SaltPanBlock extends Block {
	/** 0은 빈 것, 1부터 3까지는 마르는 바닷물, 4는 소금. */
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
	static final int EMPTY = 0;
	static final int FILLED = 1;
	static final int SALT = 4;
	/** 바다와 바닷가. */
	private static final TagKey<Biome> SEASIDE = TagKey.create(Registries.BIOME, BountifulCooking.id("seaside"));
	/** 바다나 바닷가에서 이만큼 떨어진 곳까지 바닷물을 얻을 수 있다. */
	static final int SEA_DISTANCE = 16;
	/** 바이옴은 네 칸마다 정해진다. */
	private static final int BIOME_SIZE = 4;
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
	/** 한 단계 마르는 데 걸리는 랜덤 틱의 평균. 세 단계를 지나 소금이 되기까지 10분쯤이다. */
	private static final int SLOWNESS = 3;
	/** 바닐라 작물처럼 이 밝기부터 마른다. 햇빛이든 횃불 빛이든 된다. */
	private static final int MIN_LIGHT = 9;

	SaltPanBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, EMPTY));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE);
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		int stage = state.getValue(STAGE);
		if (stage == EMPTY) {
			if (touchesWater(level, pos) && isNearSea(level, pos)) {
				level.setBlockAndUpdate(pos, state.setValue(STAGE, FILLED));
			}
		} else if (level.isRainingAt(pos.above())) {
			// 비를 맞으면 다시 묽어진다
			if (stage > FILLED) {
				level.setBlockAndUpdate(pos, state.setValue(STAGE, FILLED));
			}
		} else if (stage < SALT && level.getMaxLocalRawBrightness(pos.above()) >= MIN_LIGHT && random.nextInt(SLOWNESS) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(STAGE, stage + 1));
		}
	}

	static boolean isNearSea(final Level level, final BlockPos pos) {
		for (int x = -SEA_DISTANCE; x <= SEA_DISTANCE; x += BIOME_SIZE) {
			for (int z = -SEA_DISTANCE; z <= SEA_DISTANCE; z += BIOME_SIZE) {
				if (x * x + z * z <= SEA_DISTANCE * SEA_DISTANCE && level.getBiome(pos.offset(x, 0, z)).is(SEASIDE)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean touchesWater(final Level level, final BlockPos pos) {
		return Direction.Plane.HORIZONTAL.stream().map(pos::relative).map(level::getFluidState).anyMatch(fluid -> fluid.is(FluidTags.WATER) && fluid.isSource());
	}

	@Override
	public InteractionResult use(final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit) {
		InteractionResult result = this.useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
		if (result != null) {
			return result;
		}
		return hand == InteractionHand.MAIN_HAND ? this.useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
	}

	/** 손에 든 것으로 눌렀을 때. 빈손으로 누른 것으로 볼 때는 null이다. */
	private @Nullable InteractionResult useItemOn(
		final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit
	) {
		if (!stack.is(Items.WATER_BUCKET) || state.getValue(STAGE) != EMPTY) {
			return null;
		}
		if (!level.isClientSide()) {
			if (isNearSea(level, pos)) {
				player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
				level.setBlockAndUpdate(pos, state.setValue(STAGE, FILLED));
				Game.playSound(level, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
			} else {
				player.displayClientMessage(Component.translatable("message." + BountifulCooking.ID + ".fresh_water"), true);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (state.getValue(STAGE) != SALT) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			popResource(level, pos, new ItemStack(BountifulCooking.ingredient("salt"), 1 + level.getRandom().nextInt(3)));
			level.setBlockAndUpdate(pos, state.setValue(STAGE, EMPTY));
			Game.playSound(level, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
