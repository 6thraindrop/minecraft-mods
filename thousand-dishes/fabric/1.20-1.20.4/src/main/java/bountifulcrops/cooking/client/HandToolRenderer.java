package bountifulcrops.cooking.client;

import bountifulcrops.cooking.HandToolBlock;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.Tool;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** 도마와 프라이팬에 올린 재료를 눕혀서 보여 준다. */
class HandToolRenderer implements BlockEntityRenderer<HandToolBlockEntity> {
	/** 재료가 하나보다 많으면 가운데에서 이만큼 떨어뜨려 둥글게 놓는다. */
	private static final float SPREAD = 0.16F;
	private static final float SIZE = 0.3F;

	/** 1.21.5의 모양. */
	public void method_3569(final BlockEntity entity, final float partialTick, final PoseStack pose, final MultiBufferSource buffers, final int light, final int overlay, final Vec3 camera) {
		this.render((HandToolBlockEntity)entity, partialTick, pose, buffers, light, overlay);
	}

	@Override
	public void render(final HandToolBlockEntity entity, final float partialTick, final PoseStack pose, final MultiBufferSource buffers, final int light, final int overlay) {
		float height = ((HandToolBlock)entity.getBlockState().getBlock()).tool() == Tool.CUTTING_BOARD ? 0.075F : 0.08F;
		int seed = (int)entity.getBlockPos().asLong();
		List<ItemStack> items = entity.items().stream().filter(stack -> !stack.isEmpty()).toList();
		for (int i = 0; i < items.size(); i++) {
			double angle = 2 * Math.PI * i / items.size();
			float spread = items.size() == 1 ? 0.0F : SPREAD;
			pose.pushPose();
			// 겹친 자리가 깜박이지 않게 조금씩 높인다
			pose.translate(0.5F + (float)Math.sin(angle) * spread, height + i * 0.004F, 0.5F + (float)Math.cos(angle) * spread);
			// 돌리는 함수의 인자가 1.21.5에서 바뀌어서 직접 돌린다
			pose.last().pose().rotateX((float)Math.PI / 2);
			pose.last().normal().rotateX((float)Math.PI / 2);
			pose.scale(SIZE, SIZE, SIZE);
			Minecraft.getInstance().getItemRenderer().renderStatic(items.get(i), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.getLevel(), seed + i);
			pose.popPose();
		}
	}
}
