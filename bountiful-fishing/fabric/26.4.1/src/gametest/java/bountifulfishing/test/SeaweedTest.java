package bountifulfishing.test;

import bountifulfishing.BountifulFishing;
import bountifulfishing.Seasons;
import bountifulfishing.Seaweed;
import bountifulfishing.SeaweedBlock;
import com.mojang.datafixers.util.Pair;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 바다에서 자라는 해초와 말린 것. */
public class SeaweedTest {
	/** 시험 모드가 더한, 바닐라 오버월드와 똑같이 만들어지는 차원. */
	private static final ResourceKey<net.minecraft.world.level.Level> SEA = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("bountiful_fishing_test", "sea"));
	private static final Map<ResourceKey<Biome>, Set<String>> GROWS = Map.of(
		Biomes.WARM_OCEAN, Set.of("agar_weed", "hijiki", "sea_lettuce"),
		Biomes.LUKEWARM_OCEAN, Set.of("agar_weed", "hijiki", "sea_lettuce"),
		Biomes.OCEAN, Set.of("wakame", "agar_weed", "hijiki", "sea_lettuce"),
		Biomes.COLD_OCEAN, Set.of("wakame", "laver", "sea_lettuce", "maesaengi"),
		Biomes.FROZEN_OCEAN, Set.of("laver", "maesaengi")
	);
	private static final int CHUNKS = 4;

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	private static String name(final Seaweed seaweed) {
		return BuiltInRegistries.BLOCK.getKey(seaweed.block()).getPath();
	}

	/** {@code pos}를 부수고, 떨어진 것의 수를 센다. */
	private static Map<Item, Integer> harvest(final GameTestHelper test, final BlockPos pos) {
		BlockPos absolute = test.absolutePos(pos);
		test.getLevel().destroyBlock(absolute, true);
		Map<Item, Integer> drops = new HashMap<>();
		for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(3))) {
			drops.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
			entity.discard();
		}
		return drops;
	}

	@GameTest
	public void plantGrowAndHarvest(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.OCEAN);
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(test.absolutePos(CatchTest.WATER.above(2))));
		BlockPos floor = CatchTest.WATER.below();
		for (Seaweed seaweed : Seaweed.ALL) {
			test.assertTrue(seaweed.block().asItem() == seaweed.item(), seaweed + "의 블록과 아이템이 이어져야 한다");
			test.placeAt(player, new ItemStack(seaweed.item()), floor, Direction.UP);
			BlockState young = test.getBlockState(CatchTest.WATER);
			test.assertTrue(young.is(seaweed.block()) && young.getValue(SeaweedBlock.AGE) == 0, "물속에 어린 해초가 심겨야 한다: " + young);
			test.assertTrue(harvest(test, CatchTest.WATER).equals(Map.of(seaweed.item(), 1)), seaweed + "가 어리면 1개다");
			test.assertTrue(test.getBlockState(CatchTest.WATER).is(Blocks.WATER), "캐면 물이 남아야 한다");
			Map<Integer, Integer> counts = new HashMap<>();
			for (int i = 0; i < 40; i++) {
				test.setBlock(CatchTest.WATER, seaweed.block().defaultBlockState().setValue(SeaweedBlock.AGE, SeaweedBlock.GROWN));
				Map<Item, Integer> drops = harvest(test, CatchTest.WATER);
				test.assertTrue(drops.keySet().equals(Set.of(seaweed.item())), "떨어진 것: " + drops);
				counts.merge(drops.get(seaweed.item()), 1, Integer::sum);
			}
			test.assertTrue(counts.keySet().equals(Set.of(2, 3)), seaweed + "가 다 자라면 2~3개다: " + counts);
		}
		test.succeed();
	}

	@GameTest
	public void onlyInWaterOnSolidFloor(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.OCEAN);
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(test.absolutePos(CatchTest.WATER.above(3))));
		Seaweed seaweed = Seaweed.ALL.getFirst();
		BlockPos dry = new BlockPos(1, 2, 1);
		test.placeAt(player, new ItemStack(seaweed.item()), dry, Direction.UP);
		test.assertTrue(test.getBlockState(dry.above()).isAir(), "땅에는 심을 수 없어야 한다");
		test.setBlock(CatchTest.WATER, seaweed.block());
		test.setBlock(CatchTest.WATER.below(), Blocks.WATER);
		test.assertTrue(test.getBlockState(CatchTest.WATER).is(Blocks.WATER), "바닥이 없어지면 뽑히고 물이 남아야 한다: " + test.getBlockState(CatchTest.WATER));
		test.succeed();
	}

	@GameTest
	public void growsByItselfAndWithBonemeal(final GameTestHelper test) {
		CatchTest.pond(test, Biomes.OCEAN);
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(CatchTest.WATER);
		BlockState young = Seaweed.ALL.getFirst().block().defaultBlockState();
		int ticks = 0;
		for (int i = 0; i < 400; i++) {
			level.setBlockAndUpdate(pos, young);
			while (level.getBlockState(pos).getValue(SeaweedBlock.AGE) < SeaweedBlock.GROWN) {
				test.assertTrue(level.getBlockState(pos).isRandomlyTicking(), "덜 자란 것은 자라야 한다");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
				ticks++;
			}
		}
		test.assertTrue(!level.getBlockState(pos).isRandomlyTicking(), "다 자라면 멈춰야 한다");
		// 사는 바다에서는 두 번 자라는 데 평균 10번. 계절 모드가 있으면 봄의 미역은 더 빠르다
		double expected = Seasons.at(level, pos) == null ? 10 : 10 / 1.5;
		test.assertTrue(Math.abs(ticks / 400.0 - expected) < 2, "다 자라는 데 걸린 무작위 틱: " + ticks / 400.0);
		level.setBlockAndUpdate(pos, young);
		for (int age = 1; age <= SeaweedBlock.GROWN; age++) {
			ItemStack meal = new ItemStack(Items.BONE_MEAL);
			test.useBlock(CatchTest.WATER, withItem(test, meal));
			test.assertTrue(level.getBlockState(pos).getValue(SeaweedBlock.AGE) == age, "뼛가루 한 번에 한 단계 자라야 한다: " + level.getBlockState(pos));
		}
		test.succeed();
	}

	private static Player withItem(final GameTestHelper test, final ItemStack stack) {
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
		return player;
	}

	private static void food(final GameTestHelper test, final Item item, final int nutrition) {
		FoodProperties food = new ItemStack(item).get(DataComponents.FOOD);
		test.assertTrue(food != null && food.nutrition() == nutrition && new ItemStack(item).has(DataComponents.CONSUMABLE), item + "의 배고픔은 " + nutrition + "이어야 한다: " + food);
	}

	@GameTest
	public void dryAndEat(final GameTestHelper test) {
		for (Seaweed seaweed : Seaweed.ALL) {
			food(test, seaweed.item(), 1);
			food(test, seaweed.dried(), 1);
			test.assertTrue(seaweed.dried() == item("dried_" + name(seaweed)), seaweed + "의 말린 것");
			driesInto(test, seaweed.item(), seaweed.dried());
		}
		food(test, Items.KELP, 1);
		food(test, Seaweed.AGAR_JELLY, 3);
		driesInto(test, item("dried_agar_weed"), Seaweed.AGAR_JELLY);
		driesInto(test, Items.KELP, Items.DRIED_KELP);
		tagged(test, "seaweed", Seaweed.ALL.stream().map(Seaweed::item).toList(), Items.KELP);
		tagged(test, "dried_seaweed", Seaweed.ALL.stream().map(Seaweed::dried).toList(), Items.DRIED_KELP);
		test.succeed();
	}

	private static void driesInto(final GameTestHelper test, final Item raw, final Item dried) {
		test.assertTrue(
			UseTest.cook(test, RecipeType.SMELTING, 200, raw) == dried && UseTest.cook(test, RecipeType.SMOKING, 200, raw) == dried && UseTest.cook(test, RecipeType.CAMPFIRE_COOKING, 600, raw) == dried,
			raw + "을 구우면 " + dried + "이 되어야 한다"
		);
	}

	private static void tagged(final GameTestHelper test, final String tag, final List<Item> ours, final Item vanilla) {
		Set<Item> actual = BuiltInRegistries.ITEM.getOrThrow(TagKey.create(Registries.ITEM, BountifulFishing.id(tag))).stream().map(Holder::value).collect(Collectors.toSet());
		test.assertTrue(actual.size() == 7 && actual.containsAll(ours) && actual.contains(vanilla), tag + " 태그: " + actual);
	}

	/** 모든 바이옴에서 정해진 바다에만 배치가 들어가 있는지 본다. */
	@GameTest
	public void onlyInTheirSeas(final GameTestHelper test) {
		var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		biomes.listElements().forEach(biome -> {
			Set<String> planted = biome.value().getGenerationSettings().features().stream().flatMap(step -> step.stream())
				.map(feature -> feature.unwrapKey().orElseThrow().identifier()).filter(id -> id.getNamespace().equals(BountifulFishing.ID)).map(Identifier::getPath).collect(Collectors.toSet());
			Set<String> fitting = Seaweed.ALL.stream().filter(seaweed -> seaweed.habitat().fits(biome)).map(SeaweedTest::name).collect(Collectors.toSet());
			test.assertTrue(planted.equals(fitting), biome.key() + "에 심는 것 " + planted + ", 심어야 하는 것 " + fitting);
			Set<String> expected = GROWS.get(biome.key());
			test.assertTrue(expected == null || expected.equals(planted), biome.key() + "에 심는 것 " + planted);
		});
		for (ResourceKey<Biome> dry : List.of(Biomes.PLAINS, Biomes.RIVER, Biomes.SWAMP, Biomes.NETHER_WASTES, Biomes.THE_END)) {
			test.assertTrue(Seaweed.ALL.stream().noneMatch(seaweed -> seaweed.habitat().fits(biomes.getOrThrow(dry))), dry + "에는 해초가 없어야 한다");
		}
		test.succeed();
	}

	/** 바닐라와 똑같은 바다를 새로 만들어, 해초가 실제로 자라 있는지 본다. */
	@GameTest(maxTicks = 1200)
	public void growsInNewSeas(final GameTestHelper test) {
		ServerLevel sea = test.getLevel().getServer().getLevel(SEA);
		test.assertTrue(sea != null, "시험용 차원이 없다");
		Map<String, Map<String, Integer>> found = new TreeMap<>();
		for (ResourceKey<Biome> biome : List.of(Biomes.LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.COLD_OCEAN, Biomes.FROZEN_OCEAN)) {
			Pair<BlockPos, Holder<Biome>> place = sea.findClosestBiome3d(b -> b.is(biome), new BlockPos(0, 60, 0), 6400, 32, 64);
			test.assertTrue(place != null, biome + "을 찾지 못했다");
			ChunkPos center = ChunkPos.containing(place.getFirst());
			Map<String, Integer> plants = found.computeIfAbsent(biome.identifier().getPath(), key -> new TreeMap<>());
			for (int x = -CHUNKS; x <= CHUNKS; x++) {
				for (int z = -CHUNKS; z <= CHUNKS; z++) {
					this.count(test, sea, new ChunkPos(center.x() + x, center.z() + z), plants);
				}
			}
		}
		System.out.println("새 바다의 해초(" + (2 * CHUNKS + 1) * (2 * CHUNKS + 1) + "청크씩): " + found);
		found.forEach((biome, plants) -> test.assertTrue(plants.values().stream().mapToInt(Integer::intValue).sum() >= 20, biome + "에 해초가 너무 적다: " + plants));
		test.assertTrue(found.values().stream().flatMap(plants -> plants.keySet().stream()).collect(Collectors.toSet()).size() == 6, "6종이 모두 있어야 한다: " + found);
		test.succeed();
	}

	private void count(final GameTestHelper test, final ServerLevel sea, final ChunkPos chunk, final Map<String, Integer> plants) {
		sea.getChunk(chunk.x(), chunk.z());
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				BlockPos pos = new BlockPos(x, sea.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
				BlockState state = sea.getBlockState(pos);
				Seaweed seaweed = Seaweed.ALL.stream().filter(each -> state.is(each.block())).findFirst().orElse(null);
				if (seaweed != null) {
					test.assertTrue(seaweed.habitat().fits(sea.getBiome(pos)), name(seaweed) + "가 " + sea.getBiome(pos).unwrapKey() + "에 있다");
					test.assertTrue(state.getValue(SeaweedBlock.AGE) == SeaweedBlock.GROWN && state.canSurvive(sea, pos), "다 자란 채 바닥에 붙어 있어야 한다: " + state);
					test.assertTrue(sea.getFluidState(pos.above(19)).isEmpty(), "깊은 바다에는 없어야 한다: " + pos);
					plants.merge(name(seaweed), 1, Integer::sum);
				}
			}
		}
	}
}
