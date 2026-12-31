package cointrade;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** 아이템에 붙은 정보. */
public final class Stacks {
	/** 거래에 적을 수 있는 가장 큰 개수. */
	public static final int MOST = 99;
	/** 지갑에 든 돈. 동화 개수로 센다. */
	private static final String BALANCE = "balance";
	/** 게임이 보통 물건에 붙이는 정보. 다른 것이 붙어 있으면 특별한 물건이다. */
	private static final Set<String> USUAL = Set.of(
		"Damage", "RepairCost", "Unbreakable", "HideFlags", "Enchantments", "StoredEnchantments", "Potion", "CustomPotionEffects", "CustomPotionColor",
		"display", "Effects", "effects", "map", "Decorations", "Charged", "ChargedProjectiles", "Trim", "BlockEntityTag", "BlockStateTag", "EntityTag",
		"Fireworks", "Explosion", "SkullOwner", "instrument", "title", "author", "pages", "generation", "resolved"
	);

	private Stacks() {
	}

	static void init() {
	}

	static long balance(final ItemStack wallet) {
		CompoundTag tag = wallet.is(CoinVillageTrade.WALLET) ? wallet.getTag() : null;
		return tag == null ? 0 : tag.getLong(BALANCE);
	}

	static void setBalance(final ItemStack wallet, final long money) {
		wallet.getOrCreateTag().putLong(BALANCE, money);
	}

	/** 아무 정보도 붙지 않은 보통 아이템인지. 닳는 물건은 새것에도 닳은 정도가 적혀 있다. */
	static boolean isUntouched(final ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null || tag.isEmpty() || tag.size() == 1 && tag.contains(ItemStack.TAG_DAMAGE) && stack.getDamageValue() == 0;
	}

	/** 이름이나 능력을 따로 붙인 특별한 물건은 보통 아이템의 가치로 세지 않는다. */
	public static boolean isSpecial(final ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag == null) {
			return false;
		}

		CompoundTag display = tag.getCompound(ItemStack.TAG_DISPLAY);
		return !USUAL.containsAll(tag.getAllKeys()) || display.contains(ItemStack.TAG_DISPLAY_NAME, Tag.TAG_STRING) || display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST);
	}
}
