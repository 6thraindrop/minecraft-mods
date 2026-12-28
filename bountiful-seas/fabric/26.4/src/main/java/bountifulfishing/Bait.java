package bountifulfishing;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 낚싯대를 든 손의 반대 손에 들고 쓰는 미끼. */
public enum Bait {
	EARTHWORM("earthworm"), DOUGH("dough_bait"), CUT("cut_bait"), GLOW("glow_bait");

	/** 이 미끼를 좋아하는 물고기가 이만큼 더 잘 나온다. */
	public static final int BONUS = 4;

	public final Item item;

	Bait(final String id) {
		this.item = BountifulFishing.registerItem(BountifulFishing.id(id), Item::new, new Item.Properties());
	}

	public static @Nullable Bait of(final ItemStack stack) {
		for (Bait bait : values()) {
			if (stack.is(bait.item)) {
				return bait;
			}
		}
		return null;
	}

	/** {@code rod}를 든 손의 반대 손에 든 것. */
	public static ItemStack stackBeside(final Player player, final @Nullable ItemInstance rod) {
		return player.getMainHandItem() == rod ? player.getOffhandItem() : player.getMainHandItem();
	}
}
