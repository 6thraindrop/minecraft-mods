package bountifulcrops.farmland;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public class TreadLightlyTest {
	private static final BlockPos SOIL = new BlockPos(1, 1, 1);

	/** 규칙을 바꾸고 되돌리는 일을 한 틱 안에서 끝낸다. */
	@GameTest
	public void farmlandIsTrampledOnlyWhenRuleIsOff(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (Entity walker : new Entity[] {test.makeMockPlayer(GameType.SURVIVAL), test.spawnWithNoFreeWill(EntityTypes.COW, SOIL.above(3))}) {
			test.setBlock(SOIL, Blocks.FARMLAND);
			for (int i = 0; i < 50; i++) {
				fall(test, walker);
			}
			// 새 월드에서는 켜져 있다
			test.assertBlockPresent(Blocks.FARMLAND, SOIL);
			level.getGameRules().set(TreadLightly.PROTECT_FARMLAND, false, level.getServer());
			try {
				fall(test, walker);
			} finally {
				level.getGameRules().set(TreadLightly.PROTECT_FARMLAND, true, level.getServer());
			}
			test.assertBlockPresent(Blocks.DIRT, SOIL);
		}
		test.succeed();
	}

	private static void fall(final GameTestHelper test, final Entity walker) {
		BlockPos soil = test.absolutePos(SOIL);
		Blocks.FARMLAND.fallOn(test.getLevel(), test.getLevel().getBlockState(soil), soil, walker, 3.0);
	}
}
