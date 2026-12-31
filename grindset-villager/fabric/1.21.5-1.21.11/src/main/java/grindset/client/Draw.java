package grindset.client;

import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 버전마다 그리는 방법이 다른 것. 1.21.5는 글을 쓰는 함수와 설명을 보여 주는 함수가 다르다. */
final class Draw {
	private static final boolean PIPELINES = since("1.21.6");

	private Draw() {
	}

	static boolean since(final String version) {
		try {
			return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().compareTo(SemanticVersion.parse(version)) >= 0;
		} catch (VersionParsingException e) {
			throw new IllegalArgumentException(e);
		}
	}

	static void text(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color, final boolean shadow) {
		if (PIPELINES) {
			graphics.drawString(font, text, x, y, color, shadow);
		} else {
			call(GuiGraphics.class, "method_51439", graphics, font, text, x, y, color, shadow);
		}
	}

	static void centered(final GuiGraphics graphics, final Font font, final Component text, final int x, final int y, final int color) {
		text(graphics, font, text, x - font.width(text) / 2, y, color, true);
	}

	/** 다른 것을 모두 그린 뒤에 그린다. */
	static void tooltip(final GuiGraphics graphics, final Font font, final List<Component> lines, final int mouseX, final int mouseY) {
		if (PIPELINES) {
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
		} else {
			call(Screen.class, "method_47414", Minecraft.getInstance().screen, lines.stream().map(Component::getVisualOrderText).toList());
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
