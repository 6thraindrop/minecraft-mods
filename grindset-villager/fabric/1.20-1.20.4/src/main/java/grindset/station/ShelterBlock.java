package grindset.station;

import grindset.HomeBlock;
import grindset.registry.CardItem;
import grindset.registry.RegistryBook;
import grindset.registry.VillagerHome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

/** 등록한 주민을 직업이나 나이에 상관없이 쉬게만 하는 블록. */
public class ShelterBlock extends HomeBlock implements VillagerHome {
	public static final int LIMIT = 32;
	private static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	ShelterBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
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

	@Override
	public boolean accepts(final Villager villager) {
		return true;
	}

	@Override
	public int limit() {
		return LIMIT;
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
		if (CardItem.link(stack, level, pos, player, this.getName())) {
			return InteractionResult.SUCCESS;
		}

		return null;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level instanceof ServerLevel server) {
			int members = RegistryBook.get(server.getServer()).members(GlobalPos.of(level.dimension(), pos)).size();
			player.displayClientMessage(Component.translatable("gui.grindset_villager.station.members", this.getName(), members, LIMIT), true);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onGone(final ServerLevel level, final BlockPos pos) {
		RegistryBook.get(level.getServer()).removeAll(GlobalPos.of(level.dimension(), pos));
	}
}
