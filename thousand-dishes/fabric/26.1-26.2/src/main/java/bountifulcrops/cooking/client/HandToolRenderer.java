package bountifulcrops.cooking.client;

import bountifulcrops.cooking.HandToolBlock;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.Tool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 도마와 프라이팬에 올린 재료를 눕혀서 보여 준다. */
public class HandToolRenderer implements BlockEntityRenderer<HandToolBlockEntity, HandToolRenderer.State> {
	/** 재료가 하나보다 많으면 가운데에서 이만큼 떨어뜨려 둥글게 놓는다. */
	private static final float SPREAD = 0.16F;
	private static final float SIZE = 0.3F;
	private final ItemModelResolver models;

	public HandToolRenderer(final BlockEntityRendererProvider.Context context) {
		this.models = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		private final List<ItemStackRenderState> items = new ArrayList<>();
		private float height;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		final HandToolBlockEntity entity, final State state, final float partialTicks, final Vec3 camera, final ModelFeatureRenderer.@Nullable CrumblingOverlay breaking
	) {
		BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, camera, breaking);
		state.items.clear();
		state.height = ((HandToolBlock)entity.getBlockState().getBlock()).tool() == Tool.CUTTING_BOARD ? 0.075F : 0.08F;
		int seed = (int)entity.getBlockPos().asLong();
		for (ItemStack stack : entity.items()) {
			if (!stack.isEmpty()) {
				ItemStackRenderState item = new ItemStackRenderState();
				this.models.updateForTopItem(item, stack, ItemDisplayContext.FIXED, entity.getLevel(), null, seed + state.items.size());
				state.items.add(item);
			}
		}
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		int count = state.items.size();
		for (int i = 0; i < count; i++) {
			double angle = 2 * Math.PI * i / count;
			float spread = count == 1 ? 0.0F : SPREAD;
			pose.pushPose();
			// 겹친 자리가 깜박이지 않게 조금씩 높인다
			pose.translate(0.5F + (float)Math.sin(angle) * spread, state.height + i * 0.004F, 0.5F + (float)Math.cos(angle) * spread);
			pose.mulPose(Axis.XP.rotationDegrees(90.0F));
			pose.scale(SIZE, SIZE, SIZE);
			state.items.get(i).submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
