package grindset.test;

import com.mojang.authlib.GameProfile;
import grindset.money.Money;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;

/** 시험이 함께 쓰는 도우미. 돈은 에메랄드 개수로 적으므로 동전 모드를 함께 켜도 같은 시험이 돈다. */
final class TestKit {
	private static final BlockPos SPOT = new BlockPos(2, 2, 2);
	static final boolean COINS = FabricLoader.getInstance().isModLoaded("currency_reform");

	/** 엔티티의 종류를 모아 둔 클래스가 26.2에서 바뀌어서 이름으로 찾는다. */
	static final EntityType<Villager> VILLAGER = type("villager");
	static final EntityType<Zombie> ZOMBIE = type("zombie");
	static final EntityType<Husk> HUSK = type("husk");
	static final EntityType<Boat> OAK_BOAT = type("oak_boat");

	private TestKit() {
	}

	@SuppressWarnings("unchecked")
	private static <T extends Entity> EntityType<T> type(final String name) {
		return (EntityType<T>)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
	}

	/** 에메랄드 {@code count}개나 같은 개수의 은화. */
	static ItemStack cash(final int count) {
		return Money.get().payout().stack(count);
	}

	/** 에메랄드 {@code count}개의 금액. */
	static long worth(final long count) {
		return count * Money.get().perEmerald();
	}

	/** 동전 모드가 시험에 적은 값을 바꾸지 않게 한다. */
	static void plainPrices(final GameTestHelper test) {
		if (COINS) {
			var server = test.getLevel().getServer();
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "gamerule currency_reform:balanced_trades false");
		}
	}

	static long money(final Inventory inventory) {
		return Money.get().total(inventory);
	}

	/** 블록을 만들 때 드는 비싼 재료. */
	static Item gold() {
		return COINS ? BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("currency_reform", "gold_coin")) : Items.EMERALD_BLOCK;
	}

	static Item silver() {
		return cash(1).getItem();
	}

	static ServerPlayer player(final GameTestHelper test) {
		return player(test, GameType.SURVIVAL);
	}

	static ServerPlayer player(final GameTestHelper test, final GameType mode) {
		var server = test.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, test.getLevel(), new GameProfile(UUID.randomUUID(), "test-player"), ClientInformation.createDefault());
		// 보내는 패킷을 받아 두기만 하는 연결
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(player.getGameProfile(), false);
		player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player, cookie);
		player.setGameMode(mode);
		player.setPos(test.absoluteVec(Vec3.atCenterOf(SPOT)));
		return player;
	}

	static void profession(final GameTestHelper test, final Villager villager, final ResourceKey<VillagerProfession> profession) {
		villager.setVillagerData(villager.getVillagerData().withProfession(test.getLevel().registryAccess(), profession));
	}

	static ItemStack craft(final GameTestHelper test, final ItemLike... items) {
		List<ItemStack> grid = new java.util.ArrayList<>(Arrays.stream(items).map(ItemStack::new).toList());
		while (grid.size() < 9) {
			grid.add(ItemStack.EMPTY);
		}

		CraftingInput input = CraftingInput.of(3, 3, grid);
		return test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel())
			.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	static void fill(final Inventory inventory, final Item item) {
		for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
			if (inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, new ItemStack(item, 64));
			}
		}
	}

	static int count(final Inventory inventory, final Item item) {
		return inventory.countItem(item);
	}

	static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
