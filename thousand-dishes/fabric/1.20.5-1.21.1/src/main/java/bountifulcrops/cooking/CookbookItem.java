package bountifulcrops.cooking;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 우클릭하면 요리 목록이 나오는 책. */
public class CookbookItem extends Item {
	/** 화면은 클라이언트에만 있으므로 클라이언트가 켜질 때 채운다. */
	public static Runnable openScreen = () -> {
	};

	CookbookItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) {
			openScreen.run();
		}
		return new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand));
	}
}
