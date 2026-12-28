package cointrade.mixin;

import cointrade.Coin;
import cointrade.Exchange;
import cointrade.balance.CoinOffer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 모든 거래의 에메랄드를 같은 개수의 은화로 바꾼다. 새 거래, 저장된 월드의 거래, 다른 모드의 거래가 모두 이 생성자를 거친다.
 * 값을 따로 정한 거래도 {@code baseCostA}에는 바닐라 개수를 두고, 밖에서 값을 물을 때만 동화, 은화, 금화로 바꾸어 답한다.
 */
@Mixin(MerchantOffer.class)
abstract class MerchantOfferMixin implements CoinOffer {
	@Shadow
	@Final
	@Mutable
	public static Codec<MerchantOffer> CODEC;
	@Shadow
	@Final
	@Mutable
	private ItemCost baseCostA;
	@Shadow
	@Final
	@Mutable
	private Optional<ItemCost> costB;
	@Shadow
	@Final
	@Mutable
	private ItemStack result;
	@Shadow
	private int demand;
	@Shadow
	private int specialPriceDiff;
	@Shadow
	@Final
	private float priceMultiplier;
	@Unique
	private int coinTrade$price;
	@Unique
	private boolean coinTrade$noDiscount;
	@Unique
	private @Nullable Vanilla coinTrade$vanilla;

	@Inject(
		method = "<init>(Lnet/minecraft/world/item/trading/ItemCost;Ljava/util/Optional;Lnet/minecraft/world/item/ItemStack;IIZIIFI)V",
		at = @At("TAIL")
	)
	private void coinTrade$useCoins(final CallbackInfo info) {
		this.baseCostA = coinTrade$convert(this.baseCostA);
		this.costB = this.costB.map(MerchantOfferMixin::coinTrade$convert);
		if (Exchange.isPlainEmerald(this.result)) {
			this.result = Coin.SILVER.stack(this.result.getCount());
		}
	}

	@Unique
	private static ItemCost coinTrade$convert(final ItemCost cost) {
		boolean emerald = cost.item().value() == Items.EMERALD && cost.components().equals(DataComponentExactPredicate.EMPTY);
		return emerald ? new ItemCost(Coin.SILVER.item(), cost.count()) : cost;
	}

	// ---- 따로 정한 값과 할인 안 됨 ----

	@Override
	public int coinTrade$price() {
		return this.coinTrade$price;
	}

	@Override
	public boolean coinTrade$noDiscount() {
		return this.coinTrade$noDiscount;
	}

	/** 따로 정한 값은 돈으로 받는 거래에만 뜻이 있다. */
	@Override
	public void coinTrade$setTerms(final int price, final boolean noDiscount) {
		this.coinTrade$price = this.baseCostA.itemStack().is(Coin.SILVER.item()) ? Math.clamp(price, 0, MOST) : 0;
		this.coinTrade$noDiscount = noDiscount;
	}

	@Override
	public void coinTrade$change(final ItemCost cost, final Optional<ItemCost> second, final ItemStack result) {
		if (this.coinTrade$vanilla == null) {
			this.coinTrade$vanilla = new Vanilla(this.baseCostA, this.costB, this.result);
		}

		this.baseCostA = cost;
		this.costB = second;
		this.result = result;
	}

	@Override
	public @Nullable Vanilla coinTrade$vanilla() {
		return this.coinTrade$vanilla;
	}

	@Override
	public void coinTrade$restore() {
		if (this.coinTrade$vanilla != null) {
			this.baseCostA = this.coinTrade$vanilla.cost();
			this.costB = this.coinTrade$vanilla.second();
			this.result = this.coinTrade$vanilla.result();
			this.coinTrade$vanilla = null;
		}

		this.coinTrade$setTerms(0, false);
	}

	@Override
	public ItemStack coinTrade$vanillaCostA() {
		return this.baseCostA.itemStack();
	}

	@Override
	public void coinTrade$clearDemand() {
		this.demand = 0;
	}

	/** 할인과 수요로 {@code diff}만큼 달라진 바닐라 개수에 비례한 값. 은화보다 싸게 정한 거래는 바닐라처럼 64개 값까지만 오른다. */
	@Unique
	private ItemStack coinTrade$coins(final int diff) {
		long base = this.baseCostA.count();
		long most = this.coinTrade$price > base * Coin.SILVER.value ? MOST : Coin.SILVER.item().getDefaultMaxStackSize();
		int price = (int)Math.clamp(this.coinTrade$price * Math.clamp(base + diff, 1, most) / base, 1, MOST);
		// 한 칸에 놓을 수 있는 동전 한 종류로 받고, 그 동전으로 셀 수 없는 나머지는 깎아 준다
		int full = Coin.SILVER.item().getDefaultMaxStackSize();
		boolean gold = price % Coin.GOLD.value == 0 || price > full * Coin.SILVER.value;
		boolean copper = price % Coin.SILVER.value != 0 && price <= full;
		Coin coin = gold ? Coin.GOLD : copper ? Coin.COPPER : Coin.SILVER;
		return coin.stack(price / coin.value);
	}

