package lightpath.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** What the test has to call differently from version to version. */
final class TestGame {
	private TestGame() {
	}

	static @Nullable Screen screen(final Minecraft client) {
		return client.gui.screen();
	}

	static @Nullable Overlay overlay(final Minecraft client) {
		return client.gui.overlay();
	}

	/** The number of a key or a mouse button. The numbers are different from 26.3 on, so they must not be compiled in. */
	static int input(final String name) {
		return InputConstants.getKey(name).getValue();
	}
}
