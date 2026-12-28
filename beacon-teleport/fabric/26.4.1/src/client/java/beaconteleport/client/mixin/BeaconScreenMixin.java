package beaconteleport.client.mixin;

import beaconteleport.TeleportSettings;
import beaconteleport.client.BeaconListWidget;
import beaconteleport.client.BeaconTabs;
import beaconteleport.client.NameBox;
import beaconteleport.client.SettingsPanel;
import beaconteleport.client.TabButton;
import beaconteleport.network.BeaconListPayload;
import beaconteleport.network.RenamePayload;
import beaconteleport.network.RequestListPayload;
import beaconteleport.network.TeleportPayload;
import beaconteleport.network.UpdateSettingsPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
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
	private static Identifier BEACON_LOCATION;
	@Shadow
	@Final
	private List<?> beaconButtons;

	/** The tab a newly opened beacon starts with. Never the settings: those are rarely what one comes for. */
	@Unique
	private static Tab beaconteleport$lastTab = Tab.EFFECTS;
	@Unique
	private Tab beaconteleport$tab = Tab.EFFECTS;
	@Unique
	private @Nullable BeaconListPayload beaconteleport$data;
	@Unique
	private long beaconteleport$noticeEnd;
	@Unique
	private long beaconteleport$cooldownEnd;
	@Unique
	private @Nullable TabButton beaconteleport$settingsTab;
	@Unique
	private @Nullable NameBox beaconteleport$nameBox;
	@Unique
	private @Nullable BeaconListWidget beaconteleport$list;
	@Unique
	private @Nullable SettingsPanel beaconteleport$settings;

	private BeaconScreenMixin(final BeaconMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	private void updateButtons() {
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void beaconteleport$addTabs(final CallbackInfo ci) {
		// Without the mod on the server this stays the plain vanilla screen.
		if (!ClientPlayNetworking.canSend(RequestListPayload.TYPE) || this.minecraft.player.isSpectator()) {
			return;
		}

		if (this.beaconteleport$list == null) {
			this.beaconteleport$tab = beaconteleport$lastTab;
		}

		if (this.beaconteleport$nameBox != null) {
			// The window was resized while typing.
			this.beaconteleport$nameBox.save();
		}

		for (Tab tab : Tab.values()) {
			TabButton button = this.addRenderableWidget(new TabButton(
				this.leftPos - TabButton.WIDTH + TabButton.OVERLAP,
				this.topPos + tab.ordinal() * TabButton.HEIGHT,
				tab,
				() -> this.beaconteleport$tab == tab,
				() -> this.beaconteleport$select(tab)
			));
			if (tab == Tab.SETTINGS) {
				this.beaconteleport$settingsTab = button;
			}
		}

		this.beaconteleport$nameBox = this.addRenderableWidget(new NameBox(
			this.font,
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP,
			NAME_BOX_WIDTH,
			14,
			name -> ClientPlayNetworking.send(new RenamePayload(this.menu.containerId, name)),
			this::clearFocus
		));
		this.beaconteleport$list = this.addRenderableWidget(new BeaconListWidget(
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP + 15,
			PANEL_RIGHT - PANEL_LEFT - 4,
			PANEL_BOTTOM - PANEL_TOP - 16,
			target -> {
				// The focus moves only after the click was handled, which is too late: the teleport closes the menu.
				this.beaconteleport$nameBox.save();
				ClientPlayNetworking.send(new TeleportPayload(this.menu.containerId, target));
			}
		));
		this.beaconteleport$settings = new SettingsPanel(
			this.leftPos + PANEL_LEFT + 2,
			this.topPos + PANEL_TOP + 3,
			PANEL_RIGHT - PANEL_LEFT - 4,
			TeleportSettings.DEFAULT,
			changed -> ClientPlayNetworking.send(new UpdateSettingsPayload(this.menu.containerId, changed))
		);
		this.beaconteleport$settings.widgets().forEach(this::addRenderableWidget);

		// After a window resize the answer from before is still good.
		if (this.beaconteleport$data != null) {
			long noticeEnd = this.beaconteleport$noticeEnd;
			long cooldownEnd = this.beaconteleport$cooldownEnd;
			this.beaconteleport$receive(this.beaconteleport$data);
			this.beaconteleport$noticeEnd = noticeEnd;
			this.beaconteleport$cooldownEnd = cooldownEnd;
		} else {
			this.beaconteleport$showTab();
			ClientPlayNetworking.send(new RequestListPayload(this.menu.containerId));
		}
	}

	@Override
	public void beaconteleport$receive(final BeaconListPayload payload) {
		if (payload.containerId() == this.menu.containerId && this.beaconteleport$list != null) {
			this.beaconteleport$data = payload;
			this.beaconteleport$noticeEnd = Util.getMillis() + NOTICE_MILLIS;
			this.beaconteleport$cooldownEnd = Util.getMillis() + payload.cooldown() * 50L;
			this.beaconteleport$list.setBeacons(payload);
			this.beaconteleport$nameBox.setSavedName(payload.name().map(Component::getString).orElse(""));
			this.beaconteleport$settings.update(payload.settings());
			if (!payload.canEdit() && this.beaconteleport$tab == Tab.SETTINGS) {
				this.beaconteleport$tab = Tab.TELEPORT;
			}

			this.beaconteleport$showTab();
		}
	}

	/** Closing the screen while typing keeps the name, like it does on a sign. */
	@Override
	public void onClose() {
		if (this.beaconteleport$nameBox != null) {
			this.beaconteleport$nameBox.save();
		}

		super.onClose();
	}

	@Unique
	private void beaconteleport$select(final Tab tab) {
		this.beaconteleport$tab = tab;
		if (tab != Tab.SETTINGS) {
			beaconteleport$lastTab = tab;
		}

		this.beaconteleport$showTab();
		if (tab == Tab.TELEPORT) {
			ClientPlayNetworking.send(new RequestListPayload(this.menu.containerId));
		}
	}

	@Unique
	private void beaconteleport$showTab() {
		this.beaconteleport$settingsTab.setVisible(this.beaconteleport$data != null && this.beaconteleport$data.canEdit());
		this.beaconteleport$list.setVisible(this.beaconteleport$tab == Tab.TELEPORT);
		this.beaconteleport$nameBox.setVisible(
			this.beaconteleport$tab == Tab.TELEPORT && this.beaconteleport$data != null && this.beaconteleport$data.canRename()
		);
		this.beaconteleport$settings.widgets().forEach(widget -> widget.setVisible(this.beaconteleport$tab == Tab.SETTINGS));
		this.beaconteleport$showPowerButtons(this.beaconteleport$tab == Tab.EFFECTS);
		this.updateButtons();
	}

	@Unique
	private void beaconteleport$showPowerButtons(final boolean visible) {
		this.beaconButtons.forEach(button -> ((AbstractWidget)button).setVisible(visible));
	}

	/** Vanilla shows its upgrade button again on every update. */
	@Inject(method = "updateButtons", at = @At("TAIL"))
	private void beaconteleport$keepButtonsHidden(final CallbackInfo ci) {
		if (this.beaconteleport$tab != Tab.EFFECTS) {
			this.beaconteleport$showPowerButtons(false);
		}
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void beaconteleport$extractTabBackground(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (this.beaconteleport$tab == Tab.EFFECTS) {
			return;
		}

		ci.cancel();
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BEACON_LOCATION, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		graphics.fill(this.leftPos + PANEL_LEFT, this.topPos + PANEL_TOP, this.leftPos + PANEL_RIGHT, this.topPos + PANEL_BOTTOM, PANEL_COLOR);
		// The accepted payment items, at their vanilla places next to the payment slot.
		graphics.item(new ItemStack(Items.NETHERITE_INGOT), this.leftPos + 20, this.topPos + 109);
		graphics.item(new ItemStack(Items.EMERALD), this.leftPos + 41, this.topPos + 109);
		graphics.item(new ItemStack(Items.DIAMOND), this.leftPos + 63, this.topPos + 109);
		graphics.item(new ItemStack(Items.GOLD_INGOT), this.leftPos + 86, this.topPos + 109);
		graphics.item(new ItemStack(Items.IRON_INGOT), this.leftPos + 108, this.topPos + 109);
	}

	@Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
	private void beaconteleport$extractTabLabels(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (this.beaconteleport$tab == Tab.EFFECTS) {
			return;
		}

		ci.cancel();
		BeaconListPayload data = this.beaconteleport$data;
		if (this.beaconteleport$tab != Tab.TELEPORT || data == null) {
			return;
		}

		int left = PANEL_LEFT + 4;
		int right = PANEL_RIGHT - 4;
		int top = PANEL_TOP + 3;
		if (!data.canRename()) {
			graphics.text(this.font, data.name().orElse(Tab.TELEPORT.title()), left, top, TITLE_COLOR);
		}

		long cooldown = this.beaconteleport$cooldownEnd - Util.getMillis();
		Component info = cooldown > 0
			? Component.translatable("beaconteleport.cooldown", (cooldown + 999L) / 1000L)
			: Component.translatable("beaconteleport.cost." + data.settings().cost().getSerializedName());
		graphics.text(this.font, info, right - this.font.width(info), top, cooldown > 0 ? COOLDOWN_COLOR : INFO_COLOR);
		if (data.notice().isPresent() && Util.getMillis() < this.beaconteleport$noticeEnd) {
			Component notice = data.notice().get();
			graphics.text(this.font, notice, (this.imageWidth - this.font.width(notice)) / 2, NOTICE_TOP, NOTICE_COLOR, false);
		}

		if (data.beacons().isEmpty()) {
			Component empty = Component.translatable("beaconteleport.empty." + data.settings().visibility().getSerializedName());
			graphics.textWithWordWrap(this.font, empty, left, top + 24, right - left, INFO_COLOR);
		}
	}
}
