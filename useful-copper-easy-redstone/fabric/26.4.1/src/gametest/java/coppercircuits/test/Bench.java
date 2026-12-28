package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 플레이어가 하는 것과 같은 길로 전선을 놓고 누르는 시험 도구. 위치는 시험 구역 기준이다. */
final class Bench {
	final GameTestHelper test;
	final FakePlayer player;

	Bench(final GameTestHelper test) {
		this.test = test;
		this.player = FakePlayer.get(test.getLevel());
		this.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		this.player.setShiftKeyDown(false);
	}

	static ItemStack wire(final @Nullable DyeColor coat, final WeatherState age) {
		ItemStack stack = new ItemStack(Content.wireItem(coat), 64);
		if (age != WeatherState.UNAFFECTED) {
			stack.set(Content.OXIDATION, age);
		}

		return stack;
	}

	void stone(final BlockPos pos) {
		this.test.setBlock(pos, Blocks.STONE);
	}

	/** 받침 블록이 없으면 놓고, 그 면에 아이템을 붙인다. */
	void put(final ItemStack stack, final BlockPos pos, final Direction face) {
		BlockPos support = pos.relative(face);
		if (this.test.getBlockState(support).isAir()) {
			this.stone(support);
		}

		attach(this.player, stack, this.test.absolutePos(pos), face);
	}

	/** 월드 위치의 그 면에 아이템을 붙인다. */
	static void attach(final Player player, final ItemStack stack, final BlockPos pos, final Direction face) {
		BlockPos support = pos.relative(face);
		Vec3 hit = Vec3.atCenterOf(support).relative(face.getOpposite(), 0.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face.getOpposite(), support, false)));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	void wire(final BlockPos pos, final Direction face) {
		this.put(wire(null, WeatherState.UNAFFECTED), pos, face);
	}

	void wire(final BlockPos pos) {
		this.wire(pos, Direction.DOWN);
	}

	void floorLever(final BlockPos pos) {
		if (this.test.getBlockState(pos.below()).isAir()) {
			this.stone(pos.below());
		}

		this.test.setBlock(pos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
	}

	Strand strand(final BlockPos pos, final Direction face) {
		Strand strand = WireNetwork.strandAt(this.test.getLevel(), this.test.absolutePos(pos), face);
		this.test.assertTrue(strand != null, "전선이 있어야 한다: " + pos + " " + face);
		return strand;
	}

	int strength(final BlockPos pos, final Direction face) {
		return this.strand(pos, face).strength();
	}

	int strength(final BlockPos pos) {
		return this.strength(pos, Direction.DOWN);
	}

	void same(final Object value, final Object expected, final String name) {
		this.test.assertTrue(expected.equals(value), name + ": " + expected + "여야 하는데 " + value);
	}

	/** 그 면의 전선 가운데를 누른다. */
	void use(final ItemStack stack, final BlockPos pos, final Direction face) {
		this.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos target = this.test.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(target).relative(face, 0.45);
		BlockHitResult result = new BlockHitResult(hit, face.getOpposite(), target, false);
		this.player.gameMode.useItemOn(this.player, this.test.getLevel(), stack, InteractionHand.MAIN_HAND, result);
	}

	/** 맨손으로 전선과 기기를 차례로 눌러 잇거나 끊는다. */
	void link(final BlockPos wire, final BlockPos device) {
		this.use(ItemStack.EMPTY, wire, Direction.DOWN);
		this.use(ItemStack.EMPTY, device, Direction.DOWN);
	}

	void link(final BlockPos wire, final Direction face, final BlockPos device) {
		this.use(ItemStack.EMPTY, wire, face);
		this.use(ItemStack.EMPTY, device, Direction.DOWN);
	}

	void device(final Block block, final BlockPos pos, final Direction front) {
		if (this.test.getBlockState(pos.below()).isAir()) {
			this.stone(pos.below());
		}

		this.player.setYRot(front.toYRot());
		this.player.setYHeadRot(front.toYRot());
		this.player.setXRot(0);
		this.put(new ItemStack(block), pos, Direction.DOWN);
	}

	BlockState state(final BlockPos pos) {
		return this.test.getBlockState(pos);
	}
}
