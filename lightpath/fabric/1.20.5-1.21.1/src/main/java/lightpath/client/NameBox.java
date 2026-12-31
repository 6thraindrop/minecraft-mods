package lightpath.client;

import java.util.function.Consumer;
import lightpath.network.RenamePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Edits the name of the open beacon. Saves as soon as the box is left, so there is no separate button for it. */
public class NameBox extends EditBox {
	private static final Tooltip HELP = Tooltip.create(Component.translatable("lightpath.name.tooltip"));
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
	public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
		return this.confirm(key) || super.keyPressed(key, scanCode, modifiers) || this.isTyping(key);
	}
}
