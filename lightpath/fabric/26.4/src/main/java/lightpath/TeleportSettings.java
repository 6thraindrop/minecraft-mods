package lightpath;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Server-side rules, editable from the settings tab of the beacon screen. Changes are stored in the world folder, so every world has its own;
 * config/lightpath.json holds what a world starts with.
 */
public record TeleportSettings(Visibility visibility, CostType cost, int xpLevels, int xpBlocksPerExtraLevel, boolean crossDimension) {
	public static final int MAX_XP_LEVELS = 100;
	public static final int MAX_BLOCKS_PER_LEVEL = 1_000_000;
	public static final TeleportSettings DEFAULT = new TeleportSettings(Visibility.VISITED, CostType.FREE, 1, 1000, false);

	public static final Codec<TeleportSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
		field(Visibility.CODEC, "visibility", DEFAULT.visibility).forGetter(TeleportSettings::visibility),
		field(CostType.CODEC, "cost", DEFAULT.cost).forGetter(TeleportSettings::cost),
		field(Codec.INT, "xp_levels", DEFAULT.xpLevels).forGetter(TeleportSettings::xpLevels),
		field(Codec.INT, "xp_blocks_per_extra_level", DEFAULT.xpBlocksPerExtraLevel).forGetter(TeleportSettings::xpBlocksPerExtraLevel),
		field(Codec.BOOL, "cross_dimension", DEFAULT.crossDimension).forGetter(TeleportSettings::crossDimension)
	).apply(i, TeleportSettings::new));

	public static final StreamCodec<ByteBuf, TeleportSettings> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT.map(index -> Visibility.values()[index], Visibility::ordinal), TeleportSettings::visibility,
		ByteBufCodecs.VAR_INT.map(index -> CostType.values()[index], CostType::ordinal), TeleportSettings::cost,
		ByteBufCodecs.VAR_INT, TeleportSettings::xpLevels,
		ByteBufCodecs.VAR_INT, TeleportSettings::xpBlocksPerExtraLevel,
		ByteBufCodecs.BOOL, TeleportSettings::crossDimension,
		TeleportSettings::new
	);

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "lightpath.json";
	private static TeleportSettings current = DEFAULT;
	private static Path worldFile;

	/** Out-of-range numbers (hand-edited file, modified client) are clamped rather than rejected. */
	public TeleportSettings {
		xpLevels = Math.clamp(xpLevels, 0, MAX_XP_LEVELS);
		xpBlocksPerExtraLevel = Math.clamp(xpBlocksPerExtraLevel, 0, MAX_BLOCKS_PER_LEVEL);
	}

	/** Missing entries get the default, but unlike with a plain optional field all of them are written, so the file shows what can be set. */
	private static <T> MapCodec<T> field(final Codec<T> codec, final String name, final T defaultValue) {
		return codec.optionalFieldOf(name).xmap(value -> value.orElse(defaultValue), Optional::of);
	}

	/** Levels charged for a trip of the given length; 0 blocks per extra level means a flat price. */
	public int xpCost(final double distance) {
		int extra = this.xpBlocksPerExtraLevel == 0 ? 0 : (int)(distance / this.xpBlocksPerExtraLevel);
		return this.xpLevels + extra;
	}

	public TeleportSettings withVisibility(final Visibility value) {
		return new TeleportSettings(value, this.cost, this.xpLevels, this.xpBlocksPerExtraLevel, this.crossDimension);
	}

	public TeleportSettings withCost(final CostType value) {
		return new TeleportSettings(this.visibility, value, this.xpLevels, this.xpBlocksPerExtraLevel, this.crossDimension);
	}

	public TeleportSettings withXpLevels(final int value) {
		return new TeleportSettings(this.visibility, this.cost, value, this.xpBlocksPerExtraLevel, this.crossDimension);
	}

	public TeleportSettings withXpBlocksPerExtraLevel(final int value) {
		return new TeleportSettings(this.visibility, this.cost, this.xpLevels, value, this.crossDimension);
	}

	public TeleportSettings withCrossDimension(final boolean value) {
		return new TeleportSettings(this.visibility, this.cost, this.xpLevels, this.xpBlocksPerExtraLevel, value);
	}

	public static TeleportSettings get() {
		return current;
	}

	public static void set(final TeleportSettings settings) {
		current = settings;
		write(worldFile, settings);
	}

	/** Values for worlds in which nobody has changed the settings yet. */
	private static Path defaultsFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	/** Called before a world starts: its own settings, or else the common defaults. */
	public static void load(final MinecraftServer server) {
		worldFile = server.getWorldPath(LevelResource.ROOT).resolve(FILE_NAME);
		if (!Files.exists(defaultsFile())) {
			write(defaultsFile(), DEFAULT);
		}

		current = read(worldFile).or(() -> read(defaultsFile())).orElse(DEFAULT);
	}

	private static Optional<TeleportSettings> read(final Path file) {
		if (!Files.exists(file)) {
			return Optional.empty();
		}

		try {
			JsonElement json = JsonParser.parseString(Files.readString(file));
			return Optional.of(CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		} catch (Exception e) {
			// The broken file is left as it is so that the user can fix the typo.
			BeaconTeleport.LOGGER.error("Could not read {}, ignoring it", file, e);
			return Optional.empty();
		}
	}

	private static void write(final Path file, final TeleportSettings settings) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow()));
		} catch (Exception e) {
			BeaconTeleport.LOGGER.error("Could not write {}", file, e);
		}
	}

	/** Which active beacons a player sees in the list. */
	public enum Visibility implements StringRepresentable {
		VISITED("visited"),
		ALL("all"),
		OWNER("owner");

		public static final Codec<Visibility> CODEC = StringRepresentable.fromEnum(Visibility::values);
		private final String name;

		Visibility(final String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}

		public Visibility next() {
			return values()[(this.ordinal() + 1) % values().length];
		}
	}

	public enum CostType implements StringRepresentable {
		FREE("free"),
		XP("xp"),
		ITEM("item");

		public static final Codec<CostType> CODEC = StringRepresentable.fromEnum(CostType::values);
		private final String name;

		CostType(final String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}

		public CostType next() {
			return values()[(this.ordinal() + 1) % values().length];
		}
	}
}
