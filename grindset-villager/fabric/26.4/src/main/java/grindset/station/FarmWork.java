package grindset.station;

import grindset.Game;
import grindset.registry.SimpleLiving;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 등록한 농부 한 명의 일. 바닐라 두뇌 없이, 할 일이 있는 칸으로만 걸어간다.
 * 자기 퇴비통 둘레의 다 자란 작물을 가까운 것부터 거두어 다시 심고, 들고 있을 수 없으면 식량창고 블록에 가져다 놓는다.
 */
final class FarmWork {
	/** 퇴비통보다 높거나 낮은 밭도 이만큼까지 돌본다. */
	private static final int HEIGHT = 2;
	private static final double REACH = 2.0;
	private static final double STATION_REACH = 2.5;
	private static final float SPEED = 0.6F;
	/** 한 칸을 돌보는 시간. 이 간격으로만 움직임을 정한다. */
	static final int PACE = 10;
	/** 할 일이 없을 때 밭을 다시 훑는 간격. */
	private static final int SCAN_INTERVAL = 100;
	/** 이만큼 걸어도 닿지 못하면 포기한다. */
	private static final int WALK_LIMIT = 400;
	/** 닿지 못한 칸을 다시 해 볼 때까지. */
	private static final int RETRY_TICKS = 1200;
	/** 잇달아 이만큼 길이 막히면 잠시 쉰다. 막힌 길을 찾는 계산이 가장 무겁다. */
	private static final int FAILURES_BEFORE_REST = 3;
	private static final int SEEDS_TO_CARRY = 16;
	private static final int FREE_SLOTS = 2;
	private final GranaryBlockEntity station;
	private final Villager farmer;
	private final Map<BlockPos, Long> unreachable = new HashMap<>();
	private final List<BlockPos> ripe = new ArrayList<>();
	private final List<BlockPos> empty = new ArrayList<>();
	private @Nullable BlockPos composter;
	private @Nullable BlockPos target;
	private @Nullable BlockPos walkingTo;
	private long walkingSince;
	private long nextCheck;
	private long restUntil;
	private int failures;
	private long nextScan;
	private long nextDelivery;
	private boolean delivering;

	FarmWork(final GranaryBlockEntity station, final Villager farmer) {
		this.station = station;
		this.farmer = farmer;
	}

	@Nullable BlockPos target() {
		return this.target;
	}

	boolean lacksComposter() {
		return this.composter == null;
	}

	void tick(final ServerLevel level) {
		long now = level.getGameTime();
		if (now >= this.nextCheck) {
			this.nextCheck = now + SCAN_INTERVAL;
			this.composter = ((SimpleLiving)this.farmer).grindset$life().jobSite(level, this.station.getBlockPos()).orElse(null);
		}

		if (now < this.restUntil) {
			return;
		}

		if (this.composter == null || this.farmer.isTrading() || this.farmer.isPassenger() || !this.isWorkTime(level) || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			this.stop();
			return;
		}

		if (!this.delivering) {
			if (this.target == null || !this.canWork(level, this.target)) {
				this.target = this.hasFreeSlots() ? this.next(level, this.composter, now) : null;
			}

			this.delivering = this.target == null && now >= this.nextDelivery && (this.isCarrying() || this.canFetchSeeds(level));
		}

		if (this.delivering) {
			this.deliver(level, now);
		} else if (this.target == null) {
			this.stop();
		} else if (this.isWithin(this.target, REACH)) {
			this.work(level, this.target);
			this.target = null;
			this.failures = 0;
		} else if (!this.walk(this.target, now)) {
			this.unreachable.put(this.target, now + RETRY_TICKS);
			this.target = null;
			if (++this.failures >= FAILURES_BEFORE_REST) {
				this.failures = 0;
				this.restUntil = now + SCAN_INTERVAL;
			}
		}
	}

	/** 자는 시간만 빼고 일한다. */
	private boolean isWorkTime(final ServerLevel level) {
		return level.environmentAttributes().getValue(EnvironmentAttributes.VILLAGER_ACTIVITY, this.farmer.position()) != Activity.REST;
	}

	// ---- 걷기 ----

	private void stop() {
		this.target = null;
		if (this.walkingTo != null) {
			this.walkingTo = null;
			this.farmer.getNavigation().stop();
		}
	}

	private boolean isWithin(final BlockPos pos, final double reach) {
		Vec3 to = Vec3.atBottomCenterOf(pos);
		return Math.abs(this.farmer.getY() - to.y) <= HEIGHT && this.farmer.position().subtract(to).horizontalDistance() <= reach;
	}

	/** 걸어가는 중이면 참, 길이 없거나 너무 오래 걸리면 거짓. */
	private boolean walk(final BlockPos to, final long now) {
		if (!to.equals(this.walkingTo)) {
			this.walkingTo = to;
			this.walkingSince = now;
		} else if (!this.farmer.getNavigation().isDone()) {
			return this.keepsWalking(now);
		}

		if (!this.farmer.onGround() && !this.farmer.isInWater()) {
			// 떠 있는 동안에는 길을 찾을 수 없다. 막힌 것으로 보지 않는다
			return this.keepsWalking(now);
		}

		var path = this.farmer.getNavigation().createPath(to, 1);
		if (path == null || !path.canReach() || !this.keepsWalking(now)) {
			this.walkingTo = null;
			this.farmer.getNavigation().stop();
			return false;
		}

		this.farmer.getNavigation().moveTo(path, SPEED);
		return true;
	}

