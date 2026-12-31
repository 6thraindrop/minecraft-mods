package lightpath;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jspecify.annotations.Nullable;

/** Every beacon the server knows about, saved with the world so that beacons in unloaded chunks can still be listed. */
public class BeaconRegistry extends SavedData {
	private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

	private BeaconRegistry() {
	}

	public static BeaconRegistry get(final MinecraftServer server) {
		return DataFiles.get(server.overworld().getDataStorage(), BeaconTeleport.MOD_ID + "_beacons", BeaconRegistry::load, BeaconRegistry::new);
	}

	private static BeaconRegistry load(final CompoundTag tag) {
		BeaconRegistry registry = new BeaconRegistry();
		for (Tag one : tag.getList("beacons", Tag.TAG_COMPOUND)) {
			Entry entry = Entry.load((CompoundTag)one);
			if (entry != null) {
				registry.entries.put(entry.pos, entry);
			}
		}

		return registry;
	}

	@Override
	public CompoundTag save(final CompoundTag tag) {
		ListTag beacons = new ListTag();
		this.entries.values().forEach(entry -> beacons.add(entry.save()));
		tag.put("beacons", beacons);
		return tag;
	}

	public Collection<Entry> entries() {
		return this.entries.values();
	}

	public @Nullable Entry get(final GlobalPos pos) {
		return this.entries.get(pos);
	}

	/** A new beacon replaces whatever was recorded at this position before. */
	public void onPlaced(final GlobalPos pos, final Optional<Component> name, final UUID owner) {
		this.entries.put(pos, new Entry(pos, name, Optional.of(owner), Set.of(), false));
		this.setDirty();
	}

	/** Beacons that were placed before the mod was installed have no owner; the first player to open one becomes it. */
	public void onOpened(final GlobalPos pos, final Optional<Component> name, final UUID player) {
		this.update(pos, entry -> {
			Set<UUID> visitors = new HashSet<>(entry.visitors);
			visitors.add(player);
			return new Entry(pos, name, entry.owner.or(() -> Optional.of(player)), Set.copyOf(visitors), entry.active);
		});
	}

	public void setActive(final GlobalPos pos, final Optional<Component> name, final boolean active) {
		if (active || this.entries.containsKey(pos)) {
			this.update(pos, entry -> new Entry(pos, name, entry.owner, entry.visitors, active));
		}
	}

	public void rename(final GlobalPos pos, final Optional<Component> name) {
		this.update(pos, entry -> new Entry(pos, name, entry.owner, entry.visitors, entry.active));
	}

	public void remove(final GlobalPos pos) {
		if (this.entries.remove(pos) != null) {
			this.setDirty();
		}
	}

	private void update(final GlobalPos pos, final UnaryOperator<Entry> change) {
		Entry old = this.entries.getOrDefault(pos, new Entry(pos, Optional.empty(), Optional.empty(), Set.of(), false));
		Entry updated = change.apply(old);
		if (!updated.equals(this.entries.put(pos, updated))) {
			this.setDirty();
		}
	}

	public record Entry(GlobalPos pos, Optional<Component> name, Optional<UUID> owner, Set<UUID> visitors, boolean active) {
		private static @Nullable Entry load(final CompoundTag tag) {
			ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
			if (dimension == null) {
				return null;
			}

			Set<UUID> visitors = new HashSet<>();
			tag.getList("visitors", Tag.TAG_INT_ARRAY).forEach(visitor -> visitors.add(NbtUtils.loadUUID(visitor)));
			return new Entry(
				GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), loadPos(tag.getIntArray("pos"))),
				tag.contains("name") ? Optional.ofNullable(loadName(tag)) : Optional.empty(),
				tag.hasUUID("owner") ? Optional.of(tag.getUUID("owner")) : Optional.empty(),
				Set.copyOf(visitors),
				tag.getBoolean("active")
			);
		}

		private static BlockPos loadPos(final int[] pos) {
			return pos.length == 3 ? new BlockPos(pos[0], pos[1], pos[2]) : BlockPos.ZERO;
		}

		private static @Nullable Component loadName(final CompoundTag tag) {
			return tag.contains("styled_name") ? Component.Serializer.fromJson(tag.getString("styled_name")) : Component.literal(tag.getString("name"));
		}

		private CompoundTag save() {
			CompoundTag tag = new CompoundTag();
			tag.putString("dimension", this.pos.dimension().location().toString());
			tag.putIntArray("pos", new int[]{this.pos.pos().getX(), this.pos.pos().getY(), this.pos.pos().getZ()});
			this.name.ifPresent(name -> {
				// Later versions read the plain text. They would show JSON as it is.
				String text = name.getString();
				tag.putString("name", text);
				if (!name.equals(Component.literal(text))) {
					tag.putString("styled_name", Component.Serializer.toJson(name));
				}
			});
			this.owner.ifPresent(owner -> tag.putUUID("owner", owner));
			ListTag visitors = new ListTag();
			this.visitors.forEach(visitor -> visitors.add(NbtUtils.createUUID(visitor)));
			tag.put("visitors", visitors);
			tag.putBoolean("active", this.active);
			return tag;
		}
	}
}
