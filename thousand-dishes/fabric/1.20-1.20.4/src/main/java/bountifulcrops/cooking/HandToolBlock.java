package bountifulcrops.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 화면 없이 재료를 올려 손으로 쓰는 도마와 프라이팬. */
public class HandToolBlock extends KitchenBlock {
	HandToolBlock(final Tool tool, final double width, final double height, final BlockBehaviour.Properties properties) {
		super(tool, width, height, properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new HandToolBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || this.tool() != Tool.FRYING_PAN
			? null
			: createTickerHelper(type, BountifulCooking.HAND_TOOL_ENTITY, (world, pos, current, pan) -> pan.tick((ServerLevel)world));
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
		if (!(level.getBlockEntity(pos) instanceof HandToolBlockEntity entity)) {
			return null;
		}
		if (this.tool() == Tool.CUTTING_BOARD && stack.is(BountifulCooking.KNIVES)) {
			if (entity.isEmpty()) {
				return InteractionResult.PASS;
			}
			if (level instanceof ServerLevel serverLevel && entity.cut(serverLevel)) {
				Game.wear(stack, player, hand);
			}
			return InteractionResult.SUCCESS;
		}
		if (entity.isDone() || !stack.is(BountifulCooking.INGREDIENTS)) {
			return null;
		}
		// 올릴 수 없을 때도 호박 같은 재료가 옆에 놓이지 않게 한다
		if (!entity.canAdd(stack)) {
			return InteractionResult.CONSUME;
		}
		if (!level.isClientSide()) {
			entity.add(stack.copyWithCount(1));
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			Game.playSound(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof HandToolBlockEntity entity) || entity.isEmpty()) {
			return InteractionResult.PASS;
		}
		// 다른 블록을 놓으려는 것일 수 있으므로, 다 된 요리를 꺼낼 때가 아니면 빈손이어야 한다
		if (!player.getMainHandItem().isEmpty() && !entity.isDone()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			if (this.tool() == Tool.FRYING_PAN && !entity.isDone() && !player.isSecondaryUseActive()) {
				entity.startFrying();
			} else if (player.isSecondaryUseActive() || !entity.knead(serverLevel)) {
				ItemStack taken = entity.takeOne(serverLevel);
				if (!taken.isEmpty()) {
					player.getInventory().placeItemBackInInventory(taken);
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(LIT)) {
			double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
			double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
			level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.25, z, 0.0, 0.01, 0.0);
			if (random.nextInt(8) == 0) {
				level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.4F, false);
			}
		}
	}
}
