package bountifulcrops.irrigation;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** 펌프, 파이프, 밸브, 물탱크, 논 급수구, 스프링클러를 등록한다. */
public class BountifulIrrigation implements ModInitializer {
	public static final String ID = "aquaworks";

	public static final Block PUMP = register(
		"pump", PumpBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(PushReaction.BLOCK), "pump", PumpBlockEntity.REACH
	);
	public static final Block PIPE = register("water_pipe", WaterPipeBlock::new, metal(MapColor.COLOR_ORANGE), null);
	public static final Block VALVE = register("valve", ValveBlock::new, metal(MapColor.COLOR_ORANGE), "valve");
	public static final Block TANK = register(
		"water_tank", WaterTankBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(PushReaction.BLOCK), "water_tank", WaterTankBlockEntity.CAPACITY
	);
	public static final Block INLET = register(
		"paddy_inlet", PaddyInletBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(PushReaction.BLOCK), "paddy_inlet", Paddy.LARGEST
	);
	/** 급수구만 놓을 수 있어 아이템이 없다. */
	public static final Block PADDY_WATER = Blocks.register(
		ResourceKey.create(Registries.BLOCK, id("paddy_water")), PaddyWaterBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
	);
	public static final Block COPPER_SPRINKLER = sprinkler("copper_sprinkler", 1, 10, MapColor.COLOR_ORANGE);
	public static final Block IRON_SPRINKLER = sprinkler("iron_sprinkler", 2, 20, MapColor.METAL);
	public static final Block GOLDEN_SPRINKLER = sprinkler("golden_sprinkler", 3, 30, MapColor.GOLD);
	public static final Block DIAMOND_SPRINKLER = sprinkler("diamond_sprinkler", 4, 40, MapColor.DIAMOND);
	public static final Block NETHERITE_SPRINKLER = sprinkler("netherite_sprinkler", 7, 50, MapColor.COLOR_BLACK);
	private static final List<Block> SPRINKLERS = List.of(COPPER_SPRINKLER, IRON_SPRINKLER, GOLDEN_SPRINKLER, DIAMOND_SPRINKLER, NETHERITE_SPRINKLER);

	public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("pump"), FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP).build()
	);
	public static final BlockEntityType<WaterTankBlockEntity> TANK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("water_tank"), FabricBlockEntityTypeBuilder.create(WaterTankBlockEntity::new, TANK).build()
	);
	public static final BlockEntityType<PaddyInletBlockEntity> INLET_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("paddy_inlet"), FabricBlockEntityTypeBuilder.create(PaddyInletBlockEntity::new, INLET).build()
	);
	public static final BlockEntityType<SprinklerBlockEntity> SPRINKLER_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		id("sprinkler"),
		FabricBlockEntityTypeBuilder.create(SprinklerBlockEntity::new, SPRINKLERS.toArray(Block[]::new)).build()
	);

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			List.of(PUMP, PIPE, VALVE, TANK, INLET).forEach(output::accept);
			SPRINKLERS.forEach(output::accept);
		});
	}

	/** 1.21.5에서 숫자를 읽는 함수가 바뀌어서, 두 쪽에 다 있는 방법으로 읽는다. 없으면 0이다. */
	static int readInt(final CompoundTag tag, final String name) {
		return tag.contains(name) ? Codec.INT.parse(NbtOps.INSTANCE, tag.get(name)).result().orElse(0) : 0;
	}

	/** 1.21.5에서 소리를 내는 함수의 인자가 바뀌어서, 게임이 하는 대로 소리를 직접 보낸다. */
	static void playSound(final Level level, final BlockPos pos, final SoundEvent sound, final float volume, final float pitch) {
		if (level instanceof ServerLevel serverLevel) {
			Vec3 at = Vec3.atCenterOf(pos);
			serverLevel.getServer().getPlayerList().broadcast(
				null, at.x, at.y, at.z, sound.getRange(volume), serverLevel.dimension(),
				new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.BLOCKS, at.x, at.y, at.z, volume, pitch, serverLevel.getRandom().nextLong())
			);
		}
	}

	private static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	private static BlockBehaviour.Properties metal(final MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(1.5F, 6.0F).sound(SoundType.COPPER).noOcclusion();
	}

	/** faster는 작물이 몇 % 더 빨리 자라는지. */
	private static Block sprinkler(final String name, final int radius, final int faster, final MapColor color) {
		int width = 2 * radius + 1;
		// 단단한 블록이 아니면 흐르는 물에 떨어져 나간다
		BlockBehaviour.Properties metal = metal(color).pushReaction(PushReaction.BLOCK).forceSolidOn();
		return register(name, properties -> new SprinklerBlock(radius, faster / 100.0F, properties), metal, "sprinkler", width, width, faster);
	}

	/** tooltip이 있으면 아이템 이름 아래에 그 설명을 붙인다. */
	private static Block register(
		final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties, final String tooltip, final Object... numbers
	) {
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id(name)), factory, properties);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		Item.Properties item = new Item.Properties().setId(key).useBlockDescriptionPrefix();
		if (tooltip != null) {
			item.component(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("tooltip." + ID + "." + tooltip, numbers).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))
			)));
		}
		BlockItem blockItem = new BlockItem(block, item);
		blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
		Registry.register(BuiltInRegistries.ITEM, key, blockItem);
		return block;
	}
}
