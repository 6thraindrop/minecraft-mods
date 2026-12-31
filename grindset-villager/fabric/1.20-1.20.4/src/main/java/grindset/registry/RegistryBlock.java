package grindset.registry;

import grindset.HomeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 한 직업의 주민을 모아 보는 블록. 명단은 {@link RegistryBook}에 있다. */
public class RegistryBlock extends HomeBlock implements VillagerHome {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public final Job job;

	RegistryBlock(final Job job, final BlockBehaviour.Properties properties) {
		super(properties);
		this.job = job;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public boolean accepts(final Villager villager) {
		return this.job.isJobOf(villager);
	}

	@Override
	public int limit() {
		return RegistryBook.LIMIT;
	}

	@Override
	public boolean restocks() {
		return true;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** 등록증을 들고 누르면 화면을 열지 않고 연결한다. */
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
		if (CardItem.link(stack, level, pos, player, this.getName())) {
			return InteractionResult.SUCCESS;
		}

		return null;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel) {
			player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new RegistryMenu(id, inventory, serverLevel, pos.immutable(), this.job), this.getName()));
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onGone(final ServerLevel level, final BlockPos pos) {
		RegistryBook.get(level.getServer()).removeAll(GlobalPos.of(level.dimension(), pos));
	}
}
