package cointrade;

import com.mojang.serialization.Codec;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 아이템에 붙은 정보. 1.20.4까지는 NBT라서 따로 있다. */
public final class Stacks {
	/** 거래에 적을 수 있는 가장 큰 개수. 넘으면 그 주민의 거래 목록을 저장할 수 없다. */
	public static final int MOST = Item.ABSOLUTE_MAX_STACK_SIZE;
	/** 지갑에 든 돈. 동화 개수로 센다. */
	private static final DataComponentType<Long> BALANCE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		CoinVillageTrade.id("balance"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);
	/** 이름이나 능력을 따로 붙인 특별한 물건은 보통 아이템의 가치로 세지 않는다. */
	private static final Set<DataComponentType<?>> SPECIAL = Set.of(
		DataComponents.CUSTOM_NAME, DataComponents.ITEM_NAME, DataComponents.LORE, DataComponents.CUSTOM_DATA,
		DataComponents.CUSTOM_MODEL_DATA, DataComponents.ITEM_MODEL, DataComponents.ATTRIBUTE_MODIFIERS
	);

	private Stacks() {
	}

	static void init() {
	}

	static long balance(final ItemStack wallet) {
		return wallet.getOrDefault(BALANCE, 0L);
	}

	static void setBalance(final ItemStack wallet, final long money) {
		wallet.set(BALANCE, money);
	}

	/** 아무 정보도 붙지 않은 보통 아이템인지. */
	static boolean isUntouched(final ItemStack stack) {
		return stack.getComponentsPatch().isEmpty();
	}

	public static boolean isSpecial(final ItemStack stack) {
		return SPECIAL.stream().anyMatch(type -> stack.getComponentsPatch().get(type) != null);
	}
}
