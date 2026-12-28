package grindset.test;

import static grindset.test.TestKit.expect;
import static grindset.test.RegistryTest.book;

import grindset.registry.CardItem;
import grindset.registry.Job;
import grindset.registry.RegistryContent;
import grindset.registry.SimpleLife;
import grindset.registry.SimpleLiving;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 등록한 주민이 실제로 틱이 흐르는 동안 어떻게 지내는지 확인한다.
 * 시험끼리 작업대나 몹이 영향을 주지 않도록 시험마다 멀리 떨어진 평지를 쓴다.
 */
public class SimpleLifeTest {
	private static final int DAY = 24000;
	private static final int WORK_TIME = 3000;
	private static final int NIGHT = 18000;

	/** 시험 하나가 쓰는 평지. 가운데에 등록소가 있다. 시험용 월드는 실행 사이에 남으므로 매번 바뀌는 시험 자리를 기준으로 새 땅을 고른다. */
	private static final class Land {
		private final GameTestHelper test;
		private final ServerLevel level;
		private final int x;
		private final int z;
		private final BlockPos registry;
		private final Job job;

		private Land(final GameTestHelper test, final int number, final int chunks) {
			this(test, number, chunks, Job.FARMER);
		}

		private Land(final GameTestHelper test, final int number, final int chunks, final Job job) {
			this.test = test;
			this.job = job;
			this.level = test.getLevel();
			BlockPos base = test.absolutePos(BlockPos.ZERO);
			this.x = base.getX();
			this.z = base.getZ() + (number + 1) * 1000;
			for (int dx = -chunks; dx <= chunks; dx++) {
				for (int dz = -chunks; dz <= chunks; dz++) {
					this.level.setChunkForced((this.x >> 4) + dx, (this.z >> 4) + dz, true);
					this.level.getChunk((this.x >> 4) + dx, (this.z >> 4) + dz);
				}
			}

			this.registry = this.ground(0, 0);
			this.level.setBlockAndUpdate(this.registry, RegistryContent.BLOCKS.get(job).defaultBlockState());
		}

		private BlockPos ground(final int dx, final int dz) {
			return this.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(this.x + dx, 0, this.z + dz));
		}

		private GlobalPos home() {
			return GlobalPos.of(this.level.dimension(), this.registry);
		}

		private <T extends Mob> T spawn(final EntityType<T> type, final int dx, final int dz) {
			T mob = type.create(this.level, EntitySpawnReason.COMMAND);
			mob.snapTo(Vec3.atBottomCenterOf(this.ground(dx, dz)));
			mob.setPersistenceRequired();
			this.level.addFreshEntity(mob);
			return mob;
		}

		private net.minecraft.world.entity.Entity boat(final int dx) {
			var boat = EntityTypes.OAK_BOAT.create(this.level, EntitySpawnReason.COMMAND);
			boat.snapTo(Vec3.atBottomCenterOf(this.ground(dx, 0)));
			this.level.addFreshEntity(boat);
			return boat;
		}

