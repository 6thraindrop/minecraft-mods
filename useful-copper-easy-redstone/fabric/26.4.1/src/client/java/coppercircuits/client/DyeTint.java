package coppercircuits.client;

import net.minecraft.world.item.DyeColor;

/** 피복의 색. 같은 색 양탄자와 비슷하게 보이도록 맞췄다. tools/generate.py의 COATS와 같은 값이다. */
final class DyeTint {
	private DyeTint() {
	}

	static int of(final DyeColor color) {
		return 0xFF000000 | switch (color) {
			case WHITE -> 0xF5F7F7;
			case ORANGE -> 0xF87D1B;
			case MAGENTA -> 0xC54CBB;
			case LIGHT_BLUE -> 0x44BEE1;
			case YELLOW -> 0xFCD030;
			case LIME -> 0x78C019;
			case PINK -> 0xF49EB9;
			case GRAY -> 0x43494C;
			case LIGHT_GRAY -> 0x969690;
			case CYAN -> 0x159295;
			case PURPLE -> 0x822DB2;
			case BLUE -> 0x393DA3;
			case BROWN -> 0x7B4D2D;
			case GREEN -> 0x59751F;
			case RED -> 0xA92A23;
			case BLACK -> 0x1A1A1E;
		};
	}
}
