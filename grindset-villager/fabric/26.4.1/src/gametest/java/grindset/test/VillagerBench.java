package grindset.test;

import grindset.registry.Job;
import grindset.village.FastVillager;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 주민 100명의 틱 시간을 잰다. 환경 변수 VILLAGER_BENCH가 있을 때만 돌고, 평소 시험에서는 바로 끝난다.
 * 바닐라 계산과 최적화한 계산을 번갈아 재서 컴퓨터 상태가 바뀌는 영향을 줄인다.
 * VILLAGER_BENCH=village는 침대와 작업대가 있는 열린 마을, hall은 한 칸씩 갇혀 있고 침대에 갈 수 없는 거래소다.
 */
public class VillagerBench {
	private static final String SCENE = System.getenv("VILLAGER_BENCH");
	private static final int COUNT = 100;
	private static final int WARM_UP = 400;
	private static final int MEASURE = 1000;
	private static final int ROUNDS = 8;
	private static final int WORK_TIME = 3000;
	private static final Block[] WORK_BLOCKS = {
		Blocks.COMPOSTER, Blocks.LECTERN, Blocks.BARREL, Blocks.LOOM, Blocks.SMOKER, Blocks.STONECUTTER, Blocks.FLETCHING_TABLE, Blocks.SMITHING_TABLE
	};
	private static final Job[] JOBS = {
		Job.FARMER, Job.LIBRARIAN, Job.FISHERMAN, Job.SHEPHERD, Job.BUTCHER, Job.MASON, Job.FLETCHER, Job.TOOLSMITH
	};
	private static long tickStart;
	private static long tickNanos;

	@GameTest(maxTicks = 200000)
	public void measure(final GameTestHelper test) {
		if (SCENE == null) {
			test.succeed();
			return;
		}

		ServerTickEvents.START_SERVER_TICK.register(server -> tickStart = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> tickNanos = System.nanoTime() - tickStart);
		ServerLevel level = test.getLevel();
		BlockPos corner = test.absolutePos(BlockPos.ZERO).offset(0, 0, 1000);
		for (int x = -4; x <= 8; x++) {
			for (int z = -4; z <= 8; z++) {
				level.setChunkForced((corner.getX() >> 4) + x, (corner.getZ() >> 4) + z, true);
				level.getChunk((corner.getX() >> 4) + x, (corner.getZ() >> 4) + z);
			}
		}

		BlockPos base = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, corner);
		boolean hall = SCENE.equals("hall");
		build(level, base, hall);
		List<Villager> villagers = new ArrayList<>();
		int[] tick = {0};
		int[] round = {0};
		long[] sum = {0};
		test.onEachTick(() -> {
			int now = tick[0]++;
			if (now == 0) {
				FastVillager.enabled = System.getenv("VILLAGER_ONLY_FAST") != null || round[0] % 2 == 1;
				level.getServer().clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), WORK_TIME);
				spawn(test, level, base, hall, villagers);
				sum[0] = 0;
			} else if (now > WARM_UP) {
				sum[0] += tickNanos;
			}

			if (now == WARM_UP + MEASURE) {
				System.out.printf("[villager-bench] %s %s %.3f ms/틱, 침대 %d, 작업대 %d%n", SCENE, FastVillager.enabled ? "최적화" : "바닐라", sum[0] / 1e6 / MEASURE,
					villagers.stream().filter(villager -> villager.getBrain().hasMemoryValue(MemoryModuleType.HOME)).count(),
					villagers.stream().filter(villager -> villager.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)).count());
				for (Villager villager : villagers) {
					for (var memory : List.of(MemoryModuleType.HOME, MemoryModuleType.JOB_SITE, MemoryModuleType.POTENTIAL_JOB_SITE, MemoryModuleType.MEETING_POINT)) {
						villager.releasePoi(memory);
					}

					villager.discard();
				}

				villagers.clear();
				tick[0] = 0;
				if (++round[0] == ROUNDS) {
					FastVillager.enabled = true;
					test.succeed();
				}
			}
		});
	}

	private static BlockPos home(final BlockPos base, final int index, final boolean hall) {
		return hall ? base.offset(index % 10 * 2, 0, index / 10 * 3) : base.offset(index % 10 * 6, 0, index / 10 * 6);
	}

	private static void build(final ServerLevel level, final BlockPos base, final boolean hall) {
		if (hall) {
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(19, 1, 29))) {
				level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			}
		}

		for (int i = 0; i < COUNT; i++) {
			BlockPos home = home(base, i, hall);
			if (hall) {
				level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(home.above(), Blocks.AIR.defaultBlockState());
			}

			level.setBlockAndUpdate(home.south(), WORK_BLOCKS[i % WORK_BLOCKS.length].defaultBlockState());
			BlockPos foot = hall ? base.offset(i % 10 * 2, 0, 34 + i / 10 * 3) : home.offset(3, 0, 1);
			var bed = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_bed")).defaultBlockState()
				.setValue(BedBlock.FACING, Direction.SOUTH);
			level.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 18);
			level.setBlock(foot.south(), bed.setValue(BedBlock.PART, BedPart.HEAD), 18);
		}

		for (int i = 0; i < 4; i++) {
			level.setBlockAndUpdate(base.offset(hall ? 24 : 15 + i % 2 * 24, 0, hall ? i * 4 : 15 + i / 2 * 24), Blocks.BELL.defaultBlockState());
		}
	}

	private static void spawn(final GameTestHelper test, final ServerLevel level, final BlockPos base, final boolean hall, final List<Villager> villagers) {
		for (int i = 0; i < COUNT; i++) {
			Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
			villager.snapTo(Vec3.atBottomCenterOf(home(base, i, hall)));
			TestKit.profession(test, villager, JOBS[i % JOBS.length].profession);
			// 두뇌는 만들 때의 직업을 따르므로 직업을 정한 뒤 새로 만든다
			villager.refreshBrain(level);
			villager.setVillagerXp(1);
			level.addFreshEntity(villager);
			villagers.add(villager);
		}
	}
}
