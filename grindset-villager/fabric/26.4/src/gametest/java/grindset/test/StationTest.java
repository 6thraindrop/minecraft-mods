package grindset.test;

import static grindset.test.TestKit.silver;
import static grindset.test.TestKit.gold;
import static grindset.test.TestKit.craft;
import static grindset.test.TestKit.expect;
import static grindset.test.RegistryTest.book;

import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.SimpleLiving;
import grindset.station.GuardPostBlockEntity;
import grindset.station.Station;
import grindset.station.StationBlockEntity;
import grindset.station.StationBlockEntity.Status;
import grindset.station.StationContent;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 경계소, 식량창고, 보금자리, 쉼터가 실제로 틱이 흐르는 동안 일하는지 확인한다. */
public class StationTest {
	private static final int DAY = 24000;
	private static final int MORNING = 1000;

	/** 시험 하나가 쓰는 평지. 가운데에 시험할 블록이 있다. 다른 시험의 땅과 겹치지 않게 반대쪽 먼 곳을 쓴다. */
	private static final class Land {
		private final GameTestHelper test;
		private final ServerLevel level;
		private final BlockPos middle;
		private final List<Villager> villagers = new ArrayList<>();

		private Land(final GameTestHelper test, final int number, final Block block) {
			this.test = test;
			this.level = test.getLevel();
			BlockPos base = test.absolutePos(BlockPos.ZERO);
			int x = base.getX();
			int z = base.getZ() - 20000 - number * 1000;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					this.level.setChunkForced((x >> 4) + dx, (z >> 4) + dz, true);
					this.level.getChunk((x >> 4) + dx, (z >> 4) + dz);
				}
			}

