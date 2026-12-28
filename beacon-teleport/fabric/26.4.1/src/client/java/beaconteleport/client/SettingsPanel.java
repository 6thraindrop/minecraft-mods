package beaconteleport.client;

import beaconteleport.TeleportSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The buttons of the settings tab. A click asks the server for the change; the labels follow the server's answer. */
public class SettingsPanel {
	private static final int ROW_HEIGHT = 17;
	private static final int BUTTON_HEIGHT = 16;
	private static final int STEP_BUTTON_WIDTH = 20;
	private static final int[] BLOCKS_PER_LEVEL_STEPS = {0, 100, 250, 500, 1000, 2000, 5000, 10000};
	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final List<Runnable> refreshers = new ArrayList<>();
	private final Consumer<TeleportSettings> onChange;
	private TeleportSettings settings;

	public SettingsPanel(final int x, final int y, final int width, final TeleportSettings settings, final Consumer<TeleportSettings> onChange) {
		this.settings = settings;
		this.onChange = onChange;
		this.addCycle(x, y, width, "visibility", s -> Component.translatable("beaconteleport.settings.visibility." + s.visibility().getSerializedName()),
			s -> s.withVisibility(s.visibility().next()));
		this.addCycle(x, y + ROW_HEIGHT, width, "cost", s -> Component.translatable("beaconteleport.settings.cost." + s.cost().getSerializedName()),
			s -> s.withCost(s.cost().next()));
		this.addStepper(x, y + 2 * ROW_HEIGHT, width, "xp_levels", s -> Component.translatable("beaconteleport.levels", s.xpLevels()),
			s -> s.withXpLevels(s.xpLevels() - 1), s -> s.withXpLevels(s.xpLevels() + 1));
		this.addStepper(x, y + 3 * ROW_HEIGHT, width, "xp_distance",
			s -> s.xpBlocksPerExtraLevel() == 0
				? CommonComponents.OPTION_OFF
				: Component.translatable("beaconteleport.settings.xp_distance.value", s.xpBlocksPerExtraLevel()),
			s -> s.withXpBlocksPerExtraLevel(previousStep(s.xpBlocksPerExtraLevel())),
			s -> s.withXpBlocksPerExtraLevel(nextStep(s.xpBlocksPerExtraLevel())));
		this.addCycle(x, y + 4 * ROW_HEIGHT, width, "cross_dimension", s -> CommonComponents.optionStatus(s.crossDimension()),
			s -> s.withCrossDimension(!s.crossDimension()));
		this.update(settings);
	}

	public List<AbstractWidget> widgets() {
		return this.widgets;
	}

	public void update(final TeleportSettings settings) {
		this.settings = settings;
		this.refreshers.forEach(Runnable::run);
	}

	private void addCycle(
		final int x, final int y, final int width, final String key, final Function<TeleportSettings, Component> value, final UnaryOperator<TeleportSettings> next
	) {
		Button button = this.addButton(x, y, width, Component.empty(), next);
		button.setTooltip(tooltip(key));
		this.refreshers.add(() -> button.setMessage(label(key, value.apply(this.settings))));
	}

	private void addStepper(
		final int x,
		final int y,
		final int width,
		final String key,
		final Function<TeleportSettings, Component> value,
		final UnaryOperator<TeleportSettings> less,
		final UnaryOperator<TeleportSettings> more
	) {
		Button lessButton = this.addButton(x, y, STEP_BUTTON_WIDTH, Component.literal("-"), less);
		// The middle only shows the value: an inactive button keeps the look of the other rows.
		Button valueButton = this.addButton(x + STEP_BUTTON_WIDTH, y, width - 2 * STEP_BUTTON_WIDTH, Component.empty(), UnaryOperator.identity());
		Button moreButton = this.addButton(x + width - STEP_BUTTON_WIDTH, y, STEP_BUTTON_WIDTH, Component.literal("+"), more);
		valueButton.active = false;
		valueButton.setTooltip(tooltip(key));
		this.refreshers.add(() -> {
			boolean usesXp = this.settings.cost() == TeleportSettings.CostType.XP;
			lessButton.active = usesXp && !less.apply(this.settings).equals(this.settings);
			moreButton.active = usesXp && !more.apply(this.settings).equals(this.settings);
			valueButton.setMessage(label(key, value.apply(this.settings)));
		});
	}

	private Button addButton(final int x, final int y, final int width, final Component message, final UnaryOperator<TeleportSettings> change) {
		Button button = Button.builder(message, b -> this.onChange.accept(change.apply(this.settings))).bounds(x, y, width, BUTTON_HEIGHT).build();
		this.widgets.add(button);
		return button;
	}

	private static Component label(final String key, final Component value) {
		return CommonComponents.optionNameValue(Component.translatable("beaconteleport.settings." + key), value);
	}

	private static Tooltip tooltip(final String key) {
		return Tooltip.create(Component.translatable("beaconteleport.settings." + key + ".tooltip"));
	}

	private static int nextStep(final int value) {
		for (int step : BLOCKS_PER_LEVEL_STEPS) {
			if (step > value) {
				return step;
			}
		}

		return value;
	}

	private static int previousStep(final int value) {
		for (int i = BLOCKS_PER_LEVEL_STEPS.length - 1; i >= 0; i--) {
			if (BLOCKS_PER_LEVEL_STEPS[i] < value) {
				return BLOCKS_PER_LEVEL_STEPS[i];
			}
		}

		return value;
	}
}
