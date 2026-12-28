package bountifulfishing.test;

import bountifulfishing.Bait;
import bountifulfishing.BountifulFishing;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 미끼와 낚싯대. */
public class TackleTest {
	private static final List<Item> RODS = List.of(BountifulFishing.IRON_FISHING_ROD, BountifulFishing.DIAMOND_FISHING_ROD);

	private static Item fish(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	/** 실제 찌로 {@code times}번 낚고, 잡은 물고기의 수를 돌려준다. */
	private static int reel(final GameTestHelper test, final Player player, final ItemStack rod, final int times) {
		Vec3 water = Vec3.atCenterOf(test.absolutePos(CatchTest.WATER));
		player.setPos(water.add(0, 1, 0));
		for (int i = 0; i < times; i++) {
			FishingHook hook = new FishingHook(player, test.getLevel(), 0, 0);
			hook.setPos(water);
			try {
				Field nibble = FishingHook.class.getDeclaredField("nibble");
				nibble.setAccessible(true);
				nibble.setInt(hook, 10);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
			test.assertTrue(hook.retrieve(rod) == 1, rod + "로 낚이지 않았다");
		}
		int fish = 0;
		for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(water, 6, 6, 6))) {
			fish += entity.getItem().is(ItemTags.FISHES) ? entity.getItem().getCount() : 0;
			entity.discard();
		}
		return fish;
	}

	@GameTest(maxTicks = 100)
	public void onlyFishUseUpBait(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.RIVER);
		test.runAfterDelay(20, () -> {
			for (InteractionHand rodHand : InteractionHand.values()) {
				InteractionHand baitHand = rodHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
				Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
				ItemStack rod = new ItemStack(BountifulFishing.IRON_FISHING_ROD);
				player.setItemInHand(rodHand, rod);
				player.setItemInHand(baitHand, new ItemStack(Bait.DOUGH.item, 64));
				int fish = reel(test, player, rod, 60);
				int left = player.getItemInHand(baitHand).getCount();
				test.assertTrue(fish > 30 && fish < 60 && left == 64 - fish, rodHand + ": 물고기 " + fish + "마리에 남은 미끼 " + left);
			}

			Player creative = test.makeMockServerPlayer(GameType.CREATIVE);
			ItemStack rod = new ItemStack(Items.FISHING_ROD);
			creative.setItemInHand(InteractionHand.MAIN_HAND, rod);
			creative.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Bait.DOUGH.item, 5));
			reel(test, creative, rod, 20);
			test.assertTrue(creative.getOffhandItem().getCount() == 5, "크리에이티브에서는 미끼가 줄지 않아야 한다");

