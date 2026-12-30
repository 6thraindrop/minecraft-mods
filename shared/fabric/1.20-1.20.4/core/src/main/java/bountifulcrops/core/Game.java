package bountifulcrops.core;

import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/** 게임 버전마다 부르는 방법이 다른 것. */
final class Game {
	private Game() {
	}

	static Block block(final ResourceLocation id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Registry.register(BuiltInRegistries.BLOCK, id, factory.apply(properties));
	}

	/** 블록이 아니라 아이템의 이름을 쓰는 아이템. 심는 아이템은 {@link SeedItem}이 스스로 이름을 고른다. */
	static Item item(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		Item item = factory.apply(properties);
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, id, item);
	}

	/** 블록의 이름을 그대로 쓰는 아이템. */
	static Item blockItem(final ResourceLocation id, final Function<Item.Properties, Item> factory) {
		return item(id, factory, new Item.Properties());
	}

	/** 설명이 한 줄 붙는 블록 아이템. */
	static Item blockItem(final ResourceLocation id, final Block block, final @Nullable Component tooltip) {
		return blockItem(id, properties -> new BlockItem(block, properties) {
			@Override
			public void appendHoverText(final ItemStack stack, final @Nullable Level level, final List<Component> lines, final TooltipFlag flag) {
				if (tooltip != null) {
					lines.add(tooltip.copy().withStyle(ChatFormatting.GRAY));
				}
				super.appendHoverText(stack, level, lines, flag);
			}
		});
	}

	static LootTable lootTable(final MinecraftServer server, final ResourceLocation id) {
		return server.getLootData().getLootTable(id);
	}
}
