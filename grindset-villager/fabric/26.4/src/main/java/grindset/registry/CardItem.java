package grindset.registry;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** 등록증. 등록소에 연결한 뒤 주민을 우클릭해 등록하거나 푼다. */
public class CardItem extends Item {
	/** 등록증을 썼을 때 일어난 일. 이름은 언어 파일의 열쇠로도 쓴다. */
	public enum Result {
		NOT_LINKED(false),
		REGISTRY_MISSING(false),
		TOO_FAR(false),
		WRONG_JOB(false),
		FULL(false),
		ADDED(true),
		REMOVED(true);

		public final boolean changed;

		Result(final boolean changed) {
			this.changed = changed;
		}

		private Component message(final Villager villager, final int members, final Object limit) {
			String key = "message.grindset_villager.card." + this.name().toLowerCase(java.util.Locale.ROOT);
			return Component.translatable(key, villager.getDisplayName(), members, limit);
		}
	}

	CardItem(final Item.Properties properties) {
		super(properties);
	}

	/** 등록증을 들고 블록을 누른 것이면 연결하고 참을 돌려준다. */
	public static boolean link(final ItemStack stack, final Level level, final BlockPos pos, final Player player, final Component name) {
		if (!stack.is(RegistryContent.CARD)) {
			return false;
		}

		if (!level.isClientSide()) {
			stack.set(RegistryContent.LINK, GlobalPos.of(level.dimension(), pos.immutable()));
			player.sendOverlayMessage(Component.translatable("message.grindset_villager.card.linked", name));
		}

		return true;
	}

	static InteractionResult useOn(final Player player, final InteractionHand hand, final Entity entity) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(RegistryContent.CARD) || !(entity instanceof Villager villager) || !villager.isAlive() || player.isSpectator()) {
			return InteractionResult.PASS;
		}

		if (villager.level() instanceof ServerLevel level) {
			GlobalPos link = stack.get(RegistryContent.LINK);
			Result result = toggle(level, link, villager);
			int members = link == null ? 0 : RegistryBook.get(level.getServer()).members(link).size();
			// 멀리 있는 등록소 때문에 그곳의 청크를 불러오지 않는다
			boolean visible = link != null && link.dimension() == level.dimension() && level.isLoaded(link.pos());
			Object limit = !visible ? "?" : level.getBlockState(link.pos()).getBlock() instanceof VillagerHome home ? home.limit() : RegistryBook.LIMIT;
			player.sendOverlayMessage(result.message(villager, members, limit));
			level.playSound(
				null, villager.blockPosition(), result.changed ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F
			);
		}

		return InteractionResult.SUCCESS;
	}

	/** 연결된 등록소에 이미 있는 주민은 등록을 풀고, 아니면 등록한다. */
	public static Result toggle(final ServerLevel level, final @Nullable GlobalPos link, final Villager villager) {
		if (link == null) {
			return Result.NOT_LINKED;
		}

		RegistryBook book = RegistryBook.get(level.getServer());
		if (link.equals(book.homeOf(villager.getUUID()))) {
			book.remove(villager.getUUID());
			return Result.REMOVED;
		}

		if (link.dimension() != level.dimension() || !SimpleLife.isNear(villager, link.pos())) {
			return Result.TOO_FAR;
		}

		if (!(level.getBlockState(link.pos()).getBlock() instanceof VillagerHome home)) {
			return Result.REGISTRY_MISSING;
		}

		if (!home.accepts(villager)) {
			return Result.WRONG_JOB;
		}

		return book.add(link, villager, home.limit()) ? Result.ADDED : Result.FULL;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack, final Item.TooltipContext context, final TooltipDisplay display, final Consumer<Component> builder, final TooltipFlag flag
	) {
		GlobalPos link = stack.get(RegistryContent.LINK);
		if (link == null) {
			builder.accept(Component.translatable("tooltip.grindset_villager.card.empty").withStyle(ChatFormatting.GRAY));
		} else {
			BlockPos pos = link.pos();
			builder.accept(Component.translatable("tooltip.grindset_villager.card.linked", pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GRAY));
			builder.accept(Component.translatable("tooltip.grindset_villager.card.use").withStyle(ChatFormatting.GRAY));
		}
	}
}
