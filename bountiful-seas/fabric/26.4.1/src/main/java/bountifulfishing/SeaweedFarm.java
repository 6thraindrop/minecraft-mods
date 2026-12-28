package bountifulfishing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 물 위에 띄워 해초를 기르는 시설. 해초를 붙이면 그 해초의 블록으로 바뀐다. */
public enum SeaweedFarm {
	/** 미역, 다시마, 톳이 아래로 매달려 자라는 밧줄. 거두면 밧줄만 남는다. */
	ROPE("rope", false),
	/** 김, 파래, 매생이가 붙어 자라는 발. 거두어도 뿌리가 남아 다시 자란다. */
	NET("net", true);

	private final String id;
	final boolean regrows;
	public final Block block;
	public final Item item;
	private final Map<Item, Block> crops = new LinkedHashMap<>();

	SeaweedFarm(final String id, final boolean regrows) {
		this.id = id;
		this.regrows = regrows;
		Identifier name = BountifulFishing.id("seaweed_" + id);
		this.block = register(name, p -> new SeaweedFarmBlock(this, p), FloatingBlock.floating());
		this.item = BountifulFishing.registerItem(name, p -> new FloatingBlockItem(this.block, p.useBlockDescriptionPrefix()), new Item.Properties());
	}

	private static Block register(final Identifier id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, id), factory, properties);
	}

	static void init() {
		for (JsonElement element : BountifulFishing.readList("seaweed")) {
			JsonObject seaweed = element.getAsJsonObject();
			for (SeaweedFarm farm : values()) {
				if (seaweed.has("farm") && seaweed.get("farm").getAsString().equals(farm.id)) {
					Identifier id = Identifier.parse(seaweed.get("id").getAsString());
					Item item = BuiltInRegistries.ITEM.getValue(id);
					farm.crops.put(item, register(
						BountifulFishing.id(id.getPath() + "_" + farm.id), p -> new SeaweedCropBlock(farm, item, Habitat.of(seaweed), p), FloatingBlock.floating().randomTicks()
					));
				}
			}
		}
	}

	/** 이 시설에서 기를 수 있는 해초와, 붙였을 때의 블록. */
	public Map<Item, Block> crops() {
		return this.crops;
	}
}
