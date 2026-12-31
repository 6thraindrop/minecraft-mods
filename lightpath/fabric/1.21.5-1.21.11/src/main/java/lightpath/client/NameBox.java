package lightpath.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Consumer;
import lightpath.network.RenamePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Edits the name of the open beacon. Saves as soon as the box is left, so there is no separate button for it. */
public class NameBox extends EditBox {
	private static final Tooltip HELP = Tooltip.create(Component.translatable("lightpath.name.tooltip"));
	/** What EditBox itself does with a key up to 1.21.8. */
	private static final @Nullable MethodHandle OLD_KEY_PRESSED = oldKeyPressed();
	private final Consumer<String> onRename;
	private final Runnable leave;
	private String savedName = "";

	public NameBox(final Font font, final int x, final int y, final int width, final int height, final Consumer<String> onRename, final Runnable leave) {
		super(font, x, y, width, height, Component.translatable("lightpath.name"));
		this.onRename = onRename;
		this.leave = leave;
		this.setMaxLength(RenamePayload.MAX_NAME_LENGTH);
		this.setHint(Component.translatable("lightpath.name.hint").withStyle(ChatFormatting.DARK_GRAY));
		this.setTooltip(HELP);
	}

	private static @Nullable MethodHandle oldKeyPressed() {
		try {
			return MethodHandles.lookup().findSpecial(EditBox.class, "method_25404", MethodType.methodType(boolean.class, int.class, int.class, int.class), NameBox.class);
		} catch (NoSuchMethodException newer) {
			return null;
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Shows the name the server knows, unless the player is typing right now. */
	public void setSavedName(final String name) {
		if (!this.isFocused()) {
			this.setValue(name);
			// As save() sees it: a name too long for the box, or with spaces around it, must not count as edited.
			this.savedName = this.getValue().strip();
		}
	}

	public void save() {
		String name = this.getValue().strip();
		if (!name.equals(this.savedName)) {
			this.savedName = name;
			this.onRename.accept(name);
		}
	}

	@Override
	public void setFocused(final boolean focused) {
		boolean left = this.isFocused() && !focused;
		super.setFocused(focused);
		// While typing it would only cover the list.
		this.setTooltip(focused ? null : HELP);
		if (left) {
			this.save();
		}
	}

	private boolean confirm(final int key) {
		if (this.isFocused() && Control.isConfirmation(key)) {
			this.leave.run();
			return true;
		}

		return false;
	}

	/** While typing no other key may reach the screen, or the letter of the inventory key would close it. */
	private boolean isTyping(final int key) {
		return this.canConsumeInput() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		return this.confirm(event.key()) || super.keyPressed(event) || this.isTyping(event.key());
	}

	public boolean method_25404(final int key, final int scanCode, final int modifiers) {
		try {
			return this.confirm(key) || (boolean)OLD_KEY_PRESSED.invoke(this, key, scanCode, modifiers) || this.isTyping(key);
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}
}
