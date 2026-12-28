package bountifulfishing.test;

import bountifulfishing.Bait;
import bountifulfishing.BountifulFishing;
import bountifulfishing.Fish;
import bountifulfishing.Terrain;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 지형마다 잡히는 물고기. */
public class CatchTest {
	static final BlockPos WATER = new BlockPos(3, 2, 3);
	private static final ResourceKey<LootTable> FISH = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("gameplay/fishing/fish"));
	private static final int CASTS = 20000;

	static void pond(final GameTestHelper test, final ResourceKey<Biome> biome) {
		test.setBiome(biome);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 2, 5)) {
			test.setBlock(pos, Blocks.GLASS);
		}
		for (BlockPos pos : BlockPos.betweenClosed(2, 2, 2, 4, 2, 4)) {
			test.setBlock(pos, Blocks.WATER);
		}
	}

	private static String name(final Item item) {
		return BuiltInRegistries.ITEM.getKey(item).getPath();
	}

	/** {@code rod}와 반대 손의 {@code bait}로 {@link #CASTS}번 낚아, 종류마다 몇 마리 나왔는지 센다. */
	private static Map<String, Integer> cast(final GameTestHelper test, final ItemStack rod, final ItemStack bait) {
		ServerLevel level = test.getLevel();
		Vec3 hook = Vec3.atCenterOf(test.absolutePos(WATER));
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, rod);
		player.setItemInHand(InteractionHand.OFF_HAND, bait);
		LootParams params = new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, hook)
			.withParameter(LootContextParams.TOOL, rod)
			.withParameter(LootContextParams.THIS_ENTITY, new FishingHook(player, level, 0, 0))
			.create(LootContextParamSets.FISHING);
		LootTable table = level.getServer().reloadableRegistries().getLootTable(FISH);
		Map<String, Integer> caught = new HashMap<>();
		for (int i = 0; i < CASTS; i++) {
			List<ItemStack> items = table.getRandomItems(params, i * 7919L + 1);
			test.assertTrue(items.size() == 1, "한 번에 한 마리여야 한다: " + items);
			caught.merge(name(items.getFirst().getItem()), 1, Integer::sum);
		}
		return caught;
	}

	private void catches(final GameTestHelper test, final ResourceKey<Biome> biome, final Map<String, Integer> weights) {
		this.catches(test, biome, new ItemStack(Items.FISHING_ROD), ItemStack.EMPTY, weights);
	}

	/** 잡힌 종류가 {@code weights}와 똑같고, 나온 비율도 맞는지 본다. */
	private void catches(final GameTestHelper test, final ResourceKey<Biome> biome, final ItemStack rod, final ItemStack bait, final Map<String, Integer> weights) {
		pond(test, biome);
		test.runAfterDelay(20, () -> {
			Map<String, Integer> caught = cast(test, rod, bait);
			test.assertTrue(caught.keySet().equals(weights.keySet()), "잡혀야 하는 것 " + new TreeSet<>(weights.keySet()) + ", 잡힌 것 " + new TreeSet<>(caught.keySet()));
			double total = weights.values().stream().mapToInt(Integer::intValue).sum();
			weights.forEach((fish, weight) -> {
				double expected = weight / total;
				double actual = caught.get(fish) / (double)CASTS;
				double error = Math.sqrt(expected * (1 - expected) / CASTS);
				test.assertTrue(Math.abs(actual - expected) < 5 * error, fish + "의 확률은 " + expected + "여야 하는데 " + actual);
			});
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void warmOcean(final GameTestHelper test) {
		this.catches(test, Biomes.WARM_OCEAN, Map.of(
			"horse_mackerel", 12, "flying_fish", 12, "red_seabream", 5, "mahi_mahi", 5, "tropical_fish", 5, "pufferfish", 5, "longtooth_grouper", 1,
			"webfoot_octopus", 12, "cuttlefish", 5
		));
	}

	@GameTest(maxTicks = 100)
	public void river(final GameTestHelper test) {
		this.catches(test, Biomes.RIVER, Map.of("sweetfish", 12, "carp", 12, "eel", 5, "trout", 5, "salmon", 5, "mandarin_fish", 1, "sturgeon", 1));
	}

	@GameTest(maxTicks = 100)
	public void desertPondIsALake(final GameTestHelper test) {
		this.catches(test, Biomes.DESERT, Map.of("carp", 12, "crucian_carp", 12, "smelt", 12, "largemouth_bass", 5, "northern_pike", 1));
	}

	@GameTest(maxTicks = 100)
	public void endKeepsVanillaFish(final GameTestHelper test) {
		this.catches(test, Biomes.THE_END, Map.of("cod", 60, "salmon", 25, "tropical_fish", 2, "pufferfish", 13));
	}

	@GameTest(maxTicks = 100)
	public void earthwormDrawsFishThatLikeIt(final GameTestHelper test) {
		this.catches(test, Biomes.SWAMP, new ItemStack(Items.FISHING_ROD), new ItemStack(Bait.EARTHWORM.item), Map.of(
			"crucian_carp", 12, "loach", 48, "eel", 20, "catfish", 20, "snakehead", 1
		));
	}

	@GameTest(maxTicks = 100)
	public void ironRodDoublesRareFish(final GameTestHelper test) {
		this.catches(test, Biomes.SWAMP, new ItemStack(BountifulFishing.IRON_FISHING_ROD), ItemStack.EMPTY, Map.of(
			"crucian_carp", 12, "loach", 12, "eel", 5, "catfish", 5, "snakehead", 2
		));
	}

	@GameTest(maxTicks = 100)
	public void diamondRodAndBaitWorkTogether(final GameTestHelper test) {
		this.catches(test, Biomes.SWAMP, new ItemStack(BountifulFishing.DIAMOND_FISHING_ROD), new ItemStack(Bait.CUT.item), Map.of(
			"crucian_carp", 12, "loach", 12, "eel", 5, "catfish", 5, "snakehead", 12
		));
	}

	/** 그 지형에 좋아하는 물고기가 없는 미끼는 아무것도 바꾸지 않는다. */
	@GameTest(maxTicks = 100)
	public void baitDoesNotBringFishFromElsewhere(final GameTestHelper test) {
		this.catches(test, Biomes.SWAMP, new ItemStack(Items.FISHING_ROD), new ItemStack(Bait.GLOW.item), Map.of(
			"crucian_carp", 12, "loach", 12, "eel", 5, "catfish", 5, "snakehead", 1
		));
	}

	@GameTest(maxTicks = 100)
	public void everyTerrainHasCommonAndRareFish(final GameTestHelper test) {
		test.assertTrue(Fish.ALL.size() == 82, "78종과 바닐라 4종이어야 한다: " + Fish.ALL.size());
		for (Terrain terrain : Terrain.values()) {
			List<Fish> fish = Fish.in(terrain, Fish.Method.ROD);
			Set<Fish.Rarity> rarities = fish.stream().map(Fish::rarity).collect(Collectors.toSet());
			test.assertTrue(fish.size() >= 5 && rarities.size() == Fish.Rarity.values().length, terrain + "의 물고기가 모자란다: " + fish);
			test.assertTrue(!Fish.in(terrain, Fish.Method.TRAP).isEmpty(), terrain + "에서 통발로 잡히는 것이 없다");
		}
		for (Fish fish : Fish.ALL) {
			test.assertTrue(new ItemStack(fish.item()).is(ItemTags.FISHES) == (fish.method() == Fish.Method.ROD), fish + "의 물고기 태그가 다르다");
			test.assertTrue((fish.favorite() != null) == (fish.method() == Fish.Method.ROD), fish + "의 좋아하는 미끼가 다르다");
		}
		test.succeed();
	}

	/** 실제 찌를 물에 띄우고 낚아, 바닐라의 보물과 잡동사니는 그대로 나오고 물고기는 그 지형의 것만 나오는지 본다. */
	@GameTest(maxTicks = 100)
	public void realHookCatchesLocalFish(final GameTestHelper test) throws ReflectiveOperationException {
		pond(test, Biomes.SWAMP);
		Field nibble = FishingHook.class.getDeclaredField("nibble");
		nibble.setAccessible(true);
		ServerPlayer player = (ServerPlayer)test.makeMockServerPlayer(GameType.SURVIVAL);
		Vec3 water = Vec3.atCenterOf(test.absolutePos(WATER));
		player.setPos(water.add(0, 1, 0));
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		player.setItemInHand(InteractionHand.MAIN_HAND, rod);
		test.runAfterDelay(20, () -> {
			for (int i = 0; i < 100; i++) {
				FishingHook hook = new FishingHook(player, test.getLevel(), 0, 0);
				hook.setPos(water);
				try {
					nibble.setInt(hook, 10);
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
				test.assertTrue(hook.retrieve(rod) == 1, "낚이지 않았다");
			}
			Set<Item> locals = Fish.in(Terrain.SWAMP, Fish.Method.ROD).stream().map(Fish::item).collect(Collectors.toSet());
			int fish = 0;
			int others = 0;
			for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(water, 6, 6, 6))) {
				ItemStack stack = entity.getItem();
				if (stack.is(ItemTags.FISHES)) {
					test.assertTrue(locals.contains(stack.getItem()), "늪에 살지 않는 물고기다: " + stack);
					fish += stack.getCount();
				} else {
					others += stack.getCount();
				}
				entity.discard();
			}
			test.assertTrue(fish >= 65 && fish < 100 && others > 0, "물고기 " + fish + ", 나머지 " + others);
			int caught = player.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
			test.assertTrue(caught == fish, "잡은 물고기 통계가 다르다: " + caught + ", " + fish);
			var advancement = test.getLevel().getServer().getAdvancements().get(Identifier.withDefaultNamespace("husbandry/fishy_business"));
			test.assertTrue(player.getAdvancements().getOrStartProgress(advancement).isDone(), "낚시 발전 과제를 달성해야 한다");
			test.succeed();
		});
	}
}
