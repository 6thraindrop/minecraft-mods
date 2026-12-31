package lightpath.client;

import lightpath.network.RenamePayload;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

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
		this.setHint(Component.translatable("lightpath.name.hint").withStyle(DEFAULT_HINT_STYLE));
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

	/** While typing no other key may reach the screen, or the letter of the inventory key would close it. Since 26.4 the game sees to that itself. */
	private boolean isTyping(final KeyEvent event) {
		return this.canConsumeInput() && !event.isEscape() && !event.isCycleFocus();
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.isFocused() && event.isConfirmation()) {
			this.leave.run();
			return true;
		}

		return super.keyPressed(event) || this.isTyping(event);
	}
}
