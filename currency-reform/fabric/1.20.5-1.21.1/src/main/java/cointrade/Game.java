package cointrade;

import cointrade.mixin.EntityAccessor;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/** 마인크래프트 버전마다 부르는 방법이 다른 것. 더 옛 버전의 폴더에는 이 클래스가 따로 있다. */
public final class Game {
	/** 상자에 동전이 들어 있을 확률. */
	private static final float CHEST_CHANCE = 0.4F;

	private Game() {
	}

	/** 상자에 동전을 더한다. 동화가 대부분이고 은화가 드물게 나온다. */
	static void addCoins(final LootTable.Builder table) {
		table.withPool(LootPool.lootPool()
			.when(LootItemRandomChanceCondition.randomChance(CHEST_CHANCE))
			.add(LootItem.lootTableItem(Coin.COPPER.item()).setWeight(5).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 12))))
			.add(LootItem.lootTableItem(Coin.SILVER.item()).setWeight(1).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
	}

	/** 상자의 내용을 정할 때마다 부른다. */
	static void onLoot(final BiConsumer<ResourceKey<LootTable>, LootTable.Builder> change) {
		LootTableEvents.MODIFY.register((key, table, source) -> change.accept(key, table));
	}

	static Item.Properties named(final Item.Properties properties, final ResourceKey<Item> key) {
		return properties;
	}

	/** 화면에 보이지 않는 칸을 플레이어에게 알려 준다. */
	static void sendSlot(final ServerPlayer player, final int slot) {
		player.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot, player.getInventory().getItem(slot)));
	}

	/** 가방에 들어가지 않은 것을 발밑에 떨어뜨린다. */
	static void drop(final Player player, final ItemStack stack) {
		player.drop(stack, false);
	}

	public static Level level(final Entity entity) {
		return ((EntityAccessor)entity).coinTrade$level();
	}

	/** 갑옷과 다른 손을 뺀 가방의 칸. */
	static NonNullList<ItemStack> bag(final Inventory inventory) {
		return inventory.items;
	}

	static int tradeLevel(final Villager villager) {
		return villager.getVillagerData().getLevel();
	}

	static boolean hasJob(final Villager villager) {
		var profession = villager.getVillagerData().getProfession();
		return profession != VillagerProfession.NONE && profession != VillagerProfession.NITWIT;
	}

	/** 거래가 물건의 종류만 따지고 내용물은 따지지 않는지. */
	public static boolean isPlain(final ItemCost cost) {
		return cost.components().equals(DataComponentPredicate.EMPTY);
	}
}
