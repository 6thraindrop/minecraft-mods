package grindset.registry;

import grindset.money.Money;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 명단의 주민 한 명과, 화면을 보는 플레이어에게 적용되는 값의 거래. 지금 거래할 수 없으면 거래가 비어 있다. */
public record Seller(UUID id, Component name, int level, State state, MerchantOffers offers) {
	static Seller read(final FriendlyByteBuf buffer) {
		return new Seller(buffer.readUUID(), buffer.readComponent(), buffer.readVarInt(), buffer.readEnum(State.class), MerchantOffers.createFromStream(buffer));
	}

	void write(final FriendlyByteBuf buffer) {
		buffer.writeUUID(this.id);
		buffer.writeComponent(this.name);
		buffer.writeVarInt(this.level);
		buffer.writeEnum(this.state);
		this.offers.writeToStream(buffer);
	}

	/** 화면을 다시 보내야 하는지 알아보려고 비교하는 값. */
	public static List<Object> fingerprint(final List<Seller> sellers) {
		List<Object> state = new ArrayList<>();
		for (Seller seller : sellers) {
			state.addAll(List.of(seller.id(), seller.name(), seller.level(), seller.state(), seller.offers().size()));
			for (MerchantOffer offer : seller.offers()) {
				state.addAll(List.of(offer.getUses(), offer.getMaxUses(), Money.price(offer)));
			}
		}

		return state;
	}

	public enum State {
		/** 거래할 수 있다. */
		READY,
		/** 16칸 밖에 있다. */
		FAR,
		/** 다른 플레이어와 거래하는 중이다. */
		BUSY,
		/** 불러와지지 않았거나 다른 차원에 있다. */
		ABSENT
	}
}
