package bountifulcrops.farmland;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public class TreadLightlyTest {
	private static final BlockPos SOIL = new BlockPos(1, 2, 1);

	/** 규칙을 바꾸고 되돌리는 일을 한 틱 안에서 끝낸다. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void farmlandIsTrampledOnlyWhenRuleIsOff(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (Entity walker : new Entity[] {test.makeMockPlayer(GameType.SURVIVAL), test.spawnWithNoFreeWill(EntityType.COW, SOIL.above(3))}) {
			test.setBlock(SOIL, Blocks.FARMLAND);
			for (int i = 0; i < 50; i++) {
				fall(test, walker);
			}
			// 새 월드에서는 켜져 있다
			test.assertBlockPresent(Blocks.FARMLAND, SOIL);
			level.getGameRules().getRule(TreadLightly.PROTECT_FARMLAND).set(false, level.getServer());
			try {
				fall(test, walker);
			} finally {
				level.getGameRules().getRule(TreadLightly.PROTECT_FARMLAND).set(true, level.getServer());
			}
			test.assertBlockPresent(Blocks.DIRT, SOIL);
		}
		test.succeed();
	}

	/** 게임 규칙 명령이 콜론이 든 이름을 읽고, 다시 켤 수 있다. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void commandChangesRule(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (boolean value : new boolean[] {false, true}) {
			level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "gamerule tread_lightly:protect_farmland " + value);
			test.assertTrue(level.getGameRules().getBoolean(TreadLightly.PROTECT_FARMLAND) == value, "the command should set the rule to " + value);
		}
		test.succeed();
	}

	private static void fall(final GameTestHelper test, final Entity walker) {
		BlockPos soil = test.absolutePos(SOIL);
		Blocks.FARMLAND.fallOn(test.getLevel(), test.getLevel().getBlockState(soil), soil, walker, 3.0F);
	}
}
