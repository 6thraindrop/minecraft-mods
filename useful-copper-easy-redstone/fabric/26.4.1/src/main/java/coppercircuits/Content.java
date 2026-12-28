package coppercircuits;

import coppercircuits.device.GateBlockEntity;
import coppercircuits.device.GateCubeBlock;
import coppercircuits.device.GateKind;
import coppercircuits.device.GatePlateBlock;
import coppercircuits.device.GateSettings;
import coppercircuits.device.Linking;
import coppercircuits.device.RepeaterBlock;
import coppercircuits.device.TerminalBlock;
import coppercircuits.meter.CircuitMeterItem;
import coppercircuits.radio.AntennaBlock;
import coppercircuits.radio.AntennaItem;
import coppercircuits.radio.RadioSettings;
import coppercircuits.radio.ReceiverBlock;
import coppercircuits.radio.ReceiverBlockEntity;
import coppercircuits.radio.TransmitterBlock;
import coppercircuits.radio.TransmitterBlockEntity;
import coppercircuits.radio.WeatheringAntennaBlock;
import coppercircuits.wire.CopperWireBlock;
import coppercircuits.wire.CopperWireBlockEntity;
import coppercircuits.wire.WireEvents;
import coppercircuits.wire.WireItem;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.registry.OxidizableBlocksRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/** 이 모드의 블록과 아이템. */
public final class Content {
	/** 전선 아이템이 녹슨 정도. 없으면 새 구리다. */
	public static final DataComponentType<WeatherState> OXIDATION = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, CopperCircuits.id("oxidation"),
		DataComponentType.<WeatherState>builder().persistent(WeatherState.CODEC).networkSynchronized(WeatherState.STREAM_CODEC).build()
	);
	public static final DataComponentType<Boolean> WAXED = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, CopperCircuits.id("waxed"),
		DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build()
	);
	public static final CopperWireBlock WIRE = block("copper_wire", CopperWireBlock::new, BlockBehaviour.Properties.of().noCollision().instabreak());
	public static final BlockEntityType<CopperWireBlockEntity> WIRE_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, CopperCircuits.id("copper_wire"), new BlockEntityType<>(CopperWireBlockEntity::new, Set.of(WIRE))
	);
	public static final TerminalBlock TERMINAL = block("terminal", TerminalBlock::new, BlockBehaviour.Properties.of().instabreak());
	public static final RepeaterBlock REPEATER = block("copper_repeater", RepeaterBlock::new, BlockBehaviour.Properties.of().instabreak());
	/** 소자의 판과 블록. */
	public static final Map<GateKind, GatePlateBlock> GATE_PLATES = perKind(
		kind -> block(kind.id + "_gate", properties -> new GatePlateBlock(kind, properties), BlockBehaviour.Properties.of().instabreak())
	);
	public static final Map<GateKind, GateCubeBlock> GATE_CUBES = perKind(
		kind -> block(
			kind.id + "_gate_block", properties -> new GateCubeBlock(kind, properties),
			// 겉면에 붙은 전선의 신호가 블록을 지나 옆으로 새지 않게 한다
			BlockBehaviour.Properties.of().strength(1.5F, 6).isRedstoneConductor((state, level, pos) -> false)
		)
	);
	public static final BlockEntityType<GateBlockEntity> GATE_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, CopperCircuits.id("gate"),
		new BlockEntityType<>(GateBlockEntity::new, Stream.concat(GATE_PLATES.values().stream(), GATE_CUBES.values().stream()).collect(Collectors.toUnmodifiableSet()))
	);
	public static final TransmitterBlock TRANSMITTER = block("transmitter", TransmitterBlock::new, radio());
	public static final ReceiverBlock RECEIVER = block("receiver", ReceiverBlock::new, radio());
	public static final BlockEntityType<TransmitterBlockEntity> TRANSMITTER_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, CopperCircuits.id("transmitter"), new BlockEntityType<>(TransmitterBlockEntity::new, Set.of(TRANSMITTER))
	);
	public static final BlockEntityType<ReceiverBlockEntity> RECEIVER_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, CopperCircuits.id("receiver"), new BlockEntityType<>(ReceiverBlockEntity::new, Set.of(RECEIVER))
	);
	public static final Map<WeatherState, AntennaBlock> ANTENNAS = perAge(
		age -> block(antennaName(age), properties -> new WeatheringAntennaBlock(age, properties), BlockBehaviour.Properties.of().strength(1, 6).noOcclusion().randomTicks())
	);
	public static final Map<WeatherState, AntennaBlock> WAXED_ANTENNAS = perAge(
		age -> block("waxed_" + antennaName(age), properties -> new AntennaBlock(age, properties), BlockBehaviour.Properties.of().strength(1, 6).noOcclusion())
	);
	private static final Item BARE_WIRE = item("copper_wire", properties -> new WireItem(null, properties.useBlockDescriptionPrefix()));
	private static final Map<DyeColor, Item> COATED_WIRES = coatedWires();
	private static final Item TERMINAL_ITEM = item("terminal", properties -> new BlockItem(TERMINAL, properties.useBlockDescriptionPrefix()));
	private static final Item REPEATER_ITEM = item("copper_repeater", properties -> new BlockItem(REPEATER, properties.useBlockDescriptionPrefix()));

	private static final Map<GateKind, Item> GATE_PLATE_ITEMS = perKind(kind -> gateItem(kind, GATE_PLATES.get(kind), kind.id + "_gate"));
	private static final Map<GateKind, Item> GATE_CUBE_ITEMS = perKind(kind -> gateItem(kind, GATE_CUBES.get(kind), kind.id + "_gate_block"));

	private static final List<Item> RADIO_ITEMS = radioItems();
	public static final Item CIRCUIT_METER = item("circuit_meter", properties -> new CircuitMeterItem(properties.stacksTo(1)));

	private Content() {
	}

	public static Item wireItem(final @Nullable DyeColor coat) {
		return coat == null ? BARE_WIRE : COATED_WIRES.get(coat);
	}

	static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
			output.accept(BARE_WIRE);
			COATED_WIRES.values().forEach(output::accept);
			output.accept(TERMINAL_ITEM);
			output.accept(REPEATER_ITEM);
			GATE_PLATE_ITEMS.values().forEach(output::accept);
			GATE_CUBE_ITEMS.values().forEach(output::accept);
			RADIO_ITEMS.forEach(output::accept);
			output.accept(CIRCUIT_METER);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Linking.forget(handler.player));
		WireEvents.init();
		GateSettings.init();
		RadioSettings.init();
		CircuitMeterItem.init();
		for (WeatherState age : WeatherState.values()) {
			OxidizableBlocksRegistry.registerWaxable(ANTENNAS.get(age), WAXED_ANTENNAS.get(age));
			if (age != WeatherState.OXIDIZED) {
				OxidizableBlocksRegistry.registerNextStage(ANTENNAS.get(age), ANTENNAS.get(age.next()));
			}
		}
	}

	private static <T extends Block> T block(final String name, final Function<BlockBehaviour.Properties, T> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CopperCircuits.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.sound(BlockSoundSets.COPPER).pushReaction(PushReaction.POPPED).setId(key)));
	}

	private static Item item(final String name, final Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CopperCircuits.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	/** 겉면에 붙은 전선의 신호가 블록을 지나 옆으로 새지 않게 한다. */
	private static BlockBehaviour.Properties radio() {
		return BlockBehaviour.Properties.of().strength(1.5F, 6).isRedstoneConductor((state, level, pos) -> false);
	}

	private static String antennaName(final WeatherState age) {
		return age == WeatherState.UNAFFECTED ? "antenna" : age.getSerializedName() + "_antenna";
	}

	private static Map<WeatherState, AntennaBlock> perAge(final Function<WeatherState, AntennaBlock> factory) {
		Map<WeatherState, AntennaBlock> values = new EnumMap<>(WeatherState.class);
		WeatherState.forEach(age -> values.put(age, factory.apply(age)));
		return values;
	}

	private static List<Item> radioItems() {
		List<Item> items = new ArrayList<>();
		items.add(item("transmitter", properties -> new BlockItem(TRANSMITTER, properties.useBlockDescriptionPrefix())));
		items.add(item("receiver", properties -> new BlockItem(RECEIVER, properties.useBlockDescriptionPrefix())));
		ANTENNAS.forEach((age, block) -> items.add(item(antennaName(age), properties -> new AntennaItem(block, properties.useBlockDescriptionPrefix()))));
		WAXED_ANTENNAS.forEach((age, block) -> items.add(item("waxed_" + antennaName(age), properties -> new AntennaItem(block, properties.useBlockDescriptionPrefix()))));
		return items;
	}

	private static <T> Map<GateKind, T> perKind(final Function<GateKind, T> factory) {
		Map<GateKind, T> values = new EnumMap<>(GateKind.class);
		for (GateKind kind : GateKind.values()) {
			values.put(kind, factory.apply(kind));
		}

		return values;
	}

	private static Item gateItem(final GateKind kind, final Block block, final String name) {
		Component description = Component.translatable("item.useful_copper_easy_redstone.description." + kind.id)
			.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
		return item(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix().component(DataComponents.LORE, new ItemLore(List.of(description)))));
	}

	private static Map<DyeColor, Item> coatedWires() {
		Map<DyeColor, Item> items = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			items.put(color, item(color.getName() + "_copper_wire", properties -> new WireItem(color, properties)));
		}

		return items;
	}
}
