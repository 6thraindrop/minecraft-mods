package grindset;

import com.mojang.serialization.Codec;
import grindset.mixin.EntityAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** 버전마다 부르는 방법이 다른 것. 더 옛 버전의 폴더에는 이 클래스가 따로 있다. */
public final class Game {
	public static final Codec<Component> NAME_CODEC = ComponentSerialization.CODEC;
	/** 등록증이 연결된 등록소의 자리. */
	private static final DataComponentType<GlobalPos> LINK = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		GrindsetVillager.id("registry_link"),
		DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build()
	);

	private Game() {
	}

	static void init() {
	}

	// ---- 등록 ----

	/** 이 모드의 블록이 함께 쓰는 성질. 피스톤으로 옮기면 등록이 모두 풀리므로 밀리지 않게 한다. */
	private static BlockBehaviour.Properties blockProperties() {
		return BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(PushReaction.BLOCK);
	}

	/** 블록과 그 아이템을 함께 등록한다. */
	public static <T extends Block> T block(final String name, final Function<BlockBehaviour.Properties, T> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GrindsetVillager.id(name));
		T block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(blockProperties().setId(key)));
		item(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
		return block;
	}

	public static Item item(final String name, final Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GrindsetVillager.id(name));
		Item item = factory.apply(new Item.Properties().setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}

		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntity(final FabricBlockEntityTypeBuilder.Factory<T> factory, final Block block) {
		return FabricBlockEntityTypeBuilder.create(factory, block).build();
	}

	// ---- 등록증 ----

	public static @Nullable GlobalPos link(final ItemStack card) {
		return card.get(LINK);
	}

	public static void setLink(final ItemStack card, final GlobalPos place) {
		card.set(LINK, place);
	}

	// ---- 월드 ----

	public static long time(final Level level) {
		return level.getLevelData().getGameTime();
	}

	public static int lowestSection(final Level level) {
		return level.getMinSectionY();
	}

	public static int highestSection(final Level level) {
		return level.getMaxSectionY();
	}

	public static boolean mobsMayGrief(final ServerLevel level) {
		return level.getServer().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
	}

	public static void playPlantSound(final ServerLevel level, final BlockPos pos) {
		level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** 이 작물의 씨앗. */
	public static ItemStack seedOf(final ServerLevel level, final BlockPos pos, final BlockState crop) {
		return new ItemStack(crop.getBlock());
	}

	public static void rightClick(final ServerLevel level, final Player player, final BlockState state, final BlockHitResult hit) {
		state.useWithoutItem(level, player, hit);
	}

	public static boolean isBed(final Holder<PoiType> type) {
		return type.is(PoiTypes.HOME);
	}

	// ---- 엔티티 ----

	public static Level level(final Entity entity) {
		return ((EntityAccessor)entity).grindset$level();
	}

	public static Vec3 position(final Entity entity) {
		return new Vec3(entity.getX(), entity.getY(), entity.getZ());
	}

	public static @Nullable Mob golem(final ServerLevel level) {
		return EntityType.IRON_GOLEM.create(level, EntitySpawnReason.MOB_SUMMONED);
	}

	public static boolean isWalkable(final ServerLevel level, final Mob mob, final BlockPos pos) {
		return WalkNodeEvaluator.getPathTypeStatic(mob, pos) == PathType.WALKABLE;
	}

	public static boolean canReach(final Player player, final BlockPos pos, final int buffer) {
		return player.canInteractWithBlock(pos, buffer);
	}

	public static int tradeLevel(final Villager villager) {
		return villager.getVillagerData().getLevel();
	}

	public static boolean hasJob(final Villager villager, final ResourceKey<VillagerProfession> job) {
		return BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().getProfession()).equals(job.location());
	}

	/** 자기 직업의 작업대. */
	public static Predicate<Holder<PoiType>> jobSites(final Villager villager) {
		return villager.getVillagerData().getProfession().heldJobSite();
	}

	/** 농부의 경작지처럼 작업대 말고도 일하는 블록이 있는 직업인지. */
	public static boolean usesBlocks(final Villager villager) {
		return !villager.getVillagerData().getProfession().secondaryPoi().isEmpty();
	}

	/** 바닐라 주민이 지금 할 일. */
	public static Activity activity(final ServerLevel level, final Villager villager) {
		return villager.getBrain().getSchedule().getActivityAt((int)(level.getDayTime() % 24000L));
	}

	public static boolean shouldRestock(final ServerLevel level, final Villager villager) {
		return villager.shouldRestock();
	}

	// ---- 아이템과 거래 ----

	/** 갑옷과 다른 손을 뺀 가방의 칸. */
	public static List<ItemStack> bag(final Inventory inventory) {
		return inventory.items;
	}

	/** 화면에 늘어놓는 플레이어의 칸. */
	public static List<Slot> playerSlots(final Inventory inventory, final int left, final int top) {
		List<Slot> slots = new ArrayList<>();
		for (int i = 0; i < 27; i++) {
			slots.add(new Slot(inventory, 9 + i, left + i % 9 * 18, top + i / 9 * 18));
		}

		for (int i = 0; i < 9; i++) {
			slots.add(new Slot(inventory, i, left + i * 18, top + 58));
		}

		return slots;
	}

	public static MerchantOffer copy(final MerchantOffer offer) {
		return offer.copy();
	}

	public static MerchantOffers copy(final MerchantOffers offers) {
		return offers.copy();
	}

	/** 이 거래의 첫 번째 값으로 낼 수 있는 물건인지. */
	public static boolean isFirstCost(final MerchantOffer offer, final ItemStack stack) {
		return offer.getItemCostA().test(stack);
	}

	public static boolean isSecondCost(final MerchantOffer offer, final ItemStack stack) {
		return offer.getItemCostB().filter(cost -> cost.test(stack)).isPresent();
	}

	/** 재료나 결과를 두는 칸. */
	public static class WorkSlot extends Slot {
		public WorkSlot(final net.minecraft.world.Container container, final int slot, final int x, final int y, final boolean result) {
			super(container, slot, x, y);
		}
	}
}
