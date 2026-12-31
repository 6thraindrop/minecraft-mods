package grindset.auto;

import grindset.money.Money;
import grindset.mixin.VillagerAccessor;
import grindset.registry.RegistryBlock;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryTrade;
import grindset.registry.SimpleLiving;
import grindset.registry.TradeRow;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 자동 거래기의 내용물과 거래.
 * 돈은 숫자로 세지만 드나드는 돈은 실제 칸을 거친다. 깔때기나 다른 모드의 운반 장치가
 * 넣거나 빼다가 되돌려도 돈이 늘거나 줄지 않게 하려는 것이다.
 */
public class AutoTraderBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int INPUTS = 3;
	public static final int OUTPUTS = 3;
	/** 넣은 돈이 잠깐 머무는 칸. 다음 틱에 잔액이 된다. */
	public static final int MONEY_IN = INPUTS + OUTPUTS;
	/** 팔아서 번 돈이 깔때기를 기다리는 칸. 화면에는 잔액으로 보인다. */
	public static final int MONEY_OUT = MONEY_IN + 1;
	public static final int SIZE = MONEY_OUT + 1;
	private static final int COOLDOWN = 8;
	private static final int OLD_PER_EMERALD = 10;
	private static final int[] SLOTS_IN = {0, 1, 2, MONEY_IN};
	private static final int[] SLOTS_OUT = {3, 4, 5, MONEY_OUT};
	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private long money;
	/** 팔아서 벌었고 아직 깔때기 칸으로 옮기지 않은 돈. */
	private long earned;
	/** 바닐라 거래였다면 나왔을 경험치. 받을 때 절반이 된다. */
	private int fullXp;
	private @Nullable MerchantOffer trade;
	/** {@link #trade}를 맞춘 규칙. 방금 불러왔으면 {@code null}이다. */
	private @Nullable Object tradeRules;
	private @Nullable Direction registrySide;
	private Status status = Status.NOT_READY;
	private int cooldown;
	/** 불러온 직후에는 블록의 불빛과 비교기가 저장할 때의 상태로 남아 있다. */
	private boolean statusShown;

	public AutoTraderBlockEntity(final BlockPos pos, final BlockState state) {
		super(AutoTraderContent.BLOCK_ENTITY, pos, state);
	}

	// ---- 거래 ----

	void tick(final ServerLevel level) {
		this.countMoney();
		this.offerEarned();
		if (--this.cooldown <= 0) {
			this.cooldown = COOLDOWN;
			Status now = this.tryTrade(level);
			if (now != null) {
				this.setStatus(level, now);
			}
		}
	}

	private void countMoney() {
		ItemStack stack = this.items.get(MONEY_IN);
		long value = Money.get().value(stack);
		// 명령으로 넣은 다른 물건은 없애지 않고 그대로 둔다
		if (value > 0) {
			this.money += value;
			this.items.set(MONEY_IN, ItemStack.EMPTY);
			this.setChanged();
		}
	}

	private void offerEarned() {
		ItemStack waiting = this.items.get(MONEY_OUT);
		Money.Unit unit = Money.get().payout();
		int room = unit.item().getDefaultMaxStackSize() - waiting.getCount();
		int moved = (int)Math.min(room, this.earned / unit.value());
		if (moved > 0) {
			this.items.set(MONEY_OUT, unit.stack(waiting.getCount() + moved));
			this.earned -= moved * unit.value();
			this.setChanged();
		}
	}

	private void setStatus(final ServerLevel level, final Status now) {
		if (this.status != now || !this.statusShown) {
			this.statusShown = true;
			this.status = now;
			level.setBlock(this.worldPosition, this.getBlockState().setValue(AutoTraderBlock.TRADING, now == Status.TRADING), 3);
			level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
		}
	}

	/** 한 번 거래하고 상태를 돌려준다. 주민이 모두 다른 사람과 거래하는 중이라 알 수 없으면 null이다. */
	private @Nullable Status tryTrade(final ServerLevel level) {
		if (level.hasNeighborSignal(this.worldPosition)) {
			return Status.POWERED;
		}

		GlobalPos registry = this.registry();
		if (this.trade == null || registry == null) {
			return Status.NOT_READY;
		}

		// 저장해 둔 거래도 주민의 거래처럼 규칙에 맞추어야 같은 거래로 알아본다
		Object rules = Money.get().rules(level);
		if (!rules.equals(this.tradeRules)) {
			this.tradeRules = rules;
			Money.get().applyRules(this.trade, level);
			// 화면은 거래가 새 객체일 때만 다시 받는다
			this.trade = this.trade.copy();
			this.setChanged();
		}

		Villager seller = null;
		MerchantOffer best = null;
		boolean known = false;
		boolean busy = false;
		for (RegistryBook.Member member : RegistryBook.get(level.getServer()).members(registry)) {
			Villager villager = RegistryTrade.findNear(level, registry, member.id());
			if (villager == null) {
				continue;
			}

			if (villager.isTrading()) {
				busy = true;
				continue;
			}

			// 바닐라는 앞사람이 받은 할인을 다음 거래 때까지 남겨 둔다
			((VillagerAccessor)villager).grindset$resetSpecialPrices();
			for (MerchantOffer offer : villager.getOffers()) {
				if (TradeRow.isSameTrade(offer, this.trade)) {
					known = true;
					if (!offer.isOutOfStock() && (best == null || Money.price(offer) < Money.price(best))) {
						seller = villager;
						best = offer;
					}
				}
			}
		}

		if (best == null) {
			return known ? Status.SOLD_OUT : busy ? null : Status.NOT_READY;
		}

		if (Money.price(best) != Money.price(this.trade)) {
			this.trade = best.copy();
			this.setChanged();
		}

		return this.tradeWith(seller, best);
	}

	private Status tradeWith(final Villager villager, final MerchantOffer offer) {
		List<ItemStack> inputs = this.copyOf(0, INPUTS);
		List<ItemStack> outputs = this.copyOf(INPUTS, OUTPUTS);
		long price = Money.get().value(offer.getCostA()) + Money.get().value(offer.getCostB());
		boolean hasMaterial = remove(inputs, offer.getItemCostA(), offer.getCostA().getCount())
			&& offer.getItemCostB().map(cost -> remove(inputs, cost, cost.count())).orElse(true);
		if (!hasMaterial) {
			return Status.NO_MATERIAL;
		}

		if (this.money + this.earned < price) {
			return Status.NO_MONEY;
		}

		ItemStack result = offer.assemble();
		long income = Money.get().value(result);
		if (income == 0 && !insert(outputs, result)) {
			return Status.NO_ROOM;
		}

		for (int i = 0; i < INPUTS; i++) {
			this.items.set(i, inputs.get(i));
		}

		for (int i = 0; i < OUTPUTS; i++) {
			this.items.set(INPUTS + i, outputs.get(i));
		}

		this.spend(price);
		this.earned += income;
		this.fullXp += ((SimpleLiving)villager).grindset$tradeWithMachine(offer);
		this.setChanged();
		return Status.TRADING;
	}

	private List<ItemStack> copyOf(final int from, final int count) {
		return IntStream.range(from, from + count).mapToObj(slot -> this.items.get(slot).copy()).collect(java.util.stream.Collectors.toList());
	}

	/** 돈으로 내는 값은 칸에서 찾지 않는다. */
	private static boolean remove(final List<ItemStack> inputs, final ItemCost cost, final int count) {
		if (Money.get().isMoney(cost.itemStack())) {
			return true;
		}

		int left = count;
		for (ItemStack stack : inputs) {
			if (cost.test(stack)) {
				int used = Math.min(left, stack.getCount());
				stack.shrink(used);
				left -= used;
			}
		}

		return left == 0;
	}

	private static boolean insert(final List<ItemStack> outputs, final ItemStack result) {
		int left = result.getCount();
		for (int i = 0; i < outputs.size() && left > 0; i++) {
			ItemStack stack = outputs.get(i);
			if (stack.isEmpty()) {
				int moved = Math.min(left, result.getMaxStackSize());
				outputs.set(i, result.copyWithCount(moved));
				left -= moved;
			} else if (ItemStack.isSameItemSameComponents(stack, result)) {
				int moved = Math.clamp(stack.getMaxStackSize() - stack.getCount(), 0, left);
				stack.grow(moved);
				left -= moved;
			}
		}

		return left == 0;
	}

	// ---- 등록소와 고른 거래 ----

	public Status status() {
		return this.status;
	}

	public @Nullable MerchantOffer trade() {
		return this.trade;
	}

	/** 닿아 있는 등록소의 방향. */
	public List<Direction> registrySides() {
		return Arrays.stream(Direction.values())
			.filter(side -> this.level.getBlockState(this.worldPosition.relative(side)).getBlock() instanceof RegistryBlock)
			.toList();
	}

	/** 거래할 등록소. 고른 쪽에 없으면 닿아 있는 아무 등록소나 쓴다. */
	public @Nullable GlobalPos registry() {
		List<Direction> sides = this.registrySides();
		if (sides.isEmpty()) {
			return null;
		}

		Direction side = this.registrySide != null && sides.contains(this.registrySide) ? this.registrySide : sides.getFirst();
		return GlobalPos.of(this.level.dimension(), this.worldPosition.relative(side));
	}

	public void useNextRegistry() {
		List<Direction> sides = this.registrySides();
		GlobalPos current = this.registry();
		for (int i = 0; i < sides.size(); i++) {
			if (this.worldPosition.relative(sides.get(i)).equals(current.pos())) {
				this.registrySide = sides.get((i + 1) % sides.size());
				this.setChanged();
				return;
			}
		}
	}

	public void select(final @Nullable MerchantOffer offer) {
		if (!sells(this.trade) || !sells(offer)) {
			// 사는 거래의 돈이 깔때기로 새지 않게, 번 돈을 넣어 둔 돈과 합친다
			this.money += this.earned + Money.get().value(this.items.get(MONEY_OUT));
			this.earned = 0;
			this.items.set(MONEY_OUT, ItemStack.EMPTY);
		}

		this.trade = offer == null ? null : offer.copy();
		// 고른 거래는 주민의 거래를 베낀 것이라 이미 지금의 규칙에 맞는다
		this.tradeRules = this.level instanceof ServerLevel server ? Money.get().rules(server) : null;
		this.cooldown = 0;
		this.setChanged();
	}

	/** 물건을 팔아 돈을 버는 거래인지. */
	private static boolean sells(final @Nullable MerchantOffer offer) {
		return offer != null && Money.get().isMoney(offer.getResult());
	}

	/** 고른 거래에 필요한 재료인지. 돈은 재료 칸에 넣지 않는다. */
	static boolean needs(final @Nullable MerchantOffer trade, final ItemStack stack) {
		return trade != null
			&& !Money.get().isMoney(stack)
			&& (trade.getItemCostA().test(stack) || trade.getItemCostB().filter(cost -> cost.test(stack)).isPresent());
	}

	// ---- 돈과 경험치 ----

	/** 넣어 둔 돈과 번 돈을 모두 더한 잔액. */
	public long balance() {
		return this.money + this.earned + Money.get().value(this.items.get(MONEY_IN)) + Money.get().value(this.items.get(MONEY_OUT));
	}

	/** 지금 받을 수 있는 경험치. 바닐라 거래의 절반이다. */
	public int xp() {
		return this.fullXp / 2;
	}

	private void spend(final long price) {
		long fromEarned = Math.max(0, price - this.money);
		this.money -= price - fromEarned;
		this.earned -= fromEarned;
	}

	/** 돈을 꺼내 플레이어에게 준다. 자리가 없는 만큼은 남는다. */
	public void withdraw(final ServerPlayer player, final Money.Unit unit, final long count) {
		this.countMoney();
		// 깔때기 칸의 돈도 잔액이므로 함께 꺼낼 수 있어야 한다
		this.earned += Money.get().value(this.items.get(MONEY_OUT));
		this.items.set(MONEY_OUT, ItemStack.EMPTY);
		Inventory inventory = player.getInventory();
		long left = Math.min(count, (this.money + this.earned) / unit.value());
		boolean any = false;
		while (left > 0) {
			ItemStack stack = unit.stack((int)Math.min(left, unit.item().getDefaultMaxStackSize()));
			int wanted = stack.getCount();
			if (!Money.get().deposit(inventory, stack)) {
				// 크리에이티브에서는 게임이 들어가지 않은 것을 없애므로, 실제로 늘어난 만큼만 준 것으로 센다
				int had = inventory.countItem(unit.item());
				inventory.add(-1, stack);
				stack.setCount(wanted - (inventory.countItem(unit.item()) - had));
			}

			int given = wanted - stack.getCount();
			this.spend(given * unit.value());
			any |= given > 0;
			left -= given;
			if (given < wanted) {
				break;
			}
		}

		if (any) {
			this.giveXp(player);
		}

		this.setChanged();
	}

	void giveXp(final ServerPlayer player) {
		this.dropXp(player.level(), player.position());
	}

	private void dropXp(final ServerLevel level, final Vec3 pos) {
		int amount = this.xp();
		if (amount > 0) {
			this.fullXp -= amount * 2;
			ExperienceOrb.award(level, pos, amount);
			this.setChanged();
		}
	}

	// ---- 칸 ----

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		return slot < INPUTS ? needs(this.trade, stack) : slot == MONEY_IN && Money.get().isMoney(stack);
	}

	@Override
	public int[] getSlotsForFace(final Direction face) {
		return face == Direction.DOWN ? SLOTS_OUT : SLOTS_IN;
	}

	/** 돈은 고른 거래가 돈을 낼 때만 깔때기로 들어온다. */
	@Override
	public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction face) {
		boolean paysMoney = this.trade != null && Money.get().value(this.trade.getCostA()) + Money.get().value(this.trade.getCostB()) > 0;
		return face != Direction.DOWN && this.canPlaceItem(slot, stack) && (slot != MONEY_IN || paysMoney);
	}

	@Override
	public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction face) {
		return face == Direction.DOWN && (slot >= INPUTS && slot < MONEY_IN || slot == MONEY_OUT);
	}

	/** 명령어로 옮기거나 지울 때 쓴다. 돈이 남아 있으면 부서지면서 복제된다. */
	@Override
	public void clearContent() {
		super.clearContent();
		this.money = 0;
		this.earned = 0;
		this.fullXp = 0;
	}

	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level instanceof ServerLevel serverLevel) {
			for (ItemStack stack : Money.get().stacks(this.money + this.earned)) {
				Containers.dropItemStack(serverLevel, pos.getX(), pos.getY(), pos.getZ(), stack);
			}

			this.dropXp(serverLevel, Vec3.atCenterOf(pos));
			this.money = 0;
			this.earned = 0;
		}
	}

	// ---- 저장과 화면 ----

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		// 화폐 모드를 넣거나 뺐으면 그만큼의 에메랄드 값으로 바꾼다. 적혀 있지 않으면 동전 모드에 있던 때의 것이다
		long before = input.getIntOr("PerEmerald", OLD_PER_EMERALD);
		long now = Money.get().perEmerald();
		this.money = input.getLongOr("Money", 0L) * now / before;
		this.earned = input.getLongOr("Earned", 0L) * now / before;
		for (int slot : new int[]{MONEY_IN, MONEY_OUT}) {
			ItemStack stack = this.items.get(slot);
			if (stack.is(Items.EMERALD) && !Money.get().isMoney(stack)) {
				this.money += stack.getCount() * now;
				this.items.set(slot, ItemStack.EMPTY);
			}
		}

		this.fullXp = input.getIntOr("Xp", 0);
		this.trade = input.read("Trade", MerchantOffer.CODEC).orElse(null);
		this.tradeRules = null;
		this.registrySide = input.read("RegistrySide", Direction.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putLong("Money", this.money);
		output.putLong("Earned", this.earned);
		output.putInt("PerEmerald", (int)Money.get().perEmerald());
		output.putInt("Xp", this.fullXp);
		output.storeNullable("Trade", MerchantOffer.CODEC, this.trade);
		output.storeNullable("RegistrySide", Direction.CODEC, this.registrySide);
	}

	@Override
	protected Component getDefaultName() {
		return this.getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new AutoTraderMenu(containerId, inventory, this);
	}
}
