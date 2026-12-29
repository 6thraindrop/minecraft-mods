package bountifulcrops.irrigation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** 비나 펌프, 양동이로 물을 모아 두는 탱크. 옆에 붙은 펌프가 모은 물을 쓴다. 안의 물은 얼지 않는다. */
public class WaterTankBlock extends BaseEntityBlock implements WaterPart {
	private static final int LEVELS = 8;
	/** 창에 보이는 물의 높이. 조금이라도 있으면 1이다. */
	public static final IntegerProperty LEVEL = IntegerProperty.create("water", 0, LEVELS);

	WaterTankBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(LEVEL, 0));
	}

	/** 1.20.3부터 모든 블록에 있어야 하는 codec(). 1.20.1에는 없어서 게임 안의 이름으로 적는다. */
	protected MapCodec<WaterTankBlock> method_53969() {
		return MapCodec.unit(this);
	}

	static int levelOf(final int water) {
		return water == 0 ? 0 : Math.max(1, water * LEVELS / WaterTankBlockEntity.CAPACITY);
	}

	@Override
	public boolean joins(final BlockState state, final Direction side) {
		return true;
	}

	@Override
	public InteractionResult use(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit
	) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.WATER_BUCKET)) {
			return this.useBucket(stack, level, pos, player, hand, 1, Items.BUCKET, SoundEvents.BUCKET_EMPTY);
		}
		if (stack.is(Items.BUCKET)) {
			return this.useBucket(stack, level, pos, player, hand, -1, Items.WATER_BUCKET, SoundEvents.BUCKET_FILL);
		}
		return super.use(state, level, pos, player, hand, hit);
	}

	/** 가득 찼거나 비어 있으면 아무 일도 없다. 양동이의 물이 탱크 옆에 쏟아지지도 않는다. */
	private InteractionResult useBucket(
		final ItemStack stack, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final int amount, final Item after, final SoundEvent sound
	) {
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof WaterTankBlockEntity tank) {
			if (tank.add(serverLevel, amount) == 0) {
				return InteractionResult.CONSUME;
			}
			player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(after)));
			level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.gameEvent(player, amount > 0 ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, pos);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	/** 비교기에는 물이 조금이라도 있으면 1, 가득 차면 15가 나온다. */
	@Override
	public int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos) {
		int water = level.getBlockEntity(pos) instanceof WaterTankBlockEntity tank ? tank.water() : 0;
		return water == 0 ? 0 : 1 + water * 14 / WaterTankBlockEntity.CAPACITY;
	}

	/** 이 버전까지는 블록 엔티티가 있는 블록을 따로 말하지 않으면 그리지 않는다. */
	@Override
	public RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new WaterTankBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide()
			? null
			: createTickerHelper(type, BountifulIrrigation.TANK_ENTITY, (world, pos, current, tank) -> tank.tick((ServerLevel)world));
	}

	/** 부수면 남은 탱크가 담을 수 있는 만큼 물을 넘겨받는다. */
	@Override
	public void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState newState, final boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof WaterTankBlockEntity tank) {
			tank.giveWaterAway(serverLevel);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LEVEL);
	}
}