			// 미끼가 떨어져도, 미끼가 아닌 것을 들어도 낚인다
			Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, rod);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Bait.DOUGH.item, 1));
			test.assertTrue(reel(test, player, rod, 20) > 1 && player.getOffhandItem().isEmpty(), "미끼 1개를 쓰고도 계속 낚여야 한다");
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BREAD, 5));
			reel(test, player, rod, 20);
			test.assertTrue(player.getOffhandItem().getCount() == 5, "미끼가 아닌 것은 줄지 않아야 한다");
			test.succeed();
		});
	}

	/** 아이템을 써서 찌를 던지면 물에 남아 있고, 낚싯대를 내려놓으면 사라진다. */
	@GameTest(maxTicks = 100)
	public void betterRodsKeepTheirBobber(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.RIVER);
		Vec3 water = Vec3.atCenterOf(test.absolutePos(CatchTest.WATER));
		List<Player> players = RODS.stream().map(item -> {
			Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
			player.setPos(water.add(0, 1, 0));
			ItemStack rod = new ItemStack(item);
			player.setItemInHand(InteractionHand.MAIN_HAND, rod);
			rod.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
			test.assertTrue(player.fishing != null, item + "로 찌를 던지지 못했다");
			player.fishing.setPos(water);
			player.fishing.setDeltaMovement(Vec3.ZERO);
			return player;
		}).toList();
		test.runAfterDelay(20, () -> {
			for (Player player : players) {
				test.assertTrue(player.fishing != null && !player.fishing.isRemoved(), player.getMainHandItem() + "의 찌가 사라졌다");
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			}
		});
		test.runAfterDelay(25, () -> {
			for (Player player : players) {
				test.assertTrue(player.fishing == null, "낚싯대를 내려놓으면 찌가 사라져야 한다");
			}
			test.succeed();
		});
	}

	@GameTest
	public void rodsTakeFishingEnchantments(final GameTestHelper test) {
		var enchantments = test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		for (Item rod : RODS) {
			for (ResourceKey<Enchantment> key : List.of(Enchantments.LUCK_OF_THE_SEA, Enchantments.LURE, Enchantments.UNBREAKING, Enchantments.MENDING)) {
				test.assertTrue(enchantments.getOrThrow(key).value().canEnchant(new ItemStack(rod)), rod + "에 " + key.identifier() + "을 붙일 수 없다");
			}
		}
		test.assertTrue(new ItemStack(RODS.get(0)).getMaxDamage() == 128 && new ItemStack(RODS.get(1)).getMaxDamage() == 256, "내구도가 다르다");
		test.assertTrue(new ItemStack(RODS.get(0)).isValidRepairItem(new ItemStack(Items.IRON_INGOT)), "철로 고칠 수 없다");
		test.succeed();
	}

	private static void crafts(final GameTestHelper test, final Item result, final int count, final int width, final Item... grid) {
		CraftingInput input = CraftingInput.of(width, grid.length / width, Arrays.stream(grid).map(ItemStack::new).toList());
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		test.assertTrue(made.is(result) && made.getCount() == count, result + " " + count + "개가 나와야 하는데 " + made);
	}

	@GameTest
	public void recipes(final GameTestHelper test) {
		Item cut = Bait.CUT.item;
		crafts(test, Bait.DOUGH.item, 4, 1, Items.WHEAT);
		crafts(test, cut, 4, 1, fish("loach"));
		crafts(test, cut, 4, 1, fish("olm"));
		crafts(test, Bait.GLOW.item, 4, 3, cut, cut, cut, cut, Items.GLOW_INK_SAC, Items.AIR);
		// 큰 물고기로는 미끼를 만들지 않는다
		crafts(test, Items.AIR, 0, 1, fish("tuna"));
		for (int i = 0; i < RODS.size(); i++) {
			Item ingot = List.of(Items.IRON_INGOT, Items.DIAMOND).get(i);
			crafts(test, RODS.get(i), 1, 3, Items.AIR, Items.AIR, ingot, Items.AIR, ingot, Items.STRING, Items.STICK, Items.AIR, Items.STRING);
		}
		crafts(test, Items.FISHING_ROD, 1, 3, Items.AIR, Items.AIR, Items.STICK, Items.AIR, Items.STICK, Items.STRING, Items.STICK, Items.AIR, Items.STRING);
		test.succeed();
	}

	private static double worms(final GameTestHelper test, final Block block, final Item tool, final int times) {
		BlockPos pos = test.absolutePos(BlockPos.ZERO);
		int worms = 0;
		for (int i = 0; i < times; i++) {
			List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), test.getLevel(), pos, null, null, new ItemStack(tool));
			test.assertTrue(drops.stream().anyMatch(stack -> stack.is(Items.DIRT)), "흙은 그대로 나와야 한다: " + drops);
			worms += drops.stream().filter(stack -> stack.is(Bait.EARTHWORM.item)).mapToInt(ItemStack::getCount).sum();
		}
		return worms / (double)times;
	}

	@GameTest
	public void shovelsDigUpEarthworms(final GameTestHelper test) {
		for (Block block : List.of(Blocks.DIRT, Blocks.GRASS_BLOCK)) {
			double chance = worms(test, block, Items.WOODEN_SHOVEL, 20000);
			test.assertTrue(Math.abs(chance - 0.05) < 0.008, block + "에서 지렁이가 나올 확률이 " + chance);
			test.assertTrue(worms(test, block, Items.AIR, 2000) == 0, "맨손으로는 지렁이가 나오지 않아야 한다");
		}
		test.succeed();
	}
}
