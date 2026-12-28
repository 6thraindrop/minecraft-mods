package bountifulfishing.test;

import bountifulfishing.Bait;
import bountifulfishing.BountifulFishing;
import bountifulfishing.Shoal;
import bountifulfishing.TrapBlockEntity;
import bountifulfishing.TrapBlockEntity.Status;
import bountifulfishing.TrapContent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 통발. */
public class TrapTest {
	private static final BlockPos TRAP = new BlockPos(3, 3, 3);

	private static Item catchable(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	/** 통발을 가운데 둔 5x5x3칸에, 통발이 든 칸까지 물이 {@code water}칸 있는 연못을 만든다. */
	private static TrapBlockEntity trap(final GameTestHelper test, final ResourceKey<Biome> biome, final int water) {
		test.setBiome(biome);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 5, 6)) {
			test.setBlock(pos, Blocks.GLASS);
		}
		test.setBlock(TRAP, TrapContent.BLOCK.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		int left = water - 1;
		for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 5, 4, 5)) {
			if (left > 0 && !pos.equals(TRAP)) {
				test.setBlock(pos, Blocks.WATER);
				left--;
			}
		}
		return test.getBlockEntity(TRAP, TrapBlockEntity.class);
	}

	private static Status check(final GameTestHelper test, final TrapBlockEntity trap) {
		for (int i = 0; i < 20; i++) {
			trap.tick(test.getLevel());
		}
		return trap.status();
	}

	private static void is(final GameTestHelper test, final TrapBlockEntity trap, final Status expected) {
		Status actual = check(test, trap);
		test.assertTrue(actual == expected, "통발의 상태는 " + expected + "여야 하는데 " + actual);
	}

	private static int caught(final TrapBlockEntity trap) {
		int count = 0;
		for (int slot = 1; slot < TrapBlockEntity.SIZE; slot++) {
			count += trap.getItem(slot).getCount();
		}
		return count;
	}

	@GameTest
	public void catchesOneEveryFiveToTenMinutes(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, 75);
		int times = 400;
		int shortest = Integer.MAX_VALUE;
		int longest = 0;
		Map<Item, Integer> kinds = new HashMap<>();
		Bait[] baits = Bait.values();
		for (int i = 0; i < times; i++) {
			trap.setItem(TrapBlockEntity.BAIT, new ItemStack(baits[i % baits.length].item, 2));
			int ticks = 0;
			while (caught(trap) == 0) {
				trap.tick(test.getLevel());
				ticks++;
				test.assertTrue(ticks <= TrapBlockEntity.MAX_WAIT + 40, "10분이 지나도 잡히지 않았다");
			}
			test.assertTrue(caught(trap) == 1 && trap.getItem(TrapBlockEntity.BAIT).getCount() == 1, "미끼 하나로 하나를 잡아야 한다");
			// 첫 번째는 확인 주기의 중간에서 시작할 수 있다
			shortest = i == 0 ? shortest : Math.min(shortest, ticks);
			longest = Math.max(longest, ticks);
			kinds.merge(trap.getItem(1).getItem(), 1, Integer::sum);
			trap.setItem(1, ItemStack.EMPTY);
		}
		test.assertTrue(shortest >= 6000 && shortest < 6500 && longest > 11500 && longest <= 12020, "걸린 시간이 " + shortest + "~" + longest + "틱이다");
		test.assertTrue(kinds.keySet().equals(Set.of(catchable("crayfish"), catchable("freshwater_prawn"), catchable("mitten_crab"))), "강에서 잡힌 것: " + kinds);
		// 보통 5 : 보통 5 : 흔함 12
		double crayfish = kinds.get(catchable("crayfish")) / (double)times;
		test.assertTrue(Math.abs(crayfish - 5 / 22.0) < 0.12, "민물가재의 비율이 " + crayfish);
		test.succeed();
	}

	@GameTest
	public void needs30WaterBlocks(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, Shoal.WATER_NEEDED);
		is(test, trap, Status.NO_BAIT);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item));
		is(test, trap, Status.WAITING);
		test.setBlock(new BlockPos(1, 2, 1), Blocks.GLASS);
		is(test, trap, Status.LITTLE_WATER);
		for (int i = 0; i < 2 * TrapBlockEntity.MAX_WAIT; i++) {
			trap.tick(test.getLevel());
		}
		test.assertTrue(caught(trap) == 0 && trap.getItem(TrapBlockEntity.BAIT).getCount() == 1, "물이 모자라면 잡히지도, 미끼가 줄지도 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void dryTrapDoesNotWork(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, 75);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item));
		test.setBlock(TRAP, test.getBlockState(TRAP).setValue(BlockStateProperties.WATERLOGGED, false));
		is(test, test.getBlockEntity(TRAP, TrapBlockEntity.class), Status.LITTLE_WATER);
		test.succeed();
	}

	@GameTest
	public void nothingLivesInTheEnd(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.THE_END, 75);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item));
		is(test, trap, Status.NOTHING_LIVES_HERE);
		test.succeed();
	}

	@GameTest
	public void stopsWhenFull(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, 75);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item, 5));
		for (int slot = 1; slot < TrapBlockEntity.SIZE; slot++) {
			trap.setItem(slot, new ItemStack(catchable("crayfish"), 64));
		}
		is(test, trap, Status.FULL);
		// 가재 하나를 빼면 가재만 더 들어간다
		trap.setItem(4, new ItemStack(catchable("crayfish"), 63));
		is(test, trap, Status.WAITING);
		for (int i = 0; i < 2 * TrapBlockEntity.MAX_WAIT; i++) {
			trap.tick(test.getLevel());
		}
		test.assertTrue(trap.getItem(4).getCount() == 64 && caught(trap) == 6 * 64 && trap.getItem(TrapBlockEntity.BAIT).getCount() == 4, "하나만 더 잡고 멈춰야 한다");
		is(test, trap, Status.FULL);
		test.succeed();
	}

	@GameTest(maxTicks = 200)
	public void hoppersFeedAndEmptyIt(final GameTestHelper test) {
		BlockPos pos = new BlockPos(3, 3, 3);
		test.setBlock(pos.below(), Blocks.HOPPER);
		test.setBlock(pos, TrapContent.BLOCK);
		TrapBlockEntity trap = test.getBlockEntity(pos, TrapBlockEntity.class);
		trap.setItem(2, new ItemStack(catchable("crab"), 2));
		test.setBlock(pos.above(), Blocks.HOPPER);
		HopperBlockEntity above = test.getBlockEntity(pos.above(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.BREAD, 2));
		above.setItem(1, new ItemStack(Bait.EARTHWORM.item, 3));
		test.runAfterDelay(100, () -> {
			HopperBlockEntity below = test.getBlockEntity(pos.below(), HopperBlockEntity.class);
			test.assertTrue(trap.getItem(TrapBlockEntity.BAIT).is(Bait.EARTHWORM.item) && trap.getItem(TrapBlockEntity.BAIT).getCount() == 3, "미끼가 들어가야 한다");
			test.assertTrue(above.getItem(0).getCount() == 2 && above.getItem(1).isEmpty(), "빵은 들어가지 않아야 한다");
			test.assertTrue(below.getItem(0).is(catchable("crab")) && below.getItem(0).getCount() == 2 && below.getItem(1).isEmpty(), "게만 빠져나와야 한다: " + below.getItem(0));
			test.succeed();
		});
	}

	@GameTest
	public void screenMovesBaitInAndCatchOut(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, 75);
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(Bait.GLOW.item, 7));
		player.getInventory().setItem(10, new ItemStack(Items.BREAD, 3));
		trap.setItem(3, new ItemStack(catchable("octopus"), 2));
		AbstractContainerMenu menu = trap.createMenu(1, player.getInventory(), player);
		// 소지품의 첫 줄은 통발의 7칸 바로 뒤에 있다
		menu.quickMoveStack(player, TrapBlockEntity.SIZE);
		menu.quickMoveStack(player, TrapBlockEntity.SIZE + 1);
		menu.quickMoveStack(player, 3);
		test.assertTrue(trap.getItem(TrapBlockEntity.BAIT).getCount() == 7 && player.getInventory().getItem(9).isEmpty(), "미끼가 미끼 칸으로 가야 한다");
		test.assertTrue(player.getInventory().getItem(10).getCount() == 3, "빵은 그대로 있어야 한다");
		test.assertTrue(trap.getItem(3).isEmpty() && player.getInventory().countItem(catchable("octopus")) == 2, "잡은 것을 꺼내야 한다");
		test.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Bait.GLOW.item)), "잡은 것의 칸에는 넣을 수 없어야 한다");
		test.succeed();
	}

	@GameTest
	public void savesItemsAndTime(final GameTestHelper test) {
		TrapBlockEntity trap = trap(test, Biomes.RIVER, 75);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item, 5));
		trap.setItem(6, new ItemStack(catchable("clam"), 9));
		check(test, trap);
		var registries = test.getLevel().registryAccess();
		CompoundTag saved = trap.saveWithFullMetadata(registries);
		test.assertTrue(saved.getIntOr("Wait", 0) > 5000, "남은 시간이 저장되지 않았다: " + saved);
		BlockEntity loaded = BlockEntity.loadStatic(trap.getBlockPos(), trap.getBlockState(), saved, registries);
		test.assertTrue(saved.equals(loaded.saveWithFullMetadata(registries)), "다시 읽으면 달라진다");
		test.succeed();
	}

	@GameTest
	public void placingInWaterAndBreaking(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.RIVER);
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(test.absolutePos(CatchTest.WATER.above(2))));
		test.placeAt(player, new ItemStack(TrapContent.ITEM), CatchTest.WATER.below(), Direction.UP);
		test.assertTrue(test.getBlockState(CatchTest.WATER).is(TrapContent.BLOCK) && test.getBlockState(CatchTest.WATER).getValue(BlockStateProperties.WATERLOGGED), "물에 잠긴 통발이 놓여야 한다");
		TrapBlockEntity trap = test.getBlockEntity(CatchTest.WATER, TrapBlockEntity.class);
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item, 5));
		trap.setItem(1, new ItemStack(catchable("clam"), 9));
		BlockPos pos = test.absolutePos(CatchTest.WATER);
		test.getLevel().destroyBlock(pos, true);
		Map<Item, Integer> drops = new HashMap<>();
		for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
			drops.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
			entity.discard();
		}
		test.assertTrue(drops.equals(Map.of(TrapContent.ITEM, 1, Bait.CUT.item, 5, catchable("clam"), 9)), "떨어진 것: " + drops);
		test.succeed();
	}

	@GameTest
	public void recipe(final GameTestHelper test) {
		Item stick = Items.STICK;
		Item string = Items.STRING;
		CraftingInput input = CraftingInput.of(3, 3, List.of(stick, stick, stick, string, Items.AIR, string, stick, stick, stick).stream().map(ItemStack::new).toList());
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		test.assertTrue(made.is(TrapContent.ITEM) && made.getCount() == 1, "통발이 나와야 하는데 " + made);
		test.succeed();
	}
}
