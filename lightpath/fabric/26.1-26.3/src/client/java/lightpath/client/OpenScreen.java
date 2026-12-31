package lightpath.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** Where the open screen is kept: since 26.2 in the gui, before that in the client itself. */
final class OpenScreen {
	private OpenScreen() {
	}

	static @Nullable Screen get(final Minecraft client) {
		try {
			return client.gui.screen();
		} catch (NoSuchMethodError before) {
			try {
				return (Screen)Minecraft.class.getField("screen").get(client);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
