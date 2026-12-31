package cointrade;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** 동전을 한 칸에 모으는 지갑. 우클릭하면 동전을 꺼내는 화면이 열린다. */
class WalletItem extends Item {
	WalletItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
		if (!level.isClientSide()) {
			Component title = player.getItemInHand(hand).getHoverName();
			player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new WalletMenu(id, inventory), title));
		}

		return new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand));
	}

	/** 지갑을 들고 동전을 누르면 넣는다. */
	@Override
	public boolean overrideStackedOnOther(final ItemStack self, final Slot slot, final ClickAction clickAction, final Player player) {
		if (clickAction != ClickAction.PRIMARY || !slot.allowModification(player) || !Purse.depositInto(self, slot.getItem())) {
			return false;
		}

		slot.set(ItemStack.EMPTY);
		playSound(player);
		return true;
	}

	/** 동전을 들고 지갑을 누르면 넣는다. */
	@Override
	public boolean overrideOtherStackedOnMe(
		final ItemStack self, final ItemStack other, final Slot slot, final ClickAction clickAction, final Player player, final SlotAccess carriedItem
	) {
		if (clickAction != ClickAction.PRIMARY || !slot.allowModification(player) || !Purse.depositInto(self, other)) {
			return false;
		}

		slot.setChanged();
		playSound(player);
		return true;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final @Nullable Level level, final List<Component> lines, final TooltipFlag flag
	) {
		Consumer<Component> builder = lines::add;
		builder.accept(describe(Purse.balance(stack)).copy().withStyle(ChatFormatting.GRAY));
	}

	private static Component describe(final long money) {
		return Component.translatable(
			"tooltip.currency_reform.balance", Coin.GOLD.countIn(money), Coin.SILVER.countIn(money), Coin.COPPER.countIn(money)
		);
	}

	private static void playSound(final Player player) {
		player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.2F);
	}
}
