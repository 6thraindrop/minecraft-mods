package bountifulfishing.test;

import bountifulfishing.DipNetItem;
import bountifulfishing.Fish;
import bountifulfishing.FloatingBlock;
import bountifulfishing.GatheringBlock;
import bountifulfishing.NetContent;
import bountifulfishing.Seasons;
import bountifulfishing.Terrain;
import bountifulfishing.ThrownNet;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 떼로 다니는 것을 잡는 뜰채와 그물, 날치알을 받는 짚단. */
public class NetTest {
	/** 가로세로 5칸, 깊이 3칸인 물의 수면 가운데. */
	private static final BlockPos SURFACE = new BlockPos(3, 4, 3);
	private static final Map<Terrain, Set<String>> SHOALS = Map.of(
		Terrain.WARM_OCEAN, Set.of("anchovy", "sardine", "sardinella", "horse_mackerel", "flying_fish"),
		Terrain.OCEAN, Set.of("anchovy", "sardine", "sardinella", "sand_lance", "gizzard_shad", "paste_shrimp", "horse_mackerel"),
		Terrain.COLD_OCEAN, Set.of("sand_lance", "saury", "herring"),
		Terrain.FROZEN_OCEAN, Set.of("krill", "herring", "capelin"),
		Terrain.DEEP_OCEAN, Set.of("saury", "krill"),
		Terrain.RIVER, Set.of("sweetfish"),
		Terrain.LAKE, Set.of("smelt"),
		Terrain.MOUNTAIN, Set.of("smelt")
	);

