package bountifulcrops.core;

import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/** 게임 버전마다 부르는 방법이 다른 것. 옛 버전의 폴더에는 그 버전에 맞는 파일이 따로 있다. */
final class Game {
	private Game() {
	}

	static Block block(final ResourceLocation id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, id), factory, properties);
	}

	/** 블록이 아니라 아이템의 이름을 쓰는 아이템. */
	static Item item(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		return register(id, factory, properties);
	}

	/** 블록의 이름을 그대로 쓰는 아이템. */
	static Item blockItem(final ResourceLocation id, final Function<Item.Properties, Item> factory) {
		return register(id, factory, new Item.Properties().useBlockDescriptionPrefix());
	}

	/** 설명이 한 줄 붙는 블록 아이템. */
	static Item blockItem(final ResourceLocation id, final Block block, final @Nullable Component tooltip) {
		return blockItem(id, properties -> new BlockItem(block, tooltip == null
			? properties
			: properties.component(DataComponents.LORE, new ItemLore(List.of(tooltip.copy().withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))))));
	}

	private static Item register(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	static LootTable lootTable(final MinecraftServer server, final ResourceLocation id) {
		return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
	}
}