	private boolean keepsWalking(final long now) {
		if (now - this.walkingSince <= WALK_LIMIT) {
			return true;
		}

		this.walkingTo = null;
		this.farmer.getNavigation().stop();
		return false;
	}

	// ---- 할 일 찾기 ----

	/** 가장 가까운 할 일. 남은 것이 없으면 밭을 다시 훑는다. */
	private @Nullable BlockPos next(final ServerLevel level, final BlockPos composter, final long now) {
		BlockPos found = this.nearest(level);
		if (found == null && now >= this.nextScan) {
			this.nextScan = now + SCAN_INTERVAL;
			this.unreachable.values().removeIf(until -> until <= now);
			this.scan(level, composter);
			found = this.nearest(level);
		}

		return found;
	}

	private @Nullable BlockPos nearest(final ServerLevel level) {
		// 그사이 거두었거나 심은 칸은 목록에서 지운다
		BlockPos crop = this.nearest(this.ripe, pos -> level.isLoaded(pos) && isRipe(level.getBlockState(pos)));
		BlockPos field = this.find(FarmWork::isSeed).isEmpty() ? null : this.nearest(this.empty, pos -> level.isLoaded(pos) && isEmptyField(level, pos));
		if (field == null || !this.canWork(level, field)) {
			return crop;
		}

		return crop == null || this.distance(field) < this.distance(crop) ? field : crop;
	}

	private @Nullable BlockPos nearest(final List<BlockPos> places, final Predicate<BlockPos> valid) {
		while (true) {
			BlockPos nearest = null;
			for (BlockPos pos : places) {
				if ((nearest == null || this.distance(pos) < this.distance(nearest)) && !this.unreachable.containsKey(pos) && !this.station.isTaken(pos, this)) {
					nearest = pos;
				}
			}

			if (nearest == null || valid.test(nearest)) {
				return nearest;
			}

			places.remove(nearest);
		}
	}

	private double distance(final BlockPos pos) {
		return pos.distToCenterSqr(this.farmer.position());
	}

	/** 다 자란 작물과 빈 경작지. */
	private void scan(final ServerLevel level, final BlockPos composter) {
		this.ripe.clear();
		this.empty.clear();
		for (BlockPos pos : BlockPos.betweenClosed(composter.offset(-Station.FIELD, -HEIGHT, -Station.FIELD), composter.offset(Station.FIELD, HEIGHT, Station.FIELD))) {
			if (level.isLoaded(pos)) {
				if (isRipe(level.getBlockState(pos))) {
					this.ripe.add(pos.immutable());
				} else if (isEmptyField(level, pos)) {
					this.empty.add(pos.immutable());
				}
			}
		}
	}

	/** 물에서 자라는 작물은 길을 찾지 못하고 물속에 갇힐 수 있어 거두지 않는다. */
	private static boolean isRipe(final BlockState state) {
		return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && state.getFluidState().isEmpty();
	}

