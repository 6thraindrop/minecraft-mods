package cointrade.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** 시험에서 버전마다 부르는 방법이 다른 것. */
final class TestGame {
	private TestGame() {
	}

	static @Nullable Screen screen(final Minecraft client) {
		return client.gui.screen();
	}

	static @Nullable Overlay overlay(final Minecraft client) {
		return client.gui.overlay();
	}

	static void setScreen(final Minecraft client, final Screen screen) {
		client.gui.setScreen(screen);
	}

	static boolean isVisible(final Button button) {
		return button.isVisible();
	}

	/** 키나 마우스 버튼의 번호. 26.3부터 번호가 달라서 컴파일할 때 박히지 않게 이름으로 찾는다. */
	static int input(final String name) {
		return InputConstants.getKey(name).getValue();
	}
}