	private static void sea(final GameTestHelper test, final ResourceKey<Biome> biome) {
		test.setBiome(biome);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 4, 6)) {
			boolean wall = pos.getY() == 1 || pos.getX() == 0 || pos.getX() == 6 || pos.getZ() == 0 || pos.getZ() == 6;
			test.setBlock(pos, wall ? Blocks.GLASS : Blocks.WATER);
		}
	}

	private static String name(final Item item) {
		return BuiltInRegistries.ITEM.getKey(item).getPath();
	}

	private static Block block(final Item item) {
		return Block.byItem(item);
	}

	private static Player player(final GameTestHelper test, final ItemStack stack) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(SURFACE.above())));
		player.setXRot(90);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	private static Map<String, Integer> pickUp(final GameTestHelper test) {
		Map<String, Integer> found = new HashMap<>();
		for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(SURFACE)).inflate(4))) {
			found.merge(name(entity.getItem().getItem()), entity.getItem().getCount(), Integer::sum);
			entity.discard();
		}
		return found;
	}

	@GameTest
	public void shoalsOfEveryTerrain(final GameTestHelper test) {
		for (Terrain terrain : Terrain.values()) {
			Set<String> found = Fish.ALL.stream().filter(fish -> fish.shoals() && fish.terrains().contains(terrain)).map(fish -> name(fish.item())).collect(Collectors.toSet());
			test.assertTrue(found.equals(SHOALS.getOrDefault(terrain, Set.of())), terrain + "의 떼: " + found);
		}
		// 새로 더한 8종은 그물로만 잡는다
		Set<String> onlyNet = Fish.ALL.stream().filter(fish -> fish.method() == Fish.Method.NET).map(fish -> name(fish.item())).collect(Collectors.toSet());
		test.assertTrue(onlyNet.equals(Set.of("anchovy", "sardine", "sand_lance", "gizzard_shad", "saury", "sardinella", "krill", "paste_shrimp")), "그물로만 잡는 것: " + onlyNet);
		test.succeed();
	}

	/** 뜰채로 많이 떠서 잡힌 비율과 수를 센다. */
	@GameTest
	public void dipNetScoopsShoals(final GameTestHelper test) {
		sea(test, Biomes.WARM_OCEAN);
		int scoops = 6000, caught = 0;
		Map<String, Integer> found = new HashMap<>();
		Player player = player(test, ItemStack.EMPTY);
		for (int i = 0; i < scoops; i++) {
			ItemStack net = new ItemStack(NetContent.DIP_NET);
			player.setItemInHand(InteractionHand.MAIN_HAND, net);
			test.assertTrue(net.use(test.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "물을 떠야 한다");
			test.assertTrue(net.getDamageValue() == 1 && player.getCooldowns().isOnCooldown(net), "내구도가 1 줄고 잠시 쉬어야 한다");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			int count = 0;
			for (ItemStack stack : player.getInventory()) {
				if (!stack.isEmpty()) {
					found.merge(name(stack.getItem()), stack.getCount(), Integer::sum);
					count += stack.getCount();
				}
			}
			player.getInventory().clearContent();
			test.assertTrue(count <= DipNetItem.MOST, "한 번에 " + count + "마리");
			caught += count > 0 ? 1 : 0;
		}
		test.assertTrue(found.keySet().equals(SHOALS.get(Terrain.WARM_OCEAN)), "뜰채로 잡은 것: " + found);
		test.assertTrue(Math.abs(caught / (double)scoops - DipNetItem.CHANCE) < 0.025, "잡힌 비율: " + caught / (double)scoops);
		test.succeed();
	}

	@GameTest
	public void dipNetNeedsWater(final GameTestHelper test) {
		sea(test, Biomes.WARM_OCEAN);
		test.setBlock(SURFACE, Blocks.GLASS);
		ItemStack net = new ItemStack(NetContent.DIP_NET);
		Player player = player(test, net);
		test.assertTrue(net.use(test.getLevel(), player, InteractionHand.MAIN_HAND) == InteractionResult.PASS && net.getDamageValue() == 0, "땅은 뜰 수 없다");
		// 좁은 웅덩이에서는 잡히지 않는다
		for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 5, 4, 5)) {
			test.setBlock(pos, pos.getX() == 3 && pos.getZ() == 3 ? Blocks.WATER : Blocks.GLASS);
		}
		for (int i = 0; i < 500; i++) {
			new ItemStack(NetContent.DIP_NET).use(test.getLevel(), player, InteractionHand.MAIN_HAND);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		test.assertTrue(player.getInventory().isEmpty(), "물이 적으면 잡히지 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void wornOutCastingNetStillNeedsRest(final GameTestHelper test) {
		ItemStack last = new ItemStack(NetContent.CASTING_NET);
		last.setDamageValue(last.getMaxDamage() - 1);
		Player other = player(test, last);
		last.use(test.getLevel(), other, InteractionHand.MAIN_HAND);
		test.assertTrue(last.isEmpty() && other.getCooldowns().isOnCooldown(new ItemStack(NetContent.CASTING_NET)), "마지막으로 던진 뒤에도 다른 그물을 바로 던질 수 없어야 한다");
		test.succeed();
	}

	/** 그물을 실제로 던져 물에 떨어질 때까지 기다린다. */
	@GameTest(maxTicks = 100)
	public void castingNetCatchesWhereItLands(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		int throwsMade = 200;
		Player player = player(test, ItemStack.EMPTY);
		for (int i = 0; i < throwsMade; i++) {
			ItemStack net = new ItemStack(NetContent.CASTING_NET);
			player.setItemInHand(InteractionHand.MAIN_HAND, net);
			net.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
			test.assertTrue(net.getDamageValue() == 1 && net.getCount() == 1 && player.getCooldowns().isOnCooldown(net), "그물은 손에 남고 잠시 쉬어야 한다");
		}
		AABB around = new AABB(test.absolutePos(SURFACE)).inflate(10);
		test.assertTrue(test.getLevel().getEntitiesOfClass(ThrownNet.class, around).size() == throwsMade, "그물이 날아가야 한다");
		test.runAfterDelay(30, () -> {
			test.assertTrue(test.getLevel().getEntitiesOfClass(ThrownNet.class, around).isEmpty(), "물에 닿은 그물은 사라져야 한다");
			Map<String, Integer> found = new HashMap<>();
			for (ItemEntity entity : test.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
				found.merge(name(entity.getItem().getItem()), entity.getItem().getCount(), Integer::sum);
				entity.discard();
			}
			double each = found.values().stream().mapToInt(Integer::intValue).sum() / (double)throwsMade;
			double expected = ThrownNet.CHANCE * (ThrownNet.LEAST + ThrownNet.MOST) / 2;
			test.assertTrue(SHOALS.get(Terrain.OCEAN).containsAll(found.keySet()) && found.size() >= 5, "투망으로 잡은 것: " + found + ", 바이옴: " + test.getLevel().getBiome(test.absolutePos(SURFACE)).unwrapKey().orElseThrow());
			test.assertTrue(Math.abs(each - expected) < 0.7, "한 번 던져 평균 " + expected + "마리여야 하는데 " + each);
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void castingNetOnLandCatchesNothing(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		for (BlockPos pos : BlockPos.betweenClosed(0, 5, 0, 6, 5, 6)) {
			test.setBlock(pos, Blocks.STONE);
		}
		ItemStack net = new ItemStack(NetContent.CASTING_NET);
		Player player = player(test, net);
		for (int i = 0; i < 20; i++) {
			net.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
		}
		test.runAfterDelay(30, () -> {
			AABB around = new AABB(test.absolutePos(SURFACE)).inflate(10);
			test.assertTrue(test.getLevel().getEntitiesOfClass(ThrownNet.class, around).isEmpty() && pickUp(test).isEmpty(), "땅에 떨어진 그물은 빈손으로 사라져야 한다");
			test.succeed();
		});
	}

	@GameTest
	public void fishingNetFillsAndEmpties(final GameTestHelper test) {
		sea(test, Biomes.COLD_OCEAN);
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		BlockState empty = block(NetContent.FISHING_NET).defaultBlockState();
		int ticks = 0;
		Map<String, Integer> found = new HashMap<>();
		for (int i = 0; i < 300; i++) {
			level.setBlockAndUpdate(pos, empty);
			test.useBlock(SURFACE, player(test, ItemStack.EMPTY));
			test.assertTrue(level.getBlockState(pos) == empty && pickUp(test).isEmpty(), "빈 그물에서는 나올 것이 없다");
			while (level.getBlockState(pos).getValue(GatheringBlock.FILL) < GatheringBlock.FULL) {
				test.assertTrue(level.getBlockState(pos).isRandomlyTicking() && ticks < 100000, "그물이 차야 한다");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
				ticks++;
			}
			// 반은 우클릭으로 거두고, 반은 부순다
			if (i % 2 == 0) {
				test.useBlock(SURFACE, player(test, ItemStack.EMPTY));
				test.assertTrue(level.getBlockState(pos) == empty, "거두면 빈 그물로 돌아가야 한다");
			} else {
				level.destroyBlock(pos, true);
			}
			Map<String, Integer> got = pickUp(test);
			test.assertTrue(got.getOrDefault("fishing_net", 0) == i % 2, "부술 때만 그물이 나온다: " + got);
			got.remove("fishing_net");
			int count = got.values().stream().mapToInt(Integer::intValue).sum();
			test.assertTrue(count >= 6 && count <= 12, "가득 찬 그물에서는 6~12마리다: " + got);
			got.forEach((fish, number) -> found.merge(fish, number, Integer::sum));
		}
		test.assertTrue(found.keySet().equals(SHOALS.get(Terrain.COLD_OCEAN)), "그물에 걸린 것: " + found);
		// 세 단계가 차는 데 평균 9번
		test.assertTrue(Math.abs(ticks / 300.0 - 9) < 1.5, "그물이 차는 데 걸린 무작위 틱: " + ticks / 300.0);
		test.succeed();
	}

	private static void neverFills(final GameTestHelper test, final Item item, final String why) {
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		level.setBlockAndUpdate(pos, block(item).defaultBlockState());
		for (int i = 0; i < 500; i++) {
			level.getBlockState(pos).randomTick(level, pos, level.getRandom());
		}
		test.assertTrue(level.getBlockState(pos).getValue(GatheringBlock.FILL) == 0, item + ": " + why);
	}

	@GameTest
	public void nothingShoalsInTheSwamp(final GameTestHelper test) {
		sea(test, Biomes.SWAMP);
		neverFills(test, NetContent.FISHING_NET, "늪에는 떼로 다니는 것이 없다");
		neverFills(test, NetContent.SPAWNING_STRAW, "늪에는 날치가 없다");
		test.succeed();
	}

	@GameTest
	public void strawGathersRoeOnlyInWarmSeas(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		neverFills(test, NetContent.SPAWNING_STRAW, "보통 바다에는 날치가 없다");
		test.setBiome(Biomes.LUKEWARM_OCEAN);
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(SURFACE);
		BlockState empty = block(NetContent.SPAWNING_STRAW).defaultBlockState();
		test.setBlock(SURFACE.above(), Blocks.WATER);
		neverFills(test, NetContent.SPAWNING_STRAW, "물속에 잠기면 알이 붙지 않는다");
		test.setBlock(SURFACE.above(), Blocks.AIR);
		int ticks = 0;
		for (int i = 0; i < 300; i++) {
			level.setBlockAndUpdate(pos, empty);
			while (level.getBlockState(pos).getValue(GatheringBlock.FILL) < GatheringBlock.FULL) {
				test.assertTrue(ticks < 100000, "알이 붙어야 한다");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
				ticks++;
			}
			test.useBlock(SURFACE, player(test, ItemStack.EMPTY));
			test.assertTrue(level.getBlockState(pos) == empty, "거두면 짚단이 남아야 한다");
			Map<String, Integer> got = pickUp(test);
			test.assertTrue(got.keySet().equals(Set.of("flying_fish_roe")) && got.get("flying_fish_roe") >= 3 && got.get("flying_fish_roe") <= 6, "날치알은 3~6개다: " + got);
		}
		double expected = Seasons.at(level, pos) == null ? 15 : 10;
		test.assertTrue(Math.abs(ticks / 300.0 - expected) < 2, "알이 다 붙는 데 무작위 틱 " + expected + "번이어야 하는데 " + ticks / 300.0);
		test.assertTrue(new ItemStack(NetContent.FLYING_FISH_ROE).has(DataComponents.FOOD), "날치알은 먹을 수 있어야 한다");
		test.succeed();
	}

	/** 수면에 띄운 다음 아래와 옆으로 이어 친다. */
	@GameTest
	public void hangNetsLikeAWall(final GameTestHelper test) {
		sea(test, Biomes.OCEAN);
		Block net = block(NetContent.FISHING_NET);
		BooleanProperty top = (BooleanProperty)net.getStateDefinition().getProperty("top");
		Player player = player(test, new ItemStack(NetContent.FISHING_NET, 9));
		player.setYRot(Direction.EAST.toYRot());
		player.getMainHandItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
		player.setYRot(Direction.SOUTH.toYRot());
		extend(test, player, Direction.DOWN);
		extend(test, player, Direction.EAST);
		for (BlockPos pos : List.of(SURFACE, SURFACE.below(), SURFACE.east())) {
			BlockState state = test.getBlockState(pos);
			test.assertTrue(state.is(net) && state.getValue(FloatingBlock.AXIS) == Direction.Axis.X, "이어 친 그물은 같은 방향이어야 한다: " + state);
			test.assertTrue(state.getValue(top) == (pos.getY() == SURFACE.getY()), "부표는 맨 윗줄에만 있어야 한다: " + state);
		}
		test.assertTrue(player.getMainHandItem().getCount() == 6, "3개를 써야 한다");
		test.getLevel().destroyBlock(test.absolutePos(SURFACE), false);
		test.assertTrue(test.getBlockState(SURFACE).is(Blocks.WATER) && test.getBlockState(SURFACE.below()).getValue(top), "위의 그물을 걷으면 아래 그물에 부표가 생겨야 한다");
		test.succeed();
	}

	private static void extend(final GameTestHelper test, final Player player, final Direction face) {
		BlockPos pos = test.absolutePos(SURFACE);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)));
	}

	@GameTest
	public void craftNets(final GameTestHelper test) {
		Item s = Items.STRING, i = Items.STICK, n = Items.IRON_NUGGET, h = Items.HAY_BLOCK;
		crafts(test, NetContent.DIP_NET, 1, null, s, s, null, i, s, i, null, null);
		crafts(test, NetContent.CASTING_NET, 1, n, s, n, s, s, s, n, s, n);
		crafts(test, NetContent.FISHING_NET, 3, s, s, s, s, s, s, i, null, i);
		// 건초 더미 두 개는 어디에 놓아도 된다
		crafts(test, NetContent.SPAWNING_STRAW, 8, h, h, null, null, null, null, null, null, null);
		crafts(test, NetContent.SPAWNING_STRAW, 8, h, null, null, null, null, null, null, null, h);
		test.succeed();
	}

	private static void crafts(final GameTestHelper test, final Item result, final int count, final Item... items) {
		CraftingInput input = CraftingInput.of(3, 3, Arrays.stream(items).map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList());
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).orElseThrow(() -> new IllegalStateException(result + "의 조합법이 없다")).value().assemble(input);
		test.assertTrue(made.is(result) && made.getCount() == count, result + "이 " + count + "개 나와야 한다: " + made);
	}
}