	private static boolean isEmptyField(final ServerLevel level, final BlockPos pos) {
		return level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).getBlock() instanceof FarmlandBlock;
	}

	private boolean canWork(final ServerLevel level, final BlockPos pos) {
		return level.isLoaded(pos)
			&& (isRipe(level.getBlockState(pos)) || isEmptyField(level, pos) && this.bag().hasAnyMatching(stack -> planted(level, pos, stack) != null));
	}

	private boolean canFetchSeeds(final ServerLevel level) {
		return this.firstEmptyField(level).filter(pos -> this.station.hasSeeds(stack -> planted(level, pos, stack) != null)).isPresent();
	}

	private Optional<BlockPos> firstEmptyField(final ServerLevel level) {
		return this.empty.stream().filter(pos -> !this.unreachable.containsKey(pos) && level.isLoaded(pos) && isEmptyField(level, pos)).findFirst();
	}

	// ---- 거두고 심기 ----

	private void work(final ServerLevel level, final BlockPos pos) {
		this.farmer.getLookControl().setLookAt(Vec3.atCenterOf(pos));
		BlockState state = level.getBlockState(pos);
		if (isRipe(state)) {
			this.harvest(level, pos, state);
		} else {
			this.plant(level, pos, this.seedFor(level, pos));
		}
	}

	private void harvest(final ServerLevel level, final BlockPos pos, final BlockState state) {
		ItemStack seed = state.getCloneItemStack(level, pos, false);
		List<ItemStack> crops = rightClick(level, pos, state);
		if (crops.isEmpty() && level.getBlockState(pos).equals(state)) {
			crops = Block.getDrops(state, level, pos, null, this.farmer, ItemStack.EMPTY);
			level.destroyBlock(pos, false, this.farmer);
		}

		for (ItemStack crop : crops) {
			ItemStack left = this.bag().addItem(crop);
			if (!left.isEmpty()) {
				Block.popResource(level, pos, left);
			}
		}

		// 다시 열리는 작물은 그대로 두고, 없어진 자리에는 같은 것을 심는다
		if (!(level.getBlockState(pos).getBlock() instanceof CropBlock) && state.getBlock() instanceof CropBlock crop) {
			ItemStack again = this.find(stack -> ItemStack.isSameItem(stack, seed));
			BlockState young = crop.defaultBlockState();
			if (!again.isEmpty() && young.canSurvive(level, pos)) {
				again.shrink(1);
				this.place(level, pos, young);
			}
		}
	}

	/** 우클릭으로 거두는 다른 모드의 작물은 그 모드의 방법대로 거두고, 나온 것을 줍는다. 그런 작물이 아니면 아무 일도 없다. */
	private static List<ItemStack> rightClick(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
			return List.of();
		}

		// 근처에 이미 떨어져 있던 것은 줍지 않는다
		Set<Entity> before = new HashSet<>(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0)));
		FakePlayer hand = FakePlayer.get(level);
		// 수확한 것을 바로 가방에 넣어 주는 모드도 있다
		Inventory given = hand.getInventory();
		int[] had = new int[given.getContainerSize()];
		for (int slot = 0; slot < had.length; slot++) {
			had[slot] = given.getItem(slot).getCount();
		}

		state.useWithoutItem(level, hand, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		if (level.getBlockState(pos).equals(state)) {
			return List.of();
		}

		List<ItemStack> found = new ArrayList<>();
		for (int slot = 0; slot < had.length; slot++) {
			int more = given.getItem(slot).getCount() - had[slot];
			if (more > 0) {
				found.add(given.removeItem(slot, more));
			}
		}

		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0), item -> item.isAlive() && !before.contains(item))) {
			found.add(item.getItem().copy());
			item.discard();
		}

		return found;
	}

	private void plant(final ServerLevel level, final BlockPos pos, final ItemStack seed) {
		BlockState young = planted(level, pos, seed);
		if (young != null) {
			seed.shrink(1);
			this.place(level, pos, young);
		}
	}

	private void place(final ServerLevel level, final BlockPos pos, final BlockState young) {
		level.setBlockAndUpdate(pos, young);
		Game.playPlantSound(level, pos);
	}

	/** 줄이 섞이지 않게, 옆 칸과 같은 작물의 씨앗을 먼저 고른다. */
	private ItemStack seedFor(final ServerLevel level, final BlockPos pos) {
		ItemStack same = this.find(stack -> {
			BlockState young = planted(level, pos, stack);
			return young != null && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> level.getBlockState(pos.relative(side)).is(young.getBlock()));
		});
		return same.isEmpty() ? this.find(stack -> planted(level, pos, stack) != null) : same;
	}

	static boolean isSeed(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && (stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS) || item.getBlock() instanceof CropBlock);
	}

	/** 이 씨앗을 심으면 놓일 작물. 심을 수 없으면 {@code null}이다. */
	private static @Nullable BlockState planted(final ServerLevel level, final BlockPos pos, final ItemStack seed) {
		if (seed.isEmpty() || !isSeed(seed)) {
			return null;
		}

		BlockState young = ((BlockItem)seed.getItem()).getBlock().getStateForPlacement(new DirectionalPlaceContext(level, pos, Direction.DOWN, seed, Direction.UP));
		return young != null && young.canSurvive(level, pos) ? young : null;
	}

	// ---- 가져다 놓기 ----

	private void deliver(final ServerLevel level, final long now) {
		BlockPos pos = this.station.getBlockPos();
		if (!this.isWithin(pos, STATION_REACH)) {
			if (!this.walk(pos, now)) {
				this.giveUpDelivery(now);
			}

			return;
		}

		for (int slot = 0; slot < this.bag().getContainerSize(); slot++) {
			ItemStack stack = this.bag().getItem(slot);
			if (!stack.isEmpty()) {
				this.station.insert(stack);
				this.bag().setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
			}
		}

		this.firstEmptyField(level).ifPresent(field -> {
			ItemStack seeds = this.station.takeSeeds(stack -> planted(level, field, stack) != null, SEEDS_TO_CARRY);
			this.station.insert(this.bag().addItem(seeds));
		});
		this.giveUpDelivery(now);
	}

	/** 가득 찼거나 길이 막혔을 때 바로 되풀이하지 않는다. */
	private void giveUpDelivery(final long now) {
		this.delivering = false;
		this.nextDelivery = now + SCAN_INTERVAL;
	}

	// ---- 들고 있는 것 ----

	private SimpleContainer bag() {
		return this.farmer.getInventory();
	}

	private boolean isCarrying() {
		return !this.bag().isEmpty();
	}

	private boolean hasFreeSlots() {
		return this.bag().getItems().stream().filter(ItemStack::isEmpty).count() >= FREE_SLOTS;
	}

	private ItemStack find(final Predicate<ItemStack> wanted) {
		return this.bag().getItems().stream().filter(stack -> !stack.isEmpty() && wanted.test(stack)).findFirst().orElse(ItemStack.EMPTY);
	}
}
