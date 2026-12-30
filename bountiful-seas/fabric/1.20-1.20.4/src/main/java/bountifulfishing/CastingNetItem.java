package bountifulfishing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 멀리 던지는 그물. 던지면 펼쳐져 날아가고, 거두어들일 때까지 다시 던질 수 없다. */
public class CastingNetItem extends ToolItem {
	public static final int COOLDOWN = 10 * 20;
	private static final float POWER = 0.9F;

	CastingNetItem(final Item.Properties properties) {
		super(Items.STRING, properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack net = player.getItemInHand(hand);
		Game.playSound(level, player, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
		if (level instanceof ServerLevel serverLevel) {
			ThrownNet thrown = new ThrownNet(serverLevel, player, Game.openNet(this));
			thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, POWER, 1);
			serverLevel.addFreshEntity(thrown);
		}
		// 마지막으로 던져 닳아 없어져도 다른 그물을 바로 던지지 못하게, 닳기 전에 건다
		Game.rest(player, net, COOLDOWN);
		Game.wear(net, player, hand);
		player.awardStat(Stats.ITEM_USED.get(this));
		return new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand));
	}
}
