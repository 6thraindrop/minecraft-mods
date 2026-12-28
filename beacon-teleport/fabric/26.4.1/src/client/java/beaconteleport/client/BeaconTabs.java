package beaconteleport.client;

import beaconteleport.network.BeaconListPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Implemented by the beacon screen. */
public interface BeaconTabs {
	void beaconteleport$receive(BeaconListPayload payload);

	enum Tab {
		EFFECTS("effects", Items.BEACON),
		TELEPORT("teleport", Items.ENDER_PEARL),
		SETTINGS("settings", Items.COMPARATOR);

		private final Component title;
		private final Item icon;

		Tab(final String name, final Item icon) {
			this.title = Component.translatable("beaconteleport.tab." + name);
			this.icon = icon;
		}

		public Component title() {
			return this.title;
		}

		public ItemStack icon() {
			return new ItemStack(this.icon);
		}
	}
}