		private Villager worker(final int dx, final int dz) {
			Villager villager = this.spawn(EntityTypes.VILLAGER, dx, dz);
			TestKit.profession(this.test, villager, this.job.profession);
			// 거래한 적이 없고 작업대도 없는 주민은 바닐라에서 직업을 잃는다
			villager.setVillagerXp(1);
			villager.getOffers().clear();
			villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.BREAD), 4, 0, 0.05F));
			// 바닐라는 반나절 동안 재입고하지 않은 주민의 횟수를 처음 한 번 되돌린다. 시험 월드의 시간에 따라 달라지지 않게 미리 겪게 한다
			villager.shouldRestock(this.level);
			return villager;
		}

		private Villager registered(final int dx, final int dz) {
			Villager villager = this.worker(dx, dz);
			CardItem.Result result = CardItem.toggle(this.level, this.home(), villager);
			expect(this.test, result == CardItem.Result.ADDED, "등록되어야 한다: " + result);
			return villager;
		}

		private double distance(final Villager villager) {
			return Math.sqrt(villager.distanceToSqr(Vec3.atCenterOf(this.registry)));
		}

		private void close(final Mob... mobs) {
			for (Mob mob : mobs) {
				mob.discard();
			}

			book(this.test).removeAll(this.home());
			this.test.succeed();
		}
	}

	private static SimpleLife life(final Villager villager) {
		return ((SimpleLiving)villager).grindset$life();
	}

	private static void setTime(final ServerLevel level, final int time) {
		long day = level.getOverworldClockTime() / DAY;
		level.getServer().clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), day * DAY + time);
	}

	private static MerchantOffer sellOut(final Villager villager) {
		MerchantOffer offer = villager.getOffers().getFirst();
		offer.setToOutOfStock();
		return offer;
	}

	@GameTest(maxTicks = 800, environment = "grindset_villager_test:restock")
	public void restocksAwayFromTheWorkBlock(final GameTestHelper test) {
		Land land = new Land(test, 0, 3);
		setTime(land.level, NIGHT);
		Villager villager = land.registered(4, 0);
		MerchantOffer offer = sellOut(villager);
		Vec3 start = villager.position();
		land.level.setBlockAndUpdate(land.ground(-10, 0), Blocks.COMPOSTER.defaultBlockState());
		test.runAtTickTime(150, () -> {
			expect(test, life(villager).isResting() && villager.getBrain().getRunningBehaviors().isEmpty(), "바닐라 두뇌가 멈춰 있어야 한다");
			expect(test, offer.isOutOfStock(), "밤에는 재입고하지 않아야 한다");
			setTime(land.level, WORK_TIME);
		});
		test.runAtTickTime(300, () -> {
			expect(test, !offer.isOutOfStock(), "일하는 시간에는 작업대에서 떨어져 있어도 재입고해야 한다");
			expect(test, villager.position().distanceTo(start) < 0.1, "걸어가지 않아야 한다: " + villager.position().distanceTo(start));
			sellOut(villager);
		});
		test.runAtTickTime(500, () -> {
			expect(test, offer.isOutOfStock(), "두 번째 재입고는 2분이 지나야 한다");
			land.close(villager);
		});
	}

	@GameTest(maxTicks = 800, environment = "grindset_villager_test:restock")
	public void restockNeedsAWorkBlockEach(final GameTestHelper test) {
		Land land = new Land(test, 1, 3);
		Villager one = land.registered(2, 0);
		Villager two = land.registered(-2, 0);
		sellOut(one);
		sellOut(two);
		land.level.setBlockAndUpdate(land.ground(0, 20), Blocks.COMPOSTER.defaultBlockState());
		// 다른 시험이 150틱에 낮으로 바꾼다
		test.runAtTickTime(300, () -> {
			expect(test, one.getOffers().getFirst().isOutOfStock() && two.getOffers().getFirst().isOutOfStock(), "20칸 떨어진 작업대로는 재입고하지 않아야 한다");
			land.level.setBlockAndUpdate(land.ground(0, 12), Blocks.COMPOSTER.defaultBlockState());
		});
		test.runAtTickTime(450, () -> {
			boolean first = one.getOffers().getFirst().isOutOfStock();
			expect(test, first != two.getOffers().getFirst().isOutOfStock(), "작업대 하나로는 한 명만 재입고해야 한다");
			land.level.setBlockAndUpdate(land.ground(5, 5), Blocks.COMPOSTER.defaultBlockState());
		});
		test.runAtTickTime(600, () -> {
			expect(test, !one.getOffers().getFirst().isOutOfStock() && !two.getOffers().getFirst().isOutOfStock(), "작업대가 둘이면 둘 다 재입고해야 한다");
			land.close(one, two);
		});
	}

	/** 다른 모드의 직업도 자기 작업대로 재입고해야 한다. */
	@GameTest(maxTicks = 800, environment = "grindset_villager_test:restock")
	public void cookRestocksAtAnOven(final GameTestHelper test) {
		if (!Job.COOK.isAvailable()) {
			test.succeed();
			return;
		}

		Land land = new Land(test, 8, 3, Job.COOK);
		Villager cook = land.registered(3, 0);
		sellOut(cook);
		land.level.setBlockAndUpdate(land.ground(-5, 0), Blocks.COMPOSTER.defaultBlockState());
		// 다른 시험이 150틱에 낮으로 바꾼다
		test.runAtTickTime(300, () -> {
			expect(test, cook.getOffers().getFirst().isOutOfStock(), "퇴비통으로는 재입고하지 않아야 한다");
			var oven = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("bountiful_cooking", "oven"));
			land.level.setBlockAndUpdate(land.ground(-8, 0), oven.defaultBlockState());
		});
		test.runAtTickTime(450, () -> {
			expect(test, life(cook).isResting() && !cook.getOffers().getFirst().isOutOfStock(), "오븐이 있으면 걸어가지 않고 재입고해야 한다");
			land.close(cook);
		});
	}

	@GameTest(maxTicks = 800)
	public void danger(final GameTestHelper test) {
		Land land = new Land(test, 2, 3);
		Villager villager = land.registered(3, 0);
		Mob[] husk = new Mob[1];
		// 벽 뒤에 있어 보이지 않는 몹
		for (int dz = -4; dz <= 4; dz++) {
			for (int dy = 0; dy < 4; dy++) {
				land.level.setBlockAndUpdate(land.ground(6, dz).atY(land.registry.getY() + dy), Blocks.STONE.defaultBlockState());
			}
		}

		husk[0] = land.spawn(EntityTypes.HUSK, 8, 0);
		husk[0].setNoAi(true);
		test.runAtTickTime(100, () -> {
			expect(test, life(villager).isResting(), "벽 너머의 몹에는 놀라지 않아야 한다");
			husk[0].snapTo(Vec3.atBottomCenterOf(land.ground(5, 0)));
		});
		// 충분히 달아나면 겁이 풀리므로 달아나는 동안 지켜본다
		boolean[] panicked = {false};
		double[] farthest = {0};
		test.onEachTick(() -> {
			panicked[0] |= villager.getBrain().isActive(Activity.PANIC);
			farthest[0] = panicked[0] ? Math.max(farthest[0], villager.distanceTo(husk[0])) : 0;
		});
		test.runAtTickTime(200, () -> {
			expect(test, !life(villager).isResting() && panicked[0], "보이는 몹이 가까이 오면 바닐라처럼 겁을 먹어야 한다");
			expect(test, farthest[0] > 3.0, "도망가야 한다: " + farthest[0]);
			husk[0].discard();
		});
		test.runAtTickTime(300, () -> expect(test, !life(villager).isResting(), "위험이 사라지고 10초 동안은 깨어 있어야 한다"));
		test.runAtTickTime(790, () -> {
			expect(test, life(villager).isResting() && land.distance(villager) <= SimpleLife.RANGE, "안전해지면 가까이에서 다시 쉬어야 한다: " + land.distance(villager));
			land.close(villager);
		});
	}

	@GameTest(maxTicks = 1200)
	public void walksHome(final GameTestHelper test) {
		Land land = new Land(test, 3, 4);
		Villager villager = land.registered(3, 0);
		double[] longestStep = {0};
		Vec3[] last = {null};
		test.runAtTickTime(40, () -> {
			expect(test, life(villager).isResting(), "가까이에서는 쉬어야 한다");
			villager.snapTo(Vec3.atBottomCenterOf(land.ground(40, 5)));
			last[0] = villager.position();
		});
		test.onEachTick(() -> {
			if (last[0] != null) {
				longestStep[0] = Math.max(longestStep[0], villager.position().distanceTo(last[0]));
				last[0] = villager.position();
			}
		});
		test.runAtTickTime(1150, () -> {
			expect(test, land.distance(villager) <= SimpleLife.RANGE && life(villager).isResting(), "걸어서 돌아와 쉬어야 한다: " + land.distance(villager));
			expect(test, longestStep[0] < 2.0, "순간이동하지 않아야 한다: " + longestStep[0]);
			expect(test, land.home().equals(book(test).homeOf(villager.getUUID())), "등록이 남아 있어야 한다");
			land.close(villager);
		});
	}

	@GameTest(maxTicks = 400)
	public void teleportsHomeFromFarAway(final GameTestHelper test) {
		Land land = new Land(test, 4, 5);
		Villager villager = land.registered(3, 0);
		Villager rider = land.registered(-3, 0);
		Villager nearRider = land.registered(0, 3);
		var boat = land.boat(-60);
		var nearBoat = land.boat(-30);
		test.runAtTickTime(40, () -> {
			villager.snapTo(Vec3.atBottomCenterOf(land.ground(60, 0)));
			rider.snapTo(boat.position());
			nearRider.snapTo(nearBoat.position());
			expect(test, rider.startRiding(boat) && nearRider.startRiding(nearBoat), "배에 타야 한다");
		});
		test.runAtTickTime(100, () -> {
			expect(test, land.distance(villager) < 6 && life(villager).isResting(), "48칸보다 멀면 순간이동해야 한다: " + land.distance(villager));
			expect(test, land.level.noCollision(villager), "블록 속으로 들어가지 않아야 한다");
			expect(test, land.distance(rider) > 50 && rider.isPassenger(), "배에 탄 주민은 그대로 두어야 한다: " + land.distance(rider));
			expect(test, life(nearRider).isResting() && nearRider.isPassenger(), "배에 탄 동안에는 돌아오려고 애쓰지 않아야 한다");
			rider.stopRiding();
		});
		test.runAtTickTime(160, () -> {
			expect(test, land.distance(rider) < 6, "내리면 돌아와야 한다: " + land.distance(rider));
			boat.discard();
			nearBoat.discard();
			land.close(villager, rider, nearRider);
		});
	}

	@GameTest(maxTicks = 200)
	public void silentChangesAreNoticed(final GameTestHelper test) {
		Land land = new Land(test, 5, 2);
		Villager stays = land.registered(3, 0);
		Villager changes = land.registered(-3, 0);
		test.runAtTickTime(40, () -> TestKit.profession(test, changes, Job.LIBRARIAN.profession));
		test.runAtTickTime(70, () -> {
			expect(test, book(test).homeOf(changes.getUUID()) == null && book(test).homeOf(stays.getUUID()) != null, "직업이 바뀐 주민만 풀려야 한다");
			expect(test, !life(changes).isResting(), "풀린 주민은 바닐라로 돌아가야 한다");
			// 이웃 갱신 없이 블록이 사라졌다
			land.level.setBlock(land.registry, Blocks.AIR.defaultBlockState(), 2);
		});
		test.runAtTickTime(110, () -> {
			expect(test, book(test).members(land.home()).isEmpty() && !life(stays).isResting(), "블록이 없으면 풀려야 한다");
			land.close(stays, changes);
		});
	}

	/** 바닐라 규칙대로 직업을 잃으면 등록도 풀린다. 쉬는 동안에는 직업을 잃지 않는다. */
	@GameTest(maxTicks = 200)
	public void unusedVillagerCanLoseItsJob(final GameTestHelper test) {
		Land land = new Land(test, 7, 2);
		Villager villager = land.registered(3, 0);
		villager.setVillagerXp(0);
		test.runAtTickTime(60, () -> {
			expect(test, life(villager).isResting() && Job.FARMER.isJobOf(villager), "쉬는 동안에는 직업이 남아야 한다");
			villager.hurtServer(land.level, land.level.damageSources().generic(), 1.0F);
		});
		test.runAtTickTime(120, () -> {
			expect(test, !Job.FARMER.isJobOf(villager) && book(test).homeOf(villager.getUUID()) == null, "직업을 잃으면 등록도 풀려야 한다");
			land.close(villager);
		});
	}

	@GameTest(maxTicks = 200)
	public void costComparedToVanilla(final GameTestHelper test) {
		Land land = new Land(test, 6, 2);
		Villager simple = land.registered(3, 0);
		Villager vanilla = land.worker(-3, 0);
		test.runAtTickTime(100, () -> {
			long[] nanos = new long[2];
			for (int round = 0; round < 20; round++) {
				long start = System.nanoTime();
				for (int i = 0; i < 1000; i++) {
					expect(test, life(simple).tick(land.level), "쉬는 중이어야 한다");
				}

				long middle = System.nanoTime();
				for (int i = 0; i < 1000; i++) {
					vanilla.getBrain().tick(land.level, vanilla);
				}

				nanos[0] = middle - start;
				nanos[1] = System.nanoTime() - middle;
			}

			System.out.println("[villager-test] 두뇌 계산 한 틱(ns), 등록 / 바닐라: " + nanos[0] / 1000 + " / " + nanos[1] / 1000);
			land.close(simple, vanilla);
		});
	}
}
