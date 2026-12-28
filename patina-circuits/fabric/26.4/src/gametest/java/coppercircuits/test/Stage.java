package coppercircuits.test;

import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 게임 화면 시험에서 무대를 만들고 찍는 도구. */
abstract class Stage implements FabricClientGameTest {
	static final int FLOOR = -50;
	ServerLevel level;
	FakePlayer player;

	static void prepare(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> client.gui.overlay() == null);
	}

	/** 넓은 돌바닥을 깔고 그 위를 비운다. */
	void floor(final ServerLevel overworld) {
		this.level = overworld;
		this.player = FakePlayer.get(overworld);
		for (int x = -4; x <= 34; x++) {
			for (int z = -4; z <= 18; z++) {
				this.set(Blocks.SMOOTH_STONE, x, 0, z);
				for (int y = 1; y <= 8; y++) {
					this.level.setBlock(at(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	void look(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final double x, final double y, final double z, final int yaw, final int pitch) {
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runCommand("time set noon");
		world.getServer().runCommand("tp @a %s %s %s %s %s".formatted(x, FLOOR + y - 1.62, z, yaw, pitch));
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.waitTicks(5);
		context.takeScreenshot(name);
	}

	static BlockPos at(final int x, final int y, final int z) {
		return new BlockPos(x, FLOOR + y, z);
	}

	static int strength(final ServerLevel level, final int x, final int y, final int z) {
		Strand strand = WireNetwork.strandAt(level, at(x, y, z), Direction.DOWN);
		return strand == null ? -1 : strand.strength();
	}

	static void check(final boolean ok, final String name) {
		if (!ok) {
			throw new AssertionError(name + "가 맞지 않는다");
		}
	}

	void set(final Block block, final int x, final int y, final int z) {
		this.level.setBlockAndUpdate(at(x, y, z), block.defaultBlockState());
	}

	void wire(final @Nullable DyeColor coat, final WeatherState age, final int x, final int y, final int z, final Direction face) {
		Bench.attach(this.player, Bench.wire(coat, age), at(x, y, z), face);
	}

	void device(final Block block, final int x, final int z, final Direction front) {
		this.player.setYRot(front.toYRot());
		this.player.setYHeadRot(front.toYRot());
		this.player.setXRot(0);
		Bench.attach(this.player, new ItemStack(block), at(x, 1, z), Direction.DOWN);
	}

	void use(final BlockPos pos, final boolean crouch) {
		this.player.setShiftKeyDown(crouch);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.DOWN, 0.45), Direction.UP, pos, false);
		this.player.gameMode.useItemOn(this.player, this.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
		this.player.setShiftKeyDown(false);
	}

	void link(final int wireX, final int deviceX, final int z) {
		this.use(at(wireX, 1, z), false);
		this.use(at(deviceX, 1, z), false);
	}
}
