package slabs.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 조준했을 때 놓일 자리의 테두리가 보이는지 찍는다. */
public class GhostLookTest implements FabricClientGameTest {
	private static final int FLOOR = -50;

	@Override
	public void runTest(final ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runCommand("time set noon");
			server.runOnServer(s -> build(s.overworld()));
			server.runCommand("gamemode creative @a");
			this.shot(context, world, "ghost_middle_slab", "minecraft:oak_slab", 1.5, 2.6, 0);
			this.shot(context, world, "ghost_top_slab", "minecraft:oak_slab", 1.5, 2.6, -8);
			this.shot(context, world, "ghost_vertical_wall", "slabs:oak_vertical_slab", 1.5, 2.6, 0);
			this.shot(context, world, "ghost_vertical_floor", "slabs:oak_vertical_slab", 1.5, 3.5, 40);
			this.shot(context, world, "ghost_mini_wall", "slabs:oak_mini", 1.5, 2.6, 0);
			this.shot(context, world, "ghost_mini_floor", "slabs:oak_mini", 1.3, 3.5, 40);
			this.shot(context, world, "ghost_on_white", "slabs:quartz_mini", 5.5, 2.6, 0);
			this.shot(context, world, "ghost_merge", "minecraft:oak_slab", 9.5, 3, 30);
			this.shot(context, world, "no_ghost_on_chest", "slabs:oak_mini", 13.5, 2.6, 8);
			this.shot(context, world, "no_ghost_other_block", "minecraft:stone", 1.5, 2.6, 0);
		}
	}

	private void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String item, final double x, final double z, final int pitch) {
		world.getServer().runCommand("clear @a");
		world.getServer().runCommand("give @a " + item);
		world.getServer().runCommand("tp @a %s %s %s 180 %s".formatted(x, FLOOR + 1, z, pitch));
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.waitTicks(5);
		context.takeScreenshot(name);
	}

	private static void build(final ServerLevel level) {
		for (int x = -4; x <= 18; x++) {
			for (int z = -4; z <= 6; z++) {
				level.setBlock(at(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
			}

			for (int y = 1; y <= 3; y++) {
				Block wall = x >= 4 && x <= 7 ? Blocks.SNOW_BLOCK : Blocks.STONE_BRICKS;
				level.setBlock(at(x, y, -1), wall.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}

		level.setBlockAndUpdate(at(9, 1, 1), Blocks.OAK_SLAB.defaultBlockState());
		level.setBlockAndUpdate(at(13, 1, 0), Blocks.CHEST.defaultBlockState());
		level.setBlockAndUpdate(at(13, 2, 0), Blocks.CRAFTING_TABLE.defaultBlockState());
	}

	private static BlockPos at(final int x, final int y, final int z) {
		return new BlockPos(x, FLOOR + y, z);
	}
}
