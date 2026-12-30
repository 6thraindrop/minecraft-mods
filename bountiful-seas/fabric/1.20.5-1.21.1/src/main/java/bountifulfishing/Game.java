package bountifulfishing;

import bountifulfishing.mixin.ItemAccessor;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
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

	static Item item(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		Item item = factory.apply(properties);
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, id, item);
	}

	/** 블록의 이름을 그대로 쓰는 아이템. */
	static Item blockItem(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		return item(id, factory, properties);
	}

	static <T extends Entity> EntityType<T> entity(final ResourceLocation id, final EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(id.toString()));
	}

	/** 닳는 도구. 고치는 재료는 도구의 클래스가 정한다. */
	static Item.Properties tool(final int durability, final Item repairedWith) {
		return new Item.Properties().durability(durability);
	}

	/** 말린 켈프처럼 빨리 먹는 것. */
	static Item.Properties dried(final Item.Properties properties) {
		return properties.food(Foods.DRIED_KELP);
	}

	/** 바닐라 아이템을 먹을 수 있게 한다. */
	static void makeEdible(final Item item, final FoodProperties food) {
		((ItemAccessor)item).setComponents(DataComponentMap.builder().addAll(item.components()).set(DataComponents.FOOD, food).build());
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
		player.getCooldowns().addCooldown(stack.getItem(), ticks);
	}

	static void wear(final ItemStack stack, final Player player, final InteractionHand hand) {
		stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
	}

	/** 날아가는 동안 보이는 펼친 그물. */
	static ItemStack openNet(final Item net) {
		ItemStack open = new ItemStack(net);
		// 투망의 모델 안에서 이 번호로 펼친 모양을 고른다
		open.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
		return open;
	}

	static LootTable lootTable(final MinecraftServer server, final ResourceLocation id) {
		return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
	}

	/** 없으면 0이다. */
	static int readInt(final CompoundTag tag, final String name) {
		return tag.getInt(name);
	}
}
