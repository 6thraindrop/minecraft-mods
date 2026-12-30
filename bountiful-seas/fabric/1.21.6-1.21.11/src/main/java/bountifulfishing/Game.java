package bountifulfishing;

import java.util.function.Function;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/** 게임 버전마다 부르는 방법이 다른 것. 옛 버전의 폴더에는 그 버전에 맞는 파일이 따로 있다. */
final class Game {
	private Game() {
	}

	static Block block(final Identifier id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, id), factory, properties);
	}

	static Item item(final Identifier id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	/** 블록의 이름을 그대로 쓰는 아이템. */
	static Item blockItem(final Identifier id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		return item(id, factory, properties.useBlockDescriptionPrefix());
	}

	static <T extends Entity> EntityType<T> entity(final Identifier id, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.noLootTable().build(key));
	}

	/** 닳는 도구. 마법을 붙일 수 있고 {@code repairedWith}로 고친다. */
	static Item.Properties tool(final int durability, final Item repairedWith) {
		return new Item.Properties().durability(durability).enchantable(1).repairable(repairedWith);
	}

	/** 말린 켈프처럼 빨리 먹는 것. */
	static Item.Properties dried(final Item.Properties properties) {
		return properties.food(Foods.DRIED_KELP, Consumables.DRIED_KELP);
	}

	/** 바닐라 아이템을 먹을 수 있게 한다. */
	static void makeEdible(final Item item, final FoodProperties food) {
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(item, components -> {
			components.set(DataComponents.FOOD, food);
			components.set(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD);
		}));
	}

	static void playSound(
		final Level level, final @Nullable Player except, final BlockPos pos, final SoundEvent sound, final SoundSource source, final float volume, final float pitch
	) {
		level.playSound(except, pos, sound, source, volume, pitch);
	}

	static void splash(final ServerLevel level, final double x, final double y, final double z) {
		level.sendParticles(ParticleTypes.SPLASH, x, y, z, 40, 1.0, 0.1, 1.0, 0.1);
	}

	static void rest(final Player player, final ItemStack stack, final int ticks) {
		player.getCooldowns().addCooldown(stack, ticks);
	}

	static void wear(final ItemStack stack, final Player player, final InteractionHand hand) {
		stack.hurtAndBreak(1, player, hand);
	}

	/** 날아가는 동안 보이는 펼친 그물. */
	static ItemStack openNet(final Item net) {
		ItemStack open = new ItemStack(net);
		open.set(DataComponents.ITEM_MODEL, BountifulFishing.id("casting_net_open"));
		return open;
	}

	static LootTable lootTable(final MinecraftServer server, final Identifier id) {
		return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
	}
}
