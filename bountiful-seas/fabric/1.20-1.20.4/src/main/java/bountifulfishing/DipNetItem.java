package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** 손이 닿는 물을 우클릭해 떠 올리는 뜰채. 미끼가 필요 없고, 떼로 다니는 것만 잡힌다. */
public class DipNetItem extends ToolItem {
	public static final int COOLDOWN = 2 * 20;
	public static final float CHANCE = 0.15F;
	public static final int MOST = 3;

	DipNetItem(final Item.Properties properties) {
		super(Items.STRING, properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		BlockPos pos = hit.getBlockPos();
		if (hit.getType() == HitResult.Type.MISS || !level.getFluidState(pos).is(FluidTags.WATER)) {
			return new InteractionResultHolder<>(InteractionResult.PASS, player.getItemInHand(hand));
		}
		ItemStack net = player.getItemInHand(hand);
		Game.playSound(level, player, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.3F, 1.2F + level.getRandom().nextFloat() * 0.4F);
		Game.rest(player, net, COOLDOWN);
		player.awardStat(Stats.ITEM_USED.get(this));
		if (level instanceof ServerLevel serverLevel) {
			if (level.getRandom().nextFloat() < CHANCE && Shoal.livesAt(serverLevel, pos)) {
				ItemStack caught = Shoal.haul(serverLevel, pos, 1, MOST);
				if (!player.addItem(caught)) {
					player.drop(caught, false);
				}
			}
			Game.wear(net, player, hand);
		}
		return new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand));
	}
}
