package cointrade.balance;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import cointrade.CoinVillageTrade;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** 가치표 파일을 모아 읽는다. 게임에도 같은 일을 하는 클래스가 있지만 버전마다 모양이 다르다. */
final class ValueFiles extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> implements IdentifiableResourceReloadListener {
	private static final FileToIdConverter FILES = FileToIdConverter.json(CoinVillageTrade.ID + "/item_values");
	private final Consumer<Map<Identifier, JsonElement>> read;

	ValueFiles(final Consumer<Map<Identifier, JsonElement>> read) {
		this.read = read;
	}

	@Override
	public Identifier getFabricId() {
		return CoinVillageTrade.id("item_values");
	}

	@Override
	protected Map<Identifier, JsonElement> prepare(final ResourceManager manager, final ProfilerFiller profiler) {
		Map<Identifier, JsonElement> files = new HashMap<>();
		FILES.listMatchingResources(manager).forEach((file, resource) -> {
			try (Reader reader = resource.openAsReader()) {
				files.put(FILES.fileToId(file), JsonParser.parseReader(reader));
			} catch (IOException | RuntimeException error) {
				LogUtils.getLogger().error("Could not read item values {}", file, error);
			}
		});
		return files;
	}

	@Override
	protected void apply(final Map<Identifier, JsonElement> files, final ResourceManager manager, final ProfilerFiller profiler) {
		this.read.accept(files);
	}
}
