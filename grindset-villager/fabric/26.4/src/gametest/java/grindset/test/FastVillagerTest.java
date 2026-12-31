package grindset.test;

import static grindset.test.TestKit.expect;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import grindset.registry.Job;
import grindset.village.FastVillager;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.PoiCompetitorScan;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SecondaryPoiSensor;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 최적화한 계산을 끄고 켠 결과가 똑같은지 나란히 확인한다. */
public class FastVillagerTest {
	private static final Block[] SITES = {Blocks.COMPOSTER, Blocks.LECTERN, Blocks.BELL, Blocks.BARREL};

	/** 찾은 순서뿐 아니라 거르는 함수를 부른 순서도 같아야 한다. 바닐라는 그때마다 다음에 다시 찾을 시간을 정한다. */
	@GameTest
	public void searchFindsTheSame(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		PoiManager manager = level.getPoiManager();
		BlockPos center = test.absolutePos(BlockPos.ZERO).offset(0, 0, 3000).atY(60);
		Random random = new Random(7);
		List<BlockPos> placed = new ArrayList<>();
		for (int i = 0; i < 300; i++) {
			// 48칸 경계 안팎과 위아래로 고루 흩어 놓는다
			BlockPos pos = center.offset(random.nextInt(131) - 65, random.nextInt(131) - 65, random.nextInt(131) - 65);
			if (pos.getY() >= level.getMinY() && level.getBlockState(pos).isAir()) {
				level.setBlock(pos, SITES[i % SITES.length].defaultBlockState(), 18);
				placed.add(pos);
			}
		}

		for (int dx : new int[] {-48, 48}) {
			BlockPos edge = center.offset(dx, 0, 0);
			level.setBlock(edge, Blocks.COMPOSTER.defaultBlockState(), 18);
			placed.add(edge);
		}

		int longest = 0;
		for (int i = 0; i < 60; i++) {
			BlockPos from = i == 0 ? center : center.offset(random.nextInt(33) - 16, random.nextInt(81) - 40, random.nextInt(33) - 16);
			int kind = i % 3;
			Predicate<Holder<PoiType>> type = kind == 0 ? PoiType.NONE.negate() : kind == 1 ? heldSite(Job.FARMER) : heldSite(Job.LIBRARIAN);
			List<BlockPos> calls = new ArrayList<>();
			Predicate<BlockPos> filter = pos -> {
				calls.add(pos);
				return pos.getX() % 5 != 0;
			};
			PoiManager.Occupancy occupancy = i % 2 == 0 ? PoiManager.Occupancy.HAS_SPACE : PoiManager.Occupancy.ANY;
			List<Pair<Holder<PoiType>, BlockPos>> vanilla = manager.findAllClosestFirstWithType(type, filter, from, 48, occupancy).toList();
			List<BlockPos> vanillaCalls = List.copyOf(calls);
			calls.clear();
			List<Pair<Holder<PoiType>, BlockPos>> fast = FastVillager.findClosestFirst(manager, level, type, filter, from, 48, occupancy).toList();
			expect(test, vanilla.equals(fast), "찾은 결과가 달라졌다: " + vanilla.size() + ", " + fast.size());
			expect(test, vanillaCalls.equals(calls), "거르는 순서가 달라졌다: " + vanillaCalls.size() + ", " + calls.size());
			longest = Math.max(longest, vanilla.size());
		}

		expect(test, longest > 20, "비교할 것이 충분해야 한다: " + longest);
		placed.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
		test.succeed();
	}

	@GameTest
	public void sameVillagerKeepsTheWorkBlock(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		BlockPos site = test.absolutePos(new BlockPos(1, 2, 1));
		level.setBlockAndUpdate(site, Blocks.COMPOSTER.defaultBlockState());
		// 경험치, 직업(농부인지), 같은 작업대인지, 살아 있는지를 뒤섞는다
		Random random = new Random(11);
		int contested = 0;
		for (int round = 0; round < 60; round++) {
			List<Villager> villagers = new ArrayList<>();
			for (int i = 0; i < 6; i++) {
				villagers.add(test.spawnWithNoFreeWill(TestKit.VILLAGER, new BlockPos(3, 2, 3)));
			}

			int[] xp = random.ints(6, 0, 4).toArray();
			boolean[] farmer = new boolean[6];
			int[] where = random.ints(6, 0, 4).toArray();
			for (int i = 0; i < 6; i++) {
				farmer[i] = random.nextInt(4) != 0;
			}

			boolean known = round % 10 != 0;
			List<String> results = new ArrayList<>();
			for (boolean enabled : new boolean[] {false, true}) {
				for (int i = 0; i < 6; i++) {
					Villager villager = villagers.get(i);
					TestKit.profession(test, villager, farmer[i] ? Job.FARMER.profession : Job.LIBRARIAN.profession);
					villager.setVillagerXp(xp[i]);
					BlockPos pos = known ? site : site.above(5);
					if (where[i] == 0) {
						villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
					} else {
						villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), where[i] == 1 ? pos.east() : pos));
					}
				}

