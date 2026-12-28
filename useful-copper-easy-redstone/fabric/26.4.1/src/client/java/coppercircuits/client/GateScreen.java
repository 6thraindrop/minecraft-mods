package coppercircuits.client;

import coppercircuits.Content;
import coppercircuits.device.Gate;
import coppercircuits.device.GateKind;
import coppercircuits.device.GateLink;
import coppercircuits.device.GateSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 래치, 타이머, 카운터의 설정 화면. 닫을 때 바뀐 것을 서버로 보낸다. */
public class GateScreen extends Screen {
	private static final String KEY = "gui.useful_copper_easy_redstone.";
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFA8A8A8;
	private static final int ROW = 24;
	private static final int ROLE_WIDTH = 100;
	private static final int BUTTON_WIDTH = 40;
	private static final int VALUE_WIDTH = 80;
	private final GateSettings.Open opened;
	private final Set<GateLink> second = new HashSet<>();
	private int setting;
	private int inputsTop;
	private int settingTop;

	public GateScreen(final GateSettings.Open opened, final Component title) {
		super(title);
		this.opened = opened;
		this.setting = opened.setting();
		opened.inputs().stream().filter(GateSettings.Input::second).map(GateSettings.Input::link).forEach(this.second::add);
	}

	private GateKind kind() {
		return this.opened.kind();
	}

	@Override
	protected void init() {
		int rows = this.kind().hasRoles ? Math.max(1, this.opened.inputs().size()) : 0;
		int height = 24 + (this.kind().hasSetting() ? 40 : 0) + rows * ROW + 24;
		int y = Math.max(8, (this.height - height) / 2) + 24;
		this.settingTop = y;
		if (this.kind().hasSetting()) {
			this.addSteps(y);
			y += 40;
		}

		this.inputsTop = y;
		if (this.kind().hasRoles) {
			for (GateSettings.Input input : this.opened.inputs()) {
				this.addRenderableWidget(Button.builder(Gate.roleName(this.kind(), this.second.contains(input.link())), button -> {
					if (!this.second.remove(input.link())) {
						this.second.add(input.link());
					}

					button.setMessage(Gate.roleName(this.kind(), this.second.contains(input.link())));
				}).bounds(this.width / 2 + 10, y, ROLE_WIDTH, 20).build());
				y += ROW;
			}

			y += this.opened.inputs().isEmpty() ? ROW : 0;
		}

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 60, y + 4, 120, 20).build());
	}

	/** 값을 줄이고 늘리는 단추. 타이머의 한 단계는 0.1초(2틱)다. */
	private void addSteps(final int y) {
		int[] steps = this.kind() == GateKind.TIMER ? new int[] {2, 20, 200} : new int[] {1, 10};
		for (int i = 0; i < steps.length; i++) {
			int offset = VALUE_WIDTH / 2 + i * (BUTTON_WIDTH + 2);
			this.addStep(-steps[i], this.width / 2 - offset - BUTTON_WIDTH, y);
			this.addStep(steps[i], this.width / 2 + offset, y);
		}
	}

	private void addStep(final int step, final int x, final int y) {
		String label = (step > 0 ? "+" : "-") + (this.kind() == GateKind.TIMER ? GateKind.seconds(Math.abs(step)) : Math.abs(step));
		this.addRenderableWidget(Button.builder(Component.literal(label), button -> this.setting = Math.clamp(this.setting + step, this.kind().min, this.kind().max))
			.bounds(x, y, BUTTON_WIDTH, 20).build());
	}

	private Component value() {
		return this.kind() == GateKind.TIMER ? Component.translatable(KEY + "seconds", GateKind.seconds(this.setting)) : Component.translatable(KEY + "times", this.setting);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int middle = this.width / 2;
		graphics.centeredText(this.font, this.title, middle, this.settingTop - 20, WHITE);
		if (this.kind().hasSetting()) {
			graphics.centeredText(this.font, this.value(), middle, this.settingTop + 6, WHITE);
			Component hint = this.kind() == GateKind.TIMER ? Component.translatable(KEY + "timer_hint") : Component.translatable(KEY + "counted", this.opened.count(), this.setting);
			graphics.centeredText(this.font, hint, middle, this.settingTop + 25, GRAY);
		}

		if (!this.kind().hasRoles) {
			return;
		}

		if (this.opened.inputs().isEmpty()) {
			graphics.centeredText(this.font, Component.translatable(KEY + "no_wires"), middle, this.inputsTop + 6, GRAY);
		}

		int y = this.inputsTop;
		for (GateSettings.Input input : this.opened.inputs()) {
			graphics.fakeItem(new ItemStack(Content.wireItem(input.coat().orElse(null))), middle - 110, y + 2);
			graphics.text(this.font, this.name(input.link()), middle - 90, y + 6, WHITE);
			y += ROW;
		}
	}

	/** 전선의 자리. 같은 쪽에 여러 줄이면 붙은 면도 함께 적는다. */
	private Component name(final GateLink link) {
		BlockState state = this.minecraft.level.getBlockState(this.opened.pos());
		Component side = Gate.sideName(state, link.side());
		boolean alone = this.opened.inputs().stream().filter(input -> input.link().side() == link.side()).count() == 1;
		if (alone) {
			return side;
		}

		String face = link.face() == Direction.DOWN ? "floor" : link.face() == Direction.UP ? "ceiling" : link.face().getSerializedName();
		return Component.translatable(KEY + "side_and_face", side, Component.translatable(KEY + (link.face().getAxis() == Direction.Axis.Y ? "face." : "side.") + face));
	}

	@Override
	public void removed() {
		super.removed();
		Set<GateLink> before = new HashSet<>();
		this.opened.inputs().stream().filter(GateSettings.Input::second).map(GateSettings.Input::link).forEach(before::add);
		if (this.setting != this.opened.setting() || !this.second.equals(before)) {
			List<GateLink> links = new ArrayList<>(this.second);
			ClientPlayNetworking.send(new GateSettings.Save(this.opened.pos(), this.setting, links));
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
