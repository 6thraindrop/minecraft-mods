package bountifulcrops.irrigation;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 스프링클러에서 뿌려지는 물을 보여 준다. */
public class BountifulIrrigationClient implements ClientModInitializer {
	/** 바닐라 입자처럼 이보다 멀면 보여 주지 않는다. */
	private static final double SEEN_FROM = 32.0;
	/** 바닐라 물방울(SplashParticle)의 처음 오르는 속도, 틱마다 빨라지는 속도, 틱마다 남는 속도. */
	private static final double RISE = 0.1;
	private static final double GRAVITY = 0.04;
	private static final double DRAG = 0.98;

	@Override
	public void onInitializeClient() {
		// 그림에 투명한 곳이 있는 블록
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, BountifulIrrigation.PUMP, BountifulIrrigation.PIPE, BountifulIrrigation.VALVE, BountifulIrrigation.COPPER_SPRINKLER,
			BountifulIrrigation.IRON_SPRINKLER, BountifulIrrigation.GOLDEN_SPRINKLER, BountifulIrrigation.DIAMOND_SPRINKLER, BountifulIrrigation.NETHERITE_SPRINKLER);
		SprinklerBlock.waterEffect = BountifulIrrigationClient::showWater;
	}

	/** 물방울을 범위 안의 여러 칸으로 던지고, 떨어진 자리에 물을 튀긴다. */
	private static void showWater(final Level level, final BlockPos pos, final BlockState state, final SprinklerBlockEntity sprinkler) {
		Minecraft client = Minecraft.getInstance();
		RandomSource random = level.getRandom();
		Entity viewer = client.getCameraEntity();
		if (viewer == null || !viewer.getEyePosition().closerThan(Vec3.atCenterOf(pos), SEEN_FROM)) {
			return;
		}
		if (random.nextInt(60) == 0) {
			level.playLocalSound(pos, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.15F, 1.4F, false);
		}
		ParticleStatus amount = client.options.particles().get();
		if (amount == ParticleStatus.MINIMAL) {
			return;
		}
		Spray spray = sprinkler.spray();
		int drops = amount == ParticleStatus.DECREASED ? 1 + spray.radius() / 2 : 3 + 2 * spray.radius();
		for (int i = 0; i < drops; i++) {
			BlockPos column = spray.column(random.nextInt(spray.width()), random.nextInt(spray.width()));
			BlockPos.MutableBlockPos ground = column.mutable();
			spray.fall(level, column, ground::set);
			double x = ground.getX() + random.nextDouble();
			double z = ground.getZ() + random.nextDouble();
			throwDrop(client, pos, spray.facing(), x, ground.getY() + 1.0, z);
			if (i % 3 == 0 && !level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) {
				level.addParticle(ParticleTypes.RAIN, x, ground.getY() + 1.05, z, 0.0, 0.0, 0.0);
			}
		}
	}

	/** 물방울 하나를 노즐에서 그 자리에 떨어지도록 던진다. */
	private static void throwDrop(final Minecraft client, final BlockPos sprinkler, final Direction facing, final double landX, final double landY, final double landZ) {
		double x = sprinkler.getX() + 0.5 + facing.getStepX() * 0.25;
		double y = sprinkler.getY() + 0.5;
		double z = sprinkler.getZ() + 0.5 + facing.getStepZ() * 0.25;
		if (facing.getAxis().isVertical()) {
			// 스프링클러에 부딪혀 사라지지 않도록 옆으로 뻗은 노즐 끝에서 나온다
			double tip = Math.min(1.0, 0.38 / Math.hypot(landX - x, landZ - z));
			x += (landX - x) * tip;
			z += (landZ - z) * tip;
		}
		// 땅에 닿을 때까지의 틱 수와, 처음 속도 1로 그동안 나아가는 거리
		int ticks = 0;
		double reach = 0.0;
		double height = y;
		double rise = RISE;
		for (double speed = 1.0; height > landY || rise > 0.0; speed *= DRAG) {
			rise -= GRAVITY;
			height += rise;
			rise *= DRAG;
			reach += speed;
			ticks++;
		}
		Particle drop = client.particleEngine.createParticle(ParticleTypes.SPLASH, x, y, z, (landX - x) / reach, 0.0, (landZ - z) / reach);
		if (drop != null) {
			// 바닐라의 수명으로는 천장에서 땅까지 닿기 전에 사라진다
			drop.setLifetime(ticks + 1);
		}
	}
}
