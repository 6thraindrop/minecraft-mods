package coppercircuits.radio;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 놓을 수 없는 자리에서는 어디에 쌓는지 알려 준다. */
public class AntennaItem extends BlockItem {
	public AntennaItem(final Block block, final Item.Properties properties) {
		super(block, properties);
	}

	@Override
	protected boolean canPlace(final BlockPlaceContext context, final BlockState state) {
		if (!state.canSurvive(context.getLevel(), context.getClickedPos()) && context.getPlayer() instanceof ServerPlayer player) {
			player.sendOverlayMessage(Component.translatable("message.useful_copper_easy_redstone.antenna_place"));
		}

		return super.canPlace(context, state);
	}
}
