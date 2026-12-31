package lightpath.client.mixin;

import java.util.List;
import lightpath.TeleportSettings;
import lightpath.client.BeaconListWidget;
import lightpath.client.BeaconTabs;
import lightpath.client.ClientNetwork;
import lightpath.client.Draw;
import lightpath.client.NameBox;
import lightpath.client.SettingsPanel;
import lightpath.client.TabButton;
import lightpath.network.BeaconListPayload;
import lightpath.network.RenamePayload;
import lightpath.network.RequestListPayload;
import lightpath.network.TeleportPayload;
import lightpath.network.UpdateSettingsPayload;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconScreen.class)
abstract class BeaconScreenMixin extends AbstractContainerScreen<BeaconMenu> implements BeaconTabs {
	// The dark area of the vanilla texture that holds the power buttons, relative to the window.
	@Unique
	private static final int PANEL_LEFT = 10;
	@Unique
	private static final int PANEL_TOP = 7;
	@Unique
	private static final int PANEL_RIGHT = 220;
	@Unique
	private static final int PANEL_BOTTOM = 98;
	@Unique
	private static final int PANEL_COLOR = 0xFF212121;
	@Unique
	private static final int TITLE_COLOR = 0xFFE0E0E0;
	@Unique
	private static final int INFO_COLOR = 0xFFA0A0A0;
	@Unique
	private static final int NAME_BOX_WIDTH = 108;
	/** The gap between the payment slot and the inventory. */
	@Unique
	private static final int NOTICE_TOP = 127;
	@Unique
	private static final int NOTICE_COLOR = 0xFFAA0000;
	@Unique
	private static final int COOLDOWN_COLOR = 0xFFFFB040;
	@Unique
	private static final long NOTICE_MILLIS = 4000L;

	@Shadow
	@Final
	private static ResourceLocation BEACON_LOCATION;
	@Shadow
	@Final
	private List<?> beaconButtons;

	/** The tab a newly opened beacon starts with. Never the settings: those are rarely what one comes for. */
	@Unique
	private static Tab lightpath$lastTab = Tab.EFFECTS;
	@Unique
	private Tab lightpath$tab = Tab.EFFECTS;
	@Unique
	private @Nullable BeaconListPayload lightpath$data;
	@Unique
	private long lightpath$noticeEnd;
	@Unique
	private long lightpath$cooldownEnd;
	@Unique
	private @Nullable TabButton lightpath$settingsTab;
	@Unique
	private @Nullable NameBox lightpath$nameBox;
	@Unique
	private @Nullable BeaconListWidget lightpath$list;
	@Unique
	private @Nullable SettingsPanel lightpath$settings;

