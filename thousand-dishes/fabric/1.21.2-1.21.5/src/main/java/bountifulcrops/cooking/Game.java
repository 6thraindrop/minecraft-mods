package bountifulcrops.cooking;

import bountifulcrops.cooking.mixin.EntityAccessor;
import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import java.lang.reflect.Constructor;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.registry.FuelRegistryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** 게임 버전마다 부르는 방법이 다른 것. 옛 버전의 폴더에는 그 버전에 맞는 파일이 따로 있다. */
final class Game {
	private Game() {
	}

	// ---- 등록 ----

	static Block block(final ResourceLocation id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, id), factory, properties);
	}

	/** @param lore 이름 아래에 나오는 설명 */
	static Item item(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties, final List<Component> lore) {
		if (!lore.isEmpty()) {
			properties.component(DataComponents.LORE, new ItemLore(lore));
		}
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	static void blockItem(final ResourceLocation id, final Block block, final List<Component> lore) {
		BlockItem item = (BlockItem)item(id, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix(), lore);
		item.registerBlocks(Item.BY_BLOCK, item);
	}

	static Item butcherKnife(final Item.Properties properties) {
		try {
			// 1.21.5에서 없어진 칼 클래스. 그때부터는 아이템의 성질만으로 칼이 된다
			return (Item)Class.forName("net.minecraft.class_1829").getConstructor(ToolMaterial.class, float.class, float.class, Item.Properties.class).newInstance(ToolMaterial.IRON, 2.0F, -2.2F, properties);
		} catch (ClassNotFoundException newer) {
			return new Item(ToolMaterial.IRON.applySwordProperties(properties, 2.0F, -2.2F));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	static void fuel(final Item item, final int ticks) {
		FuelRegistryEvents.BUILD.register((builder, context) -> builder.add(item, ticks));
	}

	/** 게임은 1.21.2부터 조리법을 플레이어의 게임에 보내지 않으므로 따로 보낸다. */
	static void shareRecipes() {
		RecipesPayload.register();
	}

	/** 이름은 번역 파일의 {@code entity.minecraft.villager.<이름>}이다. 1.21.5부터는 이름표를 바로 받는다. */
	static VillagerProfession profession(final String name, final ResourceKey<PoiType> work, final SoundEvent sound) {
		Predicate<Holder<PoiType>> place = poi -> poi.is(work);
		try {
			Constructor<?> make = VillagerProfession.class.getConstructors()[0];
			return (VillagerProfession)make.newInstance(make.getParameterTypes()[0] == String.class ? name : Component.translatable("entity.minecraft.villager." + name), place, place, ImmutableSet.of(), ImmutableSet.of(), sound);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	// ---- 월드 ----

	static Level level(final Entity entity) {
		return ((EntityAccessor)entity).bountiful$level();
	}

	static void playSound(final Level level, final BlockPos pos, final SoundEvent sound, final SoundSource source, final float volume, final float pitch) {
		// 1.21.5에서 소리를 내는 함수의 인자가 바뀌어서, 게임이 하는 대로 소리를 직접 보낸다
		if (level instanceof ServerLevel serverLevel) {
			Vec3 center = Vec3.atCenterOf(pos);
			serverLevel.getServer().getPlayerList().broadcast(
				null, center.x, center.y, center.z, sound.getRange(volume), level.dimension(),
				new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, center.x, center.y, center.z, volume, pitch, level.getRandom().nextLong())
			);
		}
	}

	/** 그림이 칸 가운데에서 비켜 선 만큼. */
	static Vec3 offset(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.getOffset(pos);
	}

	/** 게임 규칙으로 동물의 전리품을 껐는지 본다. */
	static boolean dropsLoot(final ServerLevel level) {
		return level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
	}

	static LootTable lootTable(final MinecraftServer server, final ResourceLocation id) {
		return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
	}

	static void drop(final ServerLevel level, final LivingEntity from, final ItemStack stack) {
		from.spawnAtLocation(level, stack);
	}

	static Function<ResourceLocation, StructureTemplatePool> templatePools(final MinecraftServer server) {
		return server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL)::getValue;
	}

	/** 조리법을 들고 있는 객체. 데이터를 다시 읽으면 다른 객체가 된다. */
	static Object recipeManager(final ServerLevel level) {
		return level.recipeAccess();
	}

	static Map<ResourceLocation, CookingRecipe> recipes(final ServerLevel level) {
		Map<ResourceLocation, CookingRecipe> found = new LinkedHashMap<>();
		level.recipeAccess().getRecipes().forEach(holder -> {
			if (holder.value() instanceof CookingRecipe recipe) {
				found.put(holder.id().location(), recipe);
			}
		});
		return found;
	}

	// ---- 아이템 ----

	/** 쓰고 남는 그릇. 없으면 빈 아이템이다. */
	static ItemStack remainder(final ItemStack stack) {
		return stack.getItem().getCraftingRemainder().copy();
	}

	/** 연료로 타는 틱. 연료가 아니면 0이다. */
	static int burnTime(final Level level, final ItemStack stack) {
		return level.fuelValues().burnDuration(stack);
	}

	static void wear(final ItemStack stack, final Player player, final InteractionHand hand) {
		stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
	}

	static boolean isWaterBottle(final ItemStack stack) {
		if (stack.is(Items.POTION)) {
			// 성분을 하나만 읽는 함수는 1.21.5에서 이름이 바뀌어서, 모두 훑는다
			for (TypedDataComponent<?> component : stack.getComponents()) {
				if (component.value() instanceof PotionContents contents) {
					return contents.is(Potions.WATER);
				}
			}
		}
		return false;
	}

	// ---- 저장 ----

	/** 1.21.5에서 읽는 함수가 바뀌어서, 두 쪽에 다 있는 방법으로 읽는다. 없으면 0이다. */
	static int readInt(final CompoundTag tag, final String name) {
		return tag.contains(name) ? Codec.INT.parse(NbtOps.INSTANCE, tag.get(name)).result().orElse(0) : 0;
	}

	/** 없으면 빈칸 하나다. */
	static String readString(final CompoundTag tag, final String name) {
		return tag.contains(name) ? Codec.STRING.parse(NbtOps.INSTANCE, tag.get(name)).result().orElse(" ") : " ";
	}
}
