package bountifulcrops.cooking.client;

import bountifulcrops.cooking.HandToolBlock;
import bountifulcrops.cooking.HandToolBlockEntity;
import bountifulcrops.cooking.Tool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** {@link HandToolRenderer}의 1.21.8까지의 모양. 그때는 그릴 것을 모으지 않고 바로 그린다. */
final class OldHandToolRenderer implements BlockEntityRenderer<HandToolBlockEntity, BlockEntityRenderState> {
	private static final float SPREAD = 0.16F;
	private static final float SIZE = 0.3F;
	private final Method renderItem = Stream.of(Minecraft.getInstance().getItemRenderer().getClass().getMethods())
		.filter(method -> method.getName().equals("method_23178") && method.getParameterCount() == 8).findFirst().orElseThrow();

	static boolean isNeeded() {
		return Stream.of(BlockEntityRenderer.class.getMethods()).anyMatch(method -> method.getName().equals("method_3569") && method.getParameterCount() == 7);
	}

	public void method_3569(final BlockEntity block, final float partialTick, final PoseStack pose, final MultiBufferSource buffers, final int light, final int overlay, final Vec3 camera) {
		HandToolBlockEntity entity = (HandToolBlockEntity)block;
		float height = ((HandToolBlock)entity.getBlockState().getBlock()).tool() == Tool.CUTTING_BOARD ? 0.075F : 0.08F;
		int seed = (int)entity.getBlockPos().asLong();
		List<ItemStack> items = entity.items().stream().filter(stack -> !stack.isEmpty()).toList();
		for (int i = 0; i < items.size(); i++) {
			double angle = 2 * Math.PI * i / items.size();
			float spread = items.size() == 1 ? 0.0F : SPREAD;
			pose.pushPose();
			// 겹친 자리가 깜박이지 않게 조금씩 높인다
			pose.translate(0.5F + (float)Math.sin(angle) * spread, height + i * 0.004F, 0.5F + (float)Math.cos(angle) * spread);
			pose.mulPose(Axis.XP.rotationDegrees(90.0F));
			pose.scale(SIZE, SIZE, SIZE);
			try {
				this.renderItem.invoke(Minecraft.getInstance().getItemRenderer(), items.get(i), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.getLevel(), seed + i);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
			pose.popPose();
		}
	}

	@Override
	public BlockEntityRenderState createRenderState() {
		throw new UnsupportedOperationException();
	}

	@Override
	public void submit(final BlockEntityRenderState state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		throw new UnsupportedOperationException();
	}
}
