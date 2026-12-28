package coppercircuits.radio;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import coppercircuits.CopperCircuits;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * 한 차원의 무선 신호.
 * 송신기는 월드에 저장하므로, 청크를 내려도 멈추기 직전의 신호를 계속 보낸 것으로 본다.
 */
public final class Airwaves extends SavedData {
	private static final int FULL = 15;
	private static final Codec<Airwaves> CODEC = Station.CODEC.listOf().xmap(Airwaves::new, airwaves -> airwaves.channels.values().stream().flatMap(stations -> stations.values().stream()).toList());
	private static final SavedDataType<Airwaves> TYPE = new SavedDataType<>(CopperCircuits.id("transmitters"), () -> new Airwaves(List.of()), CODEC, null);
	/** 채널마다 모아 둔 송신기. */
	private final Map<Integer, Map<BlockPos, Station>> channels = new HashMap<>();
	private final Map<BlockPos, Integer> tuned = new HashMap<>();
	/** 지금 불러와 있는 수신기. */
	private final Set<ReceiverBlockEntity> receivers = new HashSet<>();
	/** 송신기가 바뀐 채널과, 따로 다시 받아야 하는 수신기. 틱마다 한 번에 계산한다. */
	private final Set<Integer> changed = new HashSet<>();
	private final Set<ReceiverBlockEntity> waiting = new HashSet<>();

	/**
	 * 송신기 하나.
	 *
	 * @param range 세기 15가 닿는 칸 수
	 */
	public record Station(BlockPos pos, int channel, int strength, int range) {
		static final Codec<Station> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Station::pos),
			Codec.INT.fieldOf("channel").forGetter(Station::channel),
			Codec.INT.fieldOf("strength").forGetter(Station::strength),
			Codec.INT.fieldOf("range").forGetter(Station::range)
		).apply(instance, Station::new));

		/** 그 자리에 닿는 세기. 닿는 거리를 15로 나눈 만큼 멀어질 때마다 1씩 줄어든다. */
		int strengthAt(final BlockPos receiver) {
			return Math.max(0, this.strength - (int)Math.floor(this.distanceTo(receiver) * FULL / this.range));
		}

		double distanceTo(final BlockPos receiver) {
			return Math.sqrt(this.pos.distSqr(receiver));
		}
	}

	private Airwaves(final List<Station> stations) {
		stations.forEach(this::add);
	}

	private void add(final Station station) {
		this.channels.computeIfAbsent(station.channel(), channel -> new LinkedHashMap<>()).put(station.pos(), station);
		this.tuned.put(station.pos(), station.channel());
	}

	/** @return 그 자리에 있던 송신기 */
	private @Nullable Station take(final BlockPos pos) {
		Integer channel = this.tuned.remove(pos);
		if (channel == null) {
			return null;
		}

		Map<BlockPos, Station> stations = this.channels.get(channel);
		Station station = stations.remove(pos);
		if (stations.isEmpty()) {
			this.channels.remove(channel);
		}

		return station;
	}

	public static Airwaves of(final ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	void tune(final ReceiverBlockEntity receiver) {
		this.receivers.add(receiver);
	}

	void untune(final ReceiverBlockEntity receiver) {
		this.receivers.remove(receiver);
		this.waiting.remove(receiver);
	}

	/** 이 수신기만 다시 받게 한다. */
	void listen(final ReceiverBlockEntity receiver) {
		this.waiting.add(receiver);
	}

	void send(final Station station) {
		Station before = this.take(station.pos());
		this.add(station);
		if (!station.equals(before)) {
			this.setDirty();
			this.changed.add(station.channel());
			if (before != null) {
				this.changed.add(before.channel());
			}
		}
	}

	void silence(final BlockPos pos) {
		Station gone = this.take(pos);
		if (gone != null) {
			this.setDirty();
			this.changed.add(gone.channel());
		}
	}

	/**
	 * 모아 둔 변화를 수신기에 알린다. 송신기가 한꺼번에 바뀌어도 수신기마다 한 번만 계산한다.
	 * 게임 시각이 넘어가기 전에 부르므로 신호가 나가는 때는 바로 알릴 때와 같다.
	 */
	void deliver(final ServerLevel level) {
		if (this.changed.isEmpty() && this.waiting.isEmpty()) {
			return;
		}

		Set<ReceiverBlockEntity> targets = new HashSet<>(this.waiting);
		if (!this.changed.isEmpty()) {
			this.receivers.stream().filter(receiver -> this.changed.contains(receiver.channel())).forEach(targets::add);
		}

		this.waiting.clear();
		this.changed.clear();
		targets.removeIf(ReceiverBlockEntity::isRemoved);
		targets.stream().map(ReceiverBlockEntity::channel).distinct().toList().forEach(channel -> this.dropMissing(level, channel));
		targets.forEach(receiver -> receiver.receive(level, this.strongest(receiver.channel(), receiver.getBlockPos())));
	}

	/** 명령어나 다른 모드가 알리지 않고 없앤 송신기를 걸러 낸다. */
	private void dropMissing(final ServerLevel level, final int channel) {
		List<BlockPos> missing = this.channels.getOrDefault(channel, Map.of()).keySet().stream()
			.filter(pos -> level.isLoaded(pos) && !(level.getBlockState(pos).getBlock() instanceof TransmitterBlock))
			.toList();
		missing.forEach(this::take);
		if (!missing.isEmpty()) {
			this.setDirty();
		}
	}

	/** 그 자리에서 가장 세게 받는 송신기. 세기가 같으면 가까운 쪽이다. 닿는 것이 없으면 null이다. */
	@Nullable Station strongest(final int channel, final BlockPos receiver) {
		Station best = null;
		int bestStrength = 0;
		for (Station station : this.channels.getOrDefault(channel, Map.of()).values()) {
			// 약해지기 전에도 못 미치면 거리를 잴 필요가 없다
			if (station.strength() == 0 || station.strength() < bestStrength) {
				continue;
			}

			int strength = station.strengthAt(receiver);
			if (strength > bestStrength || strength > 0 && strength == bestStrength && station.distanceTo(receiver) < best.distanceTo(receiver)) {
				best = station;
				bestStrength = strength;
			}
		}

		return best;
	}
}
