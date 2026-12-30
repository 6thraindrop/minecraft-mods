package bountifulcrops.cooking;

import bountifulcrops.cooking.mixin.EntityAccessor;
import com.google.common.collect.ImmutableSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 게임 버전마다 부르는 방법이 다른 것. 옛 버전의 폴더에는 그 버전에 맞는 파일이 따로 있다. */
public final class Game {
	/** 이름 아래에 나오는 설명. 이 버전의 아이템은 설명을 스스로 가지지 못해서 플레이어의 게임이 보고 넣는다. */
	public static final Map<Item, List<Component>> LORE = new HashMap<>();

	private Game() {
	}

	// ---- 등록 ----

	static Block block(final ResourceLocation id, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Registry.register(BuiltInRegistries.BLOCK, id, factory.apply(properties));
	}

	/** @param lore 이름 아래에 나오는 설명 */
	static Item item(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties, final List<Component> lore) {
		Item item = Registry.register(BuiltInRegistries.ITEM, id, factory.apply(properties));
		if (!lore.isEmpty()) {
			LORE.put(item, lore);
		}
		return item;
	}

	static void blockItem(final ResourceLocation id, final Block block, final List<Component> lore) {
		BlockItem item = (BlockItem)item(id, properties -> new BlockItem(block, properties), new Item.Properties(), lore);
		item.registerBlocks(Item.BY_BLOCK, item);
	}

	static Item butcherKnife(final Item.Properties properties) {
		return new SwordItem(Tiers.IRON, 2, -2.2F, properties);
	}

	static void fuel(final Item item, final int ticks) {
		FuelRegistry.INSTANCE.add(item, ticks);
	}

	/** 이 버전까지는 게임이 조리법을 스스로 보낸다. */
	static void shareRecipes() {
	}

	/** 이름은 번역 파일의 {@code entity.minecraft.villager.<이름>}이다. */
	static VillagerProfession profession(final String name, final ResourceKey<PoiType> work, final SoundEvent sound) {
		Predicate<Holder<PoiType>> place = poi -> poi.is(work);
		return new VillagerProfession(name, place, place, ImmutableSet.of(), ImmutableSet.of(), sound);
	}

	// ---- 월드 ----

	static Level level(final Entity entity) {
		return ((EntityAccessor)entity).bountiful$level();
	}

	static void playSound(final Level level, final BlockPos pos, final SoundEvent sound, final SoundSource source, final float volume, final float pitch) {
		level.playSound(null, pos, sound, source, volume, pitch);
	}

	/** 그림이 칸 가운데에서 비켜 선 만큼. */
	static Vec3 offset(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.getOffset(level, pos);
	}

	/** 게임 규칙으로 동물의 전리품을 껐는지 본다. */
	static boolean dropsLoot(final ServerLevel level) {
		return level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
	}

	static LootTable lootTable(final MinecraftServer server, final ResourceLocation id) {
		return server.getLootData().getLootTable(id);
	}

	static void drop(final ServerLevel level, final LivingEntity from, final ItemStack stack) {
		from.spawnAtLocation(stack);
	}

	static Function<ResourceLocation, StructureTemplatePool> templatePools(final MinecraftServer server) {
		return server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)::get;
	}

	/** 조리법을 들고 있는 객체. 데이터를 다시 읽으면 다른 객체가 된다. */
	static Object recipeManager(final ServerLevel level) {
		return level.getRecipeManager();
	}

	public static Map<ResourceLocation, CookingRecipe> recipes(final Level level) {
		Map<ResourceLocation, CookingRecipe> found = new LinkedHashMap<>();
		level.getRecipeManager().getRecipeIds().forEach(id -> {
			if (unwrap(level.getRecipeManager().byKey(id).orElse(null)) instanceof CookingRecipe recipe) {
				found.put(id, recipe);
			}
		});
		return found;
	}

	/** 1.20.2부터는 관리자가 조합법을 이름과 묶어서 준다. */
	private static Object unwrap(final @Nullable Object found) {
		if (found == null || !found.getClass().isRecord() || found instanceof Recipe) {
			return found;
		}
		try {
			// 이름, 조합법 순서다
			return found.getClass().getRecordComponents()[1].getAccessor().invoke(found);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	// ---- 아이템 ----

	/** 쓰고 남는 그릇. 없으면 빈 아이템이다. */
	static ItemStack remainder(final ItemStack stack) {
		Item left = stack.getItem().getCraftingRemainingItem();
		return left == null ? ItemStack.EMPTY : new ItemStack(left);
	}

	/** 연료로 타는 틱. 연료가 아니면 0이다. */
	static int burnTime(final Level level, final ItemStack stack) {
		Integer ticks = FuelRegistry.INSTANCE.get(stack.getItem());
		return ticks == null ? 0 : ticks;
	}

	static void wear(final ItemStack stack, final Player player, final InteractionHand hand) {
		stack.hurtAndBreak(1, player, holder -> holder.broadcastBreakEvent(hand));
	}

	static boolean isWaterBottle(final ItemStack stack) {
		return stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER;
	}

	// ---- 저장 ----

	/** 없으면 0이다. */
	static int readInt(final CompoundTag tag, final String name) {
		return tag.getInt(name);
	}

	/** 없으면 빈칸 하나다. */
	static String readString(final CompoundTag tag, final String name) {
		return tag.contains(name) ? tag.getString(name) : " ";
	}
}
