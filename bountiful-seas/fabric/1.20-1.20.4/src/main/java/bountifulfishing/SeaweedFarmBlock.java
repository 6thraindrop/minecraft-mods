package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 수면에 뜬 빈 밧줄이나 발. 맞는 해초를 들고 우클릭하면 어린 싹이 붙는다. */
public class SeaweedFarmBlock extends FloatingBlock {
	private static final VoxelShape NET = Block.box(0, 12, 0, 16, 16, 16);
	private static final VoxelShape ROPE_X = Block.box(0, 11, 5, 16, 16, 11);
	private static final VoxelShape ROPE_Z = Block.box(5, 11, 0, 11, 16, 16);

	protected final SeaweedFarm farm;

	SeaweedFarmBlock(final SeaweedFarm farm, final BlockBehaviour.Properties properties) {
		super(properties);
		this.farm = farm;
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.farm == SeaweedFarm.NET ? NET : state.getValue(AXIS) == Direction.Axis.X ? ROPE_X : ROPE_Z;
	}

	/** 이 해초를 붙였을 때의 블록. 붙일 수 없으면 null이다. */
	protected @Nullable Block cropFrom(final ItemStack stack) {
		return this.farm.crops().get(stack.getItem());
	}

	@Override
	public InteractionResult use(final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hitResult) {
		ItemStack itemStack = player.getItemInHand(hand);
		Block crop = this.cropFrom(itemStack);
		if (crop == null) {
			return super.use(state, level, pos, player, hand, hitResult);
		}
		if (!level.isClientSide()) {
			BlockState planted = crop.defaultBlockState().setValue(AXIS, state.getValue(AXIS));
			level.setBlockAndUpdate(pos, planted);
			Game.playSound(level, null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, planted));
			if (!player.getAbilities().instabuild) {
				itemStack.shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
