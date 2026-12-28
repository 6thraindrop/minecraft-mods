package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** 요리 도구. 도마와 프라이팬은 손으로 쓰고, 나머지는 화면이 있다. */
public enum Tool implements StringRepresentable {
	CUTTING_BOARD("cutting_board", false, false),
	FRYING_PAN("frying_pan", false, true),
	MORTAR("mortar", true, false),
	COOKING_POT("cooking_pot", true, true),
	STEAMER("steamer", true, true),
	/** 아래의 불이 아니라 연료로 굽는다. */
	OVEN("oven", true, false),
	DRINK_STATION("drink_station", true, false),
	FERMENTER("fermenter", true, false),
	OIL_PRESS("oil_press", true, false),
	/** 기름을 부어 두고 여러 번 튀긴다. */
	FRYER("fryer", true, true);

	public static final Codec<Tool> CODEC = StringRepresentable.fromEnum(Tool::values);
	static final StreamCodec<ByteBuf, Tool> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(id -> values()[id], Tool::ordinal);

	private final String id;
	public final boolean hasScreen;
	/** 아래에 불이 있어야 하는지. */
	public final boolean needsFire;

	Tool(final String id, final boolean hasScreen, final boolean needsFire) {
		this.id = id;
		this.hasScreen = hasScreen;
		this.needsFire = needsFire;
	}

	/** 재료 말고도 오븐의 연료나 튀김기의 기름을 넣는 칸이 있는지. */
	public boolean hasFuelSlot() {
		return this == OVEN || this == FRYER;
	}

	@Override
	public String getSerializedName() {
		return this.id;
	}
}
