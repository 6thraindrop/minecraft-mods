package bountifulcrops.cooking;

import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 콩, 녹두, 보리, 무 씨앗, 메밀을 넣고 물을 주면 어두운 곳에서 싹이 자라는 시루. 집 안에서 기르므로 기후와 제철은 따지지 않는다. */
public class SproutPotBlock extends Block {
	/** 시루에 든 씨앗. 넣을 수 있는 아이템은 태그 {@code sprout_pot/<이름>}이 정한다. 다른 모드의 작물이라 없을 수도 있다. */
	public enum Seed implements StringRepresentable {
		NONE("none"),
		SOYBEAN("soybean"),
		MUNG_BEAN("mung_bean"),
		BARLEY("barley"),
		DAIKON("daikon"),
		BUCKWHEAT("buckwheat");

		private final String id;
		private final TagKey<Item> items;

		Seed(final String id) {
			this.id = id;
			this.items = TagKey.create(Registries.ITEM, BountifulCooking.id("sprout_pot/" + id));
		}

		static Optional<Seed> of(final ItemStack stack) {
			return Arrays.stream(values()).filter(seed -> seed != NONE && stack.is(seed.items)).findFirst();
		}

		@Override
		public String getSerializedName() {
			return this.id;
		}
	}

	public static final EnumProperty<Seed> SEED = EnumProperty.create("seed", Seed.class);
	/** 0은 마른 씨앗, 1과 2는 물을 준 뒤 자라는 중, 3은 다 자란 싹. */
	public static final IntegerProperty GROWTH = IntegerProperty.create("growth", 0, 3);
	public static final int DRY = 0;
	public static final int GROWN = 3;
	/** 무작위 틱 몇 번에 한 번꼴로 자라는지. 물을 준 뒤 다 자랄 때까지 평균 5분쯤 걸린다. */
	private static final int SLOWNESS = 2;
	/** 바닐라 버섯처럼 이 밝기까지만 자란다. */
	private static final int MAX_LIGHT = 12;
	private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0);

	SproutPotBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(SEED, Seed.NONE).setValue(GROWTH, DRY));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SEED, GROWTH);
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	public boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(GROWTH) != DRY && state.getValue(GROWTH) != GROWN;
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (level.getRawBrightness(pos, 0) <= MAX_LIGHT && random.nextInt(SLOWNESS) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(GROWTH, state.getValue(GROWTH) + 1));
		}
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
		if (state.getValue(SEED) == Seed.NONE) {
			Optional<Seed> seed = Seed.of(stack);
			if (seed.isPresent()) {
				if (!level.isClientSide()) {
					if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
					level.setBlockAndUpdate(pos, state.setValue(SEED, seed.get()));
					Game.playSound(level, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
				}
				return InteractionResult.SUCCESS;
			}
		} else if (state.getValue(GROWTH) == DRY) {
			boolean bottle = Game.isWaterBottle(stack);
			if (bottle || stack.is(Items.WATER_BUCKET)) {
				if (!level.isClientSide()) {
					player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(bottle ? Items.GLASS_BOTTLE : Items.BUCKET)));
					level.setBlockAndUpdate(pos, state.setValue(GROWTH, DRY + 1));
					Game.playSound(level, pos, bottle ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
				}
				return InteractionResult.SUCCESS;
			}
		}
		return null;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (state.getValue(GROWTH) != GROWN) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			LootParams params = new LootParams.Builder(serverLevel)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
				.withParameter(LootContextParams.BLOCK_STATE, state)
				.withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
				.withOptionalParameter(LootContextParams.THIS_ENTITY, player)
				.create(LootContextParamSets.BLOCK);
			Game.lootTable(serverLevel.getServer(), BountifulCooking.id("harvest/sprout_pot")).getRandomItems(params).forEach(stack -> popResource(level, pos, stack));
			level.setBlockAndUpdate(pos, this.defaultBlockState());
			Game.playSound(level, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}
}
