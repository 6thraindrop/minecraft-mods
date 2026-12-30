package bountifulfishing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 날아가는 그물. 물에 닿으면 그 자리의 떼를 덮쳐 던진 사람 쪽으로 끌어 온다. */
public class ThrownNet extends ThrowableItemProjectile {
	public static final float CHANCE = 0.6F;
	public static final int LEAST = 3;
	public static final int MOST = 6;

	/** {@code level()}은 1.21.9에서 이름이 바뀌어서 만들 때 받은 것을 쓴다. */
	private final Level world;

	ThrownNet(final EntityType<? extends ThrownNet> type, final Level level) {
		super(type, level);
		this.world = level;
	}

	public ThrownNet(final Level level, final LivingEntity owner, final ItemStack stack) {
		super(NetContent.THROWN_NET, owner, level, stack);
		this.world = level;
	}

	@Override
	protected Item getDefaultItem() {
		return NetContent.CASTING_NET;
	}

	/** 사람과 동물은 지나친다. */
	@Override
	protected boolean canHitEntity(final Entity entity) {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.world instanceof ServerLevel level && this.isAlive() && this.isInWater()) {
			this.land(level);
			this.discard();
		}
	}

	private void land(final ServerLevel level) {
		Game.playSound(level, null, this.blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.6F, 0.7F);
		Game.splash(level, this.getX(), this.getY() + 0.5, this.getZ());
		BlockPos pos = this.blockPosition();
		if (this.random.nextFloat() >= CHANCE || !Shoal.livesAt(level, pos)) {
			return;
		}
		ItemEntity caught = new ItemEntity(level, this.getX(), this.getY(), this.getZ(), Shoal.haul(level, pos, LEAST, MOST));
		Entity owner = this.getOwner();
		if (owner != null) {
			// 낚싯대로 낚은 물고기처럼 던진 사람에게 날아온다
			Vec3 away = new Vec3(owner.getX() - this.getX(), owner.getY() - this.getY(), owner.getZ() - this.getZ());
			caught.setDeltaMovement(away.x * 0.1, away.y * 0.1 + Math.sqrt(away.length()) * 0.08, away.z * 0.1);
		}
		level.addFreshEntity(caught);
	}

	@Override
	protected void onHit(final HitResult result) {
		super.onHit(result);
		if (this.world instanceof ServerLevel && !this.isInWater()) {
			this.discard();
		}
	}
}