	@WrapMethod(method = "getCostA")
	private ItemStack coinTrade$priceWithTerms(final Operation<ItemStack> original) {
		if (this.coinTrade$price == 0 && !this.coinTrade$noDiscount) {
			return original.call();
		}

		int demandDiff = Math.max(0, Mth.floor(this.baseCostA.count() * this.demand * this.priceMultiplier));
		int special = this.coinTrade$noDiscount ? Math.max(0, this.specialPriceDiff) : this.specialPriceDiff;
		if (this.coinTrade$price > 0) {
			return this.coinTrade$coins(demandDiff + special);
		}

		ItemStack cost = this.baseCostA.itemStack();
		return cost.copyWithCount(Math.clamp((long)cost.getCount() + demandDiff + special, 1, cost.getMaxStackSize()));
	}

	/** 화면은 이 값에 줄을 긋고 지금 값을 나란히 보여 준다. 동전 그림은 하나뿐이므로 지금 값과 같은 동전으로 센다. */
	@WrapMethod(method = "getBaseCostA")
	private ItemStack coinTrade$basePriceInSameCoin(final Operation<ItemStack> original) {
		if (this.coinTrade$price == 0) {
			return original.call();
		}

		Coin coin = Coin.of(((MerchantOffer)(Object)this).getCostA());
		return coin.stack(Math.max(1, this.coinTrade$price / coin.value));
	}

	@WrapMethod(method = "getItemCostA")
	private ItemCost coinTrade$costInCoins(final Operation<ItemCost> original) {
		if (this.coinTrade$price == 0) {
			return original.call();
		}

		ItemStack cost = ((MerchantOffer)(Object)this).getCostA();
		return new ItemCost(cost.getItem(), cost.getCount());
	}

	@WrapMethod(method = "satisfiedBy")
	private boolean coinTrade$satisfiedByCoins(final ItemStack buyA, final ItemStack buyB, final Operation<Boolean> original) {
		if (this.coinTrade$price == 0 && !this.coinTrade$noDiscount) {
			return original.call(buyA, buyB);
		}

		MerchantOffer offer = (MerchantOffer)(Object)this;
		if (!offer.getItemCostA().test(buyA) || buyA.getCount() < offer.getCostA().getCount()) {
			return false;
		}

		return this.costB.map(cost -> cost.test(buyB) && buyB.getCount() >= cost.count()).orElseGet(buyB::isEmpty);
	}

	// ---- 복사, 저장, 전송 ----

	@Inject(method = "<init>(Lnet/minecraft/world/item/trading/MerchantOffer;)V", at = @At("TAIL"))
	private void coinTrade$copyTerms(final MerchantOffer from, final CallbackInfo info) {
		this.coinTrade$setTerms(((CoinOffer)from).coinTrade$price(), ((CoinOffer)from).coinTrade$noDiscount());
		this.coinTrade$vanilla = ((CoinOffer)from).coinTrade$vanilla();
	}

	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void coinTrade$saveTerms(final CallbackInfo info) {
		MapCodec<MerchantOffer> vanilla = MapCodec.assumeMapUnsafe(CODEC);
		CODEC = RecordCodecBuilder.create(i -> i.group(
				vanilla.forGetter(offer -> offer),
				Codec.INT.lenientOptionalFieldOf("coin_village_trade:price", 0).forGetter(offer -> ((CoinOffer)offer).coinTrade$price()),
				Codec.BOOL.lenientOptionalFieldOf("coin_village_trade:no_discount", false).forGetter(offer -> ((CoinOffer)offer).coinTrade$noDiscount()),
				Vanilla.CODEC.lenientOptionalFieldOf("coin_village_trade:vanilla").forGetter(offer -> Optional.ofNullable(((CoinOffer)offer).coinTrade$vanilla()))
			)
			.apply(i, (offer, price, noDiscount, before) -> {
				((CoinOffer)offer).coinTrade$setTerms(price, noDiscount);
				((MerchantOfferMixin)(Object)offer).coinTrade$vanilla = before.orElse(null);
				return offer;
			}));
	}

	/** 바닐라가 보낸 첫 번째 값은 이미 곱한 뒤의 동전이므로 바닐라 개수를 따로 보낸다. */
	@Inject(method = "writeToStream", at = @At("TAIL"))
	private static void coinTrade$sendTerms(final RegistryFriendlyByteBuf output, final MerchantOffer offer, final CallbackInfo info) {
		CoinOffer terms = (CoinOffer)offer;
		output.writeVarInt(terms.coinTrade$price());
		output.writeBoolean(terms.coinTrade$noDiscount());
		output.writeVarInt(terms.coinTrade$vanillaCostA().getCount());
	}

	@ModifyReturnValue(method = "createFromStream", at = @At("RETURN"))
	private static MerchantOffer coinTrade$receiveTerms(final MerchantOffer offer, final RegistryFriendlyByteBuf input) {
		int price = input.readVarInt();
		boolean noDiscount = input.readBoolean();
		int count = input.readVarInt();
		if (price > 0) {
			((MerchantOfferMixin)(Object)offer).baseCostA = new ItemCost(Coin.SILVER.item(), count);
		}

		((CoinOffer)offer).coinTrade$setTerms(price, noDiscount);
		return offer;
	}
}
