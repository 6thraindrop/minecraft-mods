package bountifulfishing;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** 수면을 우클릭해 띄우는 것. 이미 띄운 것의 옆면을 누르면 이어 붙인다. */
class FloatingBlockItem extends BlockItem {
	FloatingBlockItem(final Block block, final Item.Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		// 물 너머의 바닥을 눌렀으면 use에서 수면을 다시 찾는다
		return context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof FloatingBlock ? super.useOn(context) : InteractionResult.PASS;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		return new InteractionResultHolder<>(hit.getType() == HitResult.Type.MISS ? InteractionResult.PASS : super.useOn(new UseOnContext(player, hand, hit)), player.getItemInHand(hand));
	}
}
