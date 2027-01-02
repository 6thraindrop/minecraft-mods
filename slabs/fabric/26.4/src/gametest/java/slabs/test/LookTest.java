package slabs.test;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import slabs.MiniBlock;
import slabs.Slabs;
import slabs.VerticalSlabBlock;
import slabs.VerticalSlabBlock.Place;

/** 실제 게임 화면에서 생김새를 찍고, 손으로 놓은 조각이 화면과 다시 불러온 세계에서도 같은 자리에 있는지 본다. */
public class LookTest implements FabricClientGameTest {
	private static final int FLOOR = -50;
	private static final BlockPos SPOT = at(4, 2, 14);
	private ServerLevel level;

	@Override
	public void runTest(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> client.gui.overlay() == null);
		context.runOnClient(client -> {
			var models = client.getModelManager().getBlockStateModelSet();
			Slabs.FAMILIES.values().forEach(family -> List.of(family.middle(), family.vertical(), family.mini()).forEach(block ->
				block.getStateDefinition().getPossibleStates().forEach(state -> check(models.get(state) != models.missingModel(), "모델 " + state))
			));
			Slabs.FAMILIES.forEach((slab, family) -> {
				check(family.middle().getName().getString().equals(slab.getName().getString()), "중앙 반블록 이름 " + family.middle());
				check(family.vertical().getName().getString().endsWith(" 세로 반 블록"), "세로 반블록 이름 " + family.vertical());
				check(family.mini().getName().getString().endsWith(" 미니"), "미니 이름 " + family.mini());
			});
		});
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("gamerule minecraft:send_command_feedback false");
			world.getServer().runOnServer(server -> this.build(server.overworld()));
			this.playByHand(context, world);
			this.look(context, world, "slabs", 3.5, 5, 6.5, 180, 40);
			this.look(context, world, "slabs_below", 3.5, 1.2, 4.5, 180, -15);
			this.look(context, world, "minis", 12.5, 5, 6.5, 180, 40);
			this.look(context, world, "banded", 20, 4, 5, 180, 35);
			this.look(context, world, "all_materials", 21, 10, 24, 180, 45);
			this.creativeTab(context, world);
			save = world.getWorldSave();
		}

		try (TestSingleplayerContext world = save.open()) {
			this.look(context, world, "minis_reloaded", 12.5, 5, 6.5, 180, 40);
			context.runOnClient(client -> check(box(client.level, SPOT).equals("4 4 0 - 12 12 16"), "다시 불러온 조각 " + box(client.level, SPOT)));
		}
	}

	private static BlockPos at(final int x, final int y, final int z) {
		return new BlockPos(x, FLOOR + y, z);
	}

	private static void check(final boolean ok, final String name) {
		if (!ok) {
			throw new AssertionError(name + "이(가) 맞지 않는다");
		}
	}

	private static String box(final net.minecraft.world.level.Level level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		var box = state.getShape(level, pos, CollisionContext.empty()).bounds();
		return "%.0f %.0f %.0f - %.0f %.0f %.0f".formatted(box.minX * 16, box.minY * 16, box.minZ * 16, box.maxX * 16, box.maxY * 16, box.maxZ * 16);
	}

	private void look(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final double x, final double y, final double z, final int yaw, final int pitch) {
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("tp @a %s %s %s %s %s".formatted(x, FLOOR + y - 1.62, z, yaw, pitch));
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.waitTicks(5);
		context.takeScreenshot(name);
	}

	/** 사람이 하듯 벽을 보고 미니 조각 둘을 이어 놓는다. */
	private void playByHand(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");
		server.runCommand("give @a slabs:oak_mini 5");
		server.runOnServer(s -> this.level.setBlockAndUpdate(SPOT.north(), Blocks.STONE.defaultBlockState()));
		server.runCommand("tp @a 4.5 %s 16.5 180 3".formatted(FLOOR + 1));
		context.waitTicks(10);
		for (int i = 0; i < 2; i++) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(8);
		}

		server.runOnServer(s -> {
			check(box(this.level, SPOT).equals("4 4 0 - 12 12 16"), "손으로 놓은 조각 " + this.level.getBlockState(SPOT) + box(this.level, SPOT));
			check(s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == 3, "쓴 조각 수");
		});
		context.runOnClient(client -> check(box(client.level, SPOT).equals("4 4 0 - 12 12 16"), "화면의 조각 " + box(client.level, SPOT)));
		context.takeScreenshot("placed_by_hand");
		// 반쯤 부수다 멈추면 그대로 있고, 끝까지 부수면 놓은 개수만큼 떨어진다
		context.getInput().holdKeyFor(options -> options.keyAttack, 30);
		context.takeScreenshot("breaking");
		context.waitTicks(5);
		server.runOnServer(s -> check(this.level.getBlockState(SPOT).getBlock() instanceof MiniBlock, "부수다 만 조각"));
		server.runCommand("clear @a");
		context.getInput().holdKeyFor(options -> options.keyAttack, 80);
		context.waitTicks(40);
		server.runOnServer(s -> {
			check(this.level.getBlockState(SPOT).isAir(), "부순 자리");
			int dropped = this.level.getEntitiesOfClass(ItemEntity.class, new AABB(SPOT).inflate(6)).stream().mapToInt(item -> item.getItem().getCount()).sum();
			int picked = s.getPlayerList().getPlayers().getFirst().getInventory().countItem(Slabs.FAMILIES.get(Blocks.OAK_SLAB).mini().asItem());
			check(dropped + picked == 2, "떨어진 조각 " + dropped + ", 주운 조각 " + picked);
			this.pieces(Slabs.FAMILIES.get(Blocks.OAK_SLAB).mini(), SPOT);
		});
	}

	/** 벽에 붙은 조각 둘을 다시 놓는다. */
	private void pieces(final MiniBlock block, final BlockPos spot) {
		Bench.use(this.level, new ItemStack(block), spot.north(), Direction.SOUTH, 0.5, 0.5, 1, Direction.NORTH, false);
		Bench.use(this.level, new ItemStack(block), spot, Direction.SOUTH, 0.5, 0.5, 0.5, Direction.NORTH, false);
	}

	private void creativeTab(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode creative @a");
		context.waitTicks(5);
		context.setScreen(() -> {
			try {
				var selected = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
				selected.setAccessible(true);
				selected.set(null, BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Slabs.id("slabs")));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}

			var client = net.minecraft.client.Minecraft.getInstance();
			return new CreativeModeInventoryScreen(client.player, client.level.enabledFeatures(), false);
		});
		context.waitTicks(5);
		context.takeScreenshot("creative_tab");
		context.setScreen(() -> null);
	}

	private void set(final BlockState state, final int x, final int y, final int z) {
		this.level.setBlockAndUpdate(at(x, y, z), state);
	}

	private static BlockState vertical(final Block slab, final Axis axis, final Place place) {
		return Slabs.FAMILIES.get(slab).vertical().defaultBlockState().setValue(VerticalSlabBlock.AXIS, axis).setValue(VerticalSlabBlock.PLACE, place);
	}

	private void build(final ServerLevel overworld) {
		this.level = overworld;
		for (int x = -4; x <= 46; x++) {
			for (int z = -4; z <= 24; z++) {
				overworld.setBlock(at(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}

		// 가로 중앙, 세로 세 자리, 두 방향, 꽉 찬 것
		Block[] slabs = {Blocks.OAK_SLAB, Blocks.SANDSTONE_SLAB, Blocks.STONE_BRICK_SLAB};
		for (int row = 0; row < slabs.length; row++) {
			int z = row * 2 - 1;
			this.set(Slabs.middle(slabs[row]).defaultBlockState(), -1, 1, z);
			this.set(Slabs.middle(slabs[row]).defaultBlockState(), 0, 1, z);
			int x = 1;
			for (Axis axis : new Axis[] {Axis.Z, Axis.X}) {
				for (Place place : Place.values()) {
					this.set(vertical(slabs[row], axis, place), x++, 1, z);
				}
			}
		}

		// 미니 조각: 한 개, 중앙, 계단 모양, 체스판, 가득, 기둥
		for (int row = 0; row < slabs.length; row++) {
			MiniBlock mini = Slabs.FAMILIES.get(slabs[row]).mini();
			int z = row * 2 - 1;
			this.pieces(mini, 10, z, new double[][] {{0.1, 0.1}});
			this.pieces(mini, 11, z, new double[][] {{0.5, 0.5}});
			this.pieces(mini, 12, z, new double[][] {{0.1, 0.1}, {0.9, 0.1}, {0.1, 0.9}, {0.9, 0.9}, {0.1, 0.1}, {0.9, 0.1}});
			this.pieces(mini, 14, z, new double[][] {{0.1, 0.1}, {0.9, 0.9}});
			this.pieces(mini, 15, z, new double[][] {{0.5, 0.5}, {0.5, 0.5}});
			this.set(mini.defaultBlockState().setValue(MiniBlock.COUNT, 8), 16, 1, z);
		}

		int x = 18;
		for (Block slab : new Block[] {Blocks.SMOOTH_STONE_SLAB, Blocks.POLISHED_CALCITE_SLAB}) {
			this.set(slab.defaultBlockState(), x, 1, 0);
			this.set(Slabs.middle(slab).defaultBlockState(), x + 1, 1, 0);
			this.set(vertical(slab, Axis.Z, Place.HIGH), x, 1, 2);
			this.set(vertical(slab, Axis.Z, Place.DOUBLE), x + 1, 1, 2);
			this.pieces(Slabs.FAMILIES.get(slab).mini(), x, 4, new double[][] {{0.5, 0.5}});
			x += 2;
		}

		int i = 0;
		for (Slabs.Family family : Slabs.FAMILIES.values()) {
			int column = 8 + i % 27;
			int z = 9 + i / 27 * 3;
			this.set(family.vertical().defaultBlockState().setValue(VerticalSlabBlock.PLACE, Place.MIDDLE), column, 1, z);
			this.set(family.middle().defaultBlockState(), column, 2, z);
			this.pieces(family.mini(), column, z + 1, new double[][] {{0.5, 0.1}});
			i++;
		}
	}

	/** 바닥의 그 자리를 위에서 차례로 눌러 쌓는다. */
	private void pieces(final MiniBlock block, final int x, final int z, final double[][] aims) {
		BlockPos pos = at(x, 1, z);
		for (double[] aim : aims) {
			double top = 0;
			for (var box : this.level.getBlockState(pos).getShape(this.level, pos, CollisionContext.empty()).toAabbs()) {
				if (box.minX <= aim[0] && aim[0] <= box.maxX && box.minZ <= aim[1] && aim[1] <= box.maxZ) {
					top = Math.max(top, box.maxY);
				}
			}

			BlockPos clicked = top == 0 ? pos.below() : pos;
			check(Bench.use(this.level, new ItemStack(block), clicked, Direction.UP, aim[0], top == 0 ? 1 : top, aim[1], Direction.NORTH, false), "조각 놓기 " + block + pos);
		}
	}
}
