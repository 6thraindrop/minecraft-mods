package coppercircuits.client;

import coppercircuits.radio.RadioBlock;
import coppercircuits.radio.RadioSettings;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** 송신기와 수신기의 채널 화면. 번호를 적거나 단추로 바꾸고, 닫을 때 서버로 보낸다. */
public class RadioScreen extends Screen {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFB4B4B4;
	private static final int BOX_WIDTH = 44;
	private static final int BUTTON_WIDTH = 36;
	private static final int LINE = 12;
	private final RadioSettings.Open opened;
	private int channel;
	private int top;

	public RadioScreen(final RadioSettings.Open opened, final Component title) {
		super(title);
		this.opened = opened;
		this.channel = opened.channel();
	}

	@Override
	protected void init() {
		int middle = this.width / 2;
		this.top = Math.max(24, (this.height - 90 - this.opened.info().size() * LINE) / 2 + 24);
		EditBox box = new EditBox(this.font, middle - BOX_WIDTH / 2, this.top + 14, BOX_WIDTH, 20, Component.translatable("gui.useful_copper_easy_redstone.channel"));
		box.setMaxLength(3);
		box.setCentered(true);
		box.setValue(Integer.toString(this.channel));
		box.setResponder(value -> {
			String digits = value.replaceAll("[^0-9]", "");
			String allowed = !digits.isEmpty() && Integer.parseInt(digits) > RadioBlock.MAX_CHANNEL ? Integer.toString(RadioBlock.MAX_CHANNEL) : digits;
			if (!allowed.equals(value)) {
				box.setValue(allowed);
			} else if (!allowed.isEmpty()) {
				this.channel = Integer.parseInt(allowed);
			}
		});
		this.addRenderableWidget(box);
		int[] steps = {1, 10};
		for (int i = 0; i < steps.length; i++) {
			int offset = BOX_WIDTH / 2 + 4 + i * (BUTTON_WIDTH + 2);
			this.addStep(box, -steps[i], middle - offset - BUTTON_WIDTH);
			this.addStep(box, steps[i], middle + offset);
		}

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
			.bounds(middle - 60, this.top + 46 + this.opened.info().size() * LINE, 120, 20).build());
		// 열자마자 번호를 바로 적을 수 있게 한다
		this.setInitialFocus(box);
		box.moveCursorToEnd(false);
		box.setHighlightPos(0);
	}

	private void addStep(final EditBox box, final int step, final int x) {
		this.addRenderableWidget(Button.builder(
			Component.literal((step > 0 ? "+" : "") + step), button -> box.setValue(Integer.toString(Math.clamp(this.channel + step, 0, RadioBlock.MAX_CHANNEL)))
		).bounds(x, this.top + 14, BUTTON_WIDTH, 20).build());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int middle = this.width / 2;
		graphics.centeredText(this.font, this.title, middle, this.top - 16, WHITE);
		graphics.centeredText(this.font, Component.translatable("gui.useful_copper_easy_redstone.channel"), middle, this.top, GRAY);
		int y = this.top + 41;
		for (Component line : this.opened.info()) {
			graphics.centeredText(this.font, line, middle, y, GRAY);
			y += LINE;
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isConfirmation() && this.getFocused() instanceof EditBox) {
			this.onClose();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		super.removed();
		if (this.channel != this.opened.channel()) {
			ClientPlayNetworking.send(new RadioSettings.Save(this.opened.pos(), this.channel));
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
