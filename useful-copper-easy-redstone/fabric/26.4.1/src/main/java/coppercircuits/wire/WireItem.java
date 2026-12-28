package coppercircuits.wire;

import coppercircuits.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/** 손에 든 전선. 녹과 밀랍은 아이템에도 남아, 뗐다 다시 붙여도 새것이 되지 않는다. */
public class WireItem extends BlockItem {
	private final @Nullable DyeColor coat;

	public WireItem(final @Nullable DyeColor coat, final Item.Properties properties) {
		super(Content.WIRE, properties);
		this.coat = coat;
	}

	/** 그 색의 새 전선. */
	public static ItemStack of(final @Nullable DyeColor coat) {
		return new ItemStack(Content.wireItem(coat));
	}

	public static ItemStack stackOf(final Strand strand) {
		ItemStack stack = of(strand.coat);
		if (strand.age != WeatherState.UNAFFECTED) {
			stack.set(Content.OXIDATION, strand.age);
		}

		if (strand.waxed) {
			stack.set(Content.WAXED, true);
		}

		return stack;
	}

	@Override
	public Component getName(final ItemStack stack) {
		Component name = super.getName(stack);
		WeatherState age = stack.get(Content.OXIDATION);
		if (age != null && age != WeatherState.UNAFFECTED) {
			name = Component.translatable("item.useful_copper_easy_redstone.oxidation." + age.getSerializedName(), name);
		}

		return stack.has(Content.WAXED) ? Component.translatable("item.useful_copper_easy_redstone.waxed", name) : name;
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		if (CopperWireBlock.hasAnyFace(context.getClickedBlockState())) {
			return InteractionResult.FAIL;
		}

		BlockPlaceContext place = new BlockPlaceContext(context);
		BlockPos pos = place.getClickedPos();
		Direction face = place.replacingClickedOnBlock() ? Direction.DOWN : context.getClickedFace().getOpposite();
		BlockState old = level.getBlockState(pos);
		boolean onWire = CopperWireBlock.hasAnyFace(old);
		if (CopperWireBlock.hasFace(old, face) || !onWire && !place.canPlace() || level.isOutsideBuildHeight(pos) || !MultifaceBlock.canAttachTo(level, pos, face)) {
			return InteractionResult.FAIL;
		}

		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		Strand strand = new Strand(this.coat, stack.getOrDefault(Content.OXIDATION, WeatherState.UNAFFECTED), stack.has(Content.WAXED));
		Content.WIRE.add(level, pos, face, strand);
		BlockState placed = level.getBlockState(pos);
		var sounds = placed.getSounds(level);
		var sound = this.getPlaceSound(sounds);
		if (sound != null) {
			level.playSound(player, pos, sound, SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8F);
		}

		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, placed));
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
