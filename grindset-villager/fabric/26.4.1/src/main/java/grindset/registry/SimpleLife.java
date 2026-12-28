package grindset.registry;

import grindset.mixin.VillagerHostilesSensorAccessor;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 등록한 주민의 간소화된 하루. 바닐라 두뇌 대신 재입고, 위험 확인, 바라보기만 한다.
 * 위험하거나 등록소에서 멀어졌을 때는 바닐라 두뇌를 다시 켠다. 주민마다 하나씩 있다.
 */
public final class SimpleLife {
	/** 등록소에서 이만큼 안에 있어야 거래하고 재입고한다. */
	public static final int RANGE = 16;
	/** 이보다 멀면 걷지 않고 순간이동으로 돌아온다. */
	public static final int TELEPORT_RANGE = 48;
	/** 위험이 사라진 뒤 다시 멈출 때까지의 시간. */
	private static final int CALM_DOWN_TICKS = 200;
	private static final int CHECK_INTERVAL = 20;
	private static final int WORK_INTERVAL = 100;
	private static final int RETRY_TICKS = 200;
	private static final double LOOK_RANGE = 8.0;
	/** 바닐라가 정한 거리 가운데 가장 먼 것. */
	private static final double DANGER_RANGE = 15.0;
	private static final int TELEPORT_SEARCH = 3;
	private static final int RETURN_CLOSE_ENOUGH = 8;
	private final Villager villager;
	private boolean resting;
	private boolean returning;
	private long alarmUntil;
	private long nextWalk;
	private double lastDistance;
	private @Nullable Player watched;
	/** 등록한 블록. 아직 불러오지 않았으면 {@code null}이다. */
	private @Nullable VillagerHome place;

	public SimpleLife(final Villager villager) {
		this.villager = villager;
	}

	public static boolean isNear(final Villager villager, final BlockPos registry) {
		return villager.distanceToSqr(Vec3.atCenterOf(registry)) <= RANGE * RANGE;
	}

	private boolean isHome(final BlockPos home) {
		int range = this.place == null ? RANGE : this.place.roam();
		return this.villager.distanceToSqr(Vec3.atCenterOf(home)) <= range * range;
	}

	/** 바닐라 두뇌를 멈추고 쉬는 중인지. */
	public boolean isResting() {
		return this.resting;
	}

	/** 이번 틱을 대신 처리했으면 참. 거짓이면 바닐라 두뇌가 움직여야 한다. */
	public boolean tick(final ServerLevel level) {
		RegistryBook book = RegistryBook.get(level.getServer());
		GlobalPos home = book.homeOf(this.villager.getUUID());
		if (home == null || home.dimension() != level.dimension()) {
			this.place = null;
			return this.wake();
		}

		long now = level.getGameTime();
		boolean check = (now + this.villager.getId()) % CHECK_INTERVAL == 0;
		if ((check || this.place == null && level.isLoaded(home.pos())) && !this.stillRegistered(level, book, home)) {
			return this.wake();
		}

		boolean hurt = this.villager.getLastDamageSource() != null || this.villager.isUnderWater() || this.villager.isInLava();
		if (hurt || check && this.isInDanger(level)) {
			this.alarmUntil = now + CALM_DOWN_TICKS;
		}

		if (now < this.alarmUntil) {
			return this.wake();
		}

		if (this.isReturning(level, home.pos(), now, check)) {
			return this.wake();
		}

		this.rest(level);
		this.look(level, check);
		if ((now + this.villager.getId()) % WORK_INTERVAL == 0 && this.place != null && this.place.restocks() && this.isHome(home.pos())) {
			this.work(level, home.pos());
		}

		return true;
	}

	private boolean wake() {
		this.resting = false;
		return false;
	}

	/** 블록이 갱신 없이 사라졌거나 주민의 직업이 바뀌었으면 등록을 푼다. */
	private boolean stillRegistered(final ServerLevel level, final RegistryBook book, final GlobalPos home) {
		if (level.isLoaded(home.pos())) {
			this.place = level.getBlockState(home.pos()).getBlock() instanceof VillagerHome found ? found : null;
			if (this.place == null) {
				book.removeAll(home);
				return false;
			}

			if (!this.place.accepts(this.villager)) {
				book.remove(this.villager.getUUID());
				return false;
			}
		}

		book.refresh(this.villager);
		return true;
	}

	/** 바닐라 주민이 무서워하는 몹과 거리를 그대로 쓴다. */
	private boolean isInDanger(final ServerLevel level) {
		Raid raid = level.getRaidAt(this.villager.blockPosition());
		if (raid != null && raid.isActive() && !raid.isOver()) {
			return true;
		}

		Map<EntityType<?>, Float> distances = VillagerHostilesSensorAccessor.grindset$distances();
		Predicate<Mob> scary = mob -> {
			Float distance = distances.get(mob.getType());
			return distance != null && mob.isAlive() && mob.distanceToSqr(this.villager) <= distance * distance && this.villager.hasLineOfSight(mob);
		};
		return !level.getEntitiesOfClass(Mob.class, this.villager.getBoundingBox().inflate(DANGER_RANGE), scary).isEmpty();
	}

	// ---- 돌아오기 ----

