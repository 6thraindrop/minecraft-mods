package cointrade.mixin;

import cointrade.Coin;
import cointrade.Exchange;
import cointrade.balance.CoinOffer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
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
	private ItemStack baseCostA;
	@Shadow
	@Final
	@Mutable
	private ItemStack costB;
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

	@Shadow
	private boolean isRequiredItem(final ItemStack paid, final ItemStack cost) {
		throw new AssertionError();
	}

	@Inject(
		method = "<init>(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;IIIFI)V",
		at = @At("TAIL")
	)
	private void coinTrade$useCoins(final CallbackInfo info) {
		this.baseCostA = coinTrade$convert(this.baseCostA);
		this.costB = coinTrade$convert(this.costB);
		this.result = coinTrade$convert(this.result);
	}

	@Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
	private void coinTrade$load(final CompoundTag tag, final CallbackInfo info) {
		this.coinTrade$useCoins(info);
		this.coinTrade$setTerms(tag.getInt("currency_reform:price"), tag.getBoolean("currency_reform:no_discount"));
		this.coinTrade$vanilla = Vanilla.read(tag.getCompound("currency_reform:vanilla"));
	}

	@Unique
	private static ItemStack coinTrade$convert(final ItemStack stack) {
		return Exchange.isPlainEmerald(stack) ? Coin.SILVER.stack(stack.getCount()) : stack;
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
		this.coinTrade$price = this.baseCostA.is(Coin.SILVER.item()) ? Mth.clamp(price, 0, MOST) : 0;
		this.coinTrade$noDiscount = noDiscount;
	}

	@Override
	public void coinTrade$change(final ItemStack cost, final Optional<ItemStack> second, final ItemStack result) {
		if (this.coinTrade$vanilla == null) {
			this.coinTrade$vanilla = new Vanilla(this.baseCostA, Optional.of(this.costB).filter(stack -> !stack.isEmpty()), this.result);
		}

		this.baseCostA = cost;
		this.costB = second.orElse(ItemStack.EMPTY);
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
			this.costB = this.coinTrade$vanilla.second().orElse(ItemStack.EMPTY);
			this.result = this.coinTrade$vanilla.result();
			this.coinTrade$vanilla = null;
		}

		this.coinTrade$setTerms(0, false);
	}

	@Override
	public ItemStack coinTrade$vanillaCostA() {
		return this.baseCostA;
	}

	@Override
	public void coinTrade$clearDemand() {
		this.demand = 0;
	}

	/** 할인과 수요로 {@code diff}만큼 달라진 바닐라 개수에 비례한 값. 은화보다 싸게 정한 거래는 바닐라처럼 64개 값까지만 오른다. */
	@Unique
	private ItemStack coinTrade$coins(final int diff) {
		long base = this.baseCostA.getCount();
		long most = this.coinTrade$price > base * Coin.SILVER.value ? MOST : Coin.SILVER.stack(1).getMaxStackSize();
		int price = (int)Mth.clamp(this.coinTrade$price * Mth.clamp(base + diff, 1L, most) / base, 1L, MOST);
		// 한 칸에 놓을 수 있는 동전 한 종류로 받고, 그 동전으로 셀 수 없는 나머지는 깎아 준다
		int full = Coin.SILVER.stack(1).getMaxStackSize();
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

		int demandDiff = Math.max(0, Mth.floor(this.baseCostA.getCount() * this.demand * this.priceMultiplier));
		int special = this.coinTrade$noDiscount ? Math.max(0, this.specialPriceDiff) : this.specialPriceDiff;
		if (this.coinTrade$price > 0) {
			return this.coinTrade$coins(demandDiff + special);
		}

		ItemStack cost = this.baseCostA;
		return cost.copyWithCount(Mth.clamp(cost.getCount() + demandDiff + special, 1, cost.getMaxStackSize()));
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

	@WrapMethod(method = "satisfiedBy")
	private boolean coinTrade$satisfiedByCoins(final ItemStack buyA, final ItemStack buyB, final Operation<Boolean> original) {
		if (this.coinTrade$price == 0 && !this.coinTrade$noDiscount) {
			return original.call(buyA, buyB);
		}

		ItemStack cost = ((MerchantOffer)(Object)this).getCostA();
		return this.isRequiredItem(buyA, cost) && buyA.getCount() >= cost.getCount() && this.isRequiredItem(buyB, this.costB) && buyB.getCount() >= this.costB.getCount();
	}

	// ---- 복사, 저장, 전송 ----

	/** 1.20.2부터 있는 복사. */
	@Inject(method = "<init>(Lnet/minecraft/class_1914;)V", at = @At("TAIL"), require = 0, remap = false)
	private void coinTrade$copyTerms(final MerchantOffer from, final CallbackInfo info) {
		this.coinTrade$setTerms(((CoinOffer)from).coinTrade$price(), ((CoinOffer)from).coinTrade$noDiscount());
		this.coinTrade$vanilla = ((CoinOffer)from).coinTrade$vanilla();
	}

	@ModifyReturnValue(method = "createTag", at = @At("RETURN"))
	private CompoundTag coinTrade$save(final CompoundTag tag) {
		if (this.coinTrade$price > 0) {
			tag.putInt("currency_reform:price", this.coinTrade$price);
		}

		if (this.coinTrade$noDiscount) {
			tag.putBoolean("currency_reform:no_discount", true);
		}

		if (this.coinTrade$vanilla != null) {
			tag.put("currency_reform:vanilla", this.coinTrade$vanilla.write());
		}

		return tag;
	}

	/** 바닐라가 보낸 첫 번째 값은 이미 곱한 뒤의 동전이므로 바닐라 개수를 따로 보낸다. */
	@Override
	public void coinTrade$send(final FriendlyByteBuf output) {
		output.writeVarInt(this.coinTrade$price);
		output.writeBoolean(this.coinTrade$noDiscount);
		output.writeVarInt(this.baseCostA.getCount());
	}

	@Override
	public void coinTrade$receive(final FriendlyByteBuf input) {
		int price = input.readVarInt();
		boolean noDiscount = input.readBoolean();
		int count = input.readVarInt();
		if (price > 0) {
			this.baseCostA = Coin.SILVER.stack(count);
		}

		this.coinTrade$setTerms(price, noDiscount);
	}
}
