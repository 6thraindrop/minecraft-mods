package bountifulcrops.core;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.trading.TradeSet;

/** 작물 거래. 바닐라 거래 목록에 섞지 않고 따로 더해서, 작물이 많아도 원래 거래가 밀려나지 않게 한다. */
public final class CropTrades {
	public static final ResourceKey<TradeSet> WANDERING_TRADER = key("wandering_trader");

	private CropTrades() {
	}

	/** 농부는 옷차림이 알려 주는 고향의 기후에 맞는 작물을 거래한다. 다른 모드가 더한 옷차림이면 평원 농부처럼 거래한다. */
	public static ResourceKey<TradeSet> farmer(final Holder<VillagerType> clothes, final int level) {
		String home = clothes.unwrapKey().map(ResourceKey::identifier).filter(id -> id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)).map(Identifier::getPath).orElse("plains");
		return key("farmer/" + home + "/" + level);
	}

	private static ResourceKey<TradeSet> key(final String name) {
		return ResourceKey.create(Registries.TRADE_SET, Identifier.fromNamespaceAndPath(BountifulCore.ID, name));
	}
}