	/** 걸어서 돌아오는 중이면 참. 순간이동할 거리면 여기서 옮기고 거짓을 돌려준다. */
	private boolean isReturning(final ServerLevel level, final BlockPos home, final long now, final boolean check) {
		double distance = Math.sqrt(this.villager.distanceToSqr(Vec3.atCenterOf(home)));
		if (this.villager.isPassenger() || !level.isLoaded(home)) {
			this.returning = false;
			return false;
		}

		if (distance > TELEPORT_RANGE) {
			this.returning = false;
			if (check) {
				this.teleportHome(level, home);
			}

			return false;
		}

		Brain<Villager> brain = this.villager.getBrain();
		boolean walking = brain.getMemory(MemoryModuleType.WALK_TARGET)
			.map(target -> target.getTarget().currentBlockPosition().equals(home) && target.getCloseEnoughDist() == RETURN_CLOSE_ENOUGH)
			.orElse(false);
		if (this.isHome(home)) {
			// 경계에서 멈추면 조금만 밀려도 다시 벗어나므로 가던 길은 마저 간다
			this.returning &= walking;
			return this.returning;
		}

		boolean closer = distance < this.lastDistance - 1.0;
		if (!this.returning || !walking && (closer || now >= this.nextWalk)) {
			if (this.villager.isSleeping()) {
				this.villager.stopSleeping();
			}

			brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(home, 0.6F, RETURN_CLOSE_ENOUGH));
			this.returning = true;
			this.lastDistance = distance;
			this.nextWalk = now + RETRY_TICKS;
		}

		return true;
	}

	private void teleportHome(final ServerLevel level, final BlockPos home) {
		BlockPos from = home.offset(-TELEPORT_SEARCH, -1, -TELEPORT_SEARCH);
		BlockPos to = home.offset(TELEPORT_SEARCH, 1, TELEPORT_SEARCH);
		Optional<BlockPos> spot = BlockPos.betweenClosedStream(from, to)
			.map(BlockPos::immutable)
			.filter(pos -> this.isSafe(level, pos))
			.min(Comparator.comparingDouble(pos -> pos.distSqr(home)));
		spot.ifPresent(pos -> {
			this.villager.stopSleeping();
			this.villager.getNavigation().stop();
			this.villager.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		});
	}

	private boolean isSafe(final ServerLevel level, final BlockPos pos) {
		Vec3 move = Vec3.atBottomCenterOf(pos).subtract(this.villager.position());
		return WalkNodeEvaluator.getPathTypeStatic(this.villager, pos) == PathType.WALKABLE
			&& level.noCollision(this.villager, this.villager.getBoundingBox().move(move));
	}

	// ---- 쉬면서 하는 일 ----

	private void rest(final ServerLevel level) {
		if (this.resting) {
			return;
		}

		this.resting = true;
		this.watched = null;
		Brain<Villager> brain = this.villager.getBrain();
		brain.stopAll(level, this.villager);
		brain.useDefaultActivity();
		brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		brain.eraseMemory(MemoryModuleType.PATH);
		brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		brain.eraseMemory(MemoryModuleType.INTERACTION_TARGET);
		brain.eraseMemory(MemoryModuleType.BREED_TARGET);
		this.villager.getNavigation().stop();
		if (this.villager.isSleeping()) {
			this.villager.stopSleeping();
		}
	}

	private void look(final ServerLevel level, final boolean check) {
		if (check) {
			this.watched = level.getNearestPlayer(this.villager, LOOK_RANGE);
		}

		if (this.watched != null && this.watched.isAlive()) {
			this.villager.getLookControl().setLookAt(this.watched);
		}
	}

	/** 바닐라처럼 일하는 시간에만, 하루 두 번까지 재입고한다. 작업대 옆에 서지 않아도 된다. */
	private void work(final ServerLevel level, final BlockPos home) {
		Activity activity = level.environmentAttributes().getValue(EnvironmentAttributes.VILLAGER_ACTIVITY, this.villager.position());
		if (activity == Activity.WORK && this.jobSite(level, home).isPresent() && this.villager.shouldRestock(level)) {
			this.villager.restock();
			this.villager.playWorkSound();
		}
	}

	/** 등록소 가까이에 있는 자기 작업대. 없어졌거나 멀면 가까이에 있는 빈 작업대를 차지한다. */
	public Optional<BlockPos> jobSite(final ServerLevel level, final BlockPos home) {
		Brain<Villager> brain = this.villager.getBrain();
		PoiManager sites = level.getPoiManager();
		Predicate<Holder<PoiType>> isMine = this.villager.getVillagerData().profession().value().heldJobSite();
		Optional<BlockPos> current = brain.getMemory(MemoryModuleType.JOB_SITE)
			.filter(site -> site.dimension() == level.dimension() && site.pos().distSqr(home) <= RANGE * RANGE && sites.exists(site.pos(), isMine))
			.map(GlobalPos::pos);
		if (current.isPresent()) {
			return current;
		}

		Optional<BlockPos> free = sites.take(isMine, (type, pos) -> true, home, RANGE);
		if (free.isPresent()) {
			this.villager.releasePoi(MemoryModuleType.JOB_SITE);
			brain.setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), free.get()));
		}

		return free;
	}
}
