package grindset.station;

import grindset.registry.SimpleLife;
import grindset.station.StationBlockEntity.Status;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 주민 3명이 있으면 블록 위에 철 골렘을 부른다. 부른 골렘이 가까이에 있는 동안은 더 부르지 않는다. */
public class GuardPostBlockEntity extends BlockEntity implements Working {
	/** 바닐라에서 겁먹은 주민들이 골렘을 다시 부를 수 있게 되는 시간. */
	public static final int PERIOD = 600;
	/** 골렘이 있는 동안 여기까지만 센다. 월드를 불러온 직후 골렘이 아직 안 보일 때 하나 더 부르지 않게 한다. */
	private static final int WAIT_AFTER_LOSS = 100;
	private static final int CHECK_INTERVAL = 20;
	private int progress;
	private @Nullable UUID golem;

	public GuardPostBlockEntity(final BlockPos pos, final BlockState state) {
		super(StationContent.BLOCK_ENTITIES.get(Station.GUARD_POST), pos, state);
	}

	@Override
	public void tick(final ServerLevel level) {
		if (level.getGameTime() % CHECK_INTERVAL != 0 || !this.hasEnough(level)) {
			return;
		}

		this.progress = Math.min(this.progress + CHECK_INTERVAL, this.isGuarded(level) ? PERIOD - WAIT_AFTER_LOSS : PERIOD);
		// 자리가 없으면 다 된 채로 기다린다
		if (this.progress >= PERIOD && this.summon(level)) {
			this.progress = 0;
		}

		this.setChanged();
	}

	private boolean hasEnough(final ServerLevel level) {
		return Station.GUARD_POST.residents(level, this.worldPosition).size() >= Station.GUARD_POST.limit;
	}

	private boolean isGuarded(final ServerLevel level) {
		Entity entity = this.golem == null ? null : level.getEntity(this.golem);
		return entity != null && entity.isAlive() && entity.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) <= SimpleLife.RANGE * SimpleLife.RANGE;
	}

	private boolean summon(final ServerLevel level) {
		var created = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (created == null) {
			return false;
		}

		created.snapTo(Vec3.atBottomCenterOf(this.worldPosition.above()));
		if (!level.noCollision(created)) {
			return false;
		}

		level.addFreshEntityWithPassengers(created);
		this.golem = created.getUUID();
		return true;
	}

	@Override
	public Status status(final ServerLevel level) {
		if (!this.hasEnough(level)) {
			return Status.NEEDS_VILLAGERS;
		}

		return this.isGuarded(level) ? Status.GUARDED : this.progress >= PERIOD ? Status.NO_ROOM : Status.SUMMONING;
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.progress = input.getIntOr("Progress", 0);
		this.golem = input.read("Golem", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("Progress", this.progress);
		output.storeNullable("Golem", UUIDUtil.CODEC, this.golem);
	}
}
