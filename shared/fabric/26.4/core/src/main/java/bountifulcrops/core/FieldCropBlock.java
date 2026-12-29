package bountifulcrops.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 우클릭으로 수확하는 밭작물. 작물에 따라 다시 열리거나, 한 번 수확하면 없어진다. */
public class FieldCropBlock extends CropBlock {
	public static final int AGE_AFTER_HARVEST = 4;
	protected final GrowingNeeds needs;
	private final boolean regrows;
	/** 1이면 밀과 같은 속도, 클수록 느리다. */
	protected final float slowness;

	public FieldCropBlock(final GrowingNeeds needs, final boolean regrows, final float slowness, final BlockBehaviour.Properties properties) {
		super(properties);
		this.needs = needs;
		this.regrows = regrows;
		this.slowness = slowness;
	}

	/** 다 자란 작물도 살 수 없는 곳에서는 시들어야 하므로 계속 틱을 받는다. */
	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!Growing.canSurvive(level, pos, this.needs)) {
			if (Growing.withersNow(random)) {
				this.wither(level, pos);
			}
			return;
		}
		if (!this.isMaxAge(state) && level.getRawBrightness(pos, 0) >= 9 && Growing.canGrow(level, pos, this.needs)) {
			float chance = 25.0F * this.slowness / this.growthSpeed(level, pos);
			if (random.nextInt((int)chance + 1) == 0) {
				this.growTo(level, pos, state, this.getAge(state) + 1);
			}
		}
	}

	protected void wither(final ServerLevel level, final BlockPos pos) {
		level.setBlockAndUpdate(pos, BountifulCore.WITHERED_CROP.defaultBlockState());
	}

	protected float growthSpeed(final Level level, final BlockPos pos) {
		return getGrowthSpeed(this, level, pos);
	}

	@Override
	public void growCrops(final Level level, final BlockPos pos, final BlockState state) {
		this.growTo(level, pos, state, Math.min(this.getMaxAge(), this.getAge(state) + this.getBonemealAgeIncrease(level)));
	}

	protected void growTo(final Level level, final BlockPos pos, final BlockState state, final int age) {
		level.setBlock(pos, state.setValue(AGE, age), 2);
	}

	/** 기후나 제철이 맞지 않으면 뼛가루도 듣지 않는다. */
	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
		return super.isValidBonemealTarget(level, pos, state, source) && Growing.canGrow(level, pos, this.needs);
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult
	) {
		if (!this.isMaxAge(state)) {
			return super.useWithoutItem(state, level, pos, player, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			this.harvest(serverLevel, pos, state, player);
		}
		return InteractionResult.SUCCESS;
	}

	protected void harvest(final ServerLevel level, final BlockPos pos, final BlockState state, final Entity harvester) {
		BlockState after = this.regrows ? state.setValue(AGE, AGE_AFTER_HARVEST) : state.getFluidState().createLegacyBlock();
		Growing.harvest(level, pos, state, after, harvester);
	}

	/**
	 * 농부 주민이 다 자란 작물을 거둔다. 없어지는 작물은 나온 씨앗 하나로 그 자리에 다시 심는다.
	 *
	 * @return 농부가 이 방법으로 거두지 않는 작물이면 {@code false}
	 */
	public boolean harvestByFarmer(final ServerLevel level, final BlockPos pos, final BlockState state, final Entity farmer) {
		if (this.regrows || !Growing.canSurvive(level, pos, this.needs)) {
			this.harvest(level, pos, state, farmer);
		} else if (Growing.harvest(level, pos, state, Blocks.AIR.defaultBlockState(), farmer, this.asItem())) {
			level.setBlockAndUpdate(pos, this.defaultBlockState());
		}
		return true;
	}

	@Override
	protected ItemLike getBaseSeedId() {
		return this;
	}
}
