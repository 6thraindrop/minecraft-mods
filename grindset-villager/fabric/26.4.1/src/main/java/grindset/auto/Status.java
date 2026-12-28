package grindset.auto;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** 자동 거래기가 거래하고 있는지, 아니면 왜 멈췄는지. 숫자는 비교기 신호 세기다. */
public enum Status {
	TRADING(0),
	POWERED(1),
	NO_MATERIAL(3),
	NO_MONEY(6),
	SOLD_OUT(9),
	NO_ROOM(12),
	/** 거래를 고르지 않았거나, 등록소나 그 거래를 하는 주민이 가까이에 없다. */
	NOT_READY(15);

	public final int signal;

	Status(final int signal) {
		this.signal = signal;
	}

	public Component text() {
		return Component.translatable("gui.grindset_villager.auto.status." + this.name().toLowerCase(Locale.ROOT));
	}
}
