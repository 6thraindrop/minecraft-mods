package bountifulcrops.irrigation;

import java.lang.reflect.Method;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** 펌프가 물을 보내는 동안 밭을 적시고 작물을 조금 더 빨리 키운다. */
public class SprinklerBlockEntity extends BlockEntity {
	/** 물을 맞으면 빨리 자라는 작물. */
	private static final TagKey<Block> WATERED_CROPS =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulIrrigation.ID, "watered_crops"));
	/** 밭을 살피는 간격. */
	static final int INTERVAL = 80;
	/** 게임이 한 틱에 청크 한 구역(16x16x16)에서 무작위로 고르는 칸은 4096칸 가운데 하나씩이다. */
	private static final float SECTION_BLOCKS = 4096.0F;
	private static final @Nullable Method OLD_RULE = findOldRule();
	private long suppliedUntil = Long.MIN_VALUE;

	SprinklerBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulIrrigation.SPRINKLER_ENTITY, pos, state);
	}

	Spray spray() {
		BlockState state = this.getBlockState();
		return new Spray(this.worldPosition, state.getValue(SprinklerBlock.FACING), ((SprinklerBlock)state.getBlock()).radius);
	}

	float extraGrowth() {
		return ((SprinklerBlock)this.getBlockState().getBlock()).extraGrowth;
	}

	boolean isSpraying() {
		return this.getBlockState().getValue(SprinklerBlock.SPRAYING);
	}

	void supply(final ServerLevel level) {
		this.suppliedUntil = level.getLevelData().getGameTime() + PumpBlockEntity.SUPPLY_LASTS;
	}

	void tick(final ServerLevel level) {
		if (this.suppliedUntil == Long.MIN_VALUE && this.isSpraying()) {
			// 방금 불러왔다. 펌프가 다시 물을 보낼 때까지 끄지 않는다
			this.supply(level);
		}
		boolean supplied = level.getLevelData().getGameTime() <= this.suppliedUntil;
		boolean started = supplied && !this.isSpraying();
		if (supplied != this.isSpraying()) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(SprinklerBlock.SPRAYING, supplied), 2);
		}
		if (started) {
			this.water(level, 0.0F);
		} else if (supplied && Math.floorMod(level.getLevelData().getGameTime() + this.worldPosition.hashCode(), INTERVAL) == 0) {
			this.water(level, this.extraGrowth() * INTERVAL * randomTickSpeed(level) / SECTION_BLOCKS);
		}
	}

	/** 1.21.10까지는 게임 규칙의 형식이 달라서, 게임 안에서 쓰는 이름으로 getInt(RULE_RANDOMTICKING)을 부른다. */
	private static int randomTickSpeed(final ServerLevel level) {
		if (OLD_RULE == null) {
			return level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
		}
		try {
			return (int)OLD_RULE.invoke(level.getGameRules(), GameRules.class.getField("field_19399").get(null));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static @Nullable Method findOldRule() {
		return Arrays.stream(GameRules.class.getMethods()).filter(method -> method.getName().equals("method_8356")).findFirst().orElse(null);
	}

	/** 닿는 밭을 모두 적시고, 작물마다 growth번(1보다 작으면 그 확률로) 자랄 기회를 더 준다. */
	void water(final ServerLevel level, final float growth) {
		Spray spray = this.spray();
		for (int across = 0; across < spray.width(); across++) {
			for (int along = 0; along < spray.width(); along++) {
				BlockPos column = spray.column(across, along);
				if (level.isLoaded(column)) {
					spray.fall(level, column, pos -> this.wet(level, pos, growth));
				}
			}
		}
	}

	private void wet(final ServerLevel level, final BlockPos pos, final float growth) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof FarmBlock) {
			if (state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
				level.setBlock(pos.immutable(), state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), 2);
			}
		} else if (growth > 0.0F && state.is(WATERED_CROPS)) {
			RandomSource random = level.getRandom();
			int times = (int)growth + (random.nextFloat() < growth % 1.0F ? 1 : 0);
			// 범위가 겹치면 가장 빠른 한 대만 키운다
			if (times > 0 && Sprinklers.fastest(level, pos) == this) {
				BlockPos crop = pos.immutable();
				for (int i = 0; i < times; i++) {
					BlockState now = level.getBlockState(crop);
					if (now.is(WATERED_CROPS) && now.isRandomlyTicking()) {
						now.randomTick(level, crop, random);
					}
				}
			}
		}
	}
}
