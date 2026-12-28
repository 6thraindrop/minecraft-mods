package bountifulfishing.test;

import bountifulfishing.Fish;
import bountifulfishing.Terrain;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 물속 바닥을 삽으로 캐서 얻는 해산물. */
public class DigTest {
	private static final BlockPos FLOOR = CatchTest.WATER.below();
	private static final int TIMES = 20000;
	private static final Set<Item> SHELLFISH = Fish.ALL.stream().filter(fish -> fish.method() == Fish.Method.DIG).map(Fish::item).collect(Collectors.toSet());

	/** {@code block}을 {@code times}번 캐서 나온 해산물을 센다. */
	private static Map<String, Integer> dig(final GameTestHelper test, final Block block, final Item tool, final int times) {
		BlockPos pos = test.absolutePos(FLOOR);
		Map<String, Integer> found = new HashMap<>();
		for (int i = 0; i < times; i++) {
			List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), test.getLevel(), pos, null, null, new ItemStack(tool));
			List<ItemStack> shellfish = drops.stream().filter(stack -> SHELLFISH.contains(stack.getItem())).toList();
			test.assertTrue(shellfish.size() <= 1 && drops.size() > shellfish.size(), "원래 나오던 것에 하나까지만 더해져야 한다: " + drops);
			shellfish.forEach(stack -> found.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Integer::sum));
		}
		return found;
	}

	private static void finds(final GameTestHelper test, final ResourceKey<Biome> biome, final Map<String, Integer> weights) {
		CatchTest.pond(test, biome);
		test.runAfterDelay(20, () -> {
			Map<String, Integer> found = dig(test, Blocks.SAND, Items.WOODEN_SHOVEL, TIMES);
			test.assertTrue(found.keySet().equals(weights.keySet()), "나와야 하는 것 " + weights.keySet() + ", 나온 것 " + found.keySet());
			double total = weights.values().stream().mapToInt(Integer::intValue).sum();
			weights.forEach((name, weight) -> {
				double expected = 0.03 * weight / total;
				double actual = found.get(name) / (double)TIMES;
				double error = Math.sqrt(expected * (1 - expected) / TIMES);
				test.assertTrue(Math.abs(actual - expected) < 5 * error, name + "의 확률은 " + expected + "여야 하는데 " + actual);
			});
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void ocean(final GameTestHelper test) {
		finds(test, Biomes.OCEAN, Map.of(
			"oyster", 12, "cockle", 12, "scallop", 5, "turban_shell", 5, "sea_urchin", 5, "sea_cucumber", 5, "sea_squirt", 5, "abalone", 1
		));
	}

	@GameTest(maxTicks = 100)
	public void frozenOcean(final GameTestHelper test) {
		finds(test, Biomes.FROZEN_OCEAN, Map.of("mussel", 12, "scallop", 5, "sea_urchin", 5));
	}

	@GameTest(maxTicks = 100)
	public void lake(final GameTestHelper test) {
		finds(test, Biomes.PLAINS, Map.of("freshwater_clam", 12, "pond_snail", 12));
	}

	@GameTest(maxTicks = 100)
	public void onlyShovelsOnTheRightFloor(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.OCEAN);
		test.runAfterDelay(20, () -> {
			for (Block block : List.of(Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD)) {
				int found = dig(test, block, Items.IRON_SHOVEL, 5000).values().stream().mapToInt(Integer::intValue).sum();
				test.assertTrue(Math.abs(found - 150) < 60, block + "에서 5000번에 " + found + "개가 나왔다");
				test.assertTrue(dig(test, block, Items.AIR, 1000).isEmpty(), "맨손으로는 " + block + "에서 나오지 않아야 한다");
			}
			for (Block block : List.of(Blocks.DIRT, Blocks.RED_SAND, Blocks.STONE)) {
				test.assertTrue(dig(test, block, block == Blocks.STONE ? Items.IRON_PICKAXE : Items.IRON_SHOVEL, 1000).isEmpty(), block + "에서는 나오지 않아야 한다");
			}
			test.setBlock(CatchTest.WATER, Blocks.AIR);
			test.assertTrue(dig(test, Blocks.SAND, Items.IRON_SHOVEL, 1000).isEmpty(), "위에 물이 없으면 나오지 않아야 한다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void nothingToDigInTheEnd(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.THE_END);
		test.runAfterDelay(20, () -> {
			test.assertTrue(dig(test, Blocks.SAND, Items.IRON_SHOVEL, 1000).isEmpty(), "엔드에서는 나오지 않아야 한다");
			test.succeed();
		});
	}

	/** 사람이 하듯 물속 모래를 실제로 부순다. */
	@GameTest(maxTicks = 100)
	public void playersDigUpShellfish(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.WARM_OCEAN);
		ServerPlayer player = (ServerPlayer)test.makeMockServerPlayer(GameType.SURVIVAL);
		BlockPos pos = test.absolutePos(FLOOR);
		player.setPos(Vec3.atCenterOf(pos).add(0, 1, 0));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SHOVEL));
		test.runAfterDelay(20, () -> {
			for (int i = 0; i < 1000; i++) {
				test.setBlock(FLOOR, Blocks.SAND);
				test.assertTrue(player.gameMode.destroyBlock(pos), "모래를 부수지 못했다");
			}
			Set<Item> locals = Fish.in(Terrain.WARM_OCEAN, Fish.Method.DIG).stream().map(Fish::item).collect(Collectors.toSet());
			int sand = 0;
			int shellfish = 0;
			for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(Vec3.atCenterOf(pos), 6, 6, 6))) {
				ItemStack stack = entity.getItem();
				sand += stack.is(Items.SAND) ? stack.getCount() : 0;
				shellfish += locals.contains(stack.getItem()) ? stack.getCount() : 0;
				test.assertTrue(stack.is(Items.SAND) || locals.contains(stack.getItem()), "따뜻한 바다에서 나오지 않는 것이다: " + stack);
				entity.discard();
			}
			test.assertTrue(sand == 1000 && shellfish >= 8 && shellfish <= 60, "모래 " + sand + ", 해산물 " + shellfish);
			test.succeed();
		});
	}
}
