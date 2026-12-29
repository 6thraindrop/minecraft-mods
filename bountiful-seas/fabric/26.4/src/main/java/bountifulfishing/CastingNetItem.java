package bountifulfishing;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 멀리 던지는 그물. 던지면 펼쳐져 날아가고, 거두어들일 때까지 다시 던질 수 없다. */
public class CastingNetItem extends Item {
	public static final int COOLDOWN = 10 * 20;
	private static final float POWER = 0.9F;

	CastingNetItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack net = player.getItemInHand(hand);
		level.playSound(player, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
		if (level instanceof ServerLevel serverLevel) {
			ItemStack open = new ItemStack(this);
			open.set(DataComponents.ITEM_MODEL, BountifulFishing.id("casting_net_open"));
			Projectile.spawnProjectileFromRotation(ThrownNet::new, serverLevel, open, player, 0, POWER, 1);
		}
		// 마지막으로 던져 닳아 없어져도 다른 그물을 바로 던지지 못하게, 닳기 전에 건다
		player.getCooldowns().addCooldown(net, COOLDOWN);
		net.hurtAndBreak(1, player, hand);
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}
}
