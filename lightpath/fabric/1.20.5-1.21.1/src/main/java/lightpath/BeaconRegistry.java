package lightpath;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jspecify.annotations.Nullable;

/** Every beacon the server knows about, saved with the world so that beacons in unloaded chunks can still be listed. */
public class BeaconRegistry extends SavedData {
	private static final Codec<BeaconRegistry> CODEC = Entry.CODEC.listOf().xmap(BeaconRegistry::new, registry -> List.copyOf(registry.entries.values()));
	// No data fixer: Fabric API allows null here for modded data.
	private static final SavedData.Factory<BeaconRegistry> TYPE = new SavedData.Factory<>(BeaconRegistry::new, BeaconRegistry::load, null);
	private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

	private BeaconRegistry() {
	}

	private BeaconRegistry(final List<Entry> entries) {
		entries.forEach(entry -> this.entries.put(entry.pos, entry));
	}

	public static BeaconRegistry get(final MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE, BeaconTeleport.MOD_ID + "_beacons");
	}

	private static BeaconRegistry load(final CompoundTag tag, final HolderLookup.Provider registries) {
		return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("beacons"))
			.resultOrPartial(message -> BeaconTeleport.LOGGER.error("Could not read all beacons: {}", message))
			.orElseGet(BeaconRegistry::new);
	}

	@Override
	public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider registries) {
		tag.put("beacons", CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow());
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
		private static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			GlobalPos.MAP_CODEC.forGetter(Entry::pos),
			ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Entry::name),
			UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Entry::owner),
			UUIDUtil.CODEC_SET.optionalFieldOf("visitors", Set.of()).forGetter(Entry::visitors),
			Codec.BOOL.fieldOf("active").forGetter(Entry::active)
		).apply(i, Entry::new));
	}
}
