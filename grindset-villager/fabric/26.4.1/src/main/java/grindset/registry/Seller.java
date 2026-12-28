package grindset.registry;

import grindset.money.Money;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 명단의 주민 한 명과, 화면을 보는 플레이어에게 적용되는 값의 거래. 지금 거래할 수 없으면 거래가 비어 있다. */
public record Seller(UUID id, Component name, int level, State state, MerchantOffers offers) {
	public static final StreamCodec<RegistryFriendlyByteBuf, Seller> STREAM_CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, Seller::id,
		ComponentSerialization.STREAM_CODEC, Seller::name,
		ByteBufCodecs.VAR_INT, Seller::level,
		ByteBufCodecs.idMapper(index -> State.values()[index], State::ordinal), Seller::state,
		MerchantOffers.STREAM_CODEC, Seller::offers,
		Seller::new
	);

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