	private BeaconScreenMixin(final BeaconMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	private void updateButtons() {
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void lightpath$addTabs(final CallbackInfo ci) {
		// Without the mod on the server this stays the plain vanilla screen.
		if (!ClientNetwork.canSend() || this.minecraft.player.isSpectator()) {
			return;
		}

		if (this.lightpath$list == null) {
			this.lightpath$tab = lightpath$lastTab;
		}

		if (this.lightpath$nameBox != null) {
			// The window was resized while typing.
			this.lightpath$nameBox.save();
		}

		for (Tab tab : Tab.values()) {
			TabButton button = this.addRenderableWidget(new TabButton(
				this.leftPos - TabButton.WIDTH + TabButton.OVERLAP,
				this.topPos + tab.ordinal() * TabButton.HEIGHT,
				tab,
				() -> this.lightpath$tab == tab,
				() -> this.lightpath$select(tab)
			));
			if (tab == Tab.SETTINGS) {
				this.lightpath$settingsTab = button;
			}
		}

		this.lightpath$nameBox = this.addRenderableWidget(new NameBox(
			this.font,
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP,
			NAME_BOX_WIDTH,
			14,
			name -> ClientNetwork.send(new RenamePayload(this.menu.containerId, name)),
			() -> this.setFocused(null)
		));
		this.lightpath$list = this.addRenderableWidget(new BeaconListWidget(
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP + 15,
			PANEL_RIGHT - PANEL_LEFT - 4,
			PANEL_BOTTOM - PANEL_TOP - 16,
			target -> {
				// The focus moves only after the click was handled, which is too late: the teleport closes the menu.
				this.lightpath$nameBox.save();
				ClientNetwork.send(new TeleportPayload(this.menu.containerId, target));
			}
		));
		// From 1.21.2 to 1.21.11 container screens do not pass the mouse wheel on.
		ScreenMouseEvents.allowMouseScroll(this).register((screen, x, y, horizontal, vertical) -> !this.lightpath$list.scroll(x, y, vertical));
		this.lightpath$settings = new SettingsPanel(
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP + 3,
			PANEL_RIGHT - PANEL_LEFT - 4,
			TeleportSettings.DEFAULT,
			changed -> ClientNetwork.send(new UpdateSettingsPayload(this.menu.containerId, changed))
		);
		this.lightpath$settings.widgets().forEach(this::addRenderableWidget);

		// After a window resize the answer from before is still good.
		if (this.lightpath$data != null) {
			long noticeEnd = this.lightpath$noticeEnd;
			long cooldownEnd = this.lightpath$cooldownEnd;
			this.lightpath$receive(this.lightpath$data);
			this.lightpath$noticeEnd = noticeEnd;
			this.lightpath$cooldownEnd = cooldownEnd;
		} else {
			this.lightpath$showTab();
			ClientNetwork.send(new RequestListPayload(this.menu.containerId));
		}
	}

	@Override
	public void lightpath$receive(final BeaconListPayload payload) {
		if (payload.containerId() == this.menu.containerId && this.lightpath$list != null) {
			this.lightpath$data = payload;
			this.lightpath$noticeEnd = Util.getMillis() + NOTICE_MILLIS;
			this.lightpath$cooldownEnd = Util.getMillis() + payload.cooldown() * 50L;
			this.lightpath$list.setBeacons(payload);
			this.lightpath$nameBox.setSavedName(payload.name().map(Component::getString).orElse(""));
			this.lightpath$settings.update(payload.settings());
			if (!payload.canEdit() && this.lightpath$tab == Tab.SETTINGS) {
				this.lightpath$tab = Tab.TELEPORT;
			}

			this.lightpath$showTab();
		}
	}

	/** Closing the screen while typing keeps the name, like it does on a sign. */
	@Override
	public void onClose() {
		if (this.lightpath$nameBox != null) {
			this.lightpath$nameBox.save();
		}

		super.onClose();
	}

	@Unique
	private void lightpath$select(final Tab tab) {
		this.lightpath$tab = tab;
		if (tab != Tab.SETTINGS) {
			lightpath$lastTab = tab;
		}

		this.lightpath$showTab();
		if (tab == Tab.TELEPORT) {
			ClientNetwork.send(new RequestListPayload(this.menu.containerId));
		}
	}

	@Unique
	private void lightpath$showTab() {
		this.lightpath$settingsTab.visible = this.lightpath$data != null && this.lightpath$data.canEdit();
		this.lightpath$list.visible = this.lightpath$tab == Tab.TELEPORT;
		this.lightpath$nameBox.setVisible(
			this.lightpath$tab == Tab.TELEPORT && this.lightpath$data != null && this.lightpath$data.canRename()
		);
		this.lightpath$settings.widgets().forEach(widget -> widget.visible = this.lightpath$tab == Tab.SETTINGS);
		this.lightpath$showPowerButtons(this.lightpath$tab == Tab.EFFECTS);
		this.updateButtons();
	}

	@Unique
	private void lightpath$showPowerButtons(final boolean visible) {
		this.beaconButtons.forEach(button -> ((AbstractWidget)button).visible = visible);
	}

	/** Vanilla shows its upgrade button again on every update. */
	@Inject(method = "updateButtons", at = @At("TAIL"))
	private void lightpath$keepButtonsHidden(final CallbackInfo ci) {
		if (this.lightpath$tab != Tab.EFFECTS) {
			this.lightpath$showPowerButtons(false);
		}
	}

	@Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
	private void lightpath$drawTabBackground(final GuiGraphics graphics, final float partialTick, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.lightpath$tab == Tab.EFFECTS) {
			return;
		}

		ci.cancel();
		Draw.window(graphics, BEACON_LOCATION, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
		graphics.fill(this.leftPos + PANEL_LEFT, this.topPos + PANEL_TOP, this.leftPos + PANEL_RIGHT, this.topPos + PANEL_BOTTOM, PANEL_COLOR);
		// The accepted payment items, at their vanilla places next to the payment slot.
		graphics.renderItem(new ItemStack(Items.NETHERITE_INGOT), this.leftPos + 20, this.topPos + 109);
		graphics.renderItem(new ItemStack(Items.EMERALD), this.leftPos + 41, this.topPos + 109);
		graphics.renderItem(new ItemStack(Items.DIAMOND), this.leftPos + 63, this.topPos + 109);
		graphics.renderItem(new ItemStack(Items.GOLD_INGOT), this.leftPos + 86, this.topPos + 109);
		graphics.renderItem(new ItemStack(Items.IRON_INGOT), this.leftPos + 108, this.topPos + 109);
	}

	@Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
	private void lightpath$drawTabLabels(final GuiGraphics graphics, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.lightpath$tab == Tab.EFFECTS) {
			return;
		}

		ci.cancel();
		BeaconListPayload data = this.lightpath$data;
		if (this.lightpath$tab != Tab.TELEPORT || data == null) {
			return;
		}

		int left = PANEL_LEFT + 4;
		int right = PANEL_RIGHT - 4;
		int top = PANEL_TOP + 3;
		if (!data.canRename()) {
			Draw.text(graphics, this.font, data.name().orElse(Tab.TELEPORT.title()), left, top, TITLE_COLOR, true);
		}

		long cooldown = this.lightpath$cooldownEnd - Util.getMillis();
		Component info = cooldown > 0
			? Component.translatable("lightpath.cooldown", (cooldown + 999L) / 1000L)
			: Component.translatable("lightpath.cost." + data.settings().cost().getSerializedName());
		Draw.text(graphics, this.font, info, right - this.font.width(info), top, cooldown > 0 ? COOLDOWN_COLOR : INFO_COLOR, true);
		if (data.notice().isPresent() && Util.getMillis() < this.lightpath$noticeEnd) {
			Component notice = data.notice().get();
			Draw.text(graphics, this.font, notice, (this.imageWidth - this.font.width(notice)) / 2, NOTICE_TOP, NOTICE_COLOR, false);
		}

		if (data.beacons().isEmpty()) {
			Component empty = Component.translatable("lightpath.empty." + data.settings().visibility().getSerializedName());
			Draw.wrappedText(graphics, this.font, empty, left, top + 24, right - left, INFO_COLOR);
		}
	}
}
