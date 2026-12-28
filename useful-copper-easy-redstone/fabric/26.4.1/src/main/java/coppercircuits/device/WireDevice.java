package coppercircuits.device;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 전선을 우클릭해 직접 이어야 하는 기기. */
public interface WireDevice {
	/**
	 * @param side 기기에서 보아 전선이 있는 쪽
	 * @param face 전선이 붙은 면
	 */
	boolean acceptsWire(BlockState state, Direction side, Direction face);

	/** 그쪽에 이은 전선으로 내보내는 세기. */
	int signalToWire(ServerLevel level, BlockPos pos, BlockState state, Direction side);

	/** 회로 측정기에 보일 정보. 첫 줄은 입력, 둘째 줄은 출력이고, 설정이 있으면 그다음 줄이다. */
	List<Component> describe(ServerLevel level, BlockPos pos, BlockState state);

	/** 측정기에 쓰는 말. */
	static Component meterText(final String key, final Object... values) {
		return Component.translatable("meter.useful_copper_easy_redstone." + key, values);
	}

	/** 이은 전선마다 자리와 세기를 적은 입력 줄. */
	static Component inputsText(final Map<GateLink, Integer> links, final BiFunction<GateLink, Integer, Component> describe) {
		if (links.isEmpty()) {
			return meterText("no_input");
		}

		MutableComponent inputs = Component.empty();
		links.forEach((link, strength) -> {
			if (!inputs.getSiblings().isEmpty()) {
				inputs.append(", ");
			}

			inputs.append(describe.apply(link, strength));
		});
		return meterText("inputs", inputs);
	}

	/** 출력 줄. 이은 전선이 없으면 그것도 알린다. */
	static Component outputText(final int strength, final boolean linked) {
		return meterText(linked ? "output" : "output_unlinked", strength);
	}

	/** 이을 수 없으면 그 까닭을 알리는 메시지의 이름. */
	default @Nullable String refuseLink(final ServerLevel level, final BlockPos pos, final BlockState state, final GateLink link) {
		return null;
	}

	/** 전선을 잇기 바로 전에 부른다. @return 이은 뒤에 보여 줄 말. 없으면 기본 말을 쓴다. */
	default @Nullable Component beforeLink(final ServerLevel level, final BlockPos pos, final BlockState state, final GateLink link) {
		return null;
	}

	/** 이은 전선의 세기나 연결이 바뀌었다. */
	void wireChanged(ServerLevel level, BlockPos pos, BlockState state);
}
