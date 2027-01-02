package slabs.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import slabs.Ghost;

/** 조준한 곳에 놓일 자리를 테두리로 보여 준다. 밝은 블록 위에서도 보이도록 흰 선 밑에 어두운 선을 깐다. */
final class GhostOutline {
	private static final RenderStateDataKey<Ghost> KEY = RenderStateDataKey.create(() -> "slabs ghost");
	private static final int LIGHT = 0xFFFFFFFF;
	private static final int DARK = 0xFF000000;

	private GhostOutline() {
	}

	static void init() {
		LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> context.levelState().setData(KEY, find(Minecraft.getInstance(), hit)));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			Ghost ghost = context.levelState().getData(KEY);
			if (ghost == null) {
				return;
			}

			Vec3 offset = Vec3.atLowerCornerOf(ghost.pos()).subtract(context.levelState().cameraRenderState.pos);
			float width = context.gameRenderer().gameRenderState().windowRenderState.appropriateLineWidth;
			PoseStack poseStack = context.poseStack();
			poseStack.pushPose();
			poseStack.translate(offset.x, offset.y, offset.z);
			context.submitNodeCollector().submitShapeOutline(poseStack, ghost.shape(), RenderTypes.lines(), DARK, width * 2.5F, true);
			context.submitNodeCollector().submitShapeOutline(poseStack, ghost.shape(), RenderTypes.linesDepthBias(), LIGHT, width, true);
			poseStack.popPose();
		});
	}

	private static @Nullable Ghost find(final Minecraft client, final @Nullable HitResult hit) {
		LocalPlayer player = client.player;
		if (player == null || !player.getAbilities().mayBuild || client.gui.hud.isHidden() || client.getCameraEntity() != player) {
			return null;
		}

		if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK || !client.level.getWorldBorder().isWithinBounds(block.getBlockPos())) {
			return null;
		}

		if (!player.isSecondaryUseActive() && isOperated(client, block)) {
			return null;
		}

		// 주로 쓰는 손에 다른 블록을 들었으면 그 블록이 먼저 놓인다
		boolean otherBlock = player.getMainHandItem().getItem() instanceof BlockItem && !Ghost.knows(player.getMainHandItem());
		InteractionHand hand = Ghost.knows(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		return otherBlock ? null : Ghost.of(player, hand, block);
	}

	/** 그냥 누르면 블록이 놓이지 않고 열리거나 작동하는지. */
	private static boolean isOperated(final Minecraft client, final BlockHitResult hit) {
		BlockState state = client.level.getBlockState(hit.getBlockPos());
		return state.getMenuProvider(client.level, hit.getBlockPos()) != null
			|| state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
			|| state.is(BlockTags.BUTTONS) || state.is(BlockTags.BEDS) || state.is(Blocks.LEVER);
	}
}