			this.middle = this.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
			this.level.setBlockAndUpdate(this.middle, block.defaultBlockState());
			long day = this.level.getOverworldClockTime() / DAY;
			this.level.getServer().clockManager().setTotalTicks(this.level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), day * DAY + MORNING);
		}

		private BlockPos at(final int dx, final int dy, final int dz) {
			return this.middle.offset(dx, dy, dz);
		}

		private void set(final int dx, final int dy, final int dz, final BlockState state) {
			this.level.setBlockAndUpdate(this.at(dx, dy, dz), state);
		}

		private GlobalPos home() {
			return GlobalPos.of(this.level.dimension(), this.middle);
		}

		private StationBlockEntity station() {
			return (StationBlockEntity)this.level.getBlockEntity(this.middle);
		}

		private int count(final Item item) {
			return this.station().countItem(item);
		}

		private Villager villager(final int dx, final int dz) {
			Villager villager = TestKit.VILLAGER.create(this.level, EntitySpawnReason.COMMAND);
			villager.snapTo(Vec3.atBottomCenterOf(this.at(dx, 0, dz)));
			this.level.addFreshEntity(villager);
			this.villagers.add(villager);
			return villager;
		}

		private Villager farmer(final int dx, final int dz) {
			Villager farmer = this.villager(dx, dz);
			TestKit.profession(this.test, farmer, VillagerProfession.FARMER);
			farmer.setVillagerXp(1);
			this.register(farmer, CardItem.Result.ADDED);
			return farmer;
		}

		private void register(final Villager villager, final CardItem.Result wanted) {
			CardItem.Result result = CardItem.toggle(this.level, this.home(), villager);
			expect(this.test, result == wanted, wanted + " 이어야 하는데 " + result);
		}

		private <T extends Entity> List<T> nearby(final Class<T> type) {
			return this.level.getEntitiesOfClass(type, new AABB(this.middle).inflate(30));
		}

		/** 퇴비통을 가운데 둔 밭. 퇴비통 높이에 작물이 있고 그 아래가 경작지다. */
		private void field(final int cx, final int cz, final int radius, final BlockState crop) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (dx != 0 || dz != 0) {
						this.set(cx + dx, -1, cz + dz, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7));
						this.set(cx + dx, 0, cz + dz, crop);
					}
				}
			}

			this.set(cx, -1, cz, Blocks.WATER.defaultBlockState());
			this.set(cx, 0, cz, Blocks.COMPOSTER.defaultBlockState());
		}

		private int ripe(final int cx, final int cz, final int radius) {
			int ripe = 0;
			for (BlockPos pos : BlockPos.betweenClosed(this.at(cx - radius, 0, cz - radius), this.at(cx + radius, 0, cz + radius))) {
				BlockState state = this.level.getBlockState(pos);
				ripe += state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) ? 1 : 0;
			}

			return ripe;
		}

		private void close() {
			book(this.test).removeAll(this.home());
			this.villagers.forEach(Entity::discard);
			this.level.setBlockAndUpdate(this.middle, Blocks.AIR.defaultBlockState());
			this.nearby(ItemEntity.class).forEach(Entity::discard);
			this.test.succeed();
		}
	}

	private static BlockState ripe(final Block crop) {
		return ((CropBlock)crop).getStateForAge(((CropBlock)crop).getMaxAge());
	}

	private static Block block(final String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name));
	}

	/** 화면 제목에 나오는 상태의 언어 열쇠. */
	private static String statusText(final Land land) {
		var title = (net.minecraft.network.chat.contents.TranslatableContents)land.station().getDisplayName().getContents();
		return ((net.minecraft.network.chat.contents.TranslatableContents)((net.minecraft.network.chat.Component)title.getArgs()[3]).getContents()).getKey();
	}

	private static boolean resting(final Villager villager) {
		return ((SimpleLiving)villager).grindset$life().isResting();
	}

	@GameTest
	public void crafting(final GameTestHelper test) {
		Item gold = gold();
		Item air = Items.AIR;
		Item bed = block("red_bed").asItem();
		Item blue = block("blue_bed").asItem();
		Item bread = Items.BREAD;
		Item dirt = Blocks.DIRT.asItem();
		// 경계소의 윗줄과 식량창고의 가운뎃줄은 어떤 순서로 놓아도 된다
		for (int[] order : new int[][]{{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}}) {
			Item[] top = {Items.OAK_BOAT, Items.CHEST, gold};
			expectBlock(test, StationContent.BLOCKS.get(Station.GUARD_POST),
				craft(test, top[order[0]], top[order[1]], top[order[2]], Items.LECTERN, Items.BARREL, Items.LECTERN, bed, blue, bed));
			Item[] middle = {Items.CHEST, Items.COMPOSTER, Items.WATER_BUCKET};
			expectBlock(test, StationContent.BLOCKS.get(Station.GRANARY),
				craft(test, air, gold, air, middle[order[0]], middle[order[1]], middle[order[2]], dirt, dirt, dirt));
		}

		expect(test, craft(test, bed, blue, bed, Items.LECTERN, Items.BARREL, Items.LECTERN, Items.OAK_BOAT, Items.CHEST, gold).isEmpty(), "경계소의 침대는 아랫줄이어야 한다");
		expectBlock(test, StationContent.BLOCKS.get(Station.FAMILY_HOME), craft(test, bread, bread, bread, bread, gold, bread, bed, blue, bed));
		expectBlock(test, StationContent.SHELTER, craft(test, bed, bed, bed, bed, silver(), blue, bed, bed, bed));
		test.succeed();
	}

	private static void expectBlock(final GameTestHelper test, final Block block, final ItemStack made) {
		expect(test, made.is(block.asItem()) && made.getCount() == 1, block + "을 만들어야 한다: " + made);
		List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), test.getLevel(), test.absolutePos(BlockPos.ZERO), null, null, ItemStack.EMPTY);
		expect(test, drops.size() == 1 && drops.getFirst().is(block.asItem()), "부수면 하나가 나와야 한다: " + drops);
		expect(test, block.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "도끼로 빨리 부서져야 한다");
	}

	@GameTest(maxTicks = 300, environment = "grindset_villager_test:stations")
	public void shelterKeepsAnyoneStill(final GameTestHelper test) {
		Land land = new Land(test, 0, StationContent.SHELTER);
		Villager jobless = land.villager(3, 0);
		Villager nitwit = land.villager(-3, 0);
		TestKit.profession(test, nitwit, VillagerProfession.NITWIT);
		Villager baby = land.villager(0, 3);
		baby.setAge(-DAY);
		for (Villager villager : land.villagers) {
			land.register(villager, CardItem.Result.ADDED);
		}

		// 빈 작업대가 옆에 있어도 직업을 얻지 않는다
		land.set(4, 0, 0, Blocks.COMPOSTER.defaultBlockState());
		Vec3 start = jobless.position();
		test.runAtTickTime(200, () -> {
			expect(test, land.villagers.stream().allMatch(StationTest::resting), "모두 쉬어야 한다");
			expect(test, jobless.position().distanceTo(start) < 0.1 && !Job.FARMER.isJobOf(jobless), "걷거나 직업을 얻지 않아야 한다");
			expect(test, baby.getAge() > -DAY + 100, "아기는 쉬면서도 자라야 한다: " + baby.getAge());
			land.level.setBlockAndUpdate(land.middle, Blocks.AIR.defaultBlockState());
			expect(test, book(test).members(land.home()).isEmpty(), "부수면 등록이 풀려야 한다");
		});
		test.runAtTickTime(210, () -> {
			expect(test, land.villagers.stream().noneMatch(StationTest::resting), "풀리면 바닐라로 돌아가야 한다");
			land.close();
		});
	}

	@GameTest(maxTicks = 2400, environment = "grindset_villager_test:stations")
	public void guardPostSummonsOneGolemAtATime(final GameTestHelper test) {
		Land land = new Land(test, 1, StationContent.BLOCKS.get(Station.GUARD_POST));
		Villager baby = land.villager(5, 5);
		baby.setAge(-DAY);
		land.register(baby, CardItem.Result.WRONG_JOB);
		land.register(land.villager(3, 0), CardItem.Result.ADDED);
		land.register(land.villager(-3, 0), CardItem.Result.ADDED);
		var post = (GuardPostBlockEntity)land.level.getBlockEntity(land.middle);
		int start = 700;
		int first = start + GuardPostBlockEntity.PERIOD;
		test.runAtTickTime(start, () -> {
			expect(test, land.nearby(IronGolem.class).isEmpty() && post.status(land.level) == Status.NEEDS_VILLAGERS, "두 명으로는 부르지 않아야 한다");
			land.register(land.villager(0, 3), CardItem.Result.ADDED);
			land.register(land.villager(0, -3), CardItem.Result.FULL);
			land.set(0, 2, 0, Blocks.STONE.defaultBlockState());
		});
		test.runAtTickTime(first + 60, () -> {
			expect(test, land.nearby(IronGolem.class).isEmpty() && post.status(land.level) == Status.NO_ROOM, "위가 막히면 기다려야 한다: " + post.status(land.level));
			land.set(0, 2, 0, Blocks.AIR.defaultBlockState());
		});
		test.runAtTickTime(first + 100, () -> {
			List<IronGolem> golems = land.nearby(IronGolem.class);
			expect(test, golems.size() == 1 && golems.getFirst().getY() >= land.middle.getY(), "골렘 하나를 불러야 한다: " + golems);
			golems.getFirst().setNoAi(true);
			golems.getFirst().snapTo(Vec3.atBottomCenterOf(land.at(0, 1, 0)));
		});
		test.runAtTickTime(first + 100 + GuardPostBlockEntity.PERIOD + 100, () -> {
			expect(test, land.nearby(IronGolem.class).size() == 1 && post.status(land.level) == Status.GUARDED, "골렘이 있으면 더 부르지 않아야 한다: " + post.status(land.level));
			var saved = post.saveWithFullMetadata(land.level.registryAccess());
			var loaded = BlockEntity.loadStatic(land.middle, post.getBlockState(), saved, land.level.registryAccess());
			expect(test, loaded.saveWithFullMetadata(land.level.registryAccess()).equals(saved) && saved.contains("Golem"), "저장해야 한다: " + saved);
			land.nearby(IronGolem.class).forEach(Entity::discard);
		});
		test.runAtTickTime(first + 100 + GuardPostBlockEntity.PERIOD + 240, () -> {
			expect(test, land.nearby(IronGolem.class).size() == 1, "골렘이 사라지면 새로 불러야 한다");
			land.nearby(IronGolem.class).forEach(Entity::discard);
			land.close();
		});
	}

	@GameTest(maxTicks = 5000, environment = "grindset_villager_test:stations")
	public void farmerWorksTheWholeField(final GameTestHelper test) {
		Land land = new Land(test, 2, StationContent.BLOCKS.get(Station.GRANARY));
		// 맡은 밭보다 한 칸 넓게 심어 범위를 확인한다
		land.field(12, 0, Station.FIELD + 1, ripe(Blocks.WHEAT));
		int outside = 17 * 17 - 15 * 15;
		int all = land.ripe(12, 0, Station.FIELD + 1);
		land.set(12, 0, 2, Blocks.AIR.defaultBlockState());
		land.set(13, 0, 2, Blocks.AIR.defaultBlockState());
		Villager farmer = land.farmer(2, 0);
		long start = land.level.getGameTime();
		double[] longestStep = {0};
		Vec3[] last = {farmer.position()};
		test.onEachTick(() -> {
			longestStep[0] = Math.max(longestStep[0], farmer.position().distanceTo(last[0]));
			last[0] = farmer.position();
		});
		test.succeedWhen(() -> {
			int left = land.ripe(12, 0, Station.FIELD + 1);
			expect(test, left <= outside && land.count(Items.WHEAT) >= 15 * 15 - 3, "모두 거두어 가져다 놓아야 한다: " + left + ", 밀 " + land.count(Items.WHEAT));
			expect(test, all == 17 * 17 - 1 && left == outside, "맡은 15×15칸만 거두어야 한다: " + left);
			int empty = 0;
			for (BlockPos pos : BlockPos.betweenClosed(land.at(5, 0, -7), land.at(19, 0, 7))) {
				empty += land.level.getBlockState(pos).isAir() ? 1 : 0;
			}

			expect(test, empty == 0, "빈 경작지까지 모두 심어야 한다: " + empty);
			expect(test, land.nearby(ItemEntity.class).isEmpty(), "바닥에 흘리지 않아야 한다");
			expect(test, resting(farmer) && longestStep[0] > 0 && longestStep[0] < 1.0, "두뇌 없이 걸어 다녀야 한다: " + longestStep[0]);
			System.out.println("[villager-test] 농부 한 명이 15x15칸을 거두고 심은 시간(틱): " + (land.level.getGameTime() - start));
			land.close();
		});
	}

	@GameTest(maxTicks = 1500, environment = "grindset_villager_test:stations")
	public void farmPlantsFromStorageAndNeedsAComposterEach(final GameTestHelper test) {
		Land land = new Land(test, 3, StationContent.BLOCKS.get(Station.GRANARY));
		Villager smith = land.villager(4, 4);
		TestKit.profession(test, smith, VillagerProfession.ARMORER);
		land.register(smith, CardItem.Result.WRONG_JOB);
		// 직업을 잃고 퇴비통을 먼저 차지하지 않게 치운다
		smith.discard();
		Villager one = land.farmer(2, 0);
		Villager two = land.farmer(-2, 0);
		land.station().setItem(0, new ItemStack(Items.CARROT, 40));
		land.station().setItem(1, new ItemStack(Items.DIAMOND, 3));
		test.runAtTickTime(130, () -> {
			expect(test, land.station().status(land.level) == Status.NEEDS_COMPOSTER, "퇴비통이 없으면 알려야 한다: " + land.station().status(land.level));
			land.field(7, 0, 2, Blocks.AIR.defaultBlockState());
		});
		test.runAtTickTime(1300, () -> {
			int carrots = 0;
			for (BlockPos pos : BlockPos.betweenClosed(land.at(5, 0, -2), land.at(9, 0, 2))) {
				carrots += land.level.getBlockState(pos).is(Blocks.CARROTS) ? 1 : 0;
			}

			expect(test, carrots == 24, "블록에 든 씨앗으로 빈 밭을 채워야 한다: " + carrots);
			int kept = land.count(Items.CARROT) + one.getInventory().countItem(Items.CARROT) + two.getInventory().countItem(Items.CARROT);
			expect(test, kept == 16 && land.count(Items.DIAMOND) == 3, "씨앗이 늘거나 줄지 않아야 한다: " + kept);
			boolean oneWorks = one.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE);
			expect(test, oneWorks != two.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE), "퇴비통 하나에는 한 명만 일해야 한다");
			Villager idle = oneWorks ? two : one;
			expect(test, idle.distanceToSqr(Vec3.atCenterOf(land.middle)) < 9, "퇴비통이 없는 농부는 서 있어야 한다");
			land.close();
		});
	}

	/** 울타리 너머의 작물 때문에 멈추지 않고, 가득 차면 물건을 잃지 않고 기다린다. */
	@GameTest(maxTicks = 2500, environment = "grindset_villager_test:stations")
	public void farmerSkipsBlockedCropsAndWaitsWhenFull(final GameTestHelper test) {
		Land land = new Land(test, 4, StationContent.BLOCKS.get(Station.GRANARY));
		land.field(9, 0, 2, ripe(Blocks.POTATOES));
		// 울타리로 두 칸 두껍게 막은 작물
		land.set(9, -1, -6, Blocks.FARMLAND.defaultBlockState());
		land.set(9, 0, -6, ripe(Blocks.WHEAT));
		for (BlockPos pos : BlockPos.betweenClosed(land.at(6, 0, -9), land.at(12, 0, -3))) {
			if (land.level.getBlockState(pos).isAir()) {
				land.level.setBlockAndUpdate(pos, Blocks.OAK_FENCE.defaultBlockState());
			}
		}

		for (int slot = 0; slot < StationBlockEntity.SIZE; slot++) {
			land.station().setItem(slot, new ItemStack(Items.STONE, 64));
		}

		Villager farmer = land.farmer(2, 0);
		test.runAtTickTime(1200, () -> {
			expect(test, land.ripe(9, 0, 2) == 0 && land.ripe(9, -6, 0) == 1, "갈 수 있는 작물만 거두어야 한다: " + land.ripe(9, 0, 2) + ", " + land.ripe(9, -6, 0));
			expect(test, land.station().status(land.level) == Status.FULL && land.count(Items.POTATO) == 0, "가득 찼다고 알려야 한다");
			expect(test, farmer.getInventory().countItem(Items.POTATO) >= 24 && land.nearby(ItemEntity.class).isEmpty(), "들고 기다려야 한다");
			land.station().clearContent();
		});
		test.runAtTickTime(1600, () -> {
			expect(test, land.count(Items.POTATO) >= 24 && farmer.getInventory().isEmpty(), "자리가 나면 가져다 놓아야 한다: " + land.count(Items.POTATO));
			land.close();
		});
	}

	@GameTest(maxTicks = 1200, environment = "grindset_villager_test:stations")
	public void familyHomeNeedsFoodAndABed(final GameTestHelper test) {
		Land land = new Land(test, 5, StationContent.BLOCKS.get(Station.FAMILY_HOME));
		Villager one = land.villager(3, 0);
		Villager two = land.villager(-3, 0);
		land.register(one, CardItem.Result.ADDED);
		expect(test, statusText(land).endsWith("needs_villagers"), "한 명이면 모자라다고 알려야 한다: " + statusText(land));
		land.register(two, CardItem.Result.ADDED);
		expect(test, statusText(land).endsWith("waiting"), "다 등록했으면 기다린다고 알려야 한다: " + statusText(land));
		var station = land.station();
		expect(test, station.canPlaceItem(0, new ItemStack(Items.BREAD)) && !station.canPlaceItem(0, new ItemStack(Items.STONE)), "깔때기로는 음식만 들어가야 한다");
		// 종류만 맞으면 바닐라 주민이 먹지 않던 것도 된다
		expect(test, station.canPlaceItem(0, new ItemStack(Items.GOLDEN_CARROT)) && station.canPlaceItem(0, new ItemStack(Items.BEETROOT)), "채소는 모두 들어가야 한다");
		expect(test, !station.canPlaceItem(0, new ItemStack(Items.APPLE)) && !station.canPlaceItem(0, new ItemStack(Items.COOKED_BEEF)), "빵과 채소가 아니면 들어가지 않아야 한다");
		station.setItem(4, new ItemStack(Items.BREAD, 5));
		expect(test, !station.canTakeItem(station, 4, station.getItem(4)), "음식이 깔때기로 빠지면 안 된다");
		test.runAtTickTime(110, () -> {
			expect(test, station.status(land.level) == Status.NEEDS_FOOD, "빵 5개로는 모자라야 한다: " + station.status(land.level));
			station.setItem(4, new ItemStack(Items.BREAD, 20));
			expect(test, station.status(land.level) == Status.NEEDS_BED, "침대가 필요하다고 알려야 한다: " + station.status(land.level));
		});
		test.runAtTickTime(250, () -> {
			expect(test, land.nearby(Villager.class).size() == 2 && land.count(Items.BREAD) == 20, "침대 없이 태어나거나 음식이 줄면 안 된다");
			land.level.setBlock(land.at(5, 0, 5), block("red_bed").defaultBlockState(), 18);
			land.level.setBlock(land.at(5, 0, 4), block("red_bed").defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 18);
		});
		test.runAtTickTime(400, () -> {
			List<Villager> babies = land.nearby(Villager.class).stream().filter(Villager::isBaby).toList();
			land.villagers.addAll(babies);
			expect(test, babies.size() == 1 && land.count(Items.BREAD) == 14, "빵 6개로 한 명이 태어나야 한다: " + babies.size() + ", " + land.count(Items.BREAD));
			expect(test, one.getAge() > 5000 && two.getAge() > 5000, "부모는 5분 쉬어야 한다: " + one.getAge());
			expect(test, babies.getFirst().getBrain().hasMemoryValue(MemoryModuleType.HOME), "아기가 침대를 차지해야 한다");
			one.setAge(0);
			two.setAge(0);
		});
		test.runAtTickTime(600, () -> {
			expect(test, land.nearby(Villager.class).size() == 3 && station.status(land.level) == Status.NEEDS_BED, "침대 하나로는 한 명만 태어나야 한다: " + station.status(land.level));
			land.close();
		});
	}
}
