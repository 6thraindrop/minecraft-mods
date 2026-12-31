package cointrade.client;

import java.lang.reflect.Method;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 버전마다 그리는 방법이 다른 것. 1.21.5는 그리는 방법을 파이프라인이 아니라 RenderType으로 받고, 글을 쓰는 함수가 돌려주는 것이 다르다. */
final class Draw {
	private static final boolean PIPELINES = since("1.21.6");
	private static final Function<Identifier, Object> GUI_TEXTURED = texture -> call(RenderType.class, "method_62277", null, texture);

	private Draw() {
	}

	static boolean since(final String version) {
		try {
			return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().compareTo(SemanticVersion.parse(version)) >= 0;
		} catch (VersionParsingException e) {
			throw new IllegalArgumentException(e);
		}
	}

	/** 가로세로 256픽셀인 그림의 일부를 그린다. */
	static void image(final GuiGraphics graphics, final Identifier picture, final int x, final int y, final float u, final float v, final int width, final int height) {
		if (PIPELINES) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, u, v, width, height, 256, 256);
		} else {
			call(GuiGraphics.class, "method_25290", graphics, GUI_TEXTURED, picture, x, y, u, v, width, height, 256, 256);
		}
	}

	static void text(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color, final boolean shadow) {
		if (PIPELINES) {
			graphics.drawString(font, text, x, y, color, shadow);
		} else {
			call(GuiGraphics.class, "method_51439", graphics, font, text, x, y, color, shadow);
		}
	}

	/** 지금 버전에 없는 함수를 게임 안의 이름으로 부른다. */
	private static Object call(final Class<?> owner, final String name, final Object self, final Object... values) {
		try {
			Method method = Stream.of(owner.getMethods()).filter(one -> one.getName().equals(name)).findFirst().orElseThrow();
			return method.invoke(self, values);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
