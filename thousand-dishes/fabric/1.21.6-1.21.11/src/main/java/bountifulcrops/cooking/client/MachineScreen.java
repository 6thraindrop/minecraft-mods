package bountifulcrops.cooking.client;

import bountifulcrops.cooking.FillPayload;
import bountifulcrops.cooking.MachineMenu;
import bountifulcrops.cooking.Tool;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 도구 화면. 책 버튼을 누르면 왼쪽에 이 도구의 요리법이 나온다. */
public class MachineScreen extends KitchenScreen<MachineMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 178;
	/** 고정한 재료의 보기를 흐리게 덮는 색. */
	private static final int FADE = 0xA08B8B8B;
	private static final int ARROW_LEFT = 90;
	private static final int ARROW_TOP = 27;
	private static final int ARROW_WIDTH = 24;
	private static final int ARROW_HEIGHT = 16;
	private static final int FLAME = 14;
	private static final int BUTTON_TOP = 60;
	private static final int OIL_TOP = 56;
	private static final int OIL_WIDTH = 16;
	private static final int OIL_HEIGHT = 4;
	private static final int BOOK_WIDTH = 138;
	private static final int BOOK_GAP = 4;
	/** 다른 도구를 열어도 이어지도록 게임이 켜져 있는 동안 기억한다. */
	private static boolean bookOpen;
	private String searched = "";
	private @Nullable DishList list;
	/** 재료가 모자란 요리를 눌렀을 때 무엇을 넣어야 하는지 보여 준다. */
	private @Nullable Dish wanted;
	private Button start;
	private Button pin;

	public MachineScreen(final MachineMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		this.list = null;
		if (bookOpen) {
			this.leftPos = (this.width - WIDTH - BOOK_GAP - BOOK_WIDTH) / 2 + BOOK_WIDTH + BOOK_GAP;
			this.addBook();
		}
		this.start = this.addButton("start", MachineMenu.START, 30);
		this.pin = this.addButton("pin", MachineMenu.PIN, 78);
		this.addRenderableWidget(Button.builder(Panel.text("recipes"), button -> {
			bookOpen = !bookOpen;
			this.wanted = null;
			this.rebuildWidgets();
		}).bounds(this.leftPos + 126, this.topPos + BUTTON_TOP, 44, 16).tooltip(Tooltip.create(Panel.text("recipes.tooltip"))).build());
		this.updateButtons();
	}

	private int bookLeft() {
		return this.leftPos - BOOK_GAP - BOOK_WIDTH;
	}

	private void addBook() {
		int x = this.bookLeft() + 6;
		List<Dish> dishes = Dish.all(this.minecraft).stream().filter(dish -> dish.recipe().tool() == this.menu.tool).toList();
		DishList made = this.addRenderableWidget(new DishList(x, this.topPos + 24, BOOK_WIDTH - 12, HEIGHT - 30, dishes, (dish, ready) -> {
			this.wanted = ready || this.menu.isPinned() ? null : dish;
			GameClient.send(new FillPayload(this.menu.containerId, dish.holder().id(), GameClient.shift()));
		}));
		SearchBox search = this.addRenderableWidget(new SearchBox(this.font, x, this.topPos + 6, BOOK_WIDTH - 12));
		search.setValue(this.searched);
		search.setResponder(text -> {
			this.searched = text;
			made.setSearch(text);
		});
		made.setSearch(this.searched);
		this.list = made;
		this.updateBook();
	}

	/** 가방과 재료 칸에 있는 것으로 만들 수 있는 요리를 따진다. */
	private void updateBook() {
		if (this.list != null) {
			this.list.setItems(this.menu.usableItems());
		}
	}

	@Override
	boolean isOutside(final double x, final double y) {
		return x < (this.list != null ? this.bookLeft() : this.leftPos) || x >= this.leftPos + WIDTH || y < this.topPos || y >= this.topPos + HEIGHT;
	}

	private Button addButton(final String name, final int id, final int x) {
		return this.addRenderableWidget(Button.builder(Panel.text(name), button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
			.bounds(this.leftPos + x, this.topPos + BUTTON_TOP, 44, 16)
			.tooltip(Tooltip.create(Panel.text(name + ".tooltip")))
			.build());
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.updateBook();
		this.updateButtons();
	}

	private void updateButtons() {
		boolean pinned = this.menu.isPinned();
		boolean working = this.menu.isWorking();
		this.start.setMessage(Panel.text(working ? "stop" : "start"));
		this.start.active = !pinned && (working || this.menu.hasInput());
		this.pin.setMessage(Panel.text(pinned ? "unpin" : "pin"));
		this.pin.active = pinned || this.menu.isKnown();
	}

	@Override
	void panel(final GuiGraphics graphics, final int mouseX, final int mouseY) {
		Panel.frame(graphics, this.leftPos, this.topPos, WIDTH, HEIGHT);
		for (Slot slot : this.menu.slots) {
			if (slot.isActive()) {
				Panel.slot(graphics, this.leftPos + slot.x, this.topPos + slot.y);
			}
		}
		if (this.list != null) {
			Panel.frame(graphics, this.bookLeft(), this.topPos, BOOK_WIDTH, HEIGHT);
		}
		for (int i = 0; i < MachineMenu.INPUTS; i++) {
			this.ghost(graphics, this.menu.getSlot(i), this.wantedIngredient(i));
		}
		ItemStack preview = this.menu.preview();
		this.ghost(graphics, this.menu.getSlot(MachineMenu.INPUTS), preview.isEmpty() && this.wanted != null ? this.wanted.icon() : preview);

		sprite(graphics, "arrow", this.leftPos + ARROW_LEFT, this.topPos + ARROW_TOP, ARROW_WIDTH, ARROW_HEIGHT, 0);
		int done = Math.round(ARROW_WIDTH * this.menu.progress());
		if (done > 0) {
			Draw.icon(graphics, "arrow_full", this.leftPos + ARROW_LEFT, this.topPos + ARROW_TOP, 0, 0, done, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT);
		}
		if (this.menu.tool == Tool.OVEN) {
			this.flame(graphics, 20, this.menu.fuelLeft());
		} else if (this.menu.tool == Tool.FRYER) {
			this.flame(graphics, 20, this.menu.isHot() ? 1.0F : 0.0F);
			this.oil(graphics, mouseX, mouseY);
		} else if (this.menu.tool.needsFire) {
			this.flame(graphics, 37, this.menu.isHot() ? 1.0F : 0.0F);
		}
	}

	/** 기름 칸 아래에 부은 기름이 남은 만큼을 띠로 보인다. */
	private void oil(final GuiGraphics graphics, final int mouseX, final int mouseY) {
		int x = this.leftPos + 8;
		int y = this.topPos + OIL_TOP;
		graphics.fill(x - 1, y - 1, x + OIL_WIDTH + 1, y + OIL_HEIGHT + 1, 0xFF373737);
		graphics.fill(x, y, x + OIL_WIDTH, y + OIL_HEIGHT, 0xFF8B8B8B);
		graphics.fill(x, y, x + Math.round(OIL_WIDTH * this.menu.fuelLeft()), y + OIL_HEIGHT, 0xFFE8B030);
		if (mouseX >= x && mouseX < x + OIL_WIDTH && mouseY >= y - 1 && mouseY <= y + OIL_HEIGHT) {
			Draw.tooltip(graphics, this.font, List.of(Panel.text("oil_left", this.menu.friesLeft())), mouseX, mouseY);
		}
	}

	/** 불꽃. 남은 만큼만 아래쪽부터 타오른다. */
	private void flame(final GuiGraphics graphics, final int top, final float left) {
		int x = this.leftPos + 9;
		int gone = FLAME - Math.round(FLAME * left);
		sprite(graphics, "flame", x, this.topPos + top, FLAME, FLAME, 0);
		if (gone < FLAME) {
			sprite(graphics, "flame_full", x, this.topPos + top, FLAME, FLAME, gone);
		}
	}

	/** 위에서부터 skipped만큼을 빼고 그린다. */
	private static void sprite(final GuiGraphics graphics, final String name, final int x, final int y, final int width, final int height, final int skipped) {
		Draw.icon(graphics, name, x, y + skipped, 0, skipped, width, height - skipped, width, height);
	}

	/** 고정했거나 목록에서 누른 요리에서 이 칸에 넣을 재료. */
	private ItemStack wantedIngredient(final int slot) {
		if (this.menu.isPinned()) {
			return this.menu.pinnedIngredient(slot);
		}
		return this.wanted != null && slot < this.wanted.recipe().ingredients().size() ? Dish.show(this.wanted.recipe().ingredients().get(slot)) : ItemStack.EMPTY;
	}

	/** 빈칸에 무엇이 들어갈지 흐리게 보여 준다. */
	private void ghost(final GuiGraphics graphics, final Slot slot, final ItemStack stack) {
		if (!slot.hasItem() && !stack.isEmpty()) {
			int x = this.leftPos + slot.x;
			int y = this.topPos + slot.y;
			graphics.renderFakeItem(stack, x, y);
			graphics.fill(x, y, x + 16, y + 16, FADE);
		}
	}

	@Override
	protected void renderLabels(final GuiGraphics graphics, final int mouseX, final int mouseY) {
		graphics.drawString(this.font, this.title, 8, 6, Panel.TEXT, false);
		Component notice = null;
		if (this.menu.tool.needsFire && !this.menu.isHot()) {
			notice = Panel.text("no_fire");
		} else if (this.menu.tool == Tool.FRYER && !this.menu.isOiled()) {
			notice = Panel.text(this.menu.hasUsedOil() ? "used_oil" : "no_oil");
		} else if (this.menu.hasInput() && !this.menu.isKnown() && !this.menu.isPinned()) {
			notice = Panel.text("unknown");
		}
		if (notice != null) {
			graphics.drawString(this.font, notice, 8, 82, 0xFFA02020, false);
		}
	}
}
