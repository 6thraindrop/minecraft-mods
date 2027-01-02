package slabs.test;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** 플레이어가 누르는 것과 같은 길로 블록을 놓는 시험 도구. 위치는 시험 구역 기준, 조준은 누른 블록 안의 0~1이다. */
final class Bench {
	final GameTestHelper test;
	final ServerLevel level;

	Bench(final GameTestHelper test) {
		this.test = test;
		this.level = test.getLevel();
	}

	/** 놓였으면 true. */
	boolean use(final ItemLike item, final BlockPos clicked, final Direction face, final double x, final double y, final double z, final Direction look, final boolean sneak) {
		return use(this.level, new ItemStack(item, 8), this.test.absolutePos(clicked), face, x, y, z, look, sneak);
	}

	static boolean use(
		final ServerLevel level, final ItemStack stack, final BlockPos pos, final Direction face, final double x, final double y, final double z, final Direction look, final boolean sneak
	) {
		FakePlayer player = ready(level, stack, look, sneak);
		BlockHitResult hit = hit(pos, face, x, y, z);
		boolean placed = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
		player.setShiftKeyDown(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return placed;
	}

	static BlockHitResult hit(final BlockPos pos, final Direction face, final double x, final double y, final double z) {
		return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x, y, z), face, pos, false);
	}

	/** 그 아이템을 들고 그쪽을 보는 플레이어. */
	static FakePlayer ready(final ServerLevel level, final ItemStack stack, final Direction look, final boolean sneak) {
		FakePlayer player = FakePlayer.get(level);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.setShiftKeyDown(sneak);
		player.setYRot(look.toYRot());
		player.setXRot(0);
		return player;
	}

	BlockState state(final BlockPos pos) {
		return this.test.getBlockState(pos);
	}

	<T extends Comparable<T>> void has(final BlockPos pos, final Property<T> property, final T value, final String name) {
		BlockState state = this.state(pos);
		this.check(state.hasProperty(property) && state.getValue(property) == value || state.hasProperty(property) && state.getValue(property).equals(value), name + ": " + state);
	}

	/** 블록의 겉상자를 픽셀로. */
	String box(final BlockPos pos) {
		BlockPos at = this.test.absolutePos(pos);
		var box = this.level.getBlockState(at).getShape(this.level, at, CollisionContext.empty()).bounds();
		return "%d %d %d - %d %d %d".formatted(px(box.minX), px(box.minY), px(box.minZ), px(box.maxX), px(box.maxY), px(box.maxZ));
	}

	private static int px(final double value) {
		return (int) Math.round(value * 16);
	}

	void same(final Object actual, final Object expected, final String name) {
		this.check(actual.equals(expected), name + ": " + actual + " (기대 " + expected + ")");
	}

	void check(final boolean ok, final String name) {
		this.test.assertTrue(ok, name);
	}
}