				Villager body = villagers.getFirst();
				body.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), known ? site : site.above(5)));
				body.getBrain().setMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES, new ArrayList<LivingEntity>(villagers));
				BehaviorControl<Villager> scan = with(enabled, PoiCompetitorScan::create);
				expect(test, scan.tryStart(level, body, level.getGameTime()), "확인이 돌아야 한다");
				results.add(villagers.stream().map(villager -> villager.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE) ? "O" : "X").toList().toString());
			}

			expect(test, results.get(0).equals(results.get(1)), "작업대를 지킨 주민이 달라졌다: " + results);
			contested += known && results.getFirst().contains("X") ? 1 : 0;
			villagers.forEach(Villager::discard);
		}

		expect(test, contested > 20, "다툼이 충분히 일어나야 한다: " + contested);
		level.setBlockAndUpdate(site, Blocks.AIR.defaultBlockState());
		test.succeed();
	}

	@GameTest
	public void onlyFarmersLookForFarmland(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		Villager villager = test.spawnWithNoFreeWill(TestKit.VILLAGER, new BlockPos(3, 2, 3));
		test.setBlock(new BlockPos(4, 1, 4), Blocks.FARMLAND);
		for (Job job : Job.values()) {
			if (!job.isAvailable()) {
				continue;
			}

			TestKit.profession(test, villager, job.profession);
			List<Object> found = new ArrayList<>();
			for (boolean enabled : new boolean[] {false, true}) {
				// 앞 직업의 기억이 남아 있어도 지워야 한다
				villager.getBrain().setMemory(MemoryModuleType.SECONDARY_JOB_SITE, List.of(GlobalPos.of(level.dimension(), BlockPos.ZERO)));
				found.add(with(enabled, () -> {
					// 감지기는 40틱에 한 번만 찾고, 처음 찾는 때는 버전마다 다르다
					SecondaryPoiSensor sensor = new SecondaryPoiSensor();
					for (int tick = 0; tick <= 40; tick++) {
						sensor.tick(level, villager);
					}

					return villager.getBrain().getMemory(MemoryModuleType.SECONDARY_JOB_SITE);
				}));
			}

			expect(test, found.get(0).equals(found.get(1)), job + "의 결과가 달라졌다: " + found);
			expect(test, found.get(1).toString().contains("Optional[") == (job == Job.FARMER), job + "가 찾은 경작지: " + found.get(1));
		}

		villager.discard();
		test.succeed();
	}

	/** 두뇌가 행동을 켜고 움직이는 순서를 적어 비교한다. 도중에 다른 행동을 켜고 끄거나 활동을 바꾸는 경우도 넣는다. */
	@GameTest
	public void behaviorsRunInTheSameOrder(final GameTestHelper test) {
		List<List<String>> logs = new ArrayList<>();
		for (boolean enabled : new boolean[] {false, true}) {
			logs.add(with(enabled, () -> {
				Villager villager = test.spawnWithNoFreeWill(TestKit.VILLAGER, new BlockPos(3, 2, 3));
				var brain = villager.getBrain();
				List<String> log = new ArrayList<>();
				brain.removeAllBehaviors();
				List<Recorder> all = new ArrayList<>();
				Function<Activity, ImmutableList<Pair<Integer, Recorder>>> make = activity -> {
					ImmutableList.Builder<Pair<Integer, Recorder>> pairs = ImmutableList.builder();
					for (int i = 0; i < 6; i++) {
						Recorder recorder = new Recorder(activity.getName() + i, i, log, all);
						all.add(recorder);
						pairs.add(Pair.of((i * 7 + 3) % 4, recorder));
					}

					return pairs.build();
				};
				brain.addActivity(Activity.CORE, make.apply(Activity.CORE), Set.of(), Set.of());
				brain.addActivity(Activity.IDLE, make.apply(Activity.IDLE), Set.of(), Set.of());
				brain.setCoreActivities(Set.of(Activity.CORE));
				brain.setActiveActivityIfPossible(Activity.IDLE);
				for (int tick = 0; tick < 12; tick++) {
					if (tick == 5) {
						brain.addActivity(Activity.WORK, make.apply(Activity.WORK), Set.of(), Set.of());
					}

					if (tick == 7) {
						all.get(2).onStart = () -> brain.setActiveActivityIfPossible(Activity.WORK);
					}

					log.add("틱 " + tick);
					brain.tick(test.getLevel(), villager);
				}

				brain.removeAllBehaviors();
				log.add("지움");
				brain.tick(test.getLevel(), villager);
				villager.discard();
				return log;
			}));
		}

		expect(test, logs.get(0).equals(logs.get(1)), "순서가 달라졌다:\n" + logs.get(0) + "\n" + logs.get(1));
		expect(test, logs.get(1).stream().anyMatch(line -> line.startsWith("work") && line.endsWith("켜짐")) && logs.get(1).getLast().equals("지움"), "모든 경우를 지나가야 한다: " + logs.get(1));
		test.succeed();
	}

	/** 등록하지 않은 주민이 실제 틱에서 직업, 작업대, 침대를 스스로 얻는지 확인한다. */
	@GameTest(maxTicks = 700, environment = "grindset_villager_test:settle")
	public void unregisteredVillagerSettlesDown(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		// 밤에는 자러 가느라 작업대로 가지 않는다. 시각을 바꾸는 다른 시험과 섞이지 않게 환경을 따로 둔다
		SimpleLifeTest.setTime(level, SimpleLifeTest.WORK_TIME);
		Villager villager = test.spawn(TestKit.VILLAGER, new BlockPos(2, 0, 2));
		// 옛 버전의 시험장에서는 바닥 속에 나올 수 있다
		villager.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(2, 0, 2))));
		// 평지의 바닥 높이. 공중에 뜬 작업대에는 바닐라 주민도 가지 못한다
		BlockPos site = new BlockPos(5, 0, 5);
		test.setBlock(site, Blocks.LECTERN);
		test.succeedWhen(() -> {
			var found = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
			expect(test, found.isPresent() && found.get().pos().equals(test.absolutePos(site)) && Job.LIBRARIAN.isJobOf(villager), "독서대를 찾아 사서가 되어야 한다: " + villager.blockPosition() + ", " + test.absolutePos(site) + ", " + villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE) + ", " + villager.getBrain().getActiveNonCoreActivity());
			villager.releasePoi(MemoryModuleType.JOB_SITE);
			villager.discard();
			test.setBlock(site, Blocks.AIR);
		});
	}

	private static Predicate<Holder<PoiType>> heldSite(final Job job) {
		return BuiltInRegistries.VILLAGER_PROFESSION.getValueOrThrow(job.profession).heldJobSite();
	}

	private static <T> T with(final boolean enabled, final java.util.function.Supplier<T> action) {
		FastVillager.enabled = enabled;
		try {
			return action.get();
		} finally {
			FastVillager.enabled = true;
		}
	}

	/** 번호에 따라 몇 틱 동안 움직이고, 어떤 것은 다른 행동을 멈춘다. */
	private static final class Recorder implements BehaviorControl<Villager> {
		private final String name;
		private final int number;
		private final List<String> log;
		private final List<Recorder> all;
		private Runnable onStart = () -> {};
		private Behavior.Status status = Behavior.Status.STOPPED;
		private int left;

		private Recorder(final String name, final int number, final List<String> log, final List<Recorder> all) {
			this.name = name;
			this.number = number;
			this.log = log;
			this.all = all;
		}

		@Override
		public Behavior.Status getStatus() {
			return this.status;
		}

		@Override
		public Set<MemoryModuleType<?>> getRequiredMemories() {
			return Set.of();
		}

		@Override
		public boolean tryStart(final ServerLevel level, final Villager body, final long timestamp) {
			this.log.add(this.name + " 켜짐");
			this.status = Behavior.Status.RUNNING;
			this.left = this.number;
			this.onStart.run();
			return true;
		}

		@Override
		public void tickOrStop(final ServerLevel level, final Villager body, final long timestamp) {
			this.log.add(this.name + " 움직임");
			if (this.number == 4) {
				this.all.get((this.all.indexOf(this) + 3) % this.all.size()).status = Behavior.Status.STOPPED;
			}

			if (this.left-- <= 0) {
				this.doStop(level, body, timestamp);
			}
		}

		@Override
		public void doStop(final ServerLevel level, final Villager body, final long timestamp) {
			this.log.add(this.name + " 꺼짐");
			this.status = Behavior.Status.STOPPED;
		}

		@Override
		public String debugString() {
			return this.name;
		}
	}
}
