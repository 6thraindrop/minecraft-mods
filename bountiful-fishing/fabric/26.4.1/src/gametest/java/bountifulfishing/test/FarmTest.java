package bountifulfishing.test;

import bountifulfishing.BountifulFishing;
import bountifulfishing.Habitat;
import bountifulfishing.Seasons;
import bountifulfishing.Seaweed;
import bountifulfishing.SeaweedCropBlock;
import bountifulfishing.SeaweedFarm;
import bountifulfishing.SeaweedFarmBlock;
import bountifulfishing.Terrain;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 물 위에 띄운 밧줄과 발에서 해초 기르기. */
public class FarmTest {
	/** 세 칸 깊이인 물의 수면. */
	private static final BlockPos SURFACE = new BlockPos(3, 4, 3);
	private static final int GROWN = SeaweedCropBlock.GROWN;

	private static void sea(final GameTestHelper test, final ResourceKey<Biome> biome) {
		test.setBiome(biome);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 4, 5)) {
			boolean wall = pos.getY() == 1 || pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 1 || pos.getZ() == 5;
			test.setBlock(pos, wall ? Blocks.GLASS : Blocks.WATER);
		}
	}

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	private static Player player(final GameTestHelper test, final ItemStack stack) {
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(SURFACE.above())));
		player.setXRot(90);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	private static BlockState grown(final Block crop) {
		return crop.defaultBlockState().setValue(SeaweedCropBlock.AGE, GROWN);
	}

	/** 주변에 떨어진 것을 거두어 센다. */
	private static Map<Item, Integer> pickUp(final GameTestHelper test) {
		Map<Item, Integer> found = new HashMap<>();
		for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(SURFACE)).inflate(3))) {
			found.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
			entity.discard();
		}
		return found;
	}

	@GameTest
	public void everySeaweedHasItsFarm(final GameTestHelper test) {
		test.assertTrue(SeaweedFarm.ROPE.crops().keySet().equals(Set.of(item("wakame"), item("hijiki"), Items.KELP)), "밧줄: " + SeaweedFarm.ROPE.crops());
		test.assertTrue(SeaweedFarm.NET.crops().keySet().equals(Set.of(item("laver"), item("sea_lettuce"), item("maesaengi"))), "발: " + SeaweedFarm.NET.crops());
		test.succeed();
	}

	/** 플레이어처럼 물을 내려다보고 우클릭해 띄운다. */
	@GameTest
	public void floatOnTheSurface(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		for (SeaweedFarm farm : SeaweedFarm.values()) {
			for (Direction facing : List.of(Direction.EAST, Direction.SOUTH)) {
				Player player = player(test, new ItemStack(farm.item, 5));
				player.setYRot(facing.toYRot());
				player.getMainHandItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
				BlockState placed = test.getBlockState(SURFACE);
				test.assertTrue(placed.is(farm.block) && placed.getValue(SeaweedFarmBlock.AXIS) == facing.getAxis(), farm + "이 바라보는 쪽으로 수면에 떠야 한다: " + placed);
				test.assertTrue(player.getMainHandItem().getCount() == 4, "1개를 써야 한다");
				// 옆면을 눌러 이어 붙인다
				test.placeAt(player, player.getMainHandItem(), SURFACE, Direction.EAST);
				test.assertTrue(!test.getBlockState(SURFACE.east()).is(farm.block), "빈 물을 누른 것은 이어 붙이는 것이 아니다");
				var side = new BlockHitResult(Vec3.atCenterOf(test.absolutePos(SURFACE)), Direction.EAST, test.absolutePos(SURFACE), false);
				player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, side));
				test.assertTrue(test.getBlockState(SURFACE.east()).is(farm.block), "옆에 이어져야 한다: " + test.getBlockState(SURFACE.east()));
				BlockPos absolute = test.absolutePos(SURFACE);
				test.assertTrue(placed.getCollisionShape(test.getLevel(), absolute).isEmpty(), "사람과 배가 지나갈 수 있어야 한다");
				for (BlockPos pos : List.of(SURFACE, SURFACE.east())) {
					test.getLevel().destroyBlock(test.absolutePos(pos), true);
					test.assertTrue(test.getBlockState(pos).is(Blocks.WATER), "부수면 물이 남아야 한다");
				}
				test.assertTrue(pickUp(test).equals(Map.of(farm.item, 2)), "부수면 그대로 나와야 한다");
			}
			// 물속과 마른 땅에는 놓을 수 없다
			Player player = player(test, new ItemStack(farm.item, 5));
			test.setBlock(SURFACE, farm.block);
			var under = new BlockHitResult(Vec3.atCenterOf(test.absolutePos(SURFACE)), Direction.DOWN, test.absolutePos(SURFACE), false);
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, under));
			test.assertTrue(test.getBlockState(SURFACE.below()).is(Blocks.WATER), "물속에는 놓을 수 없어야 한다");
			test.setBlock(SURFACE, Blocks.GLASS);
			player.getMainHandItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
			test.assertTrue(test.getBlockState(SURFACE.above()).isAir() && player.getMainHandItem().getCount() == 5, "땅에는 놓을 수 없어야 한다");
			test.setBlock(SURFACE, Blocks.WATER);
		}
		test.succeed();
	}

	@GameTest
	public void attachGrowAndHarvest(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		ServerLevel level = test.getLevel();
		for (SeaweedFarm farm : SeaweedFarm.values()) {
			BlockState empty = farm.block.defaultBlockState().setValue(SeaweedFarmBlock.AXIS, Direction.Axis.Z);
			SeaweedFarm other = farm == SeaweedFarm.ROPE ? SeaweedFarm.NET : SeaweedFarm.ROPE;
			for (Item wrong : other.crops().keySet()) {
				test.setBlock(SURFACE, empty);
				test.useBlock(SURFACE, player(test, new ItemStack(wrong)));
				test.assertTrue(test.getBlockState(SURFACE) == empty, wrong + "은 " + farm + "에 붙지 않아야 한다");
			}
			farm.crops().forEach((seaweed, crop) -> {
				test.setBlock(SURFACE, empty);
				ItemStack stack = new ItemStack(seaweed, 3);
				Player player = player(test, stack);
				test.useBlock(SURFACE, player);
				BlockState young = crop.defaultBlockState().setValue(SeaweedFarmBlock.AXIS, Direction.Axis.Z);
				test.assertTrue(test.getBlockState(SURFACE) == young && young.getValue(SeaweedCropBlock.AGE) == 0 && stack.getCount() == 2, seaweed + "의 어린 싹이 붙고 1개를 써야 한다: " + test.getBlockState(SURFACE));
				test.useBlock(SURFACE, player(test, ItemStack.EMPTY));
				test.assertTrue(test.getBlockState(SURFACE) == young && pickUp(test).isEmpty(), "덜 자란 것은 거둘 수 없어야 한다");
				for (int age = 1; age <= GROWN; age++) {
					test.useBlock(SURFACE, player(test, new ItemStack(Items.BONE_MEAL)));
					test.assertTrue(test.getBlockState(SURFACE).getValue(SeaweedCropBlock.AGE) == age, "뼛가루 한 번에 한 단계 자라야 한다");
				}
				Set<Integer> harvests = new HashSet<>(), broken = new HashSet<>();
				for (int i = 0; i < 60; i++) {
					test.setBlock(SURFACE, grown(crop).setValue(SeaweedFarmBlock.AXIS, Direction.Axis.Z));
					// 다른 해초를 들고 있어도 거두어진다
					test.useBlock(SURFACE, player(test, i % 2 == 0 ? ItemStack.EMPTY : new ItemStack(seaweed)));
					test.assertTrue(test.getBlockState(SURFACE) == (farm == SeaweedFarm.NET ? young : empty), seaweed + "을 거둔 뒤: " + test.getBlockState(SURFACE));
					Map<Item, Integer> got = pickUp(test);
					test.assertTrue(got.keySet().equals(Set.of(seaweed)), "거둔 것: " + got);
					harvests.add(got.get(seaweed));
					test.setBlock(SURFACE, grown(crop));
					level.destroyBlock(test.absolutePos(SURFACE), true);
					got = pickUp(test);
					test.assertTrue(got.keySet().equals(Set.of(seaweed, farm.item)) && got.get(farm.item) == 1, "부순 것: " + got);
					broken.add(got.get(seaweed));
				}
				Set<Integer> expected = farm == SeaweedFarm.NET ? Set.of(2, 3) : Set.of(4, 5, 6);
				test.assertTrue(harvests.equals(expected) && broken.equals(expected), seaweed + "의 수확량: " + harvests + ", " + broken);
				test.setBlock(SURFACE, young);
				level.destroyBlock(test.absolutePos(SURFACE), true);
				test.assertTrue(pickUp(test).equals(Map.of(seaweed, 1, farm.item, 1)), "덜 자란 것을 부수면 붙인 1개가 나와야 한다");
			});
		}
		test.succeed();
	}

	/** 다 자랄 때까지의 무작위 틱 수를 여러 번 재어 평균한다. */
	private static double ticks(final GameTestHelper test, final Block crop) {
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		int ticks = 0;
		for (int i = 0; i < 1000; i++) {
			level.setBlockAndUpdate(pos, crop.defaultBlockState());
			while (level.getBlockState(pos).getValue(SeaweedCropBlock.AGE) < GROWN) {
				test.assertTrue(level.getBlockState(pos).isRandomlyTicking() && ticks < 200000, "덜 자란 것은 자라야 한다");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
				ticks++;
			}
		}
		test.assertTrue(!level.getBlockState(pos).isRandomlyTicking(), "다 자라면 멈춰야 한다");
		return ticks / 1000.0;
	}

	/** 계절 모드가 있으면 지금 계절만큼 달라진 확률로 자란다. */
	private static void takes(final GameTestHelper test, final Item seaweed, final double withoutSeasons) {
		SeaweedFarm farm = SeaweedFarm.ROPE.crops().containsKey(seaweed) ? SeaweedFarm.ROPE : SeaweedFarm.NET;
		String season = Seasons.at(test.getLevel(), test.absolutePos(SURFACE));
		test.assertTrue((season == null) != FabricLoader.getInstance().isModLoaded("bountiful_seasons"), "계절은 계절 모드가 있을 때만 있다: " + season);
		// 시험 월드는 봄이다
		double expected = season == null ? withoutSeasons : withoutSeasons / (seaweed == item("laver") || seaweed == item("maesaengi") ? 0.5 : 1.5);
		double actual = ticks(test, farm.crops().get(seaweed));
		test.assertTrue(Math.abs(actual / expected - 1) < 0.15, seaweed + "이 다 자라는 데 무작위 틱 " + expected + "번이어야 하는데 " + actual);
	}

	@GameTest(maxTicks = 200)
	public void growsFastInItsOwnSea(final GameTestHelper test) {
		sea(test, Biomes.COLD_OCEAN);
		for (String name : new String[] {"wakame", "laver", "sea_lettuce", "maesaengi"}) {
			takes(test, item(name), 10);
		}
		takes(test, Items.KELP, 10);
		takes(test, item("hijiki"), 30);
		test.succeed();
	}

	@GameTest(maxTicks = 200)
	public void growsSlowlyInFreshWater(final GameTestHelper test) {
		sea(test, Biomes.RIVER);
		takes(test, item("wakame"), 30);
		takes(test, item("sea_lettuce"), 30);
		test.succeed();
	}

	/** 바닥에 심은 것도 바다와 계절을 똑같이 따진다. */
	@GameTest
	public void habitatOfEverySeaweed(final GameTestHelper test) {
		Map<String, Set<String>> seasons = Map.of(
			"wakame", Set.of("winter", "spring"), "agar_weed", Set.of("spring", "summer"), "laver", Set.of("autumn", "winter"),
			"hijiki", Set.of("spring", "summer"), "sea_lettuce", Set.of("autumn", "winter", "spring"), "maesaengi", Set.of("winter")
		);
		for (Seaweed seaweed : Seaweed.ALL) {
			test.assertTrue(seaweed.habitat().seasons().equals(seasons.get(BuiltInRegistries.ITEM.getKey(seaweed.item()).getPath())), seaweed + "의 제철");
		}
		test.succeed();
	}

	@GameTest
	public void needsOpenSurfaceAndRoomBelow(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		for (SeaweedFarm farm : SeaweedFarm.values()) {
			BlockState young = farm.crops().values().iterator().next().defaultBlockState();
			for (boolean below : new boolean[] {false, true}) {
				test.setBlock(SURFACE.below(), below ? Blocks.GLASS : Blocks.WATER);
				test.setBlock(SURFACE.above(), below ? Blocks.AIR : Blocks.WATER);
				test.setBlock(SURFACE, young);
				for (int i = 0; i < 300; i++) {
					level.getBlockState(pos).randomTick(level, pos, level.getRandom());
				}
				if (level.getBlockState(pos).getValue(SeaweedCropBlock.AGE) < GROWN) {
					// 다 자란 것을 누르면 거두어진다
					test.useBlock(SURFACE, player(test, new ItemStack(Items.BONE_MEAL)));
				}
				boolean grew = level.getBlockState(pos).getValue(SeaweedCropBlock.AGE) == GROWN;
				test.assertTrue(grew == (below && farm == SeaweedFarm.NET), farm + (below ? "의 아래가 막혔을 때 " : "이 물속에 잠겼을 때 ") + level.getBlockState(pos));
				test.setBlock(SURFACE.above(), Blocks.AIR);
				test.setBlock(SURFACE.below(), Blocks.WATER);
			}
		}
		test.succeed();
	}

	/** 언 바다에서 옆의 물은 얼어도 밧줄과 발은 얼지 않는다. */
	@GameTest
	public void doesNotFreeze(final GameTestHelper test) {
		sea(test, Biomes.FROZEN_RIVER);
		ServerLevel level = test.getLevel();
		BlockPos edge = test.absolutePos(SURFACE.west());
		test.setBlock(SURFACE.west(), Blocks.WATER);
		Biome biome = level.getBiome(edge).value();
		test.assertTrue(biome.shouldFreeze(level, edge), "가장자리의 물은 얼어야 한다");
		for (SeaweedFarm farm : SeaweedFarm.values()) {
			test.setBlock(SURFACE.west(), farm.block);
			test.assertTrue(!biome.shouldFreeze(level, edge), farm + "은 얼지 않아야 한다");
		}
		test.succeed();
	}

	@GameTest
	public void craftRopeAndNet(final GameTestHelper test) {
		crafts(test, SeaweedFarm.ROPE.item, 3, 2, Items.STRING, Items.STRING, Items.STRING, null, Items.OAK_PLANKS, null);
		crafts(test, SeaweedFarm.NET.item, 3, 3, Items.STICK, Items.STRING, Items.STICK, Items.STRING, null, Items.STRING, Items.STICK, Items.STRING, Items.STICK);
		test.succeed();
	}

	private static void crafts(final GameTestHelper test, final Item result, final int width, final int height, final Item... items) {
		CraftingInput input = CraftingInput.of(width, height, Arrays.stream(items).map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList());
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).orElseThrow(() -> new IllegalStateException(result + "의 조합법이 없다")).value().assemble(input);
		test.assertTrue(made.is(result) && made.getCount() == 3, result + "이 3개 나와야 한다: " + made);
	}

	/** 계절 모드와 함께 켰을 때(gradlew runGameTest -Pseasons) 네 계절을 모두 돌려 본다. */
	@GameTest
	public void followsTheSeasons(final GameTestHelper test) {
		sea(test, Biomes.COLD_OCEAN);
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		Habitat cold = new Habitat(List.of(Terrain.COLD_OCEAN), Set.of("winter"));
		if (!FabricLoader.getInstance().isModLoaded("bountiful_seasons")) {
			test.assertTrue(Seasons.at(level, pos) == null && cold.growthChance(level, pos) == 0.2F, "계절 모드가 없으면 제철을 따지지 않는다");
			test.succeed();
			return;
		}
		var server = level.getServer();
		for (String season : List.of("spring", "summer", "autumn", "winter")) {
			test.assertTrue(season.equals(Seasons.at(level, pos)), season + "이어야 하는데 " + Seasons.at(level, pos));
			float expected = season.equals("winter") ? 0.3F : 0.1F;
			test.assertTrue(Math.abs(cold.growthChance(level, pos) - expected) < 1e-6, season + "에 자랄 확률: " + cold.growthChance(level, pos));
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time add 10d");
		}
		test.assertTrue("spring".equals(Seasons.at(level, pos)), "한 해가 지나면 다시 봄이다");
		System.out.println("계절 모드와 함께 네 계절을 확인했다");
		test.succeed();
	}
}
